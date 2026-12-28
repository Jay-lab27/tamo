package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class PersonalCoachTest {
    @Test
    fun snapshotHandlesMissingAndImperialMetricsCleanly() {
        val blank = PrototypeState(false).apply { goals.clear() }
        val snapBlank = blank.coachSnapshot()
        assertNull(snapBlank.ageYears)
        assertNull(snapBlank.bmi)
        assertEquals(listOf("Age", "Height", "Weight", "Goals"), snapBlank.missingFields)

        val imperial = PrototypeState(false).apply {
            units = "Imperial"
            age = "30"
            height = "70"
            weight = "176"
            goals.add("Build strength")
        }
        val snap = imperial.coachSnapshot()
        assertEquals(30, snap.ageYears)
        assertNotNull(snap.heightCm)
        assertNotNull(snap.weightKg)
        assertNotNull(snap.bmi)
        assertTrue(snap.missingFields.isEmpty())
    }

    @Test
    fun beginnerRecommendationAdaptsToAgeWeightAndGoal() {
        val state = PrototypeState(false).apply {
            experience = "Beginner"
            trainingMode = TrainingMode.Home
            homeGear = "No equipment"
            preferredMinutes = 20
            age = "52"
            height = "168"
            weight = "92"
            goals.add("Manage weight")
        }
        val rec = PersonalCoachEngine.recommend(state)
        assertEquals("BEGINNER PLAN", rec.statusLabel)
        assertTrue(rec.warmupTip.contains("52"))
        assertTrue(rec.loadAndImpactTip.contains("low-impact", ignoreCase = true))
        assertTrue(rec.recoveryTip.contains("48 hours"))

        val prompt = CoachPromptBuilder.buildUserPrompt(state.coachSnapshot(), "How heavy should I start?")
        assertTrue(prompt.contains("Age: 52 years"))
        assertTrue(prompt.contains("How heavy should I start?"))
    }

    @Test
    fun localGgufBridgeOverridesWhenAvailableAndEnabled() {
        val state = PrototypeState(false).apply {
            coachUseLocalGguf = true
            coachModelId = "qwen2.5-0.5b-q4"
        }
        val fakeBridge = object : LocalGgufBridge {
            override val isAvailable: Boolean = true
            override fun generate(modelPath: String, systemPrompt: String, userPrompt: String): String {
                return "GGUF advice for $modelPath"
            }
        }
        val rec = PersonalCoachEngine.recommend(state, fakeBridge)
        assertEquals("TAMO AI", rec.engineLabel)
        assertTrue(rec.rationale.contains("qwen2.5-0.5b-instruct-q4_0.gguf"))
        assertTrue(HuggingFaceGgufCatalog.all { it.huggingFaceUrl.startsWith("https://huggingface.co/") })
    }
}
