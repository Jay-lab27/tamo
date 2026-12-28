package com.example.tamo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import com.example.tamo.character.*
import org.jetbrains.compose.resources.painterResource
import tamo.shared.generated.resources.Res
import tamo.shared.generated.resources.sample_gym
import kotlin.math.*

val Signal = Color(0xFFD71921)
val IndustrialShape = RoundedCornerShape(18.dp)
val TileShape = RoundedCornerShape(14.dp)
val LocalReducedMotion = staticCompositionLocalOf { false }

/** Crisp non-bouncy press scale feedback that honors Reduced Motion. */
@Composable
fun Modifier.tamoPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.98f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduced) pressedScale else 1f,
        animationSpec = tween(TamoMotion.duration(TamoMotion.FastMs, reduced), easing = TamoMotion.Easing),
        label = "press_scale"
    )
    return if (reduced) this else graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Theme-aware signal red that maintains >= 4.5:1 text/icon contrast on both dark and light surfaces. */
@Composable
fun signalInk(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFFF6668) else Color(0xFFA31016)

@Composable
fun SamplePhoto(
    modifier: Modifier = Modifier,
    colorFilter: ColorFilter? = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
) {
    Image(painterResource(Res.drawable.sample_gym),
        contentDescription="Sample gym photograph by Victor Freitas on Unsplash",
        modifier=modifier,contentScale=ContentScale.Crop,
        colorFilter=colorFilter)
}

@Composable
fun Kicker(text: String, modifier: Modifier = Modifier, red: Boolean = false) {
    val accentColor = signalInk()
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if(red) Box(Modifier.size(5.dp).clip(CircleShape).background(accentColor))
        Text(text.uppercase(), fontSize = 10.sp, letterSpacing = 1.4.sp,
            fontFamily = LocalTamoType.current.mono, color = if(red) accentColor else LocalContentColor.current)
    }
}
@Composable
fun Heading(title: String, subtitle: String = "") {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontFamily=LocalTamoType.current.heading, fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp)
        if(subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable
fun Section(title: String, action: String = "", index: String = "", onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp).heightIn(min = 32.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (index.isNotBlank()) {
                Text(
                    index,
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold,
                    color = signalInk()
                )
            } else {
                Box(Modifier.size(3.dp, 13.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            }
            Text(title, fontFamily=LocalTamoType.current.heading, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if(action.isNotBlank()) {
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .tamoPressScale(interaction)
                    .clip(CircleShape)
                    .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Button, onClick = onAction)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.clip(CircleShape).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(action.uppercase(), fontFamily = LocalTamoType.current.mono, fontSize = 9.5.sp, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
@Composable
fun Primary(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, signal: Boolean = false, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 48.dp).tamoPressScale(interaction, enabled), enabled = enabled,
        interactionSource = interaction,
        shape = CircleShape, contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        colors=ButtonDefaults.buttonColors(containerColor=if(signal)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,contentColor=if(signal)MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.surface)) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp)
    }
}
@Composable
fun Secondary(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    OutlinedButton(onClick, modifier.fillMaxWidth().heightIn(min = 48.dp).tamoPressScale(interaction, enabled), enabled=enabled,
        interactionSource = interaction,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, contentColor = MaterialTheme.colorScheme.onSurface)) {
        Text(text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
    }
}
@Composable
fun Panel(modifier: Modifier = Modifier, dark: Boolean = false, accent: Boolean = false, compact: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val useDarkSurface = dark && isDarkTheme
    val bg = if (useDarkSurface) Color(0xFF141417) else MaterialTheme.colorScheme.surfaceContainer
    val reduced = LocalReducedMotion.current
    val targetBorder = when {
        accent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
        useDarkSurface -> Color(0xFF2A2A32)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
    }
    val border by animateColorAsState(targetBorder, tween(TamoMotion.duration(TamoMotion.FastMs, reduced)), label = "panel_border")
    val contentColor = if (useDarkSurface) Color(0xFFF5F5F7) else MaterialTheme.colorScheme.onSurface
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(
            modifier.fillMaxWidth().clip(IndustrialShape).background(bg).border(1.dp, border, IndustrialShape)
                .padding(if (compact) 14.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
            content = content
        )
    }
}
@Composable
fun GroupedPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(IndustrialShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, IndustrialShape),
        content = content
    )
}
@Composable
fun CompactRow(title: String, detail: String = "", icon: String = "arrow", trailing: String = "", divider: Boolean = true, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Glyph(icon, Modifier.size(17.dp), MaterialTheme.colorScheme.onSurface)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                if(detail.isNotBlank()) Text(detail, fontSize = 11.5.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if(trailing.isNotBlank()) RowValue(trailing)
            Glyph("chevron", Modifier.size(14.dp), MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if(divider) HorizontalDivider(Modifier.padding(start = 62.dp, end = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    }
}
@Composable
fun BentoTile(
    title: String,
    subtitle: String = "",
    icon: String,
    badge: String = "",
    accent: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val useDarkAccent = accent && isDarkTheme
    val bg = if(useDarkAccent) Color(0xFF141417) else MaterialTheme.colorScheme.surfaceContainerLow
    val border = if(accent) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
    val fg = if(useDarkAccent) Color(0xFFF5F5F7) else MaterialTheme.colorScheme.onSurface
    val subFg = if(useDarkAccent) Color(0xFFA0A0A8) else MaterialTheme.colorScheme.onSurfaceVariant
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier.heightIn(min = 112.dp).tamoPressScale(interaction).clip(IndustrialShape).background(bg).border(1.dp, border, IndustrialShape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(11.dp))
                    .background(if(useDarkAccent) Color(0xFF222228) else MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, if(useDarkAccent) Color(0xFF34343C) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Glyph(icon, Modifier.size(18.dp), fg)
            }
            if(badge.isNotBlank()) {
                Text(badge.uppercase(), fontFamily = LocalTamoType.current.mono, fontSize = 9.sp, letterSpacing = 1.sp, color = if(accent) signalInk() else subFg)
            } else {
                Box(Modifier.size(5.dp).clip(CircleShape).background(if(accent) signalInk() else MaterialTheme.colorScheme.outlineVariant))
            }
        }
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontFamily = LocalTamoType.current.heading, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fg)
            if(subtitle.isNotBlank()) Text(subtitle, fontSize = 11.5.sp, lineHeight = 15.sp, color = subFg)
        }
    }
}
@Composable
fun Stat(value: String, label: String, unit: String = "", modifier: Modifier = Modifier, large: Boolean = false) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Kicker(label)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontFamily = LocalTamoType.current.heading, fontWeight = FontWeight.Bold, fontSize = if(large) 34.sp else 25.sp, letterSpacing = (-0.8).sp, style = TextStyle(fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            if(unit.isNotBlank()) Text(" $unit", modifier = Modifier.padding(bottom = 3.dp), fontFamily = LocalTamoType.current.body, fontSize = 12.sp, maxLines = 1, color = LocalContentColor.current.copy(alpha = .75f))
        }
    }
}
@Composable
fun StatPair(a: String, al: String, b: String, bl: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Stat(a, al, modifier = Modifier.weight(1f)); Stat(b, bl, modifier = Modifier.weight(1f))
    }
}
@Composable
fun Progress(value: Float, modifier: Modifier = Modifier) {
    val clamped = value.coerceIn(0f, 1f)
    val animated by animateFloatAsState(clamped, tween(TamoMotion.duration(240, LocalReducedMotion.current), easing = TamoMotion.Easing))
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val fillColor = MaterialTheme.colorScheme.primary
    Canvas(modifier.fillMaxWidth().height(8.dp).semantics { contentDescription = "Progress ${(clamped * 100).toInt()}%" }) {
        val h = 4.dp.toPx()
        val y = (size.height - h) / 2f
        drawRoundRect(trackColor, Offset(0f, y), Size(size.width, h), CornerRadius(h / 2f))
        val activeW = (size.width * animated).coerceAtLeast(if(animated > 0f) h else 0f)
        if(activeW > 0f) {
            drawRoundRect(fillColor, Offset(0f, y), Size(activeW, h), CornerRadius(h / 2f))
            drawCircle(fillColor, radius = 3.5.dp.toPx(), center = Offset(activeW.coerceIn(3.5.dp.toPx(), size.width - 3.5.dp.toPx()), size.height / 2f))
        }
    }
}

/** Nothing-OS segmented circular dot ring gauge for steps, weekly split, or rest timers. */
@Composable
fun DotRingGauge(
    progress: Float,
    modifier: Modifier = Modifier,
    dotCount: Int = 24,
    activeColor: Color = Signal,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(TamoMotion.duration(360, LocalReducedMotion.current), easing = TamoMotion.Easing),
        label = "ring_gauge"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    Box(modifier.semantics { contentDescription = "Gauge ${(clamped * 100).toInt()} percent" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = (size.minDimension / 2f) - 5.dp.toPx()
            val c = Offset(size.width / 2f, size.height / 2f)
            val litCount = (animated * dotCount).roundToInt().coerceIn(0, dotCount)
            for (i in 0 until dotCount) {
                val angleDeg = -90.0 + (360.0 / dotCount) * i
                val rad = angleDeg * PI / 180.0
                val pt = Offset(c.x + (r * cos(rad)).toFloat(), c.y + (r * sin(rad)).toFloat())
                val isLit = i < litCount
                drawCircle(
                    color = if (isLit) activeColor else trackColor,
                    radius = if (isLit) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    center = pt
                )
            }
        }
        content()
    }
}

/** Subtle 5-dot matrix pulse indicator for loading or on-device AI thinking. */
@Composable
fun TamoPulseLoader(modifier: Modifier = Modifier, dotColor: Color = signalInk()) {
    val reduced = LocalReducedMotion.current
    val phase = if (reduced) 0f else {
        rememberInfiniteTransition(label = "pulse_loader").animateFloat(
            initialValue = 0f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "phase"
        ).value
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(5) { idx ->
            val dist = if (reduced) 1f else abs(phase - idx).coerceAtMost(2f)
            val alpha = if (reduced) 0.7f else (1f - dist * 0.38f).coerceIn(0.22f, 1f)
            Box(Modifier.size(5.dp).clip(CircleShape).background(dotColor.copy(alpha = alpha)))
        }
    }
}

/** Horizontal dot-matrix separator matching Nothing OS card rhythm. */
@Composable
fun DotDivider(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    Canvas(modifier.fillMaxWidth().height(4.dp)) {
        val step = 7.dp.toPx()
        val cy = size.height / 2f
        var x = 2.dp.toPx()
        while (x < size.width) {
            drawCircle(color, 1.dp.toPx(), Offset(x, cy))
            x += step
        }
    }
}

/** Chronological vertical rail row used in Recent Feeds, History & Prep sequences. */
@Composable
fun TimelineRow(
    title: String,
    subtitle: String = "",
    trailing: String = "",
    highlight: Boolean = false,
    isLast: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val railColor = MaterialTheme.colorScheme.outlineVariant
    val nodeColor = if (highlight) Signal else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier
            .fillMaxWidth()
            .tamoPressScale(interaction)
            .clip(TileShape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(20.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawLine(railColor, Offset(cx, 0f), Offset(cx, cy - 6.dp.toPx()), 1.dp.toPx())
                if (!isLast) {
                    drawLine(railColor, Offset(cx, cy + 6.dp.toPx()), Offset(cx, size.height), 1.dp.toPx())
                }
                if (highlight) {
                    drawCircle(nodeColor.copy(alpha = 0.25f), 7.dp.toPx(), Offset(cx, cy))
                    drawCircle(nodeColor, 3.5.dp.toPx(), Offset(cx, cy))
                } else {
                    drawCircle(nodeColor, 3.5.dp.toPx(), Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        Row(
            Modifier
                .weight(1f)
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) Text(subtitle, fontSize = 11.5.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (trailing.isNotBlank()) RowValue(trailing)
            Glyph("chevron", Modifier.size(14.dp), MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun MenuRow(title: String, detail: String = "", icon: String = "arrow", trailing: String = "", onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().tamoPressScale(interaction).clip(TileShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, TileShape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Glyph(icon, Modifier.size(19.dp), MaterialTheme.colorScheme.onSurface)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if(detail.isNotBlank()) Text(detail, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if(trailing.isNotBlank()) RowValue(trailing)
        Glyph("chevron", Modifier.size(15.dp), MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RowValue(value:String) {
    Text(value,fontFamily=LocalTamoType.current.mono,fontSize=11.sp,style=TextStyle(fontFeatureSettings="tnum"),color=MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Crisp precision geometric switch inspired by Nothing OS. */
@Composable
fun NothingSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val dur = TamoMotion.duration(160, reduced)
    val trackColor by animateColorAsState(
        targetValue = if (checked) Signal else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(dur, easing = TamoMotion.Easing),
        label = "sw_track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) Signal else MaterialTheme.colorScheme.outline,
        animationSpec = tween(dur, easing = TamoMotion.Easing),
        label = "sw_border"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        animationSpec = tween(dur, easing = TamoMotion.Easing),
        label = "sw_thumb"
    )
    Box(
        modifier
            .width(46.dp)
            .height(26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (checked) Color.White else MaterialTheme.colorScheme.onSurface),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(if (checked) Signal else MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        }
    }
}

/** Custom geometric selection indicator replacing generic Material Checkbox / RadioButton. */
@Composable
fun NothingCheckIndicator(selected: Boolean, multi: Boolean = false) {
    val reduced = LocalReducedMotion.current
    val dur = TamoMotion.duration(140, reduced)
    val shape = if (multi) RoundedCornerShape(6.dp) else CircleShape
    val bg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        tween(dur),
        label = "chk_bg"
    )
    val border by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        tween(dur),
        label = "chk_border"
    )
    Box(
        Modifier.size(22.dp).clip(shape).background(bg).border(1.5.dp, border, shape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            if (multi) {
                Glyph("check", Modifier.size(13.dp), Color.White)
            } else {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White))
            }
        }
    }
}

@Composable
fun ToggleRow(title: String, checked: Boolean, detail: String = "", onChange: (Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val reduced = LocalReducedMotion.current
    val border by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.48f) else MaterialTheme.colorScheme.outlineVariant,
        tween(TamoMotion.duration(TamoMotion.FastMs, reduced)),
        label = "toggle_border"
    )
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(TileShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, border, TileShape)
            .toggleable(checked, role = Role.Switch) { next ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onChange(next)
            }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if(detail.isNotBlank()) Text(detail, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        NothingSwitch(checked)
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item -> ChipPill(item, selected == item) { onSelect(item) } }
    }
}
@Composable
fun ChipStrip(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item -> ChipPill(item, selected == item) { onSelect(item) } }
    }
}
@Composable
fun ChipPill(label: String, isSelected: Boolean, onClick: () -> Unit) {
    val reduced = LocalReducedMotion.current
    val dur = TamoMotion.duration(TamoMotion.FastMs, reduced)
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if(isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainerLow, tween(dur), label = "chip_bg")
    val border by animateColorAsState(if(isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant, tween(dur), label = "chip_border")
    val fg by animateColorAsState(if(isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface, tween(dur), label = "chip_fg")
    Box(
        Modifier.heightIn(min = 48.dp).tamoPressScale(interaction).clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if(isSelected) Box(Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            Text(label, fontSize = 12.sp, fontWeight = if(isSelected) FontWeight.SemiBold else FontWeight.Normal, color = fg)
        }
    }
}
@Composable
fun Field(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    isError: Boolean = false,
    supportingText: String = "",
    onValue: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = singleLine,
        maxLines = maxLines,
        isError = isError,
        supportingText = if (supportingText.isNotBlank()) { { Text(supportingText, fontSize = 11.5.sp) } } else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
}
@Composable
fun Empty(title: String, detail: String, action: String = "", onAction: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().clip(IndustrialShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, IndustrialShape).padding(horizontal = 20.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Tamaraw(Modifier.size(74.dp), quiet = true)
        DotLabel(title.uppercase(), color = MaterialTheme.colorScheme.onSurface)
        Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, textAlign = TextAlign.Center)
        if(action.isNotBlank()) Secondary(action, onClick = onAction)
    }
}
@Composable
fun Avatar(look: CharacterAppearance, height: Dp = 180.dp, modifier: Modifier = Modifier, idle: Boolean = false,
    motion: com.example.tamo.character.CharacterMotion? = null, interactive: Boolean = false) {
    val density = LocalDensity.current
    val targetHeightPx = with(density) { height.toPx() }
    val scale = (targetHeightPx / CharacterPixelHeight).toInt().coerceAtLeast(1)
    val renderedHeightPx = CharacterPixelHeight * scale
    val fitScale = if (renderedHeightPx > targetHeightPx && targetHeightPx > 0f) targetHeightPx / renderedHeightPx else 1f
    Box(modifier.fillMaxWidth().height(height).clipToBounds(), contentAlignment = Alignment.Center) {
        if(idle || motion != null || interactive) com.example.tamo.character.CharacterScene(look, Modifier.fillMaxSize(),
            motion = motion ?: if(com.example.tamo.character.LocalCharacterCelebrating.current)com.example.tamo.character.CharacterMotion.Celebrate else com.example.tamo.character.CharacterMotion.Idle, interactive = interactive)
        else CharacterPreview(look, Modifier.graphicsLayer { scaleX = fitScale; scaleY = fitScale }, pixelsPerUnit = scale)
    }
}

private val TamarawPixels = listOf(
    "##..............##",
    ".##............##.",
    "..###........###..",
    "...############...",
    "....##########....",
    "...############...",
    "..##############..",
    "..##..######..##..",
    "......######......",
    ".....########.....",
    "......######......",
    ".......####.......",
    ".......####......."
)

/** TAMO's tamaraw mark: compact horns, broad brow and a tapered muzzle. */
@Composable
fun Tamaraw(modifier: Modifier = Modifier, quiet: Boolean = false) {
    val ink = if(quiet) MaterialTheme.colorScheme.onSurfaceVariant else LocalContentColor.current
    Canvas(modifier.semantics { contentDescription = "TAMO tamaraw mascot" }) {
        val u=min(size.width/18,size.height/15)
        val left=(size.width-18*u)/2
        TamarawPixels.forEachIndexed { y,row -> row.forEachIndexed { x,c -> if(c=='#') drawRect(ink,Offset(left+x*u,y*u),Size(u+.15f,u+.15f)) } }
        if(!quiet) drawRect(Signal,Offset(left+8*u,14*u),Size(2*u,u))
    }
}

@Composable
internal fun TamarawDotMatrix(modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val inactiveInk = ink.copy(alpha = 0.18f)
    Canvas(modifier) {
        val columns = 28
        val rows = 19
        val pitch = min(size.width / columns, size.height / rows)
        val left = (size.width - (columns - 1) * pitch) / 2f
        val top = (size.height - (rows - 1) * pitch) / 2f
        val markLeft = (columns - TamarawPixels.first().length) / 2
        val markTop = (rows - 15) / 2

        for (row in 0 until rows) {
            val maskRow = TamarawPixels.getOrNull(row - markTop)
            for (column in 0 until columns) {
                val markColumn = column - markLeft
                val isMuzzle = row == markTop + 14 && markColumn in 8..9
                val isLit = maskRow?.getOrNull(markColumn) == '#'
                val color = when {
                    isMuzzle -> Signal
                    isLit -> ink
                    else -> inactiveInk
                }
                drawCircle(color, pitch * if (isLit || isMuzzle) 0.38f else 0.12f,
                    Offset(left + column * pitch, top + row * pitch))
            }
        }
    }
}

@Composable
fun Glyph(name: String, modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u=size.minDimension/24f
        val stroke=Stroke(1.65f*u, cap=StrokeCap.Round, join=StrokeJoin.Round)
        fun line(a:Float,b:Float,c:Float,d:Float) = drawLine(color, Offset(a*u,b*u), Offset(c*u,d*u),1.65f*u,StrokeCap.Round)
        fun rect(x:Float,y:Float,w:Float,h:Float) = drawRoundRect(color,Offset(x*u,y*u),Size(w*u,h*u),CornerRadius(1.2f*u),style=stroke)
        fun circle(x:Float,y:Float,r:Float) = drawCircle(color,r*u,Offset(x*u,y*u),style=stroke)
        when(name) {
            "home" -> { val p=Path().apply { moveTo(3*u,10*u);lineTo(12*u,3*u);lineTo(21*u,10*u);lineTo(21*u,21*u);lineTo(15*u,21*u);lineTo(15*u,14*u);lineTo(9*u,14*u);lineTo(9*u,21*u);lineTo(3*u,21*u);close() };drawPath(p,color,style=stroke) }
            "coach" -> { val p=Path().apply { moveTo(4*u,5*u);lineTo(20*u,5*u);lineTo(20*u,16*u);lineTo(10*u,16*u);lineTo(5*u,20*u);lineTo(5*u,16*u);lineTo(4*u,16*u);close() };drawPath(p,color,style=stroke);drawCircle(color,1.1f*u,Offset(9*u,10.5f*u));drawCircle(color,1.1f*u,Offset(12*u,10.5f*u));drawCircle(color,1.1f*u,Offset(15*u,10.5f*u)) }
            "train","weight" -> { rect(5f,6f,3f,12f);rect(16f,6f,3f,12f);line(8f,12f,16f,12f);line(2f,9f,2f,15f);line(22f,9f,22f,15f) }
            "move","route" -> { circle(5f,18f,2f);circle(19f,6f,2f);val p=Path().apply {moveTo(7*u,18*u);cubicTo(24*u,18*u,0f,6*u,17*u,6*u)};drawPath(p,color,style=stroke) }
            "stats" -> { line(4f,20f,4f,12f);line(12f,20f,12f,5f);line(20f,20f,20f,9f) }
            "you","profile" -> { circle(12f,7f,4f);val p=Path().apply{moveTo(4*u,21*u);cubicTo(4*u,11*u,20*u,11*u,20*u,21*u)};drawPath(p,color,style=stroke) }
            "settings" -> { circle(12f,12f,4f);circle(12f,12f,8f);for(i in 0..7){val a=i*PI/4;line((12+8*cos(a)).toFloat(),(12+8*sin(a)).toFloat(),(12+10*cos(a)).toFloat(),(12+10*sin(a)).toFloat())} }
            "back" -> {line(19f,12f,5f,12f);line(5f,12f,11f,6f);line(5f,12f,11f,18f)}
            "forward" -> {line(4f,12f,20f,12f);line(14f,6f,20f,12f);line(14f,18f,20f,12f)}
            "book" -> {
                val p=Path().apply {
                    moveTo(12*u,6*u);cubicTo(9*u,3*u,5*u,3*u,2*u,4*u)
                    lineTo(2*u,19*u);cubicTo(6*u,18*u,9*u,19*u,12*u,21*u)
                    cubicTo(15*u,19*u,18*u,18*u,22*u,19*u);lineTo(22*u,4*u)
                    cubicTo(19*u,3*u,15*u,3*u,12*u,6*u);lineTo(12*u,21*u)
                }
                drawPath(p,color,style=stroke)
            }
            "clipboard" -> {
                rect(4f,5f,16f,17f);rect(9f,2f,6f,5f)
                line(7f,17f,11f,13f);line(11f,13f,14f,15f);line(14f,15f,18f,10f)
                line(15f,10f,18f,10f);line(18f,10f,18f,13f)
            }
            "chevron","arrow" -> {line(9f,5f,16f,12f);line(16f,12f,9f,19f)}
            "plus" -> {line(12f,4f,12f,20f);line(4f,12f,20f,12f)}
            "close" -> {line(6f,6f,18f,18f);line(6f,18f,18f,6f)}
            "check" -> {line(4f,12f,10f,18f);line(10f,18f,21f,5f)}
            "play" -> {val p=Path().apply{moveTo(7*u,4*u);lineTo(21*u,12*u);lineTo(7*u,20*u);close()};drawPath(p,color)}
            "pause" -> {rect(6f,4f,3f,16f);rect(15f,4f,3f,16f)}
            "calendar" -> {rect(3f,5f,18f,16f);line(3f,10f,21f,10f);line(8f,3f,8f,7f);line(16f,3f,16f,7f)}
            "clock" -> {circle(12f,12f,9f);line(12f,6f,12f,12f);line(12f,12f,16f,14f)}
            "map" -> {val p=Path().apply{moveTo(3*u,5*u);lineTo(9*u,3*u);lineTo(15*u,6*u);lineTo(21*u,3*u);lineTo(21*u,19*u);lineTo(15*u,22*u);lineTo(9*u,19*u);lineTo(3*u,21*u);close()};drawPath(p,color,style=stroke);line(9f,3f,9f,19f);line(15f,6f,15f,22f)}
            "award","level" -> {circle(12f,9f,6f);line(8f,14f,6f,22f);line(16f,14f,18f,22f);line(6f,22f,12f,19f);line(12f,19f,18f,22f)}
            "shirt" -> {val p=Path().apply{moveTo(8*u,4*u);lineTo(4*u,6*u);lineTo(1*u,12*u);lineTo(6*u,14*u);lineTo(6*u,21*u);lineTo(18*u,21*u);lineTo(18*u,14*u);lineTo(23*u,12*u);lineTo(20*u,6*u);lineTo(16*u,4*u);cubicTo(16*u,9*u,8*u,9*u,8*u,4*u)};drawPath(p,color,style=stroke)}
            "camera" -> {rect(3f,6f,18f,15f);rect(8f,3f,8f,3f);circle(12f,13f,4f)}
            "share" -> {circle(5f,12f,3f);circle(19f,5f,3f);circle(19f,19f,3f);line(8f,11f,16f,6f);line(8f,13f,16f,18f)}
            "heart" -> {val p=Path().apply{moveTo(12*u,21*u);cubicTo(-6*u,8*u,7*u,-2*u,12*u,7*u);cubicTo(17*u,-2*u,30*u,8*u,12*u,21*u)};drawPath(p,color,style=stroke)}
            "cycle" -> {circle(5f,17f,4f);circle(19f,17f,4f);line(5f,17f,10f,7f);line(10f,7f,19f,17f);line(5f,17f,15f,17f);line(15f,17f,18f,4f);line(16f,4f,20f,4f)}
            "lock" -> {rect(5f,10f,14f,12f);val p=Path().apply{moveTo(8*u,10*u);lineTo(8*u,6*u);cubicTo(8*u,0f,16*u,0f,16*u,6*u);lineTo(16*u,10*u)};drawPath(p,color,style=stroke)}
            "bell" -> {val p=Path().apply{moveTo(4*u,18*u);lineTo(6*u,15*u);lineTo(6*u,9*u);cubicTo(6*u,1*u,18*u,1*u,18*u,9*u);lineTo(18*u,15*u);lineTo(20*u,18*u);close()};drawPath(p,color,style=stroke);line(10f,21f,14f,21f)}
            "flame" -> {val p=Path().apply{moveTo(12*u,2*u);cubicTo(17*u,7*u,19*u,11*u,19*u,14.5f*u);cubicTo(19*u,18.6f*u,15.9f*u,21.5f*u,12*u,21.5f*u);cubicTo(8.1f*u,21.5f*u,5*u,18.6f*u,5*u,14.5f*u);cubicTo(5*u,12*u,6.4f*u,9.5f*u,8.5f*u,7.5f*u);cubicTo(8.5f*u,10*u,10*u,11*u,10.5f*u,11*u);cubicTo(10.5f*u,8*u,11.5f*u,5*u,12*u,2*u);close()};drawPath(p,color,style=stroke)}
            "trophy" -> {val p=Path().apply{moveTo(7*u,4*u);lineTo(17*u,4*u);lineTo(16*u,11*u);cubicTo(16*u,13.8f*u,14.2f*u,15.5f*u,12*u,15.5f*u);cubicTo(9.8f*u,15.5f*u,8*u,13.8f*u,8*u,11*u);close()};drawPath(p,color,style=stroke);line(7f,6f,4f,6f);line(4f,6f,4f,10f);line(4f,10f,8f,11f);line(17f,6f,20f,6f);line(20f,6f,20f,10f);line(20f,10f,16f,11f);line(12f,15.5f,12f,20f);line(8f,20f,16f,20f)}
            "target" -> {circle(12f,12f,9f);circle(12f,12f,5f);drawCircle(color,1.8f*u,Offset(12*u,12*u))}
            "bolt" -> {val p=Path().apply{moveTo(13*u,2*u);lineTo(5*u,13*u);lineTo(11*u,13*u);lineTo(10*u,22*u);lineTo(19*u,10*u);lineTo(13*u,10*u);close()};drawPath(p,color,style=stroke)}
            "secret" -> {val p=Path().apply{moveTo(2*u,12*u);cubicTo(5.5f*u,6.5f*u,18.5f*u,6.5f*u,22*u,12*u);cubicTo(18.5f*u,17.5f*u,5.5f*u,17.5f*u,2*u,12*u);close()};drawPath(p,color,style=stroke);circle(12f,12f,2.8f)}
            "feedback" -> {
                val bubble = Path().apply {
                    moveTo(20*u, 11*u); lineTo(20*u, 15.5f*u)
                    cubicTo(20*u, 17*u, 18.8f*u, 18*u, 17.3f*u, 18*u)
                    lineTo(8*u, 18*u); lineTo(4*u, 21.5f*u); lineTo(4*u, 6.7f*u)
                    cubicTo(4*u, 5.2f*u, 5.2f*u, 4*u, 6.7f*u, 4*u)
                    lineTo(13*u, 4*u)
                }
                drawPath(bubble, color, style = stroke)
                line(12.5f, 11.5f, 19.5f, 4.5f)
                line(17f, 4.2f, 19.8f, 7f)
                line(11.5f, 12.5f, 13.5f, 12f)
            }
            "globe" -> {
                circle(12f, 12f, 9f)
                line(3.3f, 12f, 20.7f, 12f)
                drawOval(color, Offset(8f * u, 3f * u), Size(8f * u, 18f * u), style = stroke)
            }
            "mail" -> {
                rect(3f, 5f, 18f, 14f)
                val flap = Path().apply { moveTo(3.5f*u, 6.5f*u); lineTo(12*u, 13*u); lineTo(20.5f*u, 6.5f*u) }
                drawPath(flap, color, style = stroke)
            }
            "external" -> {
                val box = Path().apply {
                    moveTo(18*u, 13.5f*u); lineTo(18*u, 19*u); lineTo(5*u, 19*u); lineTo(5*u, 6*u); lineTo(10.5f*u, 6*u)
                }
                drawPath(box, color, style = stroke)
                line(13f, 11f, 20f, 4f); line(15f, 4f, 20f, 4f); line(20f, 4f, 20f, 9f)
            }
            else -> {rect(4f,4f,16f,16f);line(8f,9f,16f,9f);line(8f,14f,14f,14f)}
        }
    }
}
@Composable
fun IconAction(name: String, label: String, onClick: () -> Unit) {
    IconButton(onClick, modifier = Modifier.semantics { contentDescription = label }) { Glyph(name, Modifier.size(23.dp)) }
}

@Composable
fun RouteMap(modifier: Modifier = Modifier, expanded: Boolean = false) {
    val grid=MaterialTheme.colorScheme.outlineVariant
    val bg=MaterialTheme.colorScheme.surfaceContainer
    Canvas(modifier.fillMaxWidth().height(if(expanded) 360.dp else 200.dp).clip(IndustrialShape).background(bg).border(1.dp, grid, IndustrialShape).semantics { contentDescription = "Illustrative offline route map, demonstration only" }) {
        val w=size.width;val h=size.height
        val step = 18.dp.toPx()
        var gx = step
        while(gx < w) {
            var gy = step
            while(gy < h) {
                drawCircle(grid.copy(alpha = 0.65f), 1.3.dp.toPx(), Offset(gx, gy))
                gy += step
            }
            gx += step
        }
        val p=Path().apply {moveTo(w*.18f,h*.74f);lineTo(w*.36f,h*.69f);lineTo(w*.32f,h*.33f);lineTo(w*.73f,h*.24f);lineTo(w*.8f,h*.65f);lineTo(w*.64f,h*.7f);lineTo(w*.68f,h*.39f);lineTo(w*.22f,h*.45f)}
        drawPath(p,Signal,style=Stroke(4.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
        drawCircle(Signal.copy(alpha = 0.25f), 13.dp.toPx(), Offset(w*.18f, h*.74f))
        drawCircle(Color.White, 6.dp.toPx(), Offset(w*.18f, h*.74f))
        drawCircle(Signal, 3.5.dp.toPx(), Offset(w*.18f, h*.74f))
        drawCircle(Signal, 5.dp.toPx(), Offset(w*.22f, h*.45f))
    }
}
@Composable
fun MiniChart(values: List<Float> = listOf(.25f,.43f,.34f,.65f,.55f,.82f,.94f), bars: Boolean = false, modifier: Modifier = Modifier) {
    val grid=MaterialTheme.colorScheme.outlineVariant
    val dotGrid=LocalContentColor.current.copy(alpha = 0.16f)
    val reduced = LocalReducedMotion.current
    var revealed by remember(values, bars) { mutableStateOf(reduced) }
    LaunchedEffect(values, bars) { revealed = true }
    val sweep by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(TamoMotion.duration(380, reduced), easing = TamoMotion.Easing),
        label = "chart_sweep"
    )
    Canvas(modifier.fillMaxWidth().height(140.dp).semantics { contentDescription = "Demonstration chart with ${values.size} values" }) {
        for(i in 0..3) {
            val y = size.height * i / 3
            var dx = 0f
            while(dx < size.width) {
                drawCircle(dotGrid, 1.dp.toPx(), Offset(dx, y))
                dx += 8.dp.toPx()
            }
        }
        if (values.isEmpty()) return@Canvas
        if(bars) values.forEachIndexed { i,v ->
            val bw = size.width/values.size - 12f
            val hBar = size.height * v * sweep
            drawRoundRect(if(i==values.lastIndex) Signal else grid, Offset(i*size.width/values.size+6, size.height - hBar), Size(bw.coerceAtLeast(4f), hBar), CornerRadius(bw/2f))
        }
        else {
            val p=Path(); val fill=Path()
            values.forEachIndexed { i,v ->
                val x = if (values.size == 1) size.width / 2f else i * size.width / (values.size - 1)
                val y = size.height * (1 - v * sweep)
                if(i==0) { p.moveTo(x,y); fill.moveTo(x, size.height); fill.lineTo(x, y) }
                else { p.lineTo(x,y); fill.lineTo(x, y) }
            }
            val endX = if (values.size == 1) size.width / 2f else size.width
            fill.lineTo(endX, size.height); fill.close()
            drawPath(fill, Brush.verticalGradient(listOf(Signal.copy(alpha = 0.22f), Color.Transparent)))
            drawPath(p,Signal,style=Stroke(2.5.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
            values.forEachIndexed { i,v ->
                val x = if (values.size == 1) size.width / 2f else i * size.width / (values.size - 1)
                val y = size.height * (1 - v * sweep)
                drawCircle(if(i==values.lastIndex) Signal else Color.White, if(i==values.lastIndex) 4.5.dp.toPx() else 2.5.dp.toPx(), Offset(x,y))
            }
        }
    }
}
@Composable
fun DotWord(text: String, modifier: Modifier = Modifier, reveal: Float = 1f) {
    val color=LocalContentColor.current
    val glyphs=mapOf('T' to listOf("11111","00100","00100","00100","00100","00100","00100"),
        'A' to listOf("01110","10001","10001","11111","10001","10001","10001"),
        'M' to listOf("10001","11011","10101","10101","10001","10001","10001"),
        'O' to listOf("01110","10001","10001","10001","10001","10001","01110"),
        '.' to listOf("00000","00000","00000","00000","00000","00100","00100"))
    Canvas(modifier.semantics { contentDescription = text }) {
        val cell=min(size.width/(text.length*6f-1),size.height/7f)
        text.forEachIndexed { i,c -> glyphs[c]?.forEachIndexed { y,row -> row.forEachIndexed { x,v ->
            if(v=='1' && (i*35+y*5+x).toFloat()/(text.length*35)<=reveal)
                drawCircle(color,cell*.31f,Offset((i*6+x+.5f)*cell,(y+.5f)*cell))
        } } }
    }
}
@Composable
fun MuscleFigure(back: Boolean = false, onMuscle: ((String) -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        val muted=MaterialTheme.colorScheme.outlineVariant
        Canvas(Modifier.size(125.dp,230.dp).semantics { contentDescription = if(back) "Back muscle diagram" else "Front muscle diagram" }) {
            val u=size.width/100;val v=size.height/200
            drawCircle(muted,13*u,Offset(50*u,17*v))
            val torso=Path().apply{moveTo(28*u,37*v);lineTo(72*u,37*v);lineTo(67*u,100*v);lineTo(33*u,100*v);close()};drawPath(torso,muted)
            drawLine(muted,Offset(28*u,42*v),Offset(16*u,110*v),13*u,StrokeCap.Round)
            drawLine(muted,Offset(72*u,42*v),Offset(84*u,110*v),13*u,StrokeCap.Round)
            drawLine(muted,Offset(39*u,104*v),Offset(34*u,183*v),18*u,StrokeCap.Round)
            drawLine(muted,Offset(61*u,104*v),Offset(66*u,183*v),18*u,StrokeCap.Round)
            if(back) {
                val lats=Path().apply{moveTo(31*u,44*v);lineTo(69*u,44*v);lineTo(59*u,84*v);lineTo(41*u,84*v);close()}
                drawPath(lats,Signal.copy(alpha=.65f))
                drawLine(muted,Offset(50*u,44*v),Offset(50*u,84*v),2*u)
                drawRoundRect(Signal.copy(alpha=.35f),Offset(34*u,94*v),Size(32*u,16*v),CornerRadius(4*u))
            } else {
                drawRoundRect(Signal.copy(alpha=.7f),Offset(31*u,43*v),Size(17*u,25*v),CornerRadius(5*u))
                drawRoundRect(Signal.copy(alpha=.7f),Offset(52*u,43*v),Size(17*u,25*v),CornerRadius(5*u))
                drawRoundRect(Signal.copy(alpha=.35f),Offset(37*u,73*v),Size(26*u,22*v),CornerRadius(4*u))
            }
            drawLine(Signal.copy(alpha=.45f),Offset(39*u,111*v),Offset(37*u,142*v),13*u,StrokeCap.Round)
            drawLine(Signal.copy(alpha=.45f),Offset(61*u,111*v),Offset(63*u,142*v),13*u,StrokeCap.Round)
        }
        if (onMuscle != null) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(if(back)"Back" else "Chest","Shoulders","Arms","Core","Legs").forEach { name ->
                    TextButton(onClick={onMuscle(name)}, modifier=Modifier.heightIn(min=48.dp)) {Text(name)}
                }
            }
        }
    }
}
