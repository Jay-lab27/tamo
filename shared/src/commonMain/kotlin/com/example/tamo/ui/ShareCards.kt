package com.example.tamo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlin.math.abs

internal fun shareDimensions(ratio: String): Pair<Int, Int> =
    1080 to when (ratio) {
        "Square" -> 1080
        "Portrait" -> 1350
        else -> 1920
    }

private val FlexFilters = listOf("Original", "Mono", "Punch", "Warm", "Fade", "Slate")

private fun shareFilterSwatchBitmap(): ImageBitmap {
    val bmp = ImageBitmap(48, 48)
    val canvas = androidx.compose.ui.graphics.Canvas(bmp)
    val paint = Paint()
    paint.color = Color(0xFF1F2630)
    canvas.drawRect(0f, 0f, 48f, 48f, paint)
    paint.color = Color(0xFFE29D72)
    canvas.drawRect(0f, 0f, 48f, 22f, paint)
    paint.color = Color(0xFFD71921)
    canvas.drawCircle(Offset(31f, 30f), 11f, paint)
    paint.color = Color(0xFF3E6A8F)
    canvas.drawCircle(Offset(15f, 34f), 9f, paint)
    return bmp
}
private val FlexModes = listOf(
    "Editorial" to "EDITORIAL",
    "Black + red" to "OBSIDIAN",
    "Photo" to "PHOTO",
    "Minimal" to "MINIMAL",
    "Character" to "HERO",
    "Transparent" to "STICKER"
)

private val FlexAccent = Color(0xFFFF6668)
private val FlexFillAccent = Signal
private val IosGlass = Color(0xFF1C1C1E).copy(alpha = 0.90f)
private val FlexTrayDarkColors = darkColorScheme(
    primary = FlexFillAccent,
    onPrimary = Color.White,
    surface = Color(0xFF141519),
    surfaceContainer = Color(0xFF1C1D22),
    surfaceContainerLow = Color(0xFF101115),
    surfaceContainerHigh = Color(0xFF26272D),
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB4B6BE),
    outline = Color(0xFF3E4048),
    outlineVariant = Color(0xFF2B2D34)
)

internal fun shareColorFilter(filter: String): ColorFilter? {
    val matrix = when (filter) {
        "Mono" -> ColorMatrix().apply { setToSaturation(0f) }
        "Punch" -> ColorMatrix(
            floatArrayOf(
                1.18f, 0f, 0f, 0f, -12f,
                0f, 1.18f, 0f, 0f, -12f,
                0f, 0f, 1.18f, 0f, -12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "Warm" -> ColorMatrix(
            floatArrayOf(
                1.10f, 0.04f, 0f, 0f, 8f,
                0.02f, 1.03f, 0f, 0f, 4f,
                0f, 0f, 0.86f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "Fade" -> ColorMatrix(
            floatArrayOf(
                0.88f, 0.03f, 0.03f, 0f, 18f,
                0.02f, 0.88f, 0.03f, 0f, 18f,
                0.02f, 0.04f, 0.90f, 0f, 20f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "Slate" -> ColorMatrix(
            floatArrayOf(
                0.76f, 0.14f, 0.10f, 0f, -10f,
                0.14f, 0.78f, 0.12f, 0f, -8f,
                0.14f, 0.16f, 0.88f, 0f, -2f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        else -> return null
    }
    return ColorFilter.colorMatrix(matrix)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareEditor(s: PrototypeState, n: Navigator, preview: Boolean = false) {
    val content = s.shareContent()
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var busy by remember { mutableStateOf(false) }
    var exportRenderSize by remember { mutableStateOf<IntSize?>(null) }
    var result by remember { mutableStateOf("") }
    var trayOpen by remember { mutableStateOf(false) }
    var activeSubTray by remember { mutableStateOf("") } // "", "Filter"
    var sheetMode by remember { mutableStateOf("") } // "", "Source", "More"
    var lensFacingFront by remember { mutableStateOf(false) }
    var captureTrigger by remember { mutableIntStateOf(0) }
    var shutterFlash by remember { mutableStateOf(false) }
    var zoomRange by remember { mutableStateOf(1f..3f) }
    var cameraAvailable by remember { mutableStateOf(false) }
    var capabilities by remember { mutableStateOf(StudioCameraCapabilities()) }
    var exposureIndex by remember { mutableIntStateOf(0) }
    var torchEnabled by remember { mutableStateOf(false) }
    var exposureOpen by remember { mutableStateOf(false) }
    var gridVisible by remember { mutableStateOf(true) }
    var timerSeconds by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableStateOf<Int?>(null) }
    var countdownJob by remember { mutableStateOf<Job?>(null) }
    var capturePending by remember { mutableStateOf(false) }

    fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        countdown = null
    }

    fun requestCapture() {
        capturePending = true
        captureTrigger++
    }

    fun startCapture() {
        if (countdown != null) {
            cancelCountdown()
        } else if (timerSeconds == 0) {
            requestCapture()
        } else {
            countdownJob = scope.launch {
                for (remaining in timerSeconds downTo 1) {
                    countdown = remaining
                    delay(1000)
                }
                countdown = null
                countdownJob = null
                requestCapture()
            }
        }
    }

    DisposableEffect(Unit) { onDispose { countdownJob?.cancel() } }
    LaunchedEffect(lensFacingFront, s.shareTemplate) {
        cancelCountdown()
        exposureIndex = 0
        torchEnabled = false
        exposureOpen = false
    }
    LaunchedEffect(capturePending) {
        if (capturePending) {
            delay(8000)
            capturePending = false
            result = "Capture timed out. Try again."
        }
    }

    LaunchedEffect(s.units) {
        val expectedUnit = if (s.units == "Imperial") "Miles" else "Kilometres"
        if (s.shareUnits != expectedUnit) {
            s.shareUnits = expectedUnit
        }
    }
    LaunchedEffect(result) {
        if (result.isNotBlank()) {
            delay(2300)
            result = ""
        }
    }
    LaunchedEffect(shutterFlash) {
        if (shutterFlash) {
            delay(110)
            shutterFlash = false
        }
    }

    val media = rememberShareMedia(
        onPhoto = {
            capturePending = false
            cancelCountdown()
            s.sharePhoto = it
            if (s.shareTemplate !in listOf("Editorial", "Photo")) {
                s.shareTemplate = "Editorial"
            }
            s.photoBackground = s.shareTemplate == "Photo"
            s.sharePhotoZoom = 1f
            s.sharePhotoX = 0f
            s.sharePhotoY = 0f
        },
        onRoute = {
            s.shareRoute = it
            s.shareRouteVisible = true
            s.shareLayout = "Grid"
        },
        onResult = { result = it }
    )

    // Auto-attach workout journal gym photo if user attached one and hasn't manually picked a photo yet
    val photoStorage = LocalPhotoStorage.current
    LaunchedEffect(s.shareSource, s.shareSessionId, s.savedWorkouts.size) {
        if (s.sharePhoto == null && s.shareSource in setOf("Workout", "Body Map")) {
            val targetWorkout = if (s.shareSessionId.isBlank()) s.savedWorkouts.firstOrNull()
                else s.savedWorkouts.firstOrNull { it.id == s.shareSessionId }
            val wId = targetWorkout?.id.orEmpty()
            val label = s.workoutPhotoMap[wId]?.firstOrNull()
            if (wId.isNotBlank() && label != null && s.shareWorkoutPhotoAutoAppliedId != wId) {
                val bmp = s.progressPhotos[label] ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    photoStorage.loadPhotos(listOf(label))[label]
                }
                if (bmp != null) {
                    s.progressPhotos[label] = bmp
                    s.sharePhoto = bmp
                    s.shareWorkoutPhotoAutoAppliedId = wId
                    s.sharePhotoZoom = 1f; s.sharePhotoX = 0f; s.sharePhotoY = 0f
                }
            }
        }
    }

    val studioPalette = s.effectiveShareAccent(dark = true)
    val studioAccentFill = studioPalette.fillDark
    val studioAccentInk = studioPalette.darkInk
    val cameraSlotActive = liveCameraSupported && s.sharePhoto == null && s.shareTemplate == "Photo"
    val usingLiveCamera = cameraSlotActive && cameraAvailable
    val showsPhotoBackdrop = s.shareTemplate in listOf("Photo", "Editorial") && s.sharePhoto != null
    val hasCameraOrPhoto = usingLiveCamera || showsPhotoBackdrop
    val controlAccent = if (s.shareTemplate == "Photo") StudioRed else studioAccentInk
    LaunchedEffect(hasCameraOrPhoto) {
        if (!hasCameraOrPhoto && activeSubTray == "Filter") {
            activeSubTray = ""
        }
    }
    val dimensions = shareDimensions(s.shareRatio)
    val canExport = media.supported && !busy && !cameraSlotActive && (
        (s.shareTemplate == "Photo" && s.sharePhoto != null) || (s.shareTemplate != "Photo" && s.shareTemplateEnabled && content.hasData)
    )

    fun export(share: Boolean) {
        if (!canExport) return
        busy = true
        scope.launch {
            try {
                exportRenderSize = IntSize(dimensions.first, dimensions.second)
                repeat(2) { withFrameNanos { } }
                result = runCatching {
                    val snap = layer.toImageBitmap()
                    require(snap.width == dimensions.first && snap.height == dimensions.second) { "Preview is not ready yet." }
                    media.export(snap, dimensions.first, dimensions.second, share)
                }.getOrElse { it.message ?: "Could not export image." }
            } finally {
                exportRenderSize = null
                busy = false
            }
        }
    }

    val aspectTag = when (s.shareRatio) {
        "Square" -> "1:1"
        "Portrait" -> "4:5"
        else -> "9:16"
    }
    val igAspectBadge = when (s.shareRatio) {
        "Square" -> "1:1 SQ"
        "Portrait" -> "4:5 IG"
        else -> "9:16 IG"
    }
    val activeQuickDay = remember(s.shareSource, s.shareSessionId, s.shareCustomHeadline, s.savedWorkouts.size) {
        s.activeFlexQuickDayId()
    }
    val todayAutoMatch = remember(s.savedWorkouts.size, s.savedActivities.size, s.plans.size, s.restDays.size, s.workoutActive, s.workoutName) {
        s.resolveTodayFlex()
    }
    fun switchToMirrorMode() {
        cancelCountdown()
        trayOpen = false
        activeSubTray = ""
        s.shareTemplate = "Photo"
        s.shareTemplateEnabled = true
        s.photoBackground = true
        if (s.shareLayout != "Side" && s.shareLayout != "Strava") {
            s.shareLayout = "Side"
        }
        if (s.shareOverlayAnchor !in setOf("Left", "Right", "Bottom", "Off")) {
            s.shareOverlayAnchor = "Left"
        }
    }
    fun switchToCardMode() {
        cancelCountdown()
        trayOpen = false
        activeSubTray = ""
        if (s.shareTemplate == "Photo") {
            s.shareTemplate = if (s.shareSource == "Rest Day") "Minimal" else "Editorial"
        }
        s.shareTemplateEnabled = true
        s.photoBackground = false
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        if (s.shareTemplate == "Photo") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF101112))
                    .height(52.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clickable { cancelCountdown(); n.back() }
                        .semantics { contentDescription = "Go back" },
                    contentAlignment = Alignment.Center
                ) {
                    Glyph("back", Modifier.size(19.dp), color = Color.White)
                }

                // Clear 2-Way Mode Toggle: MIRROR (Pose / Camera / Photo) vs CARD (No-photo graphic)
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF191B22))
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(studioAccentFill)
                            .clickable { switchToMirrorMode() }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("MIRROR", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = studioPalette.onFillDark)
                    }
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .clickable { switchToCardMode() }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("CARD", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = Color.White.copy(alpha = 0.72f))
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF191B22))
                            .border(0.75.dp, if (s.shareRatio != "Story") studioAccentInk.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .clickable {
                                cancelCountdown()
                                s.shareRatio = when (s.shareRatio) {
                                    "Story" -> "Portrait"
                                    "Portrait" -> "Square"
                                    else -> "Story"
                                }
                            }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(igAspectBadge, fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (s.shareRatio != "Story") studioAccentInk else Color.White)
                    }
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (trayOpen) studioAccentFill.copy(alpha = 0.22f) else Color(0xFF191B22))
                            .border(0.75.dp, if (trayOpen) studioAccentInk else Color.White.copy(alpha = 0.14f), CircleShape)
                            .clickable { trayOpen = !trayOpen; if (!trayOpen) activeSubTray = "" }
                            .semantics { contentDescription = "More controls" },
                        contentAlignment = Alignment.Center
                    ) {
                        Glyph("settings", Modifier.size(16.dp), color = if (trayOpen) studioAccentInk else Color.White)
                    }
                }
            }
        } else {
        // Card editor controls
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clickable { n.back() }
                    .semantics { contentDescription = "Go back" },
                contentAlignment = Alignment.Center
            ) {
                Glyph("back", Modifier.size(19.dp), color = Color.White)
            }

            // Clear 2-Way Mode Toggle: MIRROR (Pose / Camera / Photo) vs CARD (No-photo graphic)
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF14151B))
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .clickable { switchToMirrorMode() }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("MIRROR", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = Color.White.copy(alpha = 0.72f))
                }
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(studioAccentFill)
                        .clickable { switchToCardMode() }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("CARD", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = studioPalette.onFillDark)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Aspect ratio quick-cycle pill (9:16 -> 4:5 -> 1:1)
                Box(
                    Modifier
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF14151B))
                        .border(0.75.dp, if (s.shareRatio != "Story") studioAccentInk.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                        .clickable {
                            s.shareRatio = when (s.shareRatio) {
                                "Story" -> "Portrait"
                                "Portrait" -> "Square"
                                else -> "Story"
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .semantics { contentDescription = "Aspect ratio $aspectTag" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        igAspectBadge,
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (s.shareRatio != "Story") studioAccentInk else Color.White
                    )
                }

                // High-contrast Save Pill CTA
                if (!cameraSlotActive) {
                    Box(
                        Modifier
                            .heightIn(min = 34.dp)
                            .clip(CircleShape)
                            .background(if (canExport) studioAccentFill else Color(0xFF1C1D24))
                            .clickable(enabled = canExport) { export(false) }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (busy) "..." else "Save",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canExport) studioPalette.onFillDark else Color.White.copy(alpha = 0.32f)
                        )
                    }
                }
            }
        }

        }

        // The viewfinder and export layer share the same aspect ratio.
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            val targetRatio = dimensions.first.toFloat() / dimensions.second
            val maxCardH = maxHeight.coerceAtLeast(1.dp)
            val maxCardW = maxWidth.coerceAtLeast(1.dp)
            val fitW = minOf(maxCardW, maxCardH * targetRatio).coerceAtLeast(1.dp)
            val fitH = (fitW / targetRatio).coerceAtLeast(1.dp)

            Box(
                Modifier
                    .size(fitW, fitH)
                    .clip(RoundedCornerShape(12.dp))
                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .background(Color.Black)
            ) {
                // Dark/light checkerboard visible ONLY behind editor preview when CLEAR (Transparent) is active
                if (s.shareTemplate == "Transparent" && !showsPhotoBackdrop && !(liveCameraSupported && s.shareTemplate == "Photo" && s.sharePhoto == null)) {
                    TransparencyCheckerboard(light = !s.shareWhite, modifier = Modifier.fillMaxSize())
                }

                if (liveCameraSupported && s.sharePhoto == null && s.shareTemplate == "Photo") {
                    LiveCameraViewfinder(
                        modifier = Modifier.fillMaxSize(),
                        lensFacingFront = lensFacingFront,
                        targetAspectRatio = targetRatio,
                        zoomRatio = s.sharePhotoZoom,
                        exposureIndex = exposureIndex,
                        torchEnabled = torchEnabled,
                        filter = s.shareFilter,
                        captureTrigger = captureTrigger,
                        onCaptured = { captured ->
                            capturePending = false
                            cancelCountdown()
                            shutterFlash = true
                            s.sharePhoto = captured
                            s.shareTemplate = "Photo"
                            s.photoBackground = true
                            s.sharePhotoZoom = 1f
                            s.sharePhotoX = 0f
                            s.sharePhotoY = 0f
                        },
                        onZoomRangeDetected = { detected ->
                            zoomRange = detected
                            if (s.sharePhotoZoom < detected.start || s.sharePhotoZoom > detected.endInclusive) {
                                s.sharePhotoZoom = s.sharePhotoZoom.coerceIn(detected.start, detected.endInclusive)
                            }
                        },
                        onCapabilitiesDetected = { detected ->
                            capabilities = detected
                            exposureIndex = exposureIndex.coerceIn(detected.exposureRange)
                            if (!detected.torchAvailable) torchEnabled = false
                        },
                        onCameraAvailable = { ready -> cameraAvailable = ready },
                        onCameraFallbackRequest = {
                            capturePending = false
                            result = "Live capture failed. Opening the system camera."
                            media.takePhoto()
                        },
                        onChooseGallery = { media.choosePhoto() }
                    )
                }

                // Pure exportable card layer (ZERO UI buttons inside!)
                FlexCardArtwork(
                    s = s,
                    liveCameraOverlay = cameraSlotActive,
                    showOverlayContent = !cameraSlotActive || cameraAvailable,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val output = exportRenderSize
                            if (output != null && size.width > 0f && size.height > 0f) {
                                val factor = output.width / size.width
                                layer.record(size = output) {
                                    scale(factor, pivot = Offset.Zero) { this@drawWithContent.drawContent() }
                                }
                                scale(1f / factor, pivot = Offset.Zero) { drawLayer(layer) }
                            } else {
                                layer.record { this@drawWithContent.drawContent() }
                                drawLayer(layer)
                            }
                        },
                    interactive = showsPhotoBackdrop
                )

                if (cameraSlotActive && cameraAvailable && !trayOpen) {
                    StudioViewfinder(
                        gridVisible, live = true, countdown = countdown,
                        onZoom = { factor -> s.sharePhotoZoom = (s.sharePhotoZoom * factor).coerceIn(zoomRange) },
                        modifier = Modifier.matchParentSize()
                    )
                }

                // Editor-only hint when Template Overlay is turned OFF on a non-Photo graphic mode
                if (!s.shareTemplateEnabled && !showsPhotoBackdrop && !cameraSlotActive) {
                    Box(
                        Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(16.dp))
                            .background(IosGlass)
                            .clickable { s.shareTemplateEnabled = true }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text("Overlay hidden · Tap to restore", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                val flashAlpha by animateFloatAsState(if (shutterFlash) 0.72f else 0f, animationSpec = tween(90))
                if (flashAlpha > 0.01f) {
                    Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = flashAlpha)))
                }
            }

            // Floating Zoom Dial at bottom center (ONLY when ^ tray is closed & Camera/Photo active)
            if (hasCameraOrPhoto && !trayOpen && s.shareTemplate == "Photo") {
                StudioZoomControl(
                    zoom = s.sharePhotoZoom,
                    range = if (usingLiveCamera) zoomRange else 1f..3f,
                    onZoom = { z ->
                        s.sharePhotoZoom = z
                        if (showsPhotoBackdrop) s.sharePhoto?.let { img ->
                            val lim = sharePhotoPanLimits(img.width.toFloat() / img.height, targetRatio, z)
                            s.sharePhotoX = s.sharePhotoX.coerceIn(-lim.first, lim.first)
                            s.sharePhotoY = s.sharePhotoY.coerceIn(-lim.second, lim.second)
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                )
            }

            // Solid iOS ^ Control Tray (zero bleed-through from preview layer; Filter thumbnails stay compact inline, Source & More use clean opaque sheets!)
            androidx.compose.animation.AnimatedVisibility(
                visible = trayOpen,
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                MaterialTheme(colorScheme = FlexTrayDarkColors.copy(primary = controlAccent)) {
                    CompositionLocalProvider(LocalContentColor provides Color.White) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0E0F13))
                                .padding(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.14f), thickness = 0.5.dp)

                            // Inline Photo Filter Swatch Strip (only inline strip so live photo remains 80%+ visible above)
                            AnimatedVisibility(visible = activeSubTray == "Filter" && hasCameraOrPhoto) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FlexFilters.forEach { filterName ->
                                        val active = s.shareFilter == filterName
                                        Column(
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { s.shareFilter = filterName }
                                                .padding(2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .border(if (active) 2.dp else 0.75.dp, if (active) controlAccent else Color.White.copy(alpha = 0.22f), RoundedCornerShape(9.dp))
                                            ) {
                                                val previewImg = s.sharePhoto ?: remember { shareFilterSwatchBitmap() }
                                                Image(previewImg, contentDescription = null, contentScale = ContentScale.Crop, colorFilter = shareColorFilter(filterName), modifier = Modifier.fillMaxSize())
                                            }
                                            Text(filterName, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = if (active) controlAccent else Color.White.copy(alpha = 0.78f))
                                        }
                                    }
                                }
                            }

                            // Primary Horizontal iOS Control Icon Strip (filtered to valid actions per mode)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (hasCameraOrPhoto) {
                                    IosTrayAction(
                                        accent = controlAccent,
                                        label = if (s.shareFilter == "Original") "Filter" else s.shareFilter,
                                        active = activeSubTray == "Filter" || s.shareFilter != "Original",
                                        onClick = { activeSubTray = if (activeSubTray == "Filter") "" else "Filter" }
                                    ) { tint -> FilterLensIcon(tint, Modifier.size(19.dp)) }

                                    if (s.shareWhite) {
                                        IosTrayAction(
                                            accent = controlAccent,
                                            label = "Dimmer ${(s.shareScrim * 100).toInt()}%",
                                            active = s.shareScrim > 0.3f,
                                            onClick = {
                                                s.shareScrim = when {
                                                    s.shareScrim < 0.15f -> 0.25f
                                                    s.shareScrim < 0.40f -> 0.45f
                                                    s.shareScrim < 0.60f -> 0.65f
                                                    else -> 0.0f
                                                }
                                            }
                                        ) { tint -> ContrastMoonIcon(tint, Modifier.size(18.dp)) }
                                    }
                                }

                                // Ink toggle works on Photo, Obsidian (dark/light surface), Hero (dark/light), Clear (white/dark ink)
                                if (s.shareTemplate !in listOf("Minimal", "Editorial") || showsPhotoBackdrop) {
                                    IosTrayAction(
                                        accent = controlAccent,
                                        label = if (s.shareWhite) "Light ink" else "Dark ink",
                                        active = !s.shareWhite,
                                        onClick = { s.shareWhite = !s.shareWhite }
                                    ) { tint -> Text("Aa", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = tint) }
                                }

                                IosTrayAction(
                                    accent = controlAccent,
                                    label = s.shareLayout,
                                    active = s.shareLayout != "Stacked",
                                    onClick = {
                                        s.shareLayout = when (s.shareLayout) {
                                            "Side" -> "Stacked"
                                            "Stacked" -> "Grid"
                                            "Grid" -> "Strava"
                                            else -> "Side"
                                        }
                                    }
                                ) { tint -> Glyph("stats", Modifier.size(17.dp), color = tint) }

                                IosTrayAction(
                                    accent = controlAccent,
                                    label = "Companion",
                                    active = s.shareCharacter,
                                    onClick = { s.shareCharacter = !s.shareCharacter }
                                ) { tint -> Glyph("you", Modifier.size(17.dp), color = tint) }

                                val sourceShort = when {
                                    s.shareSource == "Outdoor activity" -> "Activity"
                                    s.shareSource == "Exercise PR" -> "Exercise PR"
                                    s.shareSource == "Bukang-Liwayway" -> "Hunt"
                                    s.shareSource.endsWith("recap") -> s.shareSource.substringBefore(" ")
                                    s.shareSource in listOf("Workout", "Character") -> s.shareSource
                                    else -> "Badge"
                                }
                                IosTrayAction(
                                    accent = controlAccent,
                                    label = sourceShort,
                                    active = sheetMode == "Source",
                                    onClick = {
                                        activeSubTray = ""
                                        sheetMode = "Source"
                                    }
                                ) { tint -> Glyph("train", Modifier.size(17.dp), color = tint) }

                                IosTrayAction(
                                    accent = controlAccent,
                                    label = "More",
                                    active = sheetMode == "More",
                                    onClick = {
                                        activeSubTray = ""
                                        sheetMode = "More"
                                    }
                                ) { tint -> Text("•••", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tint) }
                            }
                        }
                    }
                }
            }

            // Floating Status Toast Pill (outside exportable layer)
            if (result.isNotBlank()) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp, start = 16.dp, end = 16.dp)
                        .clip(CircleShape)
                        .background(IosGlass)
                        .clickable { result = "" }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(result, fontSize = 11.5.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (s.shareTemplate == "Photo") {
            Column(
                Modifier.fillMaxWidth().background(Color(0xFF101112)).padding(top = 4.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (cameraSlotActive && cameraAvailable) {
                    // Live Mirror Posing Quick Controls: move stats off your body in 1 tap (Left / Right / Bottom / Clean) + Today Auto chip
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val todayChipLabel = "Today · ${todayAutoMatch.label}"
                        Box(
                            Modifier
                                .heightIn(min = 28.dp)
                                .clip(CircleShape)
                                .background(studioAccentFill.copy(alpha = 0.22f))
                                .border(0.75.dp, studioAccentInk, CircleShape)
                                .clickable { s.applyFlexTodayAuto() }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(todayChipLabel, fontFamily = LocalTamoType.current.mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                        }
                        listOf("Left" to "Left Rail", "Right" to "Right Rail", "Bottom" to "Bottom Bar", "Off" to "Clean Pose").forEach { (anchorId, anchorLabel) ->
                            val selected = s.shareOverlayAnchor == anchorId
                            Box(
                                Modifier
                                    .heightIn(min = 28.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) Color(0xFF282A33) else Color(0xFF17181E))
                                    .border(0.75.dp, if (selected) studioAccentInk else Color.White.copy(alpha = 0.14f), CircleShape)
                                    .clickable {
                                        s.shareOverlayAnchor = anchorId
                                        s.shareTemplateEnabled = anchorId != "Off"
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(anchorLabel, fontFamily = LocalTamoType.current.mono, fontSize = 9.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) studioAccentInk else Color.White.copy(alpha = 0.78f), maxLines = 1)
                            }
                        }
                    }
                    StudioTools(
                        grid = gridVisible,
                        timer = timerSeconds,
                        card = s.shareTemplateEnabled && s.shareOverlayAnchor != "Off",
                        capabilities = capabilities,
                        light = torchEnabled,
                        exposureOpen = exposureOpen,
                        onGrid = { gridVisible = !gridVisible },
                        onTimer = {
                            cancelCountdown()
                            timerSeconds = when (timerSeconds) { 0 -> 3; 3 -> 5; 5 -> 10; else -> 0 }
                        },
                        onCard = {
                            if (s.shareOverlayAnchor == "Off") {
                                s.shareOverlayAnchor = "Left"
                                s.shareTemplateEnabled = true
                            } else {
                                s.shareTemplateEnabled = !s.shareTemplateEnabled
                            }
                        },
                        onLight = { torchEnabled = !torchEnabled },
                        onExposure = { exposureOpen = !exposureOpen }
                    )
                    if (exposureOpen) StudioExposureControl(exposureIndex, capabilities) { exposureIndex = it }
                } else if (showsPhotoBackdrop) {
                    // 1-tap Today (Auto) + Workout Split & Rest Day selector
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlexQuickDayOptions.forEach { opt ->
                            val selectedDay = activeQuickDay == opt.id
                            val chipText = if (opt.id == "auto") "Today · ${todayAutoMatch.label}" else opt.label
                            Box(
                                Modifier
                                    .heightIn(min = 28.dp)
                                    .clip(CircleShape)
                                    .background(if (selectedDay) studioAccentFill.copy(alpha = 0.22f) else Color(0xFF17181E))
                                    .border(0.75.dp, if (selectedDay) studioAccentInk else Color.White.copy(alpha = 0.12f), CircleShape)
                                    .clickable { s.applyFlexQuickDay(opt) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    chipText,
                                    fontFamily = LocalTamoType.current.mono,
                                    fontSize = 9.5.sp,
                                    fontWeight = if (selectedDay) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedDay) studioAccentInk else Color.White.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val poseLabel = when (s.shareOverlayAnchor) {
                            "Right" -> "Pose: Right"
                            "Bottom" -> "Pose: Bottom"
                            "Off" -> "Clean Shot"
                            else -> "Pose: Left"
                        }
                        Box(
                            Modifier
                                .heightIn(min = 32.dp)
                                .clip(CircleShape)
                                .background(studioAccentFill.copy(alpha = 0.22f))
                                .border(1.dp, studioAccentInk, CircleShape)
                                .clickable {
                                    s.shareOverlayAnchor = when (s.shareOverlayAnchor) {
                                        "Left" -> "Right"
                                        "Right" -> "Bottom"
                                        "Bottom" -> "Off"
                                        else -> "Left"
                                    }
                                    s.shareTemplateEnabled = s.shareOverlayAnchor != "Off"
                                }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(poseLabel, fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                        }
                        Box(
                            Modifier
                                .heightIn(min = 32.dp)
                                .clip(CircleShape)
                                .background(if (s.sharePhotoFlipped) studioAccentFill.copy(alpha = 0.22f) else Color(0xFF1C1D24))
                                .border(1.dp, if (s.sharePhotoFlipped) studioAccentInk else Color.White.copy(alpha = 0.16f), CircleShape)
                                .clickable { s.sharePhotoFlipped = !s.sharePhotoFlipped }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Flip", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                        }
                        listOf(
                            Triple("Presets", "Templates", sheetMode == "Presets"),
                            Triple("Style", "Style", sheetMode == "Style"),
                            Triple("Anatomy", "Muscles", sheetMode == "Anatomy"),
                            Triple("Elements", "Edit", sheetMode == "Elements"),
                            Triple("Source", "Source", sheetMode == "Source")
                        ).forEach { (id, label, active) ->
                            Box(
                                Modifier
                                    .heightIn(min = 32.dp)
                                    .clip(CircleShape)
                                    .background(if (active) studioAccentFill else Color(0xFF1C1D24))
                                    .border(1.dp, if (active) studioAccentFill else Color.White.copy(alpha = 0.16f), CircleShape)
                                    .clickable { sheetMode = if (sheetMode == id) "" else id }
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                            }
                        }
                    }
                    Text("PREVIEW  /  DRAG OR PINCH TO CROP", Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, letterSpacing = 0.8.sp,
                        color = Color.White.copy(alpha = 0.65f))
                }
                StudioFilters(FlexFilters, s.shareFilter) { s.shareFilter = it }
                StudioModes(FlexModes) { mode ->
                    cancelCountdown()
                    trayOpen = false
                    activeSubTray = ""
                    s.shareTemplate = mode
                    s.shareTemplateEnabled = true
                    s.photoBackground = mode == "Photo"
                    if (mode == "Character") s.shareCharacter = true
                }
                if (showsPhotoBackdrop) {
                    StudioReviewActions(
                        enabled = canExport,
                        onRetake = {
                            s.sharePhoto = null
                            s.sharePhotoZoom = 1f
                            s.sharePhotoX = 0f
                            s.sharePhotoY = 0f
                        },
                        onSave = { export(false) },
                        onShare = { export(true) }
                    )
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF292B2D)).border(1.dp, Color(0xFF46484A), RoundedCornerShape(12.dp))
                                .clickable { cancelCountdown(); media.choosePhoto() }
                                .semantics { contentDescription = "Choose photo from gallery" },
                            contentAlignment = Alignment.Center
                        ) { GalleryStackIcon(Color.White, Modifier.size(21.dp)) }
                        StudioShutter(
                            enabled = !capturePending && (usingLiveCamera || (!liveCameraSupported && media.supported)),
                            counting = countdown != null,
                            onClick = { if (usingLiveCamera) startCapture() else media.takePhoto() }
                        )
                        if (usingLiveCamera && capabilities.frontAvailable) {
                            StudioFlipButton(lensFacingFront) {
                                cancelCountdown()
                                lensFacingFront = !lensFacingFront
                            }
                        } else Spacer(Modifier.size(48.dp))
                    }
                }
            }
        } else {
        // Card mode selector and export controls
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .padding(top = 4.dp)
        ) {
            // Solid Dark Bottom Studio Quick-Customize Dock (transparent on preview above; Presets, Style, Elements, Source, Filter)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .padding(top = 4.dp)
            ) {
                if (activeSubTray == "Filter" && hasCameraOrPhoto) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0E0F13))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlexFilters.forEach { filterName ->
                            val active = s.shareFilter == filterName
                            Column(
                                Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { s.shareFilter = filterName }
                                    .padding(2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(if (active) 2.dp else 0.75.dp, if (active) studioAccentInk else Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                                ) {
                                    val previewImg = s.sharePhoto ?: remember { shareFilterSwatchBitmap() }
                                    Image(previewImg, contentDescription = null, contentScale = ContentScale.Crop, colorFilter = shareColorFilter(filterName), modifier = Modifier.fillMaxSize())
                                }
                                Text(filterName, fontSize = 9.5.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = if (active) studioAccentInk else Color.White.copy(alpha = 0.75f))
                            }
                        }
                    }
                }

                // 1-tap Today (Auto) + Workout Split & Rest Day selector
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlexQuickDayOptions.forEach { opt ->
                        val selectedDay = activeQuickDay == opt.id
                        val chipText = if (opt.id == "auto") "Today · ${todayAutoMatch.label}" else opt.label
                        Box(
                            Modifier
                                .heightIn(min = 28.dp)
                                .clip(CircleShape)
                                .background(if (selectedDay) studioAccentFill.copy(alpha = 0.22f) else Color(0xFF121318))
                                .border(0.75.dp, if (selectedDay) studioAccentInk else Color.White.copy(alpha = 0.11f), CircleShape)
                                .clickable {
                                    activeSubTray = ""
                                    s.applyFlexQuickDay(opt)
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                chipText,
                                fontFamily = LocalTamoType.current.mono,
                                fontSize = 9.5.sp,
                                fontWeight = if (selectedDay) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedDay) studioAccentInk else Color.White.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Always-discoverable 1-tap customization pill strip above the dial
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val quickSourceLabel = when {
                        s.shareSource == "Outdoor activity" -> "Activity"
                        s.shareSource == "Exercise PR" -> "PR"
                        s.shareSource == "Rest Day" -> "Rest"
                        s.shareSource.endsWith("recap") -> s.shareSource.substringBefore(" ")
                        else -> s.shareSource
                    }
                    val quickLayoutLabel = when (s.shareLayout) {
                        "Side" -> "Mirror"
                        "Strava", "Sticker" -> "Strava"
                        "Grid" -> "Grid"
                        else -> "Editorial"
                    }
                    Box(
                        Modifier
                            .heightIn(min = 30.dp)
                            .clip(CircleShape)
                            .background(if (s.shareLayout == "Side" || s.shareLayout == "Strava") Color(0xFF262832) else Color(0xFF14151B))
                            .border(0.75.dp, if (s.shareLayout == "Side" || s.shareLayout == "Strava") studioAccentInk else Color.White.copy(alpha = 0.14f), CircleShape)
                            .clickable {
                                activeSubTray = ""
                                s.shareLayout = when (s.shareLayout) {
                                    "Side" -> "Stacked"
                                    "Stacked" -> "Grid"
                                    "Grid" -> "Strava"
                                    else -> "Side"
                                }
                            }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            quickLayoutLabel,
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (s.shareLayout == "Side" || s.shareLayout == "Strava") studioAccentInk else Color.White.copy(alpha = 0.88f),
                            maxLines = 1
                        )
                    }
                    listOf(
                        Triple("Presets", "Templates", sheetMode == "Presets"),
                        Triple("Style", "Style", sheetMode == "Style"),
                        Triple("Anatomy", "Muscles", sheetMode == "Anatomy"),
                        Triple("Elements", "Edit", sheetMode == "Elements"),
                        Triple("Source", quickSourceLabel, sheetMode == "Source")
                    ).forEach { (id, label, active) ->
                        Box(
                            Modifier
                                .heightIn(min = 30.dp)
                                .clip(CircleShape)
                                .background(if (active) studioAccentFill else Color(0xFF14151B))
                                .border(0.75.dp, if (active) studioAccentFill else Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable {
                                    activeSubTray = ""
                                    sheetMode = if (sheetMode == id) "" else id
                                }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                fontFamily = LocalTamoType.current.mono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) studioPalette.onFillDark else Color.White.copy(alpha = 0.88f),
                                maxLines = 1
                            )
                        }
                    }
                    if (hasCameraOrPhoto) {
                        val filterActive = activeSubTray == "Filter" || s.shareFilter != "Original"
                        Box(
                            Modifier
                                .heightIn(min = 30.dp)
                                .clip(CircleShape)
                                .background(if (filterActive) Color(0xFF262832) else Color(0xFF14151B))
                                .border(0.75.dp, if (filterActive) studioAccentInk else Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable { activeSubTray = if (activeSubTray == "Filter") "" else "Filter" }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (s.shareFilter == "Original") "Filter" else s.shareFilter,
                                fontFamily = LocalTamoType.current.mono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (filterActive) studioAccentInk else Color.White.copy(alpha = 0.88f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Center-Snapped Template Dial (safe initial sync + uniform 92dp items)
            val modeListState = rememberLazyListState()
            val snapFling = rememberSnapFlingBehavior(lazyListState = modeListState)
            val selectedIndex = FlexModes.indexOfFirst { it.first == s.shareTemplate }.coerceAtLeast(0)
            var dialReady by remember { mutableStateOf(false) }
            var programmaticScroll by remember { mutableStateOf(false) }
            var userDraggedDial by remember { mutableStateOf(false) }
            val isDialDragged by modeListState.interactionSource.collectIsDraggedAsState()

            LaunchedEffect(Unit) {
                modeListState.scrollToItem(selectedIndex)
                dialReady = true
            }
            LaunchedEffect(isDialDragged) {
                if (isDialDragged) userDraggedDial = true
            }
            LaunchedEffect(selectedIndex, dialReady) {
                if (!dialReady) return@LaunchedEffect
                programmaticScroll = true
                try {
                    modeListState.animateScrollToItem(selectedIndex)
                } finally {
                    programmaticScroll = false
                }
            }
            LaunchedEffect(modeListState.isScrollInProgress) {
                if (!dialReady) return@LaunchedEffect
                if (modeListState.isScrollInProgress && !programmaticScroll) {
                    userDraggedDial = true
                } else if (!modeListState.isScrollInProgress && userDraggedDial) {
                    userDraggedDial = false
                    val info = modeListState.layoutInfo
                    val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
                    val centered = info.visibleItemsInfo.minByOrNull { item ->
                        abs((item.offset + item.size / 2) - viewportCenter)
                    }?.index
                    if (centered != null && centered in FlexModes.indices && centered != selectedIndex) {
                        val modeId = FlexModes[centered].first
                        s.shareTemplate = modeId
                        s.shareTemplateEnabled = true
                        s.photoBackground = modeId == "Photo"
                        if (modeId == "Character") s.shareCharacter = true
                    }
                }
            }

            if (!media.supported) {
                Text(
                    "Preview mode · Camera & export require Android/iOS media bridge",
                    fontSize = 10.5.sp,
                    color = Color.White.copy(alpha = 0.56f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }

            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                val itemW = 92.dp
                val sidePad = ((maxWidth - itemW) / 2).coerceAtLeast(0.dp)
                LazyRow(
                    state = modeListState,
                    flingBehavior = snapFling,
                    contentPadding = PaddingValues(horizontal = sidePad),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(FlexModes) { index, (modeId, label) ->
                        val active = s.shareTemplateEnabled && index == selectedIndex
                        Box(
                            Modifier
                                .width(itemW)
                                .height(48.dp)
                                .clickable {
                                    s.shareTemplate = modeId
                                    s.shareTemplateEnabled = true
                                    s.photoBackground = modeId == "Photo"
                                    if (modeId == "Character") s.shareCharacter = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    label,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 1.3.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    color = when {
                                        active -> Color.White
                                        s.shareTemplateEnabled -> Color.White.copy(alpha = 0.54f)
                                        else -> Color.White.copy(alpha = 0.28f)
                                    },
                                    maxLines = 1
                                )
                                Box(
                                    Modifier
                                        .size(width = if (active) 14.dp else 4.dp, height = 2.dp)
                                        .clip(CircleShape)
                                        .background(if (active) studioAccentFill else Color.Transparent)
                                )
                            }
                        }
                    }
                }
                // Soft black edge fades so off-center labels feather cleanly like iPhone Camera
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .width(34.dp)
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent)))
                )
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .width(34.dp)
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black)))
                )
            }

            // Bottom 3-Button iPhone Shutter Deck (Zero text labels underneath!)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: 48dp Rounded-Square Gallery Button
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF1C1C1E))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(9.dp))
                        .clickable { media.choosePhoto() }
                        .semantics { contentDescription = "Choose photo from gallery" },
                    contentAlignment = Alignment.Center
                ) {
                    val thumb = s.sharePhoto
                    if (thumb != null) {
                        Image(
                            thumb,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = shareColorFilter(s.shareFilter),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        GalleryStackIcon(color = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                // Center: Authentic Apple Double-Ring Shutter (captures live photo OR returns cleanly to camera)
                val shutterInteraction = remember { MutableInteractionSource() }
                val pressed by shutterInteraction.collectIsPressedAsState()
                val innerScale by animateFloatAsState(
                    targetValue = if (pressed) 0.90f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                )
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(3.dp, Color.White.copy(alpha = if (media.supported) 1f else 0.45f), CircleShape)
                        .clickable(
                            interactionSource = shutterInteraction,
                            indication = null,
                            enabled = !busy
                        ) {
                            when {
                                usingLiveCamera -> captureTrigger++
                                s.shareTemplate == "Photo" && s.sharePhoto != null && liveCameraSupported && cameraAvailable -> {
                                    // Clear frozen shot back to live camera
                                    s.sharePhoto = null
                                    s.sharePhotoZoom = 1f
                                    s.sharePhotoX = 0f
                                    s.sharePhotoY = 0f
                                }
                                !liveCameraSupported || !cameraAvailable -> media.takePhoto()
                                else -> {
                                    s.shareTemplate = "Photo"
                                    s.photoBackground = true
                                }
                            }
                        }
                        .padding(5.5.dp)
                        .semantics { contentDescription = if (usingLiveCamera) "Capture photo" else "Open camera" },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { scaleX = innerScale; scaleY = innerScale }
                            .clip(CircleShape)
                            .background(if (media.supported) Color.White else Color.White.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        // Show crisp camera glyph when frozen or on graphic cards so shutter action is unambiguous
                        if (!usingLiveCamera) {
                            Glyph("camera", Modifier.size(24.dp), color = Color.Black)
                        }
                    }
                }

                // Right: 48dp Dark Translucent Circle (Flip in Live Camera / Share on Captured Photo & Graphic Cards)
                if (usingLiveCamera) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { lensFacingFront = !lensFacingFront }
                            .semantics { contentDescription = "Flip camera" },
                        contentAlignment = Alignment.Center
                    ) {
                        FlipLensIcon(color = Color.White, modifier = Modifier.size(21.dp))
                    }
                } else {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (canExport) 0.18f else 0.08f))
                            .clickable(enabled = canExport) { export(true) }
                            .semantics { contentDescription = "Share image" },
                        contentAlignment = Alignment.Center
                    ) {
                        IosShareIcon(
                            color = if (canExport) studioAccentInk else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        }
    }

    // Solid Dark Studio Customization Sheets (Presets, Style/Look, Elements, Source)
    if (sheetMode.isNotBlank()) {
        ModalBottomSheet(
            onDismissRequest = { sheetMode = "" },
            containerColor = Color(0xFF141519),
            contentColor = Color.White,
            dragHandle = {
                Box(
                    Modifier
                        .padding(top = 10.dp, bottom = 4.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.24f))
                )
            }
        ) {
            ShareStudioCustomizationSheet(
                sheetMode = sheetMode,
                s = s,
                content = content,
                accentFill = studioAccentFill,
                accentInk = studioAccentInk,
                hasCameraOrPhoto = hasCameraOrPhoto,
                media = media,
                onAppliedToApp = {
                    result = "Applied ${studioPalette.label}, ${s.shareFont} & anatomy look to app"
                },
                onDismiss = { sheetMode = "" }
            )
        }
    }
}

@Composable
internal fun IosTrayAction(
    label: String,
    active: Boolean,
    accent: Color = FlexFillAccent,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    Column(
        Modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (active) accent else Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            icon(Color.White)
        }
        Text(
            label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (active) FlexAccent else Color.White.copy(alpha = 0.78f),
            maxLines = 1
        )
    }
}

@Composable
private fun TransparencyCheckerboard(light: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.clipToBounds()) {
        val cell = 14.dp.toPx()
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        val c1 = if (light) Color(0xFFE6E8ED) else Color(0xFF1F2127)
        val c2 = if (light) Color(0xFFD2D6DF) else Color(0xFF131418)
        for (r in 0..rows) {
            for (c in 0..cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) c1 else c2,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }
    }
}

@Composable
private fun TemplateOverlayIcon(
    active: Boolean,
    accentFill: Color = FlexFillAccent,
    accentInk: Color = FlexAccent,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val tint = if (active) accentInk else Color.White.copy(alpha = 0.42f)
        val stroke = Stroke(1.75f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(tint, Offset(4f * u, 3f * u), Size(16f * u, 18f * u), CornerRadius(3f * u), style = stroke)
        drawLine(tint, Offset(8f * u, 9f * u), Offset(16f * u, 9f * u), 1.6f * u, StrokeCap.Round)
        drawLine(tint, Offset(8f * u, 13.5f * u), Offset(13.5f * u, 13.5f * u), 1.6f * u, StrokeCap.Round)
        if (active) {
            drawCircle(accentFill, 2f * u, Offset(18.5f * u, 4.5f * u))
        } else {
            drawLine(Color.White.copy(alpha = 0.72f), Offset(4f * u, 20f * u), Offset(20f * u, 4f * u), 2f * u, StrokeCap.Round)
        }
    }
}

@Composable
private fun ChevronIcon(up: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val yPeak = if (up) 8f * u else 16f * u
        val ySide = if (up) 15f * u else 9f * u
        val path = Path().apply { moveTo(5f * u, ySide); lineTo(12f * u, yPeak); lineTo(19f * u, ySide) }
        drawPath(path, color, style = Stroke(2.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun FilterLensIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val s = Stroke(1.8f * u)
        drawCircle(color, 5.2f * u, Offset(12f * u, 8.5f * u), style = s)
        drawCircle(color, 5.2f * u, Offset(8.5f * u, 14.8f * u), style = s)
        drawCircle(color, 5.2f * u, Offset(15.5f * u, 14.8f * u), style = s)
    }
}

@Composable
private fun ContrastMoonIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        drawCircle(color, 8f * u, Offset(12f * u, 12f * u), style = Stroke(1.8f * u))
        drawArc(color, -90f, 180f, true, Offset(4f * u, 4f * u), Size(16f * u, 16f * u))
    }
}

@Composable
private fun GalleryStackIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        drawRoundRect(color, Offset(4f * u, 4f * u), Size(16f * u, 16f * u), CornerRadius(3f * u), style = Stroke(1.8f * u))
        val mountain = Path().apply {
            moveTo(6f * u, 17f * u); lineTo(10.5f * u, 11.5f * u); lineTo(13.5f * u, 14.5f * u); lineTo(16f * u, 12f * u); lineTo(18f * u, 17f * u)
        }
        drawPath(mountain, color, style = Stroke(1.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, 1.4f * u, Offset(9f * u, 8.5f * u))
    }
}

@Composable
private fun FlipLensIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val stroke = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawArc(color, 25f, 130f, false, Offset(4f * u, 4f * u), Size(16f * u, 16f * u), style = stroke)
        drawArc(color, 205f, 130f, false, Offset(4f * u, 4f * u), Size(16f * u, 16f * u), style = stroke)
        val topArrow = Path().apply { moveTo(17f * u, 5f * u); lineTo(20f * u, 8f * u); lineTo(16f * u, 9f * u) }
        val botArrow = Path().apply { moveTo(7f * u, 19f * u); lineTo(4f * u, 16f * u); lineTo(8f * u, 15f * u) }
        drawPath(topArrow, color, style = stroke)
        drawPath(botArrow, color, style = stroke)
    }
}

@Composable
private fun IosShareIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val stroke = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color, Offset(12f * u, 14f * u), Offset(12f * u, 4f * u), 1.9f * u, StrokeCap.Round)
        val arrow = Path().apply { moveTo(8f * u, 8f * u); lineTo(12f * u, 4f * u); lineTo(16f * u, 8f * u) }
        drawPath(arrow, color, style = stroke)
        val tray = Path().apply {
            moveTo(6f * u, 12f * u); lineTo(6f * u, 19f * u); lineTo(18f * u, 19f * u); lineTo(18f * u, 12f * u)
        }
        drawPath(tray, color, style = stroke)
    }
}

@Composable
internal fun ShareArtwork(
    s: PrototypeState,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    liveCameraOverlay: Boolean = false,
    showOverlayContent: Boolean = true
) {
    val content = s.shareContent()
    val dims = shareDimensions(s.shareRatio)
    val paper = s.shareTemplate in listOf("Minimal", "Editorial")
    val transparent = s.shareTemplate == "Transparent"
    val image = s.sharePhoto
    val showsPhoto = s.shareTemplate == "Photo" && image != null
    val usesCameraBackdrop = showsPhoto || liveCameraOverlay

    val lightStudioCard = !usesCameraBackdrop && !paper && !transparent && !s.shareWhite
    val foreground = when {
        usesCameraBackdrop -> if (s.shareWhite) Color.White else Color(0xFF14161B)
        paper -> Color(0xFF14161B)
        transparent -> if (s.shareWhite) Color.White else Color(0xFF14161B)
        lightStudioCard -> Color(0xFF14161B)
        else -> Color.White
    }
    val background = when {
        liveCameraOverlay -> Color.Transparent
        showsPhoto -> Color(0xFF0A0B0E)
        transparent -> Color.Transparent
        s.shareTemplate == "Minimal" -> Color(0xFFF7F5F0)
        s.shareTemplate == "Editorial" -> Color(0xFFEDE9DE)
        lightStudioCard -> Color(0xFFF2F3F7)
        else -> Color(0xFF0C0D12)
    }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .aspectRatio(dims.first.toFloat() / dims.second)
            .background(background)
            .semantics {
                contentDescription = "Share card: ${content.title}. " + content.metrics.joinToString { "${it.label} ${it.value} ${it.unit}" }
            }
    ) {
        val scale = (maxWidth.value / 290f).coerceIn(.76f, 1.8f)
        val small = if (s.shareRatio == "Square") .88f else 1f
        val colorFilter = shareColorFilter(s.shareFilter)

        if (showsPhoto && image.width > 0 && image.height > 0 && maxWidth > 0.dp && maxHeight > 0.dp) {
            val photoRatio = image.width.toFloat() / image.height
            val frameRatio = maxWidth / maxHeight
            val baseWidth = if (photoRatio > frameRatio) maxHeight * photoRatio else maxWidth
            val baseHeight = baseWidth / photoRatio
            val density = LocalDensity.current
            val frameWidth = with(density) { maxWidth.toPx() }
            val frameHeight = with(density) { maxHeight.toPx() }
            val limits = sharePhotoPanLimits(photoRatio, frameRatio, s.sharePhotoZoom)
            Box(Modifier.matchParentSize().clipToBounds()) {
                Image(
                    image,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .requiredSize(baseWidth, baseHeight)
                        .align(Alignment.Center)
                        .graphicsLayer {
                            scaleX = s.sharePhotoZoom
                            scaleY = s.sharePhotoZoom
                            translationX = s.sharePhotoX.coerceIn(-limits.first, limits.first) * frameWidth
                            translationY = s.sharePhotoY.coerceIn(-limits.second, limits.second) * frameHeight
                        }
                )
                if (interactive) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .pointerInput(image, s.shareRatio) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    if (size.width <= 0 || size.height <= 0) return@detectTransformGestures
                                    s.sharePhotoZoom = (s.sharePhotoZoom * zoom).coerceIn(1f, 3f)
                                    val edge = sharePhotoPanLimits(photoRatio, frameRatio, s.sharePhotoZoom)
                                    s.sharePhotoX = (s.sharePhotoX + pan.x / size.width).coerceIn(-edge.first, edge.first)
                                    s.sharePhotoY = (s.sharePhotoY + pan.y / size.height).coerceIn(-edge.second, edge.second)
                                }
                            }
                    )
                }
            }
        } else if (!liveCameraOverlay && !paper && !transparent) {
            val gradTop = if (lightStudioCard) Color(0xFFF6F7FA) else Color(0xFF15171F)
            val gradBot = if (lightStudioCard) Color(0xFFE9ECF2) else Color(0xFF0A0B0F)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(gradTop, gradBot))))
            if (s.shareTemplate == "Character") {
                Box(Modifier.matchParentSize().background(Brush.radialGradient(listOf(Signal.copy(alpha = if (lightStudioCard) 0.14f else 0.24f), Color.Transparent))))
            }
        } else if (!liveCameraOverlay && s.shareTemplate == "Editorial" && s.shareTemplateEnabled) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding((12 * scale).dp)
                    .border(1.dp, foreground.copy(alpha = 0.18f))
            )
        }

        if (usesCameraBackdrop && s.shareTemplateEnabled && s.shareWhite && s.shareScrim > 0.02f) {
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = (s.shareScrim * 0.9f).coerceAtMost(0.68f)),
                        0.30f to Color.Transparent,
                        0.66f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = (s.shareScrim * 1.15f).coerceAtMost(0.76f))
                    )
                )
            )
        }

        if (s.shareTemplateEnabled && showOverlayContent) {
            val route = if (s.shareRouteVisible && s.shareSource == "Outdoor activity") s.shareRoute?.privateSegments(s.hideRouteEnds).orEmpty() else emptyList()
            val pad = (18 * scale).dp
            val metrics = content.metrics.filter { it.label !in s.shareHiddenMetrics }
            val textShadow = if ((usesCameraBackdrop || transparent) && s.shareWhite) Shadow(Color.Black.copy(alpha = 0.72f), Offset(0f, 2f), 8f) else Shadow.None
            val gridLayout = s.shareLayout == "Grid"
            val stravaLayout = s.shareLayout == "Strava"
            val isEditorial = s.shareTemplate == "Editorial"
            val isObsidian = s.shareTemplate == "Black + red"
            val isHero = s.shareTemplate == "Character"
            val isClear = transparent
            val squareCard = s.shareRatio == "Square"
            val workoutOverlayInfo = remember(s.shareSource, s.shareSessionId, s.savedWorkouts.size, s.weightUnit) {
                if (s.shareSource in setOf("Workout", "Body Map")) {
                    val w = if (s.shareSessionId.isBlank()) s.savedWorkouts.firstOrNull() else s.savedWorkouts.find { it.id == s.shareSessionId }
                    w?.let { it to s.computeWorkoutJournalSummary(it) }
                } else null
            }
            val rankOverlay = remember(s.shareSource, s.savedWorkouts.size, s.savedActivities.size, s.unlockedAchievements.size) {
                if (s.shareSource == "Rank") s.computeTamoRank() else null
            }
            val femaleShare = remember(s.gender, s.exerciseAthlete) {
                s.exerciseAthlete == ExerciseAthleteVariant.Female || s.gender.equals("Female", ignoreCase = true)
            }

            val glassBg = if (s.shareWhite) Color(0xFF0B0C10).copy(alpha = (0.52f + s.shareScrim * 0.33f).coerceAtMost(0.82f))
            else Color.White.copy(alpha = 0.84f)
            val glassBorder = if (s.shareWhite) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.14f)

            val heroAvatarMax = when {
                usesCameraBackdrop && squareCard -> (maxHeight * 0.14f).coerceIn(34.dp, 50.dp)
                usesCameraBackdrop -> (maxHeight * 0.18f).coerceIn(42.dp, 72.dp)
                isHero && squareCard -> if (route.isNotEmpty()) 58.dp else 84.dp
                isHero -> (maxHeight * 0.34f).coerceIn(52.dp, 156.dp)
                squareCard -> if (route.isNotEmpty()) 42.dp else 52.dp
                else -> (maxHeight * 0.19f).coerceIn(42.dp, 72.dp)
            }
            val routeSize = (if (squareCard) 62f else 92f) * scale * small

            @Composable
            fun MetricCluster(center: Boolean) {
                val heroSize = if (!usesCameraBackdrop && !isClear) (if (squareCard) 28f else 36f) * scale * small else (if (squareCard) 25f else 31f) * scale * small
                val subSize = (if (squareCard) 15f else 18f) * scale * small
                val align = if (center) Alignment.CenterHorizontally else Alignment.Start

                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = align,
                    verticalArrangement = Arrangement.spacedBy(((if (squareCard) 6f else 10f) * scale * small).dp)
                ) {
                    // Header bar per template
                    if (isEditorial && !usesCameraBackdrop) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("TAMO / FLEX", fontFamily = LocalTamoType.current.mono, fontSize = (9.5f * scale).sp, letterSpacing = (1.4 * scale).sp, fontWeight = FontWeight.Bold, color = if (lightStudioCard) Color(0xFFA31016) else Color(0xFFFF6668))
                            Text((workoutOverlayInfo?.second?.split?.badge ?: content.title).uppercase(), fontFamily = LocalTamoType.current.mono, fontSize = (9.5f * scale).sp, letterSpacing = (1.1 * scale).sp, color = foreground.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        HorizontalDivider(color = foreground.copy(alpha = 0.2f))
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((6 * scale).dp)
                        ) {
                            if (isObsidian) {
                                Box(Modifier.width((3 * scale).dp).height((13 * scale).dp).background(Signal))
                            } else {
                                Box(Modifier.size((5.5f * scale).dp).clip(CircleShape).background(Signal))
                            }
                            Text(
                                content.title.uppercase(),
                                fontFamily = LocalTamoType.current.mono,
                                fontSize = (9.5f * scale).coerceAtLeast(8.5f).sp,
                                letterSpacing = (1.5f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(shadow = textShadow),
                                color = foreground.copy(alpha = 0.94f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (rankOverlay != null) {
                        val rowHoriz: Arrangement.Horizontal = if (center) Arrangement.Center else Arrangement.Start
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = rowHoriz,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TamoRankEmblem(rankOverlay.tier, rankOverlay.division, size = (44 * scale * small).dp)
                        }
                    } else if (s.shareSource == "Body Map" || (workoutOverlayInfo != null && (isClear || (isEditorial && !squareCard)))) {
                        val journal = workoutOverlayInfo?.second
                        val primRegs = journal?.primaryRegions
                            ?: s.computeMuscleHeatMap(FlexPeriodWindow.D30).filter { it.effectiveSets >= 2.0 }.map { it.region }.toSet()
                        val secRegs = journal?.secondaryRegions ?: emptySet()
                        val bodyRowHoriz: Arrangement.Horizontal = if (center) Arrangement.Center else Arrangement.Start
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = bodyRowHoriz,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnatomicalStickerSilhouette(
                                female = femaleShare,
                                primaryRegions = primRegs,
                                secondaryRegions = secRegs,
                                preferBack = journal?.split in setOf(WorkoutSplitKind.PullDay, WorkoutSplitKind.LowerBody),
                                darkSurface = s.shareWhite,
                                modifier = Modifier.width((38 * scale * small).dp).height((78 * scale * small).dp)
                            )
                            if (s.shareSource == "Workout" && journal != null && journal.exerciseLines.isNotEmpty() && !usesCameraBackdrop) {
                                Spacer(Modifier.width((10 * scale).dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((2.5f * scale).dp)) {
                                    val wU = normalizeWeightUnit(s.weightUnit).uppercase()
                                    journal.exerciseLines.take(3).forEach { line ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(line.name, fontSize = (9.5f * scale).sp, color = foreground.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Spacer(Modifier.width((4 * scale).dp))
                                            Text(
                                                if (line.volumeKg > 0.0) "${formatVolume(line.volumeKg, s.weightUnit)} $wU" else line.bestSetSummary,
                                                fontFamily = LocalTamoType.current.mono,
                                                fontSize = (9f * scale).sp,
                                                color = foreground.copy(alpha = 0.68f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (metrics.isNotEmpty()) {
                        if (stravaLayout) {
                            // Strava-inspired prominent GPS route trace + bold hero + 3-column horizontal telemetry bar
                            if (route.isNotEmpty()) {
                                ShareRouteView(
                                    route,
                                    Signal,
                                    foreground,
                                    Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .size((routeSize * 1.48f).dp)
                                )
                            }
                            ShareHeroMetricView(metrics.first(), foreground, (heroSize * 1.06f).sp, scale * small, true, textShadow)
                            val rowStats = metrics.drop(1).take(3)
                            if (rowStats.isNotEmpty()) {
                                HorizontalDivider(color = foreground.copy(alpha = 0.22f))
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = (2 * scale).dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    rowStats.forEachIndexed { idx, m ->
                                        if (idx > 0) {
                                            Box(Modifier.width(1.dp).height((26 * scale).dp).background(foreground.copy(alpha = 0.18f)))
                                        }
                                        Box(Modifier.weight(1f).padding(horizontal = (3 * scale).dp), contentAlignment = Alignment.Center) {
                                            val rowFont = subSize * (if (rowStats.size >= 3) 0.68f else 0.88f)
                                            ShareSecondaryMetricView(m, foreground, rowFont.sp, scale * small, true, textShadow)
                                        }
                                    }
                                }
                            }
                        } else if (route.isNotEmpty() && gridLayout) {
                            val gridHeroSize = (heroSize * 0.78f).coerceAtMost(28f * scale * small)
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy((10 * scale).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.weight(1f)) {
                                    ShareHeroMetricView(metrics.first(), foreground, gridHeroSize.sp, scale * small, false, textShadow)
                                }
                                ShareRouteView(route, Signal, foreground, Modifier.size(routeSize.dp))
                            }
                            val rest = metrics.drop(1)
                            if (rest.isNotEmpty()) {
                                HorizontalDivider(color = foreground.copy(alpha = 0.16f))
                                rest.chunked(2).forEach { pair ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((10 * scale).dp)) {
                                        pair.forEach { m ->
                                            Box(Modifier.weight(1f)) {
                                                ShareSecondaryMetricView(m, foreground, subSize.sp, scale * small, false, textShadow)
                                            }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            ShareHeroMetricView(metrics.first(), foreground, heroSize.sp, scale * small, center, textShadow)
                            if (route.isNotEmpty()) {
                                ShareRouteView(
                                    route,
                                    Signal,
                                    foreground,
                                    Modifier.align(if (center) Alignment.CenterHorizontally else Alignment.Start).size(routeSize.dp)
                                )
                            }
                            val rest = metrics.drop(1)
                            if (rest.isNotEmpty()) {
                                HorizontalDivider(color = foreground.copy(alpha = 0.14f))
                                rest.chunked(2).forEach { pair ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((10 * scale).dp)) {
                                        pair.forEach { m ->
                                            Box(Modifier.weight(1f)) {
                                                ShareSecondaryMetricView(m, foreground, subSize.sp, scale * small, center && pair.size == 1, textShadow)
                                            }
                                        }
                                        if (pair.size == 1 && !center) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else if (!usesCameraBackdrop) {
                        Text("Log a session to display metrics.", color = foreground.copy(alpha = 0.72f), fontSize = (12 * scale).sp, textAlign = if (center) TextAlign.Center else TextAlign.Start)
                    }
                }
            }

            @Composable
            fun FooterBrand(center: Boolean) {
                val contentCol = @Composable {
                    Column(
                        horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy((3 * scale).dp)
                    ) {
                        if (s.shareXp && content.hasData && content.xp > 0) {
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(Signal)
                                    .padding(horizontal = (9 * scale).dp, vertical = (2.5f * scale).dp)
                            ) {
                                Text("+${content.xp} XP", fontFamily = LocalTamoType.current.mono, fontSize = (8.5f * scale).coerceAtLeast(8f).sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (s.shareBrand) {
                            Text("TAMO.", fontFamily = LocalTamoType.current.heading, fontSize = (15 * scale * small).sp, fontWeight = FontWeight.Black, letterSpacing = (2.2f * scale).sp, style = TextStyle(shadow = textShadow), color = foreground)
                            Text("TRAIN · GROW · REPEAT", fontFamily = LocalTamoType.current.mono, fontSize = (7.5f * scale).coerceAtLeast(7f).sp, letterSpacing = (1.3f * scale).sp, style = TextStyle(shadow = textShadow), color = foreground.copy(alpha = 0.78f))
                        }
                    }
                }
                if (usesCameraBackdrop && !s.shareWhite && (s.shareBrand || (s.shareXp && content.hasData && content.xp > 0))) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape((12 * scale).dp))
                            .background(glassBg)
                            .border(0.75.dp, glassBorder, RoundedCornerShape((12 * scale).dp))
                            .padding(horizontal = (12 * scale).dp, vertical = (6 * scale).dp)
                    ) { contentCol() }
                } else {
                    contentCol()
                }
            }

            if (usesCameraBackdrop) {
                val safeZoomPad = if (squareCard) 48f else 56f
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = pad)
                        .padding(top = ((if (squareCard) 12f else 16f) * scale).dp, bottom = safeZoomPad.dp),
                    verticalArrangement = Arrangement.spacedBy((6 * scale).dp)
                ) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val density = LocalDensity.current
                        var overlayHeightPx by remember { mutableFloatStateOf(0f) }
                        val overlayHeightDp = with(density) { overlayHeightPx.toDp() }
                        val travel = (maxHeight - overlayHeightDp).coerceAtLeast(0.dp)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .offset(y = travel * s.sharePosition)
                                .onSizeChanged { overlayHeightPx = it.height.toFloat() }
                        ) {
                                if (!s.shareWhite) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape((16 * scale).dp))
                                            .background(glassBg)
                                            .border(0.75.dp, glassBorder, RoundedCornerShape((16 * scale).dp))
                                            .padding(((if (squareCard) 10f else 14f) * scale).dp)
                                    ) { MetricCluster(center = stravaLayout || !gridLayout) }
                                } else {
                                    MetricCluster(center = stravaLayout || !gridLayout)
                                }
                        }
                    }
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy((3 * scale).dp)
                    ) {
                        if (s.shareCharacter) Avatar(s.appearance, heroAvatarMax, idle = false)
                        FooterBrand(center = true)
                    }
                }
            } else {
                // Balanced vertical poster layout (weight(1f) body guarantees FooterBrand never clips on 1:1 Square!)
                val centerAll = !gridLayout && !isEditorial
                val vPad = ((if (squareCard) 14f else 22f) * scale).dp
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = pad, vertical = vPad),
                    horizontalAlignment = if (centerAll) Alignment.CenterHorizontally else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(((if (squareCard) 8f else 14f) * scale).dp)
                ) {
                    Box(
                        Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isHero) {
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(((if (squareCard) 6f else 12f) * scale * small).dp)
                            ) {
                                if (s.shareCharacter) Avatar(s.appearance, heroAvatarMax, idle = false)
                                MetricCluster(center = !gridLayout)
                            }
                        } else if (isObsidian) {
                            val cardFill = if (lightStudioCard) Color.White else Color(0xFF14161D)
                            val cardEdge = if (lightStudioCard) Color.Black.copy(alpha = 0.14f) else Color(0xFF282B36)
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape((18 * scale).dp))
                                    .background(cardFill)
                                    .border(1.dp, cardEdge, RoundedCornerShape((18 * scale).dp))
                                    .padding(((if (squareCard) 12f else 16f) * scale).dp),
                                verticalArrangement = Arrangement.spacedBy(((if (squareCard) 6f else 12f) * scale * small).dp)
                            ) {
                                MetricCluster(center = !gridLayout)
                                if (s.shareCharacter) {
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Avatar(s.appearance, heroAvatarMax, idle = false)
                                    }
                                }
                            }
                        } else if (s.shareTemplate == "Minimal") {
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = if (centerAll) Alignment.CenterHorizontally else Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(((if (squareCard) 8f else 14f) * scale * small).dp)
                            ) {
                                HorizontalDivider(color = foreground.copy(alpha = 0.18f))
                                MetricCluster(center = !gridLayout)
                                if (s.shareCharacter) {
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Avatar(s.appearance, heroAvatarMax, idle = false)
                                    }
                                }
                                HorizontalDivider(color = foreground.copy(alpha = 0.18f))
                            }
                        } else if (isClear) {
                            // Strava-style borderless floating sticker when Strava layout is active or light-scrim off; clean frosted card when dimmed
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .let { mod ->
                                        if (!stravaLayout && s.shareScrim >= 0.4f) {
                                            mod.clip(RoundedCornerShape((18 * scale).dp))
                                                .background(glassBg)
                                                .border(0.75.dp, glassBorder, RoundedCornerShape((18 * scale).dp))
                                                .padding(((if (squareCard) 12f else 16f) * scale).dp)
                                        } else mod
                                    },
                                horizontalAlignment = if (centerAll || stravaLayout) Alignment.CenterHorizontally else Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(((if (squareCard) 6f else 10f) * scale * small).dp)
                            ) {
                                MetricCluster(center = !gridLayout || stravaLayout)
                                if (s.shareCharacter) {
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Avatar(s.appearance, heroAvatarMax, idle = false)
                                    }
                                }
                                if (s.shareBrand || (s.shareXp && content.hasData && content.xp > 0)) {
                                    HorizontalDivider(color = foreground.copy(alpha = 0.18f))
                                    Box(
                                        Modifier.fillMaxWidth(),
                                        contentAlignment = if (centerAll || stravaLayout) Alignment.Center else Alignment.CenterStart
                                    ) {
                                        FooterBrand(center = centerAll || stravaLayout)
                                    }
                                }
                            }
                        } else {
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = (6 * scale).dp),
                                verticalArrangement = Arrangement.spacedBy(((if (squareCard) 8f else 14f) * scale * small).dp)
                            ) {
                                MetricCluster(center = !gridLayout)
                                if (s.shareCharacter) {
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Avatar(s.appearance, heroAvatarMax, idle = false)
                                    }
                                }
                            }
                        }
                    }

                    if (!isClear) {
                        Box(
                            Modifier.fillMaxWidth(),
                            contentAlignment = if (centerAll) Alignment.Center else Alignment.CenterStart
                        ) {
                            FooterBrand(center = centerAll)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShareHeroMetricView(metric: ShareMetric, color: Color, fontSize: TextUnit, scale: Float, center: Boolean, shadow: Shadow = Shadow.None) {
    Column(horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start, verticalArrangement = Arrangement.spacedBy((2 * scale).dp)) {
        Text(
            metric.label.uppercase(),
            fontFamily = LocalTamoType.current.mono,
            color = color.copy(alpha = .76f),
            fontWeight = FontWeight.Medium,
            fontSize = (9f * scale).coerceAtLeast(8f).sp,
            letterSpacing = (0.9f * scale).sp,
            style = TextStyle(shadow = shadow)
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy((4 * scale).dp)
        ) {
            Text(
                metric.value,
                modifier = Modifier.weight(1f, fill = false),
                fontFamily = LocalTamoType.current.heading,
                color = color,
                fontWeight = FontWeight.Black,
                fontSize = fontSize,
                lineHeight = fontSize * 1.08f,
                letterSpacing = (-.8f * scale).sp,
                textAlign = if (center) TextAlign.Center else TextAlign.Start,
                style = TextStyle(shadow = shadow, fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (metric.unit.isNotBlank()) {
                Text(
                    metric.unit,
                    modifier = Modifier.padding(bottom = (3 * scale).dp),
                    fontFamily = LocalTamoType.current.heading,
                    color = color.copy(alpha = 0.86f),
                    fontWeight = FontWeight.Bold,
                    fontSize = (fontSize.value * 0.56f).sp,
                    style = TextStyle(shadow = shadow),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
internal fun ShareSecondaryMetricView(metric: ShareMetric, color: Color, fontSize: TextUnit, scale: Float, center: Boolean, shadow: Shadow = Shadow.None) {
    Column(horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start, verticalArrangement = Arrangement.spacedBy((2 * scale).dp)) {
        Text(
            metric.label.uppercase(),
            fontFamily = LocalTamoType.current.mono,
            color = color.copy(alpha = .72f),
            fontWeight = FontWeight.Medium,
            fontSize = (8.5f * scale).coerceAtLeast(7.5f).sp,
            letterSpacing = (0.8f * scale).sp,
            style = TextStyle(shadow = shadow),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            metric.value + (if (metric.unit.isBlank()) "" else " ${metric.unit}"),
            fontFamily = LocalTamoType.current.heading,
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            lineHeight = fontSize * 1.15f,
            letterSpacing = (-.3f * scale).sp,
            textAlign = if (center) TextAlign.Center else TextAlign.Start,
            style = TextStyle(shadow = shadow, fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ShareRouteView(segments: List<List<ShareRoutePoint>>, trailColor: Color, markerColor: Color, modifier: Modifier) {
    val points = remember(segments) { projectShareRoute(segments) }
    Canvas(modifier.semantics { contentDescription = "Trail route outline" }) {
        val padding = 8.dp.toPx()
        val width = size.width - padding * 2
        val height = size.height - padding * 2
        points.forEach { part ->
            val path = Path()
            part.forEachIndexed { i, p ->
                val x = padding + p.x * width
                val y = padding + p.y * height
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, trailColor.copy(alpha = .25f), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, trailColor, style = Stroke(2.6f.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        val first = points.firstOrNull()?.firstOrNull()
        val last = points.lastOrNull()?.lastOrNull()
        first?.let { p ->
            val c = Offset(padding + p.x * width, padding + p.y * height)
            drawCircle(markerColor, 4.dp.toPx(), c)
            drawCircle(trailColor, 2.dp.toPx(), c)
        }
        last?.let { p ->
            val c = Offset(padding + p.x * width, padding + p.y * height)
            drawCircle(trailColor.copy(alpha = .35f), 7.dp.toPx(), c)
            drawCircle(trailColor, 3.5.dp.toPx(), c)
        }
    }
}

@Composable
private fun FlexSheetLabel(text: String) {
    Text(
        text,
        fontFamily = LocalTamoType.current.mono,
        fontSize = 10.5.sp,
        letterSpacing = 1.2.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.White.copy(alpha = 0.56f),
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun FlexGroupedSurface(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1F2026)),
        content = content
    )
}

@Composable
private fun FlexSheetSwitchRow(label: String, checked: Boolean, divider: Boolean = true, onChange: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = FlexFillAccent,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                    uncheckedTrackColor = Color(0xFF393B44),
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
        if (divider) HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
    }
}

@Composable
private fun FlexSheetChoiceRow(
    title: String,
    subtitle: String = "",
    selected: Boolean,
    divider: Boolean = true,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    fontSize = 14.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (destructive) Color(0xFFFF453A) else if (selected) FlexAccent else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(subtitle, fontSize = 12.sp, color = Color.White.copy(alpha = 0.56f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (selected) {
                Box(
                    Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(FlexFillAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✓", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
            }
        }
        if (divider) HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
    }
}

@Composable
private fun FlexHorizontalPills(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val active = item == selected
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(if (active) FlexFillAccent else Color(0xFF23252C))
                    .clickable { onSelect(item) }
                    .padding(horizontal = 15.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    item,
                    fontSize = 12.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) Color.White else Color.White.copy(alpha = 0.88f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FlexSegmentedBar(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1F2026))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { opt ->
            val active = opt == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) Color(0xFF32343D) else Color.Transparent)
                    .clickable { onSelect(opt) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    opt,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) FlexAccent else Color.White.copy(alpha = 0.72f)
                )
            }
        }
    }
}

@Composable
private fun FlexPrecisionSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    val tag = when {
        fraction < 0.28f -> "Top"
        fraction > 0.72f -> "Bottom"
        else -> "Center"
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White)
            Text(tag, fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = FlexAccent)
        }
        var widthPx by remember { mutableFloatStateOf(1f) }
        fun emitForX(x: Float) {
            val f = (x / widthPx).coerceIn(0f, 1f)
            onChange(range.start + f * (range.endInclusive - range.start))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(range) {
                    detectTapGestures { offset -> emitForX(offset.x) }
                }
                .pointerInput(range) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        emitForX(change.position.x)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxWidth().height(24.dp)) {
                val r = 10.dp.toPx()
                val usable = (size.width - r * 2).coerceAtLeast(1f)
                val cx = r + fraction * usable
                val cy = size.height / 2f
                val trackH = 4.dp.toPx()
                drawRoundRect(
                    color = Color(0xFF3A3C46),
                    topLeft = Offset(r, cy - trackH / 2f),
                    size = Size(usable, trackH),
                    cornerRadius = CornerRadius(trackH / 2f)
                )
                drawRoundRect(
                    color = FlexFillAccent,
                    topLeft = Offset(r, cy - trackH / 2f),
                    size = Size((cx - r).coerceAtLeast(0f), trackH),
                    cornerRadius = CornerRadius(trackH / 2f)
                )
                drawCircle(Color.Black.copy(alpha = 0.35f), r + 1.5.dp.toPx(), Offset(cx, cy + 1.dp.toPx()))
                drawCircle(Color.White, r, Offset(cx, cy))
            }
        }
    }
}
