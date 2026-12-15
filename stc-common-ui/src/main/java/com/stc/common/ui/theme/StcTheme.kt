package com.stc.common.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun StcTheme(
    palette: StcThemePalette = StcThemePalette.INK_AND_DUSK,
    typography: Typography = MaterialTheme.typography,
    content: @Composable () -> Unit
) {
    val colors = stcPaletteColors(palette)
    val colorScheme = if (colors.isLight) {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentContainer,
            onPrimaryContainer = colors.onAccentContainer,
            secondary = colors.secondary,
            onSecondary = colors.onSecondary,
            secondaryContainer = colors.secondaryContainer,
            onSecondaryContainer = colors.onSecondaryContainer,
            tertiary = colors.brandBordeaux,
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFF8E4E6),
            onTertiaryContainer = Color(0xFF4A1219),
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceVariant,
            onSurfaceVariant = colors.textSecondary,
            surfaceContainer = colors.surfaceContainer,
            surfaceContainerLowest = colors.surface,
            surfaceContainerLow = colors.surface,
            surfaceContainerHigh = colors.surfaceVariant,
            surfaceContainerHighest = colors.surfaceVariant,
            outline = colors.outline,
            outlineVariant = colors.outlineVariant,
            error = colors.destructive,
            onError = Color.White,
            errorContainer = Color(0xFFFCE8EA),
            onErrorContainer = Color(0xFF5C1118),
            inverseSurface = Color(0xFF141D29),
            inverseOnSurface = Color(0xFFF2F5F9),
            inversePrimary = Color(0xFF8AB4DF)
        )
    } else {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentContainer,
            onPrimaryContainer = colors.onAccentContainer,
            secondary = colors.secondary,
            onSecondary = colors.onSecondary,
            secondaryContainer = colors.secondaryContainer,
            onSecondaryContainer = colors.onSecondaryContainer,
            tertiary = colors.brandBordeaux,
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFF3B1A20),
            onTertiaryContainer = Color(0xFFFFD9DC),
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceVariant,
            onSurfaceVariant = colors.textSecondary,
            surfaceContainer = colors.surfaceContainer,
            surfaceContainerLowest = colors.surface,
            surfaceContainerLow = colors.surface,
            surfaceContainerHigh = colors.surfaceVariant,
            surfaceContainerHighest = colors.surfaceVariant,
            outline = colors.outline,
            outlineVariant = colors.outlineVariant,
            error = colors.destructive,
            onError = Color.White,
            errorContainer = Color(0xFF44181E),
            onErrorContainer = Color(0xFFFFD9DC),
            inverseSurface = Color(0xFFE6EBF2),
            inverseOnSurface = Color(0xFF14171C),
            inversePrimary = Color(0xFF2B527E)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = colors.isLight
                insetsController.isAppearanceLightNavigationBars = colors.isLight
            }
        }
    }

    CompositionLocalProvider(LocalStcColors provides colors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
