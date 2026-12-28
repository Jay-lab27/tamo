package com.example.tamo.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tamo.ui.*
import kotlin.math.*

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
    val staticMode = reducedMotion || performanceMode || graphicsQuality == 0
    val animPhase by if (staticMode) {
        remember { mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "nothing_atmo").animateFloat(
            initialValue = 0f,
            targetValue = 6.283185f,
            animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing)),
            label = "phase"
        )
    }

    val isBloodMoon = mode == GameMode.BloodMoon
    val moonAlpha = if (dimScene) 0.14f else 0.90f
    val gridAlpha = if (dimScene) 0.04f else 0.08f

    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Pure OLED black ground
        drawRect(Color(0xFF000000))

        // Subtle Nothing OS technical dot-matrix field
        if (graphicsQuality >= 1) {
            val step = 22.dp.toPx()
            var gx = step * 0.5f
            while (gx < w) {
                var gy = step * 0.5f
                while (gy < h * 0.78f) {
                    drawCircle(Color.White.copy(alpha = gridAlpha), 1.dp.toPx(), Offset(gx, gy))
                    gy += step
                }
                gx += step
            }
        }

        // Minimalist atmospheric backdrop behind hero stage on Home (subtle, monochrome + red alert on Blood Moon)
        if (!dimScene) {
            val moonCenter = Offset(w * 0.50f, h * 0.365f)
            val moonR = w * 0.21f
            // Dotted lunar halo reticle
            for (deg in 0 until 360 step 10) {
                val rad = deg * (PI.toFloat() / 180f) + animPhase * 0.15f
                val px = moonCenter.x + cos(rad) * moonR * 1.18f
                val py = moonCenter.y + sin(rad) * moonR * 1.18f
                val dotCol = if (isBloodMoon) Color(0xFFD71920) else Color(0xFF404040)
                drawCircle(dotCol.copy(alpha = 0.55f * moonAlpha), 1.4.dp.toPx(), Offset(px, py))
            }
            // Thin geometric orbit ring
            drawCircle(
                color = (if (isBloodMoon) Color(0xFFD71920) else Color(0xFF242424)).copy(alpha = 0.7f * moonAlpha),
                radius = moonR,
                center = moonCenter,
                style = Stroke(width = 1.dp.toPx())
            )
            // Muted dark twilight ridge silhouette
            val ridge = Path().apply {
                moveTo(0f, h * 0.57f)
                lineTo(w * 0.20f, h * 0.51f)
                lineTo(w * 0.38f, h * 0.55f)
                lineTo(w * 0.62f, h * 0.49f)
                lineTo(w * 0.82f, h * 0.54f)
                lineTo(w, h * 0.50f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(ridge, Color(0xFF0A0A0A))
            drawLine(
                color = Color(0xFF1B1B1B),
                start = Offset(0f, h * 0.57f),
                end = Offset(w * 0.20f, h * 0.51f),
                strokeWidth = 1.dp.toPx()
            )

            // Sparse drifting spirit pixels (minimalist)
            if (graphicsQuality >= 1 && !performanceMode) {
                val count = if (graphicsQuality >= 2) 10 else 5
                for (i in 0 until count) {
                    val sx = ((i * 89 + 23) % 100) / 100f
                    val sy = 0.20f + (((i * 37 + 13) % 38) / 100f)
                    val dx = sin(animPhase + i * 1.1f) * 10f
                    val dy = cos(animPhase * 0.8f + i) * 12f
                    val alpha = 0.20f + 0.40f * max(0f, sin(animPhase * 2f + i))
                    val c = if (i == 0 || (isBloodMoon && i % 2 == 0)) Color(0xFFD71920) else Color.White
                    drawRect(c.copy(alpha = alpha), Offset(w * sx + dx, h * sy + dy), Size(3.dp.toPx(), 3.dp.toPx()))
                }
            }
        }

        // Bottom solid black grounding gradient for zero scrim artifacts
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.62f to Color.Transparent,
                0.85f to Color(0xFF000000)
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
        val cy = size.height * 0.56f
        val rx = size.width * 0.44f
        val ry = size.height * 0.25f

        drawOval(
            color = Color(0xFF282828),
            topLeft = Offset(cx - rx * 0.85f, cy - ry * 0.70f),
            size = Size(rx * 1.70f, ry * 1.40f),
            style = Stroke(width = 1.dp.toPx())
        )
        // Dotted perimeter ticks on elliptical base reticle
        for (deg in 0 until 360 step 18) {
            val rad = deg * (PI.toFloat() / 180f) + pulsePhase * 0.12f
            val px = cx + cos(rad) * rx * 0.98f
            val py = cy + sin(rad) * ry * 0.98f
            val dotCol = if (deg % 90 == 0) accent.copy(alpha = 0.9f) else Color(0xFF424242)
            drawCircle(dotCol, if (deg % 90 == 0) 2.2.dp.toPx() else 1.1.dp.toPx(), Offset(px, py))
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
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.Black)
    ) {
        HorizontalDivider(color = palette.engravedBorder, thickness = 1.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            GameNavTab.entries.forEach { tab ->
                val selected = currentDest == tab.dest || (tab == GameNavTab.Home && (currentDest == GameDestination.Modes || currentDest == GameDestination.Characters))
                val interaction = remember { MutableInteractionSource() }
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .tamoPressScale(interaction)
                        .clip(FolklorePillShape)
                        .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Tab) {
                            onSelect(tab.dest)
                        }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Glyph(
                            tab.iconKey,
                            Modifier.size(18.dp),
                            color = if (selected) palette.ivoryText else palette.mutedDim
                        )
                        if (tab == GameNavTab.Profile && pendingChests > 0) {
                            Box(Modifier.offset(x = 5.dp, y = (-2).dp).size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                        }
                    }
                    Text(
                        tab.label,
                        fontFamily = mono,
                        fontSize = 8.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.6.sp,
                        color = if (selected) palette.ivoryText else palette.mutedDim,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                    // Signature Nothing Red active indicator dot
                    Box(
                        Modifier
                            .size(width = if (selected) 14.dp else 4.dp, height = 2.dp)
                            .clip(CircleShape)
                            .background(if (selected) palette.dawnCrimson else Color.Transparent)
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
