package com.example.tamo

import com.example.tamo.character.RenderFramePacer
import kotlin.math.abs
import kotlin.test.*

class RenderFramePacerTest {
    @Test fun preservesTargetAcrossDisplayRefreshRates() {
        for (refresh in listOf(60, 90, 120, 144)) for (target in listOf(30, 60)) {
            val pacer = RenderFramePacer()
            val frames = (0..refresh * 10).filter { tick ->
                pacer.shouldRender(tick * 1_000_000_000L / refresh, target)
            }
            assertTrue(abs(frames.size - target * 10) <= 1, "$refresh Hz / $target FPS: ${frames.size}")
            val tickGaps = frames.zipWithNext { a, b -> b - a }
            assertTrue(tickGaps.all { it in refresh / target..(refresh + target - 1) / target })
        }
    }

    @Test fun toleratesSmallTimestampJitterWithoutLosingFrames() {
        val pacer = RenderFramePacer()
        val count = (0..600).count { tick ->
            val jitter = if (tick % 2 == 0) 80_000L else -80_000L
            pacer.shouldRender(1_000_000L + tick * 1_000_000_000L / 60 + jitter, 30)
        }
        assertEquals(300, count)
    }

    @Test fun delayedCallbackSkipsMissedDeadlinesWithoutBurst() {
        val pacer = RenderFramePacer()
        assertFalse(pacer.shouldRender(0, 30))
        assertTrue(pacer.shouldRender(33_333_333, 30))
        assertTrue(pacer.shouldRender(2_000_000_000, 30))
        repeat(10) { assertFalse(pacer.shouldRender(2_000_000_000, 30)) }
        assertFalse(pacer.shouldRender(2_010_000_000, 30))
        assertTrue(pacer.shouldRender(2_033_333_333, 30))
    }

    @Test fun resetRateChangeAndReversedClockStartFreshDeadlines() {
        val pacer = RenderFramePacer()
        assertFalse(pacer.shouldRender(0, 60))
        assertTrue(pacer.shouldRender(16_666_666, 60))
        assertFalse(pacer.shouldRender(20_000_000, 30))
        assertFalse(pacer.shouldRender(40_000_000, 30))
        assertTrue(pacer.shouldRender(53_333_333, 30))
        pacer.reset()
        assertFalse(pacer.shouldRender(5_000_000_000, 30))
        assertFalse(pacer.shouldRender(0, 30))
        assertTrue(pacer.shouldRender(33_333_333, 30))
    }
}
