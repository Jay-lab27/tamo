@file:OptIn(androidx.camera.core.ExperimentalGetImage::class)

package com.example.tamo.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Size
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

private fun formFile(context: Context, id: String, permanent: Boolean): File? {
    if (!id.matches(Regex("[a-f0-9-]{36}"))) return null
    val dir = File(if (permanent) context.filesDir else context.cacheDir, "form-videos")
    return File(dir, "$id.mp4")
}
private var formContext: Context? = null
@Composable internal actual fun InitializeFormStorage() {
    val app = LocalContext.current.applicationContext
    SideEffect { formContext = app }
}
internal actual fun retainFormVideo(videoId: String): Boolean {
    val context = formContext ?: return false
    val src = formFile(context, videoId, false) ?: return false
    val dst = formFile(context, videoId, true) ?: return false
    return runCatching { dst.parentFile?.mkdirs(); src.copyTo(dst, overwrite = false); src.delete(); true }.getOrDefault(false)
}
internal actual fun deleteFormVideo(videoId: String) {
    val context = formContext ?: return
    formFile(context, videoId, false)?.delete()
    formFile(context, videoId, true)?.delete()
}

private val landmarkTypes = mapOf(
    Joint.Nose to PoseLandmark.NOSE,
    Joint.LeftShoulder to PoseLandmark.LEFT_SHOULDER, Joint.RightShoulder to PoseLandmark.RIGHT_SHOULDER,
    Joint.LeftElbow to PoseLandmark.LEFT_ELBOW, Joint.RightElbow to PoseLandmark.RIGHT_ELBOW,
    Joint.LeftWrist to PoseLandmark.LEFT_WRIST, Joint.RightWrist to PoseLandmark.RIGHT_WRIST,
    Joint.LeftHip to PoseLandmark.LEFT_HIP, Joint.RightHip to PoseLandmark.RIGHT_HIP,
    Joint.LeftKnee to PoseLandmark.LEFT_KNEE, Joint.RightKnee to PoseLandmark.RIGHT_KNEE,
    Joint.LeftAnkle to PoseLandmark.LEFT_ANKLE, Joint.RightAnkle to PoseLandmark.RIGHT_ANKLE,
    Joint.LeftHeel to PoseLandmark.LEFT_HEEL, Joint.RightHeel to PoseLandmark.RIGHT_HEEL
)

@Composable internal actual fun FormVideo(videoId: String) {
    val context = LocalContext.current.applicationContext
    formContext = context
    val file = remember(videoId) { formFile(context,videoId,true)?.takeIf { it.exists() } ?: formFile(context,videoId,false) }
    if (file?.exists() == true) {
        AndroidView(factory = { ctx ->
            VideoView(ctx).apply {
                setVideoPath(file.absolutePath)
                setOnPreparedListener { start() }
                setOnCompletionListener { seekTo(0) }
                setOnClickListener { if (isPlaying) pause() else start() }
            }
        }, modifier = Modifier.fillMaxWidth().height(220.dp))
    } else Text("Recording unavailable")
}

@Composable internal actual fun FormCamera(exercise: Exercise, setIndex: Int, onReport: (FormReport) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext
    val owner = LocalLifecycleOwner.current
    val main = remember { ContextCompat.getMainExecutor(app) }
    var permission by remember { mutableStateOf(ContextCompat.checkSelfPermission(app, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var enabled by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permission = it
        enabled = it
    }
    var capture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var preview by remember { mutableStateOf<PreviewView?>(null) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var active by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var finishing by remember { mutableStateOf(false) }
    var framed by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<FormReport?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var keepVideo by remember { mutableStateOf(false) }
    var videoId by remember { mutableStateOf<String?>(null) }
    var closed by remember { mutableStateOf(false) }
    val frames = remember { mutableListOf<PoseFrame>() }
    val recordingRef = rememberUpdatedState(recording)
    val activeRef = rememberUpdatedState(active)
    val videoRef = rememberUpdatedState(videoId)
    val reportCallback by rememberUpdatedState(onReport)
    val closeCallback by rememberUpdatedState(onClose)
    val supported = MovementAnalysis.pattern(exercise) != null
    DisposableEffect(enabled, permission, preview, owner) {
        if (!enabled || !permission || preview == null) return@DisposableEffect onDispose { }
        var disposed = false
        var provider: ProcessCameraProvider? = null
        var boundPreview: Preview? = null
        var boundVideo: VideoCapture<Recorder>? = null
        val executor = Executors.newSingleThreadExecutor()
        val detector = PoseDetection.getClient(PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE).build())
        val analysis = ImageAnalysis.Builder().setTargetResolution(Size(640,480))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
        var lastSample = 0L
        analysis.setAnalyzer(executor) { proxy ->
            val image = proxy.image
            val now = android.os.SystemClock.elapsedRealtime()
            if (image == null || now-lastSample < 100) { proxy.close(); return@setAnalyzer }
            lastSample = now
            try {
                detector.process(InputImage.fromMediaImage(image, proxy.imageInfo.rotationDegrees))
                    .addOnSuccessListener(main) { pose ->
                        if (!disposed) {
                            val points = landmarkTypes.mapNotNull { (joint, type) ->
                                pose.getPoseLandmark(type)?.let { joint to PosePoint(it.position.x,it.position.y,it.inFrameLikelihood) }
                            }.toMap()
                            val sides = if (MovementAnalysis.view(exercise) == CameraView.Front)
                                listOf(listOf(Joint.LeftShoulder,Joint.LeftElbow,Joint.LeftWrist),
                                    listOf(Joint.RightShoulder,Joint.RightElbow,Joint.RightWrist))
                            else listOf(listOf(Joint.LeftShoulder,Joint.LeftHip,Joint.LeftKnee,Joint.LeftAnkle),
                                listOf(Joint.RightShoulder,Joint.RightHip,Joint.RightKnee,Joint.RightAnkle))
                            framed = sides.any { side -> side.all { (points[it]?.confidence ?: 0f) >= 0.65f } }
                            if (activeRef.value && frames.size < 1200) {
                                frames.add(PoseFrame(now, points))
                                if (frames.size == 1200) {
                                    finishing = true
                                    recordingRef.value?.stop()
                                }
                            }
                        }
                    }.addOnFailureListener(main) { if (!disposed) framed = false }
                    .addOnCompleteListener { proxy.close() }
            } catch (_: Exception) { proxy.close() }
        }
        val future = ProcessCameraProvider.getInstance(app)
        future.addListener({
            if (!disposed) try {
                provider = future.get()
                val p = Preview.Builder().build().also { it.setSurfaceProvider(preview?.surfaceProvider) }
                val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(
                    Quality.SD, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD))).build()
                val v = VideoCapture.withOutput(recorder)
                provider?.bindToLifecycle(owner,CameraSelector.DEFAULT_BACK_CAMERA,p,analysis,v)
                boundPreview = p
                boundVideo = v
                capture = v
            } catch (_: Exception) { error = "Camera could not start on this device." }
        }, main)
        onDispose {
            disposed = true
            recordingRef.value?.stop()
            provider?.unbind(analysis)
            boundPreview?.let { provider?.unbind(it) }
            boundVideo?.let { provider?.unbind(it) }
            capture = null
            analysis.clearAnalyzer()
            detector.close()
            executor.shutdown()
        }
    }
    DisposableEffect(Unit) {
        formContext = app
        onDispose {
            closed = true
            videoRef.value?.let { id -> formFile(app,id,false)?.delete() }
        }
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("AI form analysis", style = MaterialTheme.typography.titleLarge)
        Text("${exercise.name} · Set ${setIndex + 1}")
        val result = report
        if (result != null) {
            FormReportDetails(result)
            videoId?.let { id ->
                var replay by remember(id) { mutableStateOf(false) }
                TextButton(onClick = { replay = !replay }) { Text(if (replay) "Hide replay" else "Replay recording") }
                if (replay) FormVideo(id)
                Row { Checkbox(keepVideo, { keepVideo = it }); Text("Keep private video on this device") }
            }
            Button(onClick = {
                val id = videoId
                val retained = if (keepVideo && id != null && retainFormVideo(id)) id else null
                reportCallback(result.copy(videoId = retained))
                closeCallback()
            }) { Text("Save analysis") }
            TextButton(onClick = {
                videoId?.let { formFile(app,it,false)?.delete() }
                videoId = null; report = null; keepVideo = false; frames.clear(); error = null; enabled = true
            }) { Text("Retry set") }
        } else if (!supported) {
            Text("This exercise does not yet have a supported camera analysis rule.")
        } else if (!enabled) {
            Text("Place the phone on a stable surface with your full body visible. Use a ${MovementAnalysis.view(exercise).name.lowercase()} view and good lighting. Sets are limited to two minutes. Video stays on this device.")
            Button(onClick = { if (permission) enabled = true else launcher.launch(Manifest.permission.CAMERA) }) { Text("Enable camera") }
        } else {
            FormPreviewFrame(framed) {
                AndroidView(factory = { PreviewView(it).also { v -> preview = v } }, modifier = Modifier.fillMaxWidth().height(260.dp))
            }
            Text(if (framed) "Body visible" else "Move back until shoulders, hips, knees and ankles are visible.")
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (recording == null && !active && !finishing) Button(enabled = capture != null && framed, onClick = {
                val v = capture ?: return@Button
                val id = UUID.randomUUID().toString()
                val file = formFile(app,id,false) ?: return@Button
                file.parentFile?.mkdirs()
                frames.clear(); videoId = id; error = null
                try {
                    recording = v.output.prepareRecording(app, FileOutputOptions.Builder(file).build()).start(main) { event ->
                        if (closed) {
                            if (event is VideoRecordEvent.Finalize) file.delete()
                        } else when (event) {
                            is VideoRecordEvent.Start, is VideoRecordEvent.Resume -> { active = true; paused = false }
                            is VideoRecordEvent.Pause -> { active = false; paused = true }
                            is VideoRecordEvent.Finalize -> {
                                active = false; paused = false; finishing = false; recording = null
                                enabled = false
                                if (event.hasError()) {
                                    file.delete(); videoId = null; error = "Recording was interrupted. Retry or skip analysis."
                                } else report = MovementAnalysis.analyze(exercise,setIndex,frames.toList(),MovementAnalysis.view(exercise))
                            }
                        }
                    }
                } catch (_: Exception) { file.delete(); videoId = null; error = "Recording could not start." }
            }) { Text("Record set") }
            if (recording != null && !finishing) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { if (paused) recording?.resume() else recording?.pause() }) { Text(if (paused) "Resume" else "Pause") }
                Button(onClick = { finishing = true; recording?.stop() }) { Text("Stop and analyze") }
            }
            if (finishing) Text("Processing recording…")
        }
        TextButton(onClick = closeCallback) { Text("Close / skip analysis") }
    }
}
