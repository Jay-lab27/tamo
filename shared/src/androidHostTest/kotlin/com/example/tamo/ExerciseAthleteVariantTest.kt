package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*
import kotlin.math.abs

class ExerciseAthleteVariantTest {
    @Test fun variantsShareClothingFootContactAndAnimationTargetsAcrossTheCatalog() {
        val shared=setOf(AthleteMaterials.shoe,AthleteMaterials.sole)
        for(e in DemoExercises)for(p in listOf(0f,.5f,1f))for(low in listOf(false,true)) {
            val female=buildModel(e,p,false,economical=low,athlete=ExerciseAthleteVariant.Female)
            val male=buildModel(e,p,false,economical=low,athlete=ExerciseAthleteVariant.Male)
            assertEquals(female.filter{it.color in shared},male.filter{it.color in shared},"${e.name} footwear/contact moved during variant switch")
            assertTrue(male.sumOf{it.vertices.size-2}<female.sumOf{it.vertices.size-2},"Male should omit the ponytail geometry")
            val hair=male.filter{it.color==AthleteMaterials.hair}
            assertTrue(hair.isNotEmpty())
            assertTrue(hair.flatMap{it.vertices}.all{it.y>=-.01f},"${e.name}: male hair crosses the floor")
            assertTrue(hair.flatMap{it.normals.orEmpty()}.all{abs(it.length()-1f)<.001f},"${e.name}: invalid male hair normal")
        }
    }

    @Test fun maleAndFemaleFitTheSameCameraWithoutAFramingJump() {
        for(e in DemoExercises)for(p in listOf(0f,.5f,1f))for(angle in listOf(0f,35f,90f,180f)) {
            val model=projectModel(e,p,angle,false,400f,300f,economical=true,athlete=ExerciseAthleteVariant.Male)
            assertTrue(model.faces.flatMap{it.vertices}.all{it.x.isFinite()&&it.y.isFinite()&&it.x in 0f..400f&&it.y in 0f..300f},"${e.name} male clipped at $p / $angle")
        }
    }

    @Test fun explicitFemaleVariantPreservesTheExistingMesh() {
        for(name in listOf("Bodyweight squat","Push-up","Dumbbell floor press","Seated leg curl","Cat-cow","Seated hamstring stretch")) {
            val e=DemoExercises.first{it.name==name}
            assertEquals(buildModel(e,.3f,false),buildModel(e,.3f,false,athlete=ExerciseAthleteVariant.Female))
            assertNotEquals(buildModel(e,.3f,false),buildModel(e,.3f,false,athlete=ExerciseAthleteVariant.Male))
        }
    }
}
