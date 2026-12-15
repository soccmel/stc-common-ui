package com.stc.common.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class StcThemePalette(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    INK_AND_DUSK(
        id = "ink_and_dusk",
        displayName = "Ink & Dusk",
        subtitle = "Deep slate navy dark theme (default)"
    ),
    SLATE_LIGHT(
        id = "slate_light",
        displayName = "Slate Light",
        subtitle = "Crisp cool-slate daylight theme"
    );

    companion object {
        fun fromId(id: String?): StcThemePalette =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: INK_AND_DUSK
    }
}

@Immutable
data class StcColors(
    val isLight: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceContainer: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val brandBordeaux: Color,
    val destructive: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val outline: Color,
    val outlineVariant: Color,
    val verifiedGreen: Color,
    val amber: Color
)

/** Deep STC Suite brand colours for the 3-dot signature mark and launcher dots. */
val StcBrandDotBlue = Color(0xFF3D5E87)
val StcBrandDotBordeaux = Color(0xFF9E2A33)

val InkAndDuskColors = StcColors(
    isLight = false,
    background = Color(0xFF14171C),
    surface = Color(0xFF1C2028),
    surfaceVariant = Color(0xFF262C36),
    surfaceContainer = Color(0xFF171A20),
    accent = Color(0xFF6E9BC8),
    onAccent = Color(0xFF10151C),
    accentContainer = Color(0xFF1E2D3D),
    onAccentContainer = Color(0xFFD3E4F5),
    secondary = Color(0xFF5D7B9F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF1D2A3A),
    onSecondaryContainer = Color(0xFFD3E4FF),
    brandBordeaux = Color(0xFFC84B52),
    destructive = Color(0xFFD65B62),
    textPrimary = Color(0xFFE6EBF2),
    textSecondary = Color(0xFF939EAD),
    outline = Color(0xFF475060),
    outlineVariant = Color(0xFF272D38),
    verifiedGreen = Color(0xFF58A882),
    amber = Color(0xFFE0B45C)
)

val SlateLightColors = StcColors(
    isLight = true,
    background = Color(0xFFF2F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE5EBF3),
    surfaceContainer = Color(0xFFEAF0F7),
    accent = Color(0xFF2B527E),
    onAccent = Color(0xFFFFFFFF),
    accentContainer = Color(0xFFD8E5F4),
    onAccentContainer = Color(0xFF152940),
    secondary = Color(0xFF476282),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E8F2),
    onSecondaryContainer = Color(0xFF1A293B),
    brandBordeaux = Color(0xFF9E2A33),
    destructive = Color(0xFFB3323C),
    textPrimary = Color(0xFF141D29),
    textSecondary = Color(0xFF546275),
    outline = Color(0xFF8393A8),
    outlineVariant = Color(0xFFD2DCE8),
    verifiedGreen = Color(0xFF2E7D5B),
    amber = Color(0xFFB57F1A)
)

fun stcPaletteColors(palette: StcThemePalette): StcColors = when (palette) {
    StcThemePalette.INK_AND_DUSK -> InkAndDuskColors
    StcThemePalette.SLATE_LIGHT -> SlateLightColors
}

val LocalStcColors = staticCompositionLocalOf { InkAndDuskColors }

object StcThemeTokens {
    val colors: StcColors
        @Composable get() = LocalStcColors.current
}
