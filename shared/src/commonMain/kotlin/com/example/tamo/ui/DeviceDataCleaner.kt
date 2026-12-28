package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf

@Stable
internal interface DeviceDataCleaner {
    fun clearAllPlatformData()
}

internal object NoOpDeviceDataCleaner : DeviceDataCleaner {
    override fun clearAllPlatformData() = Unit
}

internal val LocalDeviceDataCleaner = compositionLocalOf<DeviceDataCleaner> { NoOpDeviceDataCleaner }

@Composable
internal expect fun rememberDeviceDataCleaner(): DeviceDataCleaner
