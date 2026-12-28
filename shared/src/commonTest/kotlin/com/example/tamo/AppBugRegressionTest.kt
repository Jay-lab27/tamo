package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class AppBugRegressionTest {
    @Test
    fun clockFormatsHoursCorrectlyAboveOneHour() {
        assertEquals("00:00", clock(0))
        assertEquals("01:05", clock(65))
        assertEquals("59:59", clock(3599))
        assertEquals("1:00:00", clock(3600))
        assertEquals("1:01:05", clock(3665))
        assertEquals("00:00", clock(-12))
    }

    @Test
    fun updateWorkoutRespectsWeightUnitAndBackdatedActivitySortsChronologically() {
        val s = PrototypeState(false).apply { weightUnit = "lb"; guidedView = false }
        s.startWorkout(DemoRoutines.first())
        s.changeSet("Barbell bench press", 0) { it.copy(kg = "40", reps = "10", done = true) }
        assertTrue(s.saveWorkout())
        val w = s.savedWorkouts.single()
        assertTrue(s.updateWorkout(w.id, "Push Edit", 1500, "lb check", w.timestamp, w.sets))
        assertTrue(s.sessions.single().value.endsWith("lb"), "Expected lb unit on edited session, got ${s.sessions.single().value}")

        val newerTs = epochMillis() - 60_000L
        val olderTs = epochMillis() - 7 * 86_400_000L
        assertTrue(s.saveActivity("Running", 1200, "3", timestamp = newerTs, fromTimer = false, entryId = "act-new"))
        assertTrue(s.saveActivity("Walking", 900, "1.5", timestamp = olderTs, fromTimer = false, entryId = "act-old"))
        val realOrder = s.sessions.filter { !it.sample }.map { it.id }
        val newIdx = realOrder.indexOf("act-new")
        val oldIdx = realOrder.indexOf("act-old")
        assertTrue(newIdx in 0 until oldIdx, "Backdated activity must not jump above newer activity: $realOrder")
    }

    @Test
    fun loadAndSecondsPrDetectionDetectsCarryWeightImprovement() {
        val carry = DemoExercises.first { it.name == "Farmer's carry" }
        val prior = SavedWorkout("Carry 1", 600, "", mapOf(carry.name to listOf(SetRow("20", "30", done = true))), "c1", 1000L)
        val s = PrototypeState(false).apply {
            savedWorkouts.add(prior)
            workoutExercises.clear()
            workoutExercises.add(carry.name)
            sets[carry.name] = listOf(SetRow("28", "30", done = true))
        }
        assertTrue(setsRowPrCheck(s, carry))
        val prs = s.detectPersonalRecords()
        assertTrue(prs.any { it.first == carry.displayName() }, "Heavier Farmer's carry weight must trigger PR: $prs")
    }

    private fun setsRowPrCheck(s: PrototypeState, ex: Exercise): Boolean =
        s.sets[ex.name]!!.single().isLivePrFor(ex, s.savedWorkouts)

    @Test
    fun setupWeekAssignmentsActivityGpsAndCoachPathSurviveStorageRestart() {
        val s = PrototypeState(false).apply {
            activityUsesGps = false
            setupWeekAssignments[1] = "Push Day"
            setupWeekAssignments[3] = "Pull Day"
            coachCustomGgufPath = "/storage/custom/model.gguf"
            heavyLifterTargetKg = 140.0
            earlyBirdStartHour = 6
            earlyBirdEndHour = 11
        }
        val restored = PrototypeState(false)
        assertTrue(restored.restoreText(s.savedText()))
        assertFalse(restored.activityUsesGps)
        assertEquals("Push Day", restored.setupWeekAssignments[1])
        assertEquals("Pull Day", restored.setupWeekAssignments[3])
        assertEquals("/storage/custom/model.gguf", restored.coachCustomGgufPath)
        assertEquals(140.0, restored.heavyLifterTargetKg)
        assertEquals(6, restored.earlyBirdStartHour)
        assertEquals(11, restored.earlyBirdEndHour)
    }

    @Test
    fun coachHardeningFixesQueryRoutingNegativeEditsUndoRowsAndGgufRec() {
        val s = PrototypeState(false).apply {
            coachUseLocalGguf = true
            guidedView = false
        }

        // 1. Incline / Knee push-up form & muscle questions go to FORM GUIDE / MUSCLES (fixing 4/1000 adversarial failures)
        assertEquals("FORM GUIDE", PersonalCoachEngine.converse(s, "How do I do Incline push-up properly?").tag)
        assertEquals("MUSCLES", PersonalCoachEngine.converse(s, "What muscles does Knee push-up work?").tag)
        assertEquals("PROGRESSION", PersonalCoachEngine.converse(s, "Can I do pushups on my knees?").tag)

        // 2. Reject negative Coach history edits while keeping weighted push-up edits supported
        s.savedWorkouts += SavedWorkout("Log", 600, "", mapOf(
            "Barbell bench press" to listOf(SetRow("60", "8", true)),
            "Push-up" to listOf(SetRow("0", "12", true))
        ), "w-edit", 1000L)
        PersonalCoachEngine.converse(s, "edit my last Barbell bench press set to -50 kg")
        assertEquals("60", s.savedWorkouts.first().sets["Barbell bench press"]!!.first().kg)
        PersonalCoachEngine.converse(s, "edit my last Push-up set to 15 kg")
        assertEquals("15", s.savedWorkouts.first().sets["Push-up"]!!.first().kg)

        // 3. Undo active swap preserves previously logged sets
        s.startWorkout(Routine("Push Day", "Upper", 30, listOf("Barbell bench press", "Push-up")))
        s.changeSet("Barbell bench press", 0) { it.copy(kg = "75", reps = "6", done = true) }
        val swapReply = PersonalCoachEngine.converse(s, "replace this exercise")
        assertTrue(swapReply.tag.contains("SWAPPED"))
        val undoReply = PersonalCoachEngine.converse(s, "undo")
        assertTrue(undoReply.tag.contains("REVERTED"))
        assertEquals("75", s.rows("Barbell bench press").first().kg)
        assertTrue(s.rows("Barbell bench press").first().done)

        // 4. LocalGgufBridge availability reflected in CoachRecommendation
        val mockBridge = object : LocalGgufBridge {
            override val isAvailable: Boolean = true
            override fun generate(modelPath: String, systemPrompt: String, userPrompt: String): String? = null
        }
        val rec = PersonalCoachEngine.recommend(s, mockBridge)
        assertEquals("TAMO AI", rec.engineLabel)
    }

    @Test
    fun folkloreBossVictoryWithPriorTrainingUnlocksDawnBringer() {
        val s = PrototypeState(false)
        s.savedWorkouts += SavedWorkout("Warmup", 600, "", mapOf("Push-up" to listOf(SetRow("0", "10", true))), "w1", epochMillis())
        s.gameBosses = 1
        s.evaluateAchievements("folklore")
        assertTrue("hidden_dawn_bringer" in s.unlockedAchievements)
    }
}
