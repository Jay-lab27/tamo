package com.example.tamo

import com.example.tamo.ui.*
import java.awt.Color
import java.awt.Font
import java.awt.image.BufferedImage
import java.awt.image.DataBufferByte
import java.io.File
import org.junit.Assume
import kotlin.math.*
import kotlin.test.Test
import kotlin.test.assertEquals

/** Optional offline video export of the production rig and depth renderer.
 * Enable with TAMO_EXPORT_MOTION_VIDEO=1. FFmpeg must be on PATH.
 */
class MotionVideoExportTest {
    private fun angle(a: V3, pivot: V3, b: V3): Float {
        val u = (a-pivot).unit()
        val v = (b-pivot).unit()
        return acos(u.dot(v).coerceIn(-1f,1f)) * 180f / PI.toFloat()
    }

    @Test fun exportProductionMotionVideos() {
        Assume.assumeTrue(System.getenv("TAMO_EXPORT_MOTION_VIDEO") == "1")
        val out = File("../output/motion-video-audit").apply { mkdirs() }
        val start = System.getenv("TAMO_VIDEO_START")?.toIntOrNull() ?: 0
        val limit = System.getenv("TAMO_VIDEO_LIMIT")?.toIntOrNull() ?: DemoExercises.size
        val fps = 15
        val raster = ExerciseDepthRaster(240,240)
        val tile = BufferedImage(240,240,BufferedImage.TYPE_INT_ARGB)
        val canvas = BufferedImage(512,288,BufferedImage.TYPE_3BYTE_BGR)
        val raw = (canvas.raster.dataBuffer as DataBufferByte).data
        for ((index,e) in DemoExercises.withIndex().drop(start).take(limit)) {
            val spec = requireNotNull(e.animationSpec())
            val stem = "%03d-%s".format(index+1,spec.id.removePrefix("exercise."))
            val video = File(out,"$stem.mp4")
            val metrics = File(out,"$stem.tsv")
            val frames = maxOf(24,ceil(spec.cycleSeconds*fps).toInt())
            val proc = ProcessBuilder("ffmpeg","-y","-v","error","-f","rawvideo","-pixel_format","bgr24",
                "-video_size","512x288","-framerate",fps.toString(),"-i","-","-an","-c:v","libx264",
                "-preset","ultrafast","-crf","23","-pix_fmt","yuv420p",video.absolutePath)
                .redirectError(ProcessBuilder.Redirect.INHERIT).start()
            val jointNames = listOf("hip_center", "shoulder_center", "head", "left_elbow", "right_elbow",
                "left_hand", "right_hand", "left_knee", "right_knee", "left_ankle", "right_ankle")
            val rows = StringBuilder("frame\ttime_s\tleft_shoulder_deg\tright_shoulder_deg\tleft_elbow_deg\tright_elbow_deg\ttrunk_vertical_deg\tneck_trunk_deg\ttrunk_rotation_deg\tleft_hip_deg\tright_hip_deg\tleft_knee_deg\tright_knee_deg\tleft_ankle_deg\tright_ankle_deg\tpelvis_pitch_deg\tmin_ankle_y_m\tmax_joint_step_m")
            jointNames.forEach { n -> rows.append('\t').append(n).append("_x_m\t").append(n).append("_y_m\t").append(n).append("_z_m") }
            rows.append('\n')
            var previous: List<V3>? = null
            try {
                proc.outputStream.buffered(1024*1024).use { stream ->
                    for (frame in 0 until frames) {
                        val sample = exerciseSample(e, frame.toFloat()/frames)
                        val rawPose = poseFor(e,sample.position,sample.cyclePhase)
                        val p = if(sample.mirrored) rawPose.reflected() else rawPose
                        val joints = listOf(p.hips,p.shoulders,p.head) + p.elbows + p.hands + p.knees + p.feet
                        val step = previous?.zip(joints)?.maxOf { (a,b) -> (a-b).length() } ?: 0f
                        previous = joints
                        val trunk = (p.shoulders-p.hips).unit()
                        val values = mutableListOf<Float>()
                        for(i in 0..1) values += angle(p.hips,p.shoulder(i),p.elbows[i])
                        for(i in 0..1) values += angle(p.shoulder(i),p.elbows[i],p.hands[i])
                        values += acos(trunk.dot(Y).coerceIn(-1f,1f))*180f/PI.toFloat()
                        val neck = (p.head-p.shoulders).unit()
                        values += acos(trunk.dot(neck).coerceIn(-1f,1f))*180f/PI.toFloat()
                        values += atan2(p.right.z,p.right.x)*180f/PI.toFloat()
                        for(i in 0..1) values += angle(p.shoulder(i),p.hips,p.knees[i])
                        for(i in 0..1) values += angle(p.hips+p.right*(if(i==0)-p.hipWidth else p.hipWidth),p.knees[i],p.feet[i])
                        for(i in 0..1) {
                            val pitch = p.footPitch?.getOrNull(i) ?: 0f
                            val footDirection = V3(0f,sin(pitch),cos(pitch))
                            values += angle(p.knees[i],p.feet[i],p.feet[i]+footDirection)
                        }
                        values += p.pelvisPitch * 180f / PI.toFloat()
                        values += p.feet.minOf { it.y }; values += step
                        rows.append(frame).append('\t').append(frame.toFloat()/fps)
                            .append('\t').append(values.joinToString("\t") { "%.4f".format(java.util.Locale.US,it) }).append('\n')
                        jointNames.zip(joints).forEach { (_,joint) ->
                            rows.setLength(rows.length-1)
                            rows.append('\t').append("%.4f\t%.4f\t%.4f".format(java.util.Locale.US,joint.x,joint.y,joint.z)).append('\n')
                        }
                        val g = canvas.createGraphics()
                        g.color = Color(22,24,28); g.fillRect(0,0,512,288)
                        g.font = Font("SansSerif",Font.BOLD,12); g.color = Color.WHITE
                        g.drawString(e.name.take(72),8,15)
                        for (view in 0..1) {
                            val projected = projectModel(e,sample.position,if(view==0)0f else 90f,
                                true,240f,240f,mirrored=sample.mirrored,cyclePhase=sample.cyclePhase,
                                economical=true,athlete=if(view==0)ExerciseAthleteVariant.Female else ExerciseAthleteVariant.Male,
                                depthTest=true)
                            tile.setRGB(0,0,240,240,raster.rasterize(projected),0,240)
                            g.drawImage(tile,view*256+8,22,null)
                        }
                        g.color = Color.LIGHT_GRAY; g.font = Font("SansSerif",Font.PLAIN,11)
                        g.drawString("Front / female",12,278); g.drawString("Side / male",268,278)
                        g.drawString("${frame+1}/$frames",440,15); g.dispose()
                        stream.write(raw)
                    }
                }
                assertEquals(0,proc.waitFor(),e.name)
                metrics.writeText(rows.toString())
                println("Exported ${index+1}/${DemoExercises.size}: ${e.name}")
            } finally {
                if(proc.isAlive) proc.destroy()
            }
        }
    }
}
