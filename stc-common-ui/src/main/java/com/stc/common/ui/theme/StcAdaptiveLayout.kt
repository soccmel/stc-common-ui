package com.stc.common.ui.theme

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class StcFormFactor {
    /** Standard phone portrait (width < 600dp, height >= 480dp) */
    PHONE_PORTRAIT,
    /** Phone landscape (height < 480dp, width > height) */
    PHONE_LANDSCAPE,
    /** Tablet portrait (width >= 600dp, height >= width) */
    TABLET_PORTRAIT,
    /** Tablet landscape (width >= 600dp && width > height) */
    TABLET_LANDSCAPE
}

data class StcWindowInfo(
    val widthDp: Dp,
    val heightDp: Dp,
    val formFactor: StcFormFactor,
    val hasHardwareKeyboard: Boolean
) {
    val isPhonePortrait: Boolean get() = formFactor == StcFormFactor.PHONE_PORTRAIT
    val isPhoneLandscape: Boolean get() = formFactor == StcFormFactor.PHONE_LANDSCAPE
    val isTabletPortrait: Boolean get() = formFactor == StcFormFactor.TABLET_PORTRAIT
    val isTabletLandscape: Boolean get() = formFactor == StcFormFactor.TABLET_LANDSCAPE
    val isLandscapeSplit: Boolean get() = isPhoneLandscape || isTabletLandscape
    val isTablet: Boolean get() = isTabletPortrait || isTabletLandscape
}

object StcAdaptiveLayout {

    fun classify(widthDp: Int, heightDp: Int): StcFormFactor {
        return when {
            heightDp < 480 && widthDp > heightDp -> StcFormFactor.PHONE_LANDSCAPE
            widthDp >= 600 && widthDp > heightDp -> StcFormFactor.TABLET_LANDSCAPE
            widthDp >= 600 -> StcFormFactor.TABLET_PORTRAIT
            else -> StcFormFactor.PHONE_PORTRAIT
        }
    }

    @Composable
    fun rememberWindowInfo(): StcWindowInfo {
        val config = LocalConfiguration.current
        val w = config.screenWidthDp
        val h = config.screenHeightDp
        val hasHwKeyboard = config.keyboard == Configuration.KEYBOARD_QWERTY &&
            config.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
        return StcWindowInfo(
            widthDp = w.dp,
            heightDp = h.dp,
            formFactor = classify(w, h),
            hasHardwareKeyboard = hasHwKeyboard
        )
    }
}
