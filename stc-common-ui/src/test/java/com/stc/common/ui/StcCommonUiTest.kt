package com.stc.common.ui

import androidx.compose.ui.graphics.Color
import com.stc.common.ui.theme.InkAndDuskColors
import com.stc.common.ui.theme.SlateLightColors
import com.stc.common.ui.theme.StcAdaptiveLayout
import com.stc.common.ui.theme.StcBrandDotBlue
import com.stc.common.ui.theme.StcBrandDotBordeaux
import com.stc.common.ui.theme.StcFormFactor
import com.stc.common.ui.theme.StcThemePalette
import com.stc.common.ui.theme.stcPaletteColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StcCommonUiTest {

    @Test
    fun paletteLookupDefaultsToInkAndDusk() {
        assertEquals(StcThemePalette.INK_AND_DUSK, StcThemePalette.fromId(null))
        assertEquals(StcThemePalette.INK_AND_DUSK, StcThemePalette.fromId("unknown"))
        assertEquals(StcThemePalette.SLATE_LIGHT, StcThemePalette.fromId("slate_light"))
        assertEquals(StcThemePalette.INK_AND_DUSK, StcThemePalette.fromId("INK_AND_DUSK"))
    }

    @Test
    fun officialStcPaletteTokensMatchSpecification() {
        val dark = stcPaletteColors(StcThemePalette.INK_AND_DUSK)
        val light = stcPaletteColors(StcThemePalette.SLATE_LIGHT)

        assertFalse(dark.isLight)
        assertEquals(Color(0xFF14171C), dark.background)
        assertEquals(Color(0xFF6E9BC8), dark.accent)
        assertEquals(Color(0xFFC84B52), dark.brandBordeaux)

        assertTrue(light.isLight)
        assertEquals(Color(0xFFF2F5F9), light.background)
        assertEquals(Color(0xFFFFFFFF), light.surface)
        assertEquals(Color(0xFF2B527E), light.accent)
        assertEquals(Color(0xFF9E2A33), light.brandBordeaux)

        assertEquals(Color(0xFF3D5E87), StcBrandDotBlue)
        assertEquals(Color(0xFF9E2A33), StcBrandDotBordeaux)
    }

    @Test
    fun adaptiveLayoutClassifiesPhoneAndTabletFormFactors() {
        assertEquals(StcFormFactor.PHONE_PORTRAIT, StcAdaptiveLayout.classify(412, 915))
        assertEquals(StcFormFactor.PHONE_LANDSCAPE, StcAdaptiveLayout.classify(915, 412))
        assertEquals(StcFormFactor.TABLET_PORTRAIT, StcAdaptiveLayout.classify(800, 1280))
        assertEquals(StcFormFactor.TABLET_LANDSCAPE, StcAdaptiveLayout.classify(1280, 800))
    }
}
