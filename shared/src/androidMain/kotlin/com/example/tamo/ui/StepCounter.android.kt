package com.example.tamo.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
internal actual fun rememberStepCounterController(dayKey: String, resetNonce: Int): StepCounterController {
    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val sensorManager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    val stepSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    }
    val prefs = remember(context) { context.getSharedPreferences("tamo_steps", Context.MODE_PRIVATE) }

    fun hasMotionPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

    var permissionGranted by remember { mutableStateOf(hasMotionPermission()) }
    var listening by remember { mutableStateOf(permissionGranted && stepSensor != null) }
    var stepsToday by remember(dayKey, resetNonce) { mutableIntStateOf(prefs.getInt("steps:$dayKey", 0)) }

    DisposableEffect(lifecycleOwner, context, stepSensor) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = hasMotionPermission()
                permissionGranted = nowGranted
                if (nowGranted && stepSensor != null) listening = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        if (granted && stepSensor != null) listening = true
    }

    DisposableEffect(listening, permissionGranted, stepSensor, dayKey, resetNonce) {
        stepsToday = prefs.getInt("steps:$dayKey", 0)
        if (!listening || !permissionGranted || stepSensor == null || sensorManager == null) {
            return@DisposableEffect onDispose {}
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val raw = event.values.firstOrNull()?.toInt() ?: return
                if (stepSensor.type == Sensor.TYPE_STEP_COUNTER) {
                    val baselineKey = "baseline:$dayKey"
                    val priorSteps = prefs.getInt("steps:$dayKey", 0)
                    var baseline = if (prefs.contains(baselineKey)) {
                        prefs.getInt(baselineKey, raw)
                    } else {
                        prefs.edit().putInt(baselineKey, raw).apply()
                        raw
                    }
                    if (raw < baseline) {
                        // Phone rebooted since baseline was recorded; preserve steps already banked today.
                        baseline = (raw - priorSteps)
                        prefs.edit().putInt(baselineKey, baseline).apply()
                    }
                    val computed = (raw - baseline).coerceAtLeast(0)
                    stepsToday = computed
                    prefs.edit().putInt("steps:$dayKey", computed).apply()
                } else {
                    val updated = prefs.getInt("steps:$dayKey", 0) + 1
                    stepsToday = updated
                    prefs.edit().putInt("steps:$dayKey", updated).apply()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val registered = sensorManager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_UI)
        if (!registered) listening = false
        onDispose { sensorManager.unregisterListener(listener) }
    }

    return remember(stepSensor, permissionGranted, listening, stepsToday) {
        object : StepCounterController {
            override val supported: Boolean = stepSensor != null
            override val permissionGranted: Boolean = permissionGranted
            override val active: Boolean = listening && permissionGranted && stepSensor != null
            override val sensorStepsToday: Int = stepsToday
            override val statusText: String = when {
                stepSensor == null -> "No hardware step sensor on this device"
                !permissionGranted -> "Motion permission required"
                listening -> "Live step sensor active"
                else -> "Step sensor paused"
            }

            override fun requestPermissionAndStart() {
                if (stepSensor == null) return
                if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    launcher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                } else {
                    listening = true
                }
            }

            override fun stop() {
                listening = false
            }
        }
    }
}
