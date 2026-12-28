package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class SupportConfigTest {

    @Test
    fun verifiedSupportEmailAndDeveloperWebsiteAreConfigured() {
        assertEquals("bitdevwork@gmail.com", TamoSupportConfig.SUPPORT_EMAIL)
        assertEquals("https://jay-lab27.github.io/tamo/", TamoSupportConfig.TAMO_WEBSITE)
        assertEquals("https://jay-lab27.github.io/tamo/privacy-policy.html", TamoSupportConfig.PRIVACY_POLICY_URL)
        assertEquals("https://jay-lab27.github.io/", TamoSupportConfig.DEVELOPER_WEBSITE)
        assertEquals("https://jay-lab27.github.io/tamo/", validateDeveloperWebsiteUrl("  https://jay-lab27.github.io/tamo/  "))
        assertEquals("dev.jwyet.tamo", TamoSupportConfig.PACKAGE_ID)
    }

    @Test
    fun websiteUrlValidatorRejectsUnsafeSchemesAndControlCharacters() {
        assertFailsWith<IllegalArgumentException> { validateDeveloperWebsiteUrl("http://jay-lab27.github.io/") }
        assertFailsWith<IllegalArgumentException> { validateDeveloperWebsiteUrl("javascript:alert(1)") }
        assertFailsWith<IllegalArgumentException> { validateDeveloperWebsiteUrl("https://user@jay-lab27.github.io/") }
        assertFailsWith<IllegalArgumentException> { validateDeveloperWebsiteUrl("https://jay-lab27.github.io/\r\nbad") }
    }

    @Test
    fun feedbackMailtoUriEncodesSubjectAndBodySafely() {
        val uri = buildFeedbackMailtoUri(
            category = "Workout / GPS",
            message = "Route map pause & resume worked well!\nLine 2",
            platformName = "Android 15",
            includeDeviceMeta = true,
            appArea = "TAMO"
        )
        assertTrue(uri.startsWith("mailto:bitdevwork@gmail.com?subject="))
        assertTrue(uri.contains("subject=%5BTAMO%20FEEDBACK%5D%20Workout%20%2F%20GPS"))
        assertTrue(uri.contains("Line%202"))
        assertTrue(uri.contains("Android%2015"))
        assertFalse(uri.contains('\n'))
        assertFalse(uri.contains('\r'))
    }

    @Test
    fun gameFeedbackRespectsMetaToggleAndBuildsClipboardSummary() {
        assertEquals("[TAMO GAME FEEDBACK] Balance", buildFeedbackSubject("Balance", "TAMO GAME"))

        val withoutMeta = buildFeedbackEmailBody(
            message = "Bakunawa wave feels balanced.",
            category = "Balance",
            platformName = "Android",
            includeDeviceMeta = false,
            appArea = "TAMO GAME"
        )
        assertEquals("Bakunawa wave feels balanced.", withoutMeta)

        val clipboard = buildFeedbackClipboardText(
            category = "Bug",
            message = "Test note",
            platformName = "Android",
            includeDeviceMeta = true
        )
        assertTrue(clipboard.contains("[TAMO FEEDBACK] Bug"))
        assertTrue(clipboard.contains("To: bitdevwork@gmail.com"))
        assertTrue(clipboard.contains("0.12.0 (14)"))
    }
}
