package com.example.tamo.character

/** Retains fractional display ticks instead of rounding every frame up to a full tick.
 * The caller supplies monotonic frame time and advances animation with its own delta.
 * A delayed callback emits once and skips missed deadlines, never a catch-up burst.
 */
class RenderFramePacer {
    private var period = 0L
    private var deadline = 0L
    private var previous: Long? = null

    fun shouldRender(nowNanos: Long, targetFps: Int): Boolean {
        require(targetFps in 1..240)
        val newPeriod = 1_000_000_000L / targetFps
        val last = previous
        previous = nowNanos
        if (last == null || nowNanos < last || period != newPeriod) {
            period = newPeriod
            deadline = nowNanos + period
            return false
        }
        // Accommodate small vsync timestamp jitter without losing an entire display tick.
        val tolerance = minOf(500_000L, period / 16)
        if (nowNanos + tolerance < deadline) return false
        deadline += ((nowNanos + tolerance - deadline) / period + 1) * period
        return true
    }

    fun reset() { previous = null; period = 0L; deadline = 0L }
}
