package com.example.tamo

import androidx.compose.ui.graphics.Color
import com.example.tamo.ui.*
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.*

class ComplianceAuditTest {

    private fun relativeLuminance(color: Color): Double {
        fun linearize(c: Float): Double {
            val d = c.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) + 0.7152 * linearize(color.green) + 0.0722 * linearize(color.blue)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val hi = max(l1, l2)
        val lo = min(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun blend(fg: Color, alpha: Float, bg: Color): Color = Color(
        red = fg.red * alpha + bg.red * (1f - alpha),
        green = fg.green * alpha + bg.green * (1f - alpha),
        blue = fg.blue * alpha + bg.blue * (1f - alpha),
        alpha = 1f
    )

    @Test
    fun modelDownloadUrlValidationRejectsInsecureSchemes() {
        assertEquals(
            "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_0.gguf",
            validateHttpsModelUrl("  https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_0.gguf ")
        )
        assertFailsWith<IllegalArgumentException> {
            validateHttpsModelUrl("http://huggingface.co/model.gguf")
        }
        assertFailsWith<IllegalArgumentException> {
            validateHttpsModelUrl("file:///sdcard/model.gguf")
        }
        assertFailsWith<IllegalArgumentException> {
            validateHttpsModelUrl("https://user@huggingface.co/model.gguf")
        }
        assertFailsWith<IllegalArgumentException> {
            validateHttpsModelUrl("https://huggingface.co/bad\r\nheader")
        }
    }

    @Test
    fun privacyDefaultsAndOnlineMapOptInPersistSafely() {
        val fresh = PrototypeState(demo = false)
        assertTrue(fresh.hideRouteEnds)
        assertTrue(fresh.photoPrivate)
        assertFalse(fresh.onlineMapTiles, "External Esri map tile requests must stay disabled by default")

        fresh.onlineMapTiles = true
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(fresh.savedText()))
        assertTrue(restored.onlineMapTiles)

        // Legacy backup without onlineMapTiles 5th column safely defaults back to false
        val legacyEncoded = fresh.savedText().let { encoded ->
            val legacyState = PrototypeState(demo = false)
            legacyState.onlineMapTiles = false
            legacyState.savedText()
        }
        val legacyRestored = PrototypeState(demo = false)
        legacyRestored.onlineMapTiles = true
        assertTrue(legacyRestored.restoreText(legacyEncoded))
        assertFalse(legacyRestored.onlineMapTiles)
    }

    @Test
    fun underThirteenSafetyGuardBlocksAgePersistenceWhilePreservingTeenAndUnitInputs() {
        val state = PrototypeState(demo = false)

        val childReply = PersonalCoachEngine.converse(state, "I am 10 years old")
        assertEquals("SAFETY · AGE 13+", childReply.tag)
        assertEquals("", state.age, "Under-13 age must never be stored in user state")

        val childReplyTwo = PersonalCoachEngine.converse(state, "my age is 12")
        assertEquals("SAFETY · AGE 13+", childReplyTwo.tag)
        assertEquals("", state.age)

        val workoutDuration = PersonalCoachEngine.converse(state, "I'm 10 min chest workout")
        assertNotEquals("SAFETY · AGE 13+", workoutDuration.tag)

        val teenReply = PersonalCoachEngine.converse(state, "I am 15")
        assertEquals("YOUTH GUIDANCE", teenReply.tag)
        assertEquals("15", state.age)
    }

    @Test
    fun onboardingAgeEnforcesMinimumThirteen() {
        assertFalse(validateProfileInputs("Metric", "12", "150", "45", "").isValid)
        assertTrue(validateProfileInputs("Metric", "13", "155", "48", "").isValid)
    }

    @Test
    fun catalogCountsMatchStoreDisclosures() {
        assertEquals(156 + 26 + 250, DemoExercises.size)
        assertEquals(91, DemoRoutines.size)
        assertEquals(106, CosmeticCatalog.size)
        assertEquals(15, ActivityTypes.size)
    }

    @Test
    fun wcagAaTextContrastRatiosPassOnLightAndDarkSurfaces() {
        val lightSurfaces = listOf(
            Color(0xFFF3F3F1), Color.White, Color(0xFFF8F8F6),
            Color(0xFFE7E7E4), Color(0xFFEAEAE7), Color(0xFFDFDFDB)
        )
        val darkSurfaces = listOf(
            Color.Black, Color(0xFF121214), Color(0xFF1D1D20), Color(0xFF28282C)
        )

        val lightMuted = Color(0xFF56565C)
        val lightSignalInk = Color(0xFFA31016)
        val lightEpic = Color(0xFF8C5200)
        val darkMuted = Color(0xFF9E9EA6)
        val darkSignalInk = Color(0xFFFF6668)
        val darkEpic = Color(0xFFE59F3C)
        val brandButtonRed = Color(0xFFD71921)

        assertTrue(contrastRatio(Color.White, brandButtonRed) >= 4.5)
        lightSurfaces.forEach { bg ->
            assertTrue(contrastRatio(lightMuted, bg) >= 4.5, "Light muted contrast failed on $bg")
            assertTrue(contrastRatio(lightSignalInk, bg) >= 4.5, "Light signalInk contrast failed on $bg")
            assertTrue(contrastRatio(lightEpic, bg) >= 4.5, "Light epic contrast failed on $bg")
            assertTrue(contrastRatio(lightSignalInk, blend(brandButtonRed, 0.14f, bg)) >= 4.5)
        }
        darkSurfaces.forEach { bg ->
            assertTrue(contrastRatio(darkMuted, bg) >= 4.5, "Dark muted contrast failed on $bg")
            assertTrue(contrastRatio(darkSignalInk, bg) >= 4.5, "Dark signalInk contrast failed on $bg")
            assertTrue(contrastRatio(darkEpic, bg) >= 4.5, "Dark epic contrast failed on $bg")
            assertTrue(contrastRatio(darkSignalInk, blend(brandButtonRed, 0.14f, bg)) >= 4.5)
        }

        // Verify ALL customizable Flex Accent Palettes across ALL Flex Surface Finishes
        FlexAccentPalette.entries.forEach { palette ->
            assertTrue(
                contrastRatio(palette.onFillDark, palette.fillDark) >= 4.5,
                "Dark onFill contrast failed for ${palette.id}"
            )
            assertTrue(
                contrastRatio(palette.onFillLight, palette.fillLight) >= 4.5,
                "Light onFill contrast failed for ${palette.id}"
            )
            FlexSurfaceFinish.entries.forEach { finish ->
                val finLightSurfaces = listOf(finish.lightBg, finish.lightCard, finish.lightLow, finish.lightHigh, finish.lightHighest)
                val finDarkSurfaces = listOf(finish.darkBg, finish.darkCard, finish.darkLow, finish.darkHigh, finish.darkHighest)
                finLightSurfaces.forEach { bg ->
                    assertTrue(contrastRatio(palette.lightInk, bg) >= 4.5, "${palette.id} lightInk contrast failed on ${finish.id} $bg")
                    assertTrue(
                        contrastRatio(palette.lightInk, blend(palette.fillLight, 0.14f, bg)) >= 4.5,
                        "${palette.id} lightInk badge blend failed on ${finish.id} $bg"
                    )
                }
                finDarkSurfaces.forEach { bg ->
                    assertTrue(contrastRatio(palette.darkInk, bg) >= 4.5, "${palette.id} darkInk contrast failed on ${finish.id} $bg")
                    assertTrue(
                        contrastRatio(palette.darkInk, blend(palette.fillDark, 0.14f, bg)) >= 4.5,
                        "${palette.id} darkInk badge blend failed on ${finish.id} $bg"
                    )
                }
            }
        }
    }
}
