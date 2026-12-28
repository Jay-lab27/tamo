package com.example.tamo

import android.content.ComponentCallbacks2
import android.os.Bundle
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.example.tamo.ai.AndroidLlamaGgufBridge
import com.example.tamo.ui.consumeWorkoutReminderPlanId

class MainActivity : ComponentActivity() {
    private var reminderPlanId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Match the fresh-profile default before Compose has finished loading state.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        reminderPlanId = consumeWorkoutReminderPlanId(intent)

        setContent {
            val debug = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
            App(previewRoute = if(debug) intent.getStringExtra("preview_route") else null,
                previewArg = if(debug) intent.getStringExtra("preview_arg").orEmpty().takeUnless { it == "_" }.orEmpty() else "",
                previewTheme = if(debug) intent.getStringExtra("preview_theme") ?: "Dark" else "Dark",
                ggufBridge = AndroidLlamaGgufBridge,
                reminderPlanId = reminderPlanId,
                onReminderOpened = { reminderPlanId = null },
                onThemeChanged = { dark ->
                val barStyle = if (dark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val planId = consumeWorkoutReminderPlanId(intent)
        if (planId != null) reminderPlanId = planId
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL || level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE) {
            AndroidLlamaGgufBridge.unloadIfIdle()
        }
    }

    @Suppress("DEPRECATION")
    override fun onLowMemory() {
        super.onLowMemory()
        AndroidLlamaGgufBridge.unloadIfIdle()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
