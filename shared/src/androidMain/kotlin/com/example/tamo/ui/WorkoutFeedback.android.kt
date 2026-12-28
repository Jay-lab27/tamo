package com.example.tamo.ui

import android.media.AudioManager
import android.media.ToneGenerator

internal actual fun playWorkoutBeep() {
    val generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
    try {
        generator.startTone(ToneGenerator.TONE_PROP_BEEP2, 240)
    } finally {
        // Defer release briefly or let GC avoid cutting off short beep; immediate release can clip ToneGenerator.
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            runCatching { generator.release() }
        }, 400L)
    }
}
