@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.example.tamo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIApplicationOpenSettingsURLString
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

internal actual val liveCameraSupported: Boolean get() = IosStudioBridge.host != null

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
    val session = remember { IosStudioBridge.host?.createCamera() } ?: return
    val scope = rememberCoroutineScope()
    val captured by rememberUpdatedState(onCaptured)
    val fallback by rememberUpdatedState(onCameraFallbackRequest)
    val available by rememberUpdatedState(onCameraAvailable)
    val zoomDetected by rememberUpdatedState(onZoomRangeDetected)
    val capabilitiesDetected by rememberUpdatedState(onCapabilitiesDetected)
    var status by remember { mutableStateOf("starting") }
    var retry by remember { mutableIntStateOf(0) }
    var lastTrigger by remember { mutableIntStateOf(captureTrigger) }
    var disposed by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var foreground by remember { mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }

    DisposableEffect(lifecycleOwner, session) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> foreground = true
                Lifecycle.Event.ON_STOP -> { foreground = false; status = "starting"; session.stop() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(session) {
        onDispose { disposed = true; session.stop() }
    }
    LaunchedEffect(lensFacingFront, retry, foreground) {
        if (!foreground) return@LaunchedEffect
        status = "starting"
        session.start(lensFacingFront, object : IosStudioReadyListener {
            override fun onReady(ready: Boolean) {
                if (disposed || !foreground) return
                status = if (ready) "ready" else "blocked"
                if (ready) {
                    zoomDetected(session.minZoom..session.maxZoom)
                    capabilitiesDetected(StudioCameraCapabilities(
                        session.minExposure..session.maxExposure, session.exposureStep,
                        session.hasTorch, session.hasFront
                    ))
                }
            }
        })
    }
    LaunchedEffect(status) { available(status == "ready") }
    LaunchedEffect(session, status, zoomRatio, exposureIndex, torchEnabled) {
        if (status == "ready") session.setControls(zoomRatio, exposureIndex, torchEnabled)
    }
    LaunchedEffect(session, filter) { session.setFilter(filter) }
    LaunchedEffect(captureTrigger) {
        if (lastTrigger != captureTrigger) {
            lastTrigger = captureTrigger
            session.capture(targetAspectRatio, object : IosStudioImageListener {
                override fun onImage(image: UIImage?) {
                    if (disposed || !foreground) return
                    if (image == null) { fallback(); return }
                    scope.launch {
                        val bitmap = runCatching { withContext(Dispatchers.Default) { image.toStudioBitmap() } }.getOrNull()
                        if (bitmap != null) captured(bitmap) else fallback()
                    }
                }
            })
        }
    }
    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        if (status != "blocked") {
            UIKitView(factory = { session.makePreview() }, modifier = Modifier.fillMaxSize(),
                properties = UIKitInteropProperties(interactionMode = null))
        }
        if (status == "starting") Text("Opening camera…", color = Color.White, fontSize = 13.sp)
        if (status == "blocked") {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Camera unavailable", color = Color.White, fontSize = 17.sp)
                Text("Allow camera access in Settings, or choose a photo from your library.", color = Color.White.copy(alpha = .75f), fontSize = 13.sp)
                listOf<Pair<String, () -> Unit>>(
                    "Retry" to { retry += 1 },
                    "Settings" to {
                        NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
                            UIApplication.sharedApplication.openURL(it, options = emptyMap<Any?, Any>(), completionHandler = null)
                        }
                    },
                    "Gallery" to onChooseGallery
                ).forEach { (label, action) ->
                    Box(Modifier.clip(RoundedCornerShape(24.dp)).background(Color(0xFF303234))
                        .clickable(onClick = action).padding(horizontal = 20.dp, vertical = 10.dp)) {
                        Text(label, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
