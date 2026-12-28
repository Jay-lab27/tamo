package com.example.tamo.ui

import platform.AudioToolbox.AudioServicesPlaySystemSound

internal actual fun playWorkoutBeep() {
    AudioServicesPlaySystemSound(1057u)
}
