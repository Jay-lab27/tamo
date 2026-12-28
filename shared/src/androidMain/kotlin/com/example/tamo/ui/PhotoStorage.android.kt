package com.example.tamo.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.File

@Composable
internal actual fun rememberPhotoStorage(): PhotoStorage {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        object : PhotoStorage {
            private val dir = File(context.filesDir, "progress_photos").apply { mkdirs() }

            @Synchronized
            override fun savePhoto(label: String, bitmap: ImageBitmap) {
                runCatching {
                    if (!dir.exists()) dir.mkdirs()
                    val androidBmp = bitmap.asAndroidBitmap()
                    val maxDim = maxOf(androidBmp.width, androidBmp.height)
                    val scaled = if (maxDim > 1600) {
                        val ratio = 1600f / maxDim.toFloat()
                        Bitmap.createScaledBitmap(
                            androidBmp,
                            (androidBmp.width * ratio).toInt().coerceAtLeast(1),
                            (androidBmp.height * ratio).toInt().coerceAtLeast(1),
                            true
                        )
                    } else {
                        androidBmp
                    }
                    val target = AtomicFile(File(dir, photoFileNameForLabel(label)))
                    val stream = target.startWrite()
                    try {
                        check(scaled.compress(Bitmap.CompressFormat.PNG, 100, stream))
                        target.finishWrite(stream)
                    } catch (err: Throwable) {
                        target.failWrite(stream)
                        throw err
                    } finally {
                        if (scaled !== androidBmp) scaled.recycle()
                    }
                }
            }

            @Synchronized
            override fun loadPhotos(labels: List<String>): Map<String, ImageBitmap> {
                if (!dir.exists() || labels.isEmpty()) return emptyMap()
                val loaded = LinkedHashMap<String, ImageBitmap>(labels.size)
                labels.forEach { label ->
                    val file = File(dir, photoFileNameForLabel(label))
                    if (file.isFile) {
                        runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }
                            .getOrNull()
                            ?.let { loaded[label] = it }
                    }
                }
                return loaded
            }

            @Synchronized
            override fun deletePhoto(label: String) {
                runCatching { File(dir, photoFileNameForLabel(label)).delete() }
            }

            @Synchronized
            override fun clearAll() {
                runCatching { dir.listFiles()?.forEach { it.delete() } }
            }
        }
    }
}
