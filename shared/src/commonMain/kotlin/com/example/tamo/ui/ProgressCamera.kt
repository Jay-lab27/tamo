package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal data class StudioCrop(val x: Int, val y: Int, val width: Int, val height: Int)

internal fun studioCrop(width: Int, height: Int, ratio: Float): StudioCrop {
    require(width > 0 && height > 0 && ratio.isFinite() && ratio > 0f)
    val cropWidth = minOf(width, (height * ratio).roundToInt().coerceAtLeast(1))
    val cropHeight = minOf(height, (width / ratio).roundToInt().coerceAtLeast(1))
    return StudioCrop((width - cropWidth) / 2, (height - cropHeight) / 2, cropWidth, cropHeight)
}

private fun renderProgressPhoto(image: ImageBitmap, ratio: Float, filter: String): ImageBitmap {
    val crop = studioCrop(image.width, image.height, ratio)
    val width = minOf(1080, crop.width)
    val height = (width / ratio).roundToInt().coerceAtLeast(1)
    val result = ImageBitmap(width, height)
    val paint = Paint().apply { colorFilter = shareColorFilter(filter) }
    Canvas(result).drawImageRect(image, IntOffset(crop.x, crop.y), IntSize(crop.width, crop.height),
        IntOffset.Zero, IntSize(width, height), paint)
    return result
}

@Composable
internal fun ProgressCamera(onBack: () -> Unit, onSave: (ImageBitmap) -> Unit) {
    val scope = rememberCoroutineScope()
    var photo by remember { mutableStateOf<ImageBitmap?>(null) }
    var ratioName by remember { mutableStateOf("4:5") }
    val ratio = when (ratioName) { "1:1" -> 1f; "9:16" -> 9f / 16f; else -> 4f / 5f }
    var filter by remember { mutableStateOf("Original") }
    var front by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var zoomRange by remember { mutableStateOf(1f..1f) }
    var capabilities by remember { mutableStateOf(StudioCameraCapabilities()) }
    var exposure by remember { mutableIntStateOf(0) }
    var light by remember { mutableStateOf(false) }
    var exposureOpen by remember { mutableStateOf(false) }
    var grid by remember { mutableStateOf(true) }
    var timer by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableStateOf<Int?>(null) }
    var timerJob by remember { mutableStateOf<Job?>(null) }
    var trigger by remember { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    fun cancelTimer() { timerJob?.cancel(); timerJob = null; countdown = null }
    fun captured(image: ImageBitmap) {
        cancelTimer()
        pending = false
        photo = image
    }
    fun take() {
        if (countdown != null) { cancelTimer(); return }
        fun capture() { pending = true; trigger++ }
        if (timer == 0) capture() else timerJob = scope.launch {
            for (second in timer downTo 1) { countdown = second; delay(1000) }
            countdown = null
            timerJob = null
            capture()
        }
    }
    val media = rememberShareMedia(onPhoto = { captured(it) }, onRoute = {}, onResult = { message = it })
    DisposableEffect(Unit) { onDispose { timerJob?.cancel() } }
    LaunchedEffect(front) { cancelTimer(); exposure = 0; light = false; exposureOpen = false; zoom = 1f }
    LaunchedEffect(pending) {
        if (pending) { delay(8000); pending = false; message = "Capture timed out. Try again." }
    }
    LaunchedEffect(message) { if (message.isNotEmpty()) { delay(3000); message = "" } }

    Column(Modifier.fillMaxSize().background(Color(0xFF101112)).statusBarsPadding().navigationBarsPadding()) {
        StudioHeader(
            ratio = ratioName, live = ready && photo == null, onBack = { cancelTimer(); onBack() },
            onRatio = { cancelTimer(); ratioName = when (ratioName) { "4:5" -> "1:1"; "1:1" -> "9:16"; else -> "4:5" } },
            optionsOpen = false, onOptions = {}, showOptions = false
        )
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) {
            val width = minOf(maxWidth, maxHeight * ratio).coerceAtLeast(1.dp)
            val height = (width / ratio).coerceAtLeast(1.dp)
            Box(Modifier.size(width, height).background(Color(0xFF191A1B)), contentAlignment = Alignment.Center) {
                val image = photo
                if (image != null) {
                    Image(image, "Photo preview", Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = shareColorFilter(filter))
                } else if (liveCameraSupported) {
                    LiveCameraViewfinder(
                        modifier = Modifier.fillMaxSize(), lensFacingFront = front, targetAspectRatio = ratio,
                        zoomRatio = zoom, exposureIndex = exposure, torchEnabled = light, filter = filter, captureTrigger = trigger,
                        onCaptured = { captured(it) },
                        onZoomRangeDetected = { range -> zoomRange = range; zoom = zoom.coerceIn(range) },
                        onCapabilitiesDetected = { caps ->
                            capabilities = caps; exposure = exposure.coerceIn(caps.exposureRange)
                            if (!caps.torchAvailable) light = false
                        },
                        onCameraAvailable = { ready = it },
                        onCameraFallbackRequest = { pending = false; media.takePhoto() },
                        onChooseGallery = { media.choosePhoto() }
                    )
                    if (ready) StudioViewfinder(grid, true, countdown,
                        onZoom = { zoom = (zoom * it).coerceIn(zoomRange) }, modifier = Modifier.fillMaxSize())
                } else {
                    Text("Live camera unavailable", color = Color.White)
                }
            }
            if (ready && photo == null) {
                StudioZoomControl(zoom, zoomRange, { zoom = it }, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
            }
            if (message.isNotBlank()) {
                Text(message, Modifier.align(Alignment.TopCenter).padding(12.dp), color = Color.White)
            }
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (photo == null && ready) {
                StudioTools(grid, timer, card = false, capabilities = capabilities, light = light,
                    exposureOpen = exposureOpen, onGrid = { grid = !grid },
                    onTimer = { cancelTimer(); timer = when (timer) { 0 -> 3; 3 -> 10; else -> 0 } },
                    onCard = {}, onLight = { light = !light }, onExposure = { exposureOpen = !exposureOpen }, showCard = false)
                if (exposureOpen) StudioExposureControl(exposure, capabilities) { exposure = it }
            } else if (photo != null) {
                Text("PHOTO PREVIEW", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Color.White,
                    fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, letterSpacing = 1.sp)
            }
            StudioFilters(listOf("Original", "Mono", "Punch", "Warm", "Fade", "Slate"), filter) { filter = it }
            if (photo == null) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    StudioIconButton("Choose photo from gallery", "gallery") { cancelTimer(); media.choosePhoto() }
                    StudioShutter(!pending && (ready || (!liveCameraSupported && media.supported)), countdown != null) {
                        if (ready) take() else media.takePhoto()
                    }
                    if (ready && capabilities.frontAvailable) {
                        StudioFlipButton(front) { cancelTimer(); front = !front }
                    } else Spacer(Modifier.size(48.dp))
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { photo = null; ready = false; zoom = 1f }, modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333537))) { Text("Retake") }
                    Button(onClick = {
                        val source = photo ?: return@Button
                        saving = true
                        scope.launch {
                            runCatching { withContext(Dispatchers.Default) { renderProgressPhoto(source, ratio, filter) } }
                                .onSuccess(onSave).onFailure { message = "Could not prepare the photo." }
                            saving = false
                        }
                    }, enabled = !saving, modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) { Text("Use photo") }
                }
            }
        }
    }
}
