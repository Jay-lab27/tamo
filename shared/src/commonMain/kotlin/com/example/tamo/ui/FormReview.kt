package com.example.tamo.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

@Composable internal fun FormPreviewFrame(framed: Boolean, content: @Composable () -> Unit) {
    val color = if (framed) Color(0xFF5DD9A2) else Color(0xFFFFC052)
    Box(Modifier.fillMaxWidth().border(2.dp, color, MaterialTheme.shapes.medium).padding(3.dp)) {
        content()
    }
}

@Composable internal expect fun FormCamera(exercise: Exercise, setIndex: Int, onReport: (FormReport) -> Unit, onClose: () -> Unit)
@Composable internal expect fun FormVideo(videoId: String)
@Composable internal expect fun InitializeFormStorage()
internal expect fun retainFormVideo(videoId: String): Boolean
internal expect fun deleteFormVideo(videoId: String)

@Composable internal fun FormReportDetails(report: FormReport) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${report.exercise} · Set ${report.setIndex + 1}", style = MaterialTheme.typography.titleMedium)
        if (report.limited != null) {
            Text("Not analyzed · ${report.limited}")
        } else {
            Text("Form score ${report.score}/100 · ${report.repetitions} repetitions detected")
            Text("Tracking confidence ${(report.confidence * 100).toInt()}%")
            report.findings.forEach {
                Text("${it.label} · ${if (it.attention) "Needs attention" else "Good"}", style = MaterialTheme.typography.titleSmall)
                Text(it.feedback)
            }
            DemoExercises.find { it.name == report.exercise }?.let { exercise ->
                val coaching = exercise.coaching()
                if (report.findings.any { it.attention }) Text("Easier option · ${coaching.easier}")
                else if (report.repetitions >= 2) Text("When consistently comfortable · ${coaching.harder}")
            }
            if (report.representativePose.isNotEmpty()) {
                var showPose by remember(report) { mutableStateOf(false) }
                TextButton(onClick = { showPose = !showPose }) { Text(if (showPose) "Hide joint diagram" else "View joint diagram") }
                if (showPose) {
                    Text("Representative tracked pose", style = MaterialTheme.typography.bodySmall)
                    PoseDiagram(report)
                }
            }
        }
        Text("Camera estimates can miss details. Stop if you feel pain or dizziness.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable private fun PoseDiagram(report: FormReport) {
    val connections = listOf(
        Joint.LeftShoulder to Joint.RightShoulder, Joint.LeftHip to Joint.RightHip,
        Joint.LeftShoulder to Joint.LeftElbow, Joint.LeftElbow to Joint.LeftWrist,
        Joint.RightShoulder to Joint.RightElbow, Joint.RightElbow to Joint.RightWrist,
        Joint.LeftShoulder to Joint.LeftHip, Joint.RightShoulder to Joint.RightHip,
        Joint.LeftHip to Joint.LeftKnee, Joint.LeftKnee to Joint.LeftAnkle,
        Joint.RightHip to Joint.RightKnee, Joint.RightKnee to Joint.RightAnkle)
    Canvas(Modifier.fillMaxWidth().height(180.dp).background(Color(0xFF17191B), MaterialTheme.shapes.medium)) {
        val points = report.representativePose
        val scale = minOf(size.width, size.height) * .82f
        val maxX = points.values.maxOf { it.x }; val maxY = points.values.maxOf { it.y }
        fun position(joint: Joint): Offset? = points[joint]?.let {
            Offset((size.width-maxX*scale)/2 + it.x*scale,(size.height-maxY*scale)/2 + it.y*scale)
        }
        val color = if (report.findings.any { it.attention }) Color(0xFFFFC052) else Color(0xFF5DD9A2)
        connections.forEach { (a,b) ->
            val start=position(a); val end=position(b)
            if (start != null && end != null) drawLine(color,start,end,2.dp.toPx(),StrokeCap.Round)
        }
        points.keys.forEach { joint -> position(joint)?.let { drawCircle(Color.White,3.dp.toPx(),it) } }
    }
}

@Composable internal fun SavedFormReview(s: PrototypeState, workout: SavedWorkout) {
    if (workout.formReports.isEmpty()) return
    Panel {
        Text("Saved form analysis", style = MaterialTheme.typography.titleLarge)
        workout.formReports.forEach { report ->
            var expanded by remember(report) { mutableStateOf(false) }
            var replay by remember(report) { mutableStateOf(false) }
            TextButton(onClick = { expanded = !expanded }) { Text("${report.exercise} · Set ${report.setIndex + 1}") }
            if (expanded) {
                FormReportDetails(report)
                report.videoId?.let { id ->
                    TextButton(onClick = { replay = !replay }) { Text(if (replay) "Hide replay" else "Replay video") }
                    if (replay) FormVideo(id)
                    TextButton(onClick = {
                        deleteFormVideo(id)
                        val index = s.savedWorkouts.indexOfFirst { it.id == workout.id }
                        if (index >= 0) s.savedWorkouts[index] = workout.copy(formReports = workout.formReports.map {
                            if (it == report) it.copy(videoId = null) else it
                        })
                    }) { Text("Delete recording") }
                }
            }
        }
    }
}

@Composable internal fun FormCaptureDialog(exercise: Exercise, setIndex: Int, onReport: (FormReport) -> Unit, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(12.dp), shape = MaterialTheme.shapes.large) {
            FormCamera(exercise, setIndex, onReport, onClose)
        }
    }
}

@Composable internal fun WorkoutFormReview(s: PrototypeState) {
    val completed = s.workoutExercises.flatMap { name ->
        s.rows(name).mapIndexedNotNull { index, row ->
            if (row.done && row.validFor(s.exercises.find { it.name == name })) name to index else null
        }
    }
    val reports = s.pendingFormReports.filter { (it.exercise to it.setIndex) in completed }
    Panel {
        Text("AI workout review", style = MaterialTheme.typography.titleLarge)
        Text("${completed.map { it.first }.distinct().size} exercises · ${completed.size} sets · ${s.completedRepetitions} reps")
        Text("${reports.count { it.score != null }} analyzed sets · ${reports.count { it.score == null }} limited captures")
        if (reports.isEmpty()) Text("No sets have been analyzed. You can finish without a recording.")
        completed.groupBy { it.first }.forEach { (name, sets) ->
            val exercise = s.exercises.find { it.name == name }
            val exerciseReports = reports.filter { it.exercise == name }
            Text(name, style = MaterialTheme.typography.titleMedium)
            val scores = exerciseReports.mapNotNull { it.score }
            Text(if (scores.isEmpty()) "Not analyzed" else "Mean form score ${scores.average().toInt()}/100 · ${scores.size} of ${sets.size} sets")
            sets.forEach { (_, index) ->
                val report = exerciseReports.find { it.setIndex == index }
                var expanded by remember(name, index) { mutableStateOf(false) }
                var capture by remember(name, index) { mutableStateOf(false) }
                var replay by remember(name, index) { mutableStateOf(false) }
                if (report != null) {
                    TextButton(onClick = { expanded = !expanded }) { Text("Set ${index + 1} · ${if (expanded) "Hide" else "View"} report") }
                    if (expanded) {
                        FormReportDetails(report)
                        report.videoId?.let { id ->
                            TextButton(onClick = { replay = !replay }) { Text(if (replay) "Hide replay" else "Replay video") }
                            if (replay) FormVideo(id)
                            TextButton(onClick = {
                                deleteFormVideo(id)
                                val i = s.pendingFormReports.indexOf(report)
                                if (i >= 0) s.pendingFormReports[i] = report.copy(videoId = null)
                            }) { Text("Delete recording") }
                        }
                    }
                }
                if (exercise != null && MovementAnalysis.pattern(exercise) != null) {
                    TextButton(onClick = { capture = true }) { Text(if (report == null) "Record set ${index + 1}" else "Retry set ${index + 1}") }
                    if (capture) FormCaptureDialog(exercise, index, { s.addFormReport(it); capture = false }) { capture = false }
                }
            }
        }
        Text("Review is optional. Unrecorded sets remain unanalysed.", style = MaterialTheme.typography.bodySmall)
    }
}
