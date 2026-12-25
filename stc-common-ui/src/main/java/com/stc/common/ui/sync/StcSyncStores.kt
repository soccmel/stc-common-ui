package com.stc.common.ui.sync

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Provides a clean, human-readable device label for sync metadata (e.g. "Pixel 9", "Galaxy Tab S9").
 */
object StcDeviceIdentity {
    fun defaultDeviceName(): String {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        if (model.isBlank()) return manufacturer.ifBlank { "Android Device" }
        if (manufacturer.isBlank() || model.startsWith(manufacturer, ignoreCase = true)) {
            return model.replaceFirstChar { it.uppercaseChar() }
        }
        val cleanMan = manufacturer.replaceFirstChar { it.uppercaseChar() }
        return "$cleanMan $model"
    }
}

/**
 * Stored pending sync conflict for a single item (e.g. a Sudoku or Cryptic puzzle).
 * Preserves the exact remote JSON payload so neither device's work is overwritten until the user decides.
 */
data class StcPendingConflict(
    val itemId: String,
    val remotePayloadJson: String,
    val remoteModifiedTime: String = "",
    val remoteDeviceName: String = "",
    val remoteRevision: Long = 0L,
    val remoteLastModified: Long = 0L,
    val detectedAt: Long = System.currentTimeMillis()
)

/**
 * A local pre-sync / pre-resolution snapshot stored as a safety net (Layer 4).
 */
data class StcSyncSnapshot(
    val id: String,
    val itemId: String,
    val payloadJson: String,
    val savedAt: Long,
    val revision: Long = 0L,
    val deviceName: String = "",
    val reason: String = "",
    val summary: String = ""
)

/**
 * Persistent, reactive store for unresolved cross-device conflicts.
 * Each STC app instantiates this with its own [prefsName] to keep storage isolated.
 */
class StcPendingConflictStore(
    context: Context,
    prefsName: String
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val _conflicts = MutableStateFlow(loadAllInternal())
    val conflicts: StateFlow<Map<String, StcPendingConflict>> = _conflicts.asStateFlow()

    @Synchronized
    fun putConflict(conflict: StcPendingConflict) {
        val map = _conflicts.value.toMutableMap()
        map[conflict.itemId] = conflict
        persistInternal(map)
        _conflicts.value = map.toMap()
    }

    @Synchronized
    fun getConflict(itemId: String): StcPendingConflict? = _conflicts.value[itemId]

    @Synchronized
    fun clearConflict(itemId: String) {
        val current = _conflicts.value
        if (itemId !in current) return
        val map = current.toMutableMap()
        map.remove(itemId)
        persistInternal(map)
        _conflicts.value = map.toMap()
    }

    @Synchronized
    fun clearAll() {
        prefs.edit().clear().apply()
        _conflicts.value = emptyMap()
    }

    private fun loadAllInternal(): Map<String, StcPendingConflict> {
        val raw = prefs.getString(KEY_CONFLICTS, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, StcPendingConflict>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val obj = root.optJSONObject(id) ?: continue
                val payload = obj.optString("remotePayloadJson", "")
                if (payload.isBlank()) continue
                result[id] = StcPendingConflict(
                    itemId = id,
                    remotePayloadJson = payload,
                    remoteModifiedTime = obj.optString("remoteModifiedTime", ""),
                    remoteDeviceName = obj.optString("remoteDeviceName", ""),
                    remoteRevision = obj.optLong("remoteRevision", 0L),
                    remoteLastModified = obj.optLong("remoteLastModified", 0L),
                    detectedAt = obj.optLong("detectedAt", 0L)
                )
            }
            result.toMap()
        }.getOrDefault(emptyMap())
    }

    private fun persistInternal(map: Map<String, StcPendingConflict>) {
        val root = JSONObject()
        for ((id, c) in map) {
            val obj = JSONObject().apply {
                put("remotePayloadJson", c.remotePayloadJson)
                put("remoteModifiedTime", c.remoteModifiedTime)
                put("remoteDeviceName", c.remoteDeviceName)
                put("remoteRevision", c.remoteRevision)
                put("remoteLastModified", c.remoteLastModified)
                put("detectedAt", c.detectedAt)
            }
            root.put(id, obj)
        }
        prefs.edit().putString(KEY_CONFLICTS, root.toString()).apply()
    }

    companion object {
        private const val KEY_CONFLICTS = "pending_conflicts_v1"
    }
}

/**
 * Rolling local snapshot store (Layer 4 safety net).
 * Keeps up to [maxSnapshotsPerItem] pre-sync / pre-resolution snapshots per puzzle so the user
 * can always inspect and restore a previous board state if an unexpected overwrite happens.
 */
class StcSyncSnapshotStore(
    context: Context,
    prefsName: String,
    private val maxSnapshotsPerItem: Int = 5
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val _snapshotCounts = MutableStateFlow(loadCountsInternal())
    val snapshotCounts: StateFlow<Map<String, Int>> = _snapshotCounts.asStateFlow()

    @Synchronized
    fun saveSnapshot(
        itemId: String,
        payloadJson: String,
        revision: Long = 0L,
        deviceName: String = "",
        reason: String = "",
        summary: String = "",
        savedAt: Long = System.currentTimeMillis()
    ) {
        if (payloadJson.isBlank()) return
        val existing = getSnapshots(itemId).toMutableList()
        // Avoid duplicating consecutive identical snapshots
        if (existing.firstOrNull()?.payloadJson == payloadJson) {
            return
        }
        val entry = StcSyncSnapshot(
            id = UUID.randomUUID().toString(),
            itemId = itemId,
            payloadJson = payloadJson,
            savedAt = savedAt,
            revision = revision,
            deviceName = deviceName,
            reason = reason,
            summary = summary
        )
        existing.add(0, entry)
        val trimmed = existing.take(maxSnapshotsPerItem.coerceAtLeast(1))
        persistItemInternal(itemId, trimmed)
        val counts = _snapshotCounts.value.toMutableMap()
        counts[itemId] = trimmed.size
        _snapshotCounts.value = counts.toMap()
    }

    @Synchronized
    fun getSnapshots(itemId: String): List<StcSyncSnapshot> {
        val raw = prefs.getString(itemKey(itemId), null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val payload = obj.optString("payloadJson", "")
                    if (payload.isBlank()) continue
                    add(
                        StcSyncSnapshot(
                            id = obj.optString("id", "$itemId-$i"),
                            itemId = itemId,
                            payloadJson = payload,
                            savedAt = obj.optLong("savedAt", 0L),
                            revision = obj.optLong("revision", 0L),
                            deviceName = obj.optString("deviceName", ""),
                            reason = obj.optString("reason", ""),
                            summary = obj.optString("summary", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun removeSnapshots(itemId: String) {
        prefs.edit().remove(itemKey(itemId)).apply()
        val counts = _snapshotCounts.value.toMutableMap()
        if (counts.remove(itemId) != null) {
            _snapshotCounts.value = counts.toMap()
        }
    }

    @Synchronized
    fun clearAll() {
        prefs.edit().clear().apply()
        _snapshotCounts.value = emptyMap()
    }

    private fun persistItemInternal(itemId: String, snapshots: List<StcSyncSnapshot>) {
        val arr = JSONArray()
        for (s in snapshots) {
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("payloadJson", s.payloadJson)
                    put("savedAt", s.savedAt)
                    put("revision", s.revision)
                    put("deviceName", s.deviceName)
                    put("reason", s.reason)
                    put("summary", s.summary)
                }
            )
        }
        prefs.edit().putString(itemKey(itemId), arr.toString()).apply()
    }

    private fun loadCountsInternal(): Map<String, Int> {
        val result = mutableMapOf<String, Int>()
        for ((k, v) in prefs.all) {
            if (k.startsWith(KEY_PREFIX) && v is String) {
                val id = k.removePrefix(KEY_PREFIX)
                val count = runCatching { JSONArray(v).length() }.getOrDefault(0)
                if (count > 0) result[id] = count
            }
        }
        return result
    }

    private fun itemKey(itemId: String): String = "$KEY_PREFIX$itemId"

    companion object {
        private const val KEY_PREFIX = "snapshots_"
    }
}
