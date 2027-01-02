@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask

@Composable
internal actual fun rememberDeviceDataCleaner(): DeviceDataCleaner = remember {
    object : DeviceDataCleaner {
        override fun clearAllPlatformData() {
            IosFormBridge.host?.clearVideos()
            runCatching {
                NSUserDefaults.standardUserDefaults.removeObjectForKey("tamo_training_state_v1")
            }
            runCatching {
                val fm = NSFileManager.defaultManager
                val docs = (fm.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).firstOrNull() as? NSURL)?.path
                if (docs != null) {
                    listOf("training-state-v1.txt", "progress_photos", "tamo_shares").forEach { child ->
                        fm.removeItemAtPath("$docs/$child", null)
                    }
                }
            }
        }
    }
}
