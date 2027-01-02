package com.example.tamo.ui

import androidx.compose.runtime.Composable
import com.example.tamo.character.CharacterAppearance

internal interface TrainingStorage { fun read():String?;fun write(value:String) }
@Composable internal expect fun rememberTrainingStorage():TrainingStorage
internal expect fun trainingTimestamp():String
data class SavedWorkout(val title:String,val duration:Int,val notes:String,val sets:Map<String,List<SetRow>>,val id:String=kotlin.random.Random.nextLong().toString(16),val timestamp:Long=0,val volumeKg:Double=0.0,val rewardXp:Int=0,val formReports:List<FormReport> = emptyList())

/** Length-prefixed records preserve names, multiline notes and arbitrary user text. */
internal fun encodeRecords(records:List<List<String>>):String=buildString {
    append("TAMO1:");append(records.size);append(':')
    records.forEach{row->append(row.size);append(':');row.forEach{append(it.length);append(':');append(it)}}
}
internal fun decodeRecords(value:String):List<List<String>> {
    require(value.startsWith("TAMO1:")&&value.length<=16_000_000)
    var offset=6
    fun count(max:Int):Int {val end=value.indexOf(':',offset);require(end>=offset&&end-offset<=8);val n=value.substring(offset,end).toInt();require(n in 0..max);offset=end+1;return n}
    val rows=List(count(50_000)){List(count(20_000)){val length=count(1_000_000);require(offset+length<=value.length);value.substring(offset,offset+length).also{offset+=length}}}
    require(offset==value.length);return rows
}
private val LegacyBuiltInRoutineExercises = mapOf(
    "Push Day" to listOf("Barbell bench press", "Dumbbell shoulder press", "Incline dumbbell press", "Triceps pushdown"),
    "Pull Day" to listOf("Lat pulldown", "Seated cable row", "Dumbbell curl"),
    "Leg Day" to listOf("Barbell squat", "Romanian deadlift", "Bodyweight squat"),
    "Upper Body" to listOf("Barbell bench press", "Lat pulldown", "Dumbbell shoulder press"),
    "Lower Body" to listOf("Barbell squat", "Romanian deadlift", "Plank"),
    "Full Body" to listOf("Barbell squat", "Barbell bench press", "Seated cable row", "Plank"),
    "Home Workout" to listOf("Push-up", "Bodyweight squat", "Plank"),
    "Bodyweight Workout" to listOf("Push-up", "Bodyweight squat", "Plank"),
    "Home Dumbbells" to listOf("Goblet squat", "Dumbbell shoulder press", "Dumbbell curl", "Reverse lunge"),
    "Calisthenics Pull" to listOf("Pull-up", "Inverted row", "Dead hang"),
    "Chest & Triceps" to listOf("Dumbbell bench press", "Incline dumbbell press", "Close-grip barbell bench press", "Triceps pushdown"),
    "Back & Biceps" to listOf("Lat pulldown", "Seated cable row", "Hammer curl", "Cable curl"),
    "Shoulder Session" to listOf("Dumbbell shoulder press", "Dumbbell lateral raise", "Cable face pull"),
    "Quad-Focused Legs" to listOf("Horizontal leg press", "Leg extension", "Dumbbell reverse lunge", "Dumbbell calf raise"),
    "Posterior Chain" to listOf("Dumbbell Romanian deadlift", "Seated leg curl", "Glute bridge"),
    "Dumbbell Full Body" to listOf("Goblet squat", "Dumbbell bench press", "Bent-over dumbbell row", "Dumbbell shoulder press"),
    "Gym Machines" to listOf("Machine chest press", "Lat pulldown", "Horizontal leg press", "Seated leg curl"),
    "Upper Body B" to listOf("Dumbbell bench press", "Bent-over dumbbell row", "Dumbbell lateral raise", "Hammer curl"),
    "Lower Body B" to listOf("Horizontal leg press", "Seated leg curl", "Dumbbell calf raise", "Plank"),
    "Bakal Basics A" to listOf("Goblet squat", "Dumbbell bench press", "Bent-over dumbbell row", "Plank"),
    "Bakal Basics B" to listOf("Dumbbell Romanian deadlift", "Dumbbell shoulder press", "Dumbbell reverse lunge", "Hammer curl"),
    "Bakal Barbell A" to listOf("Barbell squat", "Barbell bench press", "Barbell bent-over row"),
    "Bakal Barbell B" to listOf("Barbell deadlift", "Barbell overhead press", "Barbell curl", "Crunch"),
    "Classic Chest Day" to listOf("Barbell bench press", "Incline dumbbell press", "Dumbbell chest fly", "Push-up"),
    "Classic Back Day" to listOf("Lat pulldown", "Barbell bent-over row", "One-arm dumbbell row", "Dumbbell shrug"),
    "Push / Free Weights" to listOf("Dumbbell bench press", "Barbell overhead press", "Dumbbell lateral raise", "Dumbbell overhead triceps extension"),
    "Pull / Free Weights" to listOf("Barbell bent-over row", "Bent-over reverse fly", "Barbell curl", "Hammer curl"),
    "Legs / Free Weights" to listOf("Goblet squat", "Dumbbell Romanian deadlift", "Dumbbell Bulgarian split squat", "Dumbbell calf raise"),
    "Upper / Budget Gym" to listOf("Dumbbell bench press", "One-arm dumbbell row", "Dumbbell shoulder press", "EZ-bar curl"),
    "Lower / Budget Gym" to listOf("Barbell front squat", "Romanian deadlift", "Dumbbell step-up", "Crunch"),
    "Busy Gym / Dumbbells" to listOf("Goblet squat", "Bent-over dumbbell row", "Dumbbell shoulder press", "Dumbbell Romanian deadlift"),
    "Chest / Incline Dumbbells" to listOf("Incline dumbbell press", "Incline dumbbell chest fly", "Dumbbell bench press"),
)

internal fun PrototypeState.savedText():String {
    val rows=mutableListOf<List<String>>()
    rows+=listOf("profile",name,age,height,weight,gender,units,experience,trainingMode.name,homeGear,theme,onboarding.toString(),level.toString(),xp.toString(),coins.toString(),tokens.toString())
    rows+=listOf("companionStats",companionStats.strength.toString(),companionStats.agility.toString(),companionStats.speed.toString(),companionStats.health.toString())
    rows+=listOf("folkloreGame",gameBestSeconds.toString(),gameRuns.toString(),gameBosses.toString(),gameStarter,gameMightRank.toString(),gameSpeedRank.toString(),gameHpRank.toString(),gameMagnetRank.toString(),gameLuckRank.toString(),gameRevivalRank.toString(),gameBestLevel.toString(),gameMusicVol.toString(),gameSfxVol.toString())
    rows+=listOf("folklorePrefs",gameMasterVol.toString(),gameVoiceVol.toString(),gameMuted.toString(),gameGraphicsQuality.toString(),gameVfxQuality.toString(),gameScreenShake.toString(),gameDamageNumbers.toString(),gamePerformanceMode.toString(),gameAutoPause.toString(),gameDamageIndicators.toString(),gameFloatingDamage.toString(),gameAimAssist.toString(),gameTouchSensitivity.toString(),gameControlLayout.toString(),gameButtonSize.toString(),gameVibration.toString(),gameHighReadability.toString(),gameColorMode.toString())
    val _metaSync = folkloreMetaVersion // trigger snapshotFlow on meta mutations
    rows += folkloreMeta.toStorageRows()
    rows+=listOf("weeklyTargets",weeklyTargets.workouts.toString(),weeklyTargets.minutes.toString(),weeklyTargets.kilometres.toString())
    plans.forEach{rows+=listOf("plan",it.id,it.day,it.kind.name,it.title,it.notes,it.skipped.toString(),it.logId,it.reminderTime.orEmpty())}
    reminders.forEach{rows+=listOf("reminder",it.id,it.title,it.days.sorted().joinToString(","),it.hour.toString(),it.minute.toString(),it.enabled.toString())}
    rows+=listOf("preparation",activeWorkoutPlanId,activeActivityPlanId)+preparationExercises
    if(repeatWorkoutId.isNotEmpty())rows+=listOf("repeatWorkout",repeatWorkoutId)
    rows+=listOf("appearance")+appearance.keys()
    rows+=listOf("exerciseAthlete",exerciseAthlete.name)
    if(exerciseAthleteCustom)rows+=listOf("exerciseAthleteCustom","true")
    rows+=listOf("gym")+gymGear;rows+=listOf("favorites")+favorites
    rows+=listOf("calisthenicsGear")+calisthenicsGear
    rows+=listOf("goals")+goals;rows+=listOf("equipment")+equipment
    rows+=listOf("body")+bodyEntries
    bodyLogs.take(300).forEach { b ->
        rows += listOf(
            "bodyLogV2",
            b.id,
            b.timestampMs.toString(),
            b.weightKg?.toString().orEmpty(),
            b.heightCm?.toString().orEmpty(),
            b.waistCm?.toString().orEmpty(),
            b.chestCm?.toString().orEmpty(),
            b.armsCm?.toString().orEmpty(),
            b.thighsCm?.toString().orEmpty(),
            b.hipsCm?.toString().orEmpty(),
            b.summaryText
        )
    }
    rows+=listOf("prefs",reducedMotion.toString(),showCharacter.toString(),sound.toString(),haptics.toString(),restSeconds.toString())
    rows+=listOf("flexAppTheme",flexAccent,flexSurface,flexTitleFont,flexFrameStyle,flexDotoHeaders.toString(),flexAnatomyFinish,flexAnatomyFibers.toString(),flexAnatomyBuild)
    rows+=listOf("flexCardPrefs",shareTemplate,shareLayout,shareAccent,shareFont,shareFrame,shareCardSurface,shareBodyMapSide,shareShowIdentity.toString(),shareShowDate.toString(),shareShowBreakdown.toString(),shareShowDayCount.toString(),shareShowRankBadge.toString(),shareBrand.toString(),shareXp.toString(),shareCalories.toString(),shareWhite.toString(),shareCustomHeadline,shareCustomCaption,shareAnatomyStyle,shareAnatomyBuild,shareAnatomyFibers.toString(),shareAnatomyScale,shareScrim.toString(),shareAnatomyCustomMuscles.toString(),shareCustomPrimaryMuscles.joinToString("|"){it.name},shareCustomSecondaryMuscles.joinToString("|"){it.name},shareOverlayAnchor,sharePhotoFlipped.toString())
    flexSavedPresets.take(16).forEach { p ->
        rows += listOf("flexPreset",p.id,p.name,p.template,p.layout,p.accent,p.font,p.frame,p.surface,p.bodyMapSide,p.showIdentity.toString(),p.showDate.toString(),p.showBreakdown.toString(),p.showDayCount.toString(),p.showRankBadge.toString(),p.anatomyStyle,p.anatomyScale)
    }
    rows+=listOf("experiencePrefs",guidedView.toString(),preferredMinutes.toString(),setupCompleted.toString())
    rows+=listOf("onboardingPrefs",targetWeight,activityLevel,characterName,onboardingStep,workoutTypes.joinToString("|"),restDays.sorted().joinToString(","),language,milestoneAlerts.toString(),recapAlerts.toString(),autoPause.toString())
    rows+=listOf("trackingPrefs",showPrevious.toString(),countdown.toString(),autoStartRest.toString(),prefillPrevious.toString(),weightUnit)
    rows+=listOf("stepPrefs",dailyStepGoal.toString(),manualStepsDay,manualStepsToday.toString())
    rows+=listOf("extraPrefs",separateWarmups.toString(),hideRouteEnds.toString(),photoPrivate.toString(),onlineMapTiles.toString(),permissionsPrompted.toString())
    if(photos.isNotEmpty())rows+=listOf("photos")+photos
    rows+=listOf("owned")+owned
    rows+=listOf("wishlist",savingFor)+wishlist
    purchases.forEach{rows+=listOf("purchase",it.itemId,it.price.toString(),it.timestamp.toString())}
    coinBonuses.forEach{rows+=listOf("coinBonus",it.id,it.title,it.coins.toString(),it.sourceId,it.timestamp.toString())}
    savedOutfits.forEach{rows+=listOf("outfit")+it.keys()}
    sessions.forEach{rows+=listOf("session",it.title,it.kind,it.date,it.value,it.detail,it.id,it.sample.toString())}
    routines.forEachIndexed { i, r ->
        rows += listOf("routine",r.name,r.focus,r.minutes.toString(),r.difficulty,r.setCount.toString(),r.repetitions.toString(),r.rest.toString()) + r.exercises
        rows += listOf("routineMeta",i.toString(),r.template.toString())
        r.exerciseTargets.forEach { (exercise, target) -> rows += listOf("routineTarget", i.toString(), exercise, target.toString()) }
        r.exerciseSetCounts.forEach { (exercise, count) -> rows += listOf("routineSetCount", i.toString(), exercise, count.toString()) }
        r.exerciseRest.forEach { (exercise, sec) -> rows += listOf("routineRest", i.toString(), exercise, sec.toString()) }
    }
    exercises.filter{it.custom || it.name !in DemoExercises.map(Exercise::name)}.forEach{rows+=listOf("custom",it.name,it.muscle,it.equipment,it.difficulty,it.reps,it.weight,it.customTracking?.name.orEmpty())}
    savedWorkouts.forEachIndexed{i,w->rows+=listOf("saved",i.toString(),w.title,w.duration.toString(),w.notes,w.id,w.timestamp.toString(),w.volumeKg.toString(),w.rewardXp.toString());w.sets.forEach{(name,sets)->rows+=listOf("loggedExercise",i.toString(),name);sets.forEach{s->rows+=listOf("logged",i.toString(),name,s.kg,s.reps,s.done.toString(),s.kind.name,s.workoutIndex?.toString().orEmpty(),s.rpe)}}}
    savedWorkouts.forEachIndexed { i, w ->
        w.formReports.forEach { r ->
            rows += listOf("formReport", i.toString(), r.exercise, r.setIndex.toString(), r.confidence.toString(),
                r.score?.toString().orEmpty(), r.repetitions.toString(), r.limited.orEmpty(), r.videoId.orEmpty(),
                encodeRecords(r.findings.map { listOf(it.label, it.feedback, it.attention.toString()) }),
                encodeRecords(r.representativePose.map { (joint, point) ->
                    listOf(joint.name, point.x.toString(), point.y.toString(), point.confidence.toString())
                }))
        }
    }
    savedActivities.forEach{a->
        rows+=listOf("activity",a.id,a.type,a.duration.toString(),a.metric?.toString().orEmpty(),a.notes,a.timestamp.toString(),a.rewardXp.toString())
        if(a.routePoints.isNotEmpty()){
            rows+=listOf("activityRoute",a.id)+a.routePoints.flatMap{pt->listOf(pt.lat.toString(),pt.lon.toString())}
            if(a.routePoints.any{it.eleM!=null || it.timeMs>0L}){
                rows+=listOf("activityRouteMeta",a.id)+a.routePoints.flatMap{pt->listOf(pt.eleM?.toString().orEmpty(),pt.timeMs.toString())}
            }
        }
        activityHikeMeta[a.id]?.let { m ->
            rows += listOf(
                "hikeMeta",
                a.id,
                m.elevationGainM.toString(),
                m.elevationLossM.toString(),
                m.minAltitudeM?.toString().orEmpty(),
                m.maxAltitudeM?.toString().orEmpty(),
                m.avgGradientPct.toString(),
                m.maxGradientPct.toString(),
                m.verticalAscentMph.toString(),
                m.altitudeSource.name,
                m.elevationQuality.name
            )
        }
    }
    workoutPhotoMap.forEach { (wId, labels) ->
        val clean = labels.filter { it.isNotBlank() }.distinct()
        if (wId.isNotBlank() && clean.isNotEmpty()) {
            rows += listOf("workoutPhotos", wId) + clean
        }
    }
    rows+=listOf("active",workoutName,sessionSetCount.toString(),sessionReps.orEmpty(),sessionSeconds.toString(),workoutNotes,workoutSaved.toString(),sessionPaused.toString())
    rows+=listOf("activeExercises")+workoutExercises
    sets.forEach{(name,sets)->sets.forEach{s->rows+=listOf("set",name,s.kg,s.reps,s.done.toString(),s.kind.name,s.rpe)}}
    rows+=listOf("timers",workoutActive.toString(),activityActive.toString(),activityType,activitySeconds.toString(),activityMetric,activityNotes,activitySaved.toString(),activeRestSeconds.toString(),restStarted.toString(),restRemaining.toString(),restPaused.toString(),restDuration.toString(),restEndsAt.toString(),activityUsesGps.toString())
    setupWeekAssignments.forEach { (wd, title) -> rows += listOf("setupWeek", wd.toString(), title) }
    rows += listOf("achievementPrefs", heavyLifterTargetKg.toString(), earlyBirdStartHour.toString(), earlyBirdEndHour.toString(), nightWarriorStartHour.toString(), nightWarriorEndHour.toString())
    unlockedAchievements.values.forEach { u ->
        rows += listOf("achUnlock", u.achievementId, u.unlockedAtMs.toString(), u.xpAwarded.toString(), u.sourceId)
    }
    achievementHistory.take(100).forEach { h ->
        rows += listOf("achHistory", h.achievementId, h.title, h.rarity.name, h.xpAwarded.toString(), h.unlockedAtMs.toString())
    }
    coachRestChange?.let { (previous, current) -> rows += listOf("coachRestChange", previous.toString(), current.toString()) }
    rows += listOf("coachPrefs", coachModelId, coachUseLocalGguf.toString(), coachCustomGgufPath)
    coachMessages.takeLast(60).forEach{m->
        rows+=listOf("coachMsg",m.id,m.fromUser.toString(),m.text,m.tag,m.actionLabel,m.actionRoute?.name.orEmpty(),m.actionArg)
    }
    if(activeCoachThreadId.isNotBlank()){
        rows+=listOf("coachActiveThread",activeCoachThreadId)
    }
    if(coachMemoryFacts.isNotEmpty()){
        rows+=listOf("coachMemory")+coachMemoryFacts.take(12)
    }
    coachMemoryEntries.take(16).forEach{e->
        rows+=listOf("coachMemoryV2",e.id,e.category.name,e.key,e.text,e.updatedAtMs.toString())
    }
    soreMuscleTimestamps.forEach{(muscle,ts)->
        rows+=listOf("coachSore",muscle,ts.toString())
    }
    if(reportedFatigueAtMs>0L){
        rows+=listOf("coachFatigue",reportedFatigueAtMs.toString())
    }
    coachRecommendedLoadsKg.forEach{(exName,kgVal)->
        rows+=listOf("coachRecLoad",exName,kgVal.toString())
    }
    foodLogs.takeLast(120).forEach{f->
        rows+=listOf("foodLog",f.meal,f.foodName,f.calories.toString(),f.proteinG.toString(),f.carbsG.toString(),f.fatG.toString(),f.day)
    }
    coachThreads.take(30).forEach{t->
        rows+=listOf("coachThread",t.id,t.title,t.updatedAtMs.toString())
        t.messages.takeLast(60).forEach{m->
            rows+=listOf("coachThreadMsg",t.id,m.id,m.fromUser.toString(),m.text,m.tag,m.actionLabel,m.actionRoute?.name.orEmpty(),m.actionArg)
        }
    }
    return encodeRecords(rows)
}
internal fun PrototypeState.restoreText(text:String):Boolean {
    val records=runCatching{decodeRecords(text)}.getOrNull()?:return false
    // Validate into a separate state so corrupt data cannot partially replace UI state.
    val restored=runCatching{PrototypeState(demo=demo).apply {
        sessions.clear();routines.clear();savedWorkouts.clear();savedActivities.clear();sets.clear();owned.clear();savedOutfits.clear();bodyEntries.clear();bodyLogs.clear();coachMessages.clear();coachThreads.clear();coachMemoryEntries.clear();coachMemoryFacts.clear();soreMuscleTimestamps.clear();reportedFatigueAtMs=0L;coachRecommendedLoadsKg.clear();foodLogs.clear();activeCoachThreadId="";setupWeekAssignments.clear();unlockedAchievements.clear();achievementHistory.clear();recentAchievementUnlocks.clear();activityHikeMeta.clear();workoutPhotoMap.clear();pendingWorkoutPhotoLabels.clear();flexSavedPresets.clear()
        var sawExerciseAthlete=false
        var knownExerciseAthlete:ExerciseAthleteVariant?=null
        exerciseAthleteCustom=false
        records.forEach{r->when(r.firstOrNull()) {
            "calisthenicsGear" -> { calisthenicsGear.clear(); calisthenicsGear.addAll(r.drop(1).filter { it in setOf("Pull-up bar","Low bar","Dip bars","Sliders") }) }
            "profile"->{require(r.size==16);name=r[1];age=r[2];height=r[3];weight=r[4];gender=r[5];units=r[6];experience=r[7];trainingMode=TrainingMode.valueOf(r[8]);homeGear=r[9];theme=r[10];onboarding=r[11].toBooleanStrict();level=r[12].toInt().coerceAtLeast(1);xp=r[13].toInt().coerceAtLeast(0);coins=r[14].toInt().coerceAtLeast(0);tokens=r[15].toInt().coerceAtLeast(0)}
            "companionStats"->{require(r.size==5);companionStats=CompanionStats(r[1].toInt(),r[2].toInt(),r[3].toInt(),r[4].toInt())}
            "folkloreGame"->{
                gameBestSeconds=(r.getOrNull(1)?.toIntOrNull()?:0).coerceAtLeast(0)
                gameRuns=(r.getOrNull(2)?.toIntOrNull()?:0).coerceAtLeast(0)
                gameBosses=(r.getOrNull(3)?.toIntOrNull()?:0).coerceAtLeast(0)
                gameStarter=r.getOrNull(4)?.ifBlank{"Asin"}?:"Asin"
                gameMightRank=(r.getOrNull(5)?.toIntOrNull()?:0).coerceIn(0,5)
                gameSpeedRank=(r.getOrNull(6)?.toIntOrNull()?:0).coerceIn(0,5)
                gameHpRank=(r.getOrNull(7)?.toIntOrNull()?:0).coerceIn(0,5)
                gameMagnetRank=(r.getOrNull(8)?.toIntOrNull()?:0).coerceIn(0,5)
                gameLuckRank=(r.getOrNull(9)?.toIntOrNull()?:0).coerceIn(0,5)
                gameRevivalRank=(r.getOrNull(10)?.toIntOrNull()?:0).coerceIn(0,1)
                gameBestLevel=(r.getOrNull(11)?.toIntOrNull()?:0).coerceAtLeast(0)
                gameMusicVol=(r.getOrNull(12)?.toFloatOrNull()?.takeIf{it.isFinite()}?:0.75f).coerceIn(0f,1f)
                gameSfxVol=(r.getOrNull(13)?.toFloatOrNull()?.takeIf{it.isFinite()}?:0.85f).coerceIn(0f,1f)
            }
            "folklorePrefs"->{
                gameMasterVol=(r.getOrNull(1)?.toFloatOrNull()?.takeIf{it.isFinite()}?:1.0f).coerceIn(0f,1f)
                gameVoiceVol=(r.getOrNull(2)?.toFloatOrNull()?.takeIf{it.isFinite()}?:0.90f).coerceIn(0f,1f)
                gameMuted=r.getOrNull(3)?.toBooleanStrictOrNull()?:false
                gameGraphicsQuality=(r.getOrNull(4)?.toIntOrNull()?:2).coerceIn(0,2)
                gameVfxQuality=(r.getOrNull(5)?.toIntOrNull()?:2).coerceIn(0,2)
                gameScreenShake=r.getOrNull(6)?.toBooleanStrictOrNull()?:true
                gameDamageNumbers=r.getOrNull(7)?.toBooleanStrictOrNull()?:true
                gamePerformanceMode=r.getOrNull(8)?.toBooleanStrictOrNull()?:false
                gameAutoPause=r.getOrNull(9)?.toBooleanStrictOrNull()?:true
                gameDamageIndicators=r.getOrNull(10)?.toBooleanStrictOrNull()?:true
                gameFloatingDamage=r.getOrNull(11)?.toBooleanStrictOrNull()?:true
                gameAimAssist=r.getOrNull(12)?.toBooleanStrictOrNull()?:true
                gameTouchSensitivity=(r.getOrNull(13)?.toFloatOrNull()?.takeIf{it.isFinite()}?:1.0f).coerceIn(0.6f,1.6f)
                gameControlLayout=(r.getOrNull(14)?.toIntOrNull()?:0).coerceIn(0,1)
                gameButtonSize=(r.getOrNull(15)?.toIntOrNull()?:1).coerceIn(0,2)
                gameVibration=r.getOrNull(16)?.toBooleanStrictOrNull()?:true
                gameHighReadability=r.getOrNull(17)?.toBooleanStrictOrNull()?:false
                gameColorMode=(r.getOrNull(18)?.toIntOrNull()?:0).coerceIn(0,3)
            }
            "folkloreMetaV2","folkloreCareer","folkloreModeBest","folkloreRealms","folkloreDiscovered","folkloreKill","folkloreBossKill","folkloreSkins","folkloreEquipSkin","folkloreRewards","folkloreAch"->{
                folkloreMeta.applyStorageRow(r)
            }
            "weeklyTargets"->{weeklyTargets=WeeklyTargets(r[1].toInt(),r[2].toInt(),r[3].toDouble());require(weeklyTargets.valid())}
            "plan"->{val p=PlannedSession(r[1],r[2],PlanKind.valueOf(r[3]),r[4],r[5],r[6].toBooleanStrict(),r[7],r.getOrNull(8)?.takeIf{it.isNotBlank()});require(validDay(p.day)&&p.title.isNotBlank());require(p.reminderTime==null||(p.kind!=PlanKind.Rest&&validTime(p.reminderTime)));plans+=p}
            "reminder"->{val reminder=ReminderRule(r[1],r[2],r[3].split(",").map{it.toInt()}.toSet(),r[4].toInt(),r[5].toInt(),r[6].toBooleanStrict());require(reminder.valid());reminders+=reminder}
            "preparation"->{activeWorkoutPlanId=r[1];activeActivityPlanId=r[2];preparationExercises.addAll(r.drop(3))}
            "repeatWorkout"->repeatWorkoutId=r[1]
            "appearance"->appearance=CharacterAppearance.fromKeys(r.drop(1))
            "exerciseAthlete"->{require(r.size==2);sawExerciseAthlete=true;knownExerciseAthlete=ExerciseAthleteVariant.entries.firstOrNull{it.name==r[1]}}
            "exerciseAthleteCustom"->{require(r.size==2);exerciseAthleteCustom=r[1].toBooleanStrict()}
            "gym"->{
                val savedGym=r.drop(1).filter{it in AllGymEquipment}.toSet()
                val addedGym=setOf("Hip abduction machine","Hip adduction machine","Ankle strap","Seated row machine","Hyperextension bench","Ab wheel","Kettlebell","Jump rope")
                val legacyFullGym=AllGymEquipment-addedGym
                gymGear.clear()
                gymGear.addAll(if(savedGym==legacyFullGym) AllGymEquipment else savedGym)
            }
            "favorites"->{favorites.clear();favorites.addAll(r.drop(1))}
            "goals"->{goals.clear();goals.addAll(r.drop(1))}
            "equipment"->{equipment.clear();equipment.addAll(r.drop(1))}
            "body"->{bodyEntries.clear();bodyEntries.addAll(r.drop(1))}
            "bodyLogV2"->{
                if(r.size>=11){
                    bodyLogs += BodyMeasurementEntry(
                        id = r[1].ifBlank { kotlin.random.Random.nextLong().toString(16) },
                        timestampMs = r[2].toLongOrNull() ?: 0L,
                        weightKg = r[3].toDoubleOrNull()?.takeIf { it.isFinite() },
                        heightCm = r[4].toDoubleOrNull()?.takeIf { it.isFinite() },
                        waistCm = r[5].toDoubleOrNull()?.takeIf { it.isFinite() },
                        chestCm = r[6].toDoubleOrNull()?.takeIf { it.isFinite() },
                        armsCm = r[7].toDoubleOrNull()?.takeIf { it.isFinite() },
                        thighsCm = r[8].toDoubleOrNull()?.takeIf { it.isFinite() },
                        hipsCm = r[9].toDoubleOrNull()?.takeIf { it.isFinite() },
                        summaryText = r[10]
                    )
                }
            }
            "prefs"->{reducedMotion=r[1].toBooleanStrict();showCharacter=r[2].toBooleanStrict();sound=r[3].toBooleanStrict();haptics=r[4].toBooleanStrict();restSeconds=r[5].toInt().coerceIn(0,600)}
            "flexAppTheme"->{
                flexAccent=FlexAccentPalette.fromId(r.getOrNull(1).orEmpty()).id
                flexSurface=FlexSurfaceFinish.fromId(r.getOrNull(2).orEmpty()).id
                flexTitleFont=FlexTitleFont.fromId(r.getOrNull(3).orEmpty()).id
                flexFrameStyle=FlexFrameStyle.fromId(r.getOrNull(4).orEmpty()).id
                flexDotoHeaders=r.getOrNull(5)?.toBooleanStrictOrNull()?:true
                flexAnatomyFinish=FlexAnatomyFinish.fromId(r.getOrNull(6).orEmpty()).id
                flexAnatomyFibers=r.getOrNull(7)?.toBooleanStrictOrNull()?:true
                flexAnatomyBuild=FlexAnatomyBuild.fromId(r.getOrNull(8).orEmpty()).id
            }
            "flexCardPrefs"->{
                shareTemplate=r.getOrNull(1)?.takeIf{it.isNotBlank()}?:shareTemplate
                shareLayout=r.getOrNull(2)?.takeIf{it.isNotBlank()}?:shareLayout
                shareAccent=r.getOrNull(3)?.takeIf{it.isNotBlank()}?:"App"
                shareFont=FlexTitleFont.fromId(r.getOrNull(4).orEmpty()).id
                shareFrame=r.getOrNull(5)?.takeIf{it.isNotBlank()}?:"Editorial"
                shareCardSurface=r.getOrNull(6)?.takeIf{it.isNotBlank()}?:"Obsidian"
                shareBodyMapSide=r.getOrNull(7)?.takeIf{it.isNotBlank()}?:"Auto"
                shareShowIdentity=r.getOrNull(8)?.toBooleanStrictOrNull()?:true
                shareShowDate=r.getOrNull(9)?.toBooleanStrictOrNull()?:true
                shareShowBreakdown=r.getOrNull(10)?.toBooleanStrictOrNull()?:true
                shareShowDayCount=r.getOrNull(11)?.toBooleanStrictOrNull()?:false
                shareShowRankBadge=r.getOrNull(12)?.toBooleanStrictOrNull()?:false
                shareBrand=r.getOrNull(13)?.toBooleanStrictOrNull()?:true
                shareXp=r.getOrNull(14)?.toBooleanStrictOrNull()?:false
                shareCalories=r.getOrNull(15)?.toBooleanStrictOrNull()?:true
                shareWhite=r.getOrNull(16)?.toBooleanStrictOrNull()?:true
                shareCustomHeadline=r.getOrNull(17).orEmpty()
                shareCustomCaption=r.getOrNull(18).orEmpty()
                shareAnatomyStyle=r.getOrNull(19)?.takeIf{it.isNotBlank()}?:"App"
                shareAnatomyBuild=r.getOrNull(20)?.takeIf{it.isNotBlank()}?:"App"
                shareAnatomyFibers=r.getOrNull(21)?.toBooleanStrictOrNull()?:true
                shareAnatomyScale=FlexAnatomyScale.fromId(r.getOrNull(22).orEmpty()).id
                shareScrim=(r.getOrNull(23)?.toFloatOrNull()?.takeIf{it.isFinite()}?:0.25f).coerceIn(0f,0.9f)
                shareAnatomyCustomMuscles=r.getOrNull(24)?.toBooleanStrictOrNull()?:false
                shareCustomPrimaryMuscles.clear()
                shareCustomPrimaryMuscles.addAll(r.getOrNull(25).orEmpty().split("|").mapNotNull{n->FlexMuscleRegion.entries.firstOrNull{it.name==n}})
                shareCustomSecondaryMuscles.clear()
                shareCustomSecondaryMuscles.addAll(r.getOrNull(26).orEmpty().split("|").mapNotNull{n->FlexMuscleRegion.entries.firstOrNull{it.name==n}})
                shareOverlayAnchor=r.getOrNull(27)?.takeIf{it in setOf("Left","Right","Bottom","Off")}?:"Left"
                sharePhotoFlipped=r.getOrNull(28)?.toBooleanStrictOrNull()?:false
            }
            "flexPreset"->{
                if(r.size>=10){
                    val pid=r[1].ifBlank{"user_${flexSavedPresets.size}"}
                    if(flexSavedPresets.none{it.id==pid}){
                        flexSavedPresets+=FlexStudioPreset(
                            id=pid,
                            name=r[2].ifBlank{"Custom Preset"},
                            template=r[3].ifBlank{"Editorial"},
                            layout=r[4].ifBlank{"Stacked"},
                            accent=r[5].ifBlank{"App"},
                            font=FlexTitleFont.fromId(r[6]).id,
                            frame=r[7].ifBlank{"Editorial"},
                            surface=r[8].ifBlank{"Obsidian"},
                            bodyMapSide=r[9].ifBlank{"Auto"},
                            showIdentity=r.getOrNull(10)?.toBooleanStrictOrNull()?:true,
                            showDate=r.getOrNull(11)?.toBooleanStrictOrNull()?:true,
                            showBreakdown=r.getOrNull(12)?.toBooleanStrictOrNull()?:true,
                            showDayCount=r.getOrNull(13)?.toBooleanStrictOrNull()?:false,
                            showRankBadge=r.getOrNull(14)?.toBooleanStrictOrNull()?:false,
                            builtIn=false,
                            anatomyStyle=r.getOrNull(15)?.takeIf{it.isNotBlank()}?:"App",
                            anatomyScale=FlexAnatomyScale.fromId(r.getOrNull(16).orEmpty()).id
                        )
                    }
                }
            }
            "trackingPrefs"->{showPrevious=r[1].toBooleanStrict();countdown=r[2].toBooleanStrict();autoStartRest=r.getOrNull(3)?.toBooleanStrictOrNull()?:true;prefillPrevious=r.getOrNull(4)?.toBooleanStrictOrNull()?:false;weightUnit=normalizeWeightUnit(r.getOrNull(5)?:"lb")}
            "stepPrefs"->{
                dailyStepGoal=r.getOrNull(1)?.toIntOrNull()?.coerceIn(1000,50000)?:8000
                manualStepsDay=r.getOrNull(2)?.ifBlank{localDay()}?:localDay()
                manualStepsToday=r.getOrNull(3)?.toIntOrNull()?.coerceIn(0,100_000)?:0
            }
            "extraPrefs"->{
                separateWarmups=r.getOrNull(1)?.toBooleanStrictOrNull()?:true
                hideRouteEnds=r.getOrNull(2)?.toBooleanStrictOrNull()?:true
                photoPrivate=r.getOrNull(3)?.toBooleanStrictOrNull()?:true
                onlineMapTiles=r.getOrNull(4)?.toBooleanStrictOrNull()?:false
                permissionsPrompted=r.getOrNull(5)?.toBooleanStrictOrNull()?:false
            }
            "photos"->{photos.clear();photos.addAll(r.drop(1).filter{it.isNotBlank()}.distinct())}
            "experiencePrefs"->{require(r.size==4);guidedView=r[1].toBooleanStrict();preferredMinutes=r[2].toInt();require(preferredMinutes in 1..180);setupCompleted=r[3].toBooleanStrict()}
            "onboardingPrefs"->{
                targetWeight=r.getOrNull(1).orEmpty()
                activityLevel=r.getOrNull(2)?.ifBlank{"Moderately active"}?:"Moderately active"
                characterName=r.getOrNull(3).orEmpty()
                onboardingStep=r.getOrNull(4).orEmpty()
                workoutTypes.clear();workoutTypes.addAll(r.getOrNull(5).orEmpty().split("|").filter{it.isNotBlank()})
                restDays.clear();restDays.addAll(r.getOrNull(6).orEmpty().split(",").mapNotNull{it.toIntOrNull()}.filter{it in 1..7}.distinct())
                language=r.getOrNull(7)?.ifBlank{"English"}?:"English"
                milestoneAlerts=r.getOrNull(8)?.toBooleanStrictOrNull()?:true
                recapAlerts=r.getOrNull(9)?.toBooleanStrictOrNull()?:true
                autoPause=r.getOrNull(10)?.toBooleanStrictOrNull()?:true
            }
            "owned"->owned.addAll(r.drop(1).distinct())
            "wishlist"->{savingFor=r[1];wishlist.addAll(r.drop(2).distinct())}
            "purchase"->{val price=r[2].toInt();require(price>=0);purchases+=CosmeticPurchase(r[1],price,r[3].toLong())}
            "coinBonus"->{val value=r[3].toInt();require(value>0&&coinBonuses.none{it.id==r[1]});coinBonuses+=CoinBonus(r[1],r[2],value,r[4],r[5].toLong())}
            "outfit"->savedOutfits+=CharacterAppearance.fromKeys(r.drop(1))
            "session"->sessions+=Session(r[1],r[2],r[3],r[4],r[5],r.getOrNull(6)?:kotlin.random.Random.nextLong().toString(16),r.getOrNull(7)?.toBooleanStrict()?:false)
            "routine"->routines+=Routine(r[1],r[2],r[3].toInt(),r.drop(8),r[4],r[5].toInt().coerceIn(1,20),r[6].toInt().coerceIn(1,100),r[7].toInt().coerceIn(0,600))
            "routineMeta"->{val i=r[1].toInt();routines[i]=routines[i].copy(template=r[2].toBooleanStrict())}
            "routineTarget" -> {
                val index = r[1].toInt()
                val routine = routines[index]
                if (r[2] in routine.exercises) {
                    routines[index] = routine.copy(exerciseTargets = routine.exerciseTargets + (r[2] to r[3].toInt().coerceIn(1,3600)))
                }
            }
            "routineSetCount" -> {
                val index = r[1].toInt()
                val routine = routines[index]
                if (r[2] in routine.exercises) {
                    routines[index] = routine.copy(exerciseSetCounts = routine.exerciseSetCounts + (r[2] to r[3].toInt().coerceIn(1,20)))
                }
            }
            "routineRest" -> {
                val index = r[1].toInt()
                val routine = routines[index]
                if (r[2] in routine.exercises) {
                    routines[index] = routine.copy(exerciseRest = routine.exerciseRest + (r[2] to r[3].toInt().coerceIn(0,600)))
                }
            }
            "coachRestChange" -> coachRestChange = r[1].toInt().coerceIn(0,600) to r[2].toInt().coerceIn(0,600)
            "custom"->{
                val customTrack = r.getOrNull(7)?.takeIf { it.isNotBlank() }?.let { runCatching { SetTracking.valueOf(it) }.getOrNull() }
                val saved=Exercise(r[1],r[2],r[3],r[4],r[5],r[6],custom=true,customTracking=customTrack)
                val index=exercises.indexOfFirst{it.name==saved.name}
                if(index<0)exercises+=saved else exercises[index]=saved
            }
            "saved"->{require(r[1].toInt()==savedWorkouts.size);savedWorkouts+=SavedWorkout(r[2],r[3].toInt(),r[4],emptyMap(),r.getOrNull(5)?:kotlin.random.Random.nextLong().toString(16),r.getOrNull(6)?.toLong()?:0,r.getOrNull(7)?.toDouble()?:0.0,r.getOrNull(8)?.toInt()?:0)}
            "formReport" -> {
                val i = r[1].toInt()
                val w = savedWorkouts[i]
                val report = FormReport(r[2], r[3].toInt(), r[4].toFloat().coerceIn(0f,1f), r[5].toIntOrNull(),
                    r[6].toInt(), decodeRecords(r[9]).map { FormFinding(it[0],it[1],it[2].toBooleanStrict()) },
                    r[7].ifBlank { null }, r[8].takeIf { it.matches(Regex("[a-f0-9-]{36}")) },
                    r.getOrNull(10)?.let { encoded -> decodeRecords(encoded).associate { p ->
                        Joint.valueOf(p[0]) to PosePoint(p[1].toFloat(), p[2].toFloat(), p[3].toFloat())
                    } }.orEmpty())
                savedWorkouts[i] = w.copy(formReports = w.formReports + report)
            }
            "loggedExercise"->{val i=r[1].toInt();val w=savedWorkouts[i];savedWorkouts[i]=w.copy(sets=w.sets+(r[2] to emptyList()))}
            "logged"->{val i=r[1].toInt();val w=savedWorkouts[i];savedWorkouts[i]=w.copy(sets=w.sets+(r[2] to (w.sets[r[2]].orEmpty()+SetRow(r[3],r[4],r[5].toBooleanStrict(),r.getOrNull(6)?.let(SetKind::valueOf)?:SetKind.Working,r.getOrNull(7)?.toIntOrNull()?.takeIf{it>=0},r.getOrNull(8).orEmpty()))))}
            "activity"->{require(r[2] in ActivityTypes);val duration=r[3].toInt();require(duration in 1..604800);val metric=r[4].ifBlank{null}?.toDouble();require(metric==null||(metric.isFinite()&&metric>=0));savedActivities+=SavedActivity(r[1],r[2],duration,metric,r[5],r[6].toLong(),r[7].toInt())}
            "activityRoute"->{
                val actId=r.getOrNull(1).orEmpty()
                val coords=r.drop(2).chunked(2).mapNotNull{pair->
                    val lat=pair.getOrNull(0)?.toDoubleOrNull();val lon=pair.getOrNull(1)?.toDoubleOrNull()
                    if(lat!=null&&lon!=null&&lat.isFinite()&&lon.isFinite()) ShareRoutePoint(lat,lon) else null
                }
                if(actId.isNotBlank()&&coords.isNotEmpty()){
                    val idx=savedActivities.indexOfFirst{it.id==actId}
                    if(idx>=0) savedActivities[idx]=savedActivities[idx].copy(routePoints=coords)
                }
            }
            "activityRouteMeta"->{
                val actId=r.getOrNull(1).orEmpty()
                val idx=savedActivities.indexOfFirst{it.id==actId}
                if(idx>=0){
                    val metaPairs=r.drop(2).chunked(2)
                    val cur=savedActivities[idx].routePoints
                    val merged=cur.mapIndexed{ptIdx,pt->
                        val m=metaPairs.getOrNull(ptIdx)
                        val ele=m?.getOrNull(0)?.toDoubleOrNull()?.takeIf{it.isFinite()}
                        val tMs=m?.getOrNull(1)?.toLongOrNull()?.coerceAtLeast(0L)?:0L
                        pt.copy(eleM=ele,timeMs=tMs)
                    }
                    savedActivities[idx]=savedActivities[idx].copy(routePoints=merged)
                }
            }
            "hikeMeta"->{
                val actId=r.getOrNull(1).orEmpty()
                if(actId.isNotBlank()){
                    val gain=r.getOrNull(2)?.toDoubleOrNull()?.takeIf{it.isFinite() && it>=0.0}?:0.0
                    val loss=r.getOrNull(3)?.toDoubleOrNull()?.takeIf{it.isFinite() && it>=0.0}?:0.0
                    val minE=r.getOrNull(4)?.toDoubleOrNull()?.takeIf{it.isFinite()}
                    val maxE=r.getOrNull(5)?.toDoubleOrNull()?.takeIf{it.isFinite()}
                    val avgG=r.getOrNull(6)?.toDoubleOrNull()?.takeIf{it.isFinite()}?:0.0
                    val maxG=r.getOrNull(7)?.toDoubleOrNull()?.takeIf{it.isFinite()}?:0.0
                    val vert=r.getOrNull(8)?.toDoubleOrNull()?.takeIf{it.isFinite()}?:0.0
                    val src=r.getOrNull(9)?.let{runCatching{AltitudeSource.valueOf(it)}.getOrNull()}?:AltitudeSource.Unavailable
                    val qual=r.getOrNull(10)?.let{runCatching{ElevationQuality.valueOf(it)}.getOrNull()}?:ElevationQuality.Unavailable
                    activityHikeMeta[actId]=HikeTelemetryMeta(gain,loss,minE,maxE,avgG,maxG,vert,src,qual)
                }
            }
            "workoutPhotos"->{
                val wId=r.getOrNull(1).orEmpty()
                val labels=r.drop(2).filter{it.isNotBlank()}.distinct()
                if(wId.isNotBlank()&&labels.isNotEmpty()) workoutPhotoMap[wId]=labels
            }
            "active"->{workoutName=r[1];sessionSetCount=r[2].toInt().coerceIn(1,20);sessionReps=r[3].ifBlank{null};sessionSeconds=r[4].toInt().coerceAtLeast(0);workoutNotes=r[5];workoutSaved=r[6].toBooleanStrict();sessionPaused=true}
            "activeExercises"->{workoutExercises.clear();workoutExercises.addAll(r.drop(1))}
            "set"->sets[r[1]]=sets[r[1]].orEmpty()+SetRow(r[2],r[3],r[4].toBooleanStrict(),r.getOrNull(5)?.let(SetKind::valueOf)?:SetKind.Working,rpe=r.getOrNull(6).orEmpty())
            "timers"->{workoutActive=r[1].toBooleanStrict();activityActive=r[2].toBooleanStrict();activityType=r[3];activitySeconds=r[4].toInt().coerceAtLeast(0);activityMetric=r[5];activityNotes=r[6];activitySaved=r[7].toBooleanStrict();activeRestSeconds=r[8].toInt().coerceIn(0,600);restStarted=r[9].toBooleanStrict();restRemaining=r[10].toInt().coerceIn(0,3600);restPaused=r.getOrNull(11)?.toBooleanStrictOrNull()?:true;restDuration=r.getOrNull(12)?.toIntOrNull()?.coerceAtLeast(restRemaining)?:restRemaining;restEndsAt=r.getOrNull(13)?.toLongOrNull()?.coerceAtLeast(0L)?:0L;activityUsesGps=r.getOrNull(14)?.toBooleanStrictOrNull()?:true}
            "setupWeek"->{
                val wd=r.getOrNull(1)?.toIntOrNull()
                val title=r.getOrNull(2).orEmpty()
                if(wd!=null && wd in 1..7 && title.isNotBlank()) setupWeekAssignments[wd]=title
            }
            "achievementPrefs"->{
                heavyLifterTargetKg=r.getOrNull(1)?.toDoubleOrNull()?.takeIf{it.isFinite()}?.coerceIn(40.0,400.0)?:100.0
                earlyBirdStartHour=r.getOrNull(2)?.toIntOrNull()?.coerceIn(0,11)?:5
                earlyBirdEndHour=r.getOrNull(3)?.toIntOrNull()?.coerceIn(earlyBirdStartHour+1,13)?:10
                nightWarriorStartHour=r.getOrNull(4)?.toIntOrNull()?.coerceIn(16,23)?:19
                nightWarriorEndHour=r.getOrNull(5)?.toIntOrNull()?.coerceIn(nightWarriorStartHour,23)?:23
            }
            "achUnlock"->{
                val id=r.getOrNull(1).orEmpty()
                val ts=r.getOrNull(2)?.toLongOrNull()?:0L
                val xpVal=r.getOrNull(3)?.toIntOrNull()?.coerceAtLeast(0)?:0
                val src=r.getOrNull(4).orEmpty()
                if(id.isNotBlank() && findAchievement(id)!=null){
                    unlockedAchievements[id]=AchievementUnlock(id,ts,xpVal,src)
                }
            }
            "achHistory"->{
                val id=r.getOrNull(1).orEmpty()
                val title=r.getOrNull(2).orEmpty()
                val rarity=r.getOrNull(3)?.let{runCatching{AchievementRarity.valueOf(it)}.getOrNull()}?:AchievementRarity.Common
                val xpVal=r.getOrNull(4)?.toIntOrNull()?.coerceAtLeast(0)?:0
                val ts=r.getOrNull(5)?.toLongOrNull()?:0L
                if(id.isNotBlank() && title.isNotBlank()){
                    achievementHistory+=AchievementHistoryEntry(id,title,rarity,xpVal,ts)
                }
            }
            "coachPrefs" -> {
                r.getOrNull(1)?.takeIf { it.isNotBlank() }?.let { coachModelId = it }
                r.getOrNull(2)?.toBooleanStrictOrNull()?.let { coachUseLocalGguf = it }
                r.getOrNull(3)?.let { coachCustomGgufPath = it }
            }
            "coachMsg"->{
                val route = r.getOrNull(6)?.takeIf{it.isNotBlank()}?.let{name->Route.entries.find{it.name==name}}
                coachMessages+=CoachChatMessage(
                    id=r[1],
                    fromUser=r[2].toBooleanStrict(),
                    text=r[3],
                    tag=r.getOrNull(4).orEmpty(),
                    actionLabel=r.getOrNull(5).orEmpty(),
                    actionRoute=route,
                    actionArg=r.getOrNull(7).orEmpty()
                )
            }
            "coachActiveThread"->{
                activeCoachThreadId=r.getOrNull(1).orEmpty()
            }
            "coachMemory"->{
                r.drop(1).filter{it.isNotBlank()}.forEach{
                    if(coachMemoryFacts.none{existing->existing.equals(it,ignoreCase=true)}) coachMemoryFacts.add(it)
                }
            }
            "coachMemoryV2"->{
                if(r.size>=6){
                    val cat = runCatching { MemoryCategory.valueOf(r[2]) }.getOrNull() ?: MemoryCategory.PREFERENCES
                    coachMemoryEntries += CoachMemoryEntry(
                        id = r[1],
                        category = cat,
                        key = r[3],
                        text = r[4],
                        updatedAtMs = r[5].toLongOrNull() ?: 0L
                    )
                }
            }
            "coachSore"->{
                val muscle = r.getOrNull(1).orEmpty()
                val ts = r.getOrNull(2)?.toLongOrNull()
                if(muscle.isNotBlank() && ts != null && ts > 0L) soreMuscleTimestamps[muscle] = ts
            }
            "coachFatigue"->{
                reportedFatigueAtMs = r.getOrNull(1)?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            }
            "coachRecLoad"->{
                val exName = r.getOrNull(1).orEmpty()
                val kgVal = r.getOrNull(2)?.toDoubleOrNull()?.takeIf{it.isFinite() && it >= 0.0 && it <= 10000.0}
                if(exName.isNotBlank() && kgVal != null) coachRecommendedLoadsKg[exName] = kgVal
            }
            "foodLog"->{
                if(r.size>=8){
                    foodLogs+=FoodLogEntry(
                        meal=r[1],
                        foodName=r[2],
                        calories=r[3].toIntOrNull()?:0,
                        proteinG=r[4].toDoubleOrNull()?:0.0,
                        carbsG=r[5].toDoubleOrNull()?:0.0,
                        fatG=r[6].toDoubleOrNull()?:0.0,
                        day=r[7]
                    )
                }
            }
            "coachThread"->{
                if(r.size>=3){
                    coachThreads+=CoachChatThread(
                        id=r[1],
                        title=r[2].ifBlank{"New Chat"},
                        messages=emptyList(),
                        updatedAtMs=r.getOrNull(3)?.toLongOrNull()?:0L
                    )
                }
            }
            "coachThreadMsg"->{
                val tid=r.getOrNull(1).orEmpty()
                val idx=coachThreads.indexOfFirst{it.id==tid}
                if(idx>=0 && r.size>=5){
                    val route=r.getOrNull(7)?.takeIf{it.isNotBlank()}?.let{name->Route.entries.find{it.name==name}}
                    val msg=CoachChatMessage(
                        id=r[2],
                        fromUser=r[3].toBooleanStrict(),
                        text=r[4],
                        tag=r.getOrNull(5).orEmpty(),
                        actionLabel=r.getOrNull(6).orEmpty(),
                        actionRoute=route,
                        actionArg=r.getOrNull(8).orEmpty()
                    )
                    coachThreads[idx]=coachThreads[idx].copy(messages=coachThreads[idx].messages+msg)
                }
            }
        }}
        require(records.count{it.firstOrNull()=="profile"}==1)
        require(companionStats.valid(level))
        if(records.none{it.firstOrNull()=="experiencePrefs"}){guidedView=experience=="Beginner";setupCompleted=!onboarding}
        val savedAthlete = knownExerciseAthlete
        exerciseAthlete=when {
            !sawExerciseAthlete || savedAthlete==null -> defaultExerciseAthleteFor(gender,appearance.type)
            exerciseAthleteCustom -> savedAthlete
            !gender.equals("Female",ignoreCase=true) && appearance.type!=com.example.tamo.character.CharacterType.Female && savedAthlete==ExerciseAthleteVariant.Female -> defaultExerciseAthleteFor(gender,appearance.type)
            else -> savedAthlete
        }
        if(records.none{it.firstOrNull()=="timers"})workoutActive=!workoutSaved&&sets.isNotEmpty()
        if(coachMemoryEntries.isEmpty() && coachMemoryFacts.isNotEmpty()){
            coachMemoryFacts.toList().asReversed().forEach{rememberCoachFact(it)}
        } else if(coachMemoryEntries.isNotEmpty()){
            syncLegacyMemoryFacts()
        }
        savedWorkouts.indices.forEach{i->val w=savedWorkouts[i];if(w.volumeKg==0.0)savedWorkouts[i]=w.copy(volumeKg=workoutVolume(w.sets,exercises))}
        sessions.indices.forEach{i->val s=sessions[i];if(savedWorkouts.none{it.id==s.id}&&savedActivities.none{it.id==s.id}&&(DemoSessions.any{it.title==s.title&&it.kind==s.kind}||s.title.endsWith(" preview")))sessions[i]=s.copy(sample=true)}
        routines.indices.forEach { i ->
            val r = routines[i]
            if (r.focus != "Your custom session" &&
                r.exerciseTargets.isEmpty() &&
                r.exerciseSetCounts.isEmpty() &&
                r.exerciseRest.isEmpty() &&
                LegacyBuiltInRoutineExercises[r.name] == r.exercises
            ) {
                DemoRoutines.firstOrNull { it.name == r.name }?.let { upgraded -> routines[i] = upgraded }
            }
        }
    }}.getOrNull()?:return false
    wishlist.clear();wishlist.addAll(restored.wishlist);purchases.clear();purchases.addAll(restored.purchases);coinBonuses.clear();coinBonuses.addAll(restored.coinBonuses);savingFor=restored.savingFor
    plans.clear();plans.addAll(restored.plans);weeklyTargets=restored.weeklyTargets;reminders.clear();reminders.addAll(restored.reminders)
    preparationExercises.clear();preparationExercises.addAll(restored.preparationExercises);activeWorkoutPlanId=restored.activeWorkoutPlanId;activeActivityPlanId=restored.activeActivityPlanId
    repeatWorkoutId=restored.repeatWorkoutId
    name=restored.name;age=restored.age;height=restored.height;weight=restored.weight;gender=restored.gender;units=restored.units;experience=restored.experience;trainingMode=restored.trainingMode;homeGear=restored.homeGear;theme=restored.theme;onboarding=restored.onboarding
    level=restored.level;xp=restored.xp;coins=restored.coins;tokens=restored.tokens;appearance=restored.appearance;companionStats=restored.companionStats
    gameBestSeconds=restored.gameBestSeconds;gameBestLevel=restored.gameBestLevel;gameRuns=restored.gameRuns;gameBosses=restored.gameBosses;gameStarter=restored.gameStarter;gameMusicVol=restored.gameMusicVol;gameSfxVol=restored.gameSfxVol
    gameMasterVol=restored.gameMasterVol;gameVoiceVol=restored.gameVoiceVol;gameMuted=restored.gameMuted
    gameGraphicsQuality=restored.gameGraphicsQuality;gameVfxQuality=restored.gameVfxQuality;gameScreenShake=restored.gameScreenShake;gameDamageNumbers=restored.gameDamageNumbers;gamePerformanceMode=restored.gamePerformanceMode
    gameAutoPause=restored.gameAutoPause;gameDamageIndicators=restored.gameDamageIndicators;gameFloatingDamage=restored.gameFloatingDamage;gameAimAssist=restored.gameAimAssist
    gameTouchSensitivity=restored.gameTouchSensitivity;gameControlLayout=restored.gameControlLayout;gameButtonSize=restored.gameButtonSize;gameVibration=restored.gameVibration
    gameHighReadability=restored.gameHighReadability;gameColorMode=restored.gameColorMode
    gameMightRank=restored.gameMightRank;gameSpeedRank=restored.gameSpeedRank;gameHpRank=restored.gameHpRank;gameMagnetRank=restored.gameMagnetRank;gameLuckRank=restored.gameLuckRank;gameRevivalRank=restored.gameRevivalRank
    if (restored.gameBosses > 0 && restored.folkloreMeta.bossDefeats.isEmpty()) {
        // Migrate legacy v1 game saves cleanly without losing boss history
        restored.folkloreMeta.bossDefeats[com.example.tamo.game.EnemyType.Bakunawa] = restored.gameBosses
        restored.folkloreMeta.discoveredEnemies += com.example.tamo.game.EnemyType.Bakunawa
        restored.folkloreMeta.discoveredEnemies += com.example.tamo.game.EnemyType.Aswang
    }
    folkloreMeta.copyFrom(restored.folkloreMeta); folkloreMetaVersion++
    exerciseAthlete=restored.exerciseAthlete;exerciseAthleteCustom=restored.exerciseAthleteCustom
    flexAccent=restored.flexAccent;flexSurface=restored.flexSurface;flexTitleFont=restored.flexTitleFont;flexFrameStyle=restored.flexFrameStyle;flexDotoHeaders=restored.flexDotoHeaders
    flexAnatomyFinish=restored.flexAnatomyFinish;flexAnatomyFibers=restored.flexAnatomyFibers;flexAnatomyBuild=restored.flexAnatomyBuild
    shareTemplate=restored.shareTemplate;shareLayout=restored.shareLayout;shareAccent=restored.shareAccent;shareFont=restored.shareFont;shareFrame=restored.shareFrame;shareCardSurface=restored.shareCardSurface;shareBodyMapSide=restored.shareBodyMapSide
    shareAnatomyStyle=restored.shareAnatomyStyle;shareAnatomyBuild=restored.shareAnatomyBuild;shareAnatomyFibers=restored.shareAnatomyFibers;shareAnatomyScale=restored.shareAnatomyScale;shareScrim=restored.shareScrim
    shareAnatomyCustomMuscles=restored.shareAnatomyCustomMuscles
    shareCustomPrimaryMuscles.clear();shareCustomPrimaryMuscles.addAll(restored.shareCustomPrimaryMuscles)
    shareCustomSecondaryMuscles.clear();shareCustomSecondaryMuscles.addAll(restored.shareCustomSecondaryMuscles)
    shareShowIdentity=restored.shareShowIdentity;shareShowDate=restored.shareShowDate;shareShowBreakdown=restored.shareShowBreakdown;shareShowDayCount=restored.shareShowDayCount;shareShowRankBadge=restored.shareShowRankBadge
    shareBrand=restored.shareBrand;shareXp=restored.shareXp;shareCalories=restored.shareCalories;shareWhite=restored.shareWhite;shareCustomHeadline=restored.shareCustomHeadline;shareCustomCaption=restored.shareCustomCaption
    shareOverlayAnchor=restored.shareOverlayAnchor;sharePhotoFlipped=restored.sharePhotoFlipped
    flexSavedPresets.clear();flexSavedPresets.addAll(restored.flexSavedPresets)
    dailyStepGoal=restored.dailyStepGoal;manualStepsDay=restored.manualStepsDay;manualStepsToday=restored.manualStepsToday
    separateWarmups=restored.separateWarmups;hideRouteEnds=restored.hideRouteEnds;photoPrivate=restored.photoPrivate;onlineMapTiles=restored.onlineMapTiles;permissionsPrompted=restored.permissionsPrompted
    photos.clear();photos.addAll(restored.photos)
    activityHikeMeta.clear();activityHikeMeta.putAll(restored.activityHikeMeta)
    workoutPhotoMap.clear();workoutPhotoMap.putAll(restored.workoutPhotoMap)
    pendingWorkoutPhotoLabels.clear()
    reducedMotion=restored.reducedMotion;showCharacter=restored.showCharacter;sound=restored.sound;haptics=restored.haptics;restSeconds=restored.restSeconds
    showPrevious=restored.showPrevious;countdown=restored.countdown;autoStartRest=restored.autoStartRest;prefillPrevious=restored.prefillPrevious;weightUnit=restored.weightUnit
    guidedView=restored.guidedView;preferredMinutes=restored.preferredMinutes;setupCompleted=restored.setupCompleted
    targetWeight=restored.targetWeight;activityLevel=restored.activityLevel;characterName=restored.characterName;onboardingStep=restored.onboardingStep
    language=restored.language;milestoneAlerts=restored.milestoneAlerts;recapAlerts=restored.recapAlerts;autoPause=restored.autoPause
    workoutTypes.clear();workoutTypes.addAll(restored.workoutTypes);restDays.clear();restDays.addAll(restored.restDays)
    bodyEntries.clear();bodyEntries.addAll(restored.bodyEntries)
    bodyLogs.clear();bodyLogs.addAll(restored.bodyLogs)
    gymGear.clear();gymGear.addAll(restored.gymGear);calisthenicsGear.clear();calisthenicsGear.addAll(restored.calisthenicsGear);favorites.clear();favorites.addAll(restored.favorites);goals.clear();goals.addAll(restored.goals);equipment.clear();equipment.addAll(restored.equipment)
    sessions.clear();sessions.addAll(restored.sessions);routines.clear();routines.addAll(restored.routines);exercises.clear();exercises.addAll(restored.exercises);savedWorkouts.clear();savedWorkouts.addAll(restored.savedWorkouts);savedActivities.clear();savedActivities.addAll(restored.savedActivities);owned.clear();owned.addAll(restored.owned);savedOutfits.clear();savedOutfits.addAll(restored.savedOutfits)
    workoutName=restored.workoutName;sessionSetCount=restored.sessionSetCount;sessionReps=restored.sessionReps;sessionSeconds=restored.sessionSeconds;workoutNotes=restored.workoutNotes;workoutSaved=restored.workoutSaved;sessionPaused=true
    workoutExercises.clear();workoutExercises.addAll(restored.workoutExercises);sets.clear();sets.putAll(restored.sets)
    workoutActive=restored.workoutActive;activityActive=restored.activityActive;activityType=restored.activityType;activitySeconds=restored.activitySeconds;activityMetric=restored.activityMetric;activityNotes=restored.activityNotes;activitySaved=restored.activitySaved;activityUsesGps=restored.activityUsesGps;activeRestSeconds=restored.activeRestSeconds;restStarted=restored.restStarted;restRemaining=restored.restRemaining;restPaused=restored.restPaused;restDuration=restored.restDuration;restEndsAt=restored.restEndsAt
    setupWeekAssignments.clear();setupWeekAssignments.putAll(restored.setupWeekAssignments)
    heavyLifterTargetKg=restored.heavyLifterTargetKg;earlyBirdStartHour=restored.earlyBirdStartHour;earlyBirdEndHour=restored.earlyBirdEndHour;nightWarriorStartHour=restored.nightWarriorStartHour;nightWarriorEndHour=restored.nightWarriorEndHour
    unlockedAchievements.clear();unlockedAchievements.putAll(restored.unlockedAchievements)
    achievementHistory.clear();achievementHistory.addAll(restored.achievementHistory)
    recentAchievementUnlocks.clear()
    coachRestChange=restored.coachRestChange
    coachModelId=restored.coachModelId;coachUseLocalGguf=restored.coachUseLocalGguf;coachCustomGgufPath=restored.coachCustomGgufPath
    coachMessages.clear();coachMessages.addAll(restored.coachMessages)
    coachThreads.clear();coachThreads.addAll(restored.coachThreads)
    coachMemoryEntries.clear();coachMemoryEntries.addAll(restored.coachMemoryEntries)
    coachMemoryFacts.clear();coachMemoryFacts.addAll(restored.coachMemoryFacts)
    soreMuscleTimestamps.clear();soreMuscleTimestamps.putAll(restored.soreMuscleTimestamps)
    reportedFatigueAtMs=restored.reportedFatigueAtMs
    coachRecommendedLoadsKg.clear();coachRecommendedLoadsKg.putAll(restored.coachRecommendedLoadsKg)
    foodLogs.clear();foodLogs.addAll(restored.foodLogs)
    activeCoachThreadId=restored.activeCoachThreadId
    if(coachThreads.isEmpty() && coachMessages.isNotEmpty()){
        syncActiveCoachThread()
    }
    appearance=sanitizeOwnedLook(appearance)
    savedOutfits.indices.forEach{i->savedOutfits[i]=sanitizeOwnedLook(savedOutfits[i])}
    restoreClocks()
    return true
}
