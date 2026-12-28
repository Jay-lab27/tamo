package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class BudgetGymTest {
    private fun exercise(name:String)=DemoExercises.first{it.name==name}
    @Test fun completeCatalogHasGuidesMusclesAndConcreteEquipment() {
        assertEquals(42,BudgetGymExercises.size);assertEquals(20,BudgetGymRoutines.size)
        BudgetGymExercises.forEach{e->
            assertNotNull(guideFor(e.name),e.name);assertNotNull(muscleTargetsFor(e.name),e.name)
            assertTrue(AllGymEquipment.containsAll(e.requiredGymEquipment()),e.name)
            assertEquals(3,guideFor(e.name)!!.steps.size,e.name)
            assertTrue(e.weight.toFloatOrNull()!=null,e.name)
        }
    }
    @Test fun basicGymPresetNeverAssumesCableSmithOrMachines() {
        val found=DemoExercises.filter{it.matches(TrainingMode.Gym,"No equipment",BakalBasicsEquipment)}
        assertTrue(found.any{it.name=="Dumbbell bench press"})
        assertTrue(found.any{it.name=="EZ-bar curl"})
        assertFalse(found.any{it.equipment in setOf("Machine","Smith machine","Cable")})
        assertFalse(found.any{it.name=="Barbell squat"})
        assertTrue(BudgetGymRoutines.first{it.name=="Bakal Basics A"}.matches(TrainingMode.Gym,"No equipment",BakalBasicsEquipment))
    }
    @Test fun eachMachineAndBenchMustActuallyBeAvailable() {
        assertFalse(exercise("Lying leg curl").matches(TrainingMode.Gym,"No equipment",setOf("Seated leg curl")))
        assertTrue(exercise("Lying leg curl").matches(TrainingMode.Gym,"No equipment",setOf("Lying leg curl")))
        assertFalse(exercise("Cable chest fly").matches(TrainingMode.Gym,"No equipment",CableBasicsEquipment))
        assertTrue(exercise("Cable chest fly").matches(TrainingMode.Gym,"No equipment",setOf("Dual cables")))
        assertTrue(exercise("Lat pulldown").matches(TrainingMode.Gym,"No equipment",setOf("Lat pulldown")))
        assertTrue(exercise("Dumbbell bench press").matches(TrainingMode.Gym,"No equipment",setOf("Dumbbells","Adjustable bench")))
        assertFalse(exercise("Decline barbell bench press").matches(TrainingMode.Gym,"No equipment",BakalBasicsEquipment))
        assertFalse(exercise("Dumbbell step-up").matches(TrainingMode.Home,"Dumbbells"))
    }
    @Test fun emptyGymStillOffersBodyweightQuickStart() {
        val state=PrototypeState();state.gymGear.clear();state.trainingMode=TrainingMode.Gym;state.startWorkout(null)
        assertTrue(state.workoutExercises.isNotEmpty())
        assertTrue(state.workoutExercises.all{exercise(it).equipment=="Bodyweight"})
        assertFalse(state.weightedSession)
    }
    @Test fun budgetRoutinesStartWithValidExerciseRows() {
        val state=PrototypeState()
        BudgetGymRoutines.forEach{r->
            state.startWorkout(r)
            assertEquals(r.exercises,state.workoutExercises.toList())
            r.exercises.forEach{name->assertEquals(r.setCount,state.rows(name).size,name)}
        }
    }
    @Test fun familiarNamesAreSearchableAndUnilateralNotesAreAccurate() {
        assertTrue(exercise("Lying EZ-bar triceps extension").matchesSearch("skullcrusher"))
        assertTrue(exercise("Landmine T-bar row").matchesSearch("t bar"))
        assertTrue(exercise("Barbell overhead press").matchesSearch("military press"))
        assertTrue(exercise("One-arm dumbbell row").unilateral())
        assertFalse(exercise("Bent-over dumbbell row").unilateral())
        assertEquals(SetTracking.Reps,exercise("Parallel-bar dip").tracking())
        assertEquals(SetTracking.Reps,exercise("Hanging knee raise").tracking())
        assertTrue(exercise("Dumbbell chest fly").loadNote().contains("one dumbbell"))
    }
}
