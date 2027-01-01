package com.example.tamo.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tamo.ui.*
import kotlin.math.*
import kotlin.random.Random

/**
 * Nothing OS-inspired minimalist monochrome UI system for Bukang-Liwayway.
 * Dominant OLED Black (#000000), Near Black (#101010), Dark Gray (#202020),
 * crisp White (#FFFFFF), Secondary Gray (#A0A0A0), and restrained Nothing Red (#D71920).
 */
internal data class FolklorePalette(
    val obsidianDeep: Color = Color(0xFF000000),
    val stonePanel: Color = Color(0xFF101012),
    val stoneRaised: Color = Color(0xFF1C1C20),
    val engravedBorder: Color = Color(0xFF242429),
    val engravedBright: Color = Color(0xFF3A3A42),
    val brassGold: Color = Color(0xFFFFFFFF),       // High-emphasis white typography/highlight
    val dawnCrimson: Color = Color(0xFFD71920),     // Nothing Red (#D71920) used sparingly
    val spiritTeal: Color = Color(0xFFFFFFFF),      // Monochrome crisp signal white
    val ivoryText: Color = Color(0xFFFFFFFF),
    val slateAsh: Color = Color(0xFFA0A0A0),
    val mutedDim: Color = Color(0xFF686868),
    val dangerFill: Color = Color(0xFFD71920),
    val safeFill: Color = Color(0xFFFFFFFF),
    val cardAlpha: Float = 1f,
    val highReadability: Boolean = false
)

internal fun folklorePaletteFor(state: PrototypeState): FolklorePalette {
    val cb = state.gameColorMode
    val danger = when (cb) {
        1, 2 -> Color(0xFFE67E22) // Accessible high-visibility orange for Deutan / Protan
        3 -> Color(0xFFE84A6A)    // High-contrast coral-crimson for Tritan
        else -> Color(0xFFD71920) // Pure Nothing Red
    }
    val safe = when (cb) {
        1, 2 -> Color(0xFF4FB3FF)
        3 -> Color(0xFF7CE8E0)
        else -> Color(0xFFFFFFFF)
    }
    val high = state.gameHighReadability
    return FolklorePalette(
        obsidianDeep = Color(0xFF000000),
        stonePanel = Color(0xFF101012),
        stoneRaised = if (high) Color(0xFF202026) else Color(0xFF1C1C20),
        engravedBorder = if (high) Color(0xFF3E3E48) else Color(0xFF242429),
        engravedBright = if (high) Color(0xFF5A5A66) else Color(0xFF3A3A42),
        dawnCrimson = danger,
        dangerFill = danger,
        safeFill = safe,
        slateAsh = if (high) Color(0xFFC2C2C2) else Color(0xFFA0A0A0),
        mutedDim = if (high) Color(0xFF8A8A8A) else Color(0xFF686868),
        highReadability = high
    )
}

internal val FolkloreCardShape = RoundedCornerShape(14.dp)
internal val FolklorePillShape = RoundedCornerShape(10.dp)

internal enum class GameDestination {
    Home,
    Armory,
    Modes,
    Characters,
    Collection,
    Achievements,
    Profile,
    Settings
}

internal enum class GameNavTab(val label: String, val dest: GameDestination, val iconKey: String) {
    Home("PLAY", GameDestination.Home, "play"),
    Armory("ARMORY", GameDestination.Armory, "shirt"),
    Collection("CODEX", GameDestination.Collection, "book"),
    Achievements("FEATS", GameDestination.Achievements, "trophy"),
    Profile("PROFILE", GameDestination.Profile, "profile")
}

// ------------------------------------------------------------------ Signature Nothing OS Graphics

@Composable
internal fun NothingDotRule(
    modifier: Modifier = Modifier,
    leadRedDot: Boolean = false,
    dotColor: Color = Color(0xFF2B2B2B)
) {
    Canvas(modifier.fillMaxWidth().height(6.dp)) {
        val step = 7.dp.toPx()
        val cy = size.height / 2f
        if (leadRedDot) {
            drawCircle(Color(0xFFD71920), 2.dp.toPx(), Offset(2.dp.toPx(), cy))
        }
        var x = if (leadRedDot) 11.dp.toPx() else 2.dp.toPx()
        while (x < size.width - 2.dp.toPx()) {
            drawCircle(dotColor, 1.dp.toPx(), Offset(x, cy))
            x += step
        }
    }
}

@Composable
internal fun NothingFlatMeter(
    fraction: Float,
    fillColor: Color = Color.White,
    trackColor: Color = Color(0xFF202020),
    height: Dp = 3.dp,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (clamped > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .background(fillColor)
            )
        }
    }
}

@Composable
internal fun FolkloreWorldBackdrop(
    realm: RealmTheme,
    mode: GameMode,
    reducedMotion: Boolean,
    graphicsQuality: Int,
    performanceMode: Boolean,
    dimScene: Boolean = false,
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_PARAMETER") val unusedRealm = realm
    val staticMode = reducedMotion || performanceMode || graphicsQuality == 0
    val animPhase by if (staticMode) {
        remember { mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "nothing_atmo").animateFloat(
            initialValue = 0f,
            targetValue = 6.283185f,
            animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
            label = "phase"
        )
    }

    val isBloodMoon = mode == GameMode.BloodMoon
    val haloScale = if (dimScene) 0.25f else 1.0f
    val gridAlpha = if (dimScene) 0.025f else 0.055f
    val signalRed = Color(0xFFD71920)

    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.50f, h * 0.345f)

        // 1. Pure OLED black ground + ultra-subtle monochromatic radial glow behind hero
        drawRect(Color(0xFF000000))
        if (!dimScene) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to (if (isBloodMoon) Color(0xFF22070A) else Color(0xFF151518)),
                    0.55f to (if (isBloodMoon) Color(0xFF0D0406) else Color(0xFF08080A)),
                    1f to Color(0xFF000000),
                    center = center,
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = center
            )
        }

        // 2. Clean Nothing OS architectural dot-matrix texture
        if (graphicsQuality >= 1) {
            val step = 22.dp.toPx()
            var gx = step * 0.5f
            while (gx < w) {
                var gy = step * 0.5f
                while (gy < h * 0.68f) {
                    val fadeY = (1f - (gy / (h * 0.68f)).coerceIn(0f, 1f))
                    drawCircle(Color.White.copy(alpha = gridAlpha * (0.4f + 0.6f * fadeY)), 0.9.dp.toPx(), Offset(gx, gy))
                    gy += step
                }
                gx += step
            }
        }

        if (!dimScene) {
            // 3. Monochromatic Nothing Glyph orbital rings (crisp broken arcs, zero colorful clutter)
            val outerR = w * 0.255f
            val innerR = w * 0.195f
            val rotDeg = if (staticMode) 0f else animPhase * (180f / PI.toFloat())
            val strokeW = 1.dp.toPx()

            drawArc(
                color = (if (isBloodMoon) signalRed else Color.White).copy(alpha = 0.14f * haloScale),
                startAngle = -52f + rotDeg * 0.25f,
                sweepAngle = 82f,
                useCenter = false,
                topLeft = Offset(center.x - outerR, center.y - outerR),
                size = Size(outerR * 2f, outerR * 2f),
                style = Stroke(strokeW, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = 0.11f * haloScale),
                startAngle = 128f + rotDeg * 0.25f,
                sweepAngle = 78f,
                useCenter = false,
                topLeft = Offset(center.x - outerR, center.y - outerR),
                size = Size(outerR * 2f, outerR * 2f),
                style = Stroke(strokeW, cap = StrokeCap.Round)
            )
            drawCircle(
                color = Color(0xFF28282E).copy(alpha = 0.65f * haloScale),
                radius = innerR,
                center = center,
                style = Stroke(0.8.dp.toPx())
            )

            // Fine monochrome orbital reticle ticks + single Signal Red index dot
            for (deg in 0 until 360 step 15) {
                val rad = deg * (PI.toFloat() / 180f) - animPhase * 0.10f
                val rx = center.x + cos(rad) * innerR
                val ry = center.y + sin(rad) * innerR
                val isPrimary = deg == 270
                drawCircle(
                    color = if (isPrimary) signalRed.copy(alpha = 0.90f) else Color.White.copy(alpha = if (deg % 90 == 0) 0.24f else 0.09f),
                    radius = if (isPrimary) 2.2.dp.toPx() else if (deg % 90 == 0) 1.4.dp.toPx() else 0.9.dp.toPx(),
                    center = Offset(rx, ry)
                )
            }

            // 4. Subtle muted horizon line placed well above loadout captions so zero text crosses any geometry
            val mistPts = listOf(
                Offset(0f, h * 0.49f),
                Offset(w * 0.18f, h * 0.455f),
                Offset(w * 0.36f, h * 0.48f),
                Offset(w * 0.64f, h * 0.475f),
                Offset(w * 0.82f, h * 0.45f),
                Offset(w, h * 0.485f)
            )
            val ridge = Path().apply {
                moveTo(mistPts.first().x, mistPts.first().y)
                for (i in 1 until mistPts.size) lineTo(mistPts[i].x, mistPts[i].y)
                lineTo(w, h * 0.56f)
                lineTo(0f, h * 0.56f)
                close()
            }
            drawPath(
                ridge,
                Brush.verticalGradient(
                    0f to Color(0xFF0A0A0C),
                    1f to Color(0xFF000000)
                )
            )
            for (i in 0 until mistPts.lastIndex) {
                drawLine(
                    color = Color.White.copy(alpha = 0.045f),
                    start = mistPts[i],
                    end = mistPts[i + 1],
                    strokeWidth = 0.8.dp.toPx()
                )
            }

            // 5. Restrained monochrome atmospheric motes (white/gray + subtle crimson)
            if (graphicsQuality >= 1 && !performanceMode) {
                val count = if (graphicsQuality >= 2) 8 else 4
                for (i in 0 until count) {
                    val sx = ((i * 83 + 17) % 88 + 6) / 100f
                    val sy = 0.21f + (((i * 37 + 13) % 24) / 100f)
                    val dx = sin(animPhase + i * 1.1f) * 10f
                    val dy = cos(animPhase * 0.8f + i) * 8f
                    val alpha = 0.14f + 0.24f * max(0f, sin(animPhase * 2f + i))
                    val c = if (i % 4 == 0) signalRed else Color.White
                    drawCircle(c.copy(alpha = alpha), 1.3.dp.toPx(), Offset(w * sx + dx, h * sy + dy))
                }
            }
        }

        // Clean pure black transition into lower CTA controls
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.50f to Color.Transparent,
                0.66f to Color(0xFF000000)
            )
        )
    }
}

@Composable
internal fun FolkloreCrestPedestal(
    accent: Color,
    pulsePhase: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.60f
        val rx = size.width * 0.44f
        val ry = size.height * 0.25f

        // Minimalist Nothing OS monochrome obsidian dais + crisp hairline rim
        drawOval(
            color = Color(0xFF0C0C0E),
            topLeft = Offset(cx - rx * 0.88f, cy - ry * 0.72f),
            size = Size(rx * 1.76f, ry * 1.44f)
        )
        drawOval(
            color = Color(0xFF28282E),
            topLeft = Offset(cx - rx * 0.88f, cy - ry * 0.72f),
            size = Size(rx * 1.76f, ry * 1.44f),
            style = Stroke(width = 1.dp.toPx())
        )
        drawOval(
            color = Color(0xFF141418),
            topLeft = Offset(cx - rx * 0.64f, cy - ry * 0.48f),
            size = Size(rx * 1.28f, ry * 0.96f)
        )
        // Soft ground contact shadow anchoring hero shoes onto the stage
        drawOval(
            color = Color(0xFF000000).copy(alpha = 0.88f),
            topLeft = Offset(cx - rx * 0.32f, cy - ry * 0.24f),
            size = Size(rx * 0.64f, ry * 0.48f)
        )

        // Fine monochromatic Nothing OS perimeter dot markers
        for (deg in 0 until 360 step 18) {
            val rad = deg * (PI.toFloat() / 180f) + pulsePhase * 0.12f
            val tx = cx + cos(rad) * rx * 0.98f
            val ty = cy + sin(rad) * ry * 0.98f
            val isMajor = deg % 90 == 0
            val dotCol = if (isMajor) accent.copy(alpha = 0.90f) else Color(0xFF3E3E46)
            val radPx = if (isMajor) 2.2.dp.toPx() else 1.1.dp.toPx()
            drawCircle(dotCol, radPx, Offset(tx, ty))
        }
    }
}

@Composable
internal fun NothingModeGlyph(
    mode: GameMode,
    selected: Boolean,
    palette: FolklorePalette,
    modifier: Modifier = Modifier
) {
    val lineColor = if (selected) palette.ivoryText else palette.slateAsh
    val dotColor = if (selected) palette.dawnCrimson else palette.mutedDim
    Canvas(
        modifier
            .size(40.dp)
            .clip(FolklorePillShape)
            .background(palette.stonePanel)
            .border(1.dp, if (selected) palette.dawnCrimson else palette.engravedBorder, FolklorePillShape)
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val s = w * 0.26f
        val st = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Square)

        when (mode) {
            GameMode.Endless -> {
                drawCircle(lineColor, s * 0.92f, Offset(cx - s * 0.42f, cy), style = st)
                drawCircle(lineColor, s * 0.92f, Offset(cx + s * 0.42f, cy), style = st)
                drawCircle(dotColor, 2.dp.toPx(), Offset(cx, cy))
            }
            GameMode.BossRush -> {
                val p = Path().apply {
                    moveTo(cx - s, cy + s * 0.7f)
                    lineTo(cx - s, cy - s * 0.5f)
                    lineTo(cx - s * 0.35f, cy + s * 0.1f)
                    lineTo(cx, cy - s * 0.85f)
                    lineTo(cx + s * 0.35f, cy + s * 0.1f)
                    lineTo(cx + s, cy - s * 0.5f)
                    lineTo(cx + s, cy + s * 0.7f)
                    close()
                }
                drawPath(p, lineColor, style = st)
                drawCircle(dotColor, 2.dp.toPx(), Offset(cx, cy + s * 0.25f))
            }
            GameMode.MythicalHunt -> {
                drawCircle(lineColor, s, Offset(cx, cy), style = st)
                drawLine(lineColor, Offset(cx - s * 1.35f, cy), Offset(cx - s * 0.55f, cy), 1.5.dp.toPx())
                drawLine(lineColor, Offset(cx + s * 0.55f, cy), Offset(cx + s * 1.35f, cy), 1.5.dp.toPx())
                drawLine(lineColor, Offset(cx, cy - s * 1.35f), Offset(cx, cy - s * 0.55f), 1.5.dp.toPx())
                drawLine(lineColor, Offset(cx, cy + s * 0.55f), Offset(cx, cy + s * 1.35f), 1.5.dp.toPx())
                drawCircle(dotColor, 2.2.dp.toPx(), Offset(cx, cy))
            }
            GameMode.DailyChallenge -> {
                for (deg in 0 until 360 step 45) {
                    val rad = deg * (PI.toFloat() / 180f)
                    drawLine(
                        lineColor,
                        Offset(cx + cos(rad) * s * 0.5f, cy + sin(rad) * s * 0.5f),
                        Offset(cx + cos(rad) * s * 1.15f, cy + sin(rad) * s * 1.15f),
                        1.4.dp.toPx()
                    )
                }
                drawCircle(dotColor, 2.8.dp.toPx(), Offset(cx, cy))
            }
            GameMode.BloodMoon -> {
                drawCircle(dotColor, s * 0.95f, Offset(cx, cy))
                drawCircle(Color(0xFF101010), s * 0.72f, Offset(cx + s * 0.38f, cy - s * 0.22f))
                drawCircle(lineColor, s * 0.95f, Offset(cx, cy), style = st)
            }
        }
    }
}

// ------------------------------------------------------------------ Monochromatic Containers & Controls

@Composable
internal fun FolkloreFrame(
    palette: FolklorePalette,
    modifier: Modifier = Modifier,
    accent: Color = palette.engravedBorder,
    raised: Boolean = false,
    padding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val bg = if (raised) palette.stoneRaised else palette.stonePanel
    Column(
        modifier
            .fillMaxWidth()
            .clip(FolkloreCardShape)
            .background(bg)
            .border(1.dp, accent, FolkloreCardShape)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
internal fun FolklorePrimaryPlayButton(
    label: String,
    subtitle: String? = null,
    palette: FolklorePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showPlayIcon: Boolean = true,
    fillColor: Color = palette.dawnCrimson
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val interaction = remember { MutableInteractionSource() }
    val bg = if (enabled) fillColor else palette.stonePanel
    val ink = if (enabled) Color.White else palette.mutedDim
    val borderCol = if (enabled) fillColor else palette.engravedBorder

    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .tamoPressScale(interaction, enabled = enabled)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderCol, CircleShape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (showPlayIcon) {
            Glyph("play", Modifier.size(16.dp), ink)
            Spacer(Modifier.width(10.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                label.uppercase(),
                fontFamily = head,
                fontSize = if (palette.highReadability) 16.5.sp else 15.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    fontFamily = mono,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    color = ink.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun FolkloreActionButton(
    label: String,
    palette: FolklorePalette,
    modifier: Modifier = Modifier,
    accent: Color = palette.engravedBright,
    inverted: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val mono = LocalTamoType.current.mono
    val interaction = remember { MutableInteractionSource() }
    val bg = when {
        !enabled -> palette.obsidianDeep
        inverted -> palette.ivoryText
        else -> palette.stonePanel
    }
    val fg = when {
        !enabled -> palette.mutedDim
        inverted -> palette.obsidianDeep
        else -> palette.ivoryText
    }
    Box(
        modifier
            .heightIn(min = 46.dp)
            .tamoPressScale(interaction, enabled = enabled)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (enabled) (if (inverted) palette.ivoryText else accent) else palette.engravedBorder, CircleShape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontFamily = mono,
            fontSize = if (palette.highReadability) 11.5.sp else 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = fg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun FolkloreBottomNavBar(
    currentDest: GameDestination,
    pendingChests: Int,
    palette: FolklorePalette,
    onSelect: (GameDestination) -> Unit
) {
    val mono = LocalTamoType.current.mono
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val dur = TamoMotion.duration(TamoMotion.FastMs, reduced)
    val flexStyle = LocalTamoFlexTheme.current
    val dockShape = RoundedCornerShape((flexStyle.cardRadius + 6.dp).coerceAtLeast(16.dp))
    val tabShape = RoundedCornerShape(flexStyle.cardRadius.coerceAtLeast(12.dp))
    val activeTileColor = Color(0xFF23242B)
    Box(
        Modifier
            .fillMaxWidth()
            .background(palette.obsidianDeep)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(palette.stonePanel.copy(alpha = 0.96f))
                .border(1.dp, palette.engravedBorder, dockShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameNavTab.entries.forEach { tab ->
                val selected = currentDest == tab.dest || (tab == GameNavTab.Home && (currentDest == GameDestination.Modes || currentDest == GameDestination.Characters))
                val pillBg by animateColorAsState(
                    if (selected) activeTileColor else Color.Transparent,
                    tween(dur),
                    label = "game_tab_bg"
                )
                val indicatorColor by animateColorAsState(
                    if (selected) palette.dawnCrimson else Color.Transparent,
                    tween(dur),
                    label = "game_tab_dot"
                )
                val iconScale by animateFloatAsState(
                    if (selected && !reduced) 1.08f else 1f,
                    tween(dur, easing = TamoMotion.Easing),
                    label = "game_tab_scale"
                )
                val interaction = remember { MutableInteractionSource() }
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .tamoPressScale(interaction, pressedScale = 0.96f)
                        .clip(tabShape)
                        .background(pillBg)
                        .selectable(
                            selected = selected,
                            interactionSource = interaction,
                            indication = LocalIndication.current,
                            role = Role.Tab,
                            onClick = {
                                if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(tab.dest)
                            }
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(Modifier.width(14.dp).height(2.5.dp).clip(CircleShape).background(indicatorColor))
                    Box(contentAlignment = Alignment.TopEnd) {
                        Glyph(
                            tab.iconKey,
                            Modifier.size(20.dp).graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                            color = if (selected) palette.ivoryText else palette.slateAsh
                        )
                        if (tab == GameNavTab.Profile && pendingChests > 0) {
                            Box(Modifier.offset(x = 5.dp, y = (-2).dp).size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                        }
                    }
                    Text(
                        tab.label,
                        fontFamily = mono,
                        fontSize = 9.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.3.sp,
                        color = if (selected) palette.ivoryText else palette.slateAsh,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun FolkloreTabHeader(
    title: String,
    kicker: String,
    palette: FolklorePalette,
    trailing: (@Composable () -> Unit)? = null
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    Column(Modifier.fillMaxWidth().background(palette.obsidianDeep)) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                    Text(kicker.uppercase(), fontFamily = mono, fontSize = 9.5.sp, letterSpacing = 1.1.sp, color = palette.slateAsh)
                }
                Text(
                    title,
                    fontFamily = head,
                    fontSize = if (palette.highReadability) 24.sp else 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.ivoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            trailing?.invoke()
        }
        NothingDotRule(Modifier.padding(horizontal = 16.dp), leadRedDot = false)
    }
}

@Composable
internal fun FolkloreSubHeader(
    title: String,
    kicker: String,
    palette: FolklorePalette,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    Column(Modifier.fillMaxWidth().background(palette.obsidianDeep)) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(44.dp)
                    .tamoPressScale(backInteraction)
                    .clip(CircleShape)
                    .background(palette.stonePanel)
                    .border(1.dp, palette.engravedBorder, CircleShape)
                    .clickable(interactionSource = backInteraction, indication = LocalIndication.current, role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Glyph("back", Modifier.size(18.dp), palette.ivoryText)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                    Text(kicker.uppercase(), fontFamily = mono, fontSize = 9.5.sp, letterSpacing = 1.1.sp, color = palette.slateAsh)
                }
                Text(
                    title,
                    fontFamily = head,
                    fontSize = if (palette.highReadability) 23.sp else 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.ivoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            trailing?.invoke()
        }
        NothingDotRule(Modifier.padding(horizontal = 16.dp), leadRedDot = false)
    }
}

@Composable
internal fun FolkloreSliderRow(
    title: String,
    value: Float,
    minVal: Float = 0f,
    maxVal: Float = 1f,
    step: Float = 0.05f,
    palette: FolklorePalette,
    valueFormatter: (Float) -> String = { "${(it * 100).roundToInt()}%" },
    onValueChange: (Float) -> Unit
) {
    val mono = LocalTamoType.current.mono
    val norm = ((value - minVal) / (maxVal - minVal).coerceAtLeast(0.001f)).coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = if (palette.highReadability) 14.5.sp else 13.5.sp, fontWeight = FontWeight.Medium, color = palette.ivoryText)
            Text(valueFormatter(value), fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.stonePanel)
                    .border(1.dp, palette.engravedBorder, CircleShape)
                    .clickable {
                        val next = (value - step).coerceIn(minVal, maxVal)
                        onValueChange((next / step).roundToInt() * step)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("-", fontFamily = mono, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
            }
            // Monochromatic segmented bar (solid white + crimson cap on pure black track)
            Box(
                Modifier
                    .weight(1f)
                    .height(26.dp)
                    .clip(CircleShape)
                    .background(palette.obsidianDeep)
                    .border(1.dp, palette.engravedBorder, CircleShape)
                    .pointerInput(minVal, maxVal, step) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            fun update(x: Float) {
                                val f = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val raw = minVal + (maxVal - minVal) * f
                                val snapped = ((raw / step).roundToInt() * step).coerceIn(minVal, maxVal)
                                onValueChange(snapped)
                            }
                            update(down.position.x)
                            down.consume()
                            while (true) {
                                val ev = awaitPointerEvent()
                                val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!c.pressed) break
                                update(c.position.x)
                                c.consume()
                            }
                        }
                    }
                    .padding(4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(norm)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(palette.ivoryText)
                )
            }
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.stonePanel)
                    .border(1.dp, palette.engravedBorder, CircleShape)
                    .clickable {
                        val next = (value + step).coerceIn(minVal, maxVal)
                        onValueChange((next / step).roundToInt() * step)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("+", fontFamily = mono, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
            }
        }
    }
}

@Composable
internal fun FolkloreToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    palette: FolklorePalette,
    onToggle: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .tamoPressScale(interaction)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Switch, onClick = onToggle)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = if (palette.highReadability) 15.sp else 14.sp, fontWeight = FontWeight.Medium, color = palette.ivoryText)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, fontSize = 11.5.sp, color = palette.slateAsh)
            }
        }
        NothingSwitch(checked = checked)
    }
}

@Composable
internal fun FolkloreSegmentedRow(
    title: String,
    options: List<Pair<String, Int>>,
    selected: Int,
    palette: FolklorePalette,
    onSelect: (Int) -> Unit
) {
    val mono = LocalTamoType.current.mono
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontSize = if (palette.highReadability) 15.sp else 14.sp, fontWeight = FontWeight.Medium, color = palette.ivoryText)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(palette.stonePanel)
                .border(1.dp, palette.engravedBorder, CircleShape)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (label, id) ->
                val sel = selected == id
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .background(if (sel) palette.ivoryText else Color.Transparent)
                        .clickable { onSelect(id) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label.uppercase(),
                        fontFamily = mono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (sel) palette.obsidianDeep else palette.slateAsh,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun FolkloreRarityBadge(
    rarity: Rarity,
    monoText: String? = null,
    useRarityColor: Boolean = true
) {
    val mono = LocalTamoType.current.mono
    val col = if (useRarityColor) rarityColor(rarity) else Color(0xFFA0A0A0)
    Row(
        Modifier
            .clip(CircleShape)
            .background(Color(0xFF101010))
            .border(1.dp, col.copy(alpha = 0.72f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(col))
        Text(
            monoText ?: rarity.label,
            fontFamily = mono,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = col,
            maxLines = 1,
            softWrap = false
        )
    }
}

private data class TreasureBurstParticle(
    val vx: Float,
    val vy: Float,
    val sizeDp: Float,
    val spinSpeed: Float,
    val phase: Float,
    val isCoin: Boolean,
    val paletteSlot: Int
)

/**
 * Shared Vampire Survivors / Megabonk celebratory light-beam, coin-fountain, and confetti
 * stage canvas used by both in-game [ChestOverlay] and Vault [LootRevealOverlay].
 */
@Composable
internal fun TreasureJackpotStageCanvas(
    rarity: Rarity,
    accentColor: Color,
    burstActive: Boolean,
    burstProgressSec: Float,
    impactFlash: Float,
    reducedMotion: Boolean,
    seedKey: Any,
    originYFraction: Float = 0.34f,
    modifier: Modifier = Modifier
) {
    val particles = remember(seedKey, rarity) {
        val rng = Random(seedKey.hashCode() xor (rarity.ordinal * 7919))
        val count = when (rarity) {
            Rarity.Legendary -> 54
            Rarity.Epic -> 40
            Rarity.Rare -> 28
            Rarity.Uncommon -> 18
            Rarity.Common -> 12
        }
        List(count) { idx ->
            val spreadAngle = (-PI / 2.0) + (rng.nextDouble() - 0.5) * (PI * 1.15)
            val speed = 260f + rng.nextFloat() * 440f
            TreasureBurstParticle(
                vx = (cos(spreadAngle) * speed).toFloat(),
                vy = (sin(spreadAngle) * speed).toFloat() - rng.nextFloat() * 110f,
                sizeDp = if (idx % 3 != 0) 6f + rng.nextFloat() * 4.5f else 4f + rng.nextFloat() * 4f,
                spinSpeed = 5f + rng.nextFloat() * 10f,
                phase = rng.nextFloat() * 6.283185f,
                isCoin = idx % 3 != 0,
                paletteSlot = idx % 4
            )
        }
    }

    val spin = if (reducedMotion) 0f else {
        rememberInfiniteTransition(label = "treasure_rays").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(if (rarity == Rarity.Legendary) 3600 else 6800, easing = LinearEasing)),
            label = "raySpin"
        ).value
    }

    Canvas(modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * originYFraction
        val maxR = size.minDimension * when (rarity) {
            Rarity.Legendary -> 0.96f
            Rarity.Epic -> 0.78f
            Rarity.Rare -> 0.62f
            else -> 0.48f
        }

        // Radial aura spotlight behind the chest / card
        drawCircle(
            brush = Brush.radialGradient(
                0f to accentColor.copy(alpha = if (burstActive) 0.28f else 0.14f),
                0.55f to accentColor.copy(alpha = if (burstActive) 0.08f else 0.03f),
                1f to Color.Transparent,
                center = Offset(cx, cy),
                radius = maxR
            ),
            radius = maxR,
            center = Offset(cx, cy)
        )

        if (burstActive) {
            // Rotating Vampire Survivors dot-matrix god-rays
            val rays = when (rarity) {
                Rarity.Legendary -> 16
                Rarity.Epic -> 12
                Rarity.Rare -> 8
                else -> 6
            }
            for (i in 0 until rays) {
                val rad = ((spin * 0.45f + i * (360f / rays)) * PI / 180f).toFloat()
                val rayCol = when {
                    rarity == Rarity.Legendary && i % 3 == 0 -> Color(0xFFD71920)
                    rarity == Rarity.Legendary && i % 3 == 1 -> Color(0xFFFFCF4A)
                    i % 2 == 0 -> accentColor
                    else -> Color.White
                }
                for (step in 3..14) {
                    val dist = (step / 14f) * maxR
                    val dotAlpha = (1f - step / 15f) * (if (rarity.ordinal >= Rarity.Epic.ordinal) 0.58f else 0.36f)
                    val dotSize = (2.4f + (1f - step / 14f) * 2.2f).dp.toPx()
                    drawRect(
                        color = rayCol.copy(alpha = dotAlpha),
                        topLeft = Offset(cx + cos(rad) * dist - dotSize * 0.5f, cy + sin(rad) * dist - dotSize * 0.5f),
                        size = Size(dotSize, dotSize)
                    )
                }
            }

            // Counter-rotating quantized pixel perimeter rings
            val rings = when {
                rarity == Rarity.Legendary -> 3
                rarity.ordinal >= Rarity.Epic.ordinal -> 2
                else -> 1
            }
            val dotUnit = 3.dp.toPx().roundToInt().coerceAtLeast(2).toFloat()
            for (ring in 1..rings) {
                val rr = maxR * (ring / (rings + 0.35f)) * 0.65f
                val step = if (rarity == Rarity.Legendary) 12 else 20
                for (deg in 0 until 360 step step) {
                    val rad = ((deg + spin * (if (ring % 2 == 0) -0.55f else 0.7f)) * PI / 180f).toFloat()
                    val col = if (rarity == Rarity.Legendary && ring == 1) Color(0xFFD71920) else accentColor
                    val rx = ((cx + cos(rad) * rr) / dotUnit).roundToInt() * dotUnit
                    val ry = ((cy + sin(rad) * rr) / dotUnit).roundToInt() * dotUnit
                    drawRect(
                        color = col.copy(alpha = if (rarity == Rarity.Legendary) 0.66f else 0.38f),
                        topLeft = Offset(rx - dotUnit * 0.5f, ry - dotUnit * 0.5f),
                        size = Size(dotUnit, dotUnit)
                    )
                }
            }

            // Parabolic quantized pixel Barya coin + confetti fountain
            if (!reducedMotion && burstProgressSec in 0f..2.6f) {
                val t = burstProgressSec
                val gravity = 760f
                val fade = (1f - (t / 2.6f)).coerceIn(0f, 1f)
                val densityPx = density
                val gridUnit = 2.dp.toPx().roundToInt().coerceAtLeast(2).toFloat()
                for (p in particles) {
                    val pxRaw = cx + p.vx * t * densityPx * 0.52f
                    val pyRaw = cy + (p.vy * t + 0.5f * gravity * t * t) * densityPx * 0.52f
                    if (pyRaw > size.height + 24f) continue
                    val px = (pxRaw / gridUnit).roundToInt() * gridUnit
                    val py = (pyRaw / gridUnit).roundToInt() * gridUnit
                    if (p.isCoin) {
                        val spinWidth = (abs(cos(t * p.spinSpeed + p.phase)).coerceAtLeast(0.25f))
                        val coinSize = (p.sizeDp.dp.toPx() / gridUnit).roundToInt().coerceAtLeast(2) * gridUnit
                        val w = (coinSize * spinWidth / gridUnit).roundToInt().coerceAtLeast(1) * gridUnit
                        val edge = Color(0xFFB87814).copy(alpha = fade)
                        val body = Color(0xFFFFCF4A).copy(alpha = fade)
                        val glint = Color(0xFFFFF2B2).copy(alpha = fade * 0.92f)
                        drawRect(edge, Offset(px - w * 0.5f, py - coinSize * 0.5f + gridUnit * 0.5f), Size(w, coinSize))
                        drawRect(body, Offset(px - w * 0.5f, py - coinSize * 0.5f), Size(w, coinSize))
                        if (w >= gridUnit * 2f) {
                            drawRect(glint, Offset(px - gridUnit * 0.5f, py - coinSize * 0.25f), Size(gridUnit, coinSize * 0.5f))
                        }
                    } else {
                        val confCol = when (p.paletteSlot) {
                            0 -> accentColor
                            1 -> Color(0xFFFFCF4A)
                            2 -> Color(0xFFD71920)
                            else -> Color.White
                        }.copy(alpha = fade)
                        val sz = (p.sizeDp.dp.toPx() / gridUnit).roundToInt().coerceAtLeast(2) * gridUnit
                        drawRect(confCol, Offset(px - sz * 0.5f, py - sz * 0.5f), Size(sz, sz * 0.65f))
                    }
                }
            }
        }

        // Single decaying impact flash on chest burst lock (WCAG safe <= 1 flash per event)
        if (!reducedMotion && impactFlash > 0.01f) {
            drawRect(Color.White.copy(alpha = (impactFlash * 0.42f).coerceIn(0f, 0.45f)))
        }
    }
}
