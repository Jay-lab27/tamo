package com.example.tamo.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

/**
 * Interactive charts, concentric progress rings, interactive 9-region muscle heatmap,
 * route replay/comparison canvas, and before/after photo slider for TAMO FLEX.
 */

@Composable
internal fun FlexActivityRingsGauge(
    workoutGoalFrac: Float,
    moveDistFrac: Float,
    streakDays: Int,
    modifier: Modifier = Modifier,
    centerTitle: String,
    centerSub: String
) {
    val reduced = LocalReducedMotion.current
    val sweep by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(TamoMotion.duration(520, reduced), easing = TamoMotion.Easing),
        label = "ring_intro"
    )
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val flexAccent = LocalTamoFlexTheme.current.accentFill
    val secondaryAccent = ink.copy(alpha = 0.78f)
    val streakFrac = (streakDays.coerceIn(0, 7) / 7f)

    Box(modifier.size(116.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().semantics {
            contentDescription = "Weekly rings: ${(workoutGoalFrac * 100).toInt()}% workouts, ${(moveDistFrac * 100).toInt()}% cardio, $streakDays day streak"
        }) {
            val outerStroke = 8.dp.toPx()
            val midStroke = 7.dp.toPx()
            val innerStroke = 5.5.dp.toPx()
            val gap = 4.dp.toPx()

            fun drawRing(inset: Float, strokeW: Float, frac: Float, color: Color) {
                val tl = Offset(inset, inset)
                val sz = Size(size.width - inset * 2f, size.height - inset * 2f)
                drawArc(
                    color = track,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = tl,
                    size = sz,
                    style = Stroke(strokeW, cap = StrokeCap.Round)
                )
                val activeDeg = 360f * frac.coerceIn(0f, 1f) * sweep
                if (activeDeg > 0.5f) {
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = activeDeg,
                        useCenter = false,
                        topLeft = tl,
                        size = sz,
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                }
            }

            drawRing(outerStroke / 2f, outerStroke, workoutGoalFrac, flexAccent)
            drawRing(outerStroke + gap + midStroke / 2f, midStroke, moveDistFrac, secondaryAccent)
            drawRing(outerStroke + midStroke + gap * 2f + innerStroke / 2f, innerStroke, streakFrac, flexAccent.copy(alpha = 0.55f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                centerTitle,
                fontFamily = LocalTamoType.current.heading,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = ink
            )
            Text(
                centerSub,
                fontFamily = LocalTamoType.current.mono,
                fontSize = 8.5.sp,
                letterSpacing = 0.8.sp,
                color = muted
            )
        }
    }
}

@Composable
internal fun FlexInteractiveBarChart(
    buckets: List<FlexActivityBucket>,
    metric: FlexChartMetric,
    imperial: Boolean,
    weightUnit: String
) {
    val mono = LocalTamoType.current.mono
    val reduced = LocalReducedMotion.current
    val unitLabel = when (metric) {
        FlexChartMetric.WalkingDistance, FlexChartMetric.JoggingDistance -> if (imperial) "mi" else "km"
        FlexChartMetric.StrengthVolume -> normalizeWeightUnit(weightUnit)
        else -> metric.unit
    }
    val values = remember(buckets, metric, imperial, weightUnit) {
        buckets.map { it.valueFor(metric, imperial, weightUnit) }
    }
    val peak = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    var selectedIdx by remember(buckets, metric) {
        mutableIntStateOf(
            values.indexOfLast { it > 0.0 }.takeIf { it >= 0 } ?: values.lastIndex.coerceAtLeast(0)
        )
    }
    val clampedIdx = if (values.isNotEmpty()) selectedIdx.coerceIn(0, values.lastIndex) else 0
    val selectedBucket = buckets.getOrNull(clampedIdx)
    val selectedVal = values.getOrElse(clampedIdx) { 0.0 }

    val sweep by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(TamoMotion.duration(360, reduced), easing = TamoMotion.Easing),
        label = "bar_sweep"
    )

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val barInactive = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val activeAccent = LocalTamoFlexTheme.current.accentFill

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Tooltip bar for selected date bucket
        Row(
            Modifier
                .fillMaxWidth()
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, TileShape)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (selectedBucket != null) {
                        if (selectedBucket.startDay == selectedBucket.endDay) shortDay(selectedBucket.startDay).uppercase()
                        else "${shortDay(selectedBucket.startDay)} — ${shortDay(selectedBucket.endDay)}".uppercase()
                    } else "NO DATA",
                    fontFamily = mono,
                    fontSize = 9.5.sp,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (selectedVal > 0.0) "${number(selectedVal)} $unitLabel" else "0 $unitLabel",
                    fontFamily = LocalTamoType.current.heading,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    color = if (selectedVal > 0.0) signalInk() else ink
                )
            }
            if (selectedBucket != null) {
                Text(
                    "${selectedBucket.sessionsCount} sess · ${selectedBucket.durationMinutes}m",
                    fontFamily = mono,
                    fontSize = 10.sp,
                    color = muted
                )
            }
        }

        if (buckets.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(130.dp), contentAlignment = Alignment.Center) {
                Text("No recorded dates in this range yet", fontSize = 12.sp, color = muted)
            }
            return
        }

        var canvasWidthPx by remember { mutableIntStateOf(1) }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(148.dp)
                .onSizeChanged { canvasWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(buckets.size) {
                    detectTapGestures { pos ->
                        if (buckets.isNotEmpty() && canvasWidthPx > 0) {
                            val idx = ((pos.x / canvasWidthPx) * buckets.size).toInt().coerceIn(0, buckets.lastIndex)
                            selectedIdx = idx
                        }
                    }
                }
                .pointerInput(buckets.size) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (buckets.isNotEmpty() && canvasWidthPx > 0) {
                            val idx = ((change.position.x / canvasWidthPx) * buckets.size).toInt().coerceIn(0, buckets.lastIndex)
                            selectedIdx = idx
                        }
                    }
                }
                .semantics { contentDescription = "Interactive bar chart for ${metric.label}" }
        ) {
            val topPad = 10.dp.toPx()
            val botPad = 6.dp.toPx()
            val chartH = (size.height - topPad - botPad).coerceAtLeast(20f)
            // Dotted baseline grid (Nothing OS style)
            for (row in 0..2) {
                val y = topPad + chartH * row / 2f
                var dx = 0f
                while (dx < size.width) {
                    drawCircle(gridColor, 1.dp.toPx(), Offset(dx, y))
                    dx += 7.dp.toPx()
                }
            }
            val slotW = size.width / buckets.size.coerceAtLeast(1)
            val barW = (slotW * 0.56f).coerceIn(6.dp.toPx(), 26.dp.toPx())

            values.forEachIndexed { i, v ->
                val frac = (v / peak).toFloat().coerceIn(0f, 1f)
                val barH = if (v > 0.0) (chartH * frac * sweep).coerceAtLeast(4.dp.toPx()) else 3.dp.toPx()
                val left = i * slotW + (slotW - barW) / 2f
                val top = topPad + chartH - barH
                val isSelected = i == clampedIdx

                if (isSelected) {
                    drawLine(
                        color = activeAccent.copy(alpha = 0.25f),
                        start = Offset(left + barW / 2f, topPad),
                        end = Offset(left + barW / 2f, topPad + chartH),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val barColor = when {
                    v <= 0.0 && isSelected -> muted.copy(alpha = 0.45f)
                    v <= 0.0 -> gridColor.copy(alpha = 0.45f)
                    isSelected -> activeAccent
                    else -> barInactive
                }
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }
        }

        // Clean evenly-spaced X axis labels (never overcrowded)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val step = when {
                buckets.size <= 7 -> 1
                buckets.size <= 10 -> 2
                else -> 3
            }
            buckets.forEachIndexed { idx, b ->
                val show = idx == 0 || idx == buckets.lastIndex || idx % step == 0
                Text(
                    if (show) b.label else "",
                    fontFamily = mono,
                    fontSize = 9.sp,
                    color = if (idx == clampedIdx) signalInk() else muted,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
internal fun FlexInteractiveLineChart(
    values: List<Double>,
    labels: List<String>,
    unit: String,
    accent: Color = flexAccentFill(),
    heightDp: Int = 156,
    showEmptyNotice: String = "Log more records to build this trend line."
) {
    val mono = LocalTamoType.current.mono
    val reduced = LocalReducedMotion.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val ink = MaterialTheme.colorScheme.onSurface

    if (values.isEmpty()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
            contentAlignment = Alignment.Center
        ) {
            Text(showEmptyNotice, fontSize = 12.sp, color = muted)
        }
        return
    }

    var selectedIdx by remember(values) { mutableIntStateOf(values.lastIndex) }
    val idx = selectedIdx.coerceIn(0, values.lastIndex)
    val low = values.min()
    val high = values.max()
    val sweep by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(TamoMotion.duration(420, reduced), easing = TamoMotion.Easing),
        label = "line_sweep"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${labels.getOrElse(idx) { "#${idx + 1}" }} · ${number(values[idx])} $unit",
                fontFamily = mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = signalInk()
            )
            Text(
                "MIN ${number(low)} · PEAK ${number(high)} $unit",
                fontFamily = mono,
                fontSize = 9.5.sp,
                color = muted
            )
        }

        var wPx by remember { mutableIntStateOf(1) }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .onSizeChanged { wPx = it.width.coerceAtLeast(1) }
                .pointerInput(values.size) {
                    detectTapGestures { pos ->
                        if (values.size > 1 && wPx > 0) {
                            selectedIdx = ((pos.x / wPx) * (values.size - 1)).roundToInt().coerceIn(0, values.lastIndex)
                        }
                    }
                }
                .pointerInput(values.size) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (values.size > 1 && wPx > 0) {
                            selectedIdx = ((change.position.x / wPx) * (values.size - 1)).roundToInt().coerceIn(0, values.lastIndex)
                        }
                    }
                }
                .semantics { contentDescription = "Trend chart in $unit from ${number(low)} to ${number(high)}" }
        ) {
            val hPad = 10.dp.toPx()
            val vPad = 14.dp.toPx()
            val drawW = (size.width - hPad * 2f).coerceAtLeast(1f)
            val drawH = (size.height - vPad * 2f).coerceAtLeast(1f)

            for (r in 0..2) {
                val y = vPad + drawH * r / 2f
                var dx = hPad
                while (dx < size.width - hPad) {
                    drawCircle(grid, 1.dp.toPx(), Offset(dx, y))
                    dx += 8.dp.toPx()
                }
            }

            val pts = values.mapIndexed { i, v ->
                val x = if (values.size == 1) size.width / 2f else hPad + drawW * i / (values.size - 1)
                val frac = if (high == low) 0.5f else ((v - low) / (high - low)).toFloat()
                val y = vPad + drawH * (1f - frac * sweep)
                Offset(x, y)
            }

            if (pts.size >= 2) {
                val linePath = Path().apply {
                    pts.forEachIndexed { i, pt -> if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y) }
                }
                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(pts.last().x, vPad + drawH)
                    lineTo(pts.first().x, vPad + drawH)
                    close()
                }
                drawPath(
                    areaPath,
                    Brush.verticalGradient(listOf(accent.copy(alpha = 0.24f), Color.Transparent))
                )
                drawPath(
                    linePath,
                    accent,
                    style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Highlight vertical cursor for selected point
            val selPt = pts[idx]
            drawLine(
                color = ink.copy(alpha = 0.28f),
                start = Offset(selPt.x, vPad),
                end = Offset(selPt.x, vPad + drawH),
                strokeWidth = 1.dp.toPx()
            )

            pts.forEachIndexed { i, pt ->
                val isSel = i == idx
                if (isSel) {
                    drawCircle(accent.copy(alpha = 0.22f), 9.dp.toPx(), pt)
                    drawCircle(accent, 4.5.dp.toPx(), pt)
                    drawCircle(Color.White, 2.dp.toPx(), pt)
                } else {
                    drawCircle(ink.copy(alpha = 0.85f), 2.5.dp.toPx(), pt)
                }
            }
        }

        if (labels.size >= 2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(labels.first(), fontFamily = mono, fontSize = 9.5.sp, color = muted)
                Text(labels.last(), fontFamily = mono, fontSize = 9.5.sp, color = muted)
            }
        }
    }
}

@Composable
internal fun FlexMuscleHeatmapViewer(
    regions: List<MuscleHeatDatum>,
    selectedRegion: FlexMuscleRegion,
    showBack: Boolean,
    onToggleView: (Boolean) -> Unit,
    onSelectRegion: (FlexMuscleRegion) -> Unit
) {
    val mapByRegion = remember(regions) { regions.associateBy { it.region } }
    val mutedOutline = MaterialTheme.colorScheme.outlineVariant
    val bodyFill = MaterialTheme.colorScheme.surfaceContainerHigh
    val ink = MaterialTheme.colorScheme.onSurface
    val mono = LocalTamoType.current.mono

    fun heatColor(region: FlexMuscleRegion): Color {
        val d = mapByRegion[region]
        val f = d?.intensity01 ?: 0f
        val isSel = selectedRegion == region
        return when {
            f <= 0f -> if (isSel) mutedOutline else bodyFill
            else -> Signal.copy(alpha = (0.28f + 0.68f * f).coerceIn(0.28f, 0.96f))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Chips(listOf("Front", "Back"), if (showBack) "Back" else "Front") { onToggleView(it == "Back") }
            Text("STIMULUS · SETS", fontFamily = mono, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Interactive Anatomical Front/Back Body Heatmap Canvas (tap directly on region!)
            var canvasW by remember { mutableIntStateOf(1) }
            var canvasH by remember { mutableIntStateOf(1) }
            Box(
                Modifier
                    .width(156.dp)
                    .height(250.dp)
                    .clip(IndustrialShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, IndustrialShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .onSizeChanged { canvasW = it.width.coerceAtLeast(1); canvasH = it.height.coerceAtLeast(1) }
                        .pointerInput(showBack) {
                            detectTapGestures { pos ->
                                val nx = pos.x / canvasW
                                val ny = pos.y / canvasH
                                val picked = if (!showBack) {
                                    when {
                                        ny < 0.24f -> FlexMuscleRegion.Shoulders
                                        ny < 0.38f && (nx < 0.28f || nx > 0.72f) -> FlexMuscleRegion.Arms
                                        ny < 0.36f -> FlexMuscleRegion.Chest
                                        ny < 0.54f && (nx < 0.28f || nx > 0.72f) -> FlexMuscleRegion.Arms
                                        ny < 0.55f -> FlexMuscleRegion.Abs
                                        ny < 0.77f -> FlexMuscleRegion.Quadriceps
                                        else -> FlexMuscleRegion.Calves
                                    }
                                } else {
                                    when {
                                        ny < 0.24f -> FlexMuscleRegion.Shoulders
                                        ny < 0.52f && (nx < 0.28f || nx > 0.72f) -> FlexMuscleRegion.Arms
                                        ny < 0.48f -> FlexMuscleRegion.Back
                                        ny < 0.62f -> FlexMuscleRegion.Glutes
                                        ny < 0.79f -> FlexMuscleRegion.Hamstrings
                                        else -> FlexMuscleRegion.Calves
                                    }
                                }
                                onSelectRegion(picked)
                            }
                        }
                        .semantics { contentDescription = if (showBack) "Interactive posterior muscle heatmap" else "Interactive anterior muscle heatmap" }
                ) {
                    val u = size.width / 100f
                    val v = size.height / 180f

                    // Head
                    drawCircle(bodyFill, 10f * u, Offset(50f * u, 14f * v))
                    drawCircle(mutedOutline, 10f * u, Offset(50f * u, 14f * v), style = Stroke(1.dp.toPx()))

                    // Arms (Left & Right)
                    val armsCol = heatColor(FlexMuscleRegion.Arms)
                    listOf(24f to 16f, 76f to 84f).forEach { (sx, ex) ->
                        drawLine(armsCol, Offset(sx * u, 39f * v), Offset(ex * u, 88f * v), 11f * u, StrokeCap.Round)
                        if (selectedRegion == FlexMuscleRegion.Arms) {
                            drawLine(ink, Offset(sx * u, 39f * v), Offset(ex * u, 88f * v), 1.4.dp.toPx(), StrokeCap.Round)
                        }
                    }

                    // Shoulders (Left & Right Delts)
                    val shCol = heatColor(FlexMuscleRegion.Shoulders)
                    drawCircle(shCol, 8f * u, Offset(29f * u, 36f * v))
                    drawCircle(shCol, 8f * u, Offset(71f * u, 36f * v))
                    if (selectedRegion == FlexMuscleRegion.Shoulders) {
                        drawCircle(ink, 8f * u, Offset(29f * u, 36f * v), style = Stroke(1.5.dp.toPx()))
                        drawCircle(ink, 8f * u, Offset(71f * u, 36f * v), style = Stroke(1.5.dp.toPx()))
                    }

                    if (!showBack) {
                        // Chest (L + R Pectorals)
                        val chestCol = heatColor(FlexMuscleRegion.Chest)
                        drawRoundRect(chestCol, Offset(34f * u, 32f * v), Size(15f * u, 21f * v), CornerRadius(4f * u))
                        drawRoundRect(chestCol, Offset(51f * u, 32f * v), Size(15f * u, 21f * v), CornerRadius(4f * u))
                        if (selectedRegion == FlexMuscleRegion.Chest) {
                            drawRoundRect(ink, Offset(34f * u, 32f * v), Size(32f * u, 21f * v), CornerRadius(4f * u), style = Stroke(1.5.dp.toPx()))
                        }

                        // Abs / Core
                        val absCol = heatColor(FlexMuscleRegion.Abs)
                        drawRoundRect(absCol, Offset(37f * u, 56f * v), Size(26f * u, 30f * v), CornerRadius(4f * u))
                        if (selectedRegion == FlexMuscleRegion.Abs) {
                            drawRoundRect(ink, Offset(37f * u, 56f * v), Size(26f * u, 30f * v), CornerRadius(4f * u), style = Stroke(1.5.dp.toPx()))
                        }

                        // Quadriceps
                        val quadCol = heatColor(FlexMuscleRegion.Quadriceps)
                        drawRoundRect(quadCol, Offset(33f * u, 90f * v), Size(14f * u, 42f * v), CornerRadius(6f * u))
                        drawRoundRect(quadCol, Offset(53f * u, 90f * v), Size(14f * u, 42f * v), CornerRadius(6f * u))
                        if (selectedRegion == FlexMuscleRegion.Quadriceps) {
                            drawRoundRect(ink, Offset(33f * u, 90f * v), Size(14f * u, 42f * v), CornerRadius(6f * u), style = Stroke(1.5.dp.toPx()))
                            drawRoundRect(ink, Offset(53f * u, 90f * v), Size(14f * u, 42f * v), CornerRadius(6f * u), style = Stroke(1.5.dp.toPx()))
                        }
                    } else {
                        // Back (Lats + Traps taper)
                        val backCol = heatColor(FlexMuscleRegion.Back)
                        val backPath = Path().apply {
                            moveTo(31f * u, 31f * v)
                            lineTo(69f * u, 31f * v)
                            lineTo(61f * u, 74f * v)
                            lineTo(39f * u, 74f * v)
                            close()
                        }
                        drawPath(backPath, backCol)
                        if (selectedRegion == FlexMuscleRegion.Back) drawPath(backPath, ink, style = Stroke(1.5.dp.toPx()))

                        // Glutes
                        val gluteCol = heatColor(FlexMuscleRegion.Glutes)
                        drawRoundRect(gluteCol, Offset(34f * u, 77f * v), Size(32f * u, 20f * v), CornerRadius(6f * u))
                        if (selectedRegion == FlexMuscleRegion.Glutes) {
                            drawRoundRect(ink, Offset(34f * u, 77f * v), Size(32f * u, 20f * v), CornerRadius(6f * u), style = Stroke(1.5.dp.toPx()))
                        }

                        // Hamstrings
                        val hamCol = heatColor(FlexMuscleRegion.Hamstrings)
                        drawRoundRect(hamCol, Offset(33f * u, 100f * v), Size(14f * u, 33f * v), CornerRadius(6f * u))
                        drawRoundRect(hamCol, Offset(53f * u, 100f * v), Size(14f * u, 33f * v), CornerRadius(6f * u))
                        if (selectedRegion == FlexMuscleRegion.Hamstrings) {
                            drawRoundRect(ink, Offset(33f * u, 100f * v), Size(14f * u, 33f * v), CornerRadius(6f * u), style = Stroke(1.5.dp.toPx()))
                            drawRoundRect(ink, Offset(53f * u, 100f * v), Size(14f * u, 33f * v), CornerRadius(6f * u), style = Stroke(1.5.dp.toPx()))
                        }
                    }

                    // Calves (visible both sides)
                    val calfCol = heatColor(FlexMuscleRegion.Calves)
                    drawRoundRect(calfCol, Offset(34f * u, 137f * v), Size(12f * u, 34f * v), CornerRadius(5f * u))
                    drawRoundRect(calfCol, Offset(54f * u, 137f * v), Size(12f * u, 34f * v), CornerRadius(5f * u))
                    if (selectedRegion == FlexMuscleRegion.Calves) {
                        drawRoundRect(ink, Offset(34f * u, 137f * v), Size(12f * u, 34f * v), CornerRadius(5f * u), style = Stroke(1.5.dp.toPx()))
                        drawRoundRect(ink, Offset(54f * u, 137f * v), Size(12f * u, 34f * v), CornerRadius(5f * u), style = Stroke(1.5.dp.toPx()))
                    }
                }
            }

            // Selectable 9-Region Heatmap Breakdown Column
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                regions.forEach { d ->
                    val sel = d.region == selectedRegion
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                            .border(
                                1.dp,
                                if (sel) ink else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                onSelectRegion(d.region)
                                onToggleView(d.region.isBackDefault)
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (d.effectiveSets > 0.0) Signal.copy(alpha = (0.35f + 0.65f * d.intensity01).coerceIn(0.35f, 1f)) else mutedOutline)
                            )
                            Text(
                                d.region.title,
                                fontSize = 11.5.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) ink else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Text(
                            number(d.effectiveSets),
                            fontFamily = mono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (d.effectiveSets > 0.0) signalInk() else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FlexRouteReplayCanvas(
    primaryRoute: List<ShareRoutePoint>,
    compareRoute: List<ShareRoutePoint>? = null,
    replayFraction: Float,
    hideEnds: Boolean = false,
    modifier: Modifier = Modifier
) {
    val segsA = remember(primaryRoute, hideEnds) {
        ShareRoute(listOf(primaryRoute)).privateSegments(hideEnds).ifEmpty { listOf(primaryRoute) }
    }
    val combinedPts = remember(segsA, compareRoute) {
        val allSegs = mutableListOf<List<ShareRoutePoint>>()
        allSegs.addAll(segsA)
        if (!compareRoute.isNullOrEmpty()) allSegs.add(compareRoute)
        projectShareRoute(allSegs)
    }
    val projA = combinedPts.firstOrNull().orEmpty()
    val projB = if (!compareRoute.isNullOrEmpty() && combinedPts.size >= 2) combinedPts[1] else emptyList()
    val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Canvas(modifier.clip(IndustrialShape).background(MaterialTheme.colorScheme.surfaceContainerLowest).border(1.dp, MaterialTheme.colorScheme.outlineVariant, IndustrialShape)) {
        // Subtle technical dot matrix backdrop
        val step = 18.dp.toPx()
        var gx = step
        while (gx < size.width) {
            var gy = step
            while (gy < size.height) {
                drawCircle(grid, 0.9.dp.toPx(), Offset(gx, gy))
                gy += step
            }
            gx += step
        }

        if (projA.size < 2) return@Canvas
        val pad = 18.dp.toPx()
        val w = (size.width - pad * 2f).coerceAtLeast(1f)
        val h = (size.height - pad * 2f).coerceAtLeast(1f)

        fun toOffset(p: ShareRouteXY) = Offset(pad + p.x * w, pad + p.y * h)

        // Optional comparison route in muted dashed/translucent stroke
        if (projB.size >= 2) {
            val pathB = Path().apply {
                projB.forEachIndexed { idx, p ->
                    val o = toOffset(p)
                    if (idx == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
                }
            }
            drawPath(
                pathB,
                color = muted.copy(alpha = 0.55f),
                style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            )
        }

        // Faint full path silhouette
        val fullPath = Path().apply {
            projA.forEachIndexed { idx, p ->
                val o = toOffset(p)
                if (idx == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
            }
        }
        drawPath(fullPath, Signal.copy(alpha = 0.22f), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Animated progress path up to replayFraction
        val clamped = replayFraction.coerceIn(0f, 1f)
        val exactPos = clamped * (projA.size - 1)
        val endIdx = exactPos.toInt().coerceIn(0, projA.lastIndex)
        val subFrac = exactPos - endIdx

        val replayPath = Path().apply {
            val firstO = toOffset(projA.first())
            moveTo(firstO.x, firstO.y)
            for (i in 1..endIdx) {
                val o = toOffset(projA[i])
                lineTo(o.x, o.y)
            }
            if (endIdx < projA.lastIndex) {
                val a = toOffset(projA[endIdx])
                val b = toOffset(projA[endIdx + 1])
                lineTo(a.x + (b.x - a.x) * subFrac, a.y + (b.y - a.y) * subFrac)
            }
        }
        drawPath(replayPath, Signal, style = Stroke(3.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Start marker
        val startOff = toOffset(projA.first())
        drawCircle(ink, 5.5.dp.toPx(), startOff)
        drawCircle(Color(0xFF34D399), 3.dp.toPx(), startOff)

        // End marker
        val endOff = toOffset(projA.last())
        drawCircle(ink, 5.dp.toPx(), endOff)
        drawCircle(Signal, 2.5.dp.toPx(), endOff)

        // Active runner marker along interpolated path
        val runnerOff = if (endIdx < projA.lastIndex) {
            val a = toOffset(projA[endIdx])
            val b = toOffset(projA[endIdx + 1])
            Offset(a.x + (b.x - a.x) * subFrac, a.y + (b.y - a.y) * subFrac)
        } else endOff

        drawCircle(Signal.copy(alpha = 0.25f), 11.dp.toPx(), runnerOff)
        drawCircle(Color.White, 5.5.dp.toPx(), runnerOff)
        drawCircle(Signal, 3.5.dp.toPx(), runnerOff)
    }
}

@Composable
internal fun FlexBeforeAfterPhotoSlider(
    beforeLabel: String,
    beforeBitmap: ImageBitmap?,
    afterLabel: String,
    afterBitmap: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    var splitFraction by remember(beforeLabel, afterLabel) { mutableFloatStateOf(0.5f) }
    var boxW by remember { mutableIntStateOf(1) }
    val mono = LocalTamoType.current.mono

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(IndustrialShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, IndustrialShape)
                .onSizeChanged { boxW = it.width.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        splitFraction = (change.position.x / boxW).coerceIn(0.06f, 0.94f)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        splitFraction = (pos.x / boxW).coerceIn(0.06f, 0.94f)
                    }
                }
        ) {
            // Base layer: After photo (full frame)
            if (afterBitmap != null) {
                Image(afterBitmap, "After: $afterLabel", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                MissingProgressPhotoFrame("After photo unavailable", "Local file missing on this device.", Modifier.fillMaxSize())
            }

            // Clipped left layer: Before photo
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(right = size.width * splitFraction) {
                            this@drawWithContent.drawContent()
                        }
                    }
            ) {
                if (beforeBitmap != null) {
                    Image(beforeBitmap, "Before: $beforeLabel", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    MissingProgressPhotoFrame("Before photo unavailable", "Local file missing on this device.", Modifier.fillMaxSize())
                }
            }

            // Corner badges
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("BEFORE", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(Signal)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("AFTER", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            // Tactile divider line & scrub handle
            val handleOffsetDp = with(androidx.compose.ui.platform.LocalDensity.current) {
                (boxW * splitFraction).toDp()
            }
            Box(
                Modifier
                    .offset(x = handleOffsetDp - 1.dp)
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(Color.White)
            )
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = handleOffsetDp - 16.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, Signal, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("<>", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(beforeLabel, fontFamily = mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(afterLabel, fontFamily = mono, fontSize = 10.sp, color = signalInk(), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
    }
}
