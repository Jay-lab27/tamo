package com.example.tamo.character

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

internal class RenderVisibility {
    var inViewport by mutableStateOf(false)
    var foreground by mutableStateOf(false)
    val active: Boolean get() = inViewport && foreground
    val modifier = Modifier.onGloballyPositioned { coordinates ->
        val rect = coordinates.boundsInWindow()
        val root = coordinates.findRootCoordinates().size
        inViewport = coordinates.isAttached && rect.width > 0 && rect.height > 0 &&
            rect.right > 0 && rect.bottom > 0 && rect.left < root.width && rect.top < root.height
    }
}

/** Shared by auras, character motion and exercise playback. No background ticker. */
@Composable
internal fun rememberRenderVisibility(): RenderVisibility {
    val owner = LocalLifecycleOwner.current
    val visibility = remember(owner) { RenderVisibility() }
    DisposableEffect(owner) {
        fun update() { visibility.foreground = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        val observer = LifecycleEventObserver { _, _ -> update() }
        owner.lifecycle.addObserver(observer)
        update()
        onDispose { visibility.foreground = false; owner.lifecycle.removeObserver(observer) }
    }
    return visibility
}

/** Hysteresis prevents quality oscillation. All times are observed render CPU + swap time. */
internal class FrameBudget(initialLow: Boolean = false) {
    var low = initialLow
        private set
    private var slow = 0
    private var fast = 0
    fun record(milliseconds: Float): Boolean {
        if (!milliseconds.isFinite() || milliseconds < 0) return false
        slow = if (milliseconds > 22f) slow + 1 else (slow - 1).coerceAtLeast(0)
        fast = if (milliseconds < 11f) fast + 1 else 0
        val before = low
        if (!low && slow >= 12) { low = true; slow = 0; fast = 0 }
        else if (low && fast >= 240) { low = false; slow = 0; fast = 0 }
        return low != before
    }
    val targetFps: Int get() = if (low) 30 else 60
}

/** Rendering cost alone misses delays in Compose/driver scheduling. Observe
 * delivered animated frames too. Keep the lower pacing for this viewport's
 * lifetime once 60 Hz proves unsustainable, avoiding repeated quality probes.
 */
internal class DeliveredFrameBudget {
    var low=false
        private set
    private var last=0L
    private var samples=0
    private var elapsed=0L
    private var streamKey:Any?=null
    fun record(now:Long,continuityKey:Any?=null):Boolean {
        if(continuityKey!=streamKey){pause();streamKey=continuityKey}
        val delta=now-last
        last=now
        if(delta<=0 || delta>200_000_000L) { samples=0;elapsed=0;return false }
        if(low)return false
        elapsed+=delta;samples++
        if(samples<60)return false
        val cannotSustainSixty=elapsed/samples>18_500_000L
        samples=0;elapsed=0
        if(cannotSustainSixty)low=true
        return cannotSustainSixty
    }
    fun pause() { last=0L;samples=0;elapsed=0;streamKey=null }
}
