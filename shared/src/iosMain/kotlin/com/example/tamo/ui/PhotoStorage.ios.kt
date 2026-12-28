@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation

@Composable
internal actual fun rememberPhotoStorage(): PhotoStorage = remember {
    object : PhotoStorage {
        private val dirPath: String? by lazy {
            val base = NSFileManager.defaultManager
                .URLsForDirectory(NSDocumentDirectory, NSUserDomainMask)
                .firstOrNull()
                ?.let { (it as? platform.Foundation.NSURL)?.path }
                ?: return@lazy null
            val folder = "$base/progress_photos"
            NSFileManager.defaultManager.createDirectoryAtPath(folder, true, null, null)
            folder
        }

        override fun savePhoto(label: String, bitmap: ImageBitmap) {
            val dir = dirPath ?: return
            val path = "$dir/${photoFileNameForLabel(label)}"
            runCatching {
                val uiImage = bitmap.toStudioUIImage()
                val pngData = UIImagePNGRepresentation(uiImage) ?: return
                pngData.writeToFile(path, true)
            }
        }

        override fun loadPhotos(labels: List<String>): Map<String, ImageBitmap> {
            val dir = dirPath ?: return emptyMap()
            val out = LinkedHashMap<String, ImageBitmap>(labels.size)
            labels.forEach { label ->
                val path = "$dir/${photoFileNameForLabel(label)}"
                if (NSFileManager.defaultManager.fileExistsAtPath(path)) {
                    runCatching {
                        val data = NSData.dataWithContentsOfFile(path) ?: return@runCatching null
                        val uiImage = UIImage(data = data)
                        uiImage.toStudioBitmap()
                    }.getOrNull()?.let { out[label] = it }
                }
            }
            return out
        }

        override fun deletePhoto(label: String) {
            val dir = dirPath ?: return
            val path = "$dir/${photoFileNameForLabel(label)}"
            NSFileManager.defaultManager.removeItemAtPath(path, null)
        }

        override fun clearAll() {
            val dir = dirPath ?: return
            NSFileManager.defaultManager.removeItemAtPath(dir, null)
            NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
        }
    }
}
