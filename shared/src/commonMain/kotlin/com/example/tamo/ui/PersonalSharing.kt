package com.example.tamo.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.tamo.character.*

@Composable
fun PersonalPage(screen: Screen,s: PrototypeState,n: Navigator) {
    when(screen.route) {
        Route.Profile -> {
            var draftName by remember { mutableStateOf(s.name) }
            var draftAge by remember { mutableStateOf(s.age) }
            var draftHeight by remember { mutableStateOf(s.height) }
            var draftWeight by remember { mutableStateOf(s.weight) }
            var draftTarget by remember { mutableStateOf(s.targetWeight) }
            var draftGender by remember { mutableStateOf(s.gender) }
            var draftExp by remember { mutableStateOf(s.experience) }
            var draftActivity by remember { mutableStateOf(s.activityLevel) }
            var draftMinutes by remember { mutableStateOf(s.preferredMinutes.toString()) }
            val draftGoals = remember { mutableStateListOf(*s.goals.toTypedArray()) }
            var draftMode by remember { mutableStateOf(s.trainingMode) }
            var draftHomeGear by remember { mutableStateOf(s.homeGear) }
            val draftGymGear = remember { mutableStateListOf(*s.gymGear.toTypedArray()) }
            val hasChanges = draftName != s.name || draftAge != s.age || draftHeight != s.height ||
                draftWeight != s.weight || draftTarget != s.targetWeight || draftGender != s.gender ||
                draftExp != s.experience || draftActivity != s.activityLevel ||
                draftMinutes != s.preferredMinutes.toString() || draftGoals.toList() != s.goals.toList() ||
                draftMode != s.trainingMode || draftHomeGear != s.homeGear ||
                draftGymGear.toSet() != s.gymGear.toSet()
            DisposableEffect(hasChanges) {
                n.backGuard = if (hasChanges) {
                    {
                        n.confirm("Discard profile edits?", "Your unsaved changes will be lost.", "Discard") { n.forceBack() }
                        true
                    }
                } else null
                onDispose { n.backGuard = null }
            }
            val validation = remember(s.units, draftAge, draftHeight, draftWeight, draftTarget) {
                validateProfileInputs(s.units, draftAge, draftHeight, draftWeight, draftTarget)
            }
            val minInt = draftMinutes.toIntOrNull()?.takeIf { it in 5..180 }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Kicker("PERSONAL DETAILS", red = true)
                Heading("A little about you.")
            }
            Field("Your name",draftName){draftName=it.take(40)}
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Field("Age",draftAge,Modifier.weight(1f),keyboardType=KeyboardType.Number,isError=validation.ageError.isNotBlank(),supportingText=validation.ageError){draftAge=it.filter(Char::isDigit).take(3)}
                Field(if(s.units=="Metric")"Height · cm" else "Height · in",draftHeight,Modifier.weight(1f),keyboardType=KeyboardType.Decimal,isError=validation.heightError.isNotBlank(),supportingText=validation.heightError){draftHeight=it.filter{c->c.isDigit()||c=='.'}.take(6)}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Field(if(s.units=="Metric")"Weight · kg" else "Weight · lb",draftWeight,Modifier.weight(1f),keyboardType=KeyboardType.Decimal,isError=validation.weightError.isNotBlank(),supportingText=validation.weightError){draftWeight=it.filter{c->c.isDigit()||c=='.'}.take(6)}
                Field(if(s.units=="Metric")"Target · kg" else "Target · lb",draftTarget,Modifier.weight(1f),keyboardType=KeyboardType.Decimal,isError=validation.targetWeightError.isNotBlank(),supportingText=validation.targetWeightError){draftTarget=it.filter{c->c.isDigit()||c=='.'}.take(6)}
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("GENDER");Chips(listOf("Male","Female"),draftGender){draftGender=it}
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("YOUR GOALS (SELECT 1+)")
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    listOf("Build strength","Build muscle","Improve endurance","Manage weight","Stay active","Improve general fitness").forEach { goal ->
                        val selected = goal in draftGoals
                        ChipPill(goal, selected) {
                            if (selected) {
                                if (draftGoals.size > 1) draftGoals.remove(goal)
                                else n.notify("Keep at least one goal selected.")
                            } else draftGoals.add(goal)
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("EXPERIENCE");Chips(listOf("Beginner","Intermediate","Advanced"),draftExp){draftExp=it}
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("ACTIVITY LEVEL");Chips(listOf("Sedentary","Lightly active","Moderately active","Very active"),draftActivity){draftActivity=it}
            }
            Field("Preferred session length · min (5–180)",draftMinutes,keyboardType=KeyboardType.Number,isError=minInt==null,supportingText=if(minInt==null)"Enter 5–180 minutes." else ""){draftMinutes=it.filter(Char::isDigit).take(3)}
            TrainingModeSelector(
                s = s,
                selectedMode = draftMode,
                onModeChange = { draftMode = it },
                homeGear = draftHomeGear,
                onHomeGearChange = { draftHomeGear = it },
                gymGear = draftGymGear.toSet(),
                onToggleGymGear = { gear -> if (gear in draftGymGear) draftGymGear.remove(gear) else draftGymGear.add(gear) },
                onApplyGymPreset = { preset -> draftGymGear.clear(); draftGymGear.addAll(preset) }
            )
            Primary("Save profile", signal = true, enabled = validation.isValid && minInt != null){
                s.name = draftName.trim()
                s.age = draftAge
                s.height = draftHeight
                s.weight = draftWeight
                s.targetWeight = draftTarget
                s.updateGender(draftGender)
                s.experience = draftExp
                s.activityLevel = draftActivity
                if (minInt != null) s.preferredMinutes = minInt
                s.goals.clear(); s.goals.addAll(draftGoals)
                s.trainingMode = draftMode
                s.homeGear = draftHomeGear
                s.gymGear.clear(); s.gymGear.addAll(draftGymGear)
                n.backGuard = null
                n.forceBack()
                n.notify("Profile updated")
            }
        }
        Route.Achievements -> {
            var modeFilter by remember { mutableStateOf("All") }
            var categoryFilter by remember { mutableStateOf("All") }
            val metrics = remember(
                s.savedWorkouts.size, s.savedActivities.size, s.plans.size, s.routines.size,
                s.owned.size, s.level, s.unlockedAchievements.size, s.weightUnit, s.units,
                s.heavyLifterTargetKg, s.earlyBirdStartHour, s.nightWarriorStartHour
            ) { s.computeAchievementMetrics() }
            val snapshots = remember(metrics, s.unlockedAchievements.size) { s.achievementSnapshots(metrics) }
            val unlockedCount = s.unlockedAchievements.size
            val pct = s.achievementCompletionPercent()
            val totalAchXp = s.totalAchievementXpEarned()

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Kicker("MILESTONES & DISCIPLINE", red = true)
                Heading("Earned through effort.", "Real progress, verified offline from your workouts and streaks.")
            }

            Panel(dark = true, accent = unlockedCount > 0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Kicker("COMPLETION RATE", red = true)
                        DotValue("$pct%", fontSize = 28.sp)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill("$unlockedCount / ${snapshots.size} UNLOCKED", active = unlockedCount > 0)
                        Text(
                            "+$totalAchXp ACHIEVEMENT XP · LVL ${s.level}",
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Progress(pct / 100f)
                DotDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat(metrics.currentStreakDays.toString(), "CURRENT STREAK", "days", modifier = Modifier.weight(1f))
                    Stat(metrics.bestStreakDays.toString(), "BEST STREAK", "days", modifier = Modifier.weight(1f))
                    Stat("${metrics.validWorkoutCount + metrics.validActivityCount}", "VERIFIED SESSIONS", modifier = Modifier.weight(1f))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipStrip(listOf("All", "Unlocked", "Locked", "History"), modeFilter) { modeFilter = it }
                if (modeFilter != "History") {
                    val catItems = listOf("All") + AchievementCategory.entries.map { it.shortLabel }
                    ChipStrip(catItems, categoryFilter) { categoryFilter = it }
                }
            }

            if (modeFilter == "History") {
                if (s.achievementHistory.isEmpty()) {
                    Empty("No unlocks recorded yet", "Complete workouts, streaks, and challenges to start your milestone timeline.", "Go to training") {
                        n.root(Route.Train)
                    }
                } else {
                    Section("Unlock history (${s.achievementHistory.size})")
                    GroupedPanel {
                        s.achievementHistory.forEachIndexed { idx, entry ->
                            val dateStr = if (entry.unlockedAtMs > 0L) "${localDay(entry.unlockedAtMs)} · ${localTime(entry.unlockedAtMs)}" else "Unlocked"
                            val def = findAchievement(entry.achievementId)
                            CompactRow(
                                title = entry.title,
                                detail = "${entry.rarity.label} · +${entry.xpAwarded} XP · $dateStr",
                                icon = def?.icon ?: "award",
                                trailing = "+${entry.xpAwarded}",
                                divider = idx < s.achievementHistory.lastIndex
                            ) { n.go(Route.Achievement, entry.achievementId) }
                        }
                    }
                }
            } else {
                val filtered = snapshots.filter { snap ->
                    val matchMode = when (modeFilter) {
                        "Unlocked" -> snap.unlocked
                        "Locked" -> !snap.unlocked
                        else -> true
                    }
                    val matchCat = categoryFilter == "All" || snap.definition.category.shortLabel == categoryFilter
                    matchMode && matchCat
                }
                if (filtered.isEmpty()) {
                    Empty("No matching achievements", "Try a broader category or finish a training session to unlock more.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filtered.chunked(2).forEach { pair ->
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { snap ->
                                    val def = snap.definition
                                    val rarityColor = def.rarity.accentColor
                                    val unlocked = snap.unlocked
                                    val borderModifier = if (unlocked) {
                                        Modifier.border(1.2.dp, rarityColor.copy(alpha = 0.72f), IndustrialShape)
                                    } else {
                                        Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, IndustrialShape)
                                    }
                                    Column(
                                        Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(IndustrialShape)
                                            .background(if (unlocked) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow)
                                            .then(borderModifier)
                                            .clickable { n.go(Route.Achievement, def.id) }
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (unlocked) rarityColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer)
                                                    .border(1.dp, if (unlocked) rarityColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Glyph(snap.displayIcon, Modifier.size(18.dp), if (unlocked) rarityColor else MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    def.rarity.label.uppercase(),
                                                    fontFamily = LocalTamoType.current.mono,
                                                    fontSize = 8.5.sp,
                                                    letterSpacing = 0.8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (unlocked) rarityColor else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    if (unlocked) "DONE · +${def.xpReward} XP" else if (def.isHidden) "HIDDEN" else "${(snap.progress * 100).toInt()}%",
                                                    fontFamily = LocalTamoType.current.mono,
                                                    fontSize = 9.5.sp,
                                                    color = if (unlocked) signalInk() else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            snap.displayTitle,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (def.isHidden && !unlocked) "Discover through real training" else snap.progressText,
                                            fontFamily = LocalTamoType.current.mono,
                                            fontSize = 9.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.weight(1f))
                                        Progress(if (def.isHidden && !unlocked) 0f else snap.progress)
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        Route.Achievement -> {
            val snapshot = s.achievementSnapshots().find {
                it.definition.id == screen.arg ||
                    it.definition.title.equals(screen.arg, ignoreCase = true) ||
                    it.definition.legacyBadgeName?.equals(screen.arg, ignoreCase = true) == true
            } ?: s.achievementSnapshots().first()
            val def = snapshot.definition
            val unlocked = snapshot.unlocked
            val rarityColor = def.rarity.accentColor
            val isRareOrAbove = unlocked && (def.isHidden || def.rarity in setOf(AchievementRarity.Rare, AchievementRarity.Epic, AchievementRarity.Legendary))

            Panel(dark = unlocked, accent = unlocked) {
                Box(Modifier.fillMaxWidth().height(144.dp), contentAlignment = Alignment.Center) {
                    if (isRareOrAbove && !s.reducedMotion) {
                        val spin by rememberInfiniteTransition(label = "ach_detail_particles").animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(tween(7200, easing = androidx.compose.animation.core.LinearEasing)),
                            label = "ach_angle"
                        )
                        Canvas(Modifier.fillMaxSize()) {
                            val radius = size.minDimension * 0.4f
                            for (i in 0 until 10) {
                                val rad = (spin + i * 36.0) * kotlin.math.PI / 180.0
                                drawCircle(
                                    color = rarityColor.copy(alpha = 0.45f),
                                    radius = if (i % 2 == 0) 2.2.dp.toPx() else 1.4.dp.toPx(),
                                    center = androidx.compose.ui.geometry.Offset(
                                        (center.x + radius * kotlin.math.cos(rad)).toFloat(),
                                        (center.y + radius * kotlin.math.sin(rad)).toFloat()
                                    )
                                )
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier
                                    .size(90.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (unlocked) rarityColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow)
                                    .border(1.5.dp, if (unlocked) rarityColor else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Glyph(snapshot.displayIcon, Modifier.size(48.dp), if (unlocked) rarityColor else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (unlocked) {
                            Box(Modifier.weight(1f)) {
                                Avatar(s.appearance, 128.dp, motion = CharacterMotion.Celebrate, interactive = !s.reducedMotion)
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(def.rarity.label.uppercase(), active = unlocked)
                    Kicker("${def.category.label.uppercase()} · +${def.xpReward} XP", red = unlocked)
                }
                Heading(snapshot.displayTitle, snapshot.displayDescription)
            }

            Panel {
                if (unlocked && snapshot.unlockedAtMs != null && snapshot.unlockedAtMs > 0L) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Kicker("UNLOCKED ON")
                        Text(
                            "${localDay(snapshot.unlockedAtMs)} · ${localTime(snapshot.unlockedAtMs)}",
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 11.5.sp,
                            color = rarityColor
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
                Kicker("PROGRESS")
                Progress(if (def.isHidden && !unlocked) 0f else snapshot.progress)
                Text(
                    snapshot.progressText,
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (unlocked) {
                Primary("Share achievement", signal = true) {
                    s.prepareFlexShare(def.title)
                    n.go(Route.Share)
                }
            } else {
                val (ctaLabel, ctaRoute) = when {
                    def.id in setOf("exercise_first_move", "exercise_runner_start", "exercise_two_wheels", "exercise_going_places", "exercise_cardio_explorer", "hiking_first", "hiking_ele_100", "hiking_ele_500", "hiking_ele_1000", "hiking_5k", "hiking_10k", "hiking_mountain_explorer", "hiking_elevation_master") -> "Go to Move" to Route.Move
                    def.id in setOf("dev_first_custom", "dev_routine_creator") -> "Create custom routine" to Route.RoutineEdit
                    def.id in setOf("consistency_no_excuses", "dev_recovery_matters", "dev_goal_achiever") -> "Open Planner" to Route.Planner
                    def.id in setOf("dev_fresh_fit") -> "Visit The TAMO Edit" to Route.Shop
                    def.id in setOf("strength_heavy_lifter", "workout_early_bird", "workout_night_warrior") -> "Configure milestone in Settings" to Route.WorkoutPrefs
                    def.id == "hidden_dawn_bringer" -> "Play Bukang-Liwayway" to Route.Game
                    else -> "Go to Train" to Route.Train
                }
                Primary(ctaLabel, signal = true) {
                    if (ctaRoute in MainRoutes) n.root(ctaRoute)
                    else {
                        if (ctaRoute == Route.RoutineEdit) s.editRoutine(null)
                        n.go(ctaRoute)
                    }
                }
            }
        }
        Route.Rank -> RankDashboardScreen(s, n)
        Route.RankCalculator -> RankCalculatorScreen(s, n)
        Route.Level -> {
            Kicker("YOUR COMPANION'S JOURNEY",red=true);Heading("Growing with you.")
            Panel(dark = true) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DotValue("LVL.${s.level.toString().padStart(2,'0')}", fontSize = 21.sp)
                        Text("${s.xp} / ${s.xpTarget} XP", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Progress((s.xp / s.xpTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f))
                        Text("${(s.xpTarget - s.xp).coerceAtLeast(0)} XP to next level", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Box(Modifier.width(78.dp)) { Avatar(s.appearance, 100.dp, idle = !s.reducedMotion, interactive = !s.reducedMotion) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Panel(Modifier.weight(1f)) { Stat(s.savedWorkouts.sumOf{it.rewardXp}.toString(),"WORKOUT XP") }
                Panel(Modifier.weight(1f)) { Stat(s.savedActivities.sumOf{it.rewardXp}.toString(),"ACTIVITY XP") }
            }
            Section("Companion attributes")
            Panel {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        if (s.unspentStatPoints > 0) "${s.unspentStatPoints} POINTS AVAILABLE" else "ALL POINTS ASSIGNED",
                        active = s.unspentStatPoints > 0
                    )
                    Text("${s.spentStatPoints} / ${s.totalStatPointsEarned} SPENT", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val maxBar = (5 + s.totalStatPointsEarned.coerceAtLeast(10)).toFloat()
                CompanionStat.entries.forEachIndexed { idx, stat ->
                    val value = s.companionStats.value(stat)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(stat.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(stat.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                value.toString().padStart(2, '0'),
                                fontFamily = LocalTamoType.current.mono,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (s.unspentStatPoints > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow)
                                    .border(1.dp, if (s.unspentStatPoints > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .semantics { contentDescription = "Add a point to ${stat.label}" }
                                    .clickable(enabled = s.unspentStatPoints > 0, role = Role.Button) {
                                        if (s.allocateStat(stat) && s.unspentStatPoints == 0) {
                                            n.notify("All companion attribute points assigned")
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Glyph("plus", Modifier.size(16.dp), if (s.unspentStatPoints > 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Progress((value / maxBar).coerceIn(0f, 1f))
                    }
                    if (idx < CompanionStat.entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
                Text(
                    "Earn +3 attribute points every time you level up. Attributes shape your companion's build and never alter logged workout records.",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (s.spentStatPoints > 0) {
                Secondary("Reset attribute points (${s.spentStatPoints})") {
                    n.confirm("Reset companion stats?", "Refund all ${s.spentStatPoints} allocated points to reassign them.", "Reset") {
                        s.resetCompanionStats()
                        n.notify("Companion points refunded")
                    }
                }
            }
            Section("Companion hunt")
            Panel(Modifier.clickable { n.go(Route.Game) }, dark = true, accent = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Kicker("FOLKLORE SURVIVAL", red = true)
                    Text("PLAY →", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = signalInk())
                }
                Text("Bukang-Liwayway", fontFamily = LocalTamoType.current.heading, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    "Put your Companion's STR, AGI, SPD & HP to the test until sunrise. Earn XP and coins back.",
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Section("How XP works")
            Panel {
                Text("Workouts: 5 XP per valid completed set, capped at 50 per session. Activities: 1 XP per completed minute, capped at 30.",fontSize=13.sp,lineHeight=20.sp)
                Text("Each saved session awards XP ÷ 5 in coins; crossing a level awards 100 bonus coins. Cosmetics never change workout performance.",fontSize=12.sp,lineHeight=18.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Secondary("Earn coins & milestones"){n.go(Route.ShopEarn)}
        }
        else->Unit
    }
}

@Composable
fun SharingPage(screen: Screen,s: PrototypeState,n: Navigator) {
    LaunchedEffect(screen.route) {
        if (screen.route == Route.Camera) {
            s.shareTemplate = "Photo"
            s.photoBackground = true
            s.shareTemplateEnabled = true
        }
    }
    when(screen.route) {
        Route.Share, Route.SharePreview, Route.Camera, Route.Gallery -> ShareEditor(s,n)
        else->Unit
    }
}
