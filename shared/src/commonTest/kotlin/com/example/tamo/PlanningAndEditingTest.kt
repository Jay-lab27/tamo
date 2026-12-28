package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class PlanningAndEditingTest {
    @Test fun calendarHandlesLeapYearsWeekBoundariesAndPickerEpochDays(){
        assertEquals(0,dayNumber("1970-01-01"));assertEquals("1970-01-01",dayFromNumber(0));assertEquals(4,weekday("1970-01-01"))
        assertEquals("2026-12-07",weekStart("2026-12-13"));assertEquals("2027-01-01",plusDays("2026-12-31",1))
        assertEquals("2000-02-29",plusDays("2000-02-28",1));assertFalse(validDay("2100-02-29"));assertFalse(validDay("2026-13-01"))
        listOf("1900-01-01","1969-12-31","2000-02-29","2026-12-07","2199-12-31").forEach{assertEquals(it,dayFromNumber(dayNumber(it)))}
    }
    @Test fun plannerSeparatesRestDaysReschedulingAndCompletedRecords(){
        val s=PrototypeState(false);val p=PlannedSession(day="2026-12-07",kind=PlanKind.Workout,title="Push Day")
        assertTrue(s.putPlan(p));assertFalse(s.putPlan(PlannedSession(day=p.day,kind=PlanKind.Rest,title="Rest day")))
        assertTrue(s.putPlan(p.copy(day="2026-12-08")));assertTrue(s.putPlan(PlannedSession(day=p.day,kind=PlanKind.Rest,title="Rest day")))
        assertFalse(s.putPlan(PlannedSession(day=p.day,kind=PlanKind.Activity,title="Yoga")))
        s.linkPlan(p.id,"saved-log");assertEquals("saved-log",s.plans.first{it.id==p.id}.logId);s.unlinkPlan("saved-log");assertTrue(s.plans.all{it.logId.isBlank()})
        assertEquals(0,s.xp);assertTrue(s.savedWorkouts.isEmpty())
    }
    @Test fun weeklyGoalsUseLocalCalendarWeeksAndOnlyActualSavedRecords(){
        val s=PrototypeState(false);val monday=localTimestamp("2026-12-07","12:00")!!;val sunday=localTimestamp("2026-12-06","12:00")!!
        s.savedWorkouts.add(SavedWorkout("Monday",125,"",emptyMap(),timestamp=monday));s.savedWorkouts.add(SavedWorkout("Sunday",600,"",emptyMap(),timestamp=sunday))
        s.savedActivities.add(SavedActivity("one","Swimming",120,100.0,"",monday))
        val p=s.weekProgress("2026-12-09");assertEquals(1,p.workouts);assertEquals(4,p.minutes);assertEquals(.1,p.kilometres)
        assertFalse(WeeklyTargets(0,0,0.0).valid());assertFalse(WeeklyTargets(15,0,0.0).valid());assertFalse(WeeklyTargets(4,0,Double.NaN).valid());assertTrue(WeeklyTargets(3,90,5.0).valid())
    }
    @Test fun preparationIsOrderedOneSetAndRestoredWithItsPlanLink(){
        val s=PrototypeState(false);val warm=DemoExercises.first{it.purpose()==ExercisePurpose.WarmUp};val cool=DemoExercises.first{it.purpose()==ExercisePurpose.Cooldown}
        s.startWorkout(DemoRoutines.first(),listOf(warm.name),listOf(cool.name),"planned-session")
        assertEquals(warm.name,s.workoutExercises.first());assertEquals(cool.name,s.workoutExercises.last());assertEquals(1,s.rows(warm.name).size);assertEquals(1,s.rows(cool.name).size);assertEquals(30,s.restFor(cool.name))
        assertEquals(SetKind.WarmUp,s.rows(warm.name).single().kind)
        val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()));assertEquals("planned-session",restored.activeWorkoutPlanId);assertEquals(s.preparationExercises.toList(),restored.preparationExercises.toList());assertEquals(30,restored.restFor(warm.name))
    }
    @Test fun sessionCorrectionsRecalculateRecordsWithoutGrantingRewards(){
        val s=PrototypeState(false);s.startWorkout(DemoRoutines.first());s.changeSet("Barbell bench press",0){it.copy(kg="20",done=true)};assertTrue(s.saveWorkout());val w=s.savedWorkouts.single()
        val changed=mapOf("Barbell bench press" to listOf(SetRow("50","8",true),SetRow("40","12",true)))
        assertTrue(s.updateWorkout(w.id,"Corrected session",125,"Updated notes",w.timestamp,changed))
        assertEquals(880.0,s.savedWorkouts.single().volumeKg);assertEquals(50.0,s.exerciseRecords().single().bestLoad);assertEquals("Corrected session",s.sessions.single().title)
        assertEquals(55,s.xp);assertEquals(1,s.coins);assertEquals(5,s.savedWorkouts.single().rewardXp);assertEquals(2,s.exercisePoints("Barbell bench press","Lifetime").single().rows.size)
        assertFalse(s.updateWorkout(w.id,"Invalid",125,"",w.timestamp,emptyMap()));assertFalse(s.updateWorkout(w.id,"Future",125,"",epochMillis()+60000,changed));assertEquals(880.0,s.savedWorkouts.single().volumeKg)
    }
    @Test fun activityCorrectionsPreserveOriginalRewardAndValidateNewUnits(){
        val s=PrototypeState(false);assertTrue(s.saveActivity("Running",120,"1",fromTimer=false));val a=s.savedActivities.single()
        assertTrue(s.updateActivity(a.id,"Pool session","Swimming",120,"100","Easy swim",a.timestamp));assertEquals("02:00 / 100 m",s.savedActivities.single().pace());assertEquals(52,s.xp)
        assertFalse(s.updateActivity(a.id,"Invalid jumps","Jump rope",120,"1.5","",a.timestamp));assertEquals("Swimming",s.savedActivities.single().type)
    }
    @Test fun plansGoalsAndReminderRulesPersistTogether(){
        val s=PrototypeState(false);s.weeklyTargets=WeeklyTargets(3,90,7.5);assertTrue(s.putPlan(PlannedSession(day="2026-12-07",kind=PlanKind.Workout,title="Push Day",notes="Bench first")))
        val r=ReminderRule(title="Evening training",days=setOf(2,4,6),hour=19,minute=15);assertTrue(r.valid());s.reminders.add(r)
        assertFalse(r.copy(days=emptySet()).valid());assertFalse(r.copy(hour=24).valid());assertFalse(validTime("7:30"));assertTrue(validTime("07:30"))
        val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()));assertEquals(s.plans.toList(),restored.plans.toList());assertEquals(s.weeklyTargets,restored.weeklyTargets);assertEquals(s.reminders.toList(),restored.reminders.toList())
    }
    @Test fun finishingAPlannedWorkoutLinksItsLogExactlyOnce(){
        val s=PrototypeState(false);val p=PlannedSession(day=localDay(),kind=PlanKind.Workout,title="Push Day");s.putPlan(p)
        s.startWorkout(DemoRoutines.first(),planId=p.id);s.changeSet("Barbell bench press",0){it.copy(kg="20",done=true)};assertTrue(s.saveWorkout());assertEquals(s.savedWorkouts.single().id,s.plans.single().logId);assertFalse(s.saveWorkout());assertEquals(1,s.savedWorkouts.size)
    }
    @Test fun manualActivityCanCompleteAPlanWithoutInterruptingAnotherTimer(){
        val s=PrototypeState(false);val p=PlannedSession(day=localDay(),kind=PlanKind.Activity,title="Yoga");s.putPlan(p);s.startActivity("Running")
        assertTrue(s.saveActivity("Yoga",120,fromTimer=false,entryId="planned-yoga",planId=p.id));assertEquals("planned-yoga",s.plans.single().logId);assertTrue(s.activityActive);assertEquals("Running",s.activityType)
        assertFalse(s.saveActivity("Yoga",120,fromTimer=false,entryId="planned-yoga",planId=p.id));assertEquals(27,s.xp)
    }
}
