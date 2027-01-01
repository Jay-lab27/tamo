package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class ShareCardsTest {
    @Test fun photoFramingCanUseTheOriginalCropWithoutExposingBlankEdges(){
        val story=sharePhotoPanLimits(1.5f,9f/16f,1f);assertTrue(story.first>.8f);assertEquals(0f,story.second)
        val square=sharePhotoPanLimits(1f,1f,2f);assertEquals(.5f,square.first);assertEquals(.5f,square.second)
        val tall=sharePhotoPanLimits(.5f,1f,1f);assertEquals(0f,tall.first);assertEquals(.5f,tall.second)
    }
    @Test fun runningUsesMeasuredDistanceAndConvertsPaceWithUnits(){
        val run=SavedActivity("r","Running",1500,5.0,"",0)
        val km=run.shareContent().metrics
        assertEquals(ShareMetric("Distance","5.00","km"),km[0]);assertEquals(ShareMetric("Avg pace","05:00","/km"),km[1]);assertEquals("25m 0s",km[2].value)
        val miles=run.shareContent(true).metrics
        assertEquals("3.11",miles[0].value);assertEquals("08:03",miles[1].value);assertEquals("/mi",miles[1].unit)
        assertEquals("km",run.shareContent().metrics[0].unit)
    }
    @Test fun activityFamiliesUseCorrectMetricsWithoutInventingMeasurements(){
        assertEquals("Avg speed",SavedActivity("c","Cycling",3600,20.0,"",0).shareContent().metrics[1].label)
        assertEquals("/100 m",SavedActivity("s","Swimming",120,100.0,"",0).shareContent().metrics[1].unit)
        assertEquals("/500 m",SavedActivity("r","Rowing",120,500.0,"",0).shareContent().metrics[1].unit)
        assertEquals(listOf("Time"),SavedActivity("y","Yoga",600,null,"",0).shareContent().metrics.map{it.label})
        assertEquals(listOf("Jumps","Time"),SavedActivity("j","Jump rope",600,150.0,"",0).shareContent().metrics.map{it.label})
        assertEquals(listOf("Distance","Time"),SavedActivity("z","Running",600,0.0,"",0).shareContent().metrics.map{it.label})
    }
    @Test fun sharingHistoryUsesTheRequestedSessionAndNeverSubstitutesAnother(){
        val s=PrototypeState(false);s.shareSource="Outdoor activity"
        s.savedActivities.addAll(listOf(SavedActivity("new","Cycling",3600,20.0,"",0),SavedActivity("old","Running",1500,5.0,"",0)))
        s.shareSessionId="old";assertEquals("Running",s.shareContent().title)
        s.shareSessionId="deleted";assertFalse(s.shareContent().hasData);assertTrue(s.shareContent().metrics.isEmpty())
    }
    @Test fun gpxKeepsSegmentsAndIgnoresCommentedCoordinates(){
        val route=parseShareGpx("""<gpx><trk><trkseg><trkpt lat="14" lon="121"/><trkpt lon="121.01" lat="14.01"/></trkseg><!-- <trkpt lat="50" lon="10"/> --><trkseg><trkpt lat="14.1" lon="121.1"/><trkpt lat="14.11" lon="121.11"/></trkseg></trk></gpx>""")
        assertEquals(2,route.segments.size);assertEquals(4,route.pointCount)
        assertFailsWith<IllegalArgumentException>{parseShareGpx("""<gpx><trkpt lat="91" lon="1"/><trkpt lat="1" lon="1"/></gpx>""")}
        assertFailsWith<IllegalArgumentException>{parseShareGpx("<html>not a route</html>")}
        assertFailsWith<IllegalArgumentException>{parseShareGpx("<gpx><trkpt lat='1' lon='1'/>")}
    }
    @Test fun endpointPrivacyIsDistanceBasedAndDoesNotLeakRepeatedCoordinates(){
        val p=(0..20).map{ShareRoutePoint(14.0,121.0+it*.0005)}
        val route=ShareRoute(listOf(p));val hidden=route.privateSegments(true).flatten()
        assertTrue(hidden.size in 2..18);assertTrue(p.first() !in hidden);assertTrue(p.last() !in hidden)
        assertEquals(p,route.privateSegments(false).single())
        assertTrue(ShareRoute(listOf(p.take(3))).privateSegments(true).isEmpty())
        val loop=ShareRoute(listOf(p+p.reversed()+p))
        assertTrue(loop.privateSegments(true).first().first()!=p.first())
    }
    @Test fun projectionCrossesTheDatelineWithoutDistortingTheOutline(){
        val points=projectShareRoute(listOf(listOf(ShareRoutePoint(10.0,179.99),ShareRoutePoint(10.01,-179.99),ShareRoutePoint(10.02,-179.98)))).flatten()
        assertTrue(points.all{it.x.isFinite()&&it.y.isFinite()&&it.x in 0f..1f&&it.y in 0f..1f})
        assertTrue(points[1].x>points[0].x)
        assertEquals(1080 to 1920,shareDimensions("Story"));assertEquals(1080 to 1080,shareDimensions("Square"));assertEquals(1080 to 1350,shareDimensions("Portrait"))
    }
    @Test fun trailPresetsProjectCleanlyAndSupportEndpointPrivacy(){
        assertTrue(TrailPresets.size >= 5)
        TrailPresets.values.forEach { route ->
            val projected = projectShareRoute(route.segments).flatten()
            assertTrue(projected.size >= 5)
            assertTrue(projected.all { it.x in 0f..1f && it.y in 0f..1f })
            assertTrue(route.privateSegments(true).isNotEmpty())
        }
        assertEquals(TrailPresets["River Bend"], defaultTrailForActivity("Running"))
        assertEquals(TrailPresets["City Loop"], defaultTrailForActivity("Cycling"))
    }
    @Test fun warmUpOnlyWorkoutReportsCompletedSetsWithoutZeroHoldTime(){
        val s = PrototypeState(false)
        s.shareSource = "Workout"
        s.savedWorkouts.add(SavedWorkout(
            title = "Warm-up Session",
            duration = 600,
            notes = "",
            sets = mapOf("Plank" to listOf(SetRow("", "30", done = true, kind = SetKind.WarmUp))),
            id = "wu1",
            volumeKg = 0.0,
            rewardXp = 10
        ))
        s.shareSessionId = "wu1"
        val content = s.shareContent()
        assertTrue(content.hasData)
        assertTrue(content.metrics.any { it.label == "Sets done" && it.value == "1" })
        assertTrue(content.metrics.any { it.label == "Completed sets" && it.value == "1" })
        assertFalse(content.metrics.any { it.label == "Hold time" })
    }
    @Test fun unlockedAchievementSurfacesTargetAndUpdateUnitsSyncsShareUnits(){
        val s = PrototypeState(false)
        s.savedWorkouts.add(SavedWorkout("First", 300, "", emptyMap(), id = "w1"))
        s.shareSource = "First lift"
        val badgeContent = s.shareContent()
        assertTrue(badgeContent.hasData)
        assertEquals(listOf(ShareMetric("Milestone", "1 / 1")), badgeContent.metrics)

        s.updateUnits("Imperial")
        assertEquals("Miles", s.shareUnits)
        s.updateUnits("Metric")
        assertEquals("Kilometres", s.shareUnits)
    }

    @Test fun workoutTopLiftAndExercisePrSourcePrioritizeExerciseFlex() {
        val s = PrototypeState(false)
        s.weightUnit = "kg"
        s.savedWorkouts.add(SavedWorkout(
            title = "Upper Strength",
            duration = 2400,
            notes = "",
            sets = mapOf(
                "Barbell bench press" to listOf(SetRow("100", "8", done = true, kind = SetKind.Working)),
                "Push-up" to listOf(SetRow("0", "25", done = true, kind = SetKind.Working))
            ),
            id = "u1",
            volumeKg = 800.0,
            rewardXp = 50
        ))
        s.shareSource = "Workout"
        s.shareSessionId = "u1"
        val workoutCard = s.shareContent()
        assertEquals("Time", workoutCard.metrics[0].label)
        assertEquals("Volume", workoutCard.metrics[1].label)
        assertTrue(workoutCard.metrics.any { it.label == "Top lift" && it.value.contains("100") })

        s.shareSource = "Exercise PR"
        s.shareSessionId = "Barbell bench press"
        val prCard = s.shareContent()
        assertTrue(prCard.hasData)
        assertTrue(prCard.title.contains("Barbell bench press"))
        assertEquals(ShareMetric("Best lift", "100", "kg"), prCard.metrics[0])
        assertTrue(prCard.metrics.any { it.label == "Est. 1RM" })
    }

    @Test fun customizableFlexThemePresetsAndCardSettingsPersistCleanly() {
        val s = PrototypeState(demo = false)
        s.flexAccent = "Gold"
        s.flexSurface = "Carbon"
        s.flexTitleFont = "Mono"
        s.flexFrameStyle = "Editorial"
        s.flexDotoHeaders = false

        s.shareTemplate = "Black + red"
        s.shareLayout = "Strava"
        s.shareAccent = "Cyan"
        s.shareFont = "Grotesk"
        s.shareFrame = "Film"
        s.shareCardSurface = "Carbon"
        s.shareBodyMapSide = "Dual"
        s.shareAnatomyStyle = "Wireframe"
        s.shareAnatomyBuild = "Male"
        s.shareAnatomyFibers = false
        s.shareAnatomyScale = "Hero"
        s.shareScrim = 0.45f
        s.flexAnatomyFinish = "Monochrome"
        s.flexAnatomyFibers = false
        s.flexAnatomyBuild = "Female"
        s.toggleCustomFlexMuscle(FlexMuscleRegion.Chest)
        s.toggleCustomFlexMuscle(FlexMuscleRegion.Back)
        s.toggleCustomFlexMuscle(FlexMuscleRegion.Back) // cycled to secondary
        s.shareShowIdentity = false
        s.shareShowDate = true
        s.shareShowBreakdown = true
        s.shareShowDayCount = true
        s.shareShowRankBadge = true
        s.shareCustomHeadline = "HEAVY PUSH // PR"
        s.shareCustomCaption = "back to gym ulet"

        val savedPreset = s.saveCurrentFlexPreset("Night Iron")
        assertEquals("Night Iron", savedPreset.name)
        assertEquals("Wireframe", savedPreset.anatomyStyle)
        assertEquals("Hero", savedPreset.anatomyScale)
        assertEquals(1, s.flexSavedPresets.size)

        val encoded = s.savedText()
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(encoded))

        assertEquals("Gold", restored.flexAccent)
        assertEquals("Carbon", restored.flexSurface)
        assertEquals("Mono", restored.flexTitleFont)
        assertEquals("Editorial", restored.flexFrameStyle)
        assertFalse(restored.flexDotoHeaders)
        assertEquals("Monochrome", restored.flexAnatomyFinish)
        assertFalse(restored.flexAnatomyFibers)
        assertEquals("Female", restored.flexAnatomyBuild)

        assertEquals("Black + red", restored.shareTemplate)
        assertEquals("Strava", restored.shareLayout)
        assertEquals("Cyan", restored.shareAccent)
        assertEquals("Grotesk", restored.shareFont)
        assertEquals("Film", restored.shareFrame)
        assertEquals("Dual", restored.shareBodyMapSide)
        assertEquals("Wireframe", restored.shareAnatomyStyle)
        assertEquals("Male", restored.shareAnatomyBuild)
        assertFalse(restored.shareAnatomyFibers)
        assertEquals("Hero", restored.shareAnatomyScale)
        assertEquals(0.45f, restored.shareScrim)
        assertTrue(restored.shareAnatomyCustomMuscles)
        assertEquals(listOf(FlexMuscleRegion.Chest), restored.shareCustomPrimaryMuscles.toList())
        assertEquals(listOf(FlexMuscleRegion.Back), restored.shareCustomSecondaryMuscles.toList())
        assertFalse(restored.shareShowIdentity)
        assertTrue(restored.shareShowDayCount)
        assertTrue(restored.shareShowRankBadge)
        assertEquals("HEAVY PUSH // PR", restored.shareCustomHeadline)
        assertEquals("back to gym ulet", restored.shareCustomCaption)

        assertEquals(1, restored.flexSavedPresets.size)
        assertEquals("Night Iron", restored.flexSavedPresets.first().name)
        assertEquals("Cyan", restored.flexSavedPresets.first().accent)
        assertEquals("Wireframe", restored.flexSavedPresets.first().anatomyStyle)

        // Apply built-in preset & sync look + anatomy to whole app
        restored.shareAnatomyBuild = "Female"
        restored.shareAnatomyStyle = "Wireframe"
        restored.applyFlexLookToApp()
        assertEquals("Wireframe", restored.flexAnatomyFinish)
        assertEquals("Female", restored.flexAnatomyBuild)

        restored.applyFlexPreset(BuiltInFlexPresets.first { it.id == "preset_built_sticker" })
        assertEquals("Transparent", restored.shareTemplate)
        assertEquals("Signal", restored.shareAccent)
        assertEquals("App", restored.shareAnatomyStyle)
        assertEquals("Standard", restored.shareAnatomyScale)
        restored.applyFlexLookToApp()
        assertEquals("Signal", restored.flexAccent)
        assertEquals("Grotesk", restored.flexTitleFont)

        // Delete custom preset
        restored.deleteFlexPreset(savedPreset.id)
        assertTrue(restored.flexSavedPresets.isEmpty())

        // Verify FlexAnatomyBuild gender resolution
        assertFalse(FlexAnatomyBuild.Male.resolveFemale(true))
        assertTrue(FlexAnatomyBuild.Female.resolveFemale(false))
        assertTrue(FlexAnatomyBuild.Auto.resolveFemale(true))
        assertFalse(FlexAnatomyBuild.Auto.resolveFemale(false))
    }

    @Test fun prepareFlexShareAvoidsCameraTrapAndFormatsDateCleanly() {
        val s = PrototypeState(demo = false)
        s.shareTemplate = "Photo"
        s.shareCustomHeadline = "Stale title"
        s.prepareFlexShare("Workout", "w1")
        assertEquals("Editorial", s.shareTemplate)
        assertEquals("", s.shareCustomHeadline)
        assertTrue(s.shareTemplateEnabled)

        s.prepareFlexShare("Rank")
        assertEquals("Black + red", s.shareTemplate)

        s.prepareFlexShare("Character")
        assertEquals("Character", s.shareTemplate)
        assertTrue(s.shareCharacter)

        val dateText = formatShareDateUpper(1_778_025_600_000L) // 2026-05-06 UTC -> MAY ... 2026
        assertTrue(dateText.endsWith("2026") && dateText.startsWith("MAY "))
    }

    @Test fun mirrorFlexPresetAndPermissionsPromptStatePersistAcrossRestart() {
        val s = PrototypeState(demo = false)
        val mirror = BuiltInFlexPresets.first { it.id == "preset_mirror_flex" }
        assertEquals("Side", mirror.layout)
        assertEquals("Photo", mirror.template)
        s.applyFlexPreset(mirror)
        assertEquals("Side", s.shareLayout)
        assertTrue(s.shareShowDayCount)
        assertFalse(s.permissionsPrompted)
        s.permissionsPrompted = true

        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(s.savedText()))
        assertEquals("Side", restored.shareLayout)
        assertTrue(restored.permissionsPrompted)

        val expectedPermissions = setOf(
            AppPermission.Camera,
            AppPermission.Gallery,
            AppPermission.Location,
            AppPermission.ActivitySteps,
            AppPermission.Notifications
        )
        assertEquals(expectedPermissions, AppPermission.entries.toSet())
        assertEquals("Managed by system", permissionSummaryLabel(NoOpAppPermissionController))
        val partial = object : AppPermissionController {
            override val supported = true
            override val granted = mapOf(AppPermission.Camera to true, AppPermission.Gallery to true)
            override fun request(permission: AppPermission) = Unit
            override fun requestAll() = Unit
            override fun openAppSettings() = Unit
            override fun refresh() = Unit
        }
        assertEquals(2, partial.grantedCount)
        assertEquals(3, partial.missingCount)
        assertFalse(partial.allGranted)
        assertTrue(permissionSummaryLabel(partial).startsWith("2 / 5"))
    }

    @Test fun quickSplitDaysRestDayAndStravaPresetsWorkWithRealSessions() {
        val s = PrototypeState(demo = false)
        val now = epochMillis()
        s.savedWorkouts.add(
            SavedWorkout(
                title = "Pull Day",
                duration = 2400,
                notes = "",
                sets = mapOf(
                    "Lat pulldown" to listOf(SetRow("50", "10", true)),
                    "Dumbbell curl" to listOf(SetRow("12", "12", true))
                ),
                id = "pull-1",
                timestamp = now - 3600_000L,
                volumeKg = 788.0,
                rewardXp = 25
            )
        )
        s.applyFlexQuickDay(FlexQuickDayOptions.first { it.id == "pull" })
        assertEquals("Workout", s.shareSource)
        assertEquals("pull-1", s.shareSessionId)
        assertEquals("pull", s.activeFlexQuickDayId())

        // Split without a logged session still sets clean headline & anatomical muscle focus
        s.applyFlexQuickDay(FlexQuickDayOptions.first { it.id == "legs" })
        assertEquals("Leg Day", s.shareCustomHeadline)
        assertTrue(s.shareAnatomyCustomMuscles)
        assertTrue(FlexMuscleRegion.Quadriceps in s.shareCustomPrimaryMuscles)
        assertEquals("legs", s.activeFlexQuickDayId())

        // Rest Day always produces valid real weekly recovery telemetry
        s.applyFlexQuickDay(FlexQuickDayOptions.first { it.id == "rest" })
        assertEquals("Rest Day", s.shareSource)
        assertEquals("rest", s.activeFlexQuickDayId())
        val restContent = s.shareContent()
        assertTrue(restContent.hasData)
        assertEquals("Rest Day", restContent.title)
        assertTrue(restContent.metrics.any { it.label == "Week" && it.value.startsWith("1/") })
        assertTrue(restContent.metrics.any { it.label == "Status" && it.value == "Recovery" })

        // Verify new Instagram / Strava built-in presets apply cleanly
        val strava = BuiltInFlexPresets.first { it.id == "preset_strava_route" }
        s.applyFlexPreset(strava)
        assertEquals("Transparent", s.shareTemplate)
        assertEquals("Strava", s.shareLayout)

        val igStory = BuiltInFlexPresets.first { it.id == "preset_ig_story" }
        s.applyFlexPreset(igStory)
        assertEquals("Photo", s.shareTemplate)
        assertEquals("Dual", s.shareBodyMapSide)

        val restPreset = BuiltInFlexPresets.first { it.id == "preset_rest_day" }
        s.applyFlexPreset(restPreset)
        assertEquals("Minimal", s.shareTemplate)
        assertEquals("Emerald", s.shareAccent)
    }

    @Test fun todayFlexAutoDetectsScheduleRestDayActiveSessionAndMirrorPosePrefs() {
        val today = localDay()
        val todayWd = weekday(today)

        // 1. Scheduled Rest Day auto-detected when no workouts logged today
        val sRest = PrototypeState(demo = false)
        sRest.restDays.add(todayWd)
        val restMatch = sRest.applyFlexTodayAuto(today)
        assertTrue(restMatch.isRestDay)
        assertEquals("Rest Day", sRest.shareSource)
        assertTrue(sRest.shareContent().hasData)

        // 2. Scheduled Pull Day auto-detected with real routine muscles & exportable hasData=true (never 0/9!)
        val sPlan = PrototypeState(demo = false)
        sPlan.putPlan(PlannedSession(id = "p-today", day = today, kind = PlanKind.Workout, title = "Pull Day"))
        val planMatch = sPlan.applyFlexTodayAuto(today)
        assertEquals("Pull Day", planMatch.label)
        assertTrue(planMatch.isScheduled)
        assertTrue(FlexMuscleRegion.Back in sPlan.shareCustomPrimaryMuscles)
        val planContent = sPlan.shareContent()
        assertTrue(planContent.hasData)
        assertEquals("Pull Day", planContent.title)
        assertTrue(planContent.metrics.none { it.value == "0/9" })
        assertTrue(planContent.metrics.any { it.label == "Status" && it.value == "Today's Plan" })

        // 3. Completed workout today takes priority over schedule
        sPlan.savedWorkouts.add(
            SavedWorkout(
                title = "Push Day",
                duration = 2100,
                notes = "",
                sets = mapOf("Barbell bench press" to listOf(SetRow("60", "8", true))),
                id = "done-today",
                timestamp = epochMillis(),
                volumeKg = 480.0,
                rewardXp = 20
            )
        )
        val doneMatch = sPlan.applyFlexTodayAuto(today)
        assertEquals("Workout", doneMatch.source)
        assertEquals("done-today", doneMatch.sessionId)
        assertEquals("LOGGED TODAY", doneMatch.badge)

        // 4. Mirror pose overlay anchor & horizontal flip persist across restart
        sPlan.shareOverlayAnchor = "Bottom"
        sPlan.sharePhotoFlipped = true
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(sPlan.savedText()))
        assertEquals("Bottom", restored.shareOverlayAnchor)
        assertTrue(restored.sharePhotoFlipped)
    }
}
