package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class ExerciseGuideTest {
    @Test fun everyBuiltInExerciseHasASpecificGuide() {
        DemoExercises.forEach { assertNotNull(guideFor(it.name),it.name) }
    }
    @Test fun noEquipmentHomeLibraryDoesNotIncludeGymEquipment() {
        val available=DemoExercises.filter{it.matches(TrainingMode.Home,"No equipment")}
        assertTrue(available.isNotEmpty())
        assertTrue(available.all{it.equipment=="Bodyweight"})
        assertFalse(available.any{it.name=="Barbell bench press"})
    }
    @Test fun dumbbellHomeModeDoesNotAssumeAnAdjustableBench() {
        assertFalse(DemoExercises.first{it.name=="Incline dumbbell press"}.matches(TrainingMode.Home,"Dumbbells"))
        assertTrue(DemoExercises.first{it.name=="Dumbbell curl"}.matches(TrainingMode.Home,"Dumbbells"))
    }
    @Test fun holdsUseSecondsAndBodyweightUsesRepetitions() {
        assertEquals(SetTracking.Seconds,DemoExercises.first{it.name=="Plank"}.tracking())
        assertEquals(SetTracking.Seconds,DemoExercises.first{it.name=="Dead hang"}.tracking())
        assertEquals(SetTracking.Reps,DemoExercises.first{it.name=="Push-up"}.tracking())
        assertEquals(SetTracking.Reps,DemoExercises.first{it.name=="Resistance band curl"}.tracking())
        assertEquals(SetTracking.LoadAndReps,DemoExercises.first{it.name=="Barbell bench press"}.tracking())
    }
    @Test fun homeQuickStartAndTimedRowsKeepAppropriateDefaults() {
        val s=PrototypeState();s.trainingMode=TrainingMode.Home;s.homeGear="No equipment";s.startWorkout(null)
        assertTrue(s.workoutExercises.all{DemoExercises.first{e->e.name==it}.equipment=="Bodyweight"})
        assertEquals("30",s.rows("Plank").first().reps)
        assertEquals("0",s.rows("Incline push-up").first().kg)
        assertFalse(s.weightedSession)
    }
    @Test fun calisthenicsDoesNotShowCableOrWeightedPlans() {
        val available=DemoRoutines.filter{it.matches(TrainingMode.Calisthenics,"No equipment")}
        assertTrue(available.any{it.name=="Calisthenics Pull"})
        assertTrue(available.none{it.name=="Push Day"})
    }
    @Test fun gymExpansionHasCompleteGuidesAndNoDuplicateNames() {
        assertEquals(156 + 26 + 250,DemoExercises.size)
        assertEquals(DemoExercises.size,DemoExercises.map{it.name}.distinct().size)
        assertEquals(91,DemoRoutines.size)
        assertEquals(DemoRoutines.size,DemoRoutines.map{it.name}.distinct().size)
        DemoExercises.forEach { e->
            val guide=assertNotNull(guideFor(e.name),e.name)
            assertEquals(if(TrainingVariationCatalog.find(e.name) != null) 4 else 3,guide.steps.size,e.name)
            assertTrue(guide.setup.isNotBlank()&&guide.mistakes.isNotBlank(),e.name)
            assertTrue(e.matches(TrainingMode.Gym,"No equipment"),e.name)
        }
    }
    @Test fun machineExercisesHaveWeightedRowsAndStayOutOfHomeAndCalisthenics() {
        val machines=DemoExercises.filter{it.equipment=="Machine"}
        assertEquals(15 + TrainingVariationCatalog.all.count { v -> DemoExercises.first { it.name == v.base }.equipment == "Machine" },machines.size)
        val state=PrototypeState().apply{guidedView=false};state.startWorkout(DemoRoutines.first{it.name=="Gym Machines"})
        machines.forEach { e->
            assertEquals(SetTracking.LoadAndReps,e.tracking(),e.name)
            assertFalse(e.matches(TrainingMode.Home,"Dumbbells"),e.name)
            assertFalse(e.matches(TrainingMode.Calisthenics,"No equipment"),e.name)
            assertEquals(e.weight,state.rows(e.name).first().kg,e.name)
        }
        assertTrue(state.weightedSession)
    }
    @Test fun allBenchVariationsRequireABenchAndGymRoutinesHaveKnownMovements() {
        DemoExercises.filter{guideFor(it.name)?.movement==Movement.Bench}.forEach {
            assertFalse(it.matches(TrainingMode.Home,"Dumbbells"),it.name)
            assertTrue(it.equipmentLabel().contains("bench"),it.name)
        }
        DemoRoutines.forEach{r->r.exercises.forEach{name->assertTrue(DemoExercises.any{it.name==name},"${r.name}: $name")}}
    }
}
