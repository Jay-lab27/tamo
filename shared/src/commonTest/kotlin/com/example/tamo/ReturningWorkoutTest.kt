package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class ReturningWorkoutTest {
    @Test fun workoutReminderPersistsOpensAndStopsWhenThePlanIsDone() {
        val state = PrototypeState(false)
        val plan = PlannedSession("plan", "2026-12-19", PlanKind.Workout, "Home Foundations", reminderTime = "18:30")
        assertTrue(state.putPlan(plan))
        assertFalse(state.putPlan(plan.copy(reminderTime = "26:00")))
        assertTrue(state.putPlan(plan.copy(id = "quiet", reminderTime = null)))
        val restored = PrototypeState(false)
        assertTrue(restored.restoreText(state.savedText()))
        assertEquals(plan, restored.plans.first())
        assertEquals(listOf(WorkoutReminder(plan.id, plan.day, "18:30", plan.title)), restored.workoutReminders())
        assertEquals(Screen(Route.WorkoutPrep, "plan:plan"), restored.workoutReminderDestination(plan.id))

        restored.startWorkout(DemoRoutines.first { it.name == plan.title }, planId = plan.id)
        assertTrue(restored.workoutReminders().isEmpty())
        assertEquals(Screen(Route.Workout), restored.workoutReminderDestination(plan.id))
        restored.changeSet("Wall push-up", 0) { it.copy(done = true) }
        assertTrue(restored.saveWorkout())
        assertTrue(restored.workoutReminders().isEmpty())
        assertEquals(Screen(Route.HistoryDetail, restored.savedWorkouts.first().id), restored.workoutReminderDestination(plan.id))
        restored.plans.removeAll { it.id == plan.id }
        assertNull(restored.workoutReminderDestination(plan.id))
    }

    @Test fun savedWorkoutStillShowsThePersonalBestItSet() {
        val state = PrototypeState(false).apply { weightUnit = "kg" }
        val exercise = "Dumbbell curl"
        val routine = Routine("Curl day", "Custom workout", 10, listOf(exercise), setCount = 2)
        state.savedWorkouts.add(SavedWorkout("Earlier", 60, "", mapOf(exercise to listOf(
            SetRow("8", "6", done = true),
            SetRow("20", "6", done = true, kind = SetKind.WarmUp),
        ))))
        state.startWorkout(routine)
        state.changeSet(exercise, 0) { it.copy(kg = "12", reps = "6", done = true) }
        state.changeSet(exercise, 1) { it.copy(kg = "30", reps = "6", done = false) }
        val expected = listOf(exercise to "12 kg PR")
        assertEquals(expected, state.detectPersonalRecords())
        assertTrue(state.saveWorkout())
        val saved = state.savedWorkouts.first()
        assertEquals(expected, state.detectPersonalRecords(saved))

        state.startWorkout(routine)
        state.changeSet(exercise, 0) { it.copy(kg = "12", reps = "6", done = true) }
        assertTrue(state.saveWorkout())
        assertTrue(state.detectPersonalRecords(state.savedWorkouts.first()).isEmpty())
    }

    @Test fun followUpPlanningSkipsRestDaysAndShowsTheNextPendingWorkout() {
        val state = PrototypeState(false)
        val today = "2026-12-19"
        val tomorrow = plusDays(today, 1)
        val nextDay = plusDays(today, 2)
        val completed = PlannedSession(day = today, kind = PlanKind.Workout, title = "Home Foundations", logId = "saved")
        state.plans.add(completed)
        state.plans.add(PlannedSession(day = tomorrow, kind = PlanKind.Rest, title = "Rest day"))
        assertEquals(nextDay, state.nextWorkoutPlanDay(today))
        assertNull(state.nextPlannedWorkout(today))
        assertFalse(state.putPlan(completed.copy(id = "conflict", day = tomorrow, logId = "")))
        val followUp = completed.copy(id = "follow-up", day = nextDay, logId = "")
        assertTrue(state.putPlan(followUp))
        assertEquals(followUp, state.nextPlannedWorkout(today)?.plan)
        assertEquals(followUp, state.homeWorkout(today)?.plan)
    }

    @Test fun homeStartsTheNextPendingPlanAndKeepsItsLink() {
        val state = PrototypeState(false)
        state.completeQuickSetup("Stay active", TrainingMode.Home, 20, "No equipment")
        val today = "2026-12-19"
        val plan = PlannedSession(day = today, kind = PlanKind.Workout, title = "Home Foundations")
        state.plans.addAll(listOf(plan.copy(id = "done", logId = "previous"), plan.copy(id = "skipped", skipped = true),
            plan.copy(id = "later", day = plusDays(today, 2)), plan))
        val next = assertNotNull(state.homeWorkout(today))
        assertEquals(plan, next.plan)
        assertTrue(state.beginHomeWorkout(next))
        assertFalse(state.beginHomeWorkout(next))
        state.changeSet("Wall push-up", 0) { it.copy(done = true) }
        assertTrue(state.saveWorkout())
        assertEquals(state.savedWorkouts.first().id, state.plans.first { it.id == plan.id }.logId)
        assertEquals("later", state.homeWorkout(today)?.plan?.id)
    }

    @Test fun homeRepeatsNamedAndAdHocWorkoutsWithEditableSets() {
        val state = PrototypeState(false)
        state.completeQuickSetup("Stay active", TrainingMode.Home, 20, "Dumbbells")
        state.routines.add(Routine("Curl day", "Your custom session", 15, listOf("Dumbbell curl"), setCount = 2, repetitions = 7))
        val previous = mapOf("Dumbbell curl" to listOf(SetRow("8", "6", done = true)))
        state.savedWorkouts.add(SavedWorkout("Curl day", 600, "", previous))
        val named = assertNotNull(state.homeWorkout())
        assertTrue(named.repeat)
        assertTrue(state.beginHomeWorkout(named))
        assertEquals(listOf("6", "7"), state.rows("Dumbbell curl").map { it.reps })
        state.discardWorkout()
        state.savedWorkouts[0] = state.savedWorkouts[0].copy(title = "Old custom session")
        assertTrue(state.beginHomeWorkout(assertNotNull(state.homeWorkout())))
        assertEquals(listOf(SetRow("8", "6")), state.rows("Dumbbell curl"))
        state.discardWorkout()
        state.homeGear = "No equipment"
        assertFalse(assertNotNull(state.homeWorkout()).repeat)
    }

    @Test fun repeatKeepsLoggedOrderAndSetSlotsWithoutEditingTheTemplate() {
        val state = PrototypeState(false)
        state.completeQuickSetup("Build strength", TrainingMode.Gym, 20)
        val curl = "Barbell curl"
        val template = Routine("Curl day", "Your custom session", 20, listOf(curl, "Push-up"))
        state.routines.add(template)
        state.startWorkout(template)
        state.changeSet(curl, 0) { it.copy(kg = "20", reps = "12", done = true) }
        state.changeSet(curl, 2) { it.copy(kg = "22.5", reps = "10", done = true) }
        assertTrue(state.swapWorkoutExercise(1, "Knee push-up"))
        state.changeSet("Knee push-up", 0) { it.copy(done = true) }
        assertTrue(state.saveWorkout())

        val restored = PrototypeState(false)
        assertTrue(restored.restoreText(state.savedText()))
        assertEquals(template, restored.routines.single { it.name == template.name })
        assertTrue(restored.beginHomeWorkout(assertNotNull(restored.homeWorkout())))
        assertEquals(listOf(curl, "Knee push-up"), restored.workoutExercises.toList())
        assertEquals(listOf(SetRow("20", "12"), SetRow("", "10"), SetRow("22.5", "10")), restored.rows(curl))
        val exercise = restored.exercises.first { it.name == curl }
        assertEquals(listOf("20", null, "22.5"), restored.previousSetsForRows(exercise, restored.rows(curl)).map { it?.kg })
        assertEquals(template, restored.routines.single { it.name == template.name })
    }

    @Test fun lastSetLabelsMatchSetNumberKindAndTrackingUnit() {
        val state = PrototypeState(false)
        val curl = state.exercises.first { it.name == "Dumbbell curl" }
        val warmup = SetRow("4", "10", true, SetKind.WarmUp)
        val work = listOf(SetRow("8", "6", true), SetRow("9", "5", true))
        state.savedWorkouts.add(SavedWorkout("Newer warm-ups", 600, "", mapOf(curl.name to listOf(warmup)), timestamp = 2))
        state.savedWorkouts.add(SavedWorkout("Previous working sets", 600, "", mapOf(curl.name to work + SetRow("99", "99")), timestamp = 1))
        assertEquals(listOf(warmup, work[0], work[1], null), state.previousSetsForRows(curl, listOf(warmup) + work + work[0]))
        assertEquals("Last time · 8 kg · 6 reps", work[0].previousSetLabel(SetTracking.LoadAndReps, "kg"))
        assertEquals("Last time · 17.6 lb · 6 sec", work[0].previousSetLabel(SetTracking.LoadAndSeconds, "lb"))
        assertEquals("Last time · 6 reps", work[0].previousSetLabel(SetTracking.Reps, "kg"))
    }
}
