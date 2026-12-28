package com.example.tamo

import com.example.tamo.ui.StudioCrop
import com.example.tamo.ui.studioCrop
import com.example.tamo.ui.studioZoomStops
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CameraStudioTest {
    @Test fun cropsToCenteredFrameWithoutStretching() {
        assertEquals(StudioCrop(420, 0, 2400, 3000), studioCrop(3240, 3000, 4f / 5f))
        assertEquals(StudioCrop(0, 250, 3000, 3000), studioCrop(3000, 3500, 1f))
        assertEquals(StudioCrop(656, 0, 1688, 3000), studioCrop(3000, 3000, 9f / 16f))
        assertEquals(StudioCrop(0, 0, 800, 1000), studioCrop(800, 1000, 4f / 5f))
    }

    @Test fun rejectsInvalidFrames() {
        assertFailsWith<IllegalArgumentException> { studioCrop(0, 100, 1f) }
        assertFailsWith<IllegalArgumentException> { studioCrop(100, 100, Float.NaN) }
        assertFailsWith<IllegalArgumentException> { studioCrop(100, 100, 0f) }
    }

    @Test fun offersOnlySupportedZoomStops() {
        assertEquals(listOf(1f to "1"), studioZoomStops(1f..1f))
        assertEquals(listOf(0.6f to "0.6", 1f to "1", 1.5f to "1.5", 2f to "2"), studioZoomStops(0.6f..2.4f))
        assertTrue(studioZoomStops(1.1f..1.3f).all { it.first in 1.1f..1.3f })
        assertTrue(studioZoomStops(Float.NaN..Float.NaN).isEmpty())
    }
}
