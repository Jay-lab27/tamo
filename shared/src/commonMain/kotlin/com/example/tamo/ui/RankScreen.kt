package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.*

/**
 * Original TAMO hardware-inspired polygon Rank Emblem (no generic clip-art).
 * Combines faceted tier geometry, dot-matrix wing nodes, and inner apex core.
 */
@Composable
fun TamoRankEmblem(
    tier: TamoRankTier,
    division: String = "III",
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val accent = tier.accentColor
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.22f), Color(0xFF101116), Color(0xFF0A0B0E))
                )
            )
            .border(1.25.dp, accent.copy(alpha = 0.58f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val r = this.size.minDimension * 0.43f

            // Outer faceted crest with subtle double-bevel metallic rim
            val sides = tier.emblemSides.coerceIn(5, 10)
            val crest = Path().apply {
                for (i in 0 until sides) {
                    val ang = (-PI / 2.0) + (2.0 * PI * i / sides)
                    val x = (cx + r * cos(ang)).toFloat()
                    val y = (cy + r * sin(ang)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            val innerFrameR = r * 0.85f
            val innerFrame = Path().apply {
                for (i in 0 until sides) {
                    val ang = (-PI / 2.0) + (2.0 * PI * i / sides)
                    val x = (cx + innerFrameR * cos(ang)).toFloat()
                    val y = (cy + innerFrameR * sin(ang)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(crest, color = accent.copy(alpha = 0.14f))
            drawPath(crest, color = accent, style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Miter))
            drawPath(innerFrame, color = Color.White.copy(alpha = 0.20f), style = Stroke(width = 0.75.dp.toPx(), join = StrokeJoin.Miter))

            // Side hardware fin chevrons
            val wingsCount = (tier.ordinal + 1).coerceAtMost(4)
            for (k in 0 until wingsCount) {
                val dy = (k - (wingsCount - 1) / 2f) * (r * 0.24f)
                val xOff = r * 0.90f
                val finLen = 2.6.dp.toPx()
                drawLine(accent.copy(alpha = 0.85f), Offset(cx - xOff, cy + dy), Offset(cx - xOff + finLen, cy + dy - finLen * 0.35f), 1.4.dp.toPx(), cap = StrokeCap.Round)
                drawLine(accent.copy(alpha = 0.85f), Offset(cx + xOff, cy + dy), Offset(cx + xOff - finLen, cy + dy - finLen * 0.35f), 1.4.dp.toPx(), cap = StrokeCap.Round)
            }

            // Inner faceted core diamond/shield + diagonal specular shimmer facet
            val innerR = r * 0.50f
            val coreTop = Offset(cx, cy - innerR)
            val coreRight = Offset(cx + innerR * 0.84f, cy - innerR * 0.28f)
            val coreBotR = Offset(cx + innerR * 0.52f, cy + innerR * 0.76f)
            val coreBotL = Offset(cx - innerR * 0.52f, cy + innerR * 0.76f)
            val coreLeft = Offset(cx - innerR * 0.84f, cy - innerR * 0.28f)
            val core = Path().apply {
                moveTo(coreTop.x, coreTop.y)
                lineTo(coreRight.x, coreRight.y)
                lineTo(coreBotR.x, coreBotR.y)
                lineTo(coreBotL.x, coreBotL.y)
                lineTo(coreLeft.x, coreLeft.y)
                close()
            }
            drawPath(
                core,
                brush = Brush.verticalGradient(listOf(lerp(accent, Color.White, 0.22f), accent.copy(alpha = 0.48f)))
            )
            val topLeftFacet = Path().apply {
                moveTo(coreTop.x, coreTop.y)
                lineTo(cx, cy + innerR * 0.08f)
                lineTo(coreLeft.x, coreLeft.y)
                close()
            }
            drawPath(topLeftFacet, color = Color.White.copy(alpha = 0.28f))
            drawPath(core, color = Color.White.copy(alpha = 0.60f), style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round))

            // Clean horizontal Roman division bars below center (I = 3 bars, II = 2 bars, III = 1 bar)
            val divBars = when (division) {
                "I" -> 3
                "II" -> 2
                else -> 1
            }
            val barW = 4.2.dp.toPx()
            val gap = 2.6.dp.toPx()
            val totalW = divBars * barW + (divBars - 1) * gap
            val startX = cx - totalW / 2f
            val barY = cy + r * 0.86f
            for (d in 0 until divBars) {
                val bx = startX + d * (barW + gap)
                drawLine(
                    color = Color.White.copy(alpha = 0.92f),
                    start = Offset(bx, barY),
                    end = Offset(bx + barW, barY),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun RankDashboardScreen(s: PrototypeState, n: Navigator) {
    val mono = LocalTamoType.current.mono
    val snapshot = remember(
        s.savedWorkouts.size,
        s.savedWorkouts.firstOrNull()?.id,
        s.savedWorkouts.firstOrNull()?.volumeKg,
        s.savedActivities.size,
        s.savedActivities.firstOrNull()?.id,
        s.unlockedAchievements.size,
        s.level,
        s.weight,
        s.units
    ) {
        s.computeTamoRank()
    }
    val tierColor = snapshot.tier.accentColor
    val female = remember(s.gender, s.exerciseAthlete) {
        s.exerciseAthlete == ExerciseAthleteVariant.Female || s.gender.equals("Female", ignoreCase = true)
    }
    var mapMode by remember { mutableStateOf(MuscleMapVisualMode.RankTier) }
    var selectedRegion by remember { mutableStateOf<FlexMuscleRegion?>(FlexMuscleRegion.Chest) }
    val heatMap30 = remember(s.savedWorkouts.size, s.savedWorkouts.firstOrNull()?.id) {
        s.computeMuscleHeatMap(FlexPeriodWindow.D30).associateBy { it.region }
    }
    val rankTiersMap = remember(s.savedWorkouts.size, s.savedWorkouts.firstOrNull()?.id) {
        s.computeMuscleRankTiers()
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Kicker("COMPETITIVE RANKING", red = true)
        Heading("TAMO Rank & Balance", "Scored transparently across consistency, progression, endurance & elevation.")
    }

    // Hero Rank Header Card (Refined metallic gradient + telemetry rail + hardware restraint)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(flexCardShape())
            .background(
                Brush.linearGradient(
                    listOf(lerp(Color(0xFF14151B), tierColor, 0.08f), Color(0xFF0C0D11))
                )
            )
            .border(1.dp, tierColor.copy(alpha = 0.48f), flexCardShape())
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                TamoRankEmblem(snapshot.tier, snapshot.division, size = 72.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            snapshot.displayTitle,
                            fontFamily = LocalTamoType.current.heading,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = tierColor,
                            letterSpacing = 0.4.sp
                        )
                        Text(
                            "${snapshot.qualifiedWorkouts}W · ${snapshot.qualifiedActivities}A",
                            fontFamily = mono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF9E9EA8)
                        )
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(0.7f)) {
                            Text("LVL", fontFamily = mono, fontSize = 8.5.sp, color = Color(0xFF8C8D98))
                            Text("${s.level}", fontFamily = mono, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Column(Modifier.weight(1.2f)) {
                            Text("RANK SCORE", fontFamily = mono, fontSize = 8.5.sp, color = Color(0xFF8C8D98))
                            Text("${snapshot.totalScore} / 1000", fontFamily = mono, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Column(Modifier.weight(0.75f), horizontalAlignment = Alignment.End) {
                            Text("PROGRESS", fontFamily = mono, fontSize = 8.5.sp, color = Color(0xFF8C8D98))
                            Text("${(snapshot.tierProgress * 100).roundToInt()}%", fontFamily = mono, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = tierColor)
                        }
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF202129))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(snapshot.tierProgress.coerceIn(0.03f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(tierColor.copy(alpha = 0.65f), lerp(tierColor, Color.White, 0.16f))))
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (snapshot.pointsToNextTier > 0) "${snapshot.pointsToNextTier} pts to ${snapshot.nextRankLabel}" else "Peak rank reached",
                    fontFamily = mono,
                    fontSize = 10.sp,
                    color = Color(0xFFA0A0AA)
                )
                Text("VERIFIED LOGS ONLY", fontFamily = mono, fontSize = 9.sp, letterSpacing = 0.8.sp, color = tierColor.copy(alpha = 0.85f))
            }
        }
    }

    // Quick Navigation Tiles with Tinted Icon Badges
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Panel(Modifier.weight(1f).clickable { n.go(Route.Strength) }, compact = true) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(Signal.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) { Glyph("stats", Modifier.size(15.dp), signalInk()) }
                Text("Exercise Stats", Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Glyph("chevron", Modifier.size(12.dp), MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Panel(Modifier.weight(1f).clickable { n.go(Route.RankCalculator) }, compact = true) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFE0A938).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) { Glyph("bolt", Modifier.size(15.dp), Color(0xFFE0A938)) }
                Text("Rank Calculator", Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Glyph("chevron", Modifier.size(12.dp), MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    // Anatomical Muscle Rank Map with clean integrated studio header (zero competing white pill soup!)
    val rankBuild = FlexAnatomyBuild.fromId(s.flexAnatomyBuild)
    val resolvedRankFemale = rankBuild.resolveFemale(female)
    Section("Muscle Map", "Detailed view", index = "01") { n.go(Route.Muscles) }
    Panel(dark = true) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnatomySegmentedSwitch(
                options = listOf(
                    "Rank Tiers" to (mapMode == MuscleMapVisualMode.RankTier),
                    "30D Heat" to (mapMode == MuscleMapVisualMode.StimulusHeatmap)
                ),
                onSelectIndex = { idx ->
                    mapMode = if (idx == 0) MuscleMapVisualMode.RankTier else MuscleMapVisualMode.StimulusHeatmap
                },
                darkSurface = true
            )
            AnatomySegmentedSwitch(
                options = listOf("M" to !resolvedRankFemale, "F" to resolvedRankFemale),
                onSelectIndex = { idx -> s.flexAnatomyBuild = if (idx == 0) "Male" else "Female" },
                darkSurface = true
            )
        }
        AnatomicalFlippableBodyMap(
            female = resolvedRankFemale,
            mode = mapMode,
            visualState = AnatomicalMuscleVisualState(heatData = heatMap30, rankTiers = rankTiersMap),
            selectedRegion = selectedRegion,
            highlightPrimaryRed = true,
            darkSurface = true,
            buildOverride = rankBuild,
            onSelectRegion = { reg, _ -> selectedRegion = reg },
            onOpenProgression = { n.go(Route.Muscles) }
        )
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (mapMode == MuscleMapVisualMode.RankTier) {
                TamoRankTier.entries.forEach { t ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(t.accentColor).border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(2.dp)))
                        Text(t.title, fontFamily = mono, fontSize = 9.5.sp, color = Color(0xFFB4B6C0))
                    }
                }
            } else {
                val accent = flexAccentFill()
                val effectiveMono = LocalTamoFlexTheme.current.anatomyFinish == FlexAnatomyFinish.Monochrome
                listOf(
                    "Untrained" to stimulusHeatColor(0.0, accent, effectiveMono, true),
                    "Light" to stimulusHeatColor(2.0, accent, effectiveMono, true),
                    "Moderate" to stimulusHeatColor(6.0, accent, effectiveMono, true),
                    "High" to stimulusHeatColor(10.0, accent, effectiveMono, true)
                ).forEach { (lbl, clr) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(clr).border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(2.dp)))
                        Text(lbl, fontFamily = mono, fontSize = 9.5.sp, color = Color(0xFFB4B6C0))
                    }
                }
            }
        }
        selectedRegion?.let { reg ->
            val datum = heatMap30[reg]
            val rTier = rankTiersMap[reg]
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(reg.title.uppercase(), fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        "${datum?.effectiveSets?.let { number(it) } ?: "0"} effective sets (30D) · Tier: ${rTier?.title ?: "Unranked"}",
                        fontSize = 12.sp,
                        color = Color(0xFFA0A0AA)
                    )
                }
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF1D1E26))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable { n.go(Route.MuscleDetail, reg.name) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Inspect →", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = signalInk())
                }
            }
        }
    }

    // 5 Transparent Scoring Pillars
    Section("Scoring Breakdown", "Calculator", index = "02") { n.go(Route.RankCalculator) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        snapshot.pillars.forEach { p ->
            Panel(compact = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(p.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("${p.points} / ${p.maxPoints}", fontFamily = mono, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = signalInk())
                }
                Progress(p.progress)
                Text(p.summaryValue, fontFamily = mono, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(p.formulaNote, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (snapshot.recentMilestones.isNotEmpty()) {
        Section("Recent Milestones", index = "03")
        Panel(compact = true) {
            snapshot.recentMilestones.forEach { ms ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(tierColor))
                    Text(ms, fontSize = 12.5.sp)
                }
            }
        }
    }

    Primary("Share Fitness Rank Card", signal = true) {
        s.prepareFlexShare("Rank")
        n.go(Route.Share)
    }
}

@Composable
fun RankCalculatorScreen(s: PrototypeState, n: Navigator) {
    val mono = LocalTamoType.current.mono
    val currentRank = remember(s.savedWorkouts.size, s.savedActivities.size, s.unlockedAchievements.size, s.level) {
        s.computeTamoRank()
    }
    var weeklySessions by remember { mutableFloatStateOf(4f) }
    var extraWeeks by remember { mutableFloatStateOf(4f) }
    var extraPrs by remember { mutableFloatStateOf(3f) }
    var extraHikeEle by remember { mutableFloatStateOf(500f) }
    var extraCardioKm by remember { mutableFloatStateOf(20f) }

    val simInput = RankSimulatorInput(
        weeklySessionsTarget = weeklySessions.roundToInt(),
        extraWeeksConsistent = extraWeeks.roundToInt(),
        extraPrsCount = extraPrs.roundToInt(),
        extraHikeElevationM = extraHikeEle.roundToInt(),
        extraCardioKm = extraCardioKm.roundToInt()
    )
    val projected = remember(simInput, currentRank) {
        s.computeTamoRank(simInput)
    }
    val deltaPts = projected.totalScore - currentRank.totalScore

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Kicker("TRANSPARENT RANK FORMULA", red = true)
        Heading("Rank Calculator", "Preview how real consistency, progression PRs & trail elevation advance your rank.")
    }

    Panel(dark = true, accent = deltaPts > 0) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TamoRankEmblem(projected.tier, projected.division, size = 60.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Kicker("PROJECTED RANK", red = deltaPts > 0)
                Text(projected.displayTitle, fontFamily = LocalTamoType.current.heading, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = projected.tier.accentColor)
                Text(
                    "${projected.totalScore} / 1000 pts (${if (deltaPts >= 0) "+$deltaPts" else "$deltaPts"} vs current ${currentRank.displayTitle})",
                    fontFamily = mono,
                    fontSize = 11.sp,
                    color = Color(0xFFA0A0AA)
                )
            }
        }
        Progress(projected.tierProgress)
    }

    Panel {
        Kicker("WHAT-IF TRAINING PROJECTION", red = true)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Weekly cadence", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text("${weeklySessions.roundToInt()} sessions/wk", fontFamily = mono, fontSize = 11.sp, color = signalInk())
            }
            Slider(weeklySessions, { weeklySessions = it }, valueRange = 1f..6f, steps = 4)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Horizon", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text("${extraWeeks.roundToInt()} weeks", fontFamily = mono, fontSize = 11.sp, color = signalInk())
            }
            Slider(extraWeeks, { extraWeeks = it }, valueRange = 0f..24f)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("New progression PRs", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text("+${extraPrs.roundToInt()} PRs", fontFamily = mono, fontSize = 11.sp, color = signalInk())
            }
            Slider(extraPrs, { extraPrs = it }, valueRange = 0f..25f)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Hiking elevation gain", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text("+${extraHikeEle.roundToInt()} m", fontFamily = mono, fontSize = 11.sp, color = signalInk())
            }
            Slider(extraHikeEle, { extraHikeEle = it }, valueRange = 0f..3000f)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Cardio / trail distance", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text("+${extraCardioKm.roundToInt()} km", fontFamily = mono, fontSize = 11.sp, color = signalInk())
            }
            Slider(extraCardioKm, { extraCardioKm = it }, valueRange = 0f..120f)
        }
        Secondary("Reset to my current data") {
            weeklySessions = 0f; extraWeeks = 0f; extraPrs = 0f; extraHikeEle = 0f; extraCardioKm = 0f
        }
    }

    Section("Anti-Farming & Fairness Rules", index = "01")
    Panel(compact = true) {
        Text("• App opens never grant Rank Points or XP.", fontSize = 12.sp)
        Text("• Strength sets must be marked completed with valid load/reps.", fontSize = 12.sp)
        Text("• Max 2 workouts & 2 outdoor activities per day count for session points.", fontSize = 12.sp)
        Text("• Strength scoring normalizes against your body weight (est. 1RM / BW) + personal progression deltas rather than raw weight lifted.", fontSize = 12.sp)
        Text("• Recovery days do not drop your Consistency pillar.", fontSize = 12.sp)
    }

    Section("All TAMO Ranks", index = "02")
    Panel(compact = true) {
        TamoRankTier.entries.forEach { tier ->
            val current = tier == currentRank.tier
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TamoRankEmblem(tier, "I", size = 38.dp)
                Column(Modifier.weight(1f)) {
                    Text(tier.title.uppercase(), fontFamily = mono, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tier.accentColor)
                    Text("${tier.minScore}–${tier.nextThreshold} Rank Pts", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (current) StatusPill("CURRENT", active = true)
            }
        }
    }
}
