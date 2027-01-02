package com.example.tamo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class FlexSection(val title: String) {
    Overview("Overview"),
    Workouts("Workouts"),
    Activities("Activities"),
    Routes("Routes"),
    Body("Body"),
    Achievements("Achievements"),
    Records("Records")
}

@Composable
internal fun FlexHubScreen(
    s: PrototypeState,
    n: Navigator,
    initialArg: String = ""
) {
    val initialSec = remember(initialArg) {
        FlexSection.entries.firstOrNull { it.name.equals(initialArg, ignoreCase = true) } ?: FlexSection.Overview
    }
    var section by remember(initialSec) { mutableStateOf(initialSec) }
    var window by remember { mutableStateOf(FlexPeriodWindow.D7) }
    val mono = LocalTamoType.current.mono

    // Compact Editorial FLEX Header + Theme Look & Card Studio Shortcuts
    val flexStyle = LocalTamoFlexTheme.current
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Kicker("TAMO · FLEX PORTFOLIO", red = true)
            Heading("See your proof.", "Real workouts, routes, PRs & body progress.")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clickable { n.go(Route.Appearance) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(flexStyle.accentFill))
                Text("LOOK", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            Row(
                Modifier
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .background(flexStyle.accentFill)
                    .clickable {
                        s.applyFlexTodayAuto()
                        n.go(Route.Share)
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Glyph("share", Modifier.size(14.dp), flexStyle.onAccentFill)
                Text("STUDIO", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = flexStyle.onAccentFill)
            }
        }
    }

    // 7-Section Floating Pill Navigation Rail (matches TAMO floating dock language)
    val railScroll = rememberScrollState()
    LaunchedEffect(section) {
        val idx = FlexSection.entries.indexOf(section).coerceAtLeast(0)
        if (idx >= 3) railScroll.animateScrollTo(idx * 180)
        else if (idx == 0) railScroll.animateScrollTo(0)
    }
    val railShape = RoundedCornerShape((flexStyle.cardRadius + 4.dp).coerceAtLeast(16.dp))
    val pillItemShape = RoundedCornerShape(flexStyle.cardRadius.coerceAtLeast(12.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .clip(railShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f), railShape)
            .horizontalScroll(railScroll)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlexSection.entries.forEach { sec ->
            val sel = section == sec
            val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Row(
                Modifier
                    .heightIn(min = 36.dp)
                    .tamoPressScale(interaction, pressedScale = 0.96f)
                    .clip(pillItemShape)
                    .background(if (sel) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent)
                    .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Tab) {
                        section = sec
                    }
                    .padding(horizontal = 13.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (sel) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(flexStyle.accentFill))
                }
                Text(
                    sec.title.uppercase(),
                    fontFamily = mono,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    color = if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    when (section) {
        FlexSection.Overview -> FlexOverviewTab(s, n, window, onWindowChange = { window = it }, onJump = { section = it })
        FlexSection.Workouts -> FlexWorkoutsTab(s, n, window, onWindowChange = { window = it })
        FlexSection.Activities -> FlexActivitiesTab(s, n, window, onWindowChange = { window = it }, onOpenRoutes = { section = FlexSection.Routes })
        FlexSection.Routes -> FlexRoutesTab(s, n)
        FlexSection.Body -> FlexBodyTab(s, n)
        FlexSection.Achievements -> FlexAchievementsTab(s, n)
        FlexSection.Records -> FlexRecordsTab(s, n)
    }
}

@Composable
private fun FlexWindowSelector(window: FlexPeriodWindow, onChange: (FlexPeriodWindow) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FlexPeriodWindow.entries.forEach { w ->
            ChipPill(w.label, window == w) { onChange(w) }
        }
    }
}

@Composable
private fun FlexMetricTile(
    title: String,
    value: String,
    unit: String = "",
    deltaText: String = "",
    deltaPositive: Boolean? = null,
    sub: String = "",
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val mono = LocalTamoType.current.mono
    val flexStyle = LocalTamoFlexTheme.current
    val cardShape = flexCardShape()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Column(
        modifier
            .heightIn(min = 104.dp)
            .clip(cardShape)
            .background(if (isDark) flexStyle.cardSurface else MaterialTheme.colorScheme.surfaceContainerLow)
            .border(flexStyle.borderWidth, MaterialTheme.colorScheme.outlineVariant, cardShape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(Modifier.size(4.5.dp).clip(CircleShape).background(flexStyle.accentFill.copy(alpha = 0.85f)))
                Text(
                    title.uppercase(),
                    fontFamily = mono,
                    fontSize = 8.5.sp,
                    lineHeight = 11.sp,
                    letterSpacing = 0.55.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (deltaText.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                val deltaColor = when (deltaPositive) {
                    true -> Color(0xFF34D399)
                    false -> MaterialTheme.colorScheme.onSurfaceVariant
                    null -> signalInk()
                }
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(deltaColor.copy(alpha = 0.14f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        deltaText,
                        fontFamily = mono,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        color = deltaColor
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                value,
                fontFamily = LocalTamoType.current.heading,
                fontSize = 23.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (unit.isNotBlank()) {
                Text(" $unit", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 2.dp))
            }
        }
        if (sub.isNotBlank()) {
            Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ------------------------------------------------------------------ 1. OVERVIEW

@Composable
private fun FlexOverviewTab(
    s: PrototypeState,
    n: Navigator,
    window: FlexPeriodWindow,
    onWindowChange: (FlexPeriodWindow) -> Unit,
    onJump: (FlexSection) -> Unit
) {
    val mono = LocalTamoType.current.mono
    val stepCtrl = LocalStepCounter.current
    val todaySteps = s.effectiveStepsToday(stepCtrl.sensorStepsToday)
    val overview = remember(window, s.savedWorkouts.size, s.savedActivities.size, todaySteps, s.units, s.weightUnit, s.unlockedAchievements.size) {
        s.computeFlexOverview(window, todaySteps = todaySteps)
    }
    val imperial = s.units == "Imperial"
    val distUnit = if (imperial) "mi" else "km"
    val wUnit = normalizeWeightUnit(s.weightUnit)
    fun dDist(km: Double) = number(if (imperial) km * 0.621371 else km)

    FlexWindowSelector(window, onWindowChange)

    // Hero Summary Spotlight Card (subtle Nothing-OS gradient surface)
    val flexStyle = LocalTamoFlexTheme.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val heroGrad = if (isDark) {
        Brush.verticalGradient(listOf(flexStyle.cardSurface, flexStyle.cardLow))
    } else {
        Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainer))
    }
    val heroShape = flexCardShape()

    Box(
        Modifier
            .fillMaxWidth()
            .clip(heroShape)
            .background(heroGrad)
            .border(flexStyle.borderWidth, if (overview.totalSessions > 0) flexStyle.accentFill.copy(alpha = 0.52f) else MaterialTheme.colorScheme.outlineVariant, heroShape)
    ) {
        if (isDark) {
            Canvas(Modifier.matchParentSize()) {
                val step = 16.dp.toPx()
                val dot = 0.85.dp.toPx()
                val c = Color.White.copy(alpha = 0.045f)
                var yy = step * 0.6f
                while (yy < size.height) {
                    var xx = step * 0.6f
                    while (xx < size.width) {
                        drawCircle(c, dot, androidx.compose.ui.geometry.Offset(xx, yy))
                        xx += step
                    }
                    yy += step
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Kicker("WEEKLY & ${window.label.uppercase()} SUMMARY", red = true)
                StatusPill("${overview.currentStreakDays}D STREAK", active = overview.currentStreakDays > 0)
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val goalTarget = overview.weeklyGoalTarget.coerceAtLeast(1)
                val goalFrac = (overview.weeklyGoalCompleted.toFloat() / goalTarget).coerceIn(0f, 1f)
                val distTargetKm = s.weeklyTargets.kilometres.takeIf { it > 0.0 } ?: 10.0
                val distFrac = (overview.totalDistanceKm / distTargetKm).toFloat().coerceIn(0f, 1f)
                FlexActivityRingsGauge(
                    workoutGoalFrac = goalFrac,
                    moveDistFrac = distFrac,
                    streakDays = overview.currentStreakDays,
                    centerTitle = "${overview.weeklyGoalCompleted}/${overview.weeklyGoalTarget}",
                    centerSub = "WEEK GOAL"
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stat(overview.totalSessions.toString(), "SESSIONS COMPLETED")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Stat(clock(overview.totalDurationSec), "DURATION", modifier = Modifier.weight(1f))
                        Stat(dDist(overview.walkingDistanceKm + overview.joggingDistanceKm), "WALK+JOG", distUnit, modifier = Modifier.weight(1f))
                    }
                }
            }

            DotDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("EST. CALORIES BURNED", fontFamily = mono, fontSize = 9.sp, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "~${overview.estimatedCaloriesKcal} kcal (est.)",
                        fontFamily = mono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(overview.highlightLabel, fontFamily = mono, fontSize = 9.sp, color = signalInk(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(overview.highlightValue, fontFamily = LocalTamoType.current.heading, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    FlexQuickAccess(s, n, onJump)

    // Instant "READY TO FLEX" Live Card Showcase & 1-Tap Gym-Ready Launchers (Auto-detected from Today's Schedule / Activity)
    val todayFlex = remember(s.savedWorkouts.size, s.savedActivities.size, s.plans.size, s.restDays.size, s.workoutActive, s.workoutName) {
        s.resolveTodayFlex()
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(heroShape)
            .background(if (isDark) flexStyle.cardSurface else MaterialTheme.colorScheme.surfaceContainerLow)
            .border(flexStyle.borderWidth, MaterialTheme.colorScheme.outlineVariant, heroShape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(96.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, flexStyle.accentFill.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .clickable {
                    s.applyFlexTodayAuto()
                    n.go(Route.Share)
                }
        ) {
            FlexCardArtwork(s = s, interactive = false)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Kicker("${todayFlex.badge} · ${todayFlex.label.uppercase()}", red = true)
            Text(
                "Pose in the mirror with unobstructed stats, or share a clean card.",
                fontSize = 12.sp,
                lineHeight = 16.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Mirror Pose" to {
                        s.applyFlexTodayAuto()
                        s.applyFlexPreset(BuiltInFlexPresets.first { it.id == "preset_mirror_flex" })
                        s.shareOverlayAnchor = "Left"
                        n.go(Route.Share)
                    },
                    "Card Only" to {
                        val m = s.applyFlexTodayAuto()
                        val presetId = if (m.isRestDay) "preset_rest_day" else "preset_journal_noir"
                        s.applyFlexPreset(BuiltInFlexPresets.first { it.id == presetId })
                        n.go(Route.Share)
                    },
                    "Strava" to {
                        val act = s.savedActivities.firstOrNull()
                        val route = act?.routePoints?.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) }
                        if (act != null) s.prepareFlexShare("Outdoor activity", act.id, route)
                        else s.applyFlexTodayAuto()
                        s.applyFlexPreset(BuiltInFlexPresets.first { it.id == "preset_strava_route" })
                        n.go(Route.Share)
                    },
                    "Rest Day" to {
                        s.applyFlexQuickDay(FlexQuickDayOptions.first { it.id == "rest" })
                        s.applyFlexPreset(BuiltInFlexPresets.first { it.id == "preset_rest_day" })
                        n.go(Route.Share)
                    }
                ).forEach { (label, action) ->
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .clickable(onClick = action)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(label.uppercase(), fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }

    if (!s.hasTraining) {
        Panel {
            Kicker("HONEST BASELINE · ZERO FABRICATED STATS")
            Text(
                "No saved workouts or activities yet. Log your first strength session or outdoor walk/run to illuminate charts, strength gains, routes, and achievements.",
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Primary("Start workout", Modifier.weight(1f), signal = true) { n.root(Route.Train) }
                Secondary("Outdoor move", Modifier.weight(1f)) { n.root(Route.Move) }
            }
        }
    }

    // Interactive Multi-Metric Activity Chart
    var chartMetric by remember { mutableStateOf(FlexChartMetric.Duration) }
    val buckets = remember(window, s.savedWorkouts.size, s.savedActivities.size) { s.buildFlexActivitySeries(window) }
    Panel(compact = true) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Kicker("INTERACTIVE ACTIVITY · ${window.shortLabel}", red = true)
            Text("TAP OR DRAG BARS", fontFamily = mono, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FlexChartMetric.entries.forEach { m ->
                ChipPill(
                    when (m) {
                        FlexChartMetric.Duration -> "Duration"
                        FlexChartMetric.WalkingDistance -> "Walking"
                        FlexChartMetric.JoggingDistance -> "Jogging"
                        FlexChartMetric.Sessions -> "Sessions"
                        FlexChartMetric.StrengthVolume -> "Volume"
                    },
                    chartMetric == m
                ) { chartMetric = m }
            }
        }
        FlexInteractiveBarChart(buckets, chartMetric, imperial, wUnit)
    }

    // 7 Progress Pillar Cards
    Section("Progress Breakdown", index = "01")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val volDelta = overview.volumeDeltaKg?.let { d ->
            val v = convertKgToDisplayValue(d, wUnit)
            "${if (v > 0) "+" else ""}${number(v)} $wUnit"
        }.orEmpty()
        val distDelta = overview.distanceDeltaKm?.let { d ->
            val dd = if (imperial) d * 0.621371 else d
            "${if (dd > 0) "+" else ""}${number(dd)} $distUnit"
        }.orEmpty()
        val sessDelta = overview.sessionsDelta?.let { "${if (it > 0) "+" else ""}$it" }.orEmpty()

        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FlexMetricTile(
                "Strength PRs",
                "${s.exerciseRecords().size}",
                "lifts",
                sub = "Track weight & rep gains",
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) { onJump(FlexSection.Workouts) }
            FlexMetricTile(
                "Consistency",
                "${overview.activeDaysInWindow}",
                "days",
                deltaText = "BEST ${overview.bestStreakDays}D",
                deltaPositive = overview.currentStreakDays > 0,
                sub = "Streak & frequency",
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) { n.go(Route.History) }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FlexMetricTile(
                "Training Volume",
                formatVolume(overview.totalVolumeKg, wUnit),
                wUnit,
                deltaText = volDelta,
                deltaPositive = (overview.volumeDeltaKg ?: 0.0) > 0,
                sub = "${overview.workoutsCount} strength workouts",
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) { onJump(FlexSection.Workouts) }
            FlexMetricTile(
                "Walk & Jog",
                dDist(overview.walkingDistanceKm + overview.joggingDistanceKm),
                distUnit,
                deltaText = distDelta,
                deltaPositive = (overview.distanceDeltaKm ?: 0.0) > 0,
                sub = "${dDist(overview.walkingDistanceKm)} walk · ${dDist(overview.joggingDistanceKm)} jog",
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) { onJump(FlexSection.Activities) }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FlexMetricTile(
                "Total Distance",
                dDist(overview.totalDistanceKm),
                distUnit,
                sub = "${s.savedActivities.count { it.routePoints.size >= 2 }} mapped GPS routes",
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) { onJump(FlexSection.Routes) }
            FlexMetricTile(
                "Sessions & PRs",
                "${overview.totalSessions}",
                "total",
                deltaText = sessDelta,
                deltaPositive = (overview.sessionsDelta ?: 0) > 0,
                sub = "All-time personal records",
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) { onJump(FlexSection.Records) }
        }
    }

    // Personal Fitness Journey Timeline
    Section("Personal Fitness Journey", "Records", index = "02") { onJump(FlexSection.Records) }
    val journey = remember(s.savedWorkouts.size, s.savedActivities.size, s.achievementHistory.size) {
        s.computeJourneyTimeline()
    }
    if (journey.isEmpty()) {
        Panel(compact = true) {
            Text("Complete your first workout or walk to begin your personal timeline.", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        Panel(compact = true) {
            journey.take(5).forEachIndexed { idx, m ->
                TimelineRow(
                    title = m.title,
                    subtitle = "${if (m.timestampMs > 0L) shortDay(localDay(m.timestampMs)) else "Saved"} · ${m.detail}",
                    trailing = m.statBadge,
                    highlight = m.isMajor,
                    isLast = idx == minOf(4, journey.lastIndex)
                ) { onJump(FlexSection.Records) }
            }
        }
    }
}

// ------------------------------------------------------------------ 2. WORKOUTS & MUSCLE HEATMAP

@Composable
private fun FlexWorkoutsTab(
    s: PrototypeState,
    n: Navigator,
    window: FlexPeriodWindow,
    onWindowChange: (FlexPeriodWindow) -> Unit
) {
    val mono = LocalTamoType.current.mono
    val wUnit = normalizeWeightUnit(s.weightUnit)

    FlexWindowSelector(window, onWindowChange)

    val loggedExNames = remember(s.savedWorkouts.size) {
        s.savedWorkouts.flatMap { it.sets.keys }.distinct()
    }
    var muscleFilter by remember { mutableStateOf("All") }
    val muscleFilters = listOf("All", "Chest", "Back", "Shoulders", "Arms", "Legs", "Core")
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        muscleFilters.forEach { m -> ChipPill(m, muscleFilter == m) { muscleFilter = m } }
    }

    val candidatePool = remember(loggedExNames, muscleFilter, s.exercises.size) {
        val base = if (loggedExNames.isNotEmpty()) {
            loggedExNames.mapNotNull { name -> s.exercises.firstOrNull { it.name == name } }
        } else {
            s.exercises.take(12)
        }
        base.filter { muscleFilter == "All" || it.muscle == muscleFilter }.map { it.name }.ifEmpty { base.map { it.name } }
    }

    var selectedExercise by remember(candidatePool) { mutableStateOf(candidatePool.firstOrNull() ?: "Barbell bench press") }
    SearchChoice("Select exercise", selectedExercise, candidatePool) { selectedExercise = it }

    val stats = remember(selectedExercise, window, s.savedWorkouts.size, s.weightUnit) {
        s.computeExerciseProgression(selectedExercise, window)
    }

    var show3dForm by remember { mutableStateOf(false) }

    // Previous -> Current -> PR Progression Card (like Bench Press example in prompt)
    Panel(dark = true, accent = stats.sessionsCount >= 2) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Kicker("${stats.exercise.muscle.uppercase()} · ${stats.exercise.equipment.uppercase()}", red = true)
                Text(stats.exercise.displayName(), fontFamily = LocalTamoType.current.heading, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { show3dForm = !show3dForm }) {
                Text(if (show3dForm) "Hide 3D" else "3D Model", fontFamily = mono, fontSize = 10.sp, color = signalInk())
            }
        }

        AnimatedVisibility(show3dForm) {
            var angle by remember { mutableFloatStateOf(0.55f) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().height(176.dp).clip(TileShape).background(Color.Black)) {
                    ExerciseViewport(
                        e = stats.exercise,
                        p = 0.5f,
                        angle = angle,
                        highlight = true,
                        modifier = Modifier.fillMaxSize(),
                        active = true,
                        onFrameBudget = {}
                    )
                }
                Chips(listOf("Front", "Angle", "Side"), when { abs(angle) < 0.2f -> "Front"; angle > 1.2f -> "Side"; else -> "Angle" }) {
                    angle = when (it) { "Front" -> 0f; "Side" -> 1.55f; else -> 0.55f }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text("PREVIOUS", fontFamily = mono, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stats.previousLabel, fontFamily = LocalTamoType.current.heading, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f)) {
                Text("CURRENT", fontFamily = mono, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stats.currentLabel, fontFamily = LocalTamoType.current.heading, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = signalInk())
            }
            Column(Modifier.weight(1f)) {
                Text("PERSONAL RECORD", fontFamily = mono, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stats.bestLabel, fontFamily = LocalTamoType.current.heading, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        DotDivider()
        Text(stats.totalImprovementLabel, fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (stats.sessionsCount >= 2) signalInk() else MaterialTheme.colorScheme.onSurfaceVariant)
    }

    // Strength Progression Line Chart
    val tracking = stats.exercise.tracking()
    val chartOptions = when (tracking) {
        SetTracking.LoadAndReps -> listOf("Weight", "Est. 1RM", "Repetitions", "Volume")
        SetTracking.LoadAndSeconds -> listOf("Weight", "Hold sec")
        SetTracking.Seconds -> listOf("Hold sec")
        SetTracking.Reps -> listOf("Repetitions")
    }
    var chartKind by remember(stats.exercise.name) { mutableStateOf(chartOptions.first()) }
    if (chartKind !in chartOptions) chartKind = chartOptions.first()

    Panel(compact = true) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            chartOptions.forEach { opt -> ChipPill(opt, chartKind == opt) { chartKind = opt } }
        }
        val chartVals = stats.points.takeLast(20).map { p ->
            when (chartKind) {
                "Weight" -> convertKgToDisplayValue(p.load, wUnit)
                "Est. 1RM" -> convertKgToDisplayValue(p.rows.mapNotNull { it.estimated1RmKg() }.maxOrNull() ?: 0.0, wUnit)
                "Volume" -> convertKgToDisplayValue(p.volume, wUnit)
                else -> if (tracking.timed()) p.seconds.toDouble() else p.reps.toDouble()
            }
        }
        val chartLabels = stats.points.takeLast(20).map { p ->
            if (p.workout.timestamp > 0L) shortDay(localDay(p.workout.timestamp)) else "Session"
        }
        val chartUnit = when (chartKind) { "Weight", "Est. 1RM", "Volume" -> wUnit; "Hold sec" -> "sec"; else -> "reps" }
        FlexInteractiveLineChart(chartVals, chartLabels, chartUnit, showEmptyNotice = "Save working sets for ${stats.exercise.displayName()} to graph progression.")
    }

    // Muscle Group Stimulus Heatmap (Interactive Anatomical Front + Back Map!)
    Section("Muscle Group Stimulus", "Detailed view", index = "01") { n.go(Route.Muscles) }
    val heatData = remember(window, s.savedWorkouts.size) { s.computeMuscleHeatMap(window) }
    val heatByRegion = remember(heatData) { heatData.associateBy { it.region } }
    val femaleFlex = remember(s.gender, s.exerciseAthlete) {
        s.exerciseAthlete == ExerciseAthleteVariant.Female || s.gender.equals("Female", ignoreCase = true)
    }
    var selectedRegion by remember { mutableStateOf(FlexMuscleRegion.Chest) }

    Panel {
        val activeFinish = FlexAnatomyFinish.fromId(s.flexAnatomyFinish)
        val activeBuild = FlexAnatomyBuild.fromId(s.flexAnatomyBuild)
        val resolvedHubFemale = activeBuild.resolveFemale(femaleFlex)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            AnatomySegmentedSwitch(
                options = listOf(
                    "Sculpted" to (activeFinish == FlexAnatomyFinish.Sculpted),
                    "Wire" to (activeFinish == FlexAnatomyFinish.Wireframe),
                    "Mono" to (activeFinish == FlexAnatomyFinish.Monochrome)
                ),
                onSelectIndex = { idx ->
                    s.flexAnatomyFinish = when (idx) {
                        1 -> FlexAnatomyFinish.Wireframe.id
                        2 -> FlexAnatomyFinish.Monochrome.id
                        else -> FlexAnatomyFinish.Sculpted.id
                    }
                }
            )
            AnatomySegmentedSwitch(
                options = listOf("M" to !resolvedHubFemale, "F" to resolvedHubFemale),
                onSelectIndex = { idx -> s.flexAnatomyBuild = if (idx == 0) "Male" else "Female" }
            )
        }
        AnatomicalDualBodyMapCard(
            title = "MUSCLE STIMULUS MAP",
            subtitleTag = "[ ${window.shortLabel} · ${if (resolvedHubFemale) "FEMALE" else "MALE"} ]",
            caption = "",
            female = resolvedHubFemale,
            mode = MuscleMapVisualMode.StimulusHeatmap,
            visualState = AnatomicalMuscleVisualState(heatData = heatByRegion),
            selectedRegion = selectedRegion,
            highlightPrimaryRed = true,
            darkCard = MaterialTheme.colorScheme.background.luminance() < 0.5f,
            anatomyFinish = activeFinish,
            showStriations = s.flexAnatomyFibers,
            buildOverride = activeBuild,
            onSelectRegion = { reg, _ -> selectedRegion = reg }
        )
        val regionDatum = heatData.firstOrNull { it.region == selectedRegion }
        DotDivider()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${selectedRegion.title.uppercase()} · ${number(regionDatum?.effectiveSets ?: 0.0)} EFFECTIVE SETS", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = signalInk())
                Text(
                    when {
                        regionDatum == null || regionDatum.effectiveSets <= 0.0 -> "No working sets logged for ${selectedRegion.title} in this window."
                        regionDatum.lastTrainedDaysAgo == 0 -> "Trained today · ${regionDatum.exerciseNames.take(3).joinToString(", ")}"
                        regionDatum.lastTrainedDaysAgo != null -> "Last trained ${regionDatum.lastTrainedDaysAgo}d ago · ${regionDatum.exerciseNames.take(3).joinToString(", ")}"
                        else -> regionDatum.exerciseNames.take(3).joinToString(", ")
                    },
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = {
                val arg = when (selectedRegion) {
                    FlexMuscleRegion.Abs -> "Core"
                    FlexMuscleRegion.Quadriceps -> "Quads"
                    FlexMuscleRegion.Arms -> "Biceps"
                    else -> selectedRegion.title
                }
                n.go(Route.MuscleDetail, arg)
            }) { Text("Inspect →", fontFamily = mono, fontSize = 10.sp, color = signalInk()) }
        }
        Text(
            "Note: Heat reflects recent training frequency & working sets (1.0 primary, 0.5 supporting) — it does not measure muscle hypertrophy size.",
            fontSize = 10.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ------------------------------------------------------------------ 3. ACTIVITIES (CARDIO & WALK/JOG)

@Composable
private fun FlexActivitiesTab(
    s: PrototypeState,
    n: Navigator,
    window: FlexPeriodWindow,
    onWindowChange: (FlexPeriodWindow) -> Unit,
    onOpenRoutes: () -> Unit
) {
    val mono = LocalTamoType.current.mono
    val imperial = s.units == "Imperial"
    val distUnit = if (imperial) "mi" else "km"
    fun dKm(km: Double) = if (imperial) km * 0.621371 else km

    FlexWindowSelector(window, onWindowChange)

    val nowMs = epochMillis()
    val cutoff = if (window == FlexPeriodWindow.ALL) 0L else nowMs - window.days * 86_400_000L
    val acts = s.savedActivities.filter { it.timestamp in cutoff..nowMs }

    val walkActs = acts.filter { it.type == "Walking" }
    val jogActs = acts.filter { it.type == "Jogging" || it.type == "Running" }
    val walkKm = walkActs.sumOf { it.distanceKm() ?: 0.0 }
    val jogKm = jogActs.sumOf { it.distanceKm() ?: 0.0 }
    val totalKm = acts.sumOf { it.distanceKm() ?: 0.0 }
    val totalDur = acts.sumOf { it.duration }

    Panel(dark = true, accent = acts.isNotEmpty()) {
        Kicker("WALKING VS JOGGING & CARDIO", red = true)
        StatPair(number(dKm(walkKm)), "WALKING ($distUnit)", number(dKm(jogKm)), "JOG & RUN ($distUnit)")
        val splitSum = (walkKm + jogKm).coerceAtLeast(0.01)
        val walkFrac = (walkKm / splitSum).toFloat().coerceIn(0f, 1f)
        if (walkKm + jogKm > 0.0) {
            Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant)) {
                if (walkFrac > 0f) Box(Modifier.fillMaxHeight().weight(walkFrac.coerceAtLeast(0.05f)).background(Color(0xFF34D399)))
                if (1f - walkFrac > 0f) Box(Modifier.fillMaxHeight().weight((1f - walkFrac).coerceAtLeast(0.05f)).background(flexAccentFill()))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Walk ${(walkFrac * 100).roundToInt()}%", fontFamily = mono, fontSize = 10.sp, color = Color(0xFF34D399))
                Text("Jog/Run ${((1f - walkFrac) * 100).roundToInt()}%", fontFamily = mono, fontSize = 10.sp, color = signalInk())
            }
        }
        DotDivider()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${acts.size} SESSIONS · ${clock(totalDur)}", fontFamily = mono, fontSize = 10.5.sp)
            Text("TOTAL ${number(dKm(totalKm))} $distUnit", fontFamily = mono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = signalInk())
        }
    }

    var metricChoice by remember { mutableStateOf(FlexChartMetric.JoggingDistance) }
    val buckets = remember(window, s.savedActivities.size) { s.buildFlexActivitySeries(window) }
    Panel(compact = true) {
        Kicker("CARDIO DISTANCE TREND", red = true)
        Chips(listOf("Jogging", "Walking", "Duration"), when (metricChoice) {
            FlexChartMetric.WalkingDistance -> "Walking"
            FlexChartMetric.Duration -> "Duration"
            else -> "Jogging"
        }) {
            metricChoice = when (it) {
                "Walking" -> FlexChartMetric.WalkingDistance
                "Duration" -> FlexChartMetric.Duration
                else -> FlexChartMetric.JoggingDistance
            }
        }
        FlexInteractiveBarChart(buckets, metricChoice, imperial, normalizeWeightUnit(s.weightUnit))
    }

    Section("Quick Track Outdoors", "Map Routes", index = "01") { onOpenRoutes() }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Walking", "Jogging", "Running").forEach { mode ->
            Secondary(mode, Modifier.weight(1f)) { n.go(Route.ActivityPrep, mode) }
        }
    }

    if (acts.isEmpty()) {
        Panel(compact = true) {
            Text("No walking, jogging, or cardio activities recorded in this window yet.", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Secondary("Log completed activity") { n.go(Route.ManualActivity) }
        }
    } else {
        Section("Recent cardio log", "Full history") { n.go(Route.History, "Outdoor") }
        GroupedPanel {
            acts.take(6).forEachIndexed { idx, a ->
                val pace = a.pace()?.let { " · $it" }.orEmpty()
                val distLabel = a.distanceKm()?.let { "${shareDistance(dKm(it))} $distUnit" } ?: clock(a.duration)
                CompactRow(
                    title = "${a.type} · $distLabel",
                    detail = "${if (a.timestamp > 0L) shortDay(localDay(a.timestamp)) else "Saved"} · ${clock(a.duration)}$pace",
                    icon = if (a.type == "Cycling") "cycle" else "route",
                    trailing = if (a.routePoints.size >= 2) "GPS" else "LOG",
                    divider = idx < minOf(5, acts.lastIndex)
                ) { n.go(Route.HistoryDetail, a.id) }
            }
        }
    }
}

// ------------------------------------------------------------------ 4. ROUTES (STRAVA-STYLE GPS HISTORY & REPLAY)

@Composable
private fun FlexRoutesTab(s: PrototypeState, n: Navigator) {
    val cache = LocalMapTileCache.current.state
    if (cache.supported) {
        Panel(compact = true) {
            Kicker("MAP READINESS", red = true)
            Text(
                when {
                    !s.onlineMapTiles -> "Online maps are off"
                    cache.isClearing -> "Updating map cache"
                    !cache.isOnline && cache.tileCount > 0 -> "Offline · cached maps available"
                    !cache.isOnline -> "Offline · no cached tiles yet"
                    else -> "Online · automatic map caching ready"
                },
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "${formatMapCacheSize(cache.cachedBytes)} stored. Nearby map tiles can load from the cache when you return. Coverage depends on the area and zoom.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!s.onlineMapTiles) {
                Secondary("Enable online maps") { s.onlineMapTiles = true }
            }
        }
    }
    val mono = LocalTamoType.current.mono
    val imperial = s.units == "Imperial"
    val distUnit = if (imperial) "mi" else "km"
    fun dDist(km: Double) = number(if (imperial) km * 0.621371 else km)

    var filterType by remember { mutableStateOf("All") }
    var viewMode by remember { mutableStateOf("Map") } // Map, Compare, List

    val matchingActs = remember(s.savedActivities.size, filterType) {
        s.savedActivities.filter {
            filterType == "All" || it.type.equals(filterType, ignoreCase = true)
        }
    }

    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("All", "Walking", "Jogging", "Running", "Cycling").forEach { t ->
            ChipPill(t, filterType == t) { filterType = t }
        }
    }
    Chips(listOf("Map & Replay", "Compare Routes", "List"), when (viewMode) {
        "Compare" -> "Compare Routes"; "List" -> "List"; else -> "Map & Replay"
    }) {
        viewMode = when (it) { "Compare Routes" -> "Compare"; "List" -> "List"; else -> "Map" }
    }

    if (matchingActs.isEmpty()) {
        Panel {
            Kicker("NO RECORDED ACTIVITIES", red = true)
            Text("Start an outdoor Walk, Jog, or Run with GPS to record real route paths, per-km splits, and interactive replays.", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Primary("Start GPS activity", signal = true) { n.go(Route.ActivityPrep, if (filterType == "All") "Running" else filterType) }
        }
        return
    }

    var selectedId by remember(matchingActs) { mutableStateOf(matchingActs.first().id) }
    val selectedAct = matchingActs.firstOrNull { it.id == selectedId } ?: matchingActs.first()
    val analytics = remember(selectedAct, s.savedActivities.size, s.units) { s.computeRouteAnalytics(selectedAct) }

    when (viewMode) {
        "List" -> {
            GroupedPanel {
                matchingActs.forEachIndexed { idx, a ->
                    val ra = s.computeRouteAnalytics(a)
                    CompactRow(
                        title = "${a.type} · ${dDist(ra.distanceKm)} $distUnit",
                        detail = "${if (a.timestamp > 0L) shortDay(localDay(a.timestamp)) else "Saved"} · ${clock(a.duration)} · ${ra.avgPaceText}",
                        icon = if (a.type == "Cycling") "cycle" else "route",
                        trailing = if (ra.hasGpsTrack) "${ra.pointCount} PTS" else "MANUAL",
                        divider = idx < matchingActs.lastIndex
                    ) {
                        selectedId = a.id
                        viewMode = "Map"
                    }
                }
            }
        }
        "Compare" -> {
            if (matchingActs.size < 2) {
                Panel {
                    Kicker("COMPARE ROUTES")
                    Text("Record at least 2 outdoor activities to overlay paths and compare pace & distance improvements.", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                var secondId by remember(matchingActs) { mutableStateOf(matchingActs.getOrElse(1) { matchingActs.first() }.id) }
                if (secondId == selectedId) secondId = matchingActs.firstOrNull { it.id != selectedId }?.id ?: selectedId
                val secondAct = matchingActs.firstOrNull { it.id == secondId } ?: matchingActs[1]
                val analyticsB = remember(secondAct, s.units) { s.computeRouteAnalytics(secondAct) }
                val cmp = remember(analytics, analyticsB) { compareRouteAnalytics(analytics, analyticsB) }

                val labelMap = matchingActs.associate { a ->
                    val d = if (a.timestamp > 0L) shortDay(localDay(a.timestamp)) else "Run"
                    a.id to "${a.type} ($d · ${dDist(a.distanceKm() ?: 0.0)} $distUnit)"
                }
                SearchChoice("Primary route (Red)", labelMap[selectedId] ?: "", matchingActs.map { it.id }) { selectedId = it }
                SearchChoice("Compare against (Dashed)", labelMap[secondId] ?: "", matchingActs.map { it.id }) { secondId = it }

                if (analytics.hasGpsTrack) {
                    FlexRouteReplayCanvas(
                        primaryRoute = selectedAct.routePoints,
                        compareRoute = secondAct.routePoints.takeIf { it.size >= 2 },
                        replayFraction = 1f,
                        hideEnds = s.hideRouteEnds,
                        modifier = Modifier.fillMaxWidth().height(210.dp)
                    )
                }
                Panel(dark = true) {
                    Kicker("ROUTE COMPARISON DELTAS", red = true)
                    val dDiffKm = if (imperial) cmp.distanceDeltaKm * 0.621371 else cmp.distanceDeltaKm
                    val paceDiff = cmp.paceDeltaSecPerKm?.let { p ->
                        val absP = abs(p)
                        "${if (p < 0) "-" else "+"}${clock(absP)}/km"
                    } ?: "N/A"
                    StatPair(
                        "${if (dDiffKm > 0) "+" else ""}${number(dDiffKm)} $distUnit",
                        "DISTANCE DELTA",
                        paceDiff,
                        "PACE DELTA (- IS FASTER)"
                    )
                    cmp.elevationGainDeltaM?.let { eg ->
                        Text("Elevation gain delta: ${if (eg > 0) "+" else ""}${eg.roundToInt()} m", fontFamily = mono, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        else -> {
            // Map & Replay View
            if (matchingActs.size > 1) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    matchingActs.take(8).forEach { a ->
                        val dateTag = if (a.timestamp > 0L) shortDay(localDay(a.timestamp)).substringBefore(" ·") else a.type
                        val km = a.routePoints.takeIf { it.size >= 2 }?.let { routeDistanceKm(it) } ?: (a.distanceKm() ?: 0.0)
                        ChipPill("${a.type.take(4)} · ${shareDistance(if (imperial) km * 0.621371 else km)} $distUnit", a.id == selectedId) {
                            selectedId = a.id
                        }
                    }
                }
            }

            var replayPlaying by remember(selectedAct.id) { mutableStateOf(false) }
            var replayFrac by remember(selectedAct.id) { mutableFloatStateOf(1f) }
            LaunchedEffect(replayPlaying, selectedAct.id) {
                if (!replayPlaying || selectedAct.routePoints.size < 2) return@LaunchedEffect
                if (replayFrac >= 0.99f) replayFrac = 0f
                while (replayPlaying && replayFrac < 1f) {
                    replayFrac = (replayFrac + 0.016f).coerceAtMost(1f)
                    delay(40L)
                }
                replayPlaying = false
            }

            Panel(dark = true, accent = analytics.hasGpsTrack) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Kicker(if (analytics.hasGpsTrack) "GPS RECORDED ROUTE" else "MEASURED ACTIVITY (NO GPS TRACK)", red = true)
                        Text(selectedAct.type, fontFamily = LocalTamoType.current.heading, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                    if (analytics.hasGpsTrack) {
                        TextButton(onClick = {
                            s.shareRoute = ShareRoute(listOf(selectedAct.routePoints))
                            n.go(Route.Map, "history")
                        }) { Text("Full Map →", fontFamily = mono, fontSize = 10.sp, color = signalInk()) }
                    }
                }

                if (analytics.hasGpsTrack) {
                    FlexRouteReplayCanvas(
                        primaryRoute = selectedAct.routePoints,
                        replayFraction = replayFrac,
                        hideEnds = s.hideRouteEnds,
                        modifier = Modifier.fillMaxWidth().height(210.dp)
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Secondary(if (replayPlaying) "Pause" else "Replay", Modifier.width(106.dp)) {
                            replayPlaying = !replayPlaying
                        }
                        Slider(
                            value = replayFrac,
                            onValueChange = { replayPlaying = false; replayFrac = it },
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = flexAccentFill(), activeTrackColor = flexAccentFill())
                        )
                    }
                } else {
                    Text(
                        "This session has no GPS coordinates (logged manually or started indoors). Start an outdoor GPS activity to see interactive route replay.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                StatPair(shareDistance(if (imperial) analytics.distanceKm * 0.621371 else analytics.distanceKm), "DISTANCE ($distUnit)", clock(selectedAct.duration), "DURATION")
                StatPair(analytics.avgPaceText, "AVG PACE", analytics.fastestSplitText, if (analytics.hasTimedSplits) "FASTEST KM" else "EST. ${analytics.estimatedKcal} KCAL")
            }

            // Splits Per Kilometer
            if (analytics.splits.isNotEmpty()) {
                Panel(compact = true) {
                    Kicker("SPLITS PER KILOMETER", red = true)
                    if (!analytics.hasTimedSplits) {
                        Text("Split timestamps unavailable on this GPX/route; geometry distances are shown.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    analytics.splits.forEach { sp ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("KM ${sp.kmIndex} (${shareDistance(sp.distanceKm)} km)", fontFamily = mono, fontSize = 11.sp)
                            Text(
                                buildString {
                                    append(sp.paceText)
                                    sp.elevationDeltaM?.let { d -> append(" · ${if (d >= 0) "+" else ""}${d.roundToInt()}m") }
                                },
                                fontFamily = mono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = signalInk()
                            )
                        }
                    }
                }
            }

            // Elevation Profile (strictly if genuine GPS altitude recorded)
            analytics.elevation?.let { ele ->
                Panel(compact = true) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Kicker("ELEVATION PROFILE (GPS)", red = true)
                        Text("+${ele.gainM.roundToInt()}m gain · ${ele.minEleM.roundToInt()}–${ele.maxEleM.roundToInt()}m", fontFamily = mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FlexInteractiveLineChart(
                        values = ele.samplesM,
                        labels = ele.samplesM.indices.map { "${((it.toFloat() / (ele.samplesM.size - 1).coerceAtLeast(1)) * 100).toInt()}%" },
                        unit = "m",
                        heightDp = 120
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Secondary("Share route card", Modifier.weight(1f)) {
                    val realRoute = selectedAct.routePoints.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) }
                    s.prepareFlexShare("Outdoor activity", selectedAct.id, realRoute)
                    n.go(Route.Share)
                }
                Secondary("Edit details", Modifier.weight(1f)) { n.go(Route.HistoryDetail, selectedAct.id) }
            }
        }
    }
}

// ------------------------------------------------------------------ 5. BODY PROGRESS & PRIVATE PHOTOS

@Composable
private fun FlexBodyTab(s: PrototypeState, n: Navigator) {
    val mono = LocalTamoType.current.mono
    val metric = s.units == "Metric"
    val wUnit = if (metric) "kg" else "lb"
    val mUnit = if (metric) "cm" else "in"
    val logs = remember(s.bodyLogs.size, s.bodyEntries.size, s.units) { s.normalizedBodyLogs() }

    Panel(dark = true) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Kicker("PRIVATE BODY LOG", red = true, modifier = Modifier.weight(1f))
            StatusPill("PRIVATE", active = s.photoPrivate)
        }
        val latestW = logs.lastOrNull { it.weightKg != null }?.weightKg?.let {
            if (metric) number(it) else number(it / 0.45359237)
        } ?: s.weight.ifBlank { "—" }
        val hDisplay = s.height.ifBlank { "—" }
        StatPair(latestW, "WEIGHT ($wUnit)", hDisplay, "HEIGHT ($mUnit)")
        Primary("Check in weight & measurements", signal = true) { n.go(Route.Measurement) }
    }

    // Body Measurement Graph Selector
    var bodyMetric by remember { mutableStateOf("Weight") }
    Chips(listOf("Weight", "Waist", "Chest", "Arms", "Thighs", "Hips"), bodyMetric) { bodyMetric = it }

    val extractedSeries = remember(logs, bodyMetric, metric) {
        logs.mapNotNull { entry ->
            val vKgOrCm = when (bodyMetric) {
                "Weight" -> entry.weightKg?.let { if (metric) it else it / 0.45359237 }
                "Waist" -> entry.waistCm?.let { if (metric) it else it / 2.54 }
                "Chest" -> entry.chestCm?.let { if (metric) it else it / 2.54 }
                "Arms" -> entry.armsCm?.let { if (metric) it else it / 2.54 }
                "Thighs" -> entry.thighsCm?.let { if (metric) it else it / 2.54 }
                "Hips" -> entry.hipsCm?.let { if (metric) it else it / 2.54 }
                else -> null
            } ?: return@mapNotNull null
            val lbl = if (entry.timestampMs > 1_000_000_000L) shortDay(localDay(entry.timestampMs))
            else entry.summaryText.substringAfter("· ", "#${entry.id.take(4)}").take(10)
            lbl to vKgOrCm
        }
    }
    val mUnitLabel = if (bodyMetric == "Weight") wUnit else mUnit
    Panel(compact = true) {
        Kicker("$bodyMetric OVER TIME".uppercase(), red = true)
        FlexInteractiveLineChart(
            values = extractedSeries.map { it.second },
            labels = extractedSeries.map { it.first },
            unit = mUnitLabel,
            showEmptyNotice = "Tap 'Check in' to record $bodyMetric entries and chart changes over time."
        )
    }

    if (s.bodyEntries.isNotEmpty()) {
        Disclosure("Measurement log (${s.bodyEntries.size})") {
            GroupedPanel {
                s.bodyEntries.toList().forEachIndexed { idx, txt ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(txt, Modifier.weight(1f), fontSize = 12.5.sp)
                        TextButton(onClick = {
                            n.confirm("Delete check-in?", "Remove \"$txt\"?", "Delete") { s.deleteBodyMeasurement(idx) }
                        }) { Text("Delete", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.error) }
                    }
                    if (idx < s.bodyEntries.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }

    // Private Progress Photographs + Interactive Before-After Slider
    Section("Progress Photographs", "Manage all", index = "01") { n.go(Route.Photos) }
    val photoStorage = LocalPhotoStorage.current
    val scope = rememberCoroutineScope()
    var photoStatus by remember { mutableStateOf("") }
    val media = rememberShareMedia(
        onPhoto = { bmp ->
            val base = "Progress · ${trainingTimestamp()}"
            var lbl = base; var i = 2
            while (lbl in s.photos) { lbl = "$base ($i)"; i++ }
            s.photos.add(0, lbl)
            s.progressPhotos[lbl] = bmp
            scope.launch(Dispatchers.Default) { photoStorage.savePhoto(lbl, bmp) }
            photoStatus = "Photo saved privately on this device."
        },
        onRoute = {},
        onResult = { photoStatus = it }
    )

    if (s.photos.size >= 2) {
        var beforeLbl by remember(s.photos.size) { mutableStateOf(s.photos.last()) }
        var afterLbl by remember(s.photos.size) { mutableStateOf(s.photos.first()) }
        var compareStyle by remember { mutableStateOf("Slider") }
        Panel {
            Kicker("BEFORE & AFTER COMPARISON", red = true)
            Chips(listOf("Slider", "Side-by-side"), compareStyle) { compareStyle = it }
            SearchChoice("Before", beforeLbl, s.photos.toList()) { beforeLbl = it }
            SearchChoice("After", afterLbl, s.photos.toList()) { afterLbl = it }
            if (compareStyle == "Slider") {
                FlexBeforeAfterPhotoSlider(
                    beforeLabel = beforeLbl,
                    beforeBitmap = s.progressPhotos[beforeLbl],
                    afterLabel = afterLbl,
                    afterBitmap = s.progressPhotos[afterLbl]
                )
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("BEFORE" to beforeLbl, "AFTER" to afterLbl).forEach { (tag, lbl) ->
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Kicker(tag, red = tag == "AFTER")
                            val bmp = s.progressPhotos[lbl]
                            if (bmp != null) Image(bmp, lbl, Modifier.fillMaxWidth().height(180.dp).clip(TileShape), contentScale = ContentScale.Crop)
                            else MissingProgressPhotoFrame("Photo unavailable", "Not found on device.", Modifier.fillMaxWidth().height(180.dp).clip(TileShape))
                            Text(lbl, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    } else {
        Panel(compact = true) {
            Text(
                if (s.photos.isEmpty()) "No private progress photos yet. Take or import photos to track your visual journey privately."
                else "Add 1 more photo to unlock the interactive Before & After slider.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (photoStatus.isNotBlank()) Text(photoStatus, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Primary("Take progress photo", Modifier.weight(1f), enabled = media.supported) { n.go(Route.Camera) }
        Secondary("Gallery (${s.photos.size})", Modifier.weight(1f), enabled = media.supported) { media.choosePhoto() }
    }
}

// ------------------------------------------------------------------ 6. ACHIEVEMENTS

@Composable
private fun FlexAchievementsTab(s: PrototypeState, n: Navigator) {
    val metrics = remember(s.savedWorkouts.size, s.savedActivities.size, s.unlockedAchievements.size, s.level, s.units, s.weightUnit) {
        s.computeAchievementMetrics()
    }
    val snapshots = remember(metrics, s.unlockedAchievements.size) { s.achievementSnapshots(metrics) }
    var catFilter by remember { mutableStateOf("All") }
    var statusFilter by remember { mutableStateOf("All") }

    Panel(dark = true, accent = s.unlockedAchievements.isNotEmpty()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Kicker("ACHIEVEMENT GALLERY", red = true)
                DotValue("${s.achievementCompletionPercent()}%", fontSize = 26.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPill("${s.unlockedAchievements.size}/${snapshots.size} UNLOCKED", active = s.unlockedAchievements.isNotEmpty())
                Text("+${s.totalAchievementXpEarned()} XP EARNED", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Progress(s.achievementCompletionPercent() / 100f)
    }

    ChipStrip(listOf("All", "Unlocked", "Locked"), statusFilter) { statusFilter = it }
    ChipStrip(listOf("All") + AchievementCategory.entries.map { it.shortLabel }, catFilter) { catFilter = it }

    val list = snapshots.filter { snap ->
        val mStat = when (statusFilter) { "Unlocked" -> snap.unlocked; "Locked" -> !snap.unlocked; else -> true }
        val mCat = catFilter == "All" || snap.definition.category.shortLabel == catFilter
        mStat && mCat
    }
    if (list.isEmpty()) {
        Panel(compact = true) { Text("No achievements match this filter.", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    } else {
        list.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { snap ->
                    val def = snap.definition
                    val rCol = def.rarity.accentColor
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(flexCardShape())
                            .background(if (snap.unlocked) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(if (snap.unlocked) 1.2.dp else 1.dp, if (snap.unlocked) rCol.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outlineVariant, flexCardShape())
                            .clickable {
                                if (snap.unlocked && s.sound) runCatching { playWorkoutBeep() }
                                n.go(Route.Achievement, def.id)
                            }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Glyph(snap.displayIcon, Modifier.size(18.dp), if (snap.unlocked) rCol else MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(def.rarity.label.uppercase(), fontFamily = LocalTamoType.current.mono, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = if (snap.unlocked) rCol else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(snap.displayTitle, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (snap.unlocked && snap.unlockedAtMs != null && snap.unlockedAtMs > 0L) "${shortDay(localDay(snap.unlockedAtMs))} · +${def.xpReward} XP" else snap.progressText,
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 9.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.weight(1f))
                        Progress(if (def.isHidden && !snap.unlocked) 0f else snap.progress)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ------------------------------------------------------------------ 7. PERSONAL RECORDS & CARD STUDIO

@Composable
private fun FlexRecordsTab(s: PrototypeState, n: Navigator) {
    val records = remember(s.savedWorkouts.size, s.savedActivities.size, s.units, s.weightUnit) {
        s.computePersonalRecordsBoard()
    }
    Panel(dark = true, accent = true) {
        Kicker("PERSONAL RECORDS BOARD", red = true)
        Text("Verified lifetime personal bests across lifting, walking, jogging, and consistency.", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    records.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { rec ->
                FlexMetricTile(
                    title = rec.title,
                    value = rec.valueText,
                    deltaText = rec.category,
                    sub = rec.subtitle,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = rec.routeTarget?.let { rt -> { n.go(rt, rec.routeArg) } }
                )
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }

    Section("Create Flex Story Card", index = "01")
    Primary("Open TAMO / FLEX Card Studio", signal = true) {
        s.applyFlexTodayAuto()
        n.go(Route.Share)
    }
}
