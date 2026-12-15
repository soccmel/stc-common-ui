# STC Common UI (`com.stc.common:stc-common-ui`)

Shared Android Jetpack Compose + Material 3 design system and XML icon colour tokens for the STC Suite (`com.stc.sudoku`, `com.stc.cryptic`, `com.stc.player`, `com.stc.journey`, etc.).

## What's Included
- **Unified Palettes & Theme (`com.stc.common.ui.theme`):**
  - `StcThemePalette` (`INK_AND_DUSK` default dark, `SLATE_LIGHT` light)
  - `StcColors`, `InkAndDuskColors`, `SlateLightColors`, `LocalStcColors`, `StcThemeTokens`
  - `StcTheme` composable (wires Material 3 `ColorScheme` + status/navigation bar appearance)
  - `StcAdaptiveLayout` (`PHONE_PORTRAIT`, `PHONE_LANDSCAPE`, `TABLET_PORTRAIT`, `TABLET_LANDSCAPE`)
- **Shared Components (`com.stc.common.ui.components`):**
  - `StcSignatureMark` — quiet 3-letter (`S` `T` `C`) + 3-dot colophon (`#3D5E87` · `#9E2A33` · `#3D5E87`)
  - `StcDialog` — non-swipe-to-dismiss modal dialog with `.safeDrawingPadding()`, explicit `Close` (`×`) button, scrollable body, and optional pinned footer
- **Shared XML Icon & Brand Resources:**
  - `res/values/stc_colors.xml` (`@color/stc_icon_bg`, `@color/stc_icon_bezel`, `@color/stc_icon_grid`, `@color/stc_dot_blue`, `@color/stc_dot_bordeaux`, etc.)
  - `res/drawable/stc_launcher_background.xml` (solid `#182230` adaptive launcher background)

## Consuming in an STC App (Gradle Composite Build)

1. In the consuming app's `settings.gradle.kts`, add:
   ```kotlin
   includeBuild("../stc-common-ui")
   ```
2. In the consuming app's `app/build.gradle.kts`, add:
   ```kotlin
   dependencies {
       implementation("com.stc.common:stc-common-ui:1.0.0")
   }
   ```
3. Wrap your app UI in `StcTheme(palette = ...)`, place `StcSignatureMark()` in your Library/Settings footer, and reference `@color/stc_icon_bezel` / `@drawable/stc_launcher_background` in your adaptive icon XMLs.

## Building & Testing

```bash
./gradlew testDebugUnitTest assembleRelease
```
