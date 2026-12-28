@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.example.tamo.ui

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIView
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import platform.posix.memcpy

/** Native host interfaces keep the AVFoundation session in the iOS application. */
interface IosStudioReadyListener { fun onReady(ready: Boolean) }
interface IosStudioImageListener { fun onImage(image: UIImage?) }
interface IosStudioRouteListener { fun onRoute(text: String?, error: String?) }
interface IosStudioExportListener { fun onExport(message: String) }

interface IosStudioCameraSession {
    val minZoom: Float
    val maxZoom: Float
    val minExposure: Int
    val maxExposure: Int
    val exposureStep: Float
    val hasTorch: Boolean
    val hasFront: Boolean
    fun makePreview(): UIView
    fun start(front: Boolean, listener: IosStudioReadyListener)
    fun setControls(zoom: Float, exposure: Int, torch: Boolean)
    fun setFilter(filter: String)
    fun capture(ratio: Float, listener: IosStudioImageListener)
    fun stop()
}

interface IosStudioHost {
    fun createCamera(): IosStudioCameraSession
    fun choosePhoto(listener: IosStudioImageListener)
    fun takePhoto(listener: IosStudioImageListener)
    fun chooseRoute(listener: IosStudioRouteListener)
    fun exportImage(image: UIImage, width: Int, height: Int, share: Boolean, listener: IosStudioExportListener)
}

object IosStudioBridge { var host: IosStudioHost? = null }

internal fun UIImage.toStudioBitmap(): ImageBitmap {
    val data = requireNotNull(UIImageJPEGRepresentation(this, 0.97))
    require(data.length > 0u && data.length <= Int.MAX_VALUE.toULong())
    val bytes = ByteArray(data.length.toInt())
    bytes.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
    val image = Image.makeFromEncoded(bytes)
    return try { image.toComposeImageBitmap() } finally { image.close() }
}

internal fun ImageBitmap.toStudioUIImage(): UIImage {
    val pixels = IntArray(width * height)
    readPixels(pixels)
    val bytes = ByteArray(pixels.size * 4)
    for (i in pixels.indices) {
        val pixel = pixels[i]
        val offset = i * 4
        bytes[offset] = pixel.toByte()
        bytes[offset + 1] = (pixel ushr 8).toByte()
        bytes[offset + 2] = (pixel ushr 16).toByte()
        bytes[offset + 3] = (pixel ushr 24).toByte()
    }
    val image = Image.makeRaster(ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.PREMUL), bytes, width * 4)
    val encoded = try {
        val data = requireNotNull(image.encodeToData())
        try { data.bytes } finally { data.close() }
    } finally { image.close() }
    val data = encoded.usePinned { NSData.create(bytes = it.addressOf(0), length = encoded.size.toULong()) }
    return requireNotNull(UIImage(data = data))
}
