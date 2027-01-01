package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ShareStudioCustomizationSheet(
    sheetMode: String, // "Presets", "Style", "Elements", "Source"
    s: PrototypeState,
    content: ShareContent,
    accentFill: Color,
    accentInk: Color,
    hasCameraOrPhoto: Boolean,
    media: ShareMedia,
    onAppliedToApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val tamoType = LocalTamoType.current
    val trayScheme = darkColorScheme(
        primary = accentFill,
        onPrimary = Color.White,
        surface = Color(0xFF141519),
        surfaceContainer = Color(0xFF1C1D22),
        surfaceContainerLow = Color(0xFF101115),
        surfaceContainerHigh = Color(0xFF26272D),
        onSurface = Color.White,
        onSurfaceVariant = Color(0xFFB4B6BE),
        outline = Color(0xFF3E4048),
        outlineVariant = Color(0xFF2B2D34)
    )
    var sessionSearch by remember(sheetMode, s.shareSource) { mutableStateOf("") }
    var presetNameInput by remember(sheetMode) { mutableStateOf("") }

    MaterialTheme(colorScheme = trayScheme) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            when (sheetMode) {
                                "Presets" -> "FLEX PRESETS"
                                "Style" -> "LOOK & AESTHETIC"
                                "Anatomy" -> "ANATOMICAL BODY MAP"
                                "Source" -> "CARD DATA SOURCE"
                                else -> "ELEMENTS & CUSTOM COPY"
                            },
                            fontFamily = tamoType.mono,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentInk
                        )
                        Text(
                            when (sheetMode) {
                                "Presets" -> "One-tap signature Flex styles"
                                "Style" -> "Colors, typography & frame"
                                "Anatomy" -> "Customize Front & Back muscles"
                                "Source" -> "Choose workout, hike, rank or PR"
                                else -> "Text, body map & metric toggles"
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(accentFill)
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Done", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                when (sheetMode) {
                    "Presets" -> {
                        StudioSheetSectionLabel("SIGNATURE FLEX PRESETS")
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1F2026))
                        ) {
                            BuiltInFlexPresets.forEachIndexed { idx, preset ->
                                val active = s.shareTemplate == preset.template &&
                                    s.shareLayout == preset.layout &&
                                    s.shareFont == preset.font &&
                                    s.shareAccent == preset.accent
                                StudioChoiceRow(
                                    title = preset.name,
                                    subtitle = "${preset.template} · ${preset.font} · ${preset.bodyMapSide} map",
                                    selected = active,
                                    accentFill = accentFill,
                                    accentInk = accentInk,
                                    divider = idx < BuiltInFlexPresets.lastIndex
                                ) {
                                    s.applyFlexPreset(preset)
                                }
                            }
                        }

                        StudioSheetSectionLabel("SAVE CURRENT LOOK AS PRESET")
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1F2026))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Field("Preset name (e.g. Heavy Leg Noir)", presetNameInput) { presetNameInput = it }
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clip(CircleShape)
                                    .background(accentFill)
                                    .clickable {
                                        s.saveCurrentFlexPreset(presetNameInput)
                                        presetNameInput = ""
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Save Flex Preset", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }

                        if (s.flexSavedPresets.isNotEmpty()) {
                            StudioSheetSectionLabel("YOUR SAVED PRESETS")
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF1F2026))
                            ) {
                                s.flexSavedPresets.forEachIndexed { idx, p ->
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable { s.applyFlexPreset(p) }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(p.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                            Text("${p.template} · ${p.accent} · ${p.font}", fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.56f))
                                        }
                                        Text(
                                            "Delete",
                                            fontFamily = tamoType.mono,
                                            fontSize = 10.5.sp,
                                            color = Color(0xFFFF6668),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { s.deleteFlexPreset(p.id) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    if (idx < s.flexSavedPresets.lastIndex) {
                                        HorizontalDivider(Modifier.padding(start = 14.dp), thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
                                    }
                                }
                            }
                        }
                    }

                    "Style" -> {
                        StudioSheetSectionLabel("INSTAGRAM & EXPORT FORMAT")
                        StudioSegmentedRow(
                            options = listOf("Story" to "9:16 Story", "Portrait" to "4:5 Post", "Square" to "1:1 Square"),
                            selected = s.shareRatio,
                            accentInk = accentInk
                        ) { s.shareRatio = it }

                        StudioSheetSectionLabel("ACCENT COLOR")
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val appOpt = "App" to s.flexAccent
                            val swatches = listOf(appOpt) + FlexAccentPalette.entries.map { it.id to it.id }
                            swatches.forEach { (id, palId) ->
                                val pal = FlexAccentPalette.fromId(palId)
                                val active = s.shareAccent == id
                                Row(
                                    Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(CircleShape)
                                        .background(if (active) Color(0xFF2B2D36) else Color(0xFF1F2026))
                                        .border(if (active) 1.5.dp else 1.dp, if (active) pal.fillDark else Color.White.copy(alpha = 0.14f), CircleShape)
                                        .clickable { s.shareAccent = id }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(Modifier.size(13.dp).clip(CircleShape).background(pal.fillDark).border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape))
                                    Text(if (id == "App") "Match App" else pal.label, fontSize = 12.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = Color.White)
                                }
                            }
                        }

                        StudioSheetSectionLabel("DISPLAY TYPOGRAPHY")
                        StudioSegmentedRow(
                            options = FlexTitleFont.entries.map { it.id to it.label },
                            selected = s.shareFont,
                            accentInk = accentInk
                        ) { s.shareFont = it }

                        StudioSheetSectionLabel("FRAME & FINISH")
                        StudioSegmentedRow(
                            options = listOf("Hardware" to "Hardware", "Editorial" to "Editorial", "Film" to "Film", "Minimal" to "Minimal"),
                            selected = s.shareFrame,
                            accentInk = accentInk
                        ) { s.shareFrame = it }

                        val polarityOptions = when {
                            s.shareTemplate == "Transparent" || (s.shareTemplate == "Photo" && hasCameraOrPhoto) ->
                                listOf("true" to "White Ink", "false" to "Dark Ink")
                            s.shareTemplate == "Minimal" ->
                                listOf("true" to "Light Paper", "false" to "Dark Obsidian")
                            else ->
                                listOf("true" to "Dark Obsidian", "false" to "Warm Paper")
                        }
                        StudioSheetSectionLabel(
                            if (s.shareTemplate == "Transparent" || s.shareTemplate == "Photo") "STICKER & OVERLAY INK" else "CARD POLARITY"
                        )
                        StudioSegmentedRow(
                            options = polarityOptions,
                            selected = s.shareWhite.toString(),
                            accentInk = accentInk
                        ) { s.shareWhite = it.toBooleanStrict() }

                        if (s.shareTemplate == "Transparent" || hasCameraOrPhoto) {
                            StudioSheetSectionLabel("FROSTED BACKDROP (${(s.shareScrim * 100).toInt()}%)")
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF1F2026))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Slider(
                                    value = s.shareScrim.coerceIn(0f, 0.85f),
                                    onValueChange = { s.shareScrim = it },
                                    valueRange = 0f..0.85f,
                                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accentFill)
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("0% Clean Overlay", fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.56f))
                                    Text("85% Glass Card", fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.56f))
                                }
                            }
                        }

                        if (s.shareTemplate == "Black + red") {
                            StudioSheetSectionLabel("OBSIDIAN SURFACE TONE")
                            StudioSegmentedRow(
                                options = listOf("Obsidian" to "Obsidian", "Carbon" to "Carbon", "Editorial" to "Warm Slate"),
                                selected = s.shareCardSurface,
                                accentInk = accentInk
                            ) { s.shareCardSurface = it }
                        }

                        StudioSheetSectionLabel("ANATOMY RENDER LOOK")
                        StudioPillStrip(
                            listOf("App", "Sculpted", "Wireframe", "Monochrome"),
                            s.shareAnatomyStyle,
                            accentFill
                        ) { s.shareAnatomyStyle = it }

                        // Sync Studio Style directly to the entire TAMO app
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(accentFill.copy(alpha = 0.16f))
                                .border(1.dp, accentFill.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .clickable {
                                    s.applyFlexLookToApp()
                                    onAppliedToApp()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Apply this aesthetic to whole TAMO app", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Updates global Flex accent, display font, framing & anatomy everywhere.", fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.7f))
                            }
                        }
                    }

                    "Anatomy" -> {
                        StudioSheetSectionLabel("ANATOMY VIEW")
                        StudioPillStrip(listOf("Auto", "Dual", "Front", "Back", "Off"), s.shareBodyMapSide, accentFill) {
                            s.shareBodyMapSide = it
                        }

                        StudioSheetSectionLabel("MUSCLE RENDER STYLE")
                        StudioPillStrip(listOf("App", "Sculpted", "Wireframe", "Monochrome"), s.shareAnatomyStyle, accentFill) {
                            s.shareAnatomyStyle = it
                        }

                        StudioSheetSectionLabel("SILHOUETTE BUILD")
                        StudioSegmentedRow(
                            options = listOf("App" to "Profile", "Male" to "Male", "Female" to "Female"),
                            selected = s.shareAnatomyBuild,
                            accentInk = accentInk
                        ) { s.shareAnatomyBuild = it }

                        StudioSheetSectionLabel("DIAGRAM SIZE")
                        StudioSegmentedRow(
                            options = FlexAnatomyScale.entries.map { it.id to it.label },
                            selected = s.shareAnatomyScale,
                            accentInk = accentInk
                        ) { s.shareAnatomyScale = it }

                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF1F2026))) {
                            StudioSwitchRow("Muscle fiber striations", s.shareAnatomyFibers, accentFill, divider = true) {
                                s.shareAnatomyFibers = it
                            }
                            StudioSwitchRow("Custom focus muscles (tap below)", s.shareAnatomyCustomMuscles, accentFill, divider = false) { enabled ->
                                s.shareAnatomyCustomMuscles = enabled
                                if (enabled && s.shareCustomPrimaryMuscles.isEmpty() && s.shareCustomSecondaryMuscles.isEmpty()) {
                                    val wId = s.shareSessionId.ifBlank { s.savedWorkouts.firstOrNull()?.id.orEmpty() }
                                    val summary = s.savedWorkouts.firstOrNull { it.id == wId }?.let { s.computeWorkoutJournalSummary(it) }
                                    if (summary != null) {
                                        s.shareCustomPrimaryMuscles.addAll(summary.primaryRegions)
                                        s.shareCustomSecondaryMuscles.addAll(summary.secondaryRegions)
                                    } else {
                                        s.shareCustomPrimaryMuscles.add(FlexMuscleRegion.Chest)
                                    }
                                    if (s.shareBodyMapSide == "Off") s.shareBodyMapSide = "Dual"
                                }
                            }
                        }

                        if (s.shareAnatomyCustomMuscles) {
                            val profileFem = s.exerciseAthlete == ExerciseAthleteVariant.Female || s.appearance.type == com.example.tamo.character.CharacterType.Female
                            val resolvedBuild = s.effectiveShareAnatomyBuild()
                            val customPrim = s.shareCustomPrimaryMuscles.toSet()
                            val customSec = s.shareCustomSecondaryMuscles.toSet() - customPrim
                            AnatomicalDualBodyMapCard(
                                title = "CUSTOM MUSCLES",
                                subtitleTag = "[ TAP: MAIN · DIM · OFF ]",
                                caption = "Tap any muscle on Front or Back to cycle highlight level on your Flex card.",
                                female = resolvedBuild.resolveFemale(profileFem),
                                mode = MuscleMapVisualMode.PrimarySecondary,
                                visualState = AnatomicalMuscleVisualState(primaryRegions = customPrim, secondaryRegions = customSec),
                                highlightPrimaryRed = true,
                                darkCard = true,
                                anatomyFinish = s.effectiveShareAnatomyFinish(),
                                showStriations = s.shareAnatomyFibers,
                                buildOverride = resolvedBuild,
                                accentOverride = accentFill,
                                onSelectRegion = { reg, _ -> s.toggleCustomFlexMuscle(reg) }
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1F2026))
                                        .clickable {
                                            s.shareCustomPrimaryMuscles.clear()
                                            s.shareCustomSecondaryMuscles.clear()
                                            val wId = s.shareSessionId.ifBlank { s.savedWorkouts.firstOrNull()?.id.orEmpty() }
                                            s.savedWorkouts.firstOrNull { it.id == wId }?.let { w ->
                                                val j = s.computeWorkoutJournalSummary(w)
                                                s.shareCustomPrimaryMuscles.addAll(j.primaryRegions)
                                                s.shareCustomSecondaryMuscles.addAll(j.secondaryRegions)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Sync from Workout", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                }
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1F2026))
                                        .clickable {
                                            s.shareCustomPrimaryMuscles.clear()
                                            s.shareCustomSecondaryMuscles.clear()
                                            s.shareAnatomyCustomMuscles = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Use Session Auto", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = accentInk)
                                }
                            }
                        }
                    }

                    "Source" -> {
                        StudioSheetSectionLabel("DATA SOURCE")
                        val baseSources = listOf(
                            "Workout",
                            "Rest Day",
                            "Body Map",
                            "Outdoor activity",
                            "Rank",
                            "Exercise PR",
                            "Day recap",
                            "Week recap",
                            "Month recap",
                            "Year recap",
                            "Lifetime recap",
                            "Character",
                            "Bukang-Liwayway"
                        )
                        val gameFeats = com.example.tamo.game.GameAchievementCatalog
                            .filter { it.id in s.folkloreMeta.unlockedGameAchievements }
                            .map { it.title }
                        val earnedBadges = (s.achievementSnapshots().filter { it.unlocked }.map { it.definition.title } +
                            s.currentBadges().filter { it.progress >= 1f }.map { it.name } +
                            gameFeats).distinct()
                        StudioPillStrip(baseSources, s.shareSource, accentFill) { picked ->
                            s.prepareFlexShare(picked)
                            if (picked == "Outdoor activity") {
                                val latest = s.savedActivities.firstOrNull()
                                val realRoute = latest?.routePoints?.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) }
                                s.shareRoute = realRoute
                                s.shareRouteVisible = realRoute != null
                            }
                        }

                        if (earnedBadges.isNotEmpty()) {
                            StudioSheetSectionLabel("UNLOCKED MILESTONES")
                            StudioPillStrip(earnedBadges, s.shareSource, accentFill) { badgeName ->
                                s.prepareFlexShare(badgeName)
                            }
                        }

                        if (s.shareSource in setOf("Workout", "Outdoor activity", "Exercise PR")) {
                            val imperial = s.shareUnits == "Miles"
                            val wUnit = normalizeWeightUnit(s.weightUnit)
                            val choices = when (s.shareSource) {
                                "Outdoor activity" -> s.savedActivities.map { a ->
                                    val distText = a.distanceKm()?.let { d ->
                                        if (imperial) " · ${shareDistance(d / 1.609344)} mi" else " · ${shareDistance(d)} km"
                                    }.orEmpty()
                                    Triple(a.id, a.type, "${shareDuration(a.duration)}$distText")
                                }
                                "Exercise PR" -> s.exerciseRecords()
                                    .sortedWith(compareByDescending<ExerciseRecord> { it.bestLoad ?: -1.0 }.thenByDescending { it.bestReps })
                                    .map { rec ->
                                        val bestMeta = when {
                                            rec.bestLoad != null && rec.bestLoad > 0 -> "${formatLoad(rec.bestLoad, wUnit)} $wUnit · ${rec.bestReps} reps"
                                            rec.bestSeconds > 0 -> "${rec.bestSeconds}s hold"
                                            else -> "${rec.bestReps} reps"
                                        }
                                        Triple(rec.name, rec.name, "$bestMeta · ${rec.sessions} sessions")
                                    }
                                else -> s.savedWorkouts.map { w ->
                                    val hasAttachedPhoto = s.workoutPhotoMap[w.id]?.isNotEmpty() == true
                                    val photoTag = if (hasAttachedPhoto) " · Photo" else ""
                                    Triple(w.id, w.title, "${shareDuration(w.duration)} · ${w.sets.values.flatten().count { it.done }} sets$photoTag")
                                }
                            }
                            StudioSheetSectionLabel("SAVED ${s.shareSource.uppercase()}")
                            if (choices.size > 5) Field("Filter sessions", sessionSearch) { sessionSearch = it }
                            val filtered = choices.filter { sessionSearch.isBlank() || it.second.contains(sessionSearch, ignoreCase = true) || it.third.contains(sessionSearch, ignoreCase = true) }
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF1F2026))) {
                                if (filtered.isEmpty()) {
                                    Text(
                                        if (choices.isEmpty()) "No saved ${s.shareSource.lowercase()} sessions yet." else "No sessions match \"$sessionSearch\".",
                                        fontSize = 13.sp,
                                        color = Color.White.copy(alpha = 0.68f),
                                        modifier = Modifier.padding(14.dp)
                                    )
                                } else {
                                    val activeId = s.shareSessionId.ifBlank { choices.first().first }
                                    filtered.take(25).forEachIndexed { idx, (id, title, meta) ->
                                        StudioChoiceRow(title, meta, id == activeId, accentFill, accentInk, divider = idx < filtered.take(25).lastIndex) {
                                            s.shareSessionId = id
                                            s.shareCustomHeadline = ""
                                            s.shareWorkoutPhotoAutoAppliedId = ""
                                            if (s.shareSource == "Outdoor activity") {
                                                val pickedAct = s.savedActivities.firstOrNull { it.id == id }
                                                val realRoute = pickedAct?.routePoints?.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) }
                                                s.shareRoute = realRoute
                                                s.shareRouteVisible = realRoute != null
                                                if (realRoute != null) s.shareLayout = "Grid"
                                            } else {
                                                s.shareRoute = null
                                                s.shareRouteVisible = false
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // "Elements" customization sheet
                        StudioSheetSectionLabel("CUSTOM TITLE & CAPTION")
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1F2026))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Field("Card title override (blank = auto)", s.shareCustomHeadline) { s.shareCustomHeadline = it.take(40) }
                            Field("Photo caption (optional)", s.shareCustomCaption) { s.shareCustomCaption = it.take(90) }
                        }

                        StudioSheetSectionLabel("MIRROR POSE OVERLAY PLACEMENT")
                        StudioSegmentedRow(
                            options = listOf("Left" to "Left", "Right" to "Right", "Bottom" to "Bottom", "Off" to "Clean"),
                            selected = s.shareOverlayAnchor,
                            accentInk = accentInk
                        ) {
                            s.shareOverlayAnchor = it
                            s.shareTemplateEnabled = it != "Off"
                        }

                        StudioSheetSectionLabel("LAYOUT MODE")
                        StudioSegmentedRow(
                            options = listOf("Side" to "Mirror", "Stacked" to "Editorial", "Grid" to "Grid", "Strava" to "Sticker"),
                            selected = if (s.shareLayout == "Sticker") "Strava" else s.shareLayout,
                            accentInk = accentInk
                        ) { s.shareLayout = it }

                        StudioSheetSectionLabel("ANATOMICAL BODY MAP")
                        StudioPillStrip(listOf("Auto", "Dual", "Front", "Back", "Off"), s.shareBodyMapSide, accentFill) {
                            s.shareBodyMapSide = it
                        }
                        if (s.shareBodyMapSide != "Off") {
                            StudioSegmentedRow(
                                options = FlexAnatomyScale.entries.map { it.id to it.label },
                                selected = s.shareAnatomyScale,
                                accentInk = accentInk
                            ) { s.shareAnatomyScale = it }
                        }

                        if (content.metrics.any { it.label == "Distance" }) {
                            StudioSheetSectionLabel("DISTANCE UNITS")
                            StudioSegmentedRow(listOf("Kilometres" to "Kilometres", "Miles" to "Miles"), s.shareUnits, accentInk) {
                                s.shareUnits = it
                            }
                        }

                        if (hasCameraOrPhoto && s.shareTemplate == "Photo" && s.shareTemplateEnabled) {
                            StudioSheetSectionLabel("HUD VERTICAL POSITION")
                            val fraction = s.sharePosition.coerceIn(0f, 1f)
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF1F2026))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Slider(
                                    value = fraction,
                                    onValueChange = { s.sharePosition = it },
                                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accentFill)
                                )
                            }
                        }

                        StudioSheetSectionLabel("VISIBLE ELEMENTS & METRICS")
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF1F2026))) {
                            val switches = listOf(
                                Triple("Athlete name & avatar", s.shareShowIdentity) { v: Boolean -> s.shareShowIdentity = v },
                                Triple("Date stamp", s.shareShowDate) { v: Boolean -> s.shareShowDate = v },
                                Triple("Exercise breakdown list", s.shareShowBreakdown) { v: Boolean -> s.shareShowBreakdown = v },
                                Triple("Day # streak badge", s.shareShowDayCount) { v: Boolean -> s.shareShowDayCount = v },
                                Triple("TAMO Rank badge", s.shareShowRankBadge) { v: Boolean -> s.shareShowRankBadge = v },
                                Triple("Show companion", s.shareCharacter) { v: Boolean -> s.shareCharacter = v },
                                Triple("Show XP earned", s.shareXp) { v: Boolean -> s.shareXp = v },
                                Triple("Show est. calories", s.shareCalories) { v: Boolean -> s.shareCalories = v },
                                Triple("Show TAMO branding", s.shareBrand) { v: Boolean -> s.shareBrand = v }
                            )
                            switches.forEachIndexed { idx, (label, checked, onToggle) ->
                                StudioSwitchRow(label, checked, accentFill, divider = idx < switches.lastIndex || content.metrics.isNotEmpty(), onChange = onToggle)
                            }
                            content.metrics.forEachIndexed { idx, metric ->
                                StudioSwitchRow("Show ${metric.label.lowercase()}", metric.label !in s.shareHiddenMetrics, accentFill, divider = idx < content.metrics.lastIndex) { visible ->
                                    if (visible) s.shareHiddenMetrics.remove(metric.label) else s.shareHiddenMetrics.add(metric.label)
                                }
                            }
                        }

                        if (s.shareSource == "Outdoor activity") {
                            StudioSheetSectionLabel("GPS TRAIL OVERLAY")
                            val activePreset = TrailPresets.entries.find { it.value == s.shareRoute }?.key ?: if (s.shareRoute == null) "None" else "Custom GPX"
                            StudioPillStrip(listOf("None") + TrailPresets.keys.toList(), activePreset, accentFill) { picked ->
                                if (picked == "None") {
                                    s.shareRoute = null
                                    s.shareRouteVisible = false
                                } else {
                                    s.shareRoute = TrailPresets[picked]
                                    s.shareRouteVisible = true
                                    s.shareLayout = "Grid"
                                }
                            }
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF1F2026))) {
                                StudioChoiceRow(
                                    title = if (s.shareRoute == null) "Import GPX route file" else "Replace GPX route file",
                                    subtitle = if (media.supported) "Select a .gpx file from storage" else "Requires Android/iOS file picker",
                                    selected = false,
                                    accentFill = accentFill,
                                    accentInk = accentInk,
                                    divider = s.shareRoute != null
                                ) { media.chooseRoute() }
                                s.shareRoute?.let {
                                    StudioSwitchRow("Show route outline", s.shareRouteVisible, accentFill, divider = true) { s.shareRouteVisible = it }
                                    StudioSwitchRow("Hide route start & end", s.hideRouteEnds, accentFill, divider = false) { s.hideRouteEnds = it }
                                }
                            }
                        }

                        if (s.sharePhoto != null) {
                            StudioSheetSectionLabel("PHOTO CROP & REMOVAL")
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF1F2026))) {
                                StudioChoiceRow("Reset zoom & crop", "Restore original framing", false, accentFill, accentInk, divider = true) {
                                    s.sharePhotoZoom = 1f; s.sharePhotoX = 0f; s.sharePhotoY = 0f
                                }
                                StudioChoiceRow("Remove photo", "Return to clean card", false, accentFill, accentInk, divider = false, destructive = true) {
                                    s.sharePhoto = null; s.sharePhotoZoom = 1f; s.sharePhotoX = 0f; s.sharePhotoY = 0f; s.shareFilter = "Original"
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSheetSectionLabel(text: String) {
    Text(
        text,
        fontFamily = LocalTamoType.current.mono,
        fontSize = 10.5.sp,
        letterSpacing = 1.2.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.White.copy(alpha = 0.56f),
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun StudioSwitchRow(label: String, checked: Boolean, accentFill: Color, divider: Boolean, onChange: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = accentFill,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                    uncheckedTrackColor = Color(0xFF393B44),
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
        if (divider) HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
    }
}

@Composable
private fun StudioChoiceRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    accentFill: Color,
    accentInk: Color,
    divider: Boolean,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (destructive) Color(0xFFFF453A) else if (selected) accentInk else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(subtitle, fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.56f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (selected) {
                Box(Modifier.size(20.dp).clip(CircleShape).background(accentFill), contentAlignment = Alignment.Center) {
                    Text("✓", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
            }
        }
        if (divider) HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
    }
}

@Composable
private fun StudioPillStrip(items: List<String>, selected: String, accentFill: Color, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            val active = item == selected
            Box(
                Modifier
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(if (active) accentFill else Color(0xFF23252C))
                    .clickable { onSelect(item) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(item, fontSize = 12.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = Color.White, maxLines = 1)
            }
        }
    }
}

@Composable
private fun StudioSegmentedRow(
    options: List<Pair<String, String>>,
    selected: String,
    accentInk: Color,
    onSelect: (String) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1F2026))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (id, label) ->
            val active = id == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) Color(0xFF32343D) else Color.Transparent)
                    .clickable { onSelect(id) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, fontSize = 12.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = if (active) accentInk else Color.White.copy(alpha = 0.72f), maxLines = 1)
            }
        }
    }
}
