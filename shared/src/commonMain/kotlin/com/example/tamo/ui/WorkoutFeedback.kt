package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

@Stable
internal class WorkoutFeedback(private val haptic: HapticFeedback) {
    fun setCompleted(hapticsEnabled: Boolean) {
        if (hapticsEnabled) {
            runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }
    }

    fun restFinished(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (hapticsEnabled) {
            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
        }
        if (soundEnabled) {
            runCatching { playWorkoutBeep() }
        }
    }
}

@Composable
internal fun rememberWorkoutFeedback(): WorkoutFeedback {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) { WorkoutFeedback(haptic) }
}

internal expect fun playWorkoutBeep()
