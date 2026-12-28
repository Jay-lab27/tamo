package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap

internal fun photoFileNameForLabel(label: String): String {
    var hash = 0xcbf29ce484222325uL
    for (byte in label.encodeToByteArray()) {
        hash = hash xor (byte.toULong() and 0xffuL)
        hash *= 0x100000001b3uL
    }
    return "photo_${hash.toString(16).padStart(16, '0')}_${label.length}.png"
}

@Stable
internal interface PhotoStorage {
    fun savePhoto(label: String, bitmap: ImageBitmap)
    fun loadPhotos(labels: List<String>): Map<String, ImageBitmap>
    fun deletePhoto(label: String)
    fun clearAll()
}

internal object NoOpPhotoStorage : PhotoStorage {
    override fun savePhoto(label: String, bitmap: ImageBitmap) = Unit
    override fun loadPhotos(labels: List<String>): Map<String, ImageBitmap> = emptyMap()
    override fun deletePhoto(label: String) = Unit
    override fun clearAll() = Unit
}

internal val LocalPhotoStorage = compositionLocalOf<PhotoStorage> { NoOpPhotoStorage }

@Composable
internal expect fun rememberPhotoStorage(): PhotoStorage
