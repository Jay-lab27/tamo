package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class TrainingVariationTest {
    @Test fun variationsHaveDistinctIdsGuidesAndEquipment() {
        assertEquals(250, TrainingVariationCatalog.all.size)
        assertEquals(50, TrainingVariationCatalog.all.map { it.base }.distinct().size)
        assertEquals(DemoExercises.size, DemoExercises.map { it.name }.distinct().size)
        val specs = DemoExercises.map { assertNotNull(it.animationSpec(), it.name) }
        assertEquals(specs.size, specs.map { it.id }.distinct().size)
        for (v in TrainingVariationCatalog.all) {
            val e = DemoExercises.first { it.name == v.name }
            val base = DemoExercises.first { it.name == v.base }
            assertEquals(base.requiredGymEquipment(), e.requiredGymEquipment(), e.name)
            assertEquals(muscleTargetsFor(base.name), muscleTargetsFor(e.name), e.name)
            assertNotNull(guideFor(e.name), e.name)
            assertNull(MovementAnalysis.pattern(e), "Unvalidated partial and tempo rules must not score")
            for (p in listOf(0f,.25f,.5f,.75f,1f))
                assertEquals(anatomicalFront(base,p), anatomicalFront(e,p), "${e.name} anatomical facing")
        }
    }

    @Test fun variationsUseTheirDeclaredRangesAndCloseTheLoop() {
        for (v in TrainingVariationCatalog.all) {
            val values = (0..100).map { v.position(it/100f) }
            assertTrue(values.all { it in 0f..1f }, v.name)
            assertEquals(values.first(), values.last(), .0001f, v.name)
            when (v.style) {
                TrainingVariationCatalog.Style.Lengthened,
                TrainingVariationCatalog.Style.Shortened -> {
                    assertTrue(values.max()-values.min() <= .5001f, v.name)
                    assertTrue(values.max()-values.min() >= .4999f, v.name)
                }
                else -> assertTrue(values.max()-values.min() >= .9999f, v.name)
            }
        }
    }
}
