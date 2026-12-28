package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MovementPage(screen: Screen,s: PrototypeState,n: Navigator) {
    val definition=activityDefinition(s.activityType)
    when(screen.route) {
        Route.ActivityPrep -> {
            val tracker = LocalLocationTracker.current
            val mapCache = LocalMapTileCache.current
            val cacheState = mapCache.state
            val plan=s.plans.find{screen.arg=="plan:${it.id}"}
            var prepType by remember(screen.arg) { mutableStateOf(plan?.title?.takeIf{it in ActivityTypes}?:screen.arg.takeIf{it in ActivityTypes}?:s.activityType) }
            val prepDef=activityDefinition(prepType)
            val isOutdoorGps = tracker.supported &&
                prepDef.metric == ActivityMetric.Kilometres &&
                prepType !in setOf("Treadmill", "Indoor cycling", "Elliptical")
            var useGps by remember(prepType) { mutableStateOf(tracker.active || isOutdoorGps) }
            Kicker("ACTIVITY SESSION",red=true);Heading(prepType,"Time your session with optional live GPS or manual entry.")
            if (plan == null) {
                SearchChoice("Change activity", prepType, ActivityTypes) { prepType = it }
            }
            if (isOutdoorGps && useGps && tracker.permissionGranted) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                ) {
                    LiveWorkoutMap(
                        routePoints = emptyList(),
                        currentLocation = tracker.currentLocation,
                        mapLayer = MapLayerStyle.Slate,
                        followUser = true,
                        recenterTrigger = 0,
                        onUserPan = {},
                        allowOnlineTiles = s.onlineMapTiles,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, androidx.compose.foundation.shape.CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            when {
                                !s.onlineMapTiles && cacheState.cachedBytes > 0L ->
                                    "OFFLINE CACHE · ${formatMapCacheSize(cacheState.cachedBytes)}"
                                !s.onlineMapTiles -> "OFFLINE MAP ONLY · GPS READY"
                                !cacheState.isOnline && cacheState.cachedBytes > 0L ->
                                    "NO INTERNET · CACHED (${formatMapCacheSize(cacheState.cachedBytes)})"
                                !cacheState.isOnline -> "NO INTERNET · GPS READY"
                                tracker.currentLocation != null ->
                                    "MAP ONLINE · ${formatMapCacheSize(cacheState.cachedBytes)} CACHED"
                                else -> "LOCATING · CACHING AREA"
                            },
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Panel {
                Kicker("TRACKING METHOD")
                val metricLabel = if (s.units == "Imperial" && prepDef.metric == ActivityMetric.Kilometres) "miles (mi)" else "${prepDef.metric.label.lowercase()} (${prepDef.metric.unit})"
                Text(if(prepDef.metric==ActivityMetric.Time)"Elapsed time and notes" else "Elapsed time + $metricLabel",fontSize=18.sp, fontWeight = FontWeight.SemiBold)
                Text("Timer works offline. GPS recording starts when you tap Start activity.",fontSize=13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (tracker.supported && prepDef.metric == ActivityMetric.Kilometres) {
                ToggleRow("Live GPS & auto-pause", useGps, if (tracker.permissionGranted) "GPS permission ready" else tracker.statusText) { enabled ->
                    useGps = enabled
                }
                if (useGps) {
                    ToggleRow(
                        "Online map tiles (Esri)",
                        s.onlineMapTiles,
                        "Optional: downloads map tiles over internet (sends tile coordinates and IP to Esri). Off stays 100% offline."
                    ) { s.onlineMapTiles = it }
                }
                if (useGps && !tracker.permissionGranted) {
                    Secondary("Grant location permission") { tracker.requestPermissionAndStart() }
                }
            }
            ToggleRow("3-second countdown",s.countdown){s.countdown=it}
            if(s.activityActive && !s.activitySaved) {
                Panel(accent = true) {
                    Kicker("ACTIVE SESSION IN PROGRESS", red = true)
                    Text("${s.activityType} · ${clock(s.activitySeconds)}", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Primary("Resume", Modifier.weight(1f), signal = true) { n.go(Route.ActivityLive) }
                        Secondary("Discard", Modifier.weight(1f)) {
                            n.confirm("Discard active activity?", "Your current timer and entered measurements will be lost.", "Discard") {
                                tracker.reset()
                                s.discardActivity()
                            }
                        }
                    }
                }
            }
            Primary("Start activity", signal = true){
                val launch = {
                    tracker.reset()
                    if (useGps && tracker.supported) tracker.requestPermissionAndStart()
                    s.startActivity(prepType, plan?.id.orEmpty(), useGps = useGps && prepDef.metric == ActivityMetric.Kilometres)
                    n.go(Route.ActivityLive)
                }
                if(s.activityActive&&!s.activitySaved)n.confirm("Replace unfinished activity?","Resume it from Move or replace its timer and entered measurements.","Replace",launch) else launch()
            }
            Secondary("Log a completed activity"){n.go(Route.ManualActivity,plan?.let{"plan:${it.id}"}?:prepType)}
        }
        Route.ActivityLive -> {
            LiveGpsTrackingScreen(s, n)
        }
        Route.Map -> {
            FullScreenRouteMapScreen(s, n, historyOnly = screen.arg.startsWith("history"))
        }
        Route.ActivityDone -> {
            val tracker = LocalLocationTracker.current
            val imperial = s.units == "Imperial"
            val distUnit = if (imperial) "mi" else "km"
            Kicker("ACTIVITY SUMMARY",red=true);Heading(s.activityType,"Review or adjust your numbers before saving.")
            val valid=s.activityMetric.isBlank()||definition.metric==ActivityMetric.Time||definition.parseMetric(s.activityMetric)!=null
            val preview=SavedActivity("",s.activityType,s.activitySeconds,definition.parseMetric(s.activityMetric),s.activityNotes,0, routePoints = tracker.points)
            val routeAnalytics = remember(preview, s.units) { s.computeRouteAnalytics(preview) }
            Panel(dark = true, accent = tracker.points.size >= 2) {
                StatPair(clock(s.activitySeconds),"ACTIVE TIME",preview.estimatedKcal(s.bodyWeightKg()).toString(),"EST. KCAL")
                if (routeAnalytics.distanceKm > 0.0) {
                    val dVal = if (imperial) routeAnalytics.distanceKm * 0.621371 else routeAnalytics.distanceKm
                    StatPair(shareDistance(dVal), "DISTANCE ($distUnit)", routeAnalytics.avgPaceText, if (routeAnalytics.hasTimedSplits) "AVG PACE · FAST ${routeAnalytics.fastestSplitText}" else "AVERAGE PACE")
                }
            }
            if (tracker.points.size >= 2) {
                var replayPlaying by remember { mutableStateOf(false) }
                var replayFrac by remember { mutableFloatStateOf(1f) }
                LaunchedEffect(replayPlaying) {
                    if (!replayPlaying) return@LaunchedEffect
                    if (replayFrac >= 0.99f) replayFrac = 0f
                    while (replayPlaying && replayFrac < 1f) {
                        replayFrac = (replayFrac + 0.02f).coerceAtMost(1f)
                        delay(40L)
                    }
                    replayPlaying = false
                }
                Panel(dark=true) {
                    FlexRouteReplayCanvas(
                        primaryRoute = tracker.points,
                        replayFraction = replayFrac,
                        hideEnds = s.hideRouteEnds,
                        modifier = Modifier.fillMaxWidth().height(176.dp)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${tracker.points.size} GPS points recorded", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Secondary(if (replayPlaying) "Pause" else "Replay route", Modifier.width(140.dp)) { replayPlaying = !replayPlaying }
                    }
                }
                if (routeAnalytics.splits.isNotEmpty()) {
                    Panel(compact = true) {
                        Kicker("SPLITS PER KILOMETER", red = true)
                        routeAnalytics.splits.forEach { sp ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("KM ${sp.kmIndex} (${shareDistance(sp.distanceKm)} km)", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp)
                                Text(sp.paceText, fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = signalInk())
                            }
                        }
                    }
                }
                routeAnalytics.elevation?.let { ele ->
                    Panel(compact = true) {
                        Kicker("ELEVATION (+${ele.gainM.toInt()}M GAIN)", red = true)
                        FlexInteractiveLineChart(ele.samplesM, ele.samplesM.indices.map { "${it + 1}" }, "m", heightDp = 110)
                    }
                }
            }
            if(definition.metric != ActivityMetric.Time) {
                if (imperial && definition.metric == ActivityMetric.Kilometres) {
                    var miText by remember(screen, imperial) {
                        mutableStateOf(s.activityMetric.toDoubleOrNull()?.let { number(it * 0.621371) }.orEmpty())
                    }
                    LaunchedEffect(s.activityMetric, imperial) {
                        val currentKm = miText.toDoubleOrNull()?.let { shareDistance(it / 0.621371) }.orEmpty()
                        if (currentKm != s.activityMetric) {
                            miText = s.activityMetric.toDoubleOrNull()?.let { number(it * 0.621371) }.orEmpty()
                        }
                    }
                    Field("Distance · mi (optional)", miText, keyboardType = KeyboardType.Decimal) { raw ->
                        val dot = raw.indexOf('.')
                        val clean = raw.filterIndexed { index, c -> c.isDigit() || (c == '.' && index == dot) }
                        miText = clean
                        s.activityMetric = clean.toDoubleOrNull()?.let { shareDistance(it / 0.621371) }.orEmpty()
                    }
                } else {
                    val kb = if (definition.metric in listOf(ActivityMetric.Repetitions, ActivityMetric.Floors, ActivityMetric.Rounds)) KeyboardType.Number else KeyboardType.Decimal
                    Field("${definition.metric.label} · ${definition.metric.unit} (optional)",s.activityMetric, keyboardType = kb){s.activityMetric=it}
                }
            }
            Field("Activity notes · optional",s.activityNotes, singleLine = false){s.activityNotes=it}
            if (preview.pace() != null || preview.speedKmh() != null) {
                val speedDisplay = preview.speedKmh()?.let { if (imperial) "${number(it * 0.621371)} mph" else "${number(it)} km/h" } ?: "—"
                val paceDisplay = if (imperial) {
                    val km = preview.distanceKm()
                    if (km != null && km > 0.01) {
                        val secPerMi = (s.activitySeconds / (km * 0.621371)).toInt().coerceAtMost(5999)
                        "${secPerMi / 60}:${(secPerMi % 60).toString().padStart(2, '0')} /mi"
                    } else "—"
                } else (preview.pace() ?: "—")
                StatPair(paceDisplay, "AVERAGE PACE", speedDisplay, "AVERAGE SPEED")
            }
            Text("XP: ${if(s.activitySeconds<60)0 else (s.activitySeconds/60).coerceIn(1,30)} · awarded once after saving. Sessions < 1 min earn no XP.",fontSize=12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if(!valid)Text("Correct the measurement or leave it blank.",color=MaterialTheme.colorScheme.error)
            Primary(if(s.activitySaved)"Saved · back to Move" else "Save activity",enabled=valid&&s.activitySeconds>0,signal=true){if(s.activitySaved||s.saveActivity(routePoints=tracker.points)){tracker.reset();n.root(Route.Move);n.notify("Activity saved on this device")}}
            Secondary(if (s.activitySaved) "Share session" else "Save & share session",enabled=valid&&s.activitySeconds>0){
                if(!s.activitySaved)s.saveActivity(routePoints=tracker.points)
                val latest=s.savedActivities.firstOrNull()
                s.shareSource="Outdoor activity";s.shareSessionId=latest?.id.orEmpty()
                val realRoute = tracker.points.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) } ?: latest?.routePoints?.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) }
                s.shareRoute = realRoute
                s.shareRouteVisible = realRoute != null
                s.shareTemplateEnabled = true
                if (realRoute != null) s.shareLayout = "Grid"
                tracker.reset()
                n.go(Route.Share)
            }
            if (!s.activitySaved) Secondary("Return to timer"){
                s.pauseActivity(false)
                if (s.activityUsesGps && tracker.supported) tracker.requestPermissionAndStart()
                n.back()
            }
        }
        Route.ManualActivity -> {
            Heading("Every move counts.","Log a completed activity. Enter only what you measured.")
            val manualPlan=s.plans.find{screen.arg=="plan:${it.id}"}
            var type by remember{mutableStateOf(manualPlan?.title?.takeIf{it in ActivityTypes}?:screen.arg.takeIf{it in ActivityTypes}?:s.activityType)}
            var day by remember{mutableStateOf(manualPlan?.day ?: localDay())}
            var time by remember{mutableStateOf(localTime(epochMillis()))}
            var duration by remember{mutableStateOf("")}
            var metric by remember{mutableStateOf("")}
            var notes by remember{mutableStateOf("")}
            val entryId=remember{kotlin.random.Random.nextLong().toString(16)}
            val selected=activityDefinition(type)
            SearchChoice("Activity type", type, ActivityTypes) { next ->
                val prevMetric = selected.metric
                type = next
                if (activityDefinition(next).metric != prevMetric) metric = ""
            }
            DateChoice(day) { day = it }
            ReminderTimeChoice(time, { time = it }, label = "Session time · $time")
            ChipStrip(listOf("15 min", "30 min", "45 min", "60 min"), if (duration.isNotBlank()) "$duration min" else "") {
                duration = it.substringBefore(" ")
            }
            Field("Active duration · minutes",duration, keyboardType = KeyboardType.Decimal){duration=it.filter{c->c.isDigit()||c=='.'}}
            val minutes=duration.toDoubleOrNull();val seconds=minutes?.takeIf{it.isFinite()&&it>0&&it<=10080}?.let{(it*60).toInt()}?:0
            val imperial = s.units == "Imperial"
            val isKmMetric = selected.metric == ActivityMetric.Kilometres
            val metricLabel = if (isKmMetric && imperial) "Distance" else selected.metric.label
            val metricUnitLabel = if (isKmMetric && imperial) "mi" else selected.metric.unit
            if(selected.metric!=ActivityMetric.Time) {
                val kb = if (selected.metric in listOf(ActivityMetric.Repetitions, ActivityMetric.Floors, ActivityMetric.Rounds)) KeyboardType.Number else KeyboardType.Decimal
                Field("$metricLabel · $metricUnitLabel (optional)",metric, keyboardType = kb){metric=it}
            }
            Field("Notes · optional",notes, singleLine = false){notes=it}
            val normalizedMetricText = if (isKmMetric && imperial && metric.isNotBlank()) {
                metric.toDoubleOrNull()?.let { (it / 0.621371).toString() } ?: metric
            } else metric
            val chosenTimestamp = localTimestamp(day, time)
            val futureDate = chosenTimestamp == null || chosenTimestamp > epochMillis()
            val metricInvalid = metric.isNotBlank() && selected.metric != ActivityMetric.Time && selected.parseMetric(normalizedMetricText) == null
            if (duration.isNotBlank() && seconds <= 0) Text("Enter a positive duration in minutes (up to 10,080).", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            if (metricInvalid) Text("Enter a valid ${metricLabel.lowercase()} in $metricUnitLabel.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            if (futureDate) Text("Choose today or a past date/time.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            val valid=seconds>0&&!metricInvalid&&!futureDate
            Primary("Save activity",signal=true,enabled=valid){
                if(s.saveActivity(type,seconds,normalizedMetricText,notes,timestamp=chosenTimestamp!!,fromTimer=false,entryId=entryId,planId=manualPlan?.id)){n.root(Route.Move);n.notify("Activity saved on this device")}
            }
        }
        else->Unit
    }
}
@Composable
fun AnalyticsPage(screen: Screen,s: PrototypeState,n: Navigator) {
    when(screen.route) {
        Route.Strength -> {
            Heading("Stronger over time.","Saved working sets and actual logged records.")
            Chips(listOf("Week","Month","Year","Lifetime"),s.period){s.period=it}
            Kicker(periodLabel(s.period));val logs=s.periodWorkouts(s.period)
            val wUnit = normalizeWeightUnit(s.weightUnit)
            Stat(formatVolume(logs.sumOf{it.volumeKg}, wUnit),"COMPLETED LOAD VOLUME",wUnit,large=true)
            Text("Volume includes recorded completed loads and repetitions.",fontSize=12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val records=s.exerciseRecords()
            Section("All-time personal records")
            if(records.isEmpty())Empty("A new benchmark awaits","Complete and save working sets to establish your own records.")
            else {
                val topRecords = records.take(4)
                GroupedPanel {
                    topRecords.forEachIndexed{idx, r->
                        val detail = buildString{r.bestLoad?.let{append("Best: ${formatLoadWithUnit(it, wUnit)} · ")};append(if(r.bestSeconds>0)"${r.bestSeconds} sec" else "${r.bestReps} reps");append(" · ${r.sessions} sessions")}
                        CompactRow(r.name, detail, "award", divider = idx < topRecords.lastIndex){n.go(Route.ExerciseProgress,r.name)}
                    }
                }
                if(records.size > 4) Disclosure("More records (${records.size - 4})") {
                    GroupedPanel {
                        val rest = records.drop(4)
                        rest.forEachIndexed{idx, r->
                            val detail = buildString{r.bestLoad?.let{append("Best: ${formatLoadWithUnit(it, wUnit)} · ")};append(if(r.bestSeconds>0)"${r.bestSeconds} sec" else "${r.bestReps} reps");append(" · ${r.sessions} sessions")}
                            CompactRow(r.name, detail, "award", divider = idx < rest.lastIndex){n.go(Route.ExerciseProgress,r.name)}
                        }
                    }
                }
            }
            Section("Progressive overload")
            val periodRecordNames = remember(logs) { logs.flatMap { it.sets.keys }.distinct() }.ifEmpty { records.map { it.name } }
            var selected by remember(periodRecordNames, s.period){mutableStateOf(periodRecordNames.firstOrNull().orEmpty())}
            if(periodRecordNames.isNotEmpty()) {
                ChipStrip(periodRecordNames.take(12),selected){selected=it}
                val pts = s.exercisePoints(selected, s.period)
                val exObj = s.exercises.find { it.name == selected }
                val chartUnit = when (exObj?.tracking()) {
                    SetTracking.Seconds -> "sec"
                    SetTracking.Reps -> "reps"
                    else -> wUnit
                }
                if (pts.isNotEmpty()) {
                    val values = pts.takeLast(12).map { p -> if (p.load > 0) convertKgToDisplayValue(p.load, wUnit) else p.reps.toDouble() }
                    val accent = MaterialTheme.colorScheme.primary; val grid = MaterialTheme.colorScheme.outlineVariant
                    val low = values.minOrNull() ?: 0.0; val high = values.maxOrNull() ?: 0.0
                    Panel {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Kicker("TREND (${pts.size} SESSIONS)")
                            Text("${number(low)} – ${number(high)} $chartUnit", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, color = accent)
                        }
                        Canvas(Modifier.fillMaxWidth().height(96.dp)) {
                            val pad = 8.dp.toPx(); val h = size.height - 2 * pad; val w = size.width - 2 * pad
                            drawLine(grid, Offset(pad, pad + h), Offset(size.width - pad, pad + h), 1.dp.toPx())
                            val graphPts = values.mapIndexed { i, v -> Offset(if (values.size == 1) size.width / 2 else pad + w * i / (values.size - 1), if (high == low) size.height / 2 else pad + h * (1 - (v - low) / (high - low)).toFloat()) }
                            graphPts.zipWithNext().forEach { (a, b) -> drawLine(accent, a, b, 2.dp.toPx()) }
                            graphPts.forEach { drawCircle(accent, 3.dp.toPx(), it) }
                        }
                    }
                }
                Text(s.progressionNote(selected),lineHeight=22.sp)
                val matchingLogs = logs.filter{it.sets[selected].orEmpty().isNotEmpty()}.take(5)
                if (matchingLogs.isNotEmpty()) GroupedPanel {
                    matchingLogs.forEachIndexed { idx, w ->
                        val summary = w.sets[selected].orEmpty().filter{it.kind!=SetKind.WarmUp}.joinToString(" / "){
                            val dKg=kgTextToDisplay(it.kg, wUnit).ifBlank{"0"}
                            val rpeTag = if (it.rpe.isNotBlank()) " @RPE ${it.rpe}" else ""
                            when(exObj?.tracking()){
                                SetTracking.Seconds->"${it.reps} sec$rpeTag"
                                SetTracking.Reps->"${it.reps} reps$rpeTag"
                                SetTracking.LoadAndSeconds->"$dKg $wUnit × ${it.reps} sec$rpeTag"
                                else->"$dKg $wUnit × ${it.reps}$rpeTag"
                            }
                        }
                        CompactRow(w.title, summary, "train", divider = idx < matchingLogs.lastIndex) { n.go(Route.HistoryDetail, w.id) }
                    }
                }
                Secondary("Full progress for $selected") { n.go(Route.ExerciseProgress, selected) }
            }
        }
        Route.Endurance -> {
            Heading("Go a little further.","Metrics from your entered measurements and recorded duration.")
            Chips(listOf("Week","Month","Year","Lifetime"),s.period){s.period=it}
            val loggedTypes = remember(s.savedActivities.size) { s.savedActivities.map { it.type }.distinct() }
            var type by remember{mutableStateOf(loggedTypes.firstOrNull() ?: "Running")}
            SearchChoice("Activity", type, (loggedTypes + ActivityTypes).distinct()){type=it}
            Kicker(periodLabel(s.period));val records=s.periodActivities(s.period).filter{it.type==type};val distanceKm=records.sumOf{it.distanceKm()?:0.0};val duration=records.sumOf{it.duration}
            val imperial = s.units == "Imperial"
            val distUnit = if (imperial) "mi" else "km"
            val displayDist = if (imperial) distanceKm * 0.621371 else distanceKm
            StatPair(records.size.toString(),"SAVED ACTIVITIES",clock(duration),"ACTIVE TIME")
            if(activityDefinition(type).metric in listOf(ActivityMetric.Kilometres,ActivityMetric.Metres)) {
                Stat(number(displayDist),"ENTERED DISTANCE",distUnit)
                // Pace uses only sessions with a positive entered distance.
                val measured=records.filter{(it.distanceKm()?:0.0)>0}
                val km=measured.sumOf{it.distanceKm()?:0.0};val seconds=measured.sumOf{it.duration}
                if(km>0){val combined=SavedActivity("",type,seconds,if(activityDefinition(type).metric==ActivityMetric.Metres)km*1000 else km,"",0)
                    val speedVal = combined.speedKmh()?.let { if (imperial) it * 0.621371 else it }
                    val speedUnit = if (imperial) "mph" else "km/h"
                    val paceText = if (imperial) {
                        val secPerMi = (seconds / (km * 0.621371)).toInt().coerceAtMost(5999)
                        "${secPerMi / 60}:${(secPerMi % 60).toString().padStart(2, '0')} /mi"
                    } else (combined.pace() ?: "—")
                    Panel {
                        StatPair(paceText, "AVERAGE PACE", speedVal?.let { "${number(it)} $speedUnit" } ?: "—", "AVERAGE SPEED")
                    }
                }
            } else if(activityDefinition(type).metric!=ActivityMetric.Time)Stat(number(records.sumOf{it.metric?:0.0}),activityDefinition(type).metric.label.uppercase())
            if(records.isEmpty())Empty("No records for $type","Time a session or log a completed activity to build your history.")
            Secondary("View activity history"){n.go(Route.History,"Outdoor")}
        }
        Route.Muscles -> {
            Heading("Balance your effort.","Primary working sets (1.0) plus supporting sets (0.5) by muscle group.")
            var musclePeriod by remember { mutableStateOf("Week") }
            Chips(listOf("Week", "Month", "Lifetime"), musclePeriod) { musclePeriod = it }
            val flexWin = when (musclePeriod) { "Month" -> FlexPeriodWindow.D30; "Lifetime" -> FlexPeriodWindow.ALL; else -> FlexPeriodWindow.D7 }
            var viewBack by remember{mutableStateOf(false)}
            var selectedRegion by remember { mutableStateOf(FlexMuscleRegion.Chest) }
            val heatRegions = remember(musclePeriod, s.savedWorkouts.size) { s.computeMuscleHeatMap(flexWin) }
            Panel {
                FlexMuscleHeatmapViewer(
                    regions = heatRegions,
                    selectedRegion = selectedRegion,
                    showBack = viewBack,
                    onToggleView = { viewBack = it },
                    onSelectRegion = { selectedRegion = it }
                )
            }
            val counts = s.detailedMuscleSetUnits(musclePeriod)
            val peak = (counts.values.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
            val totalSets = counts.values.sum()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("TAP ANY MUSCLE GROUP TO INSPECT")
                if (totalSets <= 0.0) {
                    Empty("No sets logged in ${periodLabel(musclePeriod).lowercase()}", "Complete a workout to see your muscle distribution.", "Browse workouts") { n.go(Route.Templates) }
                } else GroupedPanel {
                    val groups = listOf("Chest","Back","Shoulders","Biceps","Triceps","Forearms","Quads","Hamstrings","Glutes","Calves","Core")
                    groups.forEachIndexed{ idx, group->
                        val c = counts[group] ?: 0.0
                        Column(Modifier.fillMaxWidth().clickable { n.go(Route.MuscleDetail, group) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically){
                                Text(group, fontWeight = FontWeight.Medium)
                                Text("${number(c)} sets →", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, color = if (c > 0.0) Signal else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Progress((c / peak).toFloat())
                        }
                        if (idx < groups.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
            }
            Text("${periodLabel(musclePeriod)}. Includes primary (1.0) and supporting (0.5) training frequency; warm-up sets excluded.",fontSize=12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Route.MuscleDetail -> {
            val isBack = screen.arg in listOf("Back", "Glutes", "Hamstrings", "Calves")
            val detailGroup = screen.arg
            fun matchesBucket(e: Exercise): Boolean {
                val targets = muscleTargetsFor(e.name)
                if (targets != null) {
                    val all = targets.primary + targets.supporting
                    return when (detailGroup) {
                        "Chest" -> Muscle.Pectorals in all
                        "Back" -> all.any { it in setOf(Muscle.Lats, Muscle.Rhomboids, Muscle.MidLowerTraps, Muscle.UpperTraps, Muscle.Erectors) }
                        "Shoulders" -> all.any { it in setOf(Muscle.FrontDelts, Muscle.SideDelts, Muscle.RearDelts, Muscle.RotatorCuff) }
                        "Biceps" -> all.any { it in setOf(Muscle.Biceps, Muscle.Brachialis) }
                        "Triceps" -> Muscle.Triceps in all
                        "Forearms" -> all.any { it in setOf(Muscle.ForearmFlexors, Muscle.Brachioradialis) }
                        "Arms" -> all.any { it in setOf(Muscle.Biceps, Muscle.Brachialis, Muscle.Triceps, Muscle.ForearmFlexors, Muscle.Brachioradialis) }
                        "Quads" -> Muscle.Quads in all
                        "Hamstrings" -> Muscle.Hamstrings in all
                        "Glutes" -> all.any { it in setOf(Muscle.Glutes, Muscle.HipFlexors, Muscle.Adductors) }
                        "Calves" -> all.any { it in setOf(Muscle.Gastrocnemius, Muscle.Soleus) }
                        "Legs" -> all.any { it in setOf(Muscle.Quads, Muscle.Hamstrings, Muscle.Glutes, Muscle.Gastrocnemius, Muscle.Soleus, Muscle.Adductors) }
                        "Core" -> all.any { it in setOf(Muscle.Abs, Muscle.Obliques, Muscle.Serratus) }
                        else -> e.muscle == detailGroup
                    }
                }
                return when (detailGroup) {
                    "Quads" -> e.muscle == "Legs"
                    "Biceps" -> e.muscle == "Arms"
                    else -> e.muscle == detailGroup
                }
            }
            Heading(detailGroup,"Your logged working sets (past 7 days).")
            MuscleFigure(back = isBack)
            val detailUnits = s.detailedMuscleSetUnits("Week")[detailGroup] ?: s.primarySetCounts("Week")[detailGroup]?.toDouble() ?: 0.0
            Stat(number(detailUnits),"EFFECTIVE SETS / PAST 7 DAYS")
            val loggedRecent = s.periodWorkouts("Week").flatMap { it.sets.entries }.filter { (name, _) ->
                s.exercises.find { it.name == name }?.let(::matchesBucket) == true
            }.groupBy({ it.key }, { it.value.count { row -> row.done && row.kind != SetKind.WarmUp } })
                .mapValues { it.value.sum() }.filterValues { it > 0 }
            if (loggedRecent.isNotEmpty()) {
                Section("Logged this week")
                GroupedPanel {
                    val entries = loggedRecent.entries.toList()
                    entries.forEachIndexed { idx, (name, count) ->
                        CompactRow(name, "$count effective ${if (count == 1) "set" else "sets"}", "train", divider = idx < entries.lastIndex) { n.go(Route.ExerciseProgress, name) }
                    }
                }
            }
            val related = s.exercises.filter(::matchesBucket)
            Section("Related movements")
            if (related.isEmpty()) Empty("No matching movements", "Browse the exercise library to add movements.")
            else related.forEach{MenuRow(it.displayName(),it.equipmentLabel(),"train"){n.go(Route.Exercise,it.name)}}
            Secondary("Open exercise library"){n.go(Route.Library)}
        }
        Route.Body -> {
            Heading("Your own timeline.","A private space for body progress.")
            Panel{Stat(s.weight.ifBlank{"—"},"LATEST WEIGHT",if(s.units=="Metric")"kg" else "lb",large=true);Text("Measurements you enter remain private on this device.",fontSize=12.sp)}
            Primary("Add measurement", signal = true){n.go(Route.Measurement)}
            val logs = remember(s.bodyLogs.size, s.bodyEntries.size, s.units) { s.normalizedBodyLogs() }
            val metric = s.units == "Metric"
            val wPoints = logs.mapNotNull { e -> e.weightKg?.let { (if (e.timestampMs > 1_000_000_000L) shortDay(localDay(e.timestampMs)) else e.summaryText.take(8)) to (if (metric) it else it / 0.45359237) } }
            if (wPoints.isNotEmpty()) {
                Panel(compact = true) {
                    Kicker("WEIGHT OVER TIME", red = true)
                    FlexInteractiveLineChart(wPoints.map { it.second }, wPoints.map { it.first }, if (metric) "kg" else "lb", heightDp = 126)
                }
            }
            Section("Measurements")
            if (s.bodyEntries.isEmpty()) Empty("No measurements yet", "Add weight or tape check-ins anytime.")
            else GroupedPanel {
                s.bodyEntries.toList().forEachIndexed { idx, entry ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(entry, Modifier.weight(1f), fontSize = 13.5.sp)
                        TextButton(onClick = {
                            n.confirm("Delete entry?", "Remove \"$entry\" from your log?", "Delete") { s.deleteBodyMeasurement(idx) }
                        }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Delete", fontSize = 12.sp, color = MaterialTheme.colorScheme.error) }
                    }
                    if (idx < s.bodyEntries.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
            }
            MenuRow("Progress photographs","Private by default","camera"){n.go(Route.Photos)}
            MenuRow("Compare progress","Interactive before/after slider & side-by-side","stats"){n.go(Route.Compare)}
        }
        Route.Measurement -> {
            Heading("Check in with you.","All measurements are optional. Enter what you tracked today.")
            val metric = s.units == "Metric"
            val wUnit = if (metric) "kg" else "lb"
            val mUnit = if (metric) "cm" else "in"
            var weight by remember(screen){mutableStateOf(s.weight)}
            var heightText by remember(screen){mutableStateOf(s.height)}
            var waist by remember(screen){mutableStateOf("")}
            var chest by remember(screen){mutableStateOf("")}
            var arms by remember(screen){mutableStateOf("")}
            var thighs by remember(screen){mutableStateOf("")}
            var hips by remember(screen){mutableStateOf("")}
            val hasChanges = weight != s.weight || heightText != s.height || waist.isNotBlank() || chest.isNotBlank() || arms.isNotBlank() || thighs.isNotBlank() || hips.isNotBlank()
            DisposableEffect(hasChanges) {
                n.backGuard = if (hasChanges) {
                    {
                        n.confirm("Discard check-in?", "Your entered measurements will be lost.", "Discard") { n.forceBack() }
                        true
                    }
                } else null
                onDispose { n.backGuard = null }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field("Weight · $wUnit",weight, Modifier.weight(1f), keyboardType = KeyboardType.Decimal){weight=it.filter{c->c.isDigit()||c=='.'}}
                Field("Height · $mUnit",heightText, Modifier.weight(1f), keyboardType = KeyboardType.Decimal){heightText=it.filter{c->c.isDigit()||c=='.'}}
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field("Waist · $mUnit",waist, Modifier.weight(1f), keyboardType = KeyboardType.Decimal){waist=it.filter{c->c.isDigit()||c=='.'}}
                Field("Chest · $mUnit",chest, Modifier.weight(1f), keyboardType = KeyboardType.Decimal){chest=it.filter{c->c.isDigit()||c=='.'}}
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field("Arms · $mUnit",arms, Modifier.weight(1f), keyboardType = KeyboardType.Decimal){arms=it.filter{c->c.isDigit()||c=='.'}}
                Field("Thighs · $mUnit",thighs, Modifier.weight(1f), keyboardType = KeyboardType.Decimal){thighs=it.filter{c->c.isDigit()||c=='.'}}
            }
            Field("Hips · $mUnit (optional)",hips, keyboardType = KeyboardType.Decimal){hips=it.filter{c->c.isDigit()||c=='.'}}
            val wVal = weight.toDoubleOrNull()?.takeIf { it > 0 }
            val hVal = heightText.toDoubleOrNull()?.takeIf { it > 0 }
            val waistVal = waist.toDoubleOrNull()?.takeIf { it > 0 }
            val chestVal = chest.toDoubleOrNull()?.takeIf { it > 0 }
            val armsVal = arms.toDoubleOrNull()?.takeIf { it > 0 }
            val thighsVal = thighs.toDoubleOrNull()?.takeIf { it > 0 }
            val hipsVal = hips.toDoubleOrNull()?.takeIf { it > 0 }
            val hasAny = wVal != null || hVal != null || waistVal != null || chestVal != null || armsVal != null || thighsVal != null || hipsVal != null
            val hasInvalid = listOf(weight, heightText, waist, chest, arms, thighs, hips).any { it.isNotBlank() && (it.toDoubleOrNull() ?: 0.0) <= 0.0 }
            if (hasInvalid) Text("Enter positive numbers for any filled measurement.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            Primary("Save measurement",signal=true,enabled=hasAny && !hasInvalid){
                val parts = buildList {
                    if (wVal != null) add("${number(wVal)} $wUnit")
                    add(shortDay(localDay()))
                    if (waistVal != null) add("Waist ${number(waistVal)} $mUnit")
                    if (chestVal != null) add("Chest ${number(chestVal)} $mUnit")
                    if (armsVal != null) add("Arms ${number(armsVal)} $mUnit")
                    if (thighsVal != null) add("Thighs ${number(thighsVal)} $mUnit")
                    if (hipsVal != null) add("Hips ${number(hipsVal)} $mUnit")
                }
                val summaryText = parts.joinToString(" · ")
                fun toKg(v: Double?) = v?.let { if (metric) it else it * 0.45359237 }
                fun toCm(v: Double?) = v?.let { if (metric) it else it * 2.54 }
                s.addBodyMeasurement(
                    BodyMeasurementEntry(
                        timestampMs = epochMillis(),
                        weightKg = toKg(wVal),
                        heightCm = toCm(hVal),
                        waistCm = toCm(waistVal),
                        chestCm = toCm(chestVal),
                        armsCm = toCm(armsVal),
                        thighsCm = toCm(thighsVal),
                        hipsCm = toCm(hipsVal),
                        summaryText = summaryText
                    ),
                    summaryLabel = summaryText
                )
                n.backGuard = null
                n.forceBack();n.notify("Measurement saved")
            }
        }
        Route.Photos -> {
            val photoStorage = LocalPhotoStorage.current
            val photoScope = rememberCoroutineScope()
            var photoStatus by remember { mutableStateOf("") }
            val media = rememberShareMedia(
                onPhoto = { bmp ->
                    val base = "Progress · ${trainingTimestamp()}"
                    var label = base
                    var suffix = 2
                    while (label in s.photos) { label = "$base ($suffix)"; suffix++ }
                    s.photos.add(0, label)
                    s.progressPhotos[label] = bmp
                    photoScope.launch(kotlinx.coroutines.Dispatchers.Default) { photoStorage.savePhoto(label, bmp) }
                    photoStatus = "Photo saved privately on this device."
                },
                onRoute = {},
                onResult = { photoStatus = it }
            )
            Heading("Progress, privately.","A visual record for your eyes first.")
            ToggleRow("Keep photos private",s.photoPrivate, "Stored in your local session only"){s.photoPrivate=it}
            if(s.photos.isEmpty()) {
                Empty("Your story starts here","Capture or import a progress photo to start comparing over time.")
            } else {
                if (s.photos.size >= 2) Primary("Compare photos", signal = true) { n.go(Route.Compare) }
                s.photos.toList().forEach{ label ->
                    Panel {
                        val bmp = s.progressPhotos[label]
                        if (bmp != null) {
                            Image(bmp, contentDescription = label, modifier = Modifier.fillMaxWidth().height(180.dp).clip(TileShape), contentScale = ContentScale.Crop)
                        } else {
                            SamplePhoto(Modifier.fillMaxWidth().height(180.dp).clip(TileShape))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(label, fontWeight = FontWeight.Medium)
                                Kicker(if (bmp != null) "YOUR PHOTOGRAPH" else "SAMPLE PLACEHOLDER")
                            }
                            TextButton(onClick = {
                                n.confirm("Delete photo?", "Remove \"$label\" from this device?", "Delete") {
                                    s.photos.remove(label)
                                    s.progressPhotos.remove(label)
                                    photoScope.launch(kotlinx.coroutines.Dispatchers.Default) { photoStorage.deletePhoto(label) }
                                }
                            }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            if (photoStatus.isNotBlank()) Text(photoStatus, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!media.supported) Text("Photo capture and gallery import are unavailable on this device.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Primary("Take photo", Modifier.weight(1f), enabled = media.supported) { n.go(Route.Camera) }
                Secondary("Choose gallery", Modifier.weight(1f), enabled = media.supported) { media.choosePhoto() }
            }
        }
        Route.Compare -> {
            Heading("A moment of perspective.","Interactive Before & After visual comparison")
            if (s.photos.size < 2) {
                Empty("Need 2 photos to compare", "Add at least two progress photos first to compare Before & After.", "Open progress photos") { n.go(Route.Photos) }
            } else {
                var beforeLabel by remember(s.photos.size) { mutableStateOf(s.photos.last()) }
                var afterLabel by remember(s.photos.size) { mutableStateOf(s.photos.first()) }
                var mode by remember { mutableStateOf("Slider") }
                Chips(listOf("Slider", "Side-by-side"), mode) { mode = it }
                SearchChoice("Before photo", beforeLabel, s.photos.toList()) { beforeLabel = it }
                SearchChoice("After photo", afterLabel, s.photos.toList()) { afterLabel = it }
                if (mode == "Slider") {
                    FlexBeforeAfterPhotoSlider(
                        beforeLabel = beforeLabel,
                        beforeBitmap = s.progressPhotos[beforeLabel],
                        afterLabel = afterLabel,
                        afterBitmap = s.progressPhotos[afterLabel]
                    )
                } else {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        listOf("Before" to beforeLabel, "After" to afterLabel).forEach { (label, entry) ->
                            Panel(Modifier.weight(1f).fillMaxHeight(), compact = true) {
                                Kicker(label, red = label == "After")
                                val bmp = s.progressPhotos[entry]
                                if (bmp != null) Image(bmp, contentDescription = label, modifier = Modifier.fillMaxWidth().height(180.dp).clip(TileShape), contentScale = ContentScale.Crop)
                                else SamplePhoto(Modifier.fillMaxWidth().height(180.dp).clip(TileShape))
                                Text(entry, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            Text("Your photos stay private on this device.",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Secondary("Manage photos"){n.go(Route.Photos)}
        }
        Route.History -> {
            Heading("Session history","Open a session to review its sets or activity details.")
            var view by remember{mutableStateOf("List")};var filter by remember{mutableStateOf(screen.arg.ifBlank{"All"})};var search by remember{mutableStateOf("")}
            var selectedDayAge by remember{mutableStateOf<Int?>(null)}
            Field("Search sessions",search){search=it}
            Chips(listOf("All","Workout","Outdoor"),filter){filter=it}
            Chips(listOf("List","Calendar"),view){
                view=it
                if (it == "List") selectedDayAge = null
            }
            if(view=="Calendar") ActivityCalendar(s.empty,s.savedWorkouts.map{it.timestamp}+s.savedActivities.map{it.timestamp}) { selectedDayAge = it }
            val todayNum = dayNumber(localDay())
            val matchingIdsForDay = selectedDayAge?.let { age ->
                val targetDay = dayFromNumber(todayNum - age)
                (s.savedWorkouts.filter { it.timestamp > 0 && localDay(it.timestamp) == targetDay }.map { it.id } +
                    s.savedActivities.filter { it.timestamp > 0 && localDay(it.timestamp) == targetDay }.map { it.id }).toSet()
            }
            val sessions=if(s.empty)emptyList() else s.sessions.filter{
                it.title.contains(search,true) &&
                (filter=="All"||if(filter=="Workout")it.kind=="Workout" else it.kind!="Workout") &&
                (matchingIdsForDay == null || it.id in matchingIdsForDay)
            }
            if(sessions.isEmpty()){
                if(search.isNotBlank()||filter!="All"||selectedDayAge!=null)Empty("No matching sessions","Try clearing your search, filter, or selected day.","Clear filters"){
                    search="";filter="All";selectedDayAge=null
                }
                else Empty("No saved sessions","Completed workouts and activities appear here after you save them.","Find a workout"){n.go(Route.Templates)}
            }
            else Panel(compact = true) {
                sessions.forEachIndexed{idx, it->
                    TimelineRow(
                        title = (if(it.sample)"Sample · " else "")+it.title,
                        subtitle = "${it.date} · ${it.detail}",
                        trailing = it.value,
                        highlight = idx == 0 && !it.sample,
                        isLast = idx == sessions.lastIndex
                    ){n.go(Route.HistoryDetail,it.id)}
                }
            }
        }
        Route.HistoryDetail -> {
            val entry=s.sessions.find{it.id==screen.arg||it.title==screen.arg}
            if (entry == null) {
                Empty("Session not found", "This session may have been deleted or cleared.", "Back to history") { n.back() }
                return
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Kicker(entry.date,red=true);Heading(entry.title,entry.kind)
                if(entry.sample)Kicker("SAMPLE ENTRY / EXCLUDED FROM YOUR TOTALS",red=true)
            }
            val saved=s.savedWorkouts.firstOrNull{it.id==entry.id}
            val wUnit = normalizeWeightUnit(s.weightUnit)
            Stat(if(entry.kind=="Workout" && saved!=null && saved.volumeKg>0)"${formatVolume(saved.volumeKg, wUnit)} $wUnit" else entry.value,"SESSION TOTAL",large=true);Text(entry.detail,fontSize=18.sp)
            if(entry.kind=="Workout") {
                if (saved != null) {
                    Text("Est. calorie burn: ~${saved.estimatedKcal(s.bodyWeightKg())} kcal", fontFamily = LocalTamoType.current.mono, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Section("Logged sets")
                if(saved!=null){
                    if(saved.notes.isNotBlank())Text(saved.notes)
                    saved.sets.forEach{(name,rows)->
                        val tracking=s.exercises.find{it.name==name}?.tracking()?:SetTracking.Reps
                        val values=rows.mapIndexed{index,row->
                            val load=kgTextToDisplay(row.kg,wUnit).ifBlank{"0"}
                            val value=when(tracking){
                                SetTracking.Seconds->"${row.reps} sec"
                                SetTracking.LoadAndSeconds->"$load $wUnit · ${row.reps} sec"
                                SetTracking.Reps->"${row.reps} reps"
                                SetTracking.LoadAndReps->"$load $wUnit × ${row.reps}"
                            }
                            val kindTag = when (row.kind) { SetKind.WarmUp -> " · WU"; SetKind.DropSet -> " · DS"; SetKind.Working -> "" }
                            val rpeTag = if (row.rpe.isNotBlank()) " · RPE ${row.rpe}" else ""
                            "Set ${(row.workoutIndex?:index)+1}$kindTag · $value$rpeTag"
                        }
                        MenuRow(name,values.joinToString("\n").ifBlank{"No completed sets"},"train"){n.go(Route.Exercise,name)}
                    }
                } else routine(entry.title).exercises.forEach{MenuRow(it,"Sample · 3 sets · 10 reps","train"){n.go(Route.Exercise,it)}}
            } else {
                val activity=s.savedActivities.firstOrNull{it.id==entry.id}
                if(activity!=null){
                    val imperial = s.units == "Imperial"
                    StatPair(clock(activity.duration),"ACTIVE TIME",activity.estimatedKcal(s.bodyWeightKg()).toString(),"EST. KCAL")
                    val metricSummary = if (imperial && activity.distanceKm() != null) "${number(activity.distanceKm()!! * 0.621371)} mi" else activityDefinition(activity.type).metricText(activity.metric)
                    Text(metricSummary)
                    if (activity.pace() != null || activity.speedKmh() != null) {
                        val speedLabel = activity.speedKmh()?.let { if (imperial) "${number(it * 0.621371)} mph" else "${number(it)} km/h" } ?: "—"
                        val paceLabel = if (imperial) {
                            val km = activity.distanceKm()
                            if (km != null && km > 0.01) {
                                val secPerMi = (activity.duration / (km * 0.621371)).toInt().coerceAtMost(5999)
                                "${secPerMi / 60}:${(secPerMi % 60).toString().padStart(2, '0')} /mi"
                            } else "—"
                        } else (activity.pace() ?: "—")
                        StatPair(paceLabel, "AVERAGE PACE", speedLabel, "AVERAGE SPEED")
                    }
                    if(activity.notes.isNotBlank())Text(activity.notes)
                    val rAnalytics = remember(activity, s.units) { s.computeRouteAnalytics(activity) }
                    if(activity.routePoints.size>=2){
                        var replayPlay by remember { mutableStateOf(false) }
                        var replayP by remember { mutableFloatStateOf(1f) }
                        LaunchedEffect(replayPlay) {
                            if (!replayPlay) return@LaunchedEffect
                            if (replayP >= 0.99f) replayP = 0f
                            while (replayPlay && replayP < 1f) {
                                replayP = (replayP + 0.018f).coerceAtMost(1f)
                                delay(40L)
                            }
                            replayPlay = false
                        }
                        Panel(dark=true){
                            FlexRouteReplayCanvas(activity.routePoints, replayFraction = replayP, hideEnds = s.hideRouteEnds, modifier = Modifier.fillMaxWidth().height(180.dp))
                            Text("${activity.routePoints.size} GPS route points · Fastest km: ${rAnalytics.fastestSplitText}",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Secondary(if (replayPlay) "Pause replay" else "Replay", Modifier.weight(1f)) { replayPlay = !replayPlay }
                                Secondary("Full Map", Modifier.weight(1f)){s.shareRoute=ShareRoute(listOf(activity.routePoints));n.go(Route.Map,"history")}
                            }
                        }
                        if (rAnalytics.splits.isNotEmpty()) {
                            Panel(compact = true) {
                                Kicker("SPLITS PER KILOMETER", red = true)
                                rAnalytics.splits.forEach { sp ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("KM ${sp.kmIndex} (${shareDistance(sp.distanceKm)} km)", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp)
                                        Text(sp.paceText, fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = signalInk())
                                    }
                                }
                            }
                        }
                        rAnalytics.elevation?.let { ele ->
                            Panel(compact = true) {
                                Kicker("ELEVATION (+${ele.gainM.toInt()}M)", red = true)
                                FlexInteractiveLineChart(ele.samplesM, ele.samplesM.indices.map { "${it + 1}" }, "m", heightDp = 110)
                            }
                        }
                    } else Text("Entered measurements · no GPS route recorded",fontSize=12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else Text("Summary-only entry. No detailed activity measurements were recorded.",fontSize=12.sp)
            }
            if (!entry.sample) {
                Secondary(if(entry.kind=="Workout")"Share this session" else "Share session"){
                    val isWorkout=entry.kind=="Workout"
                    s.shareSource=if(isWorkout)"Workout" else "Outdoor activity"
                    s.shareSessionId=entry.id
                    val realRoute = if (isWorkout) null else s.savedActivities.firstOrNull{it.id==entry.id}?.routePoints?.takeIf{it.size>=2}?.let{ShareRoute(listOf(it))}
                    s.shareRoute=realRoute
                    s.shareRouteVisible=realRoute != null
                    s.shareTemplateEnabled = true
                    if (realRoute != null) s.shareLayout = "Grid"
                    n.go(Route.Share)
                }
            }
            if(saved!=null||s.savedActivities.any{it.id==entry.id})Secondary("Edit session details"){n.go(Route.SessionEdit,entry.id)}
            TextButton(onClick={n.confirm("Delete this session?","This removes it from the locally saved history.","Delete"){s.unlinkPlan(entry.id);s.sessions.remove(entry);if(saved!=null)s.savedWorkouts.remove(saved);s.savedActivities.removeAll{it.id==entry.id};n.back();n.notify("Session deleted")}},modifier=Modifier.heightIn(min=48.dp)){Text("Delete session", color = MaterialTheme.colorScheme.error)}
        }
        else->Unit
    }
}
