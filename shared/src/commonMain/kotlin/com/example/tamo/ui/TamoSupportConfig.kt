@file:Suppress("DEPRECATION")

package com.example.tamo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.tamo.getPlatform

/**
 * Verified developer support, email feedback, and website configuration for TAMO.
 * Mirrors HARI's verified GitHub (`Jay-lab27`) website & `bitdevwork@gmail.com` ecosystem
 * while remaining Play Store compliant and offline-first.
 */
object TamoSupportConfig {
    const val APP_NAME = "TAMO"
    const val APP_VERSION = "0.12.0"
    const val APP_BUILD = 14
    const val APP_VERSION_DISPLAY = "0.12.0 (14)"
    const val PACKAGE_ID = "dev.jwyet.tamo"
    const val DEVELOPER_HANDLE = "jwyetdev"
    const val DEVELOPER_ORG = "BitDevWork"
    const val DEVELOPER_DISPLAY = "jwyetdev · BitDevWork"
    const val SUPPORT_EMAIL = "bitdevwork@gmail.com"
    const val TAMO_WEBSITE = "https://jay-lab27.github.io/tamo/"
    const val TAMO_WEBSITE_HOST = "jay-lab27.github.io/tamo"
    const val PRIVACY_POLICY_URL = "https://jay-lab27.github.io/tamo/privacy-policy.html"
    const val DEVELOPER_WEBSITE = "https://jay-lab27.github.io/"
    const val DEVELOPER_WEBSITE_HOST = "jay-lab27.github.io"
    val FEEDBACK_CATEGORIES = listOf("Design", "Bug", "Idea", "Workout / GPS", "Game")
    val GAME_FEEDBACK_CATEGORIES = listOf("Gameplay", "Bug", "Balance", "Controls", "Visuals")
}

fun encodeMailtoComponent(value: String): String = buildString {
    value.encodeToByteArray().forEach { byte ->
        val b = byte.toInt() and 0xFF
        val ch = b.toChar()
        if (ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' || ch in listOf('-', '_', '.', '~')) {
            append(ch)
        } else {
            append('%')
            append(b.toString(16).uppercase().padStart(2, '0'))
        }
    }
}

fun validateDeveloperWebsiteUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    require(trimmed.startsWith("https://")) { "Developer website must use https://" }
    require(!trimmed.contains('\r') && !trimmed.contains('\n') && !trimmed.contains('@')) {
        "Developer website URL contains invalid characters"
    }
    return trimmed
}

fun buildFeedbackSubject(category: String, appArea: String = TamoSupportConfig.APP_NAME): String {
    val cleanArea = appArea.trim().ifBlank { TamoSupportConfig.APP_NAME }.uppercase()
    val cleanCat = category.trim().ifBlank { "General" }
    return "[$cleanArea FEEDBACK] $cleanCat"
}

fun buildFeedbackEmailBody(
    message: String,
    category: String,
    platformName: String = "",
    includeDeviceMeta: Boolean = true,
    appArea: String = TamoSupportConfig.APP_NAME
): String = buildString {
    val cleanMessage = message.trim()
    if (cleanMessage.isNotBlank()) {
        appendLine(cleanMessage)
    } else {
        appendLine("Describe your feedback, bug steps, or suggestion here:")
    }
    if (includeDeviceMeta) {
        appendLine()
        appendLine("---")
        appendLine("App: ${TamoSupportConfig.APP_NAME} ${TamoSupportConfig.APP_VERSION_DISPLAY} (${TamoSupportConfig.PACKAGE_ID})")
        appendLine("Area: ${appArea.trim().ifBlank { TamoSupportConfig.APP_NAME }}")
        appendLine("Category: ${category.trim().ifBlank { "General" }}")
        if (platformName.isNotBlank()) {
            appendLine("Platform: ${platformName.trim()}")
        }
    }
}.trimEnd()

fun buildFeedbackClipboardText(
    category: String,
    message: String,
    platformName: String = "",
    includeDeviceMeta: Boolean = true,
    appArea: String = TamoSupportConfig.APP_NAME
): String {
    val subject = buildFeedbackSubject(category, appArea)
    val body = buildFeedbackEmailBody(message, category, platformName, includeDeviceMeta, appArea)
    return "$subject\nTo: ${TamoSupportConfig.SUPPORT_EMAIL}\n\n$body"
}

fun buildFeedbackMailtoUri(
    category: String,
    message: String,
    platformName: String = "",
    includeDeviceMeta: Boolean = true,
    appArea: String = TamoSupportConfig.APP_NAME
): String {
    val subject = encodeMailtoComponent(buildFeedbackSubject(category, appArea))
    val body = encodeMailtoComponent(
        buildFeedbackEmailBody(message, category, platformName, includeDeviceMeta, appArea)
    )
    return "mailto:${TamoSupportConfig.SUPPORT_EMAIL}?subject=$subject&body=$body"
}

internal fun launchWebsiteUrl(
    url: String,
    label: String,
    uriHandler: UriHandler,
    clipboard: ClipboardManager,
    onMessage: (String) -> Unit
) {
    val safeUrl = validateDeveloperWebsiteUrl(url)
    val opened = runCatching { uriHandler.openUri(safeUrl) }.isSuccess
    if (opened) {
        onMessage("Opening $label")
    } else {
        clipboard.setText(AnnotatedString(safeUrl))
        onMessage("URL copied: $safeUrl")
    }
}

internal fun launchTamoWebsite(
    uriHandler: UriHandler,
    clipboard: ClipboardManager,
    onMessage: (String) -> Unit
) = launchWebsiteUrl(TamoSupportConfig.TAMO_WEBSITE, "TAMO website", uriHandler, clipboard, onMessage)

internal fun launchDeveloperWebsite(
    uriHandler: UriHandler,
    clipboard: ClipboardManager,
    onMessage: (String) -> Unit
) = launchWebsiteUrl(TamoSupportConfig.DEVELOPER_WEBSITE, "developer website", uriHandler, clipboard, onMessage)

internal fun launchFeedbackEmail(
    uriHandler: UriHandler,
    clipboard: ClipboardManager,
    category: String,
    message: String,
    platformName: String,
    includeDeviceMeta: Boolean = true,
    appArea: String = TamoSupportConfig.APP_NAME,
    onMessage: (String) -> Unit
): Boolean {
    val mailto = buildFeedbackMailtoUri(category, message, platformName, includeDeviceMeta, appArea)
    val opened = runCatching { uriHandler.openUri(mailto) }.isSuccess
    if (opened) {
        onMessage("Email composer opened")
    } else {
        clipboard.setText(
            AnnotatedString(
                buildFeedbackClipboardText(category, message, platformName, includeDeviceMeta, appArea)
            )
        )
        onMessage("No email app found — feedback copied")
    }
    return opened
}

/**
 * HARI-inspired Feedback & Developer Website modal rendered in TAMO's Nothing OS design language.
 * Reused in both the main TAMO top AppBar and the Bukang-Liwayway game settings screen.
 */
@Composable
fun TamoFeedbackWebsiteDialog(
    darkSurface: Boolean = false,
    appArea: String = TamoSupportConfig.APP_NAME,
    onOpenFeedbackForm: (() -> Unit)? = null,
    onOpenAbout: (() -> Unit)? = null,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val platformName = remember { getPlatform().name }
    val type = LocalTamoType.current

    val containerBg = if (darkSurface) Color(0xFF0E0E11) else MaterialTheme.colorScheme.surfaceContainer
    val cardBg = if (darkSurface) Color(0xFF17171C) else MaterialTheme.colorScheme.surfaceContainerLow
    val borderColor = if (darkSurface) Color(0xFF2D2D35) else MaterialTheme.colorScheme.outlineVariant
    val primaryInk = if (darkSurface) Color(0xFFF5F5F7) else MaterialTheme.colorScheme.onSurface
    val mutedInk = if (darkSurface) Color(0xFF9E9EA6) else MaterialTheme.colorScheme.onSurfaceVariant
    val accentRedInk = if (darkSurface) Color(0xFFFF6668) else signalInk()

    var showInlineComposer by remember { mutableStateOf(false) }
    var inlineCategory by remember { mutableStateOf(if (appArea.contains("GAME", ignoreCase = true)) "Gameplay" else "Bug") }
    var inlineMessage by remember { mutableStateOf("") }
    var localStatus by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 420.dp)
                .clip(IndustrialShape)
                .background(containerBg)
                .border(1.dp, borderColor, IndustrialShape)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header (matches HARI SupportCreatorDialog structure in Nothing OS style)
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cardBg)
                        .border(1.dp, borderColor, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Tamaraw(Modifier.size(28.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(Signal))
                        Text(
                            "FEEDBACK & PROJECT INFO",
                            fontFamily = type.mono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            color = accentRedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        TamoSupportConfig.APP_NAME,
                        fontFamily = type.heading,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryInk
                    )
                    Text(
                        "v${TamoSupportConfig.APP_VERSION} · ${TamoSupportConfig.DEVELOPER_DISPLAY}",
                        fontFamily = type.mono,
                        fontSize = 10.sp,
                        color = mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Glyph("close", Modifier.size(18.dp), primaryInk)
                }
            }

            HorizontalDivider(color = borderColor.copy(alpha = 0.7f))

            // Option 1: In-app structured Feedback (just like HARI Feedback action)
            SupportOptionRow(
                icon = "feedback",
                title = if (onOpenFeedbackForm != null) "Send Feedback" else "Write Feedback",
                subtitle = if (onOpenFeedbackForm != null) {
                    "Report a bug, suggest a feature, or tag Workout / Game"
                } else {
                    "Compose quick bug report or gameplay note right here"
                },
                accentTint = accentRedInk,
                cardBg = cardBg,
                borderColor = borderColor,
                primaryInk = primaryInk,
                mutedInk = mutedInk
            ) {
                if (onOpenFeedbackForm != null) {
                    onDismiss()
                    onOpenFeedbackForm()
                } else {
                    showInlineComposer = !showInlineComposer
                }
            }

            // Expandable inline composer when invoked from inside Game overlay
            AnimatedVisibility(visible = showInlineComposer) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBg)
                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val cats = if (appArea.contains("GAME", ignoreCase = true)) {
                        TamoSupportConfig.GAME_FEEDBACK_CATEGORIES
                    } else {
                        TamoSupportConfig.FEEDBACK_CATEGORIES
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cats.forEach { cat ->
                            val selected = inlineCategory == cat
                            Box(
                                Modifier
                                    .heightIn(min = 34.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) Signal else containerBg)
                                    .border(1.dp, if (selected) Signal else borderColor, CircleShape)
                                    .clickable { inlineCategory = cat }
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    cat,
                                    fontFamily = type.mono,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else primaryInk
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = inlineMessage,
                        onValueChange = { inlineMessage = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                        label = { Text("Feedback note", color = mutedInk) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = primaryInk,
                            unfocusedTextColor = primaryInk,
                            focusedBorderColor = Signal,
                            unfocusedBorderColor = borderColor
                        )
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val ok = launchFeedbackEmail(
                                    uriHandler = uriHandler,
                                    clipboard = clipboard,
                                    category = inlineCategory,
                                    message = inlineMessage,
                                    platformName = platformName,
                                    includeDeviceMeta = true,
                                    appArea = appArea
                                ) { msg ->
                                    localStatus = msg
                                    onNotify(msg)
                                }
                                if (ok) onDismiss()
                            },
                            enabled = inlineMessage.isNotBlank(),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Signal,
                                contentColor = Color.White,
                                disabledContainerColor = borderColor,
                                disabledContentColor = mutedInk
                            )
                        ) {
                            Text("EMAIL", fontFamily = type.mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(
                                    AnnotatedString(
                                        buildFeedbackClipboardText(
                                            inlineCategory,
                                            inlineMessage,
                                            platformName,
                                            includeDeviceMeta = true,
                                            appArea = appArea
                                        )
                                    )
                                )
                                localStatus = "Feedback copied to clipboard"
                                onNotify(localStatus)
                            },
                            enabled = inlineMessage.isNotBlank(),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, borderColor),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryInk)
                        ) {
                            Text("COPY", fontFamily = type.mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Option 2: Direct Email to BitDevWork
            SupportOptionRow(
                icon = "mail",
                title = "Email Developer",
                subtitle = "${TamoSupportConfig.SUPPORT_EMAIL} · Opens mail client",
                accentTint = primaryInk,
                cardBg = cardBg,
                borderColor = borderColor,
                primaryInk = primaryInk,
                mutedInk = mutedInk
            ) {
                val ok = launchFeedbackEmail(
                    uriHandler = uriHandler,
                    clipboard = clipboard,
                    category = if (appArea.contains("GAME", ignoreCase = true)) "Folklore Game" else "General",
                    message = "",
                    platformName = platformName,
                    includeDeviceMeta = true,
                    appArea = appArea
                ) { msg ->
                    localStatus = msg
                    onNotify(msg)
                }
                if (ok && onOpenFeedbackForm != null) onDismiss()
            }

            if (localStatus.isNotBlank()) {
                Text(
                    localStatus,
                    fontFamily = type.mono,
                    fontSize = 11.sp,
                    color = accentRedInk
                )
            }

            // Prominent TAMO Website CTA (matches HARI SupportCreatorDialog "Visit project website")
            Button(
                onClick = {
                    launchTamoWebsite(uriHandler, clipboard) { msg ->
                        localStatus = msg
                        onNotify(msg)
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Signal, contentColor = Color.White),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
            ) {
                Glyph("globe", Modifier.size(18.dp), Color.White)
                Spacer(Modifier.width(8.dp))
                Text(
                    "VISIT TAMO WEBSITE",
                    fontFamily = type.mono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    TamoSupportConfig.TAMO_WEBSITE,
                    fontFamily = type.mono,
                    fontSize = 10.5.sp,
                    color = mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onOpenAbout != null) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenAbout()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            "About & Privacy →",
                            fontFamily = type.mono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SupportOptionRow(
    icon: String,
    title: String,
    subtitle: String,
    accentTint: Color,
    cardBg: Color,
    borderColor: Color,
    primaryInk: Color,
    mutedInk: Color,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentTint.copy(alpha = 0.12f))
                .border(1.dp, accentTint.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Glyph(icon, Modifier.size(19.dp), accentTint)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = primaryInk)
            Text(subtitle, fontSize = 12.sp, lineHeight = 16.sp, color = mutedInk)
        }
        Glyph("chevron", Modifier.size(16.dp), mutedInk)
    }
}
