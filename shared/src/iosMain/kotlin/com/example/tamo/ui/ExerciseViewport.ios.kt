package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

internal actual fun exerciseDepthImage(width: Int, height: Int, pixels: IntArray): ImageBitmap {
    val bytes = ByteArray(pixels.size * 4)
    for (i in pixels.indices) {
        val color = pixels[i]
        val offset = i * 4
        bytes[offset] = color.toByte()
        bytes[offset + 1] = (color ushr 8).toByte()
        bytes[offset + 2] = (color ushr 16).toByte()
        bytes[offset + 3] = (color ushr 24).toByte()
    }
    val info = ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.PREMUL)
    val image = Image.makeRaster(info, bytes, width * 4)
    return try {
        image.toComposeImageBitmap()
    } finally {
        image.close()
    }
}

@Composable
internal actual fun ExerciseViewport(e:Exercise,p:Float,angle:Float,highlight:Boolean,modifier:Modifier,active:Boolean,onFrameBudget:(Int)->Unit,mirrored:Boolean,cyclePhase:Float?,athlete:ExerciseAthleteVariant,athleteBlend:Float) {
    androidx.compose.runtime.SideEffect { onFrameBudget(30) }
    CachedExerciseModel(e,p,angle,highlight,modifier,mirrored=mirrored,cyclePhase=cyclePhase,athlete=athlete,athleteBlend=athleteBlend)
}
