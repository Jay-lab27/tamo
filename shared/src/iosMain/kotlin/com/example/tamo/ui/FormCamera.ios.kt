@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.example.tamo.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import platform.Foundation.NSUUID
import platform.UIKit.UIView

/** Implemented by the AVFoundation and Vision host in the iOS application. */
interface IosFormListener {
    fun onReady(ready: Boolean)
    fun onFrame(timeMs: Long, landmarks: String)
    fun onPaused()
    fun onFinished(success: Boolean)
}
interface IosFormSession {
    fun makePreview(): UIView
    fun start(listener: IosFormListener)
    fun record(id: String)
    fun pause()
    fun resume()
    fun finish()
    fun close()
}
interface IosFormHost {
    fun createSession(): IosFormSession
    fun makePlayer(id: String): UIView
    fun retainVideo(id: String): Boolean
    fun deleteVideo(id: String)
    fun clearVideos()
}
object IosFormBridge { var host: IosFormHost? = null }

@Composable internal actual fun InitializeFormStorage() {}
internal actual fun retainFormVideo(videoId: String) = IosFormBridge.host?.retainVideo(videoId) ?: false
internal actual fun deleteFormVideo(videoId: String) { IosFormBridge.host?.deleteVideo(videoId) }

@Composable internal actual fun FormVideo(videoId: String) {
    val host = IosFormBridge.host
    if (host == null) Text("Recording unavailable")
    else UIKitView(factory = { host.makePlayer(videoId) }, modifier = Modifier.fillMaxWidth().height(220.dp))
}

@Composable internal actual fun FormCamera(exercise: Exercise, setIndex: Int, onReport: (FormReport) -> Unit, onClose: () -> Unit) {
    val host = IosFormBridge.host
    val session = remember(host) { host?.createSession() }
    var enabled by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var pausing by remember { mutableStateOf(false) }
    var framed by remember { mutableStateOf(false) }
    var finishing by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<FormReport?>(null) }
    var videoId by remember { mutableStateOf<String?>(null) }
    var keep by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val frames = remember { mutableListOf<PoseFrame>() }
    val reportCallback by rememberUpdatedState(onReport)
    val closeCallback by rememberUpdatedState(onClose)
    val supported = MovementAnalysis.pattern(exercise) != null
    DisposableEffect(enabled, session) {
        if (!enabled || session == null) return@DisposableEffect onDispose { }
        var disposed = false
        session.start(object : IosFormListener {
            override fun onReady(readyValue: Boolean) {
                if (!disposed) {
                    ready = readyValue
                    if (!readyValue) error = "Camera permission was denied or the camera is unavailable."
                }
            }
            override fun onFrame(timeMs: Long, landmarks: String) {
                if (disposed) return
                val points = landmarks.split(";").mapNotNull { entry ->
                    val fields = entry.split(",")
                    if (fields.size != 4) return@mapNotNull null
                    val joint = Joint.entries.firstOrNull { it.name == fields[0] } ?: return@mapNotNull null
                    val x = fields[1].toFloatOrNull() ?: return@mapNotNull null
                    val y = fields[2].toFloatOrNull() ?: return@mapNotNull null
                    val confidence = fields[3].toFloatOrNull() ?: return@mapNotNull null
                    joint to PosePoint(x, y, confidence)
                }.toMap()
                val sides = if (MovementAnalysis.view(exercise) == CameraView.Front)
                    listOf(listOf(Joint.LeftShoulder, Joint.LeftElbow, Joint.LeftWrist),
                        listOf(Joint.RightShoulder, Joint.RightElbow, Joint.RightWrist))
                else listOf(listOf(Joint.LeftShoulder, Joint.LeftHip, Joint.LeftKnee, Joint.LeftAnkle),
                    listOf(Joint.RightShoulder, Joint.RightHip, Joint.RightKnee, Joint.RightAnkle))
                framed = sides.any { side -> side.all { (points[it]?.confidence ?: 0f) >= .65f } }
                if (recording && !paused && !pausing && frames.size < 1200) {
                    frames.add(PoseFrame(timeMs, points))
                    if (frames.size == 1200) { finishing = true; session?.finish() }
                }
            }
            override fun onPaused() {
                if (!disposed) { paused = true; pausing = false }
            }
            override fun onFinished(success: Boolean) {
                if (disposed) return
                recording = false
                paused = false
                pausing = false
                if (success && finishing) {
                    report = MovementAnalysis.analyze(exercise, setIndex, frames, MovementAnalysis.view(exercise))
                } else {
                    videoId?.let { host?.deleteVideo(it) }
                    videoId = null
                    error = "Recording was interrupted. You can retry or continue without analysis."
                }
                finishing = false
            }
        })
        onDispose { disposed = true; session.close() }
    }
    DisposableEffect(Unit) {
        onDispose { videoId?.let { host?.deleteVideo(it) } }
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("AI form analysis", style = MaterialTheme.typography.titleLarge)
        Text("${exercise.name} · Set ${setIndex + 1}")
        val result = report
        if (result != null) {
            FormReportDetails(result)
            videoId?.let { id ->
                var replay by remember(id) { mutableStateOf(false) }
                TextButton(onClick = { replay = !replay }) { Text(if (replay) "Hide replay" else "Replay recording") }
                if (replay) FormVideo(id)
                Row { Checkbox(keep, { keep = it }); Text("Keep private video on this device") }
            }
            Button(onClick = {
                val id = videoId
                val retained = if (keep && id != null && retainFormVideo(id)) id else null
                if (retained == null && id != null) host?.deleteVideo(id)
                videoId = null
                reportCallback(result.copy(videoId = retained))
                closeCallback()
            }) { Text("Save analysis") }
            TextButton(onClick = {
                videoId?.let { host?.deleteVideo(it) }
                videoId = null; report = null; keep = false; frames.clear(); error = null
            }) { Text("Retry set") }
        } else if (!supported || session == null) {
            Text("Camera analysis is unavailable for this exercise or device.")
        } else if (!enabled) {
            Text("Place the phone securely with your full body visible. Use a ${MovementAnalysis.view(exercise).name.lowercase()} view and good lighting. Sets are limited to two minutes. Video stays on this device.")
            Button(onClick = { enabled = true }) { Text("Enable camera") }
        } else {
            FormPreviewFrame(framed) {
                UIKitView(factory = { session.makePreview() }, modifier = Modifier.fillMaxWidth().height(280.dp))
            }
            if (ready) {
                Text(if (framed) "Body visible" else "Move back until the required joints are visible.")
                if (!recording && !finishing) Button(enabled = framed, onClick = {
                    frames.clear(); error = null
                    val id = NSUUID().UUIDString.lowercase()
                    videoId = id; recording = true; session.record(id)
                }) { Text("Start recording set") }
                if (recording && !finishing) Row {
                    TextButton(enabled = !pausing, onClick = {
                        if (paused) { session.resume(); paused = false }
                        else { pausing = true; session.pause() }
                    }) { Text(if (paused) "Resume" else "Pause") }
                    Button(enabled = !pausing, onClick = {
                        finishing = true; session.finish()
                    }) { Text("Stop and analyze") }
                }
            } else if (error == null) Text("Starting camera…")
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        TextButton(onClick = onClose) { Text("Close") }
    }
}
