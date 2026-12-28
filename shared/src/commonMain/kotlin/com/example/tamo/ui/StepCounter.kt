package com.example.tamo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Stable
interface StepCounterController {
    val supported: Boolean
    val permissionGranted: Boolean
    val active: Boolean
    val sensorStepsToday: Int
    val statusText: String
    fun requestPermissionAndStart()
    fun stop()
}

object NoOpStepCounterController : StepCounterController {
    override val supported: Boolean = false
    override val permissionGranted: Boolean = false
    override val active: Boolean = false
    override val sensorStepsToday: Int = 0
    override val statusText: String = "Step sensor unavailable"
    override fun requestPermissionAndStart() = Unit
    override fun stop() = Unit
}

val LocalStepCounter = compositionLocalOf<StepCounterController> { NoOpStepCounterController }

@Composable
internal expect fun rememberStepCounterController(dayKey: String, resetNonce: Int = 0): StepCounterController

@Composable
fun StepsHomeWidget(s: PrototypeState, n: Navigator) {
    val controller = LocalStepCounter.current
    val totalSteps = s.effectiveStepsToday(controller.sensorStepsToday)
    val goal = s.dailyStepGoal.coerceAtLeast(1)
    val progress = (totalSteps.toFloat() / goal).coerceIn(0f, 1f)
    val estKm = totalSteps * 0.00075
    val imperial = s.units == "Imperial"
    val estDist = if (imperial) estKm * 0.621371 else estKm
    val distUnit = if (imperial) "mi" else "km"

    Panel(Modifier.clickable { n.go(Route.Steps) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Kicker("STEPS TODAY", red = controller.active)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(if (controller.active) "SENSOR LIVE" else if (totalSteps > 0) "MANUAL" else "SETUP", active = controller.active)
                Text("OPEN →", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = Signal)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Stat(number(totalSteps.toDouble()), "OF ${number(goal.toDouble())} GOAL")
            Text("${number(estDist)} $distUnit est.", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Progress(progress)
    }
}

@Composable
fun StepMonitorPage(s: PrototypeState, n: Navigator) {
    val controller = LocalStepCounter.current
    val totalSteps = s.effectiveStepsToday(controller.sensorStepsToday)
    val goal = s.dailyStepGoal.coerceAtLeast(1)
    val progress = (totalSteps.toFloat() / goal).coerceIn(0f, 1f)
    val estKm = totalSteps * 0.00075
    val imperial = s.units == "Imperial"
    val estDist = if (imperial) estKm * 0.621371 else estKm
    val distUnit = if (imperial) "mi" else "km"
    val estKcal = (totalSteps * 0.04).roundToInt()
    var customSteps by remember { mutableStateOf("") }
    var customGoal by remember(s.dailyStepGoal) { mutableStateOf(s.dailyStepGoal.toString()) }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Kicker("DAILY MOVEMENT", red = true)
        StatusPill(if (controller.active) "LIVE SENSOR" else "OFFLINE", active = controller.active)
    }
    Heading("Step monitor.", "Automatic hardware step counting with optional manual logging.")

    Panel(dark = true, accent = controller.active) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Kicker("TODAY'S STEPS", red = controller.active)
            Text("${(progress * 100).toInt()}%", fontFamily = LocalTamoType.current.mono, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
        Stat(number(totalSteps.toDouble()), "TARGET ${number(goal.toDouble())} STEPS", large = true)
        Progress(progress)
        Text(controller.statusText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (controller.supported) {
            if (controller.active) {
                Secondary("Pause step sensor") { controller.stop() }
            } else {
                Primary("Enable live step sensor", signal = true) { controller.requestPermissionAndStart() }
            }
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Panel(Modifier.weight(1f)) { Stat(number(estDist), "EST. DISTANCE", distUnit) }
        Panel(Modifier.weight(1f)) { Stat(estKcal.toString(), "EST. ENERGY", "kcal") }
    }

    Section("Daily step goal")
    val goals = listOf(5000, 8000, 10000, 12000)
    Chips(goals.map { number(it.toDouble()) }, number(s.dailyStepGoal.toDouble())) { label ->
        goals.find { number(it.toDouble()) == label }?.let { s.dailyStepGoal = it }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        val parsedGoal = customGoal.toIntOrNull()?.takeIf { it in 1000..50000 }
        val goalErr = if (customGoal.isNotBlank() && parsedGoal == null) "Enter 1,000–50,000 steps." else ""
        Field("Custom goal (1,000–50,000)", customGoal, Modifier.weight(1f), keyboardType = KeyboardType.Number, isError = goalErr.isNotBlank(), supportingText = goalErr) {
            customGoal = it.filter(Char::isDigit).take(5)
        }
        Secondary("Set", Modifier.width(84.dp).padding(top = 4.dp), enabled = parsedGoal != null && parsedGoal != s.dailyStepGoal) {
            if (parsedGoal != null) { s.dailyStepGoal = parsedGoal; n.notify("Daily goal set to ${number(parsedGoal.toDouble())}") }
        }
    }

    Section("Quick log (manual)")
    Panel {
        Text(
            "Add steps manually if you carried your phone in a bag or trained on a treadmill.",
            fontSize = 12.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(500, 1000, 2500).forEach { add ->
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .clickable { s.addManualSteps(add); n.notify("+$add steps added") }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+$add", fontFamily = LocalTamoType.current.mono, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Field("Exact steps to add", customSteps, Modifier.weight(1f), keyboardType = KeyboardType.Number) {
                customSteps = it.filter(Char::isDigit).take(5)
            }
            val parsedAdd = customSteps.toIntOrNull()?.takeIf { it in 1..50000 }
            Primary("Add", Modifier.width(88.dp), enabled = parsedAdd != null, signal = true) {
                if (parsedAdd != null) {
                    s.addManualSteps(parsedAdd)
                    customSteps = ""
                    n.notify("+$parsedAdd steps added")
                }
            }
        }
        if (s.manualStepsToday > 0) {
            Secondary("Clear manual steps (${s.manualStepsToday})") {
                n.confirm("Clear manual steps?", "Remove ${s.manualStepsToday} manually added steps from today?", "Clear") {
                    s.addManualSteps(-s.manualStepsToday)
                }
            }
        }
    }

    if (controller.supported) {
        Panel {
            Kicker("SENSOR BREAKDOWN")
            StatPair(
                number(controller.sensorStepsToday.toDouble()), "HARDWARE SENSOR",
                number(s.manualStepsToday.toDouble()), "MANUAL ENTRIES"
            )
        }
    }
}
