package com.example.tamo.ui

import kotlin.math.*

enum class Joint { Nose, LeftShoulder, RightShoulder, LeftElbow, RightElbow, LeftWrist, RightWrist, LeftHip, RightHip, LeftKnee, RightKnee, LeftAnkle, RightAnkle, LeftHeel, RightHeel }
data class PosePoint(val x: Float, val y: Float, val confidence: Float)
data class PoseFrame(val timeMs: Long, val points: Map<Joint, PosePoint>)
enum class CameraView { Side, Front }
data class FormFinding(val label: String, val feedback: String, val attention: Boolean)
data class FormReport(val exercise: String, val setIndex: Int, val confidence: Float, val score: Int?, val repetitions: Int,
    val findings: List<FormFinding>, val limited: String? = null, val videoId: String? = null,
    val representativePose: Map<Joint, PosePoint> = emptyMap())

/** Only patterns with a defined, observable rule set are analyzed. */
object MovementAnalysis {
    fun pattern(exercise: Exercise): Movement? {
        if (exercise.custom || TrainingVariationCatalog.find(exercise.name) != null || exercise.name in setOf("Scapular push-up", "Knee push-up", "Wall push-up", "Plank reach", "Squat pulse", "Jump squat",
                "Pistol squat", "Archer push-up", "Pseudo planche push-up")) return null
        return guideFor(exercise.name)?.movement?.takeIf {
            it in setOf(Movement.Squat, Movement.PushUp, Movement.Curl, Movement.Lunge, Movement.ForwardLunge,
                Movement.Hinge, Movement.Deadlift, Movement.PullUp, Movement.Plank)
        }
    }
    fun view(exercise: Exercise) = if (pattern(exercise) == Movement.Curl) CameraView.Front else CameraView.Side
    fun analyze(exercise: Exercise, setIndex: Int, frames: List<PoseFrame>, view: CameraView): FormReport {
        val pattern = pattern(exercise)
        fun limited(reason: String, confidence: Float = 0f) = FormReport(exercise.name,setIndex,confidence,null,0,emptyList(),reason)
        if (pattern == null) return limited("This exercise does not have a validated form rule yet.")
        if (view != view(exercise)) return limited("Use the recommended camera view for this exercise.")
        val chains = when (pattern) {
            Movement.Curl, Movement.PushUp, Movement.PullUp -> listOf(
                listOf(Joint.LeftShoulder,Joint.LeftElbow,Joint.LeftWrist), listOf(Joint.RightShoulder,Joint.RightElbow,Joint.RightWrist))
            else -> listOf(listOf(Joint.LeftShoulder,Joint.LeftHip,Joint.LeftKnee,Joint.LeftAnkle),
                listOf(Joint.RightShoulder,Joint.RightHip,Joint.RightKnee,Joint.RightAnkle))
        }
        data class Sample(val time: Long, val angle: Float, val alignment: Float?, val knee: Float?, val confidence: Float)
        fun angle(a: PosePoint,b: PosePoint,c: PosePoint): Float? {
            val x=a.x-b.x; val y=a.y-b.y; val u=c.x-b.x; val v=c.y-b.y
            val d=sqrt((x*x+y*y)*(u*u+v*v))
            if(d<0.00001f)return null
            return (acos(((x*u+y*v)/d).coerceIn(-1f,1f))*180f/PI).toFloat()
        }
        val samples = frames.sortedBy { it.timeMs }.mapNotNull { frame ->
            val candidates = chains.mapNotNull { chain ->
                val p=chain.mapNotNull { frame.points[it] }
                if(p.size!=chain.size || p.any { it.confidence<0.65f }) return@mapNotNull null
                val hinge = pattern == Movement.Hinge || pattern == Movement.Deadlift
                val knee = if (p.size == 4) angle(p[1],p[2],p[3]) else null
                val a=if(p.size==4) { if (hinge) angle(p[0],p[1],p[2]) else knee } else angle(p[0],p[1],p[2])
                val left = chain.first() == Joint.LeftShoulder
                val hip = frame.points[if (left) Joint.LeftHip else Joint.RightHip]
                val ankle = frame.points[if (left) Joint.LeftAnkle else Joint.RightAnkle]
                val alignment=if(p.size==4) angle(p[0],p[1],p[3])
                    else if (hip != null && ankle != null && hip.confidence >= .65f && ankle.confidence >= .65f)
                        angle(p[0],hip,ankle) else null
                a?.let { Sample(frame.timeMs,it,alignment,knee,p.minOf { point -> point.confidence }) }
            }
            candidates.maxByOrNull { it.confidence }
        }
        val confidence=if(frames.isEmpty()) 0f else samples.sumOf { it.confidence.toDouble() }.toFloat()/frames.size
        if(samples.size<8 || samples.last().time-samples.first().time<800 || confidence<0.70f)
            return limited("Insufficient visible movement. Check lighting, distance and joint framing.",confidence)
        val low=samples.minOf { it.angle }; val high=samples.maxOf { it.angle }
        val hold=pattern==Movement.Plank
        val threshold=when(pattern) { Movement.Curl -> 45f; Movement.PushUp,Movement.PullUp -> 45f; else -> 35f }
        if(!hold && high-low<threshold) return limited("A complete movement range was not visible.",confidence)
        var reps=0; var bent=false
        if(!hold) {
            val lower=low+(high-low)*0.25f; val upper=low+(high-low)*0.75f
            var extended=false
            var previousTime: Long? = null
            samples.forEach { s ->
                if (previousTime?.let { s.time-it > 750 } == true) { bent=false; extended=false }
                previousTime=s.time
                if(s.angle>=upper) { if(bent && extended) reps++; bent=false; extended=true }
                else if(s.angle<=lower && extended) bent=true
            }
            if(reps==0) return limited("A full repetition was not captured.",confidence)
        }
        val findings= mutableListOf<FormFinding>()
        fun finding(label:String, attention:Boolean, correction:String, good:String) {
            findings+=FormFinding(label,if(attention) correction else good,attention)
        }
        if(hold || pattern==Movement.PushUp) {
            val alignment=samples.mapNotNull { it.alignment }
            if(alignment.size>=8) finding("Body alignment",alignment.count { it<155f }>alignment.size/3,
                "Brace gently and keep shoulders, hips and ankles in a comfortable line.","The visible body line stayed reasonably aligned.")
        }
        if(pattern==Movement.Squat) finding("Knee range",low>110f,
            "If comfortable, lower a little farther while keeping feet grounded.","A substantial knee bend was visible.")
        if (pattern == Movement.Squat) {
            val torso = frames.mapNotNull { frame ->
                val left = frame.points[Joint.LeftShoulder]?.takeIf { it.confidence >= .65f }
                val shoulder = left ?: frame.points[Joint.RightShoulder]?.takeIf { it.confidence >= .65f } ?: return@mapNotNull null
                val hip = frame.points[if (left != null) Joint.LeftHip else Joint.RightHip]
                    ?.takeIf { it.confidence >= .65f } ?: return@mapNotNull null
                val dx = shoulder.x-hip.x; val dy = hip.y-shoulder.y
                if (abs(dx)+abs(dy) < .001f) null else (atan2(abs(dx),dy)*180f/PI).toFloat()
            }
            if (torso.size >= 8) finding("Torso inclination", torso.count { it > 65f } > torso.size / 3,
                "Keep the load balanced over your midfoot and use a depth that lets you control your torso.",
                "The visible torso stayed within a moderate forward inclination.")
        }
        if(pattern==Movement.Curl) finding("Elbow range",low>100f || high<140f,
            "Use a controlled elbow bend and return without swinging.","A useful elbow range was visible.")
        if (pattern == Movement.Curl) {
            val bilateral = frames.mapNotNull { frame ->
                fun point(joint: Joint) = frame.points[joint]?.takeIf { it.confidence >= .65f }
                val left = angle(point(Joint.LeftShoulder) ?: return@mapNotNull null,
                    point(Joint.LeftElbow) ?: return@mapNotNull null, point(Joint.LeftWrist) ?: return@mapNotNull null)
                val right = angle(point(Joint.RightShoulder) ?: return@mapNotNull null,
                    point(Joint.RightElbow) ?: return@mapNotNull null, point(Joint.RightWrist) ?: return@mapNotNull null)
                if (left == null || right == null) null else abs(left-right)
            }
            if (bilateral.size >= 8) finding("Left–right elbow timing", bilateral.count { it > 25f } > bilateral.size / 3,
                "If performing simultaneous curls, keep both arms moving at a similar pace.",
                "Both visible elbows moved through similar angles.")
            val upperArm = frames.mapNotNull { frame ->
                fun point(joint: Joint) = frame.points[joint]?.takeIf { it.confidence >= .65f }
                val shoulder = point(Joint.LeftShoulder) ?: return@mapNotNull null
                val hip = point(Joint.LeftHip) ?: return@mapNotNull null
                val elbow = point(Joint.LeftElbow) ?: return@mapNotNull null
                angle(hip, shoulder, elbow)
            }
            if (upperArm.size >= 8) finding("Upper-arm movement", upperArm.count { it > 35f } > upperArm.size / 3,
                "Keep the upper arm comfortably near the torso while bending the elbow.",
                "The visible upper arm stayed near the torso.")
        }
        if(pattern in setOf(Movement.Lunge,Movement.ForwardLunge)) finding("Knee range",low>115f,
            "Use a comfortable stride and lower with control.","A controlled knee bend was visible.")
        if(pattern in setOf(Movement.Hinge,Movement.Deadlift)) {
            finding("Hip hinge",low>145f,
                "Send your hips back through a comfortable range while keeping the load close.",
                "A visible hip hinge was captured.")
            val knees = samples.mapNotNull { it.knee }
            if (knees.isNotEmpty() && pattern == Movement.Hinge) finding("Knee bend",knees.minOrNull()!!<105f,
                "Keep a soft knee bend and move primarily through the hips for a Romanian hinge.",
                "The visible knee bend stayed moderate.")
        }
        if(pattern==Movement.PullUp) finding("Elbow range",low>105f || high<140f,
            "Pull smoothly through a comfortable range without kicking.","A substantial elbow range was visible.")
        if(pattern==Movement.PushUp) finding("Elbow range",low>115f,
            "Lower under control through a comfortable shoulder range.","A substantial elbow bend was visible.")
        if (!hold && samples.size > 12) {
            val turns = mutableListOf<Long>()
            var state = 0
            for (sample in samples) {
                val next = if (sample.angle >= low+(high-low)*.75f) 1 else if (sample.angle <= low+(high-low)*.25f) -1 else state
                if (next != state && next != 0) { turns += sample.time; state = next }
            }
            val cycles = turns.zipWithNext().map { (a,b) -> b-a }
            if (cycles.size >= 4) {
                val mean = cycles.average()
                val variation = sqrt(cycles.map { (it-mean)*(it-mean) }.average()) / mean.coerceAtLeast(1.0)
                finding("Tempo consistency", variation > .45,
                    "Try a steady, controlled pace across repetitions.","The visible movement timing was consistent.")
            }
        }
        val score=(95 - findings.count { it.attention }*25).coerceIn(0,95)
        val representative = frames.firstOrNull { it.timeMs == samples.minByOrNull { sample -> sample.angle }?.time }
            ?.points?.filterValues { it.confidence >= .65f }.orEmpty()
        val normalized = if (representative.isEmpty()) emptyMap() else {
            val minX=representative.values.minOf { it.x }; val minY=representative.values.minOf { it.y }
            val width=representative.values.maxOf { it.x }-minX
            val height=representative.values.maxOf { it.y }-minY
            val scale=maxOf(width,height).coerceAtLeast(1f)
            representative.mapValues { (_, point) -> point.copy(x=(point.x-minX)/scale,y=(point.y-minY)/scale) }
        }
        return FormReport(exercise.name,setIndex,confidence,score,reps,findings,representativePose=normalized)
    }
}
