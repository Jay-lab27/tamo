package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import kotlin.math.roundToInt

enum class MapCacheClearResult {
    Cleared,
    OfflineProtected,
    NothingToClear,
    Busy,
    Failed
}

@Immutable
data class MapTileCacheState(
    val supported: Boolean = false,
    val isOnline: Boolean = false,
    val cachedBytes: Long = 0L,
    val tileCount: Int = 0,
    val isClearing: Boolean = false,
    val cacheRevision: Int = 0,
    val lastStatus: String = ""
)

@Stable
interface MapTileCacheController {
    val state: MapTileCacheState
    fun refreshStats()
    suspend fun clearCacheIfOnline(): MapCacheClearResult
}

object NoOpMapTileCacheController : MapTileCacheController {
    override val state: MapTileCacheState = MapTileCacheState()
    override fun refreshStats() = Unit
    override suspend fun clearCacheIfOnline(): MapCacheClearResult = MapCacheClearResult.NothingToClear
}

val LocalMapTileCache = compositionLocalOf<MapTileCacheController> { NoOpMapTileCacheController }

@Composable
internal expect fun rememberMapTileCacheController(): MapTileCacheController

/**
 * Only permit clearing cached map tiles when internet is currently reachable
 * so the user is never left without a working offline map.
 */
fun canSafelyClearMapCache(
    isOnline: Boolean,
    cachedBytes: Long,
    isClearing: Boolean = false
): Boolean = isOnline && cachedBytes > 0L && !isClearing

fun formatMapCacheSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "${kb.roundToInt().coerceAtLeast(1)} KB"
    val mb = kb / 1024.0
    val tenths = (mb * 10.0).roundToInt()
    val whole = tenths / 10
    val rem = tenths % 10
    return "$whole.$rem MB"
}

/**
 * Reject empty payloads, HTTP text/XML error pages, or tiny broken PNGs so placeholder
 * error responses never overwrite usable offline map tiles.
 */
fun isValidRasterTileBytes(bytes: ByteArray): Boolean {
    if (bytes.size < 256) return false
    val isPng = bytes[0] == 0x89.toByte() &&
        bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4E.toByte() &&
        bytes[3] == 0x47.toByte()
    val isJpg = bytes[0] == 0xFF.toByte() &&
        bytes[1] == 0xD8.toByte() &&
        bytes[2] == 0xFF.toByte()
    return isPng || isJpg
}
