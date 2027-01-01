package com.example.tamo.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.ColorMatrixColorFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ExifInterface
import android.media.ImageReader
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.provider.Settings
import android.util.Size as AndroidSize
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicReference

internal actual val liveCameraSupported: Boolean = true

private fun androidColorFilterFor(filter: String): ColorMatrixColorFilter? {
    val cm = when (filter) {
        "Mono" -> android.graphics.ColorMatrix().apply { setSaturation(0f) }
        "Punch" -> android.graphics.ColorMatrix(
            floatArrayOf(
                1.18f, 0f, 0f, 0f, -12f,
                0f, 1.18f, 0f, 0f, -12f,
                0f, 0f, 1.18f, 0f, -12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "Warm" -> android.graphics.ColorMatrix(
            floatArrayOf(
                1.10f, 0.04f, 0f, 0f, 8f,
                0.02f, 1.03f, 0f, 0f, 4f,
                0f, 0f, 0.86f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "Fade" -> android.graphics.ColorMatrix(
            floatArrayOf(
                0.88f, 0.03f, 0.03f, 0f, 18f,
                0.02f, 0.88f, 0.03f, 0f, 18f,
                0.02f, 0.04f, 0.90f, 0f, 20f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "Slate" -> android.graphics.ColorMatrix(
            floatArrayOf(
                0.76f, 0.14f, 0.10f, 0f, -10f,
                0.14f, 0.78f, 0.12f, 0f, -8f,
                0.14f, 0.16f, 0.88f, 0f, -2f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        else -> return null
    }
    return ColorMatrixColorFilter(cm)
}

private fun displayRotationDegrees(context: Context): Int {
    val rot = runCatching {
        if (Build.VERSION.SDK_INT >= 30) context.display.rotation else Surface.ROTATION_0
    }.getOrDefault(Surface.ROTATION_0)
    return when (rot) {
        Surface.ROTATION_90 -> 90
        Surface.ROTATION_180 -> 180
        Surface.ROTATION_270 -> 270
        else -> 0
    }
}

private fun applyCenterCropTransform(
    textureView: TextureView,
    previewSize: AndroidSize,
    sensorOrientation: Int,
    displayDegrees: Int,
    extraMatrixZoom: Float
) {
    val vw = textureView.width.toFloat()
    val vh = textureView.height.toFloat()
    if (vw <= 0f || vh <= 0f) return

    val rotated = (sensorOrientation + displayDegrees) % 180 != 0
    val bufW = if (rotated) previewSize.height.toFloat() else previewSize.width.toFloat()
    val bufH = if (rotated) previewSize.width.toFloat() else previewSize.height.toFloat()

    val matrix = Matrix()
    val viewRect = RectF(0f, 0f, vw, vh)
    val bufferRect = RectF(0f, 0f, bufH, bufW)
    val centerX = viewRect.centerX()
    val centerY = viewRect.centerY()

    if (displayDegrees == 90 || displayDegrees == 270) {
        bufferRect.offset(centerX - bufferRect.centerX(), centerY - bufferRect.centerY())
        matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL)
        val scale = max(vh / previewSize.height.toFloat(), vw / previewSize.width.toFloat()) * extraMatrixZoom.coerceAtLeast(1f)
        matrix.postScale(scale, scale, centerX, centerY)
        matrix.postRotate((90 * (displayDegrees / 90 - 2)).toFloat(), centerX, centerY)
    } else {
        val viewRatio = vw / vh
        val bufRatio = bufW / bufH
        var sx = if (bufRatio > viewRatio) bufRatio / viewRatio else 1f
        var sy = if (bufRatio > viewRatio) 1f else viewRatio / bufRatio
        val clampZoom = extraMatrixZoom.coerceAtLeast(1f)
        sx *= clampZoom
        sy *= clampZoom
        matrix.setScale(sx, sy, centerX, centerY)
        if (displayDegrees == 180) {
            matrix.postRotate(180f, centerX, centerY)
        }
    }
    textureView.setTransform(matrix)
}

private fun applyZoomToRequest(
    builder: CaptureRequest.Builder,
    characteristics: CameraCharacteristics?,
    desiredZoom: Float
): Boolean {
    if (characteristics == null) return false
    if (Build.VERSION.SDK_INT >= 30) {
        val range = characteristics.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)
        if (range != null) {
            builder.set(CaptureRequest.CONTROL_ZOOM_RATIO, desiredZoom.coerceIn(range.lower, range.upper))
            return true
        }
    }
    val active = characteristics.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE) ?: return false
    val maxDigital = characteristics.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f
    val clamped = desiredZoom.coerceIn(1f, maxDigital.coerceAtLeast(1f))
    if (clamped <= 1.01f) {
        builder.set(CaptureRequest.SCALER_CROP_REGION, active)
        return true
    }
    val cropW = (active.width() / clamped).roundToInt().coerceAtLeast(1)
    val cropH = (active.height() / clamped).roundToInt().coerceAtLeast(1)
    val left = active.left + ((active.width() - cropW) / 2).coerceAtLeast(0)
    val top = active.top + ((active.height() - cropH) / 2).coerceAtLeast(0)
    builder.set(CaptureRequest.SCALER_CROP_REGION, Rect(left, top, left + cropW, top + cropH))
    return true
}

private data class StillFrame(val ratio: Float, val front: Boolean, val rotation: Int)

private fun applyStudioLighting(
    builder: CaptureRequest.Builder,
    characteristics: CameraCharacteristics?,
    exposureIndex: Int,
    torchEnabled: Boolean
) {
    val range = characteristics?.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
    if (range != null) builder.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, exposureIndex.coerceIn(range.lower, range.upper))
    if (characteristics?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) {
        builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
        builder.set(CaptureRequest.FLASH_MODE, if (torchEnabled) CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF)
    }
}

private fun decodeStillFrame(bytes: ByteArray, frame: StillFrame): Bitmap {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    require(bounds.outWidth > 0 && bounds.outHeight > 0)
    val options = BitmapFactory.Options().apply {
        inSampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > 3200) inSampleSize *= 2
    }
    var bitmap = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options))
    val orientation = runCatching {
        ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED)
    }.getOrDefault(ExifInterface.ORIENTATION_UNDEFINED)
    val transform = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { setRotate(90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { setRotate(270f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(270f)
            else -> if (bitmap.width > bitmap.height && frame.rotation in listOf(90, 270) && frame.ratio < 1f) {
                setRotate(frame.rotation.toFloat())
            }
        }
        if (frame.front) postScale(-1f, 1f)
    }
    if (!transform.isIdentity) {
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
        if (rotated !== bitmap) bitmap.recycle()
        bitmap = rotated
    }
    val crop = studioCrop(bitmap.width, bitmap.height, frame.ratio)
    val cropped = Bitmap.createBitmap(bitmap, crop.x, crop.y, crop.width, crop.height)
    if (cropped !== bitmap) bitmap.recycle()
    return cropped
}

@SuppressLint("MissingPermission")
@Composable
internal actual fun LiveCameraViewfinder(
    modifier: Modifier,
    lensFacingFront: Boolean,
    targetAspectRatio: Float,
    zoomRatio: Float,
    exposureIndex: Int,
    torchEnabled: Boolean,
    filter: String,
    captureTrigger: Int,
    onCaptured: (ImageBitmap) -> Unit,
    onZoomRangeDetected: (ClosedFloatingPointRange<Float>) -> Unit,
    onCapabilitiesDetected: (StudioCameraCapabilities) -> Unit,
    onCameraAvailable: (Boolean) -> Unit,
    onCameraFallbackRequest: () -> Unit,
    onChooseGallery: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var lifecycleActive by remember { mutableStateOf(true) }
    var permanentlyDenied by remember { mutableStateOf(false) }
    var cameraFailed by remember { mutableStateOf(false) }
    var sessionReady by remember { mutableStateOf(false) }
    var retryToken by remember { mutableIntStateOf(0) }
    var captureStill by remember { mutableStateOf<(() -> Unit)?>(null) }
    var lastTrigger by remember { mutableIntStateOf(captureTrigger) }
    val latestCaptured by rememberUpdatedState(onCaptured)
    val latestFallback by rememberUpdatedState(onCameraFallbackRequest)
    val latestZoom by rememberUpdatedState(zoomRatio)
    val latestExposure by rememberUpdatedState(exposureIndex)
    val latestTorch by rememberUpdatedState(torchEnabled)
    val latestCapabilities by rememberUpdatedState(onCapabilitiesDetected)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    LaunchedEffect(hasPermission, cameraFailed, sessionReady) {
        onCameraAvailable(hasPermission && !cameraFailed && sessionReady)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    lifecycleActive = true
                }
                Lifecycle.Event.ON_PAUSE -> {
                    lifecycleActive = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (!granted) {
            val activity = context as? Activity
            permanentlyDenied = activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
        }
    }

    if (!hasPermission || cameraFailed) {
        Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(listOf(Color(0xFF202227), Color(0xFF050507))))
                    .padding(28.dp)
                    .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.85f)))
                )
            )
            Column(
                Modifier
                    .padding(24.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1C1C1E).copy(alpha = 0.86f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Glyph("camera", Modifier.size(28.dp), color = Color.White)
                Text(
                    if (cameraFailed) "Camera hardware unavailable"
                    else if (permanentlyDenied) "Camera access blocked"
                    else "Camera preview",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    if (cameraFailed) "Retry opening the lens, pick from Gallery, or open the system camera."
                    else if (permanentlyDenied) "Allow Camera access in Settings to shoot live flex photos, or pick directly from Gallery."
                    else "Allow camera access to shoot live flex photos with templates and filters.",
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (cameraFailed) {
                        Box(
                            Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFD60A))
                                .clickable {
                                    cameraFailed = false
                                    retryToken++
                                }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Retry", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    } else if (permanentlyDenied) {
                        Box(
                            Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFD60A))
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.fromParts("package", context.packageName, null)
                                            }
                                        )
                                    }
                                }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Open settings", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    } else {
                        Box(
                            Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFD60A))
                                .clickable { launcher.launch(Manifest.permission.CAMERA) }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Enable camera", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }

                    Box(
                        Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { onChooseGallery() }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Gallery", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .clickable { onCameraFallbackRequest() }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Use system camera", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.72f))
                }
            }
        }
        return
    }

    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var previewSizeRef by remember { mutableStateOf(AndroidSize(1440, 1080)) }
    var sensorOrientationRef by remember { mutableIntStateOf(90) }
    var characteristicsRef by remember { mutableStateOf<CameraCharacteristics?>(null) }
    var hardwareZoomActive by remember { mutableStateOf(false) }
    var activeSession by remember { mutableStateOf<CameraCaptureSession?>(null) }
    var activeRequestBuilder by remember { mutableStateOf<CaptureRequest.Builder?>(null) }
    var cameraHandler by remember { mutableStateOf<Handler?>(null) }

    val displayDegrees = displayRotationDegrees(context)

    LaunchedEffect(textureViewRef, filter) {
        val tv = textureViewRef ?: return@LaunchedEffect
        runCatching {
            val cf = androidColorFilterFor(filter)
            if (cf == null) {
                tv.setLayerType(android.view.View.LAYER_TYPE_NONE, null)
            } else {
                tv.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, Paint().apply { colorFilter = cf })
            }
        }
    }

    LaunchedEffect(zoomRatio, activeSession, activeRequestBuilder, hardwareZoomActive, textureViewRef, previewSizeRef, targetAspectRatio) {
        val session = activeSession
        val builder = activeRequestBuilder
        val handler = cameraHandler
        val tv = textureViewRef
        var appliedHw = false
        if (session != null && builder != null && handler != null && handler.looper.thread.isAlive && characteristicsRef != null) {
            appliedHw = runCatching {
                val ok = applyZoomToRequest(builder, characteristicsRef, zoomRatio)
                if (ok) session.setRepeatingRequest(builder.build(), null, handler)
                ok
            }.getOrDefault(false)
        }
        if (tv != null) {
            val matrixZoom = if (appliedHw) 1f else zoomRatio.coerceAtLeast(1f)
            runCatching {
                applyCenterCropTransform(tv, previewSizeRef, sensorOrientationRef, displayDegrees, matrixZoom)
            }
        }
    }

    LaunchedEffect(exposureIndex, torchEnabled, activeSession, activeRequestBuilder) {
        val session = activeSession ?: return@LaunchedEffect
        val builder = activeRequestBuilder ?: return@LaunchedEffect
        val handler = cameraHandler ?: return@LaunchedEffect
        if (!handler.looper.thread.isAlive) return@LaunchedEffect
        runCatching {
            applyStudioLighting(builder, characteristicsRef, exposureIndex, torchEnabled)
            session.setRepeatingRequest(builder.build(), null, handler)
        }
    }

    LaunchedEffect(captureTrigger) {
        if (captureTrigger != lastTrigger) {
            lastTrigger = captureTrigger
            captureStill?.invoke() ?: latestFallback()
        }
    }

    val currentLens by rememberUpdatedState(lensFacingFront)
    val currentRatio by rememberUpdatedState(targetAspectRatio)

    DisposableEffect(hasPermission, lifecycleActive, lensFacingFront, textureViewRef, retryToken) {
        val tv = textureViewRef ?: return@DisposableEffect onDispose {}
        if (!hasPermission || !lifecycleActive) return@DisposableEffect onDispose {}
        val manager = runCatching { context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }.getOrNull()
        if (manager == null) {
            cameraFailed = true
            return@DisposableEffect onDispose {}
        }
        val thread = HandlerThread("tamo-camera").apply { start() }
        val handler = Handler(thread.looper)
        cameraHandler = handler
        var cameraDevice: CameraDevice? = null
        var captureSession: CameraCaptureSession? = null
        var previewSurface: Surface? = null
        var stillReader: ImageReader? = null
        var closed = false
        val pendingFrame = AtomicReference<StillFrame?>(null)

        fun cleanupSession() {
            sessionReady = false
            captureStill = null
            pendingFrame.set(null)
            activeSession = null
            activeRequestBuilder = null
            runCatching { captureSession?.close() }
            captureSession = null
            runCatching { cameraDevice?.close() }
            cameraDevice = null
            runCatching { previewSurface?.release() }
            previewSurface = null
            runCatching { stillReader?.close() }
            stillReader = null
        }

        fun openCameraWhenReady() {
            if (closed || !tv.isAvailable) return
            val targetFacing = if (currentLens) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
            val cameraId = runCatching {
                manager.cameraIdList.firstOrNull { id ->
                    manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == targetFacing
                } ?: manager.cameraIdList.firstOrNull()
            }.getOrNull()
            if (cameraId == null) {
                cameraFailed = true
                return
            }

            val chars = runCatching { manager.getCameraCharacteristics(cameraId) }.getOrNull()
            characteristicsRef = chars
            val exposure = chars?.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
            val frontAvailable = runCatching {
                manager.cameraIdList.any { manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT }
            }.getOrDefault(false)
            latestCapabilities(StudioCameraCapabilities(
                exposureRange = if (exposure != null) exposure.lower..exposure.upper else 0..0,
                exposureStep = chars?.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP)?.toFloat() ?: 0f,
                torchAvailable = chars?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true,
                frontAvailable = frontAvailable
            ))
            val sensorOri = chars?.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
            sensorOrientationRef = sensorOri

            val zoomRange = runCatching {
                if (Build.VERSION.SDK_INT >= 30) {
                    chars?.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)?.let { it.lower..it.upper }
                        ?: (1f..(chars?.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f).coerceAtLeast(1f))
                } else {
                    val maxZ = chars?.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f
                    1f..maxZ.coerceAtLeast(1f)
                }
            }.getOrDefault(1f..3f)
            onZoomRangeDetected(zoomRange)

            val desiredPreviewRatio = if (currentRatio <= 0.7f) 16f / 9f else 4f / 3f
            val chosenSize = runCatching {
                val map = chars?.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                val sizes = map?.getOutputSizes(SurfaceTexture::class.java).orEmpty()
                val previewSizes = sizes.filter { it.width.toLong() * it.height <= 1920L * 1080 && it.width >= 640 }
                previewSizes.minWithOrNull(
                    compareBy<AndroidSize> { abs((it.width.toFloat() / it.height) - desiredPreviewRatio) }
                        .thenByDescending { it.width * it.height }
                ) ?: sizes.minByOrNull { it.width.toLong() * it.height } ?: AndroidSize(1440, 1080)
            }.getOrDefault(AndroidSize(1440, 1080))
            previewSizeRef = chosenSize
            tv.post { runCatching { applyCenterCropTransform(tv, chosenSize, sensorOri, displayDegrees, 1f) } }

            val jpegSize = runCatching {
                val sizes = chars?.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                    ?.getOutputSizes(ImageFormat.JPEG).orEmpty()
                sizes
                    .filter { it.width.toLong() * it.height <= 12_500_000L && maxOf(it.width, it.height) <= 4096 }
                    .sortedWith(compareBy<AndroidSize> {
                        if (abs(it.width.toFloat() / it.height - chosenSize.width.toFloat() / chosenSize.height) < 0.035f) 0 else 1
                    }.thenByDescending { it.width.toLong() * it.height })
                    .firstOrNull() ?: sizes.minByOrNull { it.width.toLong() * it.height }
            }.getOrNull()
            if (jpegSize == null) {
                cameraFailed = true
                return
            }
            val reader = runCatching { ImageReader.newInstance(jpegSize.width, jpegSize.height, ImageFormat.JPEG, 2) }.getOrNull()
            if (reader == null) {
                cameraFailed = true
                return
            }
            stillReader = reader
            reader.setOnImageAvailableListener({ source ->
                val image = runCatching { source.acquireNextImage() }.getOrNull() ?: return@setOnImageAvailableListener
                val bytes = try {
                    val buffer = image.planes[0].buffer
                    ByteArray(buffer.remaining()).also { buffer.get(it) }
                } finally { image.close() }
                val frame = pendingFrame.getAndSet(null) ?: return@setOnImageAvailableListener
                val bitmap = runCatching { decodeStillFrame(bytes, frame) }.getOrNull()
                mainHandler.post {
                    if (!closed) {
                        if (bitmap != null) latestCaptured(bitmap.asImageBitmap()) else latestFallback()
                    }
                }
            }, handler)

            runCatching {
                manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                    override fun onOpened(device: CameraDevice) {
                        if (closed || !tv.isAvailable) {
                            runCatching { device.close() }
                            return
                        }
                        cameraDevice = device
                        runCatching {
                            val st = tv.surfaceTexture ?: error("SurfaceTexture unavailable")
                            st.setDefaultBufferSize(chosenSize.width, chosenSize.height)
                            val surface = Surface(st)
                            previewSurface = surface
                            val requestBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                addTarget(surface)
                                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                                hardwareZoomActive = applyZoomToRequest(this, chars, zoomRatio)
                                applyStudioLighting(this, chars, latestExposure, latestTorch)
                            }
                            activeRequestBuilder = requestBuilder
                            @Suppress("DEPRECATION")
                            device.createCaptureSession(listOf(surface, reader.surface), object : CameraCaptureSession.StateCallback() {
                                override fun onConfigured(session: CameraCaptureSession) {
                                    if (closed) {
                                        runCatching { session.close() }
                                        return
                                    }
                                    captureSession = session
                                    activeSession = session
                                    runCatching {
                                        if (!closed && handler.looper.thread.isAlive) {
                                            session.setRepeatingRequest(requestBuilder.build(), null, handler)
                                            captureStill = {
                                                val front = currentLens
                                                val rotation = if (front) (sensorOri + displayDegrees) % 360
                                                    else (sensorOri - displayDegrees + 360) % 360
                                                val frame = StillFrame(currentRatio.coerceAtLeast(0.1f), front, rotation)
                                                if (pendingFrame.compareAndSet(null, frame)) {
                                                    runCatching {
                                                        val shot = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                                                            addTarget(reader.surface)
                                                            set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                                                            set(CaptureRequest.JPEG_ORIENTATION, rotation)
                                                            set(CaptureRequest.JPEG_QUALITY, 95.toByte())
                                                            applyZoomToRequest(this, chars, latestZoom)
                                                            applyStudioLighting(this, chars, latestExposure, latestTorch)
                                                        }
                                                        session.capture(shot.build(), object : CameraCaptureSession.CaptureCallback() {
                                                            override fun onCaptureFailed(session: CameraCaptureSession, request: CaptureRequest, failure: android.hardware.camera2.CaptureFailure) {
                                                                if (pendingFrame.getAndSet(null) != null) mainHandler.post { if (!closed) latestFallback() }
                                                            }
                                                        }, handler)
                                                    }.onFailure {
                                                        pendingFrame.set(null)
                                                        mainHandler.post { if (!closed) latestFallback() }
                                                    }
                                                }
                                            }
                                            sessionReady = true
                                        }
                                    }.onFailure {
                                        cameraFailed = true
                                    }
                                }
                                override fun onConfigureFailed(session: CameraCaptureSession) {
                                    cleanupSession()
                                    cameraFailed = true
                                }
                            }, handler)
                        }.onFailure {
                            cleanupSession()
                            cameraFailed = true
                        }
                    }
                    override fun onDisconnected(device: CameraDevice) {
                        if (closed) return
                        cleanupSession()
                        cameraFailed = true
                    }
                    override fun onError(device: CameraDevice, error: Int) {
                        if (closed) return
                        cleanupSession()
                        cameraFailed = true
                    }
                }, handler)
            }.onFailure {
                cleanupSession()
                cameraFailed = true
            }
        }

        if (tv.isAvailable) {
            openCameraWhenReady()
        } else {
            tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                    runCatching { applyCenterCropTransform(tv, previewSizeRef, sensorOrientationRef, displayDegrees, 1f) }
                    openCameraWhenReady()
                }
                override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                    runCatching { applyCenterCropTransform(tv, previewSizeRef, sensorOrientationRef, displayDegrees, 1f) }
                }
                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                    cleanupSession()
                    return true
                }
                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
            }
        }

        onDispose {
            closed = true
            cameraHandler = null
            tv.surfaceTextureListener = null
            cleanupSession()
            runCatching { thread.quitSafely() }
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).also { tv ->
                textureViewRef = tv
                tv.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                    runCatching { applyCenterCropTransform(tv, previewSizeRef, sensorOrientationRef, displayDegrees, 1f) }
                }
            }
        },
        update = { tv ->
            textureViewRef = tv
            tv.scaleX = if (lensFacingFront) -1f else 1f
        },
        modifier = modifier
    )
}
