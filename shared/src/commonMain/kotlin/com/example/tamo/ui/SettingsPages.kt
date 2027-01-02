package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.example.tamo.getPlatform
import kotlinx.coroutines.launch

@Composable
fun SettingsPage(screen: Screen,s: PrototypeState,n: Navigator) {
    when(screen.route) {
        Route.Settings -> {
            Heading("Settings")
            Section("Training")
            GroupedPanel {
                CompactRow("Workout preferences","Rest ${s.restSeconds} sec · ${s.weightUnit.uppercase()} · auto-rest ${if(s.autoStartRest)"on" else "off"}","train"){n.go(Route.WorkoutPrefs)}
                CompactRow("Activity preferences",if(s.countdown)"Start countdown on" else "Start countdown off","route"){n.go(Route.ActivityPrefs)}
                CompactRow("Measurement units","${s.units} profile · ${s.weightUnit} workout weights","stats",divider=false){n.go(Route.Units)}
            }
            ToggleRow("Guided workout view",s.guidedView,"Show one exercise at a time while logging."){s.guidedView=it}
            Section("Personalization")
            GroupedPanel {
                CompactRow("Update setup","Profile, goals, equipment and companion","profile"){s.beginRerunSetup();n.go(Route.Personal)}
                CompactRow("Appearance","${s.theme} · ${s.flexAccent} · ${s.flexTitleFont}","settings"){n.go(Route.Appearance)}
                CompactRow("Notifications","Reminders & milestones","bell"){n.go(Route.Notifications)}
                CompactRow("Accessibility","Motion, sound & readable layouts","you", divider = false){n.go(Route.Accessibility)}
            }
            ToggleRow("Show companion",s.showCharacter){s.showCharacter=it}
            Section("Your information")
            val settingsPerms = LocalAppPermissions.current
            GroupedPanel {
                CompactRow("App permissions", permissionSummaryLabel(settingsPerms), "lock") { n.go(Route.Health) }
                CompactRow("Privacy","Routes, photographs & local data","lock"){n.go(Route.Privacy)}
                CompactRow("Local account overview","Offline-first, no account required","profile"){n.go(Route.Account)}
                CompactRow("Your local data","Review storage and reset this device","calendar", divider = false){n.go(Route.Data)}
            }
            Section("Support & information")
            GroupedPanel {
                CompactRow("Send feedback","Report a bug, share an idea, or email developer","feedback"){n.go(Route.Feedback)}
                val settingsUriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                val settingsClipboard = LocalClipboardManager.current
                CompactRow("TAMO website & feedback","${TamoSupportConfig.TAMO_WEBSITE_HOST} · Feedback & privacy portal","globe"){
                    launchTamoWebsite(settingsUriHandler, settingsClipboard) { n.notify(it) }
                }
                CompactRow("Help & FAQ","Answers and offline data guide","profile"){n.go(Route.Help)}
                CompactRow("About TAMO","Train. Grow. Repeat.","level", divider = false){n.go(Route.About)}
            }
            Disclosure("More options"){
                MenuRow("Permissions & sensors","Camera, gallery, GPS, step sensor & alerts","heart"){n.go(Route.Health)}
            }
        }
        Route.Appearance -> {
            val darkNow = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val flexStyle = LocalTamoFlexTheme.current
            val mono = LocalTamoType.current.mono
            val tamoType = LocalTamoType.current
            Heading("Flex & Appearance", "${s.theme} · ${flexStyle.accent.label} · ${flexStyle.titleFont.label}")

            // Live Interactive TAMO Flex Preview Card
            Panel(dark = true, accent = true, tag = "LIVE AESTHETIC PREVIEW") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("DEC 30, 2026", fontFamily = mono, fontSize = 9.5.sp, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    StatusPill(flexStyle.accent.label.uppercase(), active = true)
                }
                Text(
                    "Push Day",
                    fontFamily = flexStyle.titleFont.resolveFamily(tamoType),
                    fontSize = if (flexStyle.titleFont == FlexTitleFont.Doto) 22.sp else 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Stat("48m 12s", "DURATION", modifier = Modifier.weight(1f))
                    Stat("3,648", "VOLUME", "KG", modifier = Modifier.weight(1f))
                    Stat("18", "SETS", modifier = Modifier.weight(0.75f))
                }
                DotDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Barbell bench press", fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    Text("1,440 KG", fontFamily = mono, fontSize = 11.5.sp, color = signalInk(), fontWeight = FontWeight.Bold)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("BASE THEME MODE")
                Chips(listOf("Dark", "Light", "System"), s.theme) { s.theme = it }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("FLEX ACCENT PALETTE", red = true)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlexAccentPalette.entries.forEach { pal ->
                        val active = s.flexAccent == pal.id
                        val dotColor = if (darkNow) pal.fillDark else pal.fillLight
                        Row(
                            Modifier
                                .heightIn(min = 44.dp)
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(if (active) 1.5.dp else 1.dp, if (active) dotColor else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                .clickable { s.flexAccent = pal.id }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(dotColor).border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f), CircleShape))
                            Text(pal.label, fontFamily = mono, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("SURFACE FINISH")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlexSurfaceFinish.entries.forEach { fin ->
                        val active = s.flexSurface == fin.id
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(flexTileShape())
                                .background(if (active) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(if (active) 1.5.dp else 1.dp, if (active) flexStyle.accentFill else MaterialTheme.colorScheme.outlineVariant, flexTileShape())
                                .clickable { s.flexSurface = fin.id }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(14.dp).clip(CircleShape).background(if (darkNow) fin.darkCard else fin.lightCard).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
                                Text(fin.label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Text(fin.subtitle, fontSize = 10.sp, lineHeight = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("DISPLAY TYPOGRAPHY")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlexTitleFont.entries.forEach { tf ->
                        val active = s.flexTitleFont == tf.id
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(flexTileShape())
                                .background(if (active) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(if (active) 1.5.dp else 1.dp, if (active) flexStyle.accentFill else MaterialTheme.colorScheme.outlineVariant, flexTileShape())
                                .clickable { s.flexTitleFont = tf.id }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Aa", fontFamily = tf.resolveFamily(tamoType), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (active) signalInk() else MaterialTheme.colorScheme.onSurface)
                            Text(tf.label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("CARD FRAME GEOMETRY")
                Chips(FlexFrameStyle.entries.map { it.label }, flexStyle.frameStyle.label) { picked ->
                    FlexFrameStyle.entries.firstOrNull { it.label == picked }?.let { s.flexFrameStyle = it.id }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("ANATOMICAL MUSCLE DIAGRAM", red = true)
                Text("Customize how Front & Back muscle diagrams look across Flex Portfolio, Rank, and Stickers.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Chips(FlexAnatomyBuild.entries.map { it.label }, flexStyle.anatomyBuild.label) { picked ->
                    FlexAnatomyBuild.entries.firstOrNull { it.label == picked }?.let { s.flexAnatomyBuild = it.id }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlexAnatomyFinish.entries.forEach { fin ->
                        val active = s.flexAnatomyFinish == fin.id
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(flexTileShape())
                                .background(if (active) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(if (active) 1.5.dp else 1.dp, if (active) flexStyle.accentFill else MaterialTheme.colorScheme.outlineVariant, flexTileShape())
                                .clickable { s.flexAnatomyFinish = fin.id }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(fin.label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (active) signalInk() else MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            Text(fin.subtitle, fontSize = 10.sp, lineHeight = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
            }

            ToggleRow("Muscle fiber striations", s.flexAnatomyFibers, "Render anatomical fiber detail lines inside muscles") { s.flexAnatomyFibers = it }

            val appearanceFemale = s.exerciseAthlete == ExerciseAthleteVariant.Female || s.gender.equals("Female", ignoreCase = true)
            var previewSelectedRegion by remember { mutableStateOf(FlexMuscleRegion.Chest) }
            AnatomicalDualBodyMapCard(
                title = "LIVE ANATOMY PREVIEW",
                subtitleTag = "[ ${flexStyle.anatomyFinish.label.uppercase()} · ${flexStyle.anatomyBuild.label.uppercase()} ]",
                caption = "Tap any muscle to inspect · updates Rank, Workouts & Studio defaults.",
                female = flexStyle.anatomyBuild.resolveFemale(appearanceFemale),
                mode = MuscleMapVisualMode.PrimarySecondary,
                visualState = AnatomicalMuscleVisualState(
                    primaryRegions = setOf(FlexMuscleRegion.Chest, FlexMuscleRegion.Glutes, FlexMuscleRegion.Quadriceps),
                    secondaryRegions = setOf(FlexMuscleRegion.Shoulders, FlexMuscleRegion.Abs, FlexMuscleRegion.Back, FlexMuscleRegion.Arms)
                ),
                selectedRegion = previewSelectedRegion,
                highlightPrimaryRed = true,
                darkCard = darkNow,
                anatomyFinish = flexStyle.anatomyFinish,
                showStriations = flexStyle.anatomyFibers,
                buildOverride = flexStyle.anatomyBuild,
                onSelectRegion = { reg, _ -> previewSelectedRegion = reg }
            )

            ToggleRow("Dot-matrix headlines", s.flexDotoHeaders, "Use Doto pixel typography on screen headers") { s.flexDotoHeaders = it }
            ToggleRow("Show companion", s.showCharacter, "Display companion on Home and You") { s.showCharacter = it }
            ToggleRow("Reduced motion", s.reducedMotion, "Minimize screen transitions and idle motion") { s.reducedMotion = it }

            Primary("Open TAMO / FLEX Card Studio", signal = true) {
                s.applyFlexTodayAuto()
                n.go(Route.Share)
            }
        }
        Route.Units -> {
            Heading("Measurement units","Choose profile units and workout weights separately.")
            SelectOption("Metric",s.units=="Metric","Kilograms · kilometres · centimetres"){s.updateUnits("Metric")}
            SelectOption("Imperial",s.units=="Imperial","Pounds · miles · inches"){s.updateUnits("Imperial")}
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("WORKOUT WEIGHTS (KG OR LB)")
                Chips(listOf("kg","lb"),s.weightUnit){s.weightUnit=normalizeWeightUnit(it)}
            }
            Text("Profile measurements follow Metric/Imperial above. Workout loads can be logged in kg or lb independently (e.g. metric body measurements with lb gym plates) and convert automatically.",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Route.WorkoutPrefs -> {
            Heading("Workout & activity preferences","Set logging, rest timers, and outdoor tracking.")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("WORKOUT WEIGHT UNIT");Chips(listOf("kg","lb"),s.weightUnit){s.weightUnit=normalizeWeightUnit(it)}
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("DEFAULT REST TIMER (${s.restSeconds} SEC)")
                val restChoices = (listOf(30,60,90,120,180)+s.restSeconds).distinct().sorted()
                ChipStrip(restChoices.map { "$it sec" },"${s.restSeconds} sec") {
                    s.restSeconds=it.substringBefore(" ").toInt()
                    s.coachRestChange=null
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Secondary("− 15 sec", Modifier.weight(1f), enabled = s.restSeconds >= 15) {
                        s.restSeconds = (s.restSeconds - 15).coerceAtLeast(0); s.coachRestChange = null
                    }
                    Secondary("+ 15 sec", Modifier.weight(1f), enabled = s.restSeconds <= 585) {
                        s.restSeconds = (s.restSeconds + 15).coerceAtMost(600); s.coachRestChange = null
                    }
                }
            }
            ToggleRow("Sound",s.sound){s.sound=it}
            ToggleRow("Haptic feedback",s.haptics){s.haptics=it}
            ToggleRow("Auto-start rest timer",s.autoStartRest,"Start countdown automatically when a set is checked"){s.autoStartRest=it}
            ToggleRow("Pre-fill previous sets in full view",s.prefillPrevious,"Use matching weight and reps from your last session."){s.prefillPrevious=it}
            ToggleRow("Show previous performance",s.showPrevious){s.showPrevious=it}
            ToggleRow("Separate warm-up sets",s.separateWarmups){s.separateWarmups=it}
            Section("Achievement milestones")
            Panel(compact = true) {
                val wUnit = normalizeWeightUnit(s.weightUnit)
                val heavyDisplay = convertKgToDisplayValue(s.heavyLifterTargetKg, wUnit).toInt()
                Kicker("HEAVY LIFTER TARGET ($heavyDisplay $wUnit)")
                Text("Configure the working-set load threshold for the Heavy Lifter achievement.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ChipStrip(listOf(60.0, 80.0, 100.0, 140.0, 180.0).map { "${convertKgToDisplayValue(it, wUnit).toInt()} $wUnit" }, "$heavyDisplay $wUnit") { label ->
                    val num = label.substringBefore(" ").toDoubleOrNull() ?: 100.0
                    s.heavyLifterTargetKg = (if (wUnit == "lb") num / LB_PER_KG else num).coerceIn(40.0, 400.0)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                Kicker("EARLY BIRD MORNING WINDOW (${s.earlyBirdStartHour.toString().padStart(2,'0')}:00–${s.earlyBirdEndHour.toString().padStart(2,'0')}:00)")
                ChipStrip(listOf("04:00–09:00", "05:00–10:00", "06:00–11:00"), "${s.earlyBirdStartHour.toString().padStart(2,'0')}:00–${s.earlyBirdEndHour.toString().padStart(2,'0')}:00") { slot ->
                    s.earlyBirdStartHour = slot.substringBefore(":").toIntOrNull() ?: 5
                    s.earlyBirdEndHour = slot.substringAfter("–").substringBefore(":").toIntOrNull() ?: 10
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                Kicker("NIGHT WARRIOR EVENING WINDOW (${s.nightWarriorStartHour.toString().padStart(2,'0')}:00–${s.nightWarriorEndHour.toString().padStart(2,'0')}:59)")
                ChipStrip(listOf("18:00–22:59", "19:00–23:59", "20:00–23:59"), "${s.nightWarriorStartHour.toString().padStart(2,'0')}:00–${s.nightWarriorEndHour.toString().padStart(2,'0')}:59") { slot ->
                    s.nightWarriorStartHour = slot.substringBefore(":").toIntOrNull() ?: 19
                    s.nightWarriorEndHour = slot.substringAfter("–").substringBefore(":").toIntOrNull() ?: 23
                }
            }
            Secondary("Preview rest timer"){n.go(Route.Rest)}
        }
        Route.ActivityPrefs -> {
            Heading("Activity preferences")
            ToggleRow("3-second countdown before start",s.countdown){s.countdown=it}
            ToggleRow("Auto-pause on GPS stop",s.autoPause){s.autoPause=it}
            ToggleRow("Hide route start & end",s.hideRouteEnds,"For sharing privacy"){s.hideRouteEnds=it}
            ToggleRow("Online maps & automatic cache",s.onlineMapTiles,"Android downloads nearby map tiles when connected. Tile requests send coordinates and IP to Esri. Turn off to use stored tiles only."){s.onlineMapTiles=it}
            MapTileCachePanel(n)
            Text("Countdown controls your activity timer. Auto-pause pauses the timer when live GPS speed drops below 0.8 km/h. Route privacy trims 200 m from each end on share cards.",color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Route.Notifications -> {
            val controller = LocalReminders.current
            Heading("Workout reminders and alerts")
            if (controller.supported && !controller.allowed) {
                Panel(accent = true) {
                    Kicker("PERMISSION NEEDED", red = true)
                    Text("Notifications are disabled. Enable them so scheduled workouts and milestone alerts can reach you.", fontSize = 13.sp)
                    Primary("Enable notifications", signal = true) { controller.requestPermission() }
                    Secondary("Open notification settings") { controller.openSettings() }
                }
            }
            MenuRow("Training reminder schedules","Days, times and planned workout alerts","bell"){n.go(Route.Reminders)}
            ToggleRow("Milestone alerts", s.milestoneAlerts, "Notify when your companion levels up.") { s.milestoneAlerts = it }
            if (controller.supported && controller.allowed) {
                Secondary("Send test milestone alert") {
                    n.notify(if (controller.notifyEvent("TAMO · Milestone ready", "Level-up and milestone alerts are active.")) "Test alert sent" else "Notifications are blocked.")
                }
            }
            Text("Training schedules and milestone alerts deliver local notifications when permission is enabled.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Route.Accessibility -> {
            Heading("Display and feedback")
            ToggleRow("Reduced motion",s.reducedMotion,"Removes screen and character motion"){s.reducedMotion=it}
            ToggleRow("Sound",s.sound){s.sound=it}
            ToggleRow("Haptic feedback",s.haptics){s.haptics=it}
            ToggleRow("Character visibility",s.showCharacter){s.showCharacter=it}
            Text("TAMO follows your device's text scale. Controls have readable labels, accessible descriptions and generous touch targets.",lineHeight=24.sp)
        }
        Route.Privacy -> {
            Heading("Privacy controls")
            Panel{Glyph("lock",Modifier.size(32.dp));Text("Saved on your device",fontSize=21.sp,fontWeight=FontWeight.SemiBold);Text("Workout logs, activities, photos, and profile choices stay in local device storage with no account, no ads, no tracking cookies, and no third-party analytics. Personal state files are excluded from Android cloud Auto Backup.",lineHeight=22.sp)}
            ToggleRow("Hide route start & end",s.hideRouteEnds,"Trims 200 m from each end on share cards"){s.hideRouteEnds=it}
            ToggleRow("Private progress photographs",s.photoPrivate,"Keep progress photos out of shared recaps"){s.photoPrivate=it}
            ToggleRow("Online maps & automatic cache",s.onlineMapTiles,"On by default for new installs. Android requests tiles from Esri when connected, sending tile coordinates and IP. Turn off to use stored tiles only."){s.onlineMapTiles=it}
            MenuRow("Privacy policy","Data collection, permissions, retention & rights","lock"){n.go(Route.Legal,"Privacy policy")}
            MenuRow("Terms of use","App scope, fitness safety & acceptable use","profile"){n.go(Route.Legal,"Terms of use")}
            MenuRow("Refund & store policy","Paid app purchase & app store refund rules","stats"){n.go(Route.Legal,"Refund & store policy")}
            Secondary("Manage & erase local data"){n.go(Route.Data)}
        }
        Route.Data -> {
            val transfer = rememberDataTransferController()
            val photoStorage = LocalPhotoStorage.current
            val cleaner = LocalDeviceDataCleaner.current
            val tracker = LocalLocationTracker.current
            val coachModelManager = LocalCoachModelManager.current
            val dataScope = rememberCoroutineScope()
            Heading("Local data","Back up, restore, export or clear the training data on this device.")
            Section("Backup & restore")
            Panel {
                StatPair(s.savedWorkouts.size.toString(), "WORKOUTS", s.savedActivities.size.toString(), "ACTIVITIES")
                Text("Backups include routines, GPS routes, companion look, measurements, and preferences.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Primary("Save backup", Modifier.weight(1f), signal = transfer.supported, enabled = transfer.supported) {
                        transfer.exportTextFile("tamo-backup.tamo", "text/plain", s.savedText()) { ok, msg ->
                            n.notify(if (ok) "Backup saved to device" else msg)
                        }
                    }
                    Secondary("Restore file", Modifier.weight(1f), enabled = transfer.supported) {
                        transfer.importTextFile("text/plain") { text ->
                            if (text == null) {
                                n.notify("No backup file selected")
                            } else {
                                n.confirm(
                                    "Replace current data with backup?",
                                    "Restoring overwrites your current local profile, routines, and saved sessions.",
                                    "Restore backup"
                                ) {
                                    if (s.restoreText(text)) {
                                        s.empty = false
                                        n.notify("Backup restored")
                                        n.root(Route.Home)
                                    } else {
                                        n.notify("Could not restore: invalid backup file")
                                    }
                                }
                            }
                        }
                    }
                }
                if (!transfer.supported) {
                    Text("File backup and restore are unavailable on this platform.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Section("Export spreadsheets & routes")
            GroupedPanel {
                if (!transfer.supported) {
                    CompactRow("File export unavailable on this platform", "Available on mobile builds", "lock", divider = false) {}
                } else {
                    CompactRow("Export workout data (CSV)","${s.savedWorkouts.size} saved workouts","train"){
                        transfer.exportTextFile("tamo-workouts.csv", "text/csv", s.exportWorkoutsCsv()) { ok, msg ->
                            n.notify(if (ok) "Workouts CSV exported" else msg)
                        }
                    }
                    CompactRow("Export activity data (CSV)","${s.savedActivities.size} saved activities","route"){
                        transfer.exportTextFile("tamo-activities.csv", "text/csv", s.exportActivitiesCsv()) { ok, msg ->
                            n.notify(if (ok) "Activities CSV exported" else msg)
                        }
                    }
                    CompactRow("Export GPS routes (GPX)","${s.savedActivities.count{it.routePoints.isNotEmpty()}} recorded routes","route", divider = false){
                        val routes = s.savedActivities.count{it.routePoints.isNotEmpty()}
                        if (routes == 0) n.notify("No recorded GPS routes to export yet")
                        else transfer.exportTextFile("tamo-routes.gpx", "application/gpx+xml", s.exportActivitiesGpx()) { ok, msg ->
                            n.notify(if (ok) "GPX routes exported" else msg)
                        }
                    }
                }
            }
            Section("Offline map cache")
            MapTileCachePanel(n)
            TextButton(onClick={n.confirm("Clear saved history?","This clears locally saved session entries and their logged sets.","Clear history"){s.plans.indices.forEach{i->s.plans[i]=s.plans[i].copy(logId="")};s.sessions.clear();s.savedWorkouts.flatMap{it.formReports}.mapNotNull{it.videoId}.forEach(::deleteFormVideo);s.savedWorkouts.clear();s.savedActivities.clear();s.empty=true;n.notify("Saved history cleared")}},modifier=Modifier.heightIn(min=48.dp)){Text("Clear history", color = MaterialTheme.colorScheme.error)}
            TextButton(onClick={n.confirm("Reset & erase all local data?","Permanently erases your profile, workout/activity logs, routines, food logs, coach memory, GPS routes, progress photos, cached map tiles, reminders, step cache, achievements, and downloaded AI models from this device. This cannot be undone.","Erase all data"){coachModelManager.cancelDownload();tracker.reset();s.restoreText(PrototypeState(demo=false).savedText());s.notices.clear();s.coachContext=CoachConversationContext();s.recentAchievementUnlocks.clear();s.stepResetNonce++;s.photos.clear();s.progressPhotos.clear();s.sharePhoto=null;s.shareRoute=null;s.shareSessionId="";s.shareAdjustPhoto=false;s.empty=false;photoStorage.clearAll();cleaner.clearAllPlatformData();n.root(Route.Welcome);n.notify("All local TAMO data erased")}},modifier=Modifier.heightIn(min=48.dp)){Text("Erase all local data", color = MaterialTheme.colorScheme.error)}
        }
        Route.Health -> {
            val stepCounter = LocalStepCounter.current
            val tracker = LocalLocationTracker.current
            val appPermissions = LocalAppPermissions.current
            Heading("Permissions & sensors.","Manage Camera, Gallery, Location, Steps, and Alerts locally on this device.")
            AppPermissionsSection(permissions = appPermissions)
            Section("Live device sensors")
            Panel {
                Kicker("LOCATION / GPS", red = tracker.permissionGranted)
                Text(if (tracker.supported) tracker.statusText else "Location hardware unavailable", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                if (tracker.supported && !tracker.permissionGranted) {
                    Secondary("Grant location permission") { tracker.requestPermissionAndStart() }
                }
            }
            MenuRow("Hardware step sensor", if (stepCounter.supported) "${stepCounter.sensorStepsToday} steps today · ${stepCounter.statusText}" else "Step sensor unavailable", "move") {
                n.go(Route.Steps)
            }
        }
        Route.Account -> {
            Heading("Local by design.","TAMO runs offline on your device with no account required.")
            Panel{Tamaraw(Modifier.size(60.dp));Text("Your training stays yours.",fontSize=22.sp,fontWeight=FontWeight.SemiBold);Text("All workouts, GPS routes, and progress remain stored locally on your device.")}
            Secondary("Back"){n.back()}
        }
        Route.Help -> {
            Heading("A little guidance.")
            val faqs=listOf(
                "Does TAMO work offline?" to "Yes. Workout logs, timers, step counting, character choices, and local backups work offline and save directly on this device.",
                "Is my character tied to my weight?" to "No. Character appearance is entirely your choice and never derived from body measurements.",
                "Do cosmetics improve performance?" to "No. Cosmetics change appearance only.",
                "Are my workout & GPS records real?" to "Yes. All completed workouts, sets, hardware step counts, and recorded GPS routes are saved locally on your device and can be exported as CSV, GPX, or a .tamo backup.",
                "Where is my data saved?" to "Everything saves locally on your device. You can export backups or clear history anytime in Settings → Backup & local data."
            )
            faqs.forEach{(q,a)->Disclosure(q){Text(a, fontSize = 13.sp, lineHeight = 20.sp)}}
            MenuRow("Send feedback","Share ideas or report a bug","feedback"){n.go(Route.Feedback)}
            val helpUriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            val helpClipboard = LocalClipboardManager.current
            MenuRow("TAMO website & feedback","Visit ${TamoSupportConfig.TAMO_WEBSITE_HOST}","globe"){
                launchTamoWebsite(helpUriHandler, helpClipboard) { n.notify(it) }
            }
            MenuRow("About & credits","The people and ideas behind TAMO","level"){n.go(Route.About)}
        }
        Route.Feedback -> {
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            val clipboard = LocalClipboardManager.current
            val platformName = remember { getPlatform().name }
            Heading("Help shape TAMO.","Send feedback directly by email or visit the TAMO website.")
            var category by remember { mutableStateOf(TamoSupportConfig.FEEDBACK_CATEGORIES.first()) }
            var message by remember { mutableStateOf("") }
            var includeDeviceMeta by remember { mutableStateOf(true) }
            var mailUnavailable by remember { mutableStateOf(false) }

            Chips(TamoSupportConfig.FEEDBACK_CATEGORIES, category) { category = it }
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
                label = { Text("What's on your mind?") }
            )
            ToggleRow(
                "Include app & device info",
                includeDeviceMeta,
                "Appends TAMO ${TamoSupportConfig.APP_VERSION_DISPLAY} and $platformName only — no personal data."
            ) { includeDeviceMeta = it }

            Panel(compact = true) {
                Kicker("DESTINATION EMAIL")
                Text(
                    TamoSupportConfig.SUPPORT_EMAIL,
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Subject format: ${buildFeedbackSubject(category)}",
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (mailUnavailable) {
                Text(
                    "No email app was found on this device. Your formatted feedback was copied so you can paste it into any mail app.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Primary("Send feedback via email", signal = true, enabled = message.isNotBlank()) {
                val opened = launchFeedbackEmail(
                    uriHandler = uriHandler,
                    clipboard = clipboard,
                    category = category,
                    message = message,
                    platformName = platformName,
                    includeDeviceMeta = includeDeviceMeta
                ) { n.notify(it) }
                mailUnavailable = !opened
            }
            Secondary("Copy feedback to clipboard", enabled = message.isNotBlank()) {
                clipboard.setText(
                    AnnotatedString(
                        buildFeedbackClipboardText(category, message, platformName, includeDeviceMeta)
                    )
                )
                n.notify("Feedback copied to clipboard")
            }
            Section("Website & feedback portal")
            MenuRow(
                "Open TAMO website & web form",
                "${TamoSupportConfig.TAMO_WEBSITE} · Feedback form & privacy",
                "globe"
            ) {
                launchTamoWebsite(uriHandler, clipboard) { n.notify(it) }
            }
            MenuRow("About & privacy policy", "Offline architecture & support details", "lock") {
                n.go(Route.About)
            }
        }
        Route.About -> {
            val platformName = remember { getPlatform().name }
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            val clipboard = LocalClipboardManager.current
            Tamaraw(Modifier.size(90.dp));DotWord("TAMO.",Modifier.width(240.dp).height(60.dp));Heading("Train. Grow. Repeat.","A fitness instrument first. A personal companion second.")
            Text("Inspired by the Philippine tamaraw: resilient, grounded, and entirely its own.",lineHeight=25.sp)
            Kicker("DESIGN & DEVELOPMENT / JWYETDEV");Text("Version ${TamoSupportConfig.APP_VERSION_DISPLAY} · Running on $platformName (Kotlin Multiplatform) · Package: ${TamoSupportConfig.PACKAGE_ID}\nSupport & privacy contact: ${TamoSupportConfig.SUPPORT_EMAIL}\nTAMO website: ${TamoSupportConfig.TAMO_WEBSITE}",fontSize=13.sp,lineHeight=20.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Kicker("TAMO AI · ON-DEVICE MODEL");Text("Tamo AI offline coaching uses local rule-based guidance across platforms and supports Qwen2.5-0.5B-Instruct (Apache 2.0, Alibaba Cloud Qwen Team) running locally via llama.cpp / GGML (MIT) on Android.",fontSize=13.sp,lineHeight=20.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            MenuRow("Visit TAMO website","Open ${TamoSupportConfig.TAMO_WEBSITE_HOST}","globe"){
                launchTamoWebsite(uriHandler, clipboard) { n.notify(it) }
            }
            MenuRow("Send feedback","Report a bug or suggest a feature","feedback"){n.go(Route.Feedback)}
            MenuRow("Privacy policy","Local storage, permissions & deletion","lock"){n.go(Route.Legal,"Privacy policy")};MenuRow("Terms of use","App scope, safety & acceptable use","profile"){n.go(Route.Legal,"Terms of use")}
            MenuRow("Refund & store policy","Paid app purchase & store refund rules","stats"){n.go(Route.Legal,"Refund & store policy")}
            MenuRow("Open-source licenses & asset credits","Dependencies and artwork attribution","calendar"){n.go(Route.Credits)}
            Secondary("Replay welcome"){s.onboarding=true;n.go(Route.Welcome)}
        }
        Route.Legal -> {
            if(screen.arg=="Font licenses"){FontLicenses();return}
            Kicker("TAMO INFORMATION",red=true);Heading(screen.arg)
            when (screen.arg) {
                "Privacy policy" -> {
                    Panel {
                        Text("1. Who operates TAMO", fontWeight = FontWeight.SemiBold)
                        Text("TAMO (package dev.jwyet.tamo, developed and published by jwyetdev) is an offline-first fitness utility. Contact: ${TamoSupportConfig.SUPPORT_EMAIL} · Website: ${TamoSupportConfig.TAMO_WEBSITE}. TAMO has no user accounts, no developer cloud servers, no ads, no third-party analytics SDKs, and no tracking cookies.", fontSize = 13.sp, lineHeight = 20.sp)
                    }
                    Panel {
                        Text("2. Local-only data stored on your device", fontWeight = FontWeight.SemiBold)
                        Text("Your profile name, age (13+), height, weight, goal weight (optional), gender selection, routines, workout sets, food logs, step counts, GPS routes, progress photos, and coach memory stay in app-private storage on your device so workouts, calorie estimates, and local reminders function. On Android, personal training state files and preferences are excluded from Google Auto Backup.", fontSize = 13.sp, lineHeight = 20.sp)
                    }
                    Panel {
                        Text("3. Optional device permissions", fontWeight = FontWeight.SemiBold)
                        Text("Location (foreground GPS & Android foreground service during outdoor sessions), Activity Recognition (Android hardware step counter), Camera/Photos (progress photos and share cards), and Notifications (local reminders) are requested only when you choose those features and can be revoked anytime in system settings.", fontSize = 13.sp, lineHeight = 20.sp)
                    }
                    Panel {
                        Text("4. Optional third-party network connections", fontWeight = FontWeight.SemiBold)
                        Text("Live online map tiles from Esri ArcGIS (server.arcgisonline.com) are OFF by default; enabling Online map tiles sends requested tile coordinates and your IP address to Esri. Optional Android AI model downloads connect over HTTPS to Hugging Face with SHA-256 verification. Exports (.tamo, .csv, .gpx), share images, and email drafts run only when you initiate them.", fontSize = 13.sp, lineHeight = 20.sp)
                    }
                    Panel {
                        Text("5. Retention, deletion & children's privacy (13+)", fontWeight = FontWeight.SemiBold)
                        Text("Data stays on your device until you clear logs, forget individual Coach memories, delete photos, use Settings → Your local data → Erase all local data, or uninstall the app. TAMO is intended for ages 13+ and does not knowingly collect data from children under 13.", fontSize = 13.sp, lineHeight = 20.sp)
                    }
                }
                "Refund & store policy" -> {
                    Panel {
                        Text("One-time paid distribution — no subscriptions", fontWeight = FontWeight.SemiBold)
                        Text("TAMO has no recurring subscriptions, no in-app purchases (IAP), no hidden fees, and no paid unlock tiers inside the app. Coins and cosmetics are earned exclusively through workouts.", fontSize = 13.sp, lineHeight = 20.sp)
                    }
                    Panel {
                        Text("How store refunds work", fontWeight = FontWeight.SemiBold)
                        Text("If you purchased TAMO as a paid app through Google Play or the Apple App Store, billing and refunds are processed directly by that store under its refund policy and applicable consumer protection laws (e.g., Google Play refund request via play.google.com/store/account or Google Play Help; Apple refund request via reportaproblem.apple.com). Uninstalling TAMO deletes local data; there is no recurring subscription to cancel. Support: ${TamoSupportConfig.SUPPORT_EMAIL}.", fontSize = 13.sp, lineHeight = 20.sp)
                    }
                }
                else -> {
                    Panel {
                        Text("1. License & acceptable use", fontWeight = FontWeight.SemiBold)
                        Text("TAMO is licensed for personal, non-commercial fitness logging. You may not redistribute bundled proprietary artwork, reverse engineer protected binaries except where permitted by mandatory law, or misuse TAMO in ways that violate third-party rights.", fontSize = 13.sp, lineHeight = 20.sp)
                    }
                    Panel {
                        Text("2. Health, age & AI limitations", fontWeight = FontWeight.SemiBold)
                        Text("TAMO provides general workout logging, exercise demonstrations, and automated offline guidance. It is not a medical device and does not provide medical advice, diagnosis, or emergency support. Stop training immediately if you experience chest pain, dizziness, or sharp pain. TAMO is intended for ages 13+ (minors 13–17 should train with parent/guardian/coach supervision).", fontSize = 13.sp, lineHeight = 20.sp)
                    }
                    Panel {
                        Text("3. Virtual items, liability & warranty", fontWeight = FontWeight.SemiBold)
                        Text("In-app levels, XP, coins, and cosmetics have no real-world cash value and cannot be traded or redeemed. Back up important data regularly with Export Backup (.tamo). To the maximum extent permitted by applicable law, TAMO is provided 'as is' without warranties of specific fitness results; statutory consumer rights remain unaffected.", fontSize = 13.sp, lineHeight = 20.sp)
                    }
                }
            }
        }
        Route.Credits -> {
            Heading("Made with care.")
            Section("Technology");Text("Kotlin & kotlinx.coroutines / kotlinx.serialization (JetBrains) · Apache 2.0\nCompose Multiplatform & Material3 (JetBrains) · Apache 2.0\nAndroidX Core, Activity, Lifecycle, Window, ProfileInstaller (AOSP) · Apache 2.0\nosmdroid 6.1.20 · Apache 2.0 (Optional online map tiles © Esri, OpenStreetMap contributors)\nllama.cpp / GGML · MIT License (on-device Android Tamo AI runtime)\nQwen2.5-0.5B-Instruct · Alibaba Cloud Qwen Team · Apache 2.0 (on-device AI model)",lineHeight=22.sp)
            Section("Artwork & typography");Text("TAMO tamaraw mark, icons, and 3D/pixel graphics are bundled with TAMO. Inter, Space Grotesk, Doto, and IBM Plex Mono are bundled under the SIL Open Font License 1.1.",lineHeight=22.sp)
            MenuRow("Font licenses","Read the bundled font notices","calendar"){n.go(Route.Legal,"Font licenses")}
        }
        else -> {Heading("TAMO");Text("Train. Grow. Repeat.");Secondary("Back to home"){n.root(Route.Home)}}
    }
}

@Composable
private fun MapTileCachePanel(n: Navigator) {
    val mapCache = LocalMapTileCache.current
    val cacheState = mapCache.state
    if (!cacheState.supported) return

    val scope = rememberCoroutineScope()
    val canClear = canSafelyClearMapCache(cacheState.isOnline, cacheState.cachedBytes, cacheState.isClearing)
    LaunchedEffect(Unit) { mapCache.refreshStats() }

    Panel(compact = true) {
        Kicker(
            if (cacheState.isOnline) "MAP TILE CACHE · ONLINE"
            else "MAP TILE CACHE · OFFLINE PROTECTED",
            red = !cacheState.isOnline && cacheState.cachedBytes > 0L
        )
        StatPair(
            formatMapCacheSize(cacheState.cachedBytes),
            "CACHED STORAGE",
            cacheState.tileCount.toString(),
            "OFFLINE TILES"
        )
        Text(
            if (!cacheState.isOnline && cacheState.cachedBytes > 0L)
                "Cached maps stay saved offline while internet is unavailable. Reconnect to clear or refresh tiles."
            else "Viewed and pre-cached map tiles remain available offline. Clear only when online to re-download fresh tiles cleanly.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Secondary("Refresh stats", Modifier.weight(1f), enabled = !cacheState.isClearing) {
                mapCache.refreshStats()
            }
            Secondary(
                text = when {
                    cacheState.isClearing -> "Clearing…"
                    !cacheState.isOnline && cacheState.cachedBytes > 0L -> "Needs internet"
                    else -> "Clear map cache"
                },
                modifier = Modifier.weight(1f),
                enabled = canClear
            ) {
                n.confirm(
                    "Clear cached map tiles?",
                    "Removes ${formatMapCacheSize(cacheState.cachedBytes)} (${cacheState.tileCount} tiles) from device storage and refreshes fresh tiles when online.",
                    "Clear map cache"
                ) {
                    scope.launch {
                        when (mapCache.clearCacheIfOnline()) {
                            MapCacheClearResult.Cleared -> n.notify("Map tile cache cleared")
                            MapCacheClearResult.OfflineProtected -> n.notify("Offline: cached maps protected")
                            MapCacheClearResult.NothingToClear -> n.notify("Map cache is already empty")
                            MapCacheClearResult.Busy -> n.notify("Clearing in progress")
                            MapCacheClearResult.Failed -> n.notify("Could not clear map cache")
                        }
                    }
                }
            }
        }
    }
}
