package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class MapTileCacheTest {

    @Test
    fun clearingCacheIsBlockedOfflineAndAllowedOnlineWhenNonEmpty() {
        assertFalse(canSafelyClearMapCache(isOnline = false, cachedBytes = 0L))
        assertFalse(canSafelyClearMapCache(isOnline = false, cachedBytes = 4_000_000L))
        assertFalse(canSafelyClearMapCache(isOnline = true, cachedBytes = 0L))
        assertFalse(canSafelyClearMapCache(isOnline = true, cachedBytes = 1024L, isClearing = true))
        assertTrue(canSafelyClearMapCache(isOnline = true, cachedBytes = 1024L, isClearing = false))
    }

    @Test
    fun formatMapCacheSizeFormatsBytesToReadableStrings() {
        assertEquals("0 MB", formatMapCacheSize(0L))
        assertEquals("0 MB", formatMapCacheSize(-12L))
        assertEquals("1 KB", formatMapCacheSize(1L))
        assertEquals("512 KB", formatMapCacheSize(512L * 1024L))
        assertEquals("1.5 MB", formatMapCacheSize((1.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun rasterTileValidationAcceptsPngAndJpegAndRejectsErrorPages() {
        val fakeHtmlError = "<html><body>Map data unavailable</body></html>".repeat(10).encodeToByteArray()
        assertFalse(isValidRasterTileBytes(fakeHtmlError))

        val tooSmallPng = ByteArray(100).apply {
            this[0] = 0x89.toByte(); this[1] = 0x50; this[2] = 0x4E; this[3] = 0x47
        }
        assertFalse(isValidRasterTileBytes(tooSmallPng))

        val validPng = ByteArray(320).apply {
            this[0] = 0x89.toByte(); this[1] = 0x50; this[2] = 0x4E; this[3] = 0x47
        }
        assertTrue(isValidRasterTileBytes(validPng))

        val validJpg = ByteArray(320).apply {
            this[0] = 0xFF.toByte(); this[1] = 0xD8.toByte(); this[2] = 0xFF.toByte()
        }
        assertTrue(isValidRasterTileBytes(validJpg))
    }

    @Test
    fun noOpCacheControllerIsSafeDefault() {
        val state = NoOpMapTileCacheController.state
        assertFalse(state.supported)
        assertEquals(0L, state.cachedBytes)
        NoOpMapTileCacheController.refreshStats()
    }
}
