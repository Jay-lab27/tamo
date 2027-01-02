package com.example.tamo.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

@Composable
fun HomeDashboard(s: PrototypeState, n: Navigator) {
    val weekWork=s.periodWorkouts("Week");val weekActivities=s.periodActivities("Week")
    val weeklyVolume=weekWork.sumOf{it.volumeKg}
    val weeklyDistance=weekActivities.sumOf{it.distanceKm()?:0.0}
    val weeklySeconds=weekWork.sumOf{it.duration}+weekActivities.sumOf{it.duration}

    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
        Kicker(trainingTimestamp().substringBefore(" ·"), red = true)
        StatusPill(if(s.demo)"DEMO" else "OFFLINE", active = s.workoutActive || s.activityActive)
    }

    if(s.showCharacter) {
        val xpFrac = (s.xp / s.xpTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        Panel(Modifier.clickable { n.go(Route.Level) }, dark = true) {
            Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Kicker("COMPANION", red = true)
                        Text("${s.xp} / ${s.xpTarget} XP",fontFamily=LocalTamoType.current.mono,fontSize=10.5.sp,style=TextStyle(fontFeatureSettings="tnum"),color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DotValue("LVL.${s.level.toString().padStart(2,'0')}", fontSize = 24.sp)
                    Progress(xpFrac)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${s.coins} coins", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = signalInk())
                        Text(
                            if (s.unspentStatPoints > 0) "· +${s.unspentStatPoints} STAT PTS →" else "· VIEW PROGRESS →",
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 10.sp,
                            color = if (s.unspentStatPoints > 0) signalInk() else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Box(
                    Modifier
                        .width(88.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Avatar(s.appearance, 102.dp, idle = !s.reducedMotion, interactive = !s.reducedMotion)
                }
            }
        }
    }

    val stepController = LocalStepCounter.current
    val totalSteps = s.effectiveStepsToday(stepController.sensorStepsToday)
    val stepGoal = s.dailyStepGoal.coerceAtLeast(1)
    val stepFrac = (totalSteps.toFloat() / stepGoal).coerceIn(0f, 1f)
    val count = s.weekProgress().workouts
    val target = s.weeklyTargets.workouts

    // Bespoke split telemetry: Left dot-ring gauge (Steps) + Right segmented bar grid (Week Goal)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel(Modifier.weight(1f).fillMaxHeight().clickable { n.go(Route.Steps) }, compact = true) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Kicker("STEPS", red = stepController.active)
                Text("VIEW →", fontFamily = LocalTamoType.current.mono, fontSize = 9.5.sp, color = signalInk())
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DotRingGauge(progress = stepFrac, dotCount = 16, modifier = Modifier.size(56.dp)) {
                    Text(
                        "${(stepFrac * 100).toInt()}%",
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        number(totalSteps.toDouble()),
                        fontFamily = LocalTamoType.current.heading,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = (-0.5).sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "/ ${number(stepGoal.toDouble())}",
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Panel(Modifier.weight(1f).fillMaxHeight().clickable { n.go(Route.Planner) }, compact = true) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Kicker("WEEK GOAL")
                Text("PLAN →", fontFamily = LocalTamoType.current.mono, fontSize = 9.5.sp, color = signalInk())
            }
            Stat(if (target > 0) "$count/$target" else "OFF", "WORKOUTS")
            if (target > 0) {
                val segs = target.coerceIn(1, 7)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(segs) { idx ->
                        val filled = idx < count
                        Box(
                            Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(if (filled) flexAccentFill() else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        )
                    }
                }
            } else {
                Progress(0f)
            }
        }
    }

    // 2x2 Nothing OS Weekly Telemetry Matrix with dotted kcal divider
    @Composable
    fun TelemetryCell(label: String, value: String, unit: String = "", modifier: Modifier = Modifier) {
        val flexStyle = LocalTamoFlexTheme.current
        val tamoType = LocalTamoType.current
        Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, fontFamily = tamoType.mono, fontSize = 9.sp, letterSpacing = 1.1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, fontFamily = flexStyle.headingFont(tamoType), fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = (-0.3).sp, style = TextStyle(fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                if (unit.isNotBlank()) Text(" $unit", modifier = Modifier.padding(bottom = 1.dp), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    Panel(Modifier.clickable { n.go(Route.Stats) }, dark = true, compact = true) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Kicker("PAST 7 DAYS · FLEX", red = true)
            Text("OPEN FLEX →", fontFamily = LocalTamoType.current.mono, fontSize = 9.5.sp, letterSpacing = 1.sp, color = signalInk())
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TelemetryCell("SESSIONS", (weekWork.size + weekActivities.size).toString(), modifier = Modifier.weight(1f))
                val wUnit = normalizeWeightUnit(s.weightUnit)
                TelemetryCell("VOLUME", formatVolume(weeklyVolume, wUnit), wUnit, modifier = Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val imperial = s.units == "Imperial"
                val distValue = if (imperial) weeklyDistance * 0.621371 else weeklyDistance
                val distUnit = if (imperial) "mi" else "km"
                TelemetryCell("DISTANCE", number(distValue), distUnit, modifier = Modifier.weight(1f))
                TelemetryCell("ACTIVE TIME", clock(weeklySeconds), modifier = Modifier.weight(1f))
            }
        }
        DotDivider()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Kicker("EST. CALORIE BURN")
            Text("${number(s.estimatedKcal("Week", totalSteps).toDouble())} kcal", fontFamily = LocalTamoType.current.mono, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurface)
        }
    }

    if (s.workoutActive && !s.workoutSaved) {
        Panel(dark = true, accent = true) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StatusPill("WORKOUT IN PROGRESS", active = true)
                val setCount = s.completedSets
                Text("$setCount ${if (setCount == 1) "set" else "sets"} recorded", fontFamily = LocalTamoType.current.mono, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(s.workoutName, fontFamily = LocalTamoType.current.heading, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Primary("Resume workout", signal = true) { s.pauseWorkout(false); n.go(Route.Workout) }
        }
    } else {
        val workout = s.homeWorkout()
        Panel(dark = true, accent = true) {
            if (workout != null) {
                val plan = workout.plan
                val quickStart = (plan != null || workout.repeat) && s.canStartHomeWorkout(workout.routine)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Kicker(when { workout.repeat -> "LAST SAVED WORKOUT"; plan != null -> "PLANNED WORKOUT"; else -> "SUGGESTED WORKOUT" }, red = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable { n.go(Route.Templates) }.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Browse",
                                fontFamily = LocalTamoType.current.mono,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp,
                                color = signalInk()
                            )
                        }
                        if (s.hasTraining) {
                            Box(
                                Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable { n.go(Route.History) }.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "History",
                                    fontFamily = LocalTamoType.current.mono,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                val date = plan?.let { if (it.day == localDay()) "Today" else shortDay(it.day) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            workout.routine.name,
                            fontFamily = LocalTamoType.current.heading,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            listOfNotNull(date, "${workout.routine.minutes}m", "${workout.routine.exercises.size} ex").joinToString(" · "),
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        workout.routine.exercises.take(4).forEach { ex ->
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(ex, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                        if (workout.routine.exercises.size > 4) {
                            Box(
                                Modifier.clip(CircleShape).border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("+${workout.routine.exercises.size - 4}", fontFamily = LocalTamoType.current.mono, fontSize = 10.5.sp, color = signalInk())
                            }
                        }
                    }
                }
                val label = when {
                    !quickStart -> "Review workout"
                    plan != null -> "Start next workout"
                    else -> "Repeat last workout"
                }
                Primary(label, signal = true) {
                    if (!quickStart) n.go(Route.WorkoutPrep, workout.reviewArg)
                    else if (s.beginHomeWorkout(workout)) n.go(Route.Workout)
                }
            } else {
                Primary("Choose a workout", signal = true) { n.go(Route.Templates) }
            }
        }
    }

    Section("Milestones", "View all", index = "01") { n.go(Route.Achievements) }
    run {
        val snapshots = s.achievementSnapshots()
        val unlockedCount = s.unlockedAchievements.size
        val pct = s.achievementCompletionPercent()
        val streakDays = s.computeAchievementMetrics().currentStreakDays
        val latestUnlock = s.achievementHistory.firstOrNull()
        val nextGoal = snapshots
            .filter { !it.unlocked && !it.definition.isHidden }
            .sortedByDescending { it.progress }
            .firstOrNull()
        Panel(Modifier.clickable { n.go(Route.Achievements) }, compact = true) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Glyph("award", Modifier.size(16.dp), signalInk())
                    Kicker("$unlockedCount / ${snapshots.size} ACHIEVEMENTS ($pct%)", red = unlockedCount > 0)
                }
                StatusPill(
                    if (streakDays > 0) "${streakDays}D STREAK" else "VIEW →",
                    active = streakDays >= 3
                )
            }
            if (latestUnlock != null) {
                Text(
                    "Latest · ${latestUnlock.title} (+${latestUnlock.xpAwarded} XP)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (nextGoal != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Next · ${nextGoal.definition.title}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${(nextGoal.progress * 100).toInt()}%",
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 10.5.sp,
                            color = signalInk()
                        )
                    }
                    Progress(nextGoal.progress)
                }
            }
        }
    }

    Section("Recent activity", "See all", index = "02") { n.go(Route.History) }
    if (s.empty || s.sessions.isEmpty()) Empty("A fresh start", "Your workouts and activities will appear here.")
    else Panel(compact = true) {
        val recent = s.sessions.take(3)
        recent.forEachIndexed { idx, it ->
            TimelineRow(
                title = (if (it.sample) "Sample · " else "") + it.title,
                subtitle = "${it.date} · ${it.detail}",
                trailing = it.value,
                highlight = idx == 0 && !it.sample,
                isLast = idx == recent.lastIndex
            ) { n.go(Route.HistoryDetail, it.id) }
        }
    }
}

@Composable
fun MainPage(route: Route,s: PrototypeState,n: Navigator, screenArg: String = "") {
    if(s.guidedView){GuidedMain(route,s,n,screenArg);return}
    val weekWork=s.periodWorkouts("Week");val weekActivities=s.periodActivities("Week")
    val weeklyVolume=weekWork.sumOf{it.volumeKg}
    val weeklyDistance=weekActivities.sumOf{it.distanceKm()?:0.0}
    val weeklySeconds=weekWork.sumOf{it.duration}+weekActivities.sumOf{it.duration}
    val dates=s.savedWorkouts.map{it.timestamp}+s.savedActivities.map{it.timestamp}
    when(route) {
        Route.Home -> HomeDashboard(s, n)
        Route.Train -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Kicker("YOUR TRAINING / OFFLINE", red = true)
                    StatusPill(s.trainingMode.label.uppercase(), active = !s.workoutSaved && s.sets.isNotEmpty())
                }
                Heading("Put in the work.","A little structure. A lot of progress.")
            }
            Panel(dark = true, accent = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    DotLabel(if(!s.workoutSaved&&s.sets.isNotEmpty())"SESSION OPEN" else "READY TO TRAIN", color = signalInk(), size = 13.sp)
                    Text("${weekWork.size} THIS WEEK", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val wUnit = normalizeWeightUnit(s.weightUnit)
                StatPair(weekWork.size.toString(), "SAVED WORKOUTS", "${formatVolume(weeklyVolume, wUnit)} $wUnit", "7-DAY VOLUME")
                if(!s.workoutSaved&&s.sets.isNotEmpty()) {
                    Primary("Resume saved session", signal = true){n.go(Route.Workout)}
                } else {
                    Primary("Prepare quick workout", signal = true){n.go(Route.WorkoutPrep)}
                }
            }
            if(s.storageError)Text("Local saving failed. Your current session remains open; check available device storage.",color=MaterialTheme.colorScheme.error)
            TrainingModeSelector(s)
            Section("Training tools")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoTile("Planner", "Week & rest days", "calendar", modifier = Modifier.weight(1f).fillMaxHeight()) { n.go(Route.Planner) }
                    BentoTile("Weekly goals", "Targets & pace", "stats", modifier = Modifier.weight(1f).fillMaxHeight()) { n.go(Route.FitnessGoals) }
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoTile("Movements", "${s.exercises.count{it.matches(s.trainingMode,s.homeGear,s.trainingEquipment())}} guides", "play", modifier = Modifier.weight(1f).fillMaxHeight()) { n.go(Route.Library) }
                    BentoTile("Progressions", "Skill pathways", "level", modifier = Modifier.weight(1f).fillMaxHeight()) { n.go(Route.Progressions) }
                }
            }
            Section("Your routines","Create", index = "01"){s.editRoutine(null);n.go(Route.RoutineEdit)}
            val availableRoutines=s.routines.filter{it.matches(s.trainingMode,s.homeGear,s.trainingEquipment(),s.exercises)}
            if(s.empty||availableRoutines.isEmpty())Empty("Your routine, your way","Create a sequence you can come back to.","Create routine"){s.editRoutine(null);n.go(Route.RoutineEdit)}
            else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                availableRoutines.forEachIndexed{idx, r->RoutineTile(r, index = "0${idx + 1}"){n.go(Route.Routine,r.name)}}
            }
            Section("Popular workouts","See all", index = "02"){n.go(Route.Templates)}
            val myRoutineNames = remember(availableRoutines) { availableRoutines.mapTo(mutableSetOf()) { it.name } }
            val allTemplates = remember(s.routines.toList()) { (s.routines + DemoRoutines).distinctBy { it.name } }
            val matchingTemplates = allTemplates.filter { it.name !in myRoutineNames && it.matches(s.trainingMode, s.homeGear, s.trainingEquipment(), s.exercises) }
            val popularFirst = matchingTemplates.sortedBy { if (it.isPopular()) 0 else 1 }
            val templates = if (s.trainingMode == TrainingMode.Gym && popularFirst.size < 4) {
                val seen = popularFirst.mapTo(mutableSetOf()) { it.name }
                (popularFirst + allTemplates.filter { it.name !in myRoutineNames && it.isPopular() && it.name !in seen }).take(6)
            } else popularFirst.take(6)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                templates.forEachIndexed{idx, r->RoutineTile(r, index = "0${idx + 1}"){n.go(Route.Routine,r.name)}}
            }
            GroupedPanel {
                CompactRow("Warm-up & cooldown","Prep & mobility holds","clock"){n.go(Route.Templates,"Warm-up")}
                CompactRow("Muscle balance","Weekly training distribution","you", divider = false){n.go(Route.Muscles)}
            }
            Section("Recent workouts","History", index = "03"){n.go(Route.History,"Workout")}
            if(s.empty||s.sessions.none{it.kind=="Workout"})Empty("No workouts yet","Start a session when you're ready.") else Panel(compact = true) {
                val recentW = s.sessions.filter{it.kind=="Workout"}.take(3)
                recentW.forEachIndexed{idx, it->
                    TimelineRow(
                        title = (if(it.sample)"Sample · " else "")+it.title,
                        subtitle = "${it.date} · ${it.detail}",
                        trailing = it.value,
                        highlight = idx == 0 && !it.sample,
                        isLast = idx == recentW.lastIndex
                    ){n.go(Route.HistoryDetail,it.id)}
                }
            }
        }
        Route.Move -> {
            val stepCtrl = LocalStepCounter.current
            val todaySteps = s.effectiveStepsToday(stepCtrl.sensorStepsToday)
            val stepFrac = (todaySteps.toFloat() / s.dailyStepGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
            val moveKcal = weekActivities.sumOf { it.estimatedKcal(s.bodyWeightKg()) }
            val imperial = s.units == "Imperial"
            val distValue = if (imperial) weeklyDistance * 0.621371 else weeklyDistance
            val distUnit = if (imperial) "mi" else "km"
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Kicker("ACTIVITY / OFFLINE", red = true)
                    StatusPill(if(s.activityActive)"LIVE TIMER" else "READY", active = s.activityActive)
                }
                Heading("Go your own way.","Make room for a little movement.")
            }
            Panel(Modifier.clickable { n.go(Route.Steps) }, dark = true) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    DotRingGauge(stepFrac, Modifier.size(68.dp), dotCount = 20) {
                        DotValue("${(stepFrac * 100).toInt()}%", fontSize = 14.sp)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Kicker("STEPS TODAY · ${number(s.dailyStepGoal.toDouble())} GOAL", red = stepCtrl.active)
                        Text(number(todaySteps.toDouble()), fontFamily = LocalTamoType.current.heading, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("${number(distValue)} $distUnit · ${number(moveKcal.toDouble())} kcal this week", fontFamily = LocalTamoType.current.mono, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("STEPS →", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = signalInk())
                }
            }
            if(s.activityActive)Primary("Resume activity", signal = true){n.go(Route.ActivityLive)}
            Section("Quick launch", index = "01")
            val primaryActs = ActivityDefinitions.take(4)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                primaryActs.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { a ->
                            val mUnit = if (a.metric == ActivityMetric.Kilometres && s.units == "Imperial") "mi" else a.metric.unit
                            BentoTile(
                                title = a.name,
                                subtitle = if(a.metric==ActivityMetric.Time)"Timer + notes" else "Timer + $mUnit",
                                icon = if(a.name=="Cycling")"cycle" else "move",
                                badge = "PREP",
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            ) { n.go(Route.ActivityPrep, a.name) }
                        }
                    }
                }
                BentoTile(
                    title = "Hiking & Elevation",
                    subtitle = "Outdoor GPS trail route, altitude climb, gradient & elevation profile",
                    icon = "route",
                    badge = "OUTDOOR",
                    accent = true,
                    modifier = Modifier.fillMaxWidth()
                ) { n.go(Route.ActivityPrep, "Hiking") }
            }
            val extraActs = ActivityDefinitions.drop(4).filter { it.name != "Hiking" }
            if(extraActs.isNotEmpty()) Disclosure("More activities (${extraActs.size})") {
                extraActs.forEach{a->MenuRow(a.name,if(a.metric==ActivityMetric.Time)"Time and notes" else "Timer + ${a.metric.label.lowercase()} (${a.metric.unit})",if(a.name=="Cycling")"cycle" else "move","Prep"){n.go(Route.ActivityPrep,a.name)}}
            }
            GroupedPanel {
                CompactRow("Step monitor","Daily step goal & live sensor","move"){n.go(Route.Steps)}
                CompactRow("Trail flex story","Photo, stats & trail outline","share"){
                    val latestAct = s.savedActivities.firstOrNull()
                    val realRoute = latestAct?.routePoints?.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) }
                    s.prepareFlexShare("Outdoor activity", latestAct?.id.orEmpty(), realRoute)
                    n.go(Route.Share)
                }
                CompactRow("Add activity manually","Log a completed session","plus", divider = false){n.go(Route.ManualActivity)}
            }
            Section("Recent movement","See all", index = "02"){n.go(Route.History,"Outdoor")}
            if(s.empty||s.sessions.none{it.kind!="Workout"})Empty("The road is yours","Your recorded activities will appear here.") else Panel(compact = true) {
                val recentA = s.sessions.filter{it.kind!="Workout"}.take(3)
                recentA.forEachIndexed{idx, it->
                    TimelineRow(
                        title = (if(it.sample)"Sample · " else "")+it.title,
                        subtitle = "${it.date} · ${it.detail}",
                        trailing = it.value,
                        highlight = idx == 0 && !it.sample,
                        isLast = idx == recentA.lastIndex
                    ) { n.go(Route.HistoryDetail, it.id) }
                }
            }
        }
        Route.Stats -> {
            FlexHubScreen(s, n, initialArg = screenArg)
        }
        Route.You -> YouDashboard(s, n)
        else->Unit
    }
}

@Composable
fun YouDashboard(s: PrototypeState, n: Navigator) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Kicker("YOUR SPACE", red = true)
        Heading("Hey, ${s.name.ifBlank{"Athlete"}}.")
    }
    if(s.showCharacter) Panel(Modifier.clickable { n.go(Route.Level) }, dark = true) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DotValue("LVL.${s.level.toString().padStart(2,'0')}", fontSize = 24.sp)
                Text("${s.xp} / ${s.xpTarget} XP", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, style = TextStyle(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Progress((s.xp / s.xpTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${s.coins} coins", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = signalInk())
                    if (s.unspentStatPoints > 0) {
                        Text("+${s.unspentStatPoints} STAT PTS →", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = signalInk())
                    }
                }
            }
            Box(
                Modifier
                    .width(88.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Avatar(s.appearance, 104.dp, idle = !s.reducedMotion, interactive = !s.reducedMotion)
            }
        }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Primary("Edit character",Modifier.weight(1f)){n.go(Route.Character)};Secondary("Wardrobe",Modifier.weight(1f)){n.go(Route.Wardrobe)}}
    val currentRank = remember(s.savedWorkouts.size, s.savedActivities.size, s.unlockedAchievements.size, s.level) { s.computeTamoRank() }
    Panel(Modifier.clickable { n.go(Route.Rank) }, dark = true, accent = true) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TamoRankEmblem(currentRank.tier, currentRank.division, size = 54.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Kicker("FITNESS RANK", red = true)
                    Text("${currentRank.totalScore}/1000 PTS", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = currentRank.tier.accentColor)
                }
                Text(currentRank.displayTitle, fontFamily = LocalTamoType.current.heading, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = currentRank.tier.accentColor)
                Progress(currentRank.tierProgress)
                Text("${currentRank.pointsToNextTier} pts to ${currentRank.nextRankLabel} · Tap for Rank Calculator & Muscle Map →", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    Section("Hub", index = "01")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BentoTile("FLEX Progress", "Dashboard, routes & PRs", "stats", badge = "FLEX", accent = true, modifier = Modifier.weight(1f).fillMaxHeight()) { n.go(Route.Stats) }
            BentoTile("The TAMO edit", "Outfits & cosmetics", "shirt", badge = "${s.coins}c", modifier = Modifier.weight(1f).fillMaxHeight()) { n.go(Route.Shop) }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BentoTile("Achievements", "${s.unlockedAchievements.size} / ${AchievementCatalog.size} unlocked · ${s.achievementCompletionPercent()}%", "award", modifier = Modifier.weight(1f).fillMaxHeight()) { n.go(Route.Achievements) }
            BentoTile("Flex Cards", "Shareable cards & stickers", "share", badge = "STUDIO", modifier = Modifier.weight(1f).fillMaxHeight()) {
                s.prepareFlexShare("Workout")
                n.go(Route.Share)
            }
        }
        BentoTile(
            title = "Bukang-Liwayway",
            subtitle = "Folklore survival hunt · powered by your Companion",
            icon = "play",
            badge = "GAME",
            accent = true,
            modifier = Modifier.fillMaxWidth()
        ) { n.go(Route.Game) }
    }
    Section("Account & app", index = "02")
    GroupedPanel {
        CompactRow("Level & XP breakdown","Companion stats & milestones","level",if (s.unspentStatPoints > 0) "LVL ${s.level} · +${s.unspentStatPoints}" else "LVL ${s.level}"){n.go(Route.Level)}
        CompactRow("Weekly fitness goals","Adjust your targets","stats"){n.go(Route.FitnessGoals)}
        CompactRow("Personal profile","Age, weight, height & goals","profile"){n.go(Route.Profile)}
        CompactRow("Settings","Theme, units & preferences","settings"){n.go(Route.Settings)}
        CompactRow("Backup & data","Your information, your control","lock", divider = false){n.go(Route.Data)}
    }
}
@Composable
fun RoutineTile(r: Routine, index: String = "", onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier.width(214.dp).heightIn(min = 122.dp).tamoPressScale(interaction).clip(IndustrialShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, IndustrialShape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Kicker(if (index.isNotBlank()) "$index · ${r.effectiveDifficulty()}" else r.effectiveDifficulty(), red = true)
            Text("${r.minutes}M", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(r.name, fontFamily = LocalTamoType.current.heading, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${r.exercises.size} exercises · ${r.focus}", fontSize = 11.5.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
@Composable
fun RoutineRow(r: Routine, statusNote: String = "", onClick: ()->Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().tamoPressScale(interaction).clip(TileShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp,MaterialTheme.colorScheme.outlineVariant,TileShape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick=onClick).padding(14.dp),
        verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=0.7f),RoundedCornerShape(12.dp)),
            contentAlignment=Alignment.Center
        ){Glyph("train",Modifier.size(22.dp))}
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
            Text(r.name,fontWeight=FontWeight.SemiBold,fontSize=15.sp)
            Text("${r.minutes} min · ${r.exercises.size} exercises · ${r.effectiveDifficulty()}",
                fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Text(r.focus,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            if(statusNote.isNotBlank())Kicker(statusNote, red = "SWAP" in statusNote || "POPULAR" in statusNote)
        }
        Glyph("chevron",Modifier.size(16.dp),MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable
fun SessionRow(session: Session,onClick: ()->Unit) {
    MenuRow((if(session.sample)"Sample · " else "")+session.title,"${session.date}\n${session.detail}",if(session.kind=="Workout")"train" else "route",session.value,onClick)
}
enum class CalendarDayCategory(val shortCode: String, val label: String, val color: Color) {
    Strength("W", "Strength", Color(0xFFD71921)),
    Hiking("H", "Hiking", Color(0xFFE0A938)),
    Running("R", "Run / Jog", Color(0xFF38BDF8)),
    Cardio("M", "Walk / Move", Color(0xFF34D399)),
    Rest("·", "Rest & Recovery", Color(0xFF8A8A96))
}

@Composable
fun ActivityCalendar(
    empty: Boolean = false,
    dates: List<Long> = emptyList(),
    workouts: List<SavedWorkout> = emptyList(),
    activities: List<SavedActivity> = emptyList(),
    plans: List<PlannedSession> = emptyList(),
    onDaySelected: ((Int?) -> Unit)? = null
) {
    val todayDay = localDay()
    val todayNum = dayNumber(todayDay)
    var selectedAge by remember { mutableStateOf<Int?>(null) }
    val counts = if (empty) emptyMap() else dates.filter { it > 0 }.groupingBy { todayNum - dayNumber(localDay(it)) }.eachCount()

    val categoriesByAge = remember(empty, workouts.size, activities.size, plans.size, todayNum) {
        if (empty) emptyMap()
        else {
            val map = HashMap<Int, LinkedHashSet<CalendarDayCategory>>()
            workouts.filter { it.timestamp > 0L }.forEach { w ->
                val age = todayNum - dayNumber(localDay(w.timestamp))
                if (age in 0..27) map.getOrPut(age) { linkedSetOf() }.add(CalendarDayCategory.Strength)
            }
            activities.filter { it.timestamp > 0L }.forEach { a ->
                val age = todayNum - dayNumber(localDay(a.timestamp))
                if (age in 0..27) {
                    val cat = when (a.type) {
                        "Hiking" -> CalendarDayCategory.Hiking
                        "Running", "Jogging" -> CalendarDayCategory.Running
                        else -> CalendarDayCategory.Cardio
                    }
                    map.getOrPut(age) { linkedSetOf() }.add(cat)
                }
            }
            plans.filter { it.kind == PlanKind.Rest && validDay(it.day) }.forEach { p ->
                val age = todayNum - dayNumber(p.day)
                if (age in 0..27 && map[age].isNullOrEmpty()) {
                    map.getOrPut(age) { linkedSetOf() }.add(CalendarDayCategory.Rest)
                }
            }
            map
        }
    }

    val reduced = LocalReducedMotion.current
    val dur = TamoMotion.duration(TamoMotion.FastMs, reduced)
    Panel(compact = true) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Kicker("UNIFIED CALENDAR · 28D")
            if (selectedAge != null && onDaySelected != null) {
                Box(
                    Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable { selectedAge = null; onDaySelected(null) }.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Clear", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, color = signalInk())
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(4) { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(7) { column ->
                        val index = week * 7 + column
                        val age = 27 - index
                        val count = counts[age] ?: 0
                        val cats = categoriesByAge[age].orEmpty()
                        val isRest = CalendarDayCategory.Rest in cats && count == 0
                        val primaryColor = cats.firstOrNull()?.color ?: Signal
                        val isSelected = selectedAge == age
                        val bg by animateColorAsState(
                            when {
                                count >= 2 -> primaryColor.copy(alpha = 0.30f)
                                count > 0 -> primaryColor.copy(alpha = 0.19f)
                                isRest -> Color(0xFF8A8A96).copy(alpha = 0.10f)
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            tween(dur),
                            label = "cal_bg"
                        )
                        val border by animateColorAsState(
                            when {
                                isSelected -> MaterialTheme.colorScheme.onSurface
                                count > 0 -> primaryColor.copy(alpha = 0.65f)
                                isRest -> Color(0xFF8A8A96).copy(alpha = 0.4f)
                                age == 0 -> MaterialTheme.colorScheme.outline
                                else -> MaterialTheme.colorScheme.outlineVariant
                            },
                            tween(dur),
                            label = "cal_border"
                        )
                        val dayLabel = if (age == 0) "Now" else "${age}d"
                        Box(
                            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp))
                                .background(bg).border(if (isSelected) 2.dp else 1.dp, border, RoundedCornerShape(10.dp)).clickable {
                                    val next = if (isSelected && onDaySelected != null) null else age
                                    selectedAge = next
                                    onDaySelected?.invoke(next)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    dayLabel,
                                    fontFamily = LocalTamoType.current.mono,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = if (isSelected || count > 0 || age == 0) FontWeight.Bold else FontWeight.Normal,
                                    color = if (count > 0 || isRest) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (cats.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        cats.take(3).forEach { cat ->
                                            Box(Modifier.size(4.5.dp).clip(CircleShape).background(cat.color))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CalendarDayCategory.entries.forEach { cat ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(cat.color))
                    Text(cat.label, fontFamily = LocalTamoType.current.mono, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        val activeAge = selectedAge ?: 0
        val count = counts[activeAge] ?: 0
        val activeCats = categoriesByAge[activeAge].orEmpty()
        val label = when {
            selectedAge == null -> "Tap a day to inspect workouts, trails & rest"
            activeAge == 0 -> "Today"
            activeAge == 1 -> "Yesterday"
            else -> "$activeAge days ago"
        }
        val summarySuffix = when {
            count > 0 -> "$count saved ${if (count == 1) "session" else "sessions"} (${activeCats.joinToString(", ") { it.label }})"
            CalendarDayCategory.Rest in activeCats -> "Scheduled rest & recovery day"
            else -> "0 sessions · recovery / open day"
        }
        Text("$label · $summarySuffix", fontFamily = LocalTamoType.current.mono, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
