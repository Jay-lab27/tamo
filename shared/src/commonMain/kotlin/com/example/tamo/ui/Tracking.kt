package com.example.tamo.ui

import kotlin.math.*

internal expect fun monotonicMillis():Long
internal expect fun epochMillis():Long

/** A monotonic stopwatch, independent of Compose frames and navigation. */
class SessionClock(private val now:()->Long) {
    private var accumulated=0L
    private var started:Long?=null
    private var pendingDelay=0L
    val seconds get()=((accumulated+(started?.let{(now()-it).coerceAtLeast(0)}?:0))/1000).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val countdown get()=ceil(((started?.minus(now())?:pendingDelay).coerceAtLeast(0))/1000.0).toInt()
    fun start(delay:Int=0){accumulated=0;pendingDelay=delay.coerceAtLeast(0)*1000L;started=now()+pendingDelay}
    fun pause(){val t=started?:return;val current=now();accumulated+=(current-t).coerceAtLeast(0);pendingDelay=(t-current).coerceAtLeast(0);started=null}
    fun resume(){if(started==null){started=now()+pendingDelay;pendingDelay=0}}
    fun restore(seconds:Int){accumulated=seconds.coerceAtLeast(0)*1000L;started=null;pendingDelay=0}
}

enum class ActivityMetric(val label:String,val unit:String) {
    Kilometres("Distance","km"),Metres("Distance","m"),Repetitions("Jumps","reps"),Floors("Floors climbed","floors"),Rounds("Rounds completed","rounds"),Time("Duration","")
}
data class ActivityDefinition(val name:String,val metric:ActivityMetric,val paceDistanceMetres:Int=1000)
val ActivityDefinitions=listOf(
    ActivityDefinition("Walking",ActivityMetric.Kilometres),ActivityDefinition("Running",ActivityMetric.Kilometres),
    ActivityDefinition("Jogging",ActivityMetric.Kilometres),ActivityDefinition("Cycling",ActivityMetric.Kilometres),
    ActivityDefinition("Hiking",ActivityMetric.Kilometres),ActivityDefinition("Treadmill",ActivityMetric.Kilometres),
    ActivityDefinition("Indoor cardio",ActivityMetric.Time),ActivityDefinition("Jump rope",ActivityMetric.Repetitions),
    ActivityDefinition("Swimming",ActivityMetric.Metres,100),ActivityDefinition("Indoor cycling",ActivityMetric.Kilometres),
    ActivityDefinition("Elliptical",ActivityMetric.Kilometres),ActivityDefinition("Stair climbing",ActivityMetric.Floors),
    ActivityDefinition("Rowing",ActivityMetric.Metres,500),ActivityDefinition("HIIT",ActivityMetric.Rounds),ActivityDefinition("Yoga",ActivityMetric.Time),
)
fun activityDefinition(name:String)=ActivityDefinitions.firstOrNull{it.name==name}?:ActivityDefinitions.first()
data class SavedActivity(val id:String,val type:String,val duration:Int,val metric:Double?,val notes:String,val timestamp:Long,val rewardXp:Int=0,val routePoints:List<ShareRoutePoint> = emptyList())
fun SavedActivity.distanceKm():Double?=when(activityDefinition(type).metric){ActivityMetric.Kilometres->metric;ActivityMetric.Metres->metric?.div(1000);else->null}
fun SavedActivity.speedKmh():Double?=distanceKm()?.takeIf{it>0&&duration>0}?.times(3600.0)?.div(duration)
fun SavedActivity.pace():String? {
    val km=distanceKm()?.takeIf{it>0&&duration>0}?:return null
    val metres=activityDefinition(type).paceDistanceMetres
    return "${clock((duration/(km*1000)*metres).roundToInt())} / ${if(metres==1000)"km" else "$metres m"}"
}
fun ActivityDefinition.parseMetric(text:String):Double? {
    if(text.isBlank()||metric==ActivityMetric.Time)return null
    return text.toDoubleOrNull()?.takeIf{it.isFinite()&&it>=0&&it<=1_000_000&& (metric !in setOf(ActivityMetric.Repetitions,ActivityMetric.Floors,ActivityMetric.Rounds)||it%1.0==0.0)}
}
fun number(value:Double):String=if(value%1==0.0)value.toLong().toString() else (round(value*10)/10).toString()
const val LB_PER_KG = 2.2046226218
fun normalizeWeightUnit(unit: String): String = if (unit.equals("lb", ignoreCase = true)) "lb" else "kg"
fun convertKgToDisplayValue(kgValue: Double, unit: String): Double =
    if (normalizeWeightUnit(unit) == "lb") kgValue * LB_PER_KG else kgValue
fun formatLoad(kgValue: Double, unit: String): String {
    val u = normalizeWeightUnit(unit)
    if (u == "kg") return number(kgValue)
    val lb = kgValue * LB_PER_KG
    val nearestInt = lb.roundToLong()
    if (abs(lb - nearestInt) < 0.06) return nearestInt.toString()
    val nearestHalf = (lb * 2.0).roundToLong() / 2.0
    if (abs(lb - nearestHalf) < 0.06) return number(nearestHalf)
    return number(lb)
}
fun formatLoadWithUnit(kgValue: Double, unit: String): String = "${formatLoad(kgValue, unit)} ${normalizeWeightUnit(unit)}"
fun kgTextToDisplay(kgText: String, unit: String): String {
    val u = normalizeWeightUnit(unit)
    if (u == "kg") return kgText
    val parsed = kgText.toDoubleOrNull() ?: return ""
    return formatLoad(parsed, "lb")
}
fun displayInputToKgText(input: String, unit: String): String {
    val cleaned = input.filter { it.isDigit() || it == '.' }
    val u = normalizeWeightUnit(unit)
    if (u == "kg") return cleaned
    if (cleaned.isBlank()) return ""
    val lb = cleaned.toDoubleOrNull() ?: return ""
    val kg = ((lb / LB_PER_KG) * 10000.0).roundToLong() / 10000.0
    return if (kg % 1.0 == 0.0) kg.toLong().toString() else kg.toString()
}
fun formatVolume(volumeKg: Double, unit: String): String = number(convertKgToDisplayValue(volumeKg, unit))
fun ActivityDefinition.metricText(value:Double?)=value?.let{"${number(it)} ${metric.unit}"}?:"Not entered"

fun SetRow.validFor(exercise:Exercise?):Boolean {
    val n=reps.toIntOrNull()?:return false
    val tracking=exercise?.tracking()?:SetTracking.LoadAndReps
    if(n !in 1..if(tracking.timed())86400 else 10000)return false
    return !tracking.loaded()||(kg.toDoubleOrNull()?.let{it.isFinite()&&it in 0.0..10000.0}==true)
}

internal fun PrototypeState.previousExerciseSets(exercise: Exercise, kind: SetKind): List<SetRow> =
    savedWorkouts.asSequence().mapNotNull { workout ->
        workout.sets[exercise.name]?.filter { it.done && it.kind == kind && it.validFor(exercise) }
            ?.takeIf { it.isNotEmpty() }?.let { workout.timestamp to it }
    }.maxByOrNull { it.first }?.second.orEmpty()

internal fun PrototypeState.previousSetsForRows(exercise: Exercise, current: List<SetRow>): List<SetRow?> {
    if (repeatWorkoutId.isNotEmpty()) {
        val recorded = repeatSource()?.sets?.get(exercise.name).orEmpty()
        val byIndex = recorded.mapIndexed { index, row -> (row.workoutIndex ?: index) to row }.toMap()
        return current.indices.map { byIndex[it]?.takeIf { row -> row.done && row.validFor(exercise) } }
    }
    val previous = current.map { it.kind }.distinct().associateWith { previousExerciseSets(exercise, it) }
    val legacy = previous.mapValues { (_, rows) -> rows.filter { it.workoutIndex == null }.iterator() }
    return current.mapIndexed { index, row ->
        previous.getValue(row.kind).firstOrNull { it.workoutIndex == index }
            ?: legacy.getValue(row.kind).let { if (it.hasNext()) it.next() else null }
    }
}

internal fun SetRow.previousSetLabel(tracking: SetTracking, unit: String): String {
    val performance = if (tracking.timed()) "$reps sec" else "$reps reps"
    val load = if (tracking.loaded()) "${kgTextToDisplay(kg, unit)} $unit · " else ""
    return "Last time · $load$performance"
}
fun Exercise.volumeFactor():Int=when {
    tracking()!=SetTracking.LoadAndReps->0
    equipment!="Dumbbells"->1
    name in setOf("Goblet squat","Dumbbell overhead triceps extension")->1
    name in setOf("Dumbbell reverse lunge","Dumbbell Bulgarian split squat","Dumbbell step-up")->4
    else->2
}
fun workoutVolume(sets:Map<String,List<SetRow>>,exercises:List<Exercise>):Double=sets.entries.sumOf{(name,rows)->
    val e=exercises.find{it.name==name};val factor=e?.volumeFactor()?:1
    rows.filter{it.done&&it.validFor(e)}.sumOf{(it.kg.toDoubleOrNull()?:0.0)*(it.reps.toIntOrNull()?:0)*factor}
}
data class ExerciseRecord(val name:String,val bestLoad:Double?,val bestReps:Int,val bestSeconds:Int,val sessions:Int)
fun SetRow.estimated1RmKg(): Double? {
    val load = kg.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } ?: return null
    val r = reps.toIntOrNull()?.takeIf { it in 1..30 } ?: return null
    return if (r == 1) load else load * (1.0 + r / 30.0)
}
fun SetRow.isLivePrFor(exercise: Exercise, savedWorkouts: List<SavedWorkout>): Boolean {
    if (!done || kind == SetKind.WarmUp || !validFor(exercise)) return false
    val prior = savedWorkouts.flatMap { w ->
        w.sets[exercise.name].orEmpty().filter { it.done && it.kind != SetKind.WarmUp && it.validFor(exercise) }
    }
    if (prior.isEmpty()) return false
    if (exercise.tracking() == SetTracking.LoadAndReps) {
        val curKg = kg.toDoubleOrNull() ?: 0.0
        val curReps = reps.toIntOrNull() ?: 0
        val curE1rm = estimated1RmKg() ?: 0.0
        val bestKg = prior.maxOfOrNull { it.kg.toDoubleOrNull() ?: 0.0 } ?: 0.0
        val bestE1rm = prior.mapNotNull { it.estimated1RmKg() }.maxOrNull() ?: 0.0
        val priorRepsAtLoad = prior.filter { (it.kg.toDoubleOrNull() ?: 0.0) >= curKg - 1e-6 }.maxOfOrNull { it.reps.toIntOrNull() ?: 0 } ?: 0
        return (bestKg > 0.0 && curKg > bestKg) || (priorRepsAtLoad > 0 && curReps > priorRepsAtLoad) || (bestE1rm > 0.0 && curE1rm > bestE1rm + 0.2)
    }
    if (exercise.tracking() == SetTracking.LoadAndSeconds) {
        val curKg = kg.toDoubleOrNull() ?: 0.0
        val curSec = reps.toIntOrNull() ?: 0
        val bestKg = prior.maxOfOrNull { it.kg.toDoubleOrNull() ?: 0.0 } ?: 0.0
        val bestSec = prior.maxOfOrNull { it.reps.toIntOrNull() ?: 0 } ?: 0
        val bestWork = prior.maxOfOrNull { (it.kg.toDoubleOrNull() ?: 0.0) * (it.reps.toIntOrNull() ?: 0) } ?: 0.0
        val curWork = curKg * curSec
        return (bestKg > 0.0 && curKg > bestKg) || (bestWork > 0.0 && curWork > bestWork + 1.0) || (bestSec > 0 && curSec > bestSec && curKg >= bestKg - 1e-6)
    }
    val curReps = reps.toIntOrNull() ?: 0
    val bestReps = prior.maxOfOrNull { it.reps.toIntOrNull() ?: 0 } ?: 0
    return bestReps > 0 && curReps > bestReps
}
fun PrototypeState.exerciseRecords():List<ExerciseRecord> = savedWorkouts.flatMap{it.sets.keys}.distinct().mapNotNull{name->
    val e=exercises.find{it.name==name}?:return@mapNotNull null
    if(e.purpose()!=ExercisePurpose.Strength)return@mapNotNull null
    val rows=savedWorkouts.flatMap{it.sets[name].orEmpty()}.filter{it.done&&it.validFor(e)&&it.kind!=SetKind.WarmUp}
    if(rows.isEmpty())null else ExerciseRecord(name,if(e.tracking().loaded())rows.mapNotNull{it.kg.toDoubleOrNull()}.maxOrNull() else null,
        if(e.tracking().timed())0 else rows.maxOf{it.reps.toInt()},if(e.tracking().timed())rows.maxOf{it.reps.toInt()} else 0,
        savedWorkouts.count{it.sets[name].orEmpty().any{row->row.done&&row.validFor(e)&&row.kind!=SetKind.WarmUp}})
}
fun PrototypeState.progressionNote(name:String):String {
    val e=exercises.find{it.name==name}?:return "Log a controlled working set to establish a baseline."
    val recent=savedWorkouts.map{it.sets[name].orEmpty().filter{r->r.done&&r.kind==SetKind.Working&&r.validFor(e)}}.filter{it.isNotEmpty()}.take(2)
    if(recent.size<2)return "Build a baseline with controlled working sets. Keep the load and technique consistent so sessions can be compared."
    if(e.tracking()!=SetTracking.LoadAndReps)return "Compare your recent repetitions or hold time. Increase the challenge only while keeping the same controlled position."
    val target=e.reps.toIntOrNull()?:10
    val sameLoad=recent.flatten().map{it.kg.toDouble()}.distinct().size==1
    return if(sameLoad&&recent.all{rows->rows.all{it.reps.toInt()>=target}})"You met the example repetition target at the same load in two logged sessions. If technique and effort remain comfortable, consider the smallest available increase; your next set stays editable."
    else "Repeat a manageable load and work toward consistent repetitions with the same range and control. No automatic load increase is applied."
}
fun PrototypeState.periodWorkouts(period:String,now:Long=epochMillis())=savedWorkouts.filter{it.timestamp in periodCutoff(period,now)..now}
fun PrototypeState.periodActivities(period:String,now:Long=epochMillis())=savedActivities.filter{it.timestamp in periodCutoff(period,now)..now}
fun periodCutoff(period:String,now:Long):Long=when(period){"Day"->now-86400000L;"Week"->now-7*86400000L;"Month"->now-30*86400000L;"Year"->now-365*86400000L;else->0L}
fun periodLabel(period:String)=when(period){"Day"->"Past 24 hours";"Week"->"Past 7 days";"Month"->"Past 30 days";"Year"->"Past 365 days";else->"All saved records"}
fun PrototypeState.primarySetCounts(period:String="Week"):Map<String,Int> {
    val result=linkedMapOf<String,Int>()
    periodWorkouts(period).forEach{w->w.sets.forEach{(name,rows)->val e=exercises.find{it.name==name}
        if(e!=null&&e.purpose()==ExercisePurpose.Strength){val count=rows.count{it.done&&it.kind!=SetKind.WarmUp&&it.validFor(e)};result[e.muscle]=(result[e.muscle]?:0)+count}}}
    return result
}
fun PrototypeState.detailedMuscleSetUnits(period: String = "Week"): Map<String, Double> {
    val result = linkedMapOf<String, Double>()
    fun mapBucket(m: Muscle): String = when (m) {
        Muscle.Pectorals -> "Chest"
        Muscle.Lats, Muscle.Rhomboids, Muscle.MidLowerTraps, Muscle.UpperTraps, Muscle.Erectors -> "Back"
        Muscle.FrontDelts, Muscle.SideDelts, Muscle.RearDelts, Muscle.RotatorCuff -> "Shoulders"
        Muscle.Biceps, Muscle.Brachialis -> "Biceps"
        Muscle.Triceps -> "Triceps"
        Muscle.ForearmFlexors, Muscle.Brachioradialis -> "Forearms"
        Muscle.Quads -> "Quads"
        Muscle.Hamstrings -> "Hamstrings"
        Muscle.Glutes, Muscle.HipFlexors, Muscle.Adductors -> "Glutes"
        Muscle.Gastrocnemius, Muscle.Soleus, Muscle.TibialisAnterior -> "Calves"
        Muscle.Abs, Muscle.Obliques, Muscle.Serratus -> "Core"
    }
    periodWorkouts(period).forEach { w ->
        w.sets.forEach { (name, rows) ->
            val e = exercises.find { it.name == name }
            if (e != null && e.purpose() == ExercisePurpose.Strength) {
                val count = rows.count { it.done && it.kind != SetKind.WarmUp && it.validFor(e) }
                if (count > 0) {
                    val targets = muscleTargetsFor(e.name)
                    if (targets != null) {
                        targets.primary.map(::mapBucket).distinct().forEach { b ->
                            result[b] = (result[b] ?: 0.0) + count.toDouble()
                        }
                        val primBuckets = targets.primary.map(::mapBucket).toSet()
                        targets.supporting.map(::mapBucket).distinct().filter { it !in primBuckets }.forEach { b ->
                            result[b] = (result[b] ?: 0.0) + count * 0.5
                        }
                    } else {
                        val fallbackBucket = when (e.muscle) {
                            "Legs" -> "Quads"
                            "Arms" -> "Biceps"
                            else -> e.muscle
                        }
                        result[fallbackBucket] = (result[fallbackBucket] ?: 0.0) + count.toDouble()
                    }
                }
            }
        }
    }
    return result
}
data class Prescription(val sets:Int,val reps:Int,val rest:Int,val timed:Boolean)
fun Routine.prescription(e:Exercise):Prescription {
    // Older versions marked editor-created routines as templates, even with a custom prescription.
    val catalogDefaults = template && focus != "Your custom session"
    val timed = e.tracking().timed()
    val count = (exerciseSetCounts[e.name] ?: if (catalogDefaults && e.purpose() != ExercisePurpose.Strength) 1 else setCount).coerceIn(1, 20)
    val target = exerciseTargets[e.name] ?: when {
        timed -> e.reps.toIntOrNull() ?: 20
        catalogDefaults -> e.reps.toIntOrNull() ?: repetitions
        else -> repetitions
    }
    val minimumRest = guideFor(e.name)?.movement in setOf(Movement.Squat, Movement.Deadlift, Movement.Bench, Movement.PullUp, Movement.Dip)
    val basePause = exerciseRest[e.name] ?: rest
    val pause = if (exerciseRest[e.name] == null && catalogDefaults && minimumRest) max(basePause, 90) else basePause
    return Prescription(count, target.coerceAtLeast(1), pause.coerceIn(0, 600), timed)
}
fun PrototypeState.currentBadges():List<Badge> {
    val counts=listOf(savedWorkouts.size,savedActivities.size,savedActivities.count{it.type in listOf("Running","Jogging")},savedActivities.count{it.type in listOf("Cycling","Indoor cycling")},
        savedWorkouts.sumOf{it.volumeKg}.toInt(),savedActivities.sumOf{it.distanceKm()?:0.0}.toInt(),exerciseRecords().size,periodWorkouts("Week").size+periodActivities("Week").size,level,owned.size)
    val targets=listOf(1,1,1,1,150000,300,10,4,10,5)
    return DemoBadges.mapIndexed{i,b->b.copy(progress=(counts[i].toFloat()/targets[i]).coerceAtMost(1f),target="${counts[i]} / ${targets[i]}")}
}
fun Routine.effectiveDifficulty():String=if(exercises.any{name->DemoExercises.find{it.name==name}?.difficulty=="Advanced"})"Advanced" else if(exercises.any{name->DemoExercises.find{it.name==name}?.difficulty=="Intermediate"})"Intermediate" else difficulty
