package com.example.tamo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppPermission(
    val title: String,
    val detail: String,
    val icon: String
) {
    Camera(
        title = "Camera",
        detail = "Take progress photos and FLEX mirror cards.",
        icon = "camera"
    ),
    Gallery(
        title = "Photos & gallery",
        detail = "Import gym photos and save FLEX cards to Pictures.",
        icon = "share"
    ),
    Location(
        title = "Location & GPS",
        detail = "Track outdoor runs, walks, rides, and hiking elevation.",
        icon = "map"
    ),
    ActivitySteps(
        title = "Motion & steps",
        detail = "Count daily steps automatically with device sensors.",
        icon = "move"
    ),
    Notifications(
        title = "Notifications",
        detail = "Deliver training reminders, rest alerts, and milestones.",
        icon = "bell"
    )
}

@Stable
internal interface AppPermissionController {
    val supported: Boolean
    val granted: Map<AppPermission, Boolean>
    fun isGranted(permission: AppPermission): Boolean = granted[permission] == true
    val grantedCount: Int get() = AppPermission.entries.count { isGranted(it) }
    val missingCount: Int get() = AppPermission.entries.size - grantedCount
    val allGranted: Boolean get() = missingCount == 0
    fun request(permission: AppPermission)
    fun requestAll()
    fun openAppSettings()
    fun refresh()
}

internal object NoOpAppPermissionController : AppPermissionController {
    override val supported: Boolean = false
    override val granted: Map<AppPermission, Boolean> = emptyMap()
    override fun request(permission: AppPermission) = Unit
    override fun requestAll() = Unit
    override fun openAppSettings() = Unit
    override fun refresh() = Unit
}

internal val LocalAppPermissions = staticCompositionLocalOf<AppPermissionController> { NoOpAppPermissionController }

@Composable
internal expect fun rememberAppPermissionController(): AppPermissionController

internal fun permissionSummaryLabel(controller: AppPermissionController): String {
    if (!controller.supported) return "Managed by system"
    val total = AppPermission.entries.size
    val granted = controller.grantedCount
    return if (granted >= total) {
        "All $total permissions granted"
    } else {
        "$granted / $total granted · Camera, Gallery, Location"
    }
}

@Composable
internal fun AppPermissionsSection(
    permissions: AppPermissionController,
    compact: Boolean = false,
    onDone: (() -> Unit)? = null
) {
    val mono = LocalTamoType.current.mono
    val accent = flexAccentFill()
    val grantedGreen = Color(0xFF4ADE80)
    val total = AppPermission.entries.size
    val grantedNow = permissions.grantedCount

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (permissions.allGranted) grantedGreen else accent)
                )
                Text(
                    if (permissions.allGranted) "ALL PERMISSIONS ACTIVE" else "DEVICE PERMISSIONS · $grantedNow/$total",
                    fontFamily = mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    color = if (permissions.allGranted) grantedGreen else signalInk()
                )
            }
            if (permissions.supported && !permissions.allGranted) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
                        .clickable { permissions.requestAll() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        "ALLOW ALL",
                        fontFamily = mono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = signalInk()
                    )
                }
            }
        }

        GroupedPanel {
            AppPermission.entries.forEachIndexed { idx, perm ->
                val isAllowed = permissions.isGranted(perm)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = permissions.supported && !isAllowed) {
                            permissions.request(perm)
                        }
                        .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isAllowed) grantedGreen.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .border(
                                1.dp,
                                if (isAllowed) grantedGreen.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Glyph(
                            perm.icon,
                            Modifier.size(17.dp),
                            if (isAllowed) grantedGreen else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            perm.title,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            perm.detail,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isAllowed) {
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(grantedGreen.copy(alpha = 0.14f))
                                .border(1.dp, grantedGreen.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "ALLOWED",
                                fontFamily = mono,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = grantedGreen
                            )
                        }
                    } else if (permissions.supported) {
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .border(1.dp, accent.copy(alpha = 0.55f), CircleShape)
                                .clickable { permissions.request(perm) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "ALLOW",
                                fontFamily = mono,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = signalInk()
                            )
                        }
                    }
                }
                if (idx < AppPermission.entries.lastIndex) {
                    HorizontalDivider(
                        Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }

        if (permissions.supported) {
            if (!permissions.allGranted) {
                Primary("Allow all permissions", signal = true) {
                    permissions.requestAll()
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Secondary("Open app settings", Modifier.weight(1f)) {
                    permissions.openAppSettings()
                }
                if (onDone != null) {
                    Secondary(if (permissions.allGranted) "Continue" else "Not now", Modifier.weight(1f)) {
                        onDone()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppPermissionsPromptSheet(
    permissions: AppPermissionController,
    onDismiss: () -> Unit
) {
    LaunchedEffect(permissions.allGranted) {
        if (permissions.allGranted) onDismiss()
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Heading(
                "Enable TAMO access.",
                "Allow camera, gallery, location, steps, and alerts so every feature works seamlessly offline on your device."
            )
            AppPermissionsSection(
                permissions = permissions,
                compact = true,
                onDone = onDismiss
            )
        }
    }
}
