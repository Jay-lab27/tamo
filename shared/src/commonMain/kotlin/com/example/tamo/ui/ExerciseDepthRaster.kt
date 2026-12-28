package com.example.tamo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import kotlin.math.ceil
import kotlin.math.floor

internal expect fun exerciseDepthImage(width: Int, height: Int, pixels: IntArray): ImageBitmap

/** Fallback for Canvas previews that cannot use the native depth viewport.
 * Reuse the depth and color arrays for the life of the preview. */
internal class ExerciseDepthRaster(val width: Int, val height: Int) {
    private val pixels = IntArray(width * height)
    private val depth = FloatArray(pixels.size)

    fun render(model: ProjectedModel): ImageBitmap =
        exerciseDepthImage(width, height, rasterize(model))

    internal fun rasterize(model: ProjectedModel): IntArray {
        pixels.fill(0)
        depth.fill(0f)
        for (face in model.faces) {
            val a = face.vertices[0]
            val z = requireNotNull(face.reciprocalDepth)
            val ca = (face.vertexColors?.get(0) ?: face.color).toArgb()
            for (i in 1 until face.vertices.lastIndex) {
                triangle(a, face.vertices[i], face.vertices[i + 1], z[0], z[i], z[i + 1], ca,
                    (face.vertexColors?.get(i) ?: face.color).toArgb(),
                    (face.vertexColors?.get(i + 1) ?: face.color).toArgb())
            }
        }
        return pixels
    }

    private fun triangle(a: Offset, b: Offset, c: Offset, za: Float, zb: Float, zc: Float, ca: Int, cb: Int, cc: Int) {
        val dx1 = b.x - a.x
        val dy1 = b.y - a.y
        val dx2 = c.x - a.x
        val dy2 = c.y - a.y
        val area = dx1 * dy2 - dy1 * dx2
        if (kotlin.math.abs(area) < .000001f) return
        val inverseArea = 1f / area
        val left = floor(minOf(a.x, b.x, c.x)).toInt().coerceAtLeast(0)
        val right = ceil(maxOf(a.x, b.x, c.x)).toInt().coerceAtMost(width - 1)
        val top = floor(minOf(a.y, b.y, c.y)).toInt().coerceAtLeast(0)
        val bottom = ceil(maxOf(a.y, b.y, c.y)).toInt().coerceAtMost(height - 1)
        val sameColor = ca == cb && cb == cc
        val ar = (ca ushr 16 and 255) * za
        val ag = (ca ushr 8 and 255) * za
        val ab = (ca and 255) * za
        val br = (cb ushr 16 and 255) * zb
        val bg = (cb ushr 8 and 255) * zb
        val bb = (cb and 255) * zb
        val cr = (cc ushr 16 and 255) * zc
        val cg = (cc ushr 8 and 255) * zc
        val cbBlue = (cc and 255) * zc
        for (y in top..bottom) {
            val py = y + .5f - a.y
            for (x in left..right) {
                val px = x + .5f - a.x
                val wb = (px * dy2 - py * dx2) * inverseArea
                val wc = (dx1 * py - dy1 * px) * inverseArea
                val wa = 1f - wb - wc
                if (wa < -.000001f || wb < -.000001f || wc < -.000001f) continue
                val z = wa * za + wb * zb + wc * zc
                val index = y * width + x
                if (z < depth[index]) continue
                depth[index] = z
                if (sameColor) {
                    pixels[index] = ca
                } else {
                    val w = 1f / z
                    val red = ((wa * ar + wb * br + wc * cr) * w + .5f).toInt().coerceIn(0, 255)
                    val green = ((wa * ag + wb * bg + wc * cg) * w + .5f).toInt().coerceIn(0, 255)
                    val blue = ((wa * ab + wb * bb + wc * cbBlue) * w + .5f).toInt().coerceIn(0, 255)
                    pixels[index] = (255 shl 24) or (red shl 16) or (green shl 8) or blue
                }
            }
        }
    }
}
