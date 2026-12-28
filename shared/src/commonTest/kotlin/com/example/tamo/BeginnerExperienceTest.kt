package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class BeginnerExperienceTest {
    @Test fun aBodyweightShareShowsEffortInsteadOfZeroWeight(){
        val s=PrototypeState(false);s.shareSource="Workout"
        s.savedWorkouts.add(SavedWorkout("Squats",90,"",mapOf("Bodyweight squat" to listOf(SetRow("0","12",true))),"s",0,0.0,5))
        assertEquals(ShareMetric("Repetitions","12"),s.shareContent().metrics[1])
        s.savedWorkouts.clear();s.savedWorkouts.add(SavedWorkout("Hold",90,"",mapOf("Plank" to listOf(SetRow("0","20",true))),"p",0,0.0,5))
        assertEquals(ShareMetric("Hold time","0m 20s"),s.shareContent().metrics[1])
    }
    @Test fun setupOnlyStoresChoicesWithoutCreatingHistoryOrRewards(){
        val s=PrototypeState(false)
        s.completeQuickSetup("Stay active",TrainingMode.Home,20)
        assertFalse(s.onboarding);assertTrue(s.setupCompleted);assertTrue(s.guidedView)
        assertEquals("",s.name);assertEquals("",s.age);assertEquals(1,s.level);assertEquals(0,s.coins)
        assertTrue(s.savedWorkouts.isEmpty());assertTrue(s.savedActivities.isEmpty());assertTrue(s.owned.isEmpty())
        val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()))
        assertTrue(restored.setupCompleted);assertEquals(20,restored.preferredMinutes);assertEquals(TrainingMode.Home,restored.trainingMode)
    }
    @Test fun suggestionsRespectEquipmentLevelAndTheExistingCatalog(){
        TrainingMode.entries.forEach{mode->listOf("No equipment","Dumbbells","Resistance bands","Bench + dumbbells","Bar + bands").forEach{home->
            listOf(20,30,45).forEach{minutes->
                val s=PrototypeState(false);s.trainingMode=mode;s.homeGear=home;s.preferredMinutes=minutes
                s.gymGear.clear();s.gymGear.addAll(BakalBasicsEquipment)
                val r=assertNotNull(s.startingRoutine())
                assertTrue(DemoRoutines.any{it==r});assertEquals("Beginner",r.effectiveDifficulty())
                val gear=if(mode==TrainingMode.Gym)availableGymEquipment(s.gymGear.toSet())else homeEquipment(home)
                assertTrue(r.exercises.all{name->s.exercises.first{it.name==name}.requiredGymEquipment().all{it in gear}})
            }
        }}
    }
    @Test fun legacyProfilesChooseGuidedViewFromExperienceAndKeepRecords(){
        val old=PrototypeState(false);old.experience="Intermediate";old.onboarding=false;old.coins=450
        old.savedActivities.add(SavedActivity("old","Walking",600,1.0,"",0))
        val legacy=encodeRecords(decodeRecords(old.savedText()).filter{it.first()!="experiencePrefs"})
        val restored=PrototypeState(false);assertTrue(restored.restoreText(legacy));assertFalse(restored.guidedView);assertTrue(restored.setupCompleted)
        assertEquals(450,restored.coins);assertEquals("old",restored.savedActivities.single().id)
    }
    @Test fun guidedLoadsAreBlankUntilEnteredOrPreviouslyRecorded(){
        val s=PrototypeState(false);val r=DemoRoutines.first{it.name=="Beginner Workout"}
        s.beginReviewedWorkout(r,emptyList(),emptyList())
        assertTrue(s.rows("Dumbbell curl").all{it.kg.isBlank()&&!it.validFor(s.exercises.first{e->e.name=="Dumbbell curl"})})
        s.savedWorkouts.add(SavedWorkout("Earlier",600,"",mapOf("Dumbbell curl" to listOf(SetRow("4","8",true),SetRow("99","2",true,SetKind.WarmUp)))))
        s.beginReviewedWorkout(r,emptyList(),emptyList())
        assertEquals(listOf("4", "", ""),s.rows("Dumbbell curl").map { it.kg })
        assertEquals(listOf("8", "12", "12"),s.rows("Dumbbell curl").map { it.reps })
        s.guidedView=false;s.beginReviewedWorkout(r,emptyList(),emptyList());assertTrue(s.rows("Dumbbell curl").all{it.kg=="10"})
    }
    @Test fun returningToGuidedLoggingFindsTheFirstUnfinishedExercise(){
        val s=PrototypeState(false);val r=DemoRoutines.first{it.name=="Home Foundations"}
        s.beginReviewedWorkout(r,emptyList(),emptyList());assertEquals(0,s.nextUnfinishedExercise())
        val first=r.exercises.first();s.sets[first]=s.rows(first).map{it.copy(done=true)}
        assertEquals(1,s.nextUnfinishedExercise())
        val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()));assertEquals(1,restored.nextUnfinishedExercise());assertEquals(0,restored.coins)
        r.exercises.forEach{name->assertEquals(s.rows(name),restored.rows(name));assertEquals(s.restFor(name),restored.restFor(name))}
    }
    @Test fun viewPreferencesRoundTripAndInvalidPreferencesDoNotDamageState(){
        val s=PrototypeState(false);s.guidedView=false;s.preferredMinutes=45;s.setupCompleted=true;s.coins=700
        val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()));assertFalse(restored.guidedView);assertEquals(45,restored.preferredMinutes)
        val invalid=decodeRecords(s.savedText()).map{if(it.first()=="experiencePrefs")listOf("experiencePrefs","true","999","true")else it}
        assertFalse(restored.restoreText(encodeRecords(invalid)));assertEquals(700,restored.coins);assertFalse(restored.guidedView);assertEquals(45,restored.preferredMinutes)
    }
    @Test fun templatesCanAddExercisesBeyondWarmupAndPrepareCustomRoutines(){
        val s=PrototypeState(false)
        val template=DemoRoutines.first{it.name=="Beginner Workout"}
        val added=s.toggleRoutineExercise(template,"Plank")
        assertNotNull(added)
        assertTrue(added.second)
        assertTrue("Plank" in added.first.exercises)
        assertTrue(s.routines.any{it.name=="Beginner Workout"&&"Plank" in it.exercises})

        val removed=s.toggleRoutineExercise(added.first,"Plank")
        assertNotNull(removed)
        assertFalse(removed.second)
        assertFalse("Plank" in removed.first.exercises)

        s.editRoutineFromTemplate(added.first, warmups=listOf("Jumping jacks"), cooldowns=emptyList())
        assertEquals("My Beginner Workout", s.routineName)
        assertEquals((listOf("Jumping jacks") + added.first.exercises).distinct(), s.routineExercises.toList())
    }
}
