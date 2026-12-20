package com.stc.common.ui.gemini

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Metadata for a Gemini model suitable for text, reasoning, or structured JSON extraction.
 */
data class StcGeminiModelInfo(
    val id: String,
    val displayName: String,
    val description: String = "",
    val thinking: Boolean = false,
    val isRecommended: Boolean = false
)

/**
 * Per-app recommendation heuristic profile.
 * - [EXTRACTION]: prioritises fast, cost-effective Flash / Flash-Lite models (e.g. Journey, Sudoku).
 * - [REASONING]: prioritises thinking-capable Flash / Pro models for wordplay and explanations (e.g. Cryptic).
 */
enum class StcGeminiModelProfile {
    EXTRACTION,
    REASONING
}

data class StcGeminiModelsLoadResult(
    val models: List<StcGeminiModelInfo>,
    val lastFetchedAt: Long,
    val isFromCache: Boolean,
    val errorMessage: String? = null
)

/**
 * Persistence contract for caching the filtered Gemini model list and fetch timestamp.
 * Apps using DataStore can pass a lightweight adapter; apps using SharedPreferences can use
 * [SharedPrefsGeminiModelCacheStore].
 */
interface StcGeminiModelCacheStore {
    suspend fun getCachedJson(): String?
    suspend fun getLastFetchedAt(): Long
    suspend fun saveCache(json: String, fetchedAtMillis: Long)
}

class SharedPrefsGeminiModelCacheStore(
    context: Context,
    prefsName: String = "stc_gemini_models_cache"
) : StcGeminiModelCacheStore {
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override suspend fun getCachedJson(): String? = prefs.getString(KEY_JSON, null)

    override suspend fun getLastFetchedAt(): Long = prefs.getLong(KEY_FETCHED_AT, 0L)

    override suspend fun saveCache(json: String, fetchedAtMillis: Long) {
        prefs.edit()
            .putString(KEY_JSON, json)
            .putLong(KEY_FETCHED_AT, fetchedAtMillis)
            .apply()
    }

    private companion object {
        const val KEY_JSON = "models_json"
        const val KEY_FETCHED_AT = "last_fetched_at"
    }
}

/**
 * Pure, dependency-free parsing, filtering, sorting, and cache serialisation for Gemini `/v1beta/models`.
 */
object StcGeminiModelCatalog {

    private val excludedNameTokens = listOf(
        "tts",
        "image",
        "live",
        "transcribe",
        "embedding",
        "robotics",
        "imagen",
        "veo",
        "aqa"
    )

    private val versionRegex = Regex("""gemini-(\d+)(?:\.(\d+))?""", RegexOption.IGNORE_CASE)
    private val datedSnapshotRegex = Regex("""-(\d{3}|\d{2}-\d{2}|\d{4})$""")

    fun fallbackModels(
        profile: StcGeminiModelProfile = StcGeminiModelProfile.EXTRACTION,
        preferredDefaultId: String? = null
    ): List<StcGeminiModelInfo> {
        val base = mutableListOf(
            StcGeminiModelInfo(
                id = "gemini-2.5-flash",
                displayName = "Gemini 2.5 Flash",
                description = "Fast, balanced model suited to structured extraction and general tasks.",
                thinking = true
            ),
            StcGeminiModelInfo(
                id = "gemini-2.5-flash-lite",
                displayName = "Gemini 2.5 Flash-Lite",
                description = "Ultra-low-cost, low-latency model for quick extraction tasks."
            ),
            StcGeminiModelInfo(
                id = "gemini-2.5-pro",
                displayName = "Gemini 2.5 Pro",
                description = "Higher-reasoning model for complex clues, wordplay, and multi-step analysis.",
                thinking = true
            )
        )
        val cleanedDefault = preferredDefaultId?.trim()?.removePrefix("models/")?.trim()
        if (!cleanedDefault.isNullOrBlank() && base.none { it.id.equals(cleanedDefault, ignoreCase = true) }) {
            base.add(
                0,
                StcGeminiModelInfo(
                    id = cleanedDefault,
                    displayName = formatFallbackDisplayName(cleanedDefault),
                    description = "Configured default model for this app."
                )
            )
        }
        return sortAndTagRecommended(base, profile = profile, preferredDefaultId = cleanedDefault)
    }

    /**
     * Parses a raw `/v1beta/models` page response, strips the `models/` prefix,
     * filters to `generateContent` text/extraction models, and returns `(models, nextPageToken)`.
     */
    fun parseAndFilterPage(rawJson: String): Pair<List<StcGeminiModelInfo>, String?> {
        val root = MiniJson.parse(rawJson) as? Map<*, *> ?: return emptyList<StcGeminiModelInfo>() to null
        val nextPageToken = (root["nextPageToken"] as? String)?.takeIf { it.isNotBlank() }
        val rawModels = root["models"] as? List<*> ?: return emptyList<StcGeminiModelInfo>() to nextPageToken

        val filtered = rawModels.mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            val rawName = obj["name"] as? String ?: return@mapNotNull null
            val strippedId = rawName.removePrefix("models/").trim()
            if (strippedId.isBlank()) return@mapNotNull null

            val methods = (obj["supportedGenerationMethods"] as? List<*>)
                ?.mapNotNull { it as? String }
                ?: emptyList()
            val supportsGenerateContent = methods.any { it.equals("generateContent", ignoreCase = true) }
            if (!supportsGenerateContent) return@mapNotNull null

            val lowerId = strippedId.lowercase()
            if (excludedNameTokens.any { token -> lowerId.contains(token) }) {
                return@mapNotNull null
            }

            val displayName = (obj["displayName"] as? String)?.trim().orEmpty().ifBlank { strippedId }
            val description = (obj["description"] as? String)?.trim().orEmpty()
            val thinking = obj["thinking"] as? Boolean == true

            StcGeminiModelInfo(
                id = strippedId,
                displayName = displayName,
                description = description,
                thinking = thinking,
                isRecommended = false
            )
        }
        return filtered to nextPageToken
    }

    fun parseFilterAndSort(
        rawJson: String,
        profile: StcGeminiModelProfile = StcGeminiModelProfile.EXTRACTION,
        preferredDefaultId: String? = null
    ): List<StcGeminiModelInfo> {
        val (entries, _) = parseAndFilterPage(rawJson)
        return sortAndTagRecommended(entries, profile = profile, preferredDefaultId = preferredDefaultId)
    }

    /**
     * Sorts models according to [profile] and tags the top match with [StcGeminiModelInfo.isRecommended].
     */
    fun sortAndTagRecommended(
        models: List<StcGeminiModelInfo>,
        profile: StcGeminiModelProfile = StcGeminiModelProfile.EXTRACTION,
        preferredDefaultId: String? = null
    ): List<StcGeminiModelInfo> {
        if (models.isEmpty()) return emptyList()

        val cleanedDefault = preferredDefaultId?.trim()?.removePrefix("models/")?.trim()?.lowercase()
        val unique = models.distinctBy { it.id.lowercase() }

        val sorted = unique.sortedWith(
            compareBy<StcGeminiModelInfo>(
                { priorityTier(it, profile, cleanedDefault) },
                { -extractVersionScore(it.id) },
                { if (isPreviewOrExperimental(it.id)) 1 else 0 },
                { if (datedSnapshotRegex.containsMatchIn(it.id)) 1 else 0 },
                {
                    if (profile == StcGeminiModelProfile.REASONING) {
                        if (it.thinking) 0 else 1
                    } else {
                        if (it.id.contains("lite", ignoreCase = true)) 1 else 0
                    }
                },
                { it.id.lowercase() }
            )
        )

        return sorted.mapIndexed { index, model ->
            model.copy(isRecommended = index == 0)
        }
    }

    fun encodeCache(models: List<StcGeminiModelInfo>): String {
        val sb = StringBuilder()
        sb.append('[')
        models.forEachIndexed { idx, m ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"id\":").append(MiniJson.quote(m.id)).append(',')
            sb.append("\"displayName\":").append(MiniJson.quote(m.displayName)).append(',')
            sb.append("\"description\":").append(MiniJson.quote(m.description)).append(',')
            sb.append("\"thinking\":").append(m.thinking)
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeCache(
        cachedJson: String?,
        profile: StcGeminiModelProfile = StcGeminiModelProfile.EXTRACTION,
        preferredDefaultId: String? = null
    ): List<StcGeminiModelInfo> {
        if (cachedJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = MiniJson.parse(cachedJson) as? List<*> ?: return emptyList()
            val parsed = arr.mapNotNull { item ->
                val obj = item as? Map<*, *> ?: return@mapNotNull null
                val id = (obj["id"] as? String)?.trim().orEmpty()
                if (id.isBlank()) return@mapNotNull null
                val displayName = (obj["displayName"] as? String)?.trim().orEmpty().ifBlank { id }
                val description = (obj["description"] as? String)?.trim().orEmpty()
                val thinking = obj["thinking"] as? Boolean == true
                StcGeminiModelInfo(
                    id = id,
                    displayName = displayName,
                    description = description,
                    thinking = thinking
                )
            }
            if (parsed.isEmpty()) emptyList()
            else sortAndTagRecommended(parsed, profile = profile, preferredDefaultId = preferredDefaultId)
        }.getOrDefault(emptyList())
    }

    private fun priorityTier(
        model: StcGeminiModelInfo,
        profile: StcGeminiModelProfile,
        cleanedDefault: String?
    ): Int {
        val lower = model.id.lowercase()
        val isFlash = lower.contains("flash")
        val isLite = lower.contains("lite")
        val isPro = lower.contains("pro")
        val isPreview = isPreviewOrExperimental(lower)

        return when (profile) {
            StcGeminiModelProfile.EXTRACTION -> when {
                cleanedDefault != null && lower == cleanedDefault -> 0
                isFlash && !isPreview -> 1
                isFlash -> 2
                isPro && !isPreview -> 3
                isPro -> 4
                else -> 5
            }
            StcGeminiModelProfile.REASONING -> when {
                cleanedDefault != null && lower == cleanedDefault -> 0
                (isFlash && !isLite && model.thinking && !isPreview) -> 1
                (isPro && !isPreview) -> 2
                (isFlash && !isLite && !isPreview) -> 3
                (isPro || (isFlash && model.thinking)) -> 4
                isFlash -> 5
                else -> 6
            }
        }
    }

    private fun isPreviewOrExperimental(id: String): Boolean {
        val lower = id.lowercase()
        return lower.contains("preview") || lower.contains("exp") || lower.contains("alpha") || lower.contains("beta")
    }

    private fun extractVersionScore(id: String): Int {
        val match = versionRegex.find(id) ?: return 0
        val major = match.groupValues.getOrNull(1)?.toIntOrNull() ?: 0
        val minor = match.groupValues.getOrNull(2)?.toIntOrNull() ?: 0
        return major * 100 + minor
    }

    private fun formatFallbackDisplayName(modelId: String): String =
        modelId.split('-').joinToString(" ") { part ->
            part.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
        }
}

/**
 * Fetches available Gemini models from `GET https://generativelanguage.googleapis.com/v1beta/models`
 * using the user's BYOK key, with 24-hour caching and offline fallback.
 */
class StcGeminiModelFetcher(
    private val cacheStore: StcGeminiModelCacheStore,
    private val profile: StcGeminiModelProfile = StcGeminiModelProfile.EXTRACTION,
    private val preferredDefaultId: String? = null
) {
    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        private const val TIMEOUT_MS = 10_000
        private const val MAX_PAGES = 5
        const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L // 24 hours
    }

    suspend fun loadModels(apiKey: String?, forceRefresh: Boolean = false): StcGeminiModelsLoadResult {
        val cachedModels = StcGeminiModelCatalog.decodeCache(
            cachedJson = cacheStore.getCachedJson(),
            profile = profile,
            preferredDefaultId = preferredDefaultId
        )
        val lastFetchedAt = cacheStore.getLastFetchedAt()
        val now = System.currentTimeMillis()
        val isCacheFresh = cachedModels.isNotEmpty() && lastFetchedAt > 0L && (now - lastFetchedAt) < CACHE_TTL_MS

        if (!forceRefresh && isCacheFresh) {
            return StcGeminiModelsLoadResult(
                models = cachedModels,
                lastFetchedAt = lastFetchedAt,
                isFromCache = true
            )
        }

        val fallback = StcGeminiModelCatalog.fallbackModels(profile = profile, preferredDefaultId = preferredDefaultId)
        val trimmedKey = apiKey?.trim().orEmpty()
        if (trimmedKey.isBlank()) {
            return StcGeminiModelsLoadResult(
                models = cachedModels.ifEmpty { fallback },
                lastFetchedAt = lastFetchedAt,
                isFromCache = cachedModels.isNotEmpty(),
                errorMessage = if (forceRefresh) "Save a Gemini API key first to fetch live models." else null
            )
        }

        return fetchFromApi(trimmedKey).fold(
            onSuccess = { fetched ->
                val resolved = if (fetched.isNotEmpty()) fetched else fallback
                if (fetched.isNotEmpty()) {
                    cacheStore.saveCache(
                        json = StcGeminiModelCatalog.encodeCache(resolved),
                        fetchedAtMillis = now
                    )
                }
                StcGeminiModelsLoadResult(
                    models = resolved,
                    lastFetchedAt = if (fetched.isNotEmpty()) now else lastFetchedAt,
                    isFromCache = false,
                    errorMessage = if (fetched.isEmpty()) "No compatible text models returned; showing default list." else null
                )
            },
            onFailure = { error ->
                StcGeminiModelsLoadResult(
                    models = cachedModels.ifEmpty { fallback },
                    lastFetchedAt = lastFetchedAt,
                    isFromCache = cachedModels.isNotEmpty(),
                    errorMessage = formatErrorMessage(error)
                )
            }
        )
    }

    private suspend fun fetchFromApi(apiKey: String): Result<List<StcGeminiModelInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val collected = mutableListOf<StcGeminiModelInfo>()
                var pageToken: String? = null
                var pages = 0

                do {
                    val urlString = buildString {
                        append(BASE_URL)
                        append("?pageSize=100")
                        if (!pageToken.isNullOrBlank()) {
                            append("&pageToken=")
                            append(URLEncoder.encode(pageToken, "UTF-8"))
                        }
                    }

                    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                        connectTimeout = TIMEOUT_MS
                        readTimeout = TIMEOUT_MS
                        requestMethod = "GET"
                        setRequestProperty("Accept", "application/json")
                        setRequestProperty("x-goog-api-key", apiKey)
                    }

                    try {
                        val code = conn.responseCode
                        if (code != HttpURLConnection.HTTP_OK) {
                            val errBody = runCatching {
                                conn.errorStream?.bufferedReader()?.readText().orEmpty()
                            }.getOrDefault("")
                            throw ApiHttpException(code, errBody)
                        }
                        val body = conn.inputStream.bufferedReader().readText()
                        val (pageModels, nextToken) = StcGeminiModelCatalog.parseAndFilterPage(body)
                        collected.addAll(pageModels)
                        pageToken = nextToken
                        pages++
                    } finally {
                        conn.disconnect()
                    }
                } while (!pageToken.isNullOrBlank() && pages < MAX_PAGES)

                StcGeminiModelCatalog.sortAndTagRecommended(
                    models = collected,
                    profile = profile,
                    preferredDefaultId = preferredDefaultId
                )
            }
        }

    private fun formatErrorMessage(error: Throwable): String = when (error) {
        is ApiHttpException -> when (error.statusCode) {
            400, 401, 403 -> "Could not load models (HTTP ${error.statusCode}). Please check your Gemini API key."
            429 -> "Gemini API rate limit reached. Showing cached models."
            else -> "Could not refresh models (HTTP ${error.statusCode}). Showing cached list."
        }
        is java.io.IOException -> "Offline or network unavailable. Showing cached models."
        else -> "Could not refresh models. Showing cached list."
    }

    private class ApiHttpException(val statusCode: Int, val body: String) :
        Exception("HTTP $statusCode: $body")
}

/**
 * Minimal, zero-dependency RFC 8259 JSON parser/quoter so [StcGeminiModelCatalog] works identically
 * on Android and pure JVM unit tests without extra library dependencies.
 */
internal object MiniJson {
    fun quote(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (c in value) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c < ' ') {
                    sb.append(String.format("\\u%04x", c.code))
                } else {
                    sb.append(c)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    fun parse(input: String): Any? = Parser(input).parseValue()

    private class Parser(private val s: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= s.length) return null
            return when (s[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < s.length && s[pos] == '}') {
                pos++
                return map
            }
            while (pos < s.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                if (pos < s.length && s[pos] == ':') pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < s.length && s[pos] == ',') {
                    pos++
                } else {
                    if (pos < s.length && s[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < s.length && s[pos] == ']') {
                pos++
                return list
            }
            while (pos < s.length) {
                list.add(parseValue())
                skipWhitespace()
                if (pos < s.length && s[pos] == ',') {
                    pos++
                } else {
                    if (pos < s.length && s[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            if (pos < s.length && s[pos] == '"') pos++
            val sb = StringBuilder()
            while (pos < s.length) {
                val c = s[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> if (pos < s.length) {
                        when (val esc = s[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> if (pos + 4 <= s.length) {
                                val hex = s.substring(pos, pos + 4)
                                pos += 4
                                hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun parseLiteral(literal: String, result: Any?): Any? {
            if (s.startsWith(literal, pos)) {
                pos += literal.length
                return result
            }
            error("Unexpected token at $pos")
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < s.length && s[pos] in "-+0123456789.eE") pos++
            val token = s.substring(start, pos)
            return token.toLongOrNull() ?: token.toDoubleOrNull() ?: 0
        }

        private fun skipWhitespace() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }
    }
}
