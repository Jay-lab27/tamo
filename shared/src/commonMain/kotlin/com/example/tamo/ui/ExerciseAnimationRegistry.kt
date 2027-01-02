package com.example.tamo.ui

import kotlin.math.*

internal enum class ExerciseGrip { Pronated, Supinated, Neutral, Open, FrontRack, Goblet }
internal enum class ExerciseMotion { Repetition, Hold, Orbit, EccentricReset }
internal enum class ExerciseSide(val label:String) { Left("Left"), Right("Right"), Alternate("Alternate") }
internal data class ExerciseAnimationSpec(
    val id:String,val name:String,val movement:Movement,val equipment:String,val cycleSeconds:Float,val cameraDegrees:Float,
    val grip:ExerciseGrip,val sided:Boolean,val alternating:Boolean,val canonicalRight:Boolean,val motion:ExerciseMotion,
)
internal data class ExerciseSample(val position:Float,val mirrored:Boolean=false,val cyclePhase:Float?=null)

/** Only small immutable recipes are global. Meshes/bitmaps stay viewport-owned.
 * Saved names remain compatible; IDs also allow unambiguous future deep links. */
internal object ExerciseAnimationRegistry {
    val all:List<ExerciseAnimationSpec> by lazy { AuthoredExerciseAnimations + TrainingVariationCatalog.all.map { TrainingVariationCatalog.spec(it) } }
    private val byName by lazy { all.associateBy{it.name} }
    private val byId by lazy { all.associateBy{it.id} }
    fun find(key:String)=byName[key] ?: byId[key] ?: when(key) {
        "Upper-chest dumbbell press"->byName["Incline dumbbell press"]
        else->null
    }
    fun exercise(key:String)=find(key)?.let{spec->DemoExercises.firstOrNull{it.name==spec.name}}
}
internal fun Exercise.animationSpec()=if(custom)null else ExerciseAnimationRegistry.find(name)
internal fun smoothStep(value:Float):Float {val x=value.coerceIn(0f,1f);return x*x*(3-2*x)}
internal fun exerciseSample(e:Exercise,phase:Float,side:ExerciseSide?=null,reverse:Boolean=false):ExerciseSample {
    val spec=requireNotNull(e.animationSpec()){"No authored animation for ${e.name}"}
    val t=((phase%1f)+1f)%1f
    if (!e.custom) TrainingVariationCatalog.find(e.name)?.let { return ExerciseSample(it.position(t), cyclePhase = t) }
    val selected=side ?: if(spec.alternating)ExerciseSide.Alternate else if(spec.canonicalRight)ExerciseSide.Right else ExerciseSide.Left
    // Each walking cycle contains two planted strides. The side control selects the lead.
    if (e.name == "Dumbbell walking lunge") return ExerciseSample(t, selected == ExerciseSide.Right, t)
    val alternate=selected==ExerciseSide.Alternate && spec.alternating
    val local=if(alternate)(t*2)%1f else t
    val mirrored=spec.sided && if(alternate)t>=.5f else (selected==ExerciseSide.Right)!=spec.canonicalRight
    if (e.name in setOf("Tempo push-up","Pause push-up","Squat pulse","Jump squat")) {
        val points = when(e.name) {
            "Tempo push-up" -> listOf(0f to 0f, .68f to 1f, 1f to 0f)
            "Pause push-up" -> listOf(0f to 0f, .36f to 1f, .58f to 1f, 1f to 0f)
            "Squat pulse" -> listOf(0f to 0f, .30f to 1f, .47f to .65f, .63f to 1f, 1f to 0f)
            else -> listOf(0f to 0f, .25f to 1f, .34f to 0f, .66f to 0f, .77f to 1f, 1f to 0f)
        }
        val (a,b)=points.zipWithNext().first { (a,b) -> t >= a.first && t <= b.first }
        val f=smoothStep((t-a.first)/(b.first-a.first))
        return ExerciseSample(a.second+(b.second-a.second)*f,mirrored,t)
    }
    val position=when(spec.motion) {
        ExerciseMotion.Hold->0f
        ExerciseMotion.Orbit->if(reverse)1-local else local
        ExerciseMotion.EccentricReset->when {local<.72f->smoothStep(local/.72f);local<.82f->1f;local<.96f->1-smoothStep((local-.82f)/.14f);else->0f}
        ExerciseMotion.Repetition->(1-cos(local*2*PI.toFloat()))*.5f
    }
    return ExerciseSample(position,mirrored,if(spec.motion==ExerciseMotion.EccentricReset)local else null)
}
internal fun V3.reflected()=V3(-x,y,z)
internal fun BodyPose.reflected()=copy(hips=hips.reflected(),shoulders=shoulders.reflected(),head=head.reflected(),
    elbows=elbows.reversed().map{it.reflected()},hands=hands.reversed().map{it.reflected()},
    knees=knees.reversed().map{it.reflected()},feet=feet.reversed().map{it.reflected()},right=right.reflected()*-1f)
