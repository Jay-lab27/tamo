package com.example.tamo

import com.example.tamo.ui.*
import kotlin.math.abs
import kotlin.test.*

class ExpandedTrainingTest {
    private fun exercise(name:String)=DemoExercises.first{it.name==name}
    @Test fun newEntriesHaveCompleteGuidanceAndEquipment() {
        ExpandedEntries.forEach{entry->
            assertEquals(3,entry.guide.steps.size,entry.exercise.name)
            assertTrue(entry.guide.setup.isNotBlank()&&entry.guide.mistakes.isNotBlank())
            assertTrue(entry.targets.primary.isNotEmpty())
            assertTrue(AllGymEquipment.containsAll(entry.required),entry.exercise.name)
            if(entry.exercise.equipment !in setOf("Bodyweight"))assertTrue(entry.required.isNotEmpty(),entry.exercise.name)
        }
        ExpandedRoutines.forEach{r->assertTrue(r.exercises.all{n->DemoExercises.any{it.name==n}})}
        ProgressionPaths.forEach{path->path.movements.forEach{assertNotNull(guideFor(it),it)}}
    }
    @Test fun inclineChestPressIsSearchableWithoutDuplicateEntries() {
        val e=exercise("Incline dumbbell press")
        listOf("incline dumbbell chest press","inclined dumbbell chest press","inclined dumbel chest prest").forEach{assertTrue(e.matchesSearch(it),it)}
        assertEquals(1,DemoExercises.count{it.name==e.name})
        assertFalse(e.matches(TrainingMode.Home,"Dumbbells"))
        assertTrue(e.matches(TrainingMode.Home,"Bench + dumbbells"))
        assertTrue(exercise("Dumbbell floor press").matches(TrainingMode.Home,"Dumbbells"))
    }
    @Test fun assistedAndAccessoryWorkRequiresActualEquipment() {
        val assisted=exercise("Band-assisted pull-up")
        assertFalse(assisted.matches(TrainingMode.Gym,"No equipment",setOf("Pull-up bar")))
        assertFalse(assisted.matches(TrainingMode.Home,"Bar + bands"))
        assertTrue(assisted.matches(TrainingMode.Home,"Bar + bands + stable step"))
        assertFalse(exercise("Reverse pec deck").matches(TrainingMode.Gym,"No equipment",setOf("Pec deck")))
        assertFalse(exercise("Sliding hamstring curl").matches(TrainingMode.Home,"No equipment"))
        assertTrue(exercise("Sliding hamstring curl").matches(TrainingMode.Home,"Sliders"))
    }
    @Test fun negativePullupHasSlowDescentAndExplicitAssistedReset() {
        val e=exercise("Negative pull-up")
        assertTrue(demoPosition(e,.20f)<demoPosition(e,.80f))
        assertTrue(poseFor(e,.0f).shoulders.y>poseFor(e,1f).shoulders.y)
        assertTrue(guideFor(e.name)!!.steps.last().contains("step"))
        assertTrue(abs(demoPosition(e,demoPhase(e,.4f))-.4f)<.0001f)
    }
    @Test fun staticHoldsAndTimedCarriesUseTheirOwnTracking() {
        listOf("Side plank","Hollow-body hold","Wall sit","Standing calf stretch").forEach{assertTrue(exercise(it).staticHold());assertEquals(SetTracking.Seconds,exercise(it).tracking())}
        val s=PrototypeState();s.startWorkout(Routine("Carry","",5,listOf("Farmer's carry"),setCount=1))
        assertEquals(SetTracking.LoadAndSeconds,exercise("Farmer's carry").tracking())
        assertEquals("30",s.rows("Farmer's carry")[0].reps)
        s.changeSet("Farmer's carry",0){it.copy(kg="12",reps="30",done=true)}
        assertEquals(0,s.volume);assertEquals(0,s.completedRepetitions);assertEquals(30,s.completedHoldSeconds)
    }
    @Test fun storageRoundTripsHistoryRoutinesSetsAndUnicodeNotes() {
        val s=PrototypeState();s.name="A:B\nJosé";s.onboarding=false
        val r=Routine("Custom: routine","Core",12,listOf("Side plank","Dead bug"),setCount=2)
        s.routines.add(r);s.startWorkout(r);s.workoutNotes="Left/right: 20s\nKeep control ✓";s.sessionSeconds=130
        s.changeSet("Side plank",0){it.copy(reps="20",done=true)};s.saveWorkout()
        val restored=PrototypeState();assertTrue(restored.restoreText(s.savedText()))
        assertEquals(s.name,restored.name);assertEquals(s.sessions.toList(),restored.sessions.toList());assertEquals(s.routines.toList(),restored.routines.toList())
        assertEquals(s.savedWorkouts.toList(),restored.savedWorkouts.toList());assertEquals(s.sets.toMap(),restored.sets.toMap())
        assertEquals(s.workoutNotes,restored.workoutNotes);assertFalse(restored.onboarding);assertTrue(restored.sessionPaused)
        val old=restored.name;assertFalse(restored.restoreText(s.savedText().dropLast(10)));assertEquals(old,restored.name)
    }
    @Test fun savingAWorkoutTwiceDoesNotDuplicateHistoryOrRewards() {
        val s=PrototypeState().apply{guidedView=false};s.startWorkout(DemoRoutines.first());s.changeSet(s.workoutExercises.first(),0){it.copy(done=true)};s.saveWorkout();val count=s.sessions.size;val xp=s.xp;s.saveWorkout()
        assertEquals(count,s.sessions.size);assertEquals(xp,s.xp);assertEquals(1,s.savedWorkouts.size)
    }
    @Test fun repeatedWorkoutNamesKeepDistinctHistoryAndNewSessionsClearNotes() {
        val s=PrototypeState().apply{guidedView=false};val r=DemoRoutines.first()
        s.startWorkout(r);s.workoutNotes="First log";s.changeSet(s.workoutExercises.first(),0){it.copy(done=true)};s.saveWorkout();val first=s.sessions.first()
        s.startWorkout(r);assertEquals("",s.workoutNotes);s.workoutNotes="Second log";s.changeSet(s.workoutExercises.first(),0){it.copy(done=true)};s.saveWorkout();val second=s.sessions.first()
        assertEquals(first.title,second.title);assertNotEquals(first.id,second.id)
        assertEquals("First log",s.savedWorkouts.first{it.id==first.id}.notes)
        val restored=PrototypeState();assertTrue(restored.restoreText(s.savedText()))
        assertEquals("Second log",restored.savedWorkouts.first{it.id==second.id}.notes)
    }
    @Test fun incompleteSessionsRestorePausedAndDiscardRemovesTheResumeState() {
        val s=PrototypeState().apply{guidedView=false};s.startWorkout(DemoRoutines.first());s.changeSet(s.workoutExercises.first(),0){it.copy(done=true)}
        val restored=PrototypeState();assertTrue(restored.restoreText(s.savedText()));assertTrue(restored.sessionPaused);assertFalse(restored.workoutSaved);assertEquals(1,restored.completedSets)
        restored.discardWorkout();assertTrue(restored.sets.isEmpty());assertTrue(restored.workoutExercises.isEmpty());assertTrue(restored.workoutSaved)
    }
    @Test fun deadBugStartsInTabletopAndReachesWithOppositeLimbs() {
        val e=exercise("Dead bug");val start=poseFor(e,0f);val end=poseFor(e,1f)
        assertTrue(start.knees.all{it.y>start.hips.y+.40f})
        assertTrue(start.feet.zip(start.knees).all{(f,k)->abs(f.y-k.y)<.01f})
        assertTrue((end.hands[1]-start.hands[1]).length()>.5f)
        assertTrue((end.feet[0]-start.feet[0]).length()>.3f)
        assertTrue((end.hands[0]-start.hands[0]).length()<.001f)
        assertTrue((end.feet[1]-start.feet[1]).length()<.001f)
    }
}
