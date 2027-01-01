package com.example.tamo.character

import kotlin.math.*

enum class CharacterMotion(val label: String) {
    Idle("Idle"),
    Walk("Walk"),
    Run("Run"),
    Wave("Wave"),
    Flex("Flex"),
    Stretch("Stretch"),
    Jump("Jump"),
    Celebrate("Celebrate")
}

internal val InteractiveEmoteSequence = listOf(
    CharacterMotion.Wave,
    CharacterMotion.Flex,
    CharacterMotion.Jump,
    CharacterMotion.Celebrate,
    CharacterMotion.Stretch
)

internal val characterParents = intArrayOf(1,-1,1,1,-1,-1,2,3,4,5)
internal fun characterSkinWeight(bone:Int,y:Float):Float {
    if(bone==1) {
        val t=((y-23f/56f)/(7f/56f)).coerceIn(0f,1f)
        return t*t*(3f-2f*t)
    }
    val pivot=when(bone){2,3->(112f-64f)/56f;6,7->(112f-78f)/56f;8,9->(112f-98f)/56f;else->return 1f}
    val t=((pivot+.018f-y)/.09f).coerceIn(0f,1f)
    return t*t*(3f-2f*t)
}
private val pivotPixels = floatArrayOf(40f,58f,40f,89f,25f,64f,55f,64f,33f,89f,47f,89f,23f,78f,57f,78f,33f,98f,47f,98f)
internal fun identityMatrix()=FloatArray(16).also { for(i in 0..3)it[i*5]=1f }
internal fun multiplyMatrix(a:FloatArray,b:FloatArray):FloatArray = FloatArray(16) { index ->
    val row=index%4; val column=index/4
    var sum=0f
    for(k in 0..3)sum+=a[k*4+row]*b[column*4+k]
    sum
}

internal fun motionEntryRamp(eventAge: Float, duration: Float = 0.30f): Float {
    val u = (eventAge / duration).coerceIn(0f, 1f)
    return u * u * (3f - 2f * u)
}

/** Time-based hierarchical rig. Angles are damped before constructing rigid matrices,
 * so transitions preserve limb shape instead of blending/scaling vertex positions.
 */
internal class CharacterAnimator {
    private val angles = FloatArray(20)
    private var lift = 0f
    private var smoothedLookX = 0f
    private var smoothedLookY = 1f

    fun sample(
        seconds: Float,
        delta: Float,
        motion: CharacterMotion,
        eventAge: Float,
        reduced: Boolean,
        lookX: Float = 0f,
        lookY: Float = 1f,
    ): FloatArray {
        val target = FloatArray(20)
        val twoPi = 2f * PI.toFloat()
        val breath = if (reduced) 0f else sin(seconds * twoPi / 3.8f) * .005f
        var bodyLift = breath
        val clampedLookX = if (reduced) 0f else lookX.coerceIn(-1f, 1f)
        val clampedLookY = if (reduced) 1f else lookY.coerceIn(-1f, 1f)
        val blend = if (reduced) 1f else 1f - exp(-delta.coerceIn(0f, .1f) / .085f)
        val lookBlend = if (reduced) 1f else 1f - exp(-delta.coerceIn(0f, .1f) / .050f)
        smoothedLookX += (clampedLookX - smoothedLookX) * lookBlend
        smoothedLookY += (clampedLookY - smoothedLookY) * lookBlend
        val side = abs(smoothedLookX).coerceIn(0f, 1f)
        val dir = if (smoothedLookX < 0f) -1f else 1f
        if (!reduced) {
            val ramp = motionEntryRamp(eventAge)
            when (motion) {
                CharacterMotion.Idle -> {
                    // Organic living idle: proud upright posture even when oriented 3/4 Left/Right.
                    val sway = sin(seconds * twoPi / 7.6f)
                    target[0] = sin(seconds * twoPi / 3.8f) * .014f
                    target[0 * 2 + 1] = -sway * .010f
                    target[1] = sway * .03f
                    target[1 * 2 + 1] = sway * .012f
                    target[2 * 2 + 1] = -.045f - sway * .028f - dir * side * .04f
                    target[3 * 2 + 1] = .045f + sway * .028f - dir * side * .04f
                    target[6 * 2 + 1] = -.04f - abs(sway) * .03f + dir * side * .08f
                    target[7 * 2 + 1] = .04f + abs(sway) * .03f + dir * side * .08f
                }
                CharacterMotion.Walk, CharacterMotion.Run -> {
                    val run = motion == CharacterMotion.Run
                    val cadence = if (run) 2.85f else 1.55f
                    val gait = seconds * twoPi * cadence
                    val zAmp = if (run) .52f else .28f
                    val sideAmp = if (run) .68f else .42f
                    val frontWeight = 1f - side * 0.78f
                    val torsoRoll = sin(gait) * (if (run) .025f else .012f) * side
                    for (leg in 0..1) {
                        val swing = sin(gait + leg * PI.toFloat())
                        val legAz = swing * sideAmp * side + swing * 0.06f * frontWeight
                        target[(4 + leg) * 2] = swing * zAmp * frontWeight
                        target[(4 + leg) * 2 + 1] = legAz
                        // Pronounced runner heel kick-back on trailing leg & crisp reach on lead leg
                        val trailing = (legAz * dir) < 0f
                        target[(8 + leg) * 2] = -max(0f, -swing) * (if (run) .85f else .42f) * frontWeight
                        target[(8 + leg) * 2 + 1] = if (side > 0.15f) {
                            if (trailing) -dir * side * (if (run) .46f else .24f) * abs(swing)
                            else dir * side * (if (run) .14f else .06f) * abs(swing)
                        } else 0f
                        // Wide athletic bent-arm counter-pump across the body
                        target[(2 + leg) * 2] = -swing * zAmp * .8f * frontWeight
                        target[(2 + leg) * 2 + 1] = -swing * (sideAmp * 1.0f) * side + (-swing * 0.08f * frontWeight)
                        target[(6 + leg) * 2] = (if (run) -.65f else -.12f) * frontWeight
                        target[(6 + leg) * 2 + 1] = dir * side * (if (run) .46f else .22f) + (-swing * dir * side * (if (run) .14f else .07f))
                    }
                    // Keep spine upright and stabilize head horizon-level (never bowed or hunched over!)
                    target[0] = 0f
                    target[0 * 2 + 1] = -torsoRoll
                    target[1] = sin(gait) * (if (run) .018f else .010f)
                    target[1 * 2 + 1] = torsoRoll
                    bodyLift = abs(cos(gait)) * (if (run) .058f else .024f)
                }
                CharacterMotion.Wave -> {
                    // Warm head tilt, relaxed left arm, brisk right-side hello wave clear of head
                    val wavePhase = seconds * twoPi * 1.65f
                    target[1] = .065f * ramp
                    target[1 * 2 + 1] = -.032f * ramp
                    target[2 * 2 + 1] = -.09f * ramp
                    target[6 * 2 + 1] = -.10f * ramp
                    target[3 * 2 + 1] = (2.08f + sin(seconds * 3.1f) * .05f) * ramp
                    target[7 * 2 + 1] = (.18f + sin(wavePhase) * .46f) * ramp
                    bodyLift = breath + abs(sin(seconds * 3.1f)) * .005f * ramp
                }
                CharacterMotion.Flex -> {
                    // Classic double-bicep hero flex with rhythmic chest puff & proud stance
                    val pump = (sin(seconds * twoPi * 0.85f) + 1f) * 0.5f
                    target[0] = -.04f * pump * ramp
                    target[1] = sin(seconds * twoPi * 0.425f) * .035f * ramp
                    target[1 * 2] = -.045f * pump * ramp
                    target[2 * 2 + 1] = (-1.48f - pump * .06f) * ramp
                    target[3 * 2 + 1] = (1.48f + pump * .06f) * ramp
                    target[6 * 2 + 1] = (-1.36f - pump * .22f) * ramp
                    target[7 * 2 + 1] = (1.36f + pump * .22f) * ramp
                    target[4 * 2 + 1] = -.07f * ramp
                    target[5 * 2 + 1] = .07f * ramp
                    bodyLift = breath + .012f * pump * ramp
                }
                CharacterMotion.Stretch -> {
                    // Wide athletic overhead reach & lateral torso stretch cleanly clear of head
                    val cycle = seconds * twoPi / 3.2f
                    val lean = sin(cycle)
                    target[1] = lean * .055f * ramp
                    target[1 * 2 + 1] = lean * .065f * ramp
                    target[2 * 2 + 1] = (-2.16f + lean * .18f) * ramp
                    target[3 * 2 + 1] = (2.16f + lean * .18f) * ramp
                    target[6 * 2 + 1] = .14f * ramp
                    target[7 * 2 + 1] = -.14f * ramp
                    target[4 * 2 + 1] = -.06f * ramp
                    target[5 * 2 + 1] = .06f * ramp
                    bodyLift = breath + (1f - abs(lean)) * .014f * ramp
                }
                CharacterMotion.Jump -> {
                    // Playful plyometric star-jump / hop with mid-air V-arms & V-legs
                    val phase = (seconds * 1.15f) % 1f
                    val air = if (phase in 0.16f..0.72f) {
                        sin(((phase - 0.16f) / 0.56f) * PI.toFloat()).pow(1.05f)
                    } else 0f
                    val crouch = if (phase < 0.16f) sin(phase / 0.16f * PI.toFloat()) else if (phase > 0.72f) sin((phase - 0.72f) / 0.28f * PI.toFloat()) * 0.65f else 0f
                    target[2 * 2 + 1] = -.12f - 2.12f * air
                    target[3 * 2 + 1] = .12f + 2.12f * air
                    target[6 * 2 + 1] = -.10f - .16f * air
                    target[7 * 2 + 1] = .10f + .16f * air
                    target[4 * 2 + 1] = -.24f * air
                    target[5 * 2 + 1] = .24f * air
                    target[8 * 2] = .22f * crouch
                    target[9 * 2] = .22f * crouch
                    target[1 * 2] = .06f * crouch
                    bodyLift = air * .14f - crouch * .022f
                }
                CharacterMotion.Celebrate -> {
                    // Continuous festive victory double-pump & joyful hop
                    val intro = motionEntryRamp(eventAge, 0.7f)
                    val cycle = (seconds * 1.25f) % 1f
                    val hop = if (cycle < 0.6f) sin(cycle / 0.6f * PI.toFloat()).pow(1.2f) else 0f
                    val cheer = (.55f + .45f * hop) * intro
                    target[2 * 2 + 1] = -2.25f * cheer
                    target[3 * 2 + 1] = 2.25f * cheer
                    target[6 * 2 + 1] = -.28f * cheer
                    target[7 * 2 + 1] = .28f * cheer
                    target[4 * 2 + 1] = -.12f * hop * intro
                    target[5 * 2 + 1] = .12f * hop * intro
                    target[1] = sin(seconds * 3.8f) * .045f * cheer
                    target[1 * 2 + 1] = sin(seconds * 3.8f) * .025f * intro
                    bodyLift = breath + hop * .075f * intro
                }
            }
            // A finite, eased acknowledgement after selecting/equipping a look.
            val acknowledge=if(eventAge in 0f..0.7f)sin(eventAge/.7f*PI.toFloat()).pow(2) else 0f
            target[1]+=acknowledge*.035f
            target[2*2+1]-=acknowledge*.08f;target[3*2+1]+=acknowledge*.08f
        }
        for(i in angles.indices) angles[i]+=(target[i]-angles[i])*blend
        lift+=(bodyLift-lift)*blend
        val matrices = arrayOfNulls<FloatArray>(10)
        val liftWholeBody = motion in setOf(CharacterMotion.Walk, CharacterMotion.Run, CharacterMotion.Jump, CharacterMotion.Celebrate)
        fun matrix(b:Int):FloatArray {
            matrices[b]?.let{return it}
            val x=(pivotPixels[b*2]-40f)/56f;val y=(112f-pivotPixels[b*2+1])/56f
            val ax=angles[b*2];val az=angles[b*2+1]
            val cx=cos(ax);val sx=sin(ax);val cz=cos(az);val sz=sin(az)
            val m=identityMatrix()
            m[0]=cz;m[1]=sz;m[4]=-sz*cx;m[5]=cz*cx;m[6]=sx;m[8]=sz*sx;m[9]=-cz*sx;m[10]=cx
            m[12]=x-m[0]*x-m[4]*y;m[13]=y-m[1]*x-m[5]*y
            m[14]=-m[6]*y
            // Torso lifts across all motions; legs also lift during locomotion, jumps & victory hops.
            if(b==1 || (b in 4..5 && liftWholeBody)) m[13]+=lift
            return (if(characterParents[b]>=0)multiplyMatrix(matrix(characterParents[b]),m) else m).also { matrices[b]=it }
        }
        return FloatArray(160).also { result -> for(b in 0..9)matrix(b).copyInto(result,b*16) }
    }
}
