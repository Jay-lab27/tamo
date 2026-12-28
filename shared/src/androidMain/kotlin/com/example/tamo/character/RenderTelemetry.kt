package com.example.tamo.character

import android.util.Log

/** Swap-completion timing. Includes driver blocking; does not claim GPU occupancy. */
internal class RenderTelemetry(private val label:String,private val enabled:Boolean) {
    private val durations=FloatArray(120)
    private var count=0
    private var began=0L
    private var previous=0L
    fun frame(start:Long) {
        if(!enabled)return
        val end=System.nanoTime()
        if(previous==0L || end-previous>500_000_000L){count=0;began=start}
        previous=end
        durations[count++]=(end-start)/1e6f
        if(count==durations.size) {
            val sorted=durations.sorted()
            val fps=count*1e9/(end-began)
            Log.i("TAMO-3D","$label measured swaps=$count fps=${"%.1f".format(java.util.Locale.US,fps)} render_p50_ms=${sorted[60]} render_p95_ms=${sorted[113]}")
            count=0;began=end
        }
    }
}
