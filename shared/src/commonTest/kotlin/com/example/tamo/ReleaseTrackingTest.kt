package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class ReleaseTrackingTest {
    private fun exercise(name:String)=DemoExercises.first{it.name==name}
    @Test fun monotonicClockHandlesBackgroundGapsPauseAndCountdown() {
        var now=1000L;val clock=SessionClock{now};clock.start(3)
        assertEquals(3,clock.countdown);now+=2000;assertEquals(1,clock.countdown);assertEquals(0,clock.seconds)
        clock.pause();now+=60000;assertEquals(0,clock.seconds);clock.resume();now+=11000;assertEquals(10,clock.seconds)
        clock.pause();now+=120000;assertEquals(10,clock.seconds);clock.resume();now+=125000;assertEquals(135,clock.seconds)
        clock.restore(45);now+=60000;assertEquals(45,clock.seconds)
    }
    @Test fun workoutAndRestContinueAcrossNavigationButRespectPause() {
        var now=0L;val s=PrototypeState(false){now};s.startWorkout(DemoRoutines.first());now=90000;s.refreshClocks();assertEquals(90,s.sessionSeconds)
        s.pauseWorkout(true);now+=90000;s.refreshClocks();assertEquals(90,s.sessionSeconds)
        s.pauseWorkout(false);now+=10000;s.refreshClocks();assertEquals(100,s.sessionSeconds)
        s.startRest(60);now+=20000;s.refreshClocks();assertEquals(40,s.restRemaining)
        s.pauseRest(true);now+=100000;s.refreshClocks();assertEquals(40,s.restRemaining)
        s.pauseRest(false);s.adjustRest(15);now+=55000;s.refreshClocks();assertEquals(0,s.restRemaining);assertTrue(s.restPaused)
    }
    @Test fun fifteenActivitiesUseAppropriateMetricsAndNeverInventDistance() {
        assertEquals(15,ActivityDefinitions.size);assertEquals(15,ActivityTypes.distinct().size)
        val s=PrototypeState(false)
        ActivityDefinitions.forEach{d->assertTrue(s.saveActivity(d.name,120,"","Notes",fromTimer=false))}
        assertEquals(15,s.savedActivities.size);assertTrue(s.savedActivities.all{it.metric==null&&it.distanceKm()==null&&it.pace()==null&&it.speedKmh()==null})
        assertEquals(ActivityMetric.Metres,activityDefinition("Swimming").metric)
        assertEquals(ActivityMetric.Floors,activityDefinition("Stair climbing").metric)
        assertEquals(ActivityMetric.Repetitions,activityDefinition("Jump rope").metric)
        assertEquals(ActivityMetric.Time,activityDefinition("Yoga").metric)
    }
    @Test fun paceAndSpeedUseEnteredDistanceAndActualDuration() {
        val run=SavedActivity("","Running",1800,5.0,"",0)
        assertEquals("06:00 / km",run.pace());assertEquals(10.0,run.speedKmh())
        assertEquals("02:00 / 100 m",run.copy(type="Swimming",duration=120,metric=100.0).pace())
        assertEquals("02:00 / 500 m",run.copy(type="Rowing",duration=120,metric=500.0).pace())
        assertNull(run.copy(metric=0.0).pace());assertNull(run.copy(duration=0).speedKmh())
    }
    @Test fun invalidInputsCannotCreateRecordsOrEarnRewards() {
        val s=PrototypeState(false);s.startWorkout(DemoRoutines.first());assertFalse(s.saveWorkout());assertEquals(0,s.xp)
        s.sets["Barbell bench press"]=listOf(SetRow("NaN","10",true),SetRow("40","0",true),SetRow("-1","10",true))
        assertEquals(0,s.completedSets);assertFalse(s.saveWorkout());assertEquals(0,s.volume)
        assertFalse(s.saveActivity("Running",0,"3",fromTimer=false));assertFalse(s.saveActivity("Running",300,"NaN",fromTimer=false))
        assertFalse(s.saveActivity("Jump rope",300,"1.5",fromTimer=false));assertFalse(s.saveActivity("Running",300,"-2",fromTimer=false));assertEquals(0,s.xp)
    }
    @Test fun rewardsAreGrantedOnceForCompletedWorkAndPersist() {
        val s=PrototypeState(false).apply{guidedView=false};s.empty=true;s.startWorkout(DemoRoutines.first());s.changeSet("Barbell bench press",0){it.copy(done=true)}
        assertTrue(s.saveWorkout());assertFalse(s.empty);assertEquals(55,s.xp);assertEquals(1,s.coins);assertFalse(s.saveWorkout());assertEquals(55,s.xp)
        s.countdown=false;s.startActivity("Running");assertTrue(s.saveActivity(duration=120,metricText="0.4"));assertFalse(s.saveActivity(duration=120,metricText="0.4"));assertEquals(107,s.xp);assertEquals(1,s.level);assertEquals(1,s.coins)
        s.earn(393);assertEquals(0,s.xp);assertEquals(2,s.level);assertEquals(101,s.coins);assertEquals(1000,s.xpTarget)
        val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()));assertEquals(s.savedActivities.toList(),restored.savedActivities.toList());assertEquals(0,restored.xp);assertEquals(2,restored.level);assertEquals(1000,restored.xpTarget)
        assertTrue(restored.currentBadges().first{it.name=="First lift"}.progress==1f)
    }
    @Test fun dumbbellVolumeRespectsOneLoadPerHandAndPerSide() {
        fun volume(name:String)=workoutVolume(mapOf(name to listOf(SetRow("10","8",true))),DemoExercises)
        assertEquals(160.0,volume("Dumbbell bench press"));assertEquals(80.0,volume("Goblet squat"))
        assertEquals(160.0,volume("One-arm dumbbell row"));assertEquals(320.0,volume("Dumbbell reverse lunge"))
        assertEquals(0.0,volume("Farmer's carry"));assertEquals(0.0,volume("Push-up"))
    }
    @Test fun warmupSetsDoNotEstablishPersonalRecords() {
        val s=PrototypeState(false);s.startWorkout(DemoRoutines.first())
        s.sets["Barbell bench press"]=listOf(SetRow("100","5",true,SetKind.WarmUp),SetRow("40","10",true))
        assertTrue(s.saveWorkout());assertEquals(40.0,s.exerciseRecords().single().bestLoad)
        assertEquals(1,s.primarySetCounts("Lifetime")["Chest"])
        s.savedWorkouts.add(SavedWorkout("Cooldown",60,"",mapOf("Standing calf stretch" to listOf(SetRow("0","30",true)))))
        assertNull(s.primarySetCounts("Lifetime")["Legs"])
    }
    @Test fun allRoutinePrescriptionsAreValidAndCustomNamesCannotOverrideThem() {
        DemoRoutines.forEach{r->r.exercises.forEach{name->val e=exercise(name);val p=r.prescription(e)
            assertTrue(p.sets in 1..20);assertTrue(p.reps>0);assertTrue(p.rest in 0..600);assertEquals(e.tracking().timed(),p.timed)
        }}
        assertEquals(15,Routine("Push Day","Custom",10,listOf("Push-up"),repetitions=15).prescription(exercise("Push-up")).reps)
        assertEquals(30,DemoRoutines.first{it.name=="Floor Dumbbells"}.prescription(exercise("Farmer's carry")).reps)
    }
    @Test fun unfinishedActivityAndCosmeticsSurviveRestartPaused() {
        var now=0L;val s=PrototypeState(false){now};s.countdown=false;s.startActivity("Rowing");now=91000;s.refreshClocks();s.activityMetric="500";s.activityNotes="Easy session"
        s.owned.add("Signal training tee");s.savedOutfits.add(s.appearance)
        val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()));assertTrue(restored.activityActive);assertTrue(restored.activityPaused)
        assertEquals(91,restored.activitySeconds);assertEquals("500",restored.activityMetric);assertEquals("Easy session",restored.activityNotes)
        assertEquals(s.owned.toList(),restored.owned.toList());assertEquals(s.savedOutfits.toList(),restored.savedOutfits.toList())
    }
    @Test fun manualEntryCannotDoubleSaveOrInterruptAnActiveTimer() {
        var now=0L;val s=PrototypeState(false){now};s.countdown=false;s.startActivity("Running");now=10000
        assertTrue(s.saveActivity("Swimming",120,"100",fromTimer=false,entryId="one-draft"))
        assertFalse(s.saveActivity("Swimming",120,"100",fromTimer=false,entryId="one-draft"))
        s.refreshClocks();assertEquals(10,s.activitySeconds);assertTrue(s.activityActive);assertEquals("Running",s.activityType)
        assertEquals(27,s.xp);assertEquals(1,s.savedActivities.size)
    }
    @Test fun olderLogsRecoverVolumeWithoutInventingDatesOrMeasurements() {
        val s=PrototypeState(false).apply{guidedView=false};s.startWorkout(DemoRoutines.first());s.changeSet("Barbell bench press",0){it.copy(done=true)};s.saveWorkout()
        val legacy=decodeRecords(s.savedText()).filter{it.first() !in listOf("body","timers","routineMeta")}.map{if(it.first()=="saved")it.take(6) else it}
        val restored=PrototypeState(false);assertTrue(restored.restoreText(encodeRecords(legacy)))
        assertEquals(300.0,restored.savedWorkouts.single().volumeKg);assertEquals(0L,restored.savedWorkouts.single().timestamp)
        assertTrue(restored.bodyEntries.isEmpty());assertTrue(restored.periodWorkouts("Week").isEmpty());assertEquals(1,restored.periodWorkouts("Lifetime").size)
    }
    @Test fun newUsersHaveNoSeededRecordsAndRestoredRoutinesKeepTheirPrescriptions() {
        val s=PrototypeState(false);assertTrue(s.sessions.isEmpty());assertTrue(s.bodyEntries.isEmpty());assertEquals(0,s.coins);assertEquals(0,s.xp);assertEquals(1,s.level)
        val routine=DemoRoutines.first{r->r.exercises.any{guideFor(it)?.movement==Movement.Deadlift}}
        s.startWorkout(routine);val name=routine.exercises.first{guideFor(it)?.movement==Movement.Deadlift}
        val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()));assertEquals(routine.prescription(exercise(name)).rest,restored.restFor(name))
        assertTrue(restored.sessionPaused)
    }
}
