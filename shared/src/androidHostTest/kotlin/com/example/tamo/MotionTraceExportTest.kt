package com.example.tamo

import com.example.tamo.ui.*
import java.io.File
import kotlin.math.*
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Assume

/** Exports every joint of every frame rendered into the companion video. */
class MotionTraceExportTest {
    private fun angle(a: V3,pivot: V3,b: V3):Float {
        val u=(a-pivot).unit(); val v=(b-pivot).unit()
        return acos(u.dot(v).coerceIn(-1f,1f))*180f/PI.toFloat()
    }
    @Test fun exportMotionJointTrace() {
        Assume.assumeTrue(System.getenv("TAMO_EXPORT_MOTION_TRACE")=="1")
        val dir=File("../output/motion-video-audit")
        val fps=15
        for((index,e) in DemoExercises.withIndex()) {
            val spec=requireNotNull(e.animationSpec())
            val stem="%03d-%s".format(index+1,spec.id.removePrefix("exercise."))
            val frames=maxOf(24,ceil(spec.cycleSeconds*fps).toInt())
            val rows=StringBuilder("frame\ttime_s\tleft_shoulder_deg\tright_shoulder_deg\tleft_elbow_deg\tright_elbow_deg\ttrunk_vertical_deg\tneck_trunk_deg\ttrunk_rotation_deg\tleft_hip_deg\tright_hip_deg\tleft_knee_deg\tright_knee_deg\tleft_ankle_deg\tright_ankle_deg\tpelvis_pitch_deg\tmin_ankle_y_m\tmax_joint_step_m")
            val joints=listOf("hip_center","shoulder_center","head","left_elbow","right_elbow","left_hand","right_hand","left_knee","right_knee","left_ankle","right_ankle")
            joints.forEach { n->rows.append('\t').append(n).append("_x_m\t").append(n).append("_y_m\t").append(n).append("_z_m") }
            rows.append('\n')
            var previous:List<V3>?=null
            repeat(frames) { frame ->
                val s=exerciseSample(e,frame.toFloat()/frames)
                val raw=poseFor(e,s.position,s.cyclePhase)
                val p=if(s.mirrored)raw.reflected() else raw
                val points=listOf(p.hips,p.shoulders,p.head)+p.elbows+p.hands+p.knees+p.feet
                val step=previous?.zip(points)?.maxOf{(a,b)->(a-b).length()}?:0f
                previous=points
                val trunk=(p.shoulders-p.hips).unit()
                val values=mutableListOf<Float>()
                for(i in 0..1)values+=angle(p.hips,p.shoulder(i),p.elbows[i])
                for(i in 0..1)values+=angle(p.shoulder(i),p.elbows[i],p.hands[i])
                values+=acos(trunk.dot(Y).coerceIn(-1f,1f))*180f/PI.toFloat()
                values+=acos(trunk.dot((p.head-p.shoulders).unit()).coerceIn(-1f,1f))*180f/PI.toFloat()
                values+=atan2(p.right.z,p.right.x)*180f/PI.toFloat()
                for(i in 0..1)values+=angle(p.shoulder(i),p.hips,p.knees[i])
                for(i in 0..1)values+=angle(p.hips+p.right*(if(i==0)-p.hipWidth else p.hipWidth),p.knees[i],p.feet[i])
                for(i in 0..1) {
                    val pitch=p.footPitch?.getOrNull(i)?:0f
                    values+=angle(p.knees[i],p.feet[i],p.feet[i]+V3(0f,sin(pitch),cos(pitch)))
                }
                values+=p.pelvisPitch*180f/PI.toFloat()
                values+=p.feet.minOf{it.y}; values+=step
                rows.append(frame).append('\t').append(frame.toFloat()/fps).append('\t')
                    .append(values.joinToString("\t"){"%.4f".format(java.util.Locale.US,it)})
                points.forEach { q->rows.append('\t').append("%.4f\t%.4f\t%.4f".format(java.util.Locale.US,q.x,q.y,q.z)) }
                rows.append('\n')
            }
            assertEquals(frames,rows.toString().trimEnd().lineSequence().count()-1,e.name)
            File(dir,"$stem-trace.tsv").writeText(rows.toString())
            println("Traced ${index+1}/${DemoExercises.size}: ${e.name}")
        }
    }
}
