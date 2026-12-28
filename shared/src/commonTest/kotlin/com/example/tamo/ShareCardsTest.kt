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
}
