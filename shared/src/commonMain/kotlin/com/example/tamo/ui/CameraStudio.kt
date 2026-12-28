package com.example.tamo.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.math.abs

internal val StudioRed = Color(0xFFFF493D)
private val StudioInk = Color(0xFF101112)
private val StudioLine = Color(0xFF333537)
private val StudioMuted = Color(0xFFACAFB1)
private val StudioShape = RoundedCornerShape(12.dp)

@Composable
internal fun StudioHeader(
    ratio: String,
    live: Boolean,
    onBack: () -> Unit,
    onRatio: () -> Unit,
    optionsOpen: Boolean,
    onOptions: () -> Unit,
    showOptions: Boolean = true,
    brand: String = "CAMERA"
) {
    Row(
        Modifier.fillMaxWidth().background(StudioInk).height(62.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StudioIconButton("Back", "back", onClick = onBack)
        Row(
            Modifier.weight(1f).padding(start = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            DotMark(Modifier.size(23.dp))
            Column {
            Text(brand, fontFamily = LocalTamoType.current.mono, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, color = Color.White)
                Text(if (live) "TAMO / LIVE" else "TAMO / STUDIO", fontFamily = LocalTamoType.current.mono,
                    fontSize = 9.sp, letterSpacing = 0.8.sp, color = StudioMuted)
            }
        }
        Box(
            Modifier.size(48.dp).clip(StudioShape).clickable(role = Role.Button, onClick = onRatio)
                .semantics { contentDescription = "Change aspect ratio, current $ratio" },
            contentAlignment = Alignment.Center
        ) {
            Text(ratio, fontFamily = LocalTamoType.current.mono, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, color = Color.White)
        }
        if (showOptions) StudioIconButton("Card controls", "settings", optionsOpen, onOptions)
    }
}

@Composable
private fun DotMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val step = size.minDimension / 5f
        for (y in 0..4) for (x in 0..4) {
            val lit = x == 0 || y == 0 || y == 2 || (x == 4 && y <= 2)
            if (lit) drawCircle(if (x == 4 && y == 4) StudioRed else Color.White,
                step * 0.30f, Offset((x + 0.5f) * step, (y + 0.5f) * step))
        }
        drawCircle(StudioRed, step * 0.30f, Offset(4.5f * step, 4.5f * step))
    }
}

@Composable
internal fun StudioIconButton(label: String, icon: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        StudioIcon(icon, Modifier.size(22.dp), if (selected) StudioRed else Color.White)
    }
}

@Composable
internal fun StudioFlipButton(frontFacing: Boolean, onClick: () -> Unit) {
    val target = if (frontFacing) "rear camera" else "front camera"
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .background(Color(0xFF292B2D))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Switch to $target" },
        contentAlignment = Alignment.Center
    ) {
        StudioIcon("flip", Modifier.size(24.dp), Color.White)
    }
}

@Composable
private fun StudioIcon(icon: String, modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x: Float, y: Float, xx: Float, yy: Float) = drawLine(color, p(x, y), p(xx, yy), 1.7f * u, StrokeCap.Round)
        val stroke = Stroke(1.7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (icon) {
            "back" -> { line(15f, 5f, 8f, 12f); line(8f, 12f, 15f, 19f) }
            "grid" -> {
                drawRoundRect(color, p(3f, 3f), Size(18f * u, 18f * u), CornerRadius(2f * u), style = stroke)
                line(9f, 3f, 9f, 21f); line(15f, 3f, 15f, 21f)
                line(3f, 9f, 21f, 9f); line(3f, 15f, 21f, 15f)
            }
            "timer" -> {
                drawCircle(color, 8f * u, p(12f, 13f), style = stroke)
                line(9f, 2f, 15f, 2f); line(12f, 5f, 12f, 2f)
                line(12f, 13f, 12f, 8f); line(12f, 13f, 15f, 15f)
            }
            "card" -> {
                drawRoundRect(color, p(4f, 3f), Size(16f * u, 18f * u), CornerRadius(2f * u), style = stroke)
                line(8f, 9f, 16f, 9f); line(8f, 13f, 14f, 13f)
            }
            "settings" -> {
                line(3f, 6f, 21f, 6f); line(3f, 12f, 21f, 12f); line(3f, 18f, 21f, 18f)
                for ((x, y) in listOf(8f to 6f, 16f to 12f, 10f to 18f)) {
                    drawCircle(StudioInk, 3f * u, p(x, y))
                    drawCircle(color, 2.7f * u, p(x, y), style = stroke)
                }
            }
            "light" -> {
                val bolt = Path().apply {
                    moveTo(13f * u, 2f * u); lineTo(5f * u, 14f * u)
                    lineTo(11f * u, 14f * u); lineTo(10f * u, 22f * u)
                    lineTo(19f * u, 9f * u); lineTo(13f * u, 9f * u); close()
                }
                drawPath(bolt, color, style = stroke)
            }
            "exposure" -> {
                drawCircle(color, 5f * u, p(12f, 12f), style = stroke)
                for ((a, b) in listOf(12f to 3f, 12f to 21f, 3f to 12f, 21f to 12f)) {
                    val dx = a - 12f; val dy = b - 12f
                    line(12f + dx * 0.75f, 12f + dy * 0.75f, a, b)
                }
                line(5f, 5f, 7f, 7f); line(17f, 17f, 19f, 19f)
                line(5f, 19f, 7f, 17f); line(17f, 7f, 19f, 5f)
            }
            "gallery" -> {
                drawRoundRect(color, p(3f, 3f), Size(18f * u, 18f * u), CornerRadius(3f * u), style = stroke)
                drawCircle(color, 2f * u, p(8f, 8f), style = stroke)
                val hill = Path().apply { moveTo(5f * u, 17f * u); lineTo(10f * u, 12f * u)
                    lineTo(13f * u, 15f * u); lineTo(17f * u, 11f * u); lineTo(20f * u, 15f * u) }
                drawPath(hill, color, style = stroke)
            }
            "flip" -> {
                val arrowStroke = Stroke(2.7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val arrowTopLeft = p(3.5f, 3.5f)
                val arrowSize = Size(17f * u, 17f * u)
                drawArc(color, 225f, 160f, false, arrowTopLeft, arrowSize, style = arrowStroke)
                drawArc(color, 45f, 155f, false, arrowTopLeft, arrowSize, style = arrowStroke)
                val topHead = Path().apply {
                    moveTo(16.4f * u, 13.3f * u)
                    lineTo(20.1f * u, 16.9f * u)
                    lineTo(21.7f * u, 12.2f * u)
                }
                val bottomHead = Path().apply {
                    moveTo(7.6f * u, 12.7f * u)
                    lineTo(4.1f * u, 9.2f * u)
                    lineTo(2.3f * u, 13.8f * u)
                }
                drawPath(topHead, color, style = arrowStroke)
                drawPath(bottomHead, color, style = arrowStroke)
            }
        }
    }
}

@Composable
internal fun StudioViewfinder(grid: Boolean, live: Boolean, countdown: Int?, onZoom: (Float) -> Unit, modifier: Modifier = Modifier) {
    val latestZoom by rememberUpdatedState(onZoom)
    Box(modifier.pointerInput(Unit) {
        detectTransformGestures { _, _, zoom, _ -> if (zoom != 1f) latestZoom(zoom) }
    }) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val guide = Color.White.copy(alpha = 0.42f)
            if (grid) {
                for (i in 1..2) {
                    drawLine(guide, Offset(w * i / 3f, 0f), Offset(w * i / 3f, h), 0.7.dp.toPx())
                    drawLine(guide, Offset(0f, h * i / 3f), Offset(w, h * i / 3f), 0.7.dp.toPx())
                }
            }
            val inset = 9.dp.toPx()
            val length = 16.dp.toPx()
            val stroke = 1.5.dp.toPx()
            val color = Color.White.copy(alpha = 0.85f)
            for (x in listOf(inset, w - inset)) for (y in listOf(inset, h - inset)) {
                val dx = if (x == inset) length else -length
                val dy = if (y == inset) length else -length
                drawLine(color, Offset(x, y), Offset(x + dx, y), stroke, StrokeCap.Round)
                drawLine(color, Offset(x, y), Offset(x, y + dy), stroke, StrokeCap.Round)
            }
        }
        if (live) {
            Row(
                Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 18.dp)
                    .clip(CircleShape).background(Color.Black.copy(alpha = 0.60f))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(StudioRed))
                Text("LIVE", fontFamily = LocalTamoType.current.mono, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Color.White)
            }
        }
        if (countdown != null) {
            Text(countdown.toString(), Modifier.align(Alignment.Center), fontSize = 64.sp,
                fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
internal fun StudioTools(
    grid: Boolean,
    timer: Int,
    card: Boolean,
    capabilities: StudioCameraCapabilities,
    light: Boolean,
    exposureOpen: Boolean,
    onGrid: () -> Unit,
    onTimer: () -> Unit,
    onCard: () -> Unit,
    onLight: () -> Unit,
    onExposure: () -> Unit,
    showCard: Boolean = true
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StudioTool("Grid", "grid", grid, onGrid)
        StudioTool(if (timer == 0) "Timer" else "${timer}s", "timer", timer > 0, onTimer)
        if (showCard) StudioTool("Card", "card", card, onCard)
        if (capabilities.torchAvailable) StudioTool("Light", "light", light, onLight)
        if (capabilities.exposureStep > 0f && capabilities.exposureRange.first < capabilities.exposureRange.last) {
            StudioTool("Exposure", "exposure", exposureOpen, onExposure)
        }
    }
}

@Composable
internal fun StudioZoomControl(zoom: Float, range: ClosedFloatingPointRange<Float>, onZoom: (Float) -> Unit, modifier: Modifier = Modifier) {
    val stops = remember(range) { studioZoomStops(range) }
    val active = stops.minByOrNull { abs(it.first - zoom) }?.first
    Row(
        modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.62f)).padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stops.forEach { (value, label) ->
            val selected = value == active
            Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { onZoom(value) }
                    .semantics { contentDescription = "${label} times zoom"; stateDescription = if (selected) "Selected" else "Not selected" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (selected) "${(zoom * 10).roundToInt() / 10f}".removeSuffix(".0") + "×" else label,
                    color = if (selected) StudioRed else Color.White,
                    fontSize = if (selected) 13.sp else 11.sp, fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun StudioTool(label: String, icon: String, active: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.widthIn(min = 56.dp).heightIn(min = 48.dp).clip(StudioShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { stateDescription = if (active) "On" else "Off" }.padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        StudioIcon(icon, Modifier.size(20.dp), if (active) Color.White else StudioMuted)
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium,
            color = if (active) Color.White else StudioMuted)
        Box(Modifier.padding(top = 2.dp).size(4.dp).clip(CircleShape)
            .background(if (active) StudioRed else Color.Transparent))
    }
}

@Composable
internal fun StudioExposureControl(index: Int, capabilities: StudioCameraCapabilities, onChange: (Int) -> Unit) {
    val range = capabilities.exposureRange
    if (range.first >= range.last || capabilities.exposureStep <= 0f) return
    val ev = (index * capabilities.exposureStep * 10).roundToInt() / 10f
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("EV", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, color = StudioMuted)
        Slider(
            value = index.toFloat(), onValueChange = { onChange(it.roundToInt().coerceIn(range)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first - 1).coerceIn(0, 60),
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = StudioRed, activeTrackColor = Color.White,
                inactiveTrackColor = StudioLine)
        )
        Text(if (ev > 0f) "+$ev" else "$ev", fontFamily = LocalTamoType.current.mono,
            fontSize = 11.sp, color = Color.White)
    }
}

@Composable
internal fun StudioFilters(filters: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        filters.forEach { filter ->
            val active = selected == filter
            Box(
                Modifier.heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { onSelect(filter) }
                    .semantics { stateDescription = if (active) "Selected" else "Not selected" }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.height(36.dp).clip(CircleShape)
                        .background(if (active) Color(0xFF303234) else StudioInk)
                        .border(1.dp, if (active) Color(0xFF5B5E60) else StudioLine, CircleShape)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(filter, fontSize = 12.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) Color.White else StudioMuted)
                }
            }
        }
    }
}

@Composable
internal fun StudioShutter(enabled: Boolean, counting: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.91f else 1f)
    Box(
        Modifier.size(72.dp).clip(CircleShape)
            .border(2.dp, if (enabled) Color.White else StudioMuted, CircleShape)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled,
                role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (counting) "Cancel timer" else "Capture photo" }
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape).background(if (enabled) StudioRed else StudioLine),
            contentAlignment = Alignment.Center) {
            if (counting) Box(Modifier.size(17.dp).clip(RoundedCornerShape(3.dp)).background(Color.White))
        }
    }
}

@Composable
internal fun StudioModes(modes: List<Pair<String, String>>, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        modes.forEach { (id, title) ->
            val selected = id == "Photo"
            Box(
                Modifier.heightIn(min = 48.dp).clip(CircleShape)
                    .background(if (selected) Color(0xFF292B2D) else StudioInk)
                    .clickable(role = Role.Button) { onSelect(id) }
                    .semantics { stateDescription = if (selected) "Selected" else "Not selected" }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(title, fontFamily = LocalTamoType.current.mono, fontSize = 10.sp,
                    letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else StudioMuted)
            }
        }
    }
}

@Composable
internal fun StudioReviewActions(
    enabled: Boolean,
    onRetake: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("Retake" to onRetake, "Save" to onSave, "Share" to onShare).forEach { (label, action) ->
            Button(
                onClick = action,
                enabled = label == "Retake" || enabled,
                modifier = Modifier.weight(1f).height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (label == "Save") Color.White else StudioLine,
                    contentColor = if (label == "Save") StudioInk else Color.White
                )
            ) { Text(label, fontWeight = FontWeight.SemiBold) }
        }
    }
}
