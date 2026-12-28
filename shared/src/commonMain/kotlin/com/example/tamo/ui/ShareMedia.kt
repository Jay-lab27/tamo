package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap

internal interface ShareMedia {
    val supported:Boolean
    fun choosePhoto()
    fun takePhoto()
    fun chooseRoute()
    suspend fun export(image:ImageBitmap,width:Int,height:Int,share:Boolean):String
}
@Composable internal expect fun rememberShareMedia(onPhoto:(ImageBitmap)->Unit,onRoute:(ShareRoute)->Unit,onResult:(String)->Unit):ShareMedia

internal expect val liveCameraSupported: Boolean

internal data class StudioCameraCapabilities(
    val exposureRange: IntRange = 0..0,
    val exposureStep: Float = 0f,
    val torchAvailable: Boolean = false,
    val frontAvailable: Boolean = false
)

@Composable
internal expect fun LiveCameraViewfinder(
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
)
