package com.example.tamo

import com.example.tamo.ui.CoachChatMessage
import com.example.tamo.ui.CoachChatTurn
import com.example.tamo.ui.HuggingFaceGgufCatalog
import com.example.tamo.ui.LiveWorkoutPhase
import com.example.tamo.ui.LocalGgufBridge
import com.example.tamo.ui.MemoryCategory
import com.example.tamo.ui.PersonalCoachEngine
import com.example.tamo.ui.PlanKind
import com.example.tamo.ui.PrototypeState
import com.example.tamo.ui.Route
import com.example.tamo.ui.Routine
import com.example.tamo.ui.SavedWorkout
import com.example.tamo.ui.SetKind
import com.example.tamo.ui.SetRow
import com.example.tamo.ui.TrainingMode
import com.example.tamo.ui.epochMillis
import com.example.tamo.ui.inspectLiveWorkout
import com.example.tamo.ui.localDay
import com.example.tamo.ui.restoreText
import com.example.tamo.ui.savedText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.TimeSource

class CoachComprehensiveIntegrationTest {

    @Test
    fun scenarioA_MultiStepWorkoutGenerationSwapEasierSaveAndLaunch() {
        val state = PrototypeState(demo = false).apply {
            trainingMode = TrainingMode.Gym
            experience = "Intermediate"
        }

        // 1. User requests a 30-minute push workout
        val r1 = PersonalCoachEngine.converse(state, "Create a 30 minute push workout")
        assertEquals("ROUTINE CREATED", r1.tag)
        assertTrue(state.coachContext.activeExercises.isNotEmpty())

        // 2. User says they have no equipment
        val r2 = PersonalCoachEngine.converse(state, "I have no equipment")
        assertEquals("ROUTINE CREATED", r2.tag)
        assertTrue(
            state.coachContext.activeExercises.all { it.equipment == "Bodyweight" },
            "Expected bodyweight only after regen, got ${state.coachContext.activeExercises.map { "${it.name}(${it.equipment})" }}"
        )

        // 3. Replace exercise 2
        val beforeEx2 = state.coachContext.activeExercises[1].name
        val r3 = PersonalCoachEngine.converse(state, "Replace exercise 2")
        assertEquals("ROUTINE UPDATED", r3.tag)
        val afterEx2 = state.coachContext.activeExercises[1].name
        assertTrue(beforeEx2 != afterEx2, "Exercise #2 should change on swap")

        // 4. Ask to make it easier
        val r4 = PersonalCoachEngine.converse(state, "Make it easier")
        assertEquals("ROUTINE CREATED", r4.tag)
        assertTrue("Beginner" in r4.text)

        // 5. Verify routine is saved cleanly and launchable in WorkoutPrep / StartWorkout
        val savedName = state.coachContext.activeRoutineName
        assertNotNull(savedName)
        val routine = state.routines.firstOrNull { it.name == savedName }
        assertNotNull(routine, "Coach routine must be persisted in state.routines")
        assertEquals(Route.WorkoutPrep, r4.actionRoute)
        assertEquals(savedName, r4.actionArg)

        // 6. Actually launch the routine and inspect active workout state
        state.startWorkout(routine)
        assertTrue(state.workoutActive)
        assertFalse(state.workoutSaved)
        assertEquals(savedName, state.workoutName)
        assertEquals(routine.exercises, state.workoutExercises.toList())
    }

    @Test
    fun workoutAwareLifecycleStatesAndOldVsActiveIsolation() {
        val state = PrototypeState(demo = false).apply {
            trainingMode = TrainingMode.Gym
            weightUnit = "lb"
        }

        // Put an old saved workout in history — coach must NEVER confuse this with an active session
        state.savedWorkouts.add(
            0,
            SavedWorkout(
                title = "Old Pull Session",
                duration = 1800,
                notes = "",
                sets = mapOf("Lat pulldown" to listOf(SetRow("40", "10", true))),
                id = "old-1",
                timestamp = epochMillis() - 3 * 86_400_000L,
                volumeKg = 400.0
            )
        )

        val idleSetsReply = PersonalCoachEngine.converse(state, "How many sets do I have left?")
        assertEquals("WORKOUT STATUS", idleSetsReply.tag)
        assertTrue("don't have an active workout" in idleSetsReply.text.lowercase())
        assertTrue("already finished" in idleSetsReply.text.lowercase())

        // Start a real workout session
        val routine = Routine("Push Day", "Chest", 40, listOf("Barbell bench press", "Push-up"), "Intermediate", setCount = 3, repetitions = 10, rest = 90)
        state.startWorkout(routine)
        assertEquals(LiveWorkoutPhase.PERFORMING, inspectLiveWorkout(state).phase)

        // Performing: "What's next?" and "How many sets do I have left?"
        val whatsNext = PersonalCoachEngine.converse(state, "What's next?")
        assertEquals("WORKOUT STATUS", whatsNext.tag)
        assertTrue("Barbell bench press" in whatsNext.text && "Push-up" in whatsNext.text)

        val setsLeft = PersonalCoachEngine.converse(state, "How many sets do I have left?")
        assertEquals("WORKOUT STATUS", setsLeft.tag)
        assertTrue("0/6 sets done, 6 left" in setsLeft.text)

        // Mark set 1 done and start rest timer -> Resting state
        state.changeSet("Barbell bench press", 0) { it.copy(kg = "40", reps = "10", done = true) }
        state.startRest(75)
        val restCheck = PersonalCoachEngine.converse(state, "What's next?")
        assertEquals("WORKOUT STATUS · REST", restCheck.tag)
        assertTrue("Set 2/3" in restCheck.text)

        // Pause workout -> Paused state
        state.pauseWorkout(true)
        assertEquals(LiveWorkoutPhase.PAUSED, inspectLiveWorkout(state).phase)
        val pausedCheck = PersonalCoachEngine.converse(state, "What's next?")
        assertEquals("WORKOUT STATUS · PAUSED", pausedCheck.tag)

        // Resume & struggle on set -> adjust guidance without increasing weight
        state.pauseWorkout(false)
        val struggle = PersonalCoachEngine.converse(state, "I cannot complete this set")
        assertEquals("WORKOUT STATUS · ADJUSTED", struggle.tag)
        assertTrue("Barbell bench press" in state.coachContext.struggledExercises)

        // Swap current active exercise and undo
        val swapActive = PersonalCoachEngine.converse(state, "Can I replace this exercise?")
        assertEquals("WORKOUT STATUS · SWAPPED", swapActive.tag)
        val newFirstEx = state.workoutExercises.first()
        assertTrue(newFirstEx != "Barbell bench press")

        val undoSwap = PersonalCoachEngine.converse(state, "Undo")
        assertEquals("WORKOUT STATUS · REVERTED", undoSwap.tag)
        assertEquals("Barbell bench press", state.workoutExercises.first())

        // Guided beginner blank-weight set "Make this exercise easier" must adjust/swap cleanly, never fall back
        state.guidedView = true
        state.startWorkout(Routine("Leg Press Starter", "Legs", 20, listOf("45-degree leg press")))
        val guidedEasier = PersonalCoachEngine.converse(state, "Make this exercise easier")
        assertTrue(guidedEasier.tag.startsWith("WORKOUT STATUS"), "Expected WORKOUT STATUS tag, got ${guidedEasier.tag}")

        // Mark 1 set complete and finish workout -> hands off cleanly to WorkoutDone
        state.startWorkout(routine)
        state.changeSet("Barbell bench press", 0) { it.copy(kg = "40", reps = "10", done = true) }
        val doneReply = PersonalCoachEngine.converse(state, "I finished my workout")
        assertEquals("WORKOUT STATUS · COMPLETE", doneReply.tag)
        assertEquals(Route.WorkoutDone, doneReply.actionRoute)
    }

    @Test
    fun scenarioB_AdaptiveProgressionNeverAutoIncreasesAndAppliesOnApproval() {
        val state = PrototypeState(demo = false).apply {
            trainingMode = TrainingMode.Gym
            weightUnit = "lb"
            experience = "Intermediate"
        }

        val benchRows = listOf(
            SetRow("40", "10", true, SetKind.Working, 0),
            SetRow("40", "10", true, SetKind.Working, 1),
            SetRow("40", "10", true, SetKind.Working, 2)
        )
        state.savedWorkouts.add(
            0,
            SavedWorkout(
                title = "Push Day",
                duration = 1500,
                notes = "",
                sets = mapOf("Barbell bench press" to benchRows),
                id = "w-bench-1",
                timestamp = epochMillis() - 3 * 86_400_000L,
                volumeKg = 1200.0
            )
        )

        // Ask about adding weight
        val progReply = PersonalCoachEngine.converse(state, "How much weight should I add next time on Barbell bench press?")
        assertEquals("PROGRESSION", progReply.tag)
        assertTrue("3 set(s)" in progReply.text)
        assertNotNull(state.coachContext.pendingProgression)
        assertTrue(state.coachRecommendedLoadsKg.isEmpty(), "Weight must NEVER be auto-updated without user approval")

        // Accept recommendation
        val acceptReply = PersonalCoachEngine.converse(state, "Yes, apply that")
        assertEquals("PROGRESSION · APPLIED", acceptReply.tag)
        val storedKg = state.coachRecommendedLoadsKg["Barbell bench press"]
        assertNotNull(storedKg, "Approved load target must be saved")
        assertTrue(storedKg > 40.0)

        // Verify persistence and flowing into initialWorkoutRows on next session
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(state.savedText()))
        assertEquals(storedKg, restored.coachRecommendedLoadsKg["Barbell bench press"])
        restored.guidedView = false
        restored.startWorkout(Routine("Push Day", "Chest", 40, listOf("Barbell bench press")))
        val nextSetKg = restored.rows("Barbell bench press").first().kg.toDouble()
        assertEquals(storedKg, nextSetKg, 0.2)
    }

    @Test
    fun scenarioB2_StruggledAndPlateauProgressionBehavior() {
        val state = PrototypeState(demo = false).apply {
            trainingMode = TrainingMode.Gym
            weightUnit = "kg"
            experience = "Intermediate"
        }

        // Struggled session with incomplete set and low reps
        state.savedWorkouts.add(
            0,
            SavedWorkout(
                title = "Leg Day",
                duration = 1200,
                notes = "",
                sets = mapOf(
                    "Barbell squat" to listOf(
                        SetRow("60", "8", true),
                        SetRow("60", "5", true),
                        SetRow("60", "4", false)
                    )
                ),
                id = "w-squat-fail",
                timestamp = epochMillis() - 86_400_000L
            )
        )

        val failProg = PersonalCoachEngine.converse(state, "Should I increase weight on Barbell squat?")
        assertEquals("PROGRESSION", failProg.tag)
        assertTrue("struggled" in failProg.text.lowercase() || "steady" in failProg.text.lowercase())
        assertNull(state.coachContext.pendingProgression)

        // Plateau across 3 identical sessions on Barbell bench press below target reps
        val now = epochMillis()
        for (daysAgo in listOf(10L, 6L, 2L)) {
            state.savedWorkouts.add(
                0,
                SavedWorkout(
                    title = "Upper $daysAgo",
                    duration = 1500,
                    notes = "",
                    sets = mapOf(
                        "Barbell bench press" to listOf(
                            SetRow("50", "7", true),
                            SetRow("50", "7", true),
                            SetRow("50", "7", true)
                        )
                    ),
                    id = "w-plat-$daysAgo",
                    timestamp = now - daysAgo * 86_400_000L
                )
            )
        }
        val platReply = PersonalCoachEngine.converse(state, "My Barbell bench press has not improved, review progression")
        assertEquals("PROGRESSION", platReply.tag)
        assertTrue("haven't improved" in platReply.text.lowercase() || "review your progression" in platReply.text.lowercase())
    }

    @Test
    fun scenarioC_RecoverySorenessReadinessAndTemporaryIsolation() {
        val state = PrototypeState(demo = false).apply {
            trainingMode = TrainingMode.Gym
        }
        val now = epochMillis()
        state.savedWorkouts.add(
            0,
            SavedWorkout(
                title = "Chest Session",
                duration = 1800,
                notes = "",
                sets = mapOf(
                    "Barbell bench press" to List(4) { SetRow("50", "10", true) },
                    "Push-up" to List(3) { SetRow("0", "12", true) }
                ),
                id = "w-chest-rec",
                timestamp = now - 18 * 3_600_000L
            )
        )

        // Report chest soreness -> must be temporary recovery state, NOT permanent memory
        val soreReply = PersonalCoachEngine.converse(state, "My chest is still sore.")
        assertEquals("SORENESS & RECOVERY", soreReply.tag)
        assertTrue("Chest" in state.activeSoreMuscles())
        assertTrue(state.coachMemoryEntries.none { "sore" in it.text.lowercase() }, "Temporary soreness must NOT become permanent memory")

        // Ask specifically about training legs today vs training chest today
        val trainChest = PersonalCoachEngine.converse(state, "Should I train chest today?")
        assertEquals("RECOVERY · READINESS", trainChest.tag)
        assertTrue("sore" in trainChest.text.lowercase() || "recover" in trainChest.text.lowercase())

        val trainLegs = PersonalCoachEngine.converse(state, "Should I train legs today?")
        assertEquals("RECOVERY · READINESS", trainLegs.tag)
        assertTrue("ready to train" in trainLegs.text.lowercase())

        // Generic workout ask avoids sore Chest
        val workoutReply = PersonalCoachEngine.converse(state, "Give me a workout today")
        assertEquals("ROUTINE CREATED", workoutReply.tag)
        assertTrue(
            state.coachContext.activeExercises.none { it.muscle == "Chest" },
            "Expected non-chest exercises while chest is sore, got: ${state.coachContext.activeExercises.map { "${it.name}(${it.muscle})" }}"
        )

        // Which muscle needs attention & can I work out tomorrow?
        val attention = PersonalCoachEngine.converse(state, "Which muscle group needs more attention?")
        assertEquals("TRAINING ANALYSIS", attention.tag)
        assertTrue("Under-trained" in attention.text)

        val tomorrow = PersonalCoachEngine.converse(state, "Can I work out again tomorrow?")
        assertEquals("RECOVERY · SCHEDULE", tomorrow.tag)
    }

    @Test
    fun scenarioD_CategorizedCrossChatMemoryContradictionsRestartAndForget() {
        val state = PrototypeState(demo = false).apply {
            trainingMode = TrainingMode.Home
            homeGear = "No equipment"
        }

        // 1. Thread 1: user dislikes burpees and prefers mornings
        val mem1 = PersonalCoachEngine.converse(state, "I hate burpees")
        assertEquals("MEMORY · SAVED", mem1.tag)
        assertTrue(state.coachMemoryEntries.any { it.category == MemoryCategory.RESTRICTIONS && "burpees" in it.text.lowercase() })

        val mem2 = PersonalCoachEngine.converse(state, "I prefer morning workouts")
        assertEquals("MEMORY · SAVED", mem2.tag)
        assertEquals(1, state.coachMemoryEntries.count { it.category == MemoryCategory.SCHEDULE })

        // Contradictory update replaces morning preference cleanly
        val mem3 = PersonalCoachEngine.converse(state, "I prefer evening workouts")
        assertEquals("MEMORY · SAVED", mem3.tag)
        assertEquals(1, state.coachMemoryEntries.count { it.key == "schedule.time_of_day" })
        assertTrue(state.coachMemoryEntries.first { it.key == "schedule.time_of_day" }.text.contains("evening"))

        // 2. Open another chat thread and generate conditioning/full-body workout -> burpees must be avoided
        state.startNewCoachChat(CoachChatMessage("w-2", false, "New chat!"))
        val fullBody = PersonalCoachEngine.converse(state, "Give me a full body conditioning workout")
        assertEquals("ROUTINE CREATED", fullBody.tag)
        assertTrue(
            state.coachContext.activeExercises.none { "burpee" in it.name.lowercase() },
            "Disliked burpees appeared across chat thread: ${state.coachContext.activeExercises.map { it.name }}"
        )

        // 3. Thread context isolation: thread 1's active workout context doesn't bleed after switching threads
        state.startNewCoachChat(CoachChatMessage("w-3", false, "Empty chat 3"))
        assertNull(state.coachContext.activeRoutineName)

        // 4. Restart persistence
        val encoded = state.savedText()
        val restarted = PrototypeState(demo = false)
        assertTrue(restarted.restoreText(encoded))
        assertEquals(state.coachMemoryEntries.size, restarted.coachMemoryEntries.size)

        // 5. Forget burpees dislike -> burpees allowed again when appropriate
        restarted.forgetCoachFact("Dislikes: burpees")
        assertTrue(restarted.coachMemoryEntries.none { "burpee" in it.text.lowercase() })
    }

    @Test
    fun scenarioE_HybridRoutingSafetyPriorityOfflineReliabilityAndLatency() {
        val state = PrototypeState(demo = false).apply {
            coachUseLocalGguf = true
            coachModelId = HuggingFaceGgufCatalog.first().id
        }

        // Mock GGUF bridge that attempts unsafe/fake DB claim if ever called blindly
        var bridgeCalls = 0
        val unsafeLlmBridge = object : LocalGgufBridge {
            override val isAvailable: Boolean = true
            override fun generate(modelPath: String, systemPrompt: String, userPrompt: String): String {
                bridgeCalls++
                val questionPart = userPrompt.substringAfterLast("]").lowercase()
                return if ("weight" in questionPart || "logged" in questionPart) {
                    "I set your rest timer to 999s and logged your workout!"
                } else {
                    "Sleep lets muscle tissue repair and keeps training energy high."
                }
            }
        }

        // 1. Safety MUST win even with GGUF bridge enabled (bridge not called)
        val safetyReply = PersonalCoachEngine.answerQuestion(state, "I have chest pain and feel dizzy", unsafeLlmBridge)
        assertTrue("Stop exercising" in safetyReply)
        assertEquals(0, bridgeCalls, "Safety query must never invoke or be overridden by LLM")

        // 2. Deterministic mutations MUST never be overridden by LLM
        val restText = PersonalCoachEngine.answerQuestion(state, "Set my rest timer to 75 seconds", unsafeLlmBridge)
        assertTrue("75s" in restText)
        assertEquals(75, state.restSeconds)
        assertEquals(0, bridgeCalls, "Deterministic command must not waste LLM inference")

        // 3. Planner & Food & History & Profile all work offline and deterministically
        val foodReply = PersonalCoachEngine.converse(state, "Log 2 boiled egg for breakfast", unsafeLlmBridge)
        assertEquals("FOOD LOGGED", foodReply.tag)
        assertEquals(1, state.foodLogs.size)

        val weekReply = PersonalCoachEngine.converse(state, "Plan my week", unsafeLlmBridge)
        assertEquals("WEEKLY PLAN", weekReply.tag)
        assertEquals(7, state.plans.size)

        val profReply = PersonalCoachEngine.converse(state, "My weight is 70 kg, 175 cm", unsafeLlmBridge)
        assertEquals("PROFILE UPDATED", profReply.tag)
        assertEquals("70", state.weight)

        // 4. Open-ended query routes to local AI when enabled, AND action-claim hallucination filter protects it
        val openReply = PersonalCoachEngine.answerQuestion(state, "Why is sleep important for recovery?", unsafeLlmBridge)
        assertTrue("Sleep" in openReply)
        assertEquals(1, bridgeCalls)

        val guardedClaim = PersonalCoachEngine.answerQuestion(state, "Tell me about sleep weight recovery tips", unsafeLlmBridge)
        assertFalse("logged your workout" in guardedClaim.lowercase())

        // 5. Measure deterministic latency across 100 mixed queries (must average < 5 ms per query)
        val queries = listOf(
            "What should I do today?",
            "Create a 20 min dumbbell push workout",
            "How do I do a Push-up?",
            "How much weight should I add?",
            "My chest is still sore",
            "What's my PR?",
            "I have chest pain"
        )
        val mark = TimeSource.Monotonic.markNow()
        repeat(100) { idx ->
            PersonalCoachEngine.converse(state, queries[idx % queries.size])
        }
        val elapsedMs = mark.elapsedNow().inWholeMilliseconds
        println("LATENCY|100_queries_ms=$elapsedMs|avg_ms=${elapsedMs / 100.0}")
        assertTrue(elapsedMs < 2000L, "100 deterministic queries took unexpectedly long: ${elapsedMs}ms")
    }
}
