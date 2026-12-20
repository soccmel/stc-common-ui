package com.stc.common.ui

import com.stc.common.ui.gemini.StcGeminiModelCatalog
import com.stc.common.ui.gemini.StcGeminiModelInfo
import com.stc.common.ui.gemini.StcGeminiModelProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StcGeminiModelCatalogTest {

    @Test
    fun parseFilterAndSortStripsPrefixAndExcludesNonTextModels() {
        val raw = """
            {
              "models": [
                {
                  "name": "models/gemini-2.5-pro",
                  "displayName": "Gemini 2.5 Pro",
                  "description": "High reasoning \"pro\" model",
                  "supportedGenerationMethods": ["generateContent", "countTokens"],
                  "thinking": true
                },
                {
                  "name": "models/gemini-2.5-flash",
                  "displayName": "Gemini 2.5 Flash",
                  "description": "Fast & cost-effective",
                  "supportedGenerationMethods": ["generateContent"],
                  "thinking": true
                },
                {
                  "name": "models/gemini-2.5-flash-lite",
                  "displayName": "Gemini 2.5 Flash-Lite",
                  "description": "Lightweight extraction",
                  "supportedGenerationMethods": ["generateContent"],
                  "thinking": false
                },
                {
                  "name": "models/gemini-2.5-flash-preview-tts",
                  "displayName": "TTS",
                  "supportedGenerationMethods": ["generateContent"]
                },
                {
                  "name": "models/gemini-2.5-flash-image",
                  "displayName": "Image",
                  "supportedGenerationMethods": ["generateContent"]
                },
                {
                  "name": "models/gemini-2.0-flash-live-001",
                  "displayName": "Live",
                  "supportedGenerationMethods": ["generateContent"]
                },
                {
                  "name": "models/gemini-2.5-transcribe",
                  "displayName": "Transcribe",
                  "supportedGenerationMethods": ["generateContent"]
                },
                {
                  "name": "models/text-embedding-004",
                  "displayName": "Embedding",
                  "supportedGenerationMethods": ["embedContent"]
                },
                {
                  "name": "models/gemini-robotics-er-1.5",
                  "displayName": "Robotics",
                  "supportedGenerationMethods": ["generateContent"]
                }
              ]
            }
        """.trimIndent()

        val extraction = StcGeminiModelCatalog.parseFilterAndSort(raw, profile = StcGeminiModelProfile.EXTRACTION)
        assertEquals(listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.5-pro"), extraction.map { it.id })
        assertTrue(extraction[0].isRecommended)
        assertFalse(extraction[1].isRecommended)
        assertTrue(extraction[0].thinking)
        assertEquals("High reasoning \"pro\" model", extraction[2].description)

        val reasoning = StcGeminiModelCatalog.parseFilterAndSort(raw, profile = StcGeminiModelProfile.REASONING)
        assertEquals(listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.5-flash-lite"), reasoning.map { it.id })
        assertTrue(reasoning[0].isRecommended)
    }

    @Test
    fun cacheRoundTripsCleanly() {
        val fallback = StcGeminiModelCatalog.fallbackModels(
            profile = StcGeminiModelProfile.EXTRACTION,
            preferredDefaultId = "gemini-3.6-flash"
        )
        val encoded = StcGeminiModelCatalog.encodeCache(fallback)
        val decoded = StcGeminiModelCatalog.decodeCache(
            cachedJson = encoded,
            profile = StcGeminiModelProfile.EXTRACTION,
            preferredDefaultId = "gemini-3.6-flash"
        )

        assertEquals(fallback.map { it.id }, decoded.map { it.id })
        assertEquals("gemini-3.6-flash", decoded.first().id)
        assertTrue(decoded.first().isRecommended)
    }
}
