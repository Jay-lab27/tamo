package com.example.tamo.ui

import android.app.NotificationManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.io.File

@Composable
internal actual fun rememberDeviceDataCleaner(): DeviceDataCleaner {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        object : DeviceDataCleaner {
            override fun clearAllPlatformData() {
                runCatching { OsmTileCacheCoordinator.resetAllSync(context) }
                runCatching { AndroidLocationSession.reset(context) }
                runCatching {
                    AndroidReminders.save(context, emptyList())
                    AndroidReminders.saveWorkouts(context, emptyList())
                    context.getSystemService(NotificationManager::class.java)?.cancelAll()
                }
                listOf("tamo_steps", "tamo_reminder_rules", "tamo_osmdroid_prefs").forEach { prefName ->
                    runCatching {
                        context.getSharedPreferences(prefName, Context.MODE_PRIVATE).edit().clear().apply()
                    }
                }
                listOf(
                    File(context.filesDir, "training-state-v1.txt"),
                    File(context.filesDir, "training-state-v1.txt.bak"),
                    File(context.filesDir, "training-state-v1.txt.new"),
                    File(context.filesDir, "progress_photos"),
                    File(context.filesDir, "form-videos"),
                    File(context.filesDir, "osmdroid"),
                    File(context.filesDir, "models"),
                    File(context.filesDir, "tamo_shares"),
                    File(context.cacheDir, "share-cards"),
                    File(context.cacheDir, "form-videos"),
                    File(context.cacheDir, "osmdroid")
                ).forEach { target ->
                    runCatching {
                        if (target.isDirectory) target.deleteRecursively() else target.delete()
                    }
                }
            }
        }
    }
}
