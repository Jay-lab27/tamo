package com.example.tamo

import com.example.tamo.ui.PrototypeState
import com.example.tamo.ui.Routine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExtraWorkoutExerciseTest {
    @Test
    fun addingExercisesKeepsLoggedSetsAndSavesOnlyCompletedWork() {
        var now = 0L
        val state = PrototypeState(false) { now }
        val routine = Routine("Session", "Custom", 20, listOf("Push-up"))
        state.startWorkout(routine)
        state.changeSet("Push-up", 0) { it.copy(reps = "12", done = true) }
        val original = state.rows("Push-up").toList()
        now = 45_000L

        assertTrue(state.addWorkoutExercise("Dumbbell curl"))
        assertFalse(state.addWorkoutExercise("Dumbbell curl"))
        assertFalse(state.addWorkoutExercise("Not an exercise"))
        assertEquals(original, state.rows("Push-up"))
        assertTrue(state.rows("Dumbbell curl").none { it.done })
        state.changeSet("Dumbbell curl", 0) { it.copy(kg = "10", reps = "8", done = true) }
        state.refreshClocks()
        assertEquals(45, state.sessionSeconds)
        assertTrue(state.saveWorkout())
        assertEquals(setOf("Push-up", "Dumbbell curl"), state.savedWorkouts.first().sets.keys)
        assertEquals(listOf("Push-up"), routine.exercises)
        assertFalse(state.addWorkoutExercise("Barbell curl"))
    }

    @Test
    fun addingRequiresAnActiveSession() {
        assertFalse(PrototypeState(false).addWorkoutExercise("Push-up"))
    }
}
