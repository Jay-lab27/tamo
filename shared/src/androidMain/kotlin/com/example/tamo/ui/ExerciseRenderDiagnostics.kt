package com.example.tamo.ui

import android.graphics.Bitmap
import android.view.TextureView
import java.lang.ref.WeakReference
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Modifier

/** Optional debug observation. The production renderer allocates no observations
 * when no listener is installed. Durations include CPU work and swap blocking,
 * and are deliberately not labeled GPU occupancy or GPU timer measurements. */
data class ExerciseRenderObservation(
    val name: String, val position: Float, val startedNanos: Long, val completedNanos: Long,
    val triangles: Int, val angle: Float, val mirrored: Boolean, val cyclePhase: Float?,
    val highlight: Boolean,
)

object ExerciseRenderDiagnostics {
    @Volatile var listener:((ExerciseRenderObservation)->Unit)?=null
    private var surface:WeakReference<TextureView>?=null
    internal fun attach(view:TextureView){surface=WeakReference(view)}
    internal fun detach(view:TextureView){if(surface?.get()===view)surface=null}
    /** Must be called on the UI thread. Captures the actual presented TextureView. */
    fun capture():Bitmap?=surface?.get()?.bitmap
    fun isStatic(e:Exercise)=e.staticHold()
    fun startPhase(e:Exercise)=demoPhase(e,0f)
    fun endPhase(e:Exercise)=demoPhase(e,1f)
    fun defaultAngle(e:Exercise)=e.animationSpec()?.cameraDegrees ?: 30f
    fun matches(frame:ExerciseRenderObservation,e:Exercise,phase:Float,angle:Float,highlight:Boolean):Boolean {
        val sample=auditSample(e,phase)
        return frame.name==e.name && frame.position==sample.position && frame.angle==angle &&
            frame.mirrored==sample.mirrored && frame.cyclePhase==sample.cyclePhase && frame.highlight==highlight
    }
    fun nominalDurationMillis(e:Exercise)=((e.animationSpec()?.cycleSeconds ?: 4.8f)*1000).toLong()
}

private fun auditSample(e:Exercise,phase:Float) =
    if(e.animationSpec()==null)ExerciseSample(0f) else exerciseSample(e,phase)

@Composable
fun ExerciseAuditViewport(e:Exercise,phase:FloatState,budget:(Int)->Unit,modifier:Modifier,angle:Float?=null,highlight:Boolean=true,athlete:ExerciseAthleteVariant=ExerciseAthleteVariant.Female) {
    val sample=auditSample(e,phase.floatValue)
    ExerciseViewport(e,sample.position,angle ?: e.animationSpec()?.cameraDegrees ?: 30f,highlight,modifier,true,budget,sample.mirrored,sample.cyclePhase,athlete)
}
