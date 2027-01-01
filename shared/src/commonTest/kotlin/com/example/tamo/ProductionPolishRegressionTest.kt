package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class ProductionPolishRegressionTest {

    @Test
    fun devPreviewRouteRemovedAndCoreRoutesRemainAddressable() {
        assertTrue(Route.entries.none { it.name == "PreviewStates" })
        assertTrue(Route.Photos in Route.entries)
        assertTrue(Route.Compare in Route.entries)
        assertTrue(Route.Game in Route.entries)
    }

    @Test
    fun personalCoachHandlesCoreQueriesCleanlyAndQuicklyAfterRegexHoisting() {
        val state = PrototypeState(demo = false).apply {
            name = "Alex"
            weight = "70"
            height = "175"
            age = "25"
            units = "Metric"
            weightUnit = "lb"
            trainingMode = TrainingMode.Home
            homeGear = "Dumbbells"
            preferredMinutes = 25
            savedWorkouts += SavedWorkout(
                title = "Push Day",
                duration = 1800,
                notes = "",
                sets = mapOf("Barbell bench press" to listOf(SetRow("60", "8", true))),
                id = "w-polish-1",
                timestamp = 1_700_000_000_000L
            )
        }

        val prompts = listOf(
            "What is RPE?",
            "Build a 15 minute workout with no jumping",
            "How much weight did I lift on Barbell bench press?",
            "Set rest timer to 90s",
            "2 boiled eggs",
            "I weigh 72 kg",
            "What muscles does Push-up train?",
            "How many steps am I aiming for?",
            "Remember that I prefer morning workouts",
            "Edit my last Barbell bench press set to 62.5 kg"
        )

        val start = monotonicMillis()
        for (i in 0 until 10) {
            for (prompt in prompts) {
                val reply = PersonalCoachEngine.converse(state, prompt)
                assertTrue(reply.text.isNotBlank(), "Empty reply for $prompt")
            }
        }
        val elapsed = monotonicMillis() - start

        assertTrue(elapsed < 1000L, "Expected 100 precompiled-regex queries < 1000ms on host JVM, took ${elapsed}ms")
        assertEquals(90, state.restSeconds)
        assertEquals("72", state.weight)
        assertTrue(state.coachMemoryEntries.any { "morning" in it.text.lowercase() })
        val editedKg = state.savedWorkouts.first().sets["Barbell bench press"]?.first()?.kg?.toDoubleOrNull() ?: 0.0
        assertEquals(62.5, editedKg, 0.01)
    }

    @Test
    fun missingProgressPhotoLabelPreservesEmptyBitmapMapWithoutSubstitutingFakeData() {
        val state = PrototypeState(demo = false)
        state.photos += "restored-photo-missing-locally.jpg"
        assertNull(state.progressPhotos["restored-photo-missing-locally.jpg"])
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(state.savedText()))
        assertTrue("restored-photo-missing-locally.jpg" in restored.photos)
        assertNull(restored.progressPhotos["restored-photo-missing-locally.jpg"])
    }

    @Test
    fun onboardingWeightUnitSupportsKgOrLbWhileKeepingDefaultContract() {
        val s = PrototypeState(demo = false)
        assertEquals("lb", s.weightUnit)
        s.weightUnit = normalizeWeightUnit("kg")
        assertEquals("kg", s.weightUnit)
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(s.savedText()))
        assertEquals("kg", restored.weightUnit)
    }
}
