package com.example.tamo.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity

@Composable
internal actual fun rememberSystemNavigationMode(): SystemNavigationMode {
    val density = LocalDensity.current
    val nav = WindowInsets.navigationBars
    val taps = WindowInsets.tappableElement
    val navBottom = nav.getBottom(density)
    val navSide = maxOf(nav.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr), nav.getRight(density, androidx.compose.ui.unit.LayoutDirection.Ltr))
    val tapBottom = taps.getBottom(density)
    val tapSide = maxOf(taps.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr), taps.getRight(density, androidx.compose.ui.unit.LayoutDirection.Ltr))
    return when {
        navBottom > 0 -> if (tapBottom * 2 >= navBottom) SystemNavigationMode.Buttons else SystemNavigationMode.Gesture
        navSide > 0 && tapSide > 0 -> SystemNavigationMode.Buttons
        else -> SystemNavigationMode.Unknown
    }
}
