package com.example.tamo.ui

import androidx.compose.runtime.*

internal expect fun localDay(timestamp:Long=epochMillis()):String
internal expect fun localTime(timestamp:Long):String
internal expect fun localTimestamp(day:String,time:String):Long?

private fun leap(y:Int)=y%4==0&&(y%100!=0||y%400==0)
private fun monthDays(y:Int,m:Int)=when(m){2->if(leap(y))29 else 28;4,6,9,11->30;else->31}
fun validDay(day:String):Boolean {
    if(!Regex("\\d{4}-\\d{2}-\\d{2}").matches(day))return false
    val y=day.take(4).toInt();val m=day.substring(5,7).toInt();val d=day.takeLast(2).toInt()
    return y in 1900..2199&&m in 1..12&&d in 1..monthDays(y,m)
}
fun dayNumber(day:String):Int {
    require(validDay(day));val y=day.take(4).toInt();val m=day.substring(5,7).toInt()
    return (1900 until y).sumOf{if(leap(it))366 else 365}+(1 until m).sumOf{monthDays(y,it)}+day.takeLast(2).toInt()-1-25567
}
fun dayFromNumber(number:Int):String {
    var remaining=number+25567;require(remaining>=0);var y=1900
    while(remaining>=if(leap(y))366 else 365){remaining-=if(leap(y))366 else 365;y++}
    require(y<=2199);var m=1;while(remaining>=monthDays(y,m)){remaining-=monthDays(y,m);m++}
    return "$y-${m.toString().padStart(2,'0')}-${(remaining+1).toString().padStart(2,'0')}"
}
fun plusDays(day:String,count:Int)=dayFromNumber(dayNumber(day)+count)
fun weekday(day:String)=((dayNumber(day)+3)%7+7)%7+1
fun weekStart(day:String)=plusDays(day,1-weekday(day))
val WeekdayNames=listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
fun shortDay(day:String)=if(validDay(day))"${WeekdayNames[weekday(day)-1]} · ${day.takeLast(2)} ${listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")[day.substring(5,7).toInt()-1]}" else "Choose a date"
fun validTime(time:String)=Regex("([01]\\d|2[0-3]):[0-5]\\d").matches(time)

enum class PlanKind { Workout,Activity,Rest }
data class PlannedSession(val id:String=kotlin.random.Random.nextLong().toString(16),val day:String,val kind:PlanKind,val title:String,val notes:String="",val skipped:Boolean=false,val logId:String="",val reminderTime:String?=null)
data class WeeklyTargets(val workouts:Int=4,val minutes:Int=0,val kilometres:Double=0.0) {
    fun valid()=workouts in 0..14&&minutes in 0..10080&&kilometres.isFinite()&&kilometres in 0.0..1000.0&&(workouts>0||minutes>0||kilometres>0)
}
data class WeeklyProgress(val workouts:Int,val minutes:Int,val kilometres:Double)
fun PrototypeState.weekProgress(day:String=localDay()):WeeklyProgress {
    val start=weekStart(day);val end=plusDays(start,7)
    fun included(t:Long)=t>0&&localDay(t)>=start&&localDay(t)<end
    val w=savedWorkouts.filter{included(it.timestamp)};val a=savedActivities.filter{included(it.timestamp)}
    return WeeklyProgress(w.size,(w.sumOf{it.duration.toLong()}+a.sumOf{it.duration.toLong()}).div(60).toInt(),a.sumOf{it.distanceKm()?:0.0})
}
fun PrototypeState.putPlan(plan:PlannedSession):Boolean {
    if(!validDay(plan.day)||plan.notes.length>4000||plan.title.isBlank())return false
    if(plan.reminderTime!=null&&(plan.kind==PlanKind.Rest||!validTime(plan.reminderTime)))return false
    if(plan.kind==PlanKind.Workout&&(routines+DemoRoutines).none{it.name==plan.title})return false
    if(plan.kind==PlanKind.Activity&&plan.title !in ActivityTypes)return false
    if(plan.kind==PlanKind.Rest&&plans.any{it.id!=plan.id&&it.day==plan.day})return false
    if(plan.kind!=PlanKind.Rest&&plans.any{it.id!=plan.id&&it.day==plan.day&&it.kind==PlanKind.Rest})return false
    val index=plans.indexOfFirst{it.id==plan.id};if(index>=0)plans[index]=plan else plans.add(plan)
    if (plan.kind == PlanKind.Rest) evaluateAchievements(plan.id)
    return true
}
fun PrototypeState.linkPlan(id:String,logId:String){val i=plans.indexOfFirst{it.id==id};if(i>=0)plans[i]=plans[i].copy(logId=logId,skipped=false)}
fun PrototypeState.unlinkPlan(logId:String){plans.indices.forEach{i->if(plans[i].logId==logId)plans[i]=plans[i].copy(logId="")}}

internal data class HomeWorkout(
    val routine: Routine,
    val plan: PlannedSession? = null,
    val recordedWorkout: SavedWorkout? = null,
) {
    val repeat get() = recordedWorkout != null
    val reviewArg get() = plan?.let { "plan:${it.id}" } ?: routine.name
}

internal fun PrototypeState.routineForWorkout(name: String): Routine? =
    (routines.firstOrNull { it.name == name } ?: DemoRoutines.firstOrNull { it.name == name })
        ?.takeIf { routine -> routine.exercises.isNotEmpty() && routine.exercises.all { name -> exercises.any { it.name == name } } }

internal fun PrototypeState.nextPlannedWorkout(today: String = localDay()): HomeWorkout? =
    plans.asSequence()
        .filter { it.day >= today && it.kind == PlanKind.Workout && !it.skipped && it.logId.isBlank() }
        .sortedBy { it.day }
        .firstNotNullOfOrNull { plan -> routineForWorkout(plan.title)?.let { HomeWorkout(it, plan = plan) } }

internal fun PrototypeState.nextWorkoutPlanDay(today: String = localDay()): String {
    val restDates = plans.filter { it.kind == PlanKind.Rest }.mapTo(mutableSetOf()) { it.day }
    return generateSequence(plusDays(today, 1)) { plusDays(it, 1) }.first { it !in restDates }
}

internal fun PrototypeState.homeWorkout(today: String = localDay()): HomeWorkout? {
    nextPlannedWorkout(today)?.let { return it }

    val last = savedWorkouts.filter { it.sets.values.any { rows -> rows.any(SetRow::done) } }.maxByOrNull { it.timestamp }
    if (last != null) {
        val loggedOrder = last.sets.filterValues { it.any(SetRow::done) }.keys.toList()
        val template = routineForWorkout(last.title)
            ?: Routine(last.title, "Last workout", (last.duration / 60).coerceAtLeast(1), loggedOrder, rest = restSeconds)
        val repeat = template.copy(exercises = loggedOrder)
        if (canStartHomeWorkout(repeat)) {
            return HomeWorkout(repeat, recordedWorkout = last)
        }
    }
    return startingRoutine()?.let { HomeWorkout(it) }
}

internal fun PrototypeState.canStartHomeWorkout(routine: Routine): Boolean = routine.exercises.isNotEmpty() &&
    routine.exercises.all { name ->
        exercises.firstOrNull { it.name == name }?.matches(trainingMode, homeGear, trainingEquipment()) == true
    }

internal fun PrototypeState.beginHomeWorkout(workout: HomeWorkout): Boolean {
    if (workoutActive && !workoutSaved || !canStartHomeWorkout(workout.routine)) return false
    val recorded = workout.recordedWorkout
    if (recorded == null) {
        beginReviewedWorkout(workout.routine, emptyList(), emptyList(), workout.plan?.id.orEmpty())
    } else {
        val template = routineForWorkout(recorded.title) ?: workout.routine
        startWorkout(template, sessionExercises = workout.routine.exercises)
        repeatWorkoutId = recorded.id
        val prep = exercises.filter { it.purpose() == ExercisePurpose.WarmUp || it.purpose() == ExercisePurpose.Cooldown }.map { it.name }.toSet()
        preparationExercises.addAll(workoutExercises.filter { it in prep })
        workoutExercises.forEach { rows(it) }
    }
    return true
}

internal fun PrototypeState.repeatSource(): SavedWorkout? =
    savedWorkouts.firstOrNull { it.id == repeatWorkoutId }

internal data class WorkoutReminder(val planId: String, val day: String, val time: String, val title: String)

internal fun PrototypeState.workoutReminders(): List<WorkoutReminder> = plans.mapNotNull { plan ->
    plan.reminderTime?.takeIf {
        plan.kind != PlanKind.Rest && !plan.skipped && plan.logId.isBlank() &&
            !(workoutActive && !workoutSaved && activeWorkoutPlanId == plan.id) &&
            (plan.kind == PlanKind.Activity || routineForWorkout(plan.title) != null)
    }?.let { WorkoutReminder(plan.id, plan.day, it, plan.title) }
}

internal fun PrototypeState.workoutReminderDestination(planId: String): Screen? {
    val plan = plans.firstOrNull { it.id == planId && it.kind != PlanKind.Rest && !it.skipped } ?: return null
    if (plan.logId.isNotBlank()) return Screen(Route.HistoryDetail, plan.logId)
    if (plan.kind == PlanKind.Activity) return Screen(Route.ActivityPrep, "plan:${plan.id}")
    if (workoutActive && !workoutSaved && activeWorkoutPlanId == plan.id) return Screen(Route.Workout)
    return Screen(Route.WorkoutPrep, "plan:${plan.id}")
}

data class ReminderRule(val id:String=kotlin.random.Random.nextLong().toString(16),val title:String="Time to move",val days:Set<Int> = setOf(1,3,5),val hour:Int=18,val minute:Int=0,val enabled:Boolean=true) {
    fun valid()=title.isNotBlank()&&title.length<=80&&days.isNotEmpty()&&days.all{it in 1..7}&&hour in 0..23&&minute in 0..59
    fun time()="${hour.toString().padStart(2,'0')}:${minute.toString().padStart(2,'0')}"
    fun description()="${days.sorted().joinToString(" · "){WeekdayNames[it-1]}} / ${time()}"
}
internal interface ReminderController {
    val supported:Boolean
    val allowed:Boolean
    val status:String
    fun requestPermission()
    fun openSettings()
    fun schedule(rules:List<ReminderRule>)
    fun scheduleWorkouts(reminders:List<WorkoutReminder>) {}
    fun preview():Boolean
    fun notifyEvent(title:String,body:String):Boolean
}
@Composable internal expect fun rememberReminderController():ReminderController
internal val LocalReminders=staticCompositionLocalOf<ReminderController>{error("Reminder controller unavailable")}

fun PrototypeState.updateWorkout(id:String,title:String,duration:Int,notes:String,timestamp:Long,rows:Map<String,List<SetRow>>):Boolean {
    val i=savedWorkouts.indexOfFirst{it.id==id};if(i<0||title.isBlank()||title.length>120||notes.length>4000||duration !in 1..604800||timestamp !in 1..epochMillis())return false
    if(rows.values.flatten().isEmpty()||rows.any{(name,sets)->exercises.none{it.name==name}||sets.isEmpty()||sets.any{!it.done||!it.validFor(exercises.find{e->e.name==name})}})return false
    val w=savedWorkouts[i].copy(title=title.trim(),duration=duration,notes=notes,timestamp=timestamp,sets=rows.mapValues{it.value.toList()},volumeKg=workoutVolume(rows,exercises));savedWorkouts[i]=w
    val count=rows.values.sumOf{it.size};val wUnit=normalizeWeightUnit(weightUnit);val entry=Session(w.title,"Workout","${localDay(timestamp)} · ${localTime(timestamp)}",if(w.volumeKg>0)"${formatVolume(w.volumeKg, wUnit)} $wUnit" else "$count sets","${clock(duration)} · $count sets",id)
    val j=sessions.indexOfFirst{it.id==id};if(j>=0)sessions[j]=entry else sessions.add(0,entry)
    return true
}
fun PrototypeState.updateActivity(id:String,title:String,type:String,duration:Int,metric:String,notes:String,timestamp:Long):Boolean {
    val i=savedActivities.indexOfFirst{it.id==id};val def=ActivityDefinitions.find{it.name==type}?:return false
    if(i<0||title.isBlank()||title.length>120||notes.length>4000||duration !in 1..604800||timestamp !in 1..epochMillis()||(metric.isNotBlank()&&def.metric!=ActivityMetric.Time&&def.parseMetric(metric)==null))return false
    val a=savedActivities[i].copy(type=type,duration=duration,metric=def.parseMetric(metric),notes=notes,timestamp=timestamp);savedActivities[i]=a
    val entry=Session(title.trim(),type,"${localDay(timestamp)} · ${localTime(timestamp)}",a.metric?.let{def.metricText(it)}?:clock(duration),"${clock(duration)} · edited entry",id)
    val j=sessions.indexOfFirst{it.id==id};if(j>=0)sessions[j]=entry else sessions.add(0,entry)
    return true
}
data class ExercisePoint(val workout:SavedWorkout,val rows:List<SetRow>,val load:Double,val reps:Int,val seconds:Int,val volume:Double)
fun PrototypeState.exercisePoints(name:String,period:String):List<ExercisePoint> {
    val e=exercises.find{it.name==name}?:return emptyList()
    return periodWorkouts(period).mapNotNull{w->val rows=w.sets[name].orEmpty().filter{it.done&&it.kind==SetKind.Working&&it.validFor(e)}
        if(rows.isEmpty())null else ExercisePoint(w,rows,rows.maxOf{it.kg.toDoubleOrNull()?:0.0},rows.maxOf{it.reps.toInt()},if(e.tracking().timed())rows.maxOf{it.reps.toInt()} else 0,workoutVolume(mapOf(name to rows),exercises))
    }.sortedWith(compareBy<ExercisePoint>{it.workout.timestamp}.thenBy{it.workout.id})
}
