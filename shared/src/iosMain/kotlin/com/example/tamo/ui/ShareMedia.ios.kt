@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.example.tamo.ui

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.UIKit.UIImage
import kotlin.coroutines.resume

@Composable
internal actual fun rememberShareMedia(
    onPhoto: (ImageBitmap) -> Unit,
    onRoute: (ShareRoute) -> Unit,
    onResult: (String) -> Unit
): ShareMedia {
    val host = IosStudioBridge.host
    val scope = rememberCoroutineScope()
    val photo by rememberUpdatedState(onPhoto)
    val route by rememberUpdatedState(onRoute)
    val result by rememberUpdatedState(onResult)
    fun imageListener() = object : IosStudioImageListener {
        override fun onImage(image: UIImage?) {
            if (image == null) return
            scope.launch {
                runCatching { withContext(Dispatchers.Default) { image.toStudioBitmap() } }
                    .onSuccess { photo(it); result("Photo added. Drag or pinch to crop.") }
                    .onFailure { result("Could not open the photograph.") }
            }
        }
    }
    return remember(host) { object : ShareMedia {
        override val supported = host != null
        override fun choosePhoto() { host?.choosePhoto(imageListener()) ?: result("Photo library unavailable.") }
        override fun takePhoto() { host?.takePhoto(imageListener()) ?: result("Camera unavailable.") }
        override fun chooseRoute() {
            host?.chooseRoute(object : IosStudioRouteListener {
                override fun onRoute(text: String?, error: String?) {
                    if (error != null) { result(error); return }
                    if (text == null) return
                    runCatching { parseShareGpx(text) }
                        .onSuccess { route(it); result("GPX route added.") }
                        .onFailure { result(it.message ?: "Could not open the route.") }
                }
            }) ?: result("File picker unavailable.")
        }
        override suspend fun export(image: ImageBitmap, width: Int, height: Int, share: Boolean): String {
            if (host == null) return "Image export unavailable."
            val native = withContext(Dispatchers.Default) { image.toStudioUIImage() }
            return withContext(Dispatchers.Main) {
                suspendCancellableCoroutine { continuation ->
                    host.exportImage(native, width, height, share, object : IosStudioExportListener {
                        override fun onExport(message: String) { if (continuation.isActive) continuation.resume(message) }
                    })
                }
            }
        }
    } }
}
