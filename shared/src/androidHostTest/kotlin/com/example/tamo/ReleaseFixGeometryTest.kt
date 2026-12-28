package com.example.tamo

import com.example.tamo.ui.*
import java.io.File
import kotlin.math.*
import kotlin.test.*

class ReleaseFixGeometryTest {
    private fun exercise(name:String) = DemoExercises.first { it.name==name }
    private fun model(variant:ExerciseAthleteVariant,economical:Boolean) = when(variant) {
        ExerciseAthleteVariant.Female -> if(economical) BakedBlenderAthleteStore.femaleEcon else BakedBlenderAthleteStore.female
        ExerciseAthleteVariant.Male -> if(economical) BakedBlenderAthleteStore.maleEcon else BakedBlenderAthleteStore.male
    }

    @Test fun barbellCurlKeepsTheShaftAheadOfTheBodyWithBothHandsOnIt() {
        val exercise = exercise("Barbell curl")
        for (variant in ExerciseAthleteVariant.entries) for (economical in listOf(false, true)) {
            val athlete = model(variant, economical)
            for (step in 0..64) {
                val phase = exerciseSample(exercise, step / 64f)
                val grips = poseFor(exercise, phase.position).hands
                val bar = (grips[0] + grips[1]) * .5f
                assertTrue(grips.all { abs(it.y - bar.y) < .001f && abs(it.z - bar.z) < .001f })
                val faces = buildModel(exercise, phase.position, false, economical = economical, athlete = variant)
                val body = faces.take(athlete.tv0.size)
                val inFrontOfBody = body.asSequence().flatMap { it.vertices.asSequence() }
                    .filter { abs(it.x) < .22f && abs(it.y - bar.y) < .027f }
                    .all { it.z < bar.z - .018f }
                assertTrue(inFrontOfBody, "$variant economy=$economical, frame $step: shaft contacts the torso or thighs")
                for (grip in grips) {
                    val distance = body.minOf { face -> face.vertices.minOf { (it - grip).length() } }
                    assertTrue(distance < .032f, "$variant economy=$economical, frame $step: hand is $distance m from grip")
                }
            }
        }
    }

    @Test fun reportShoulderAndContactMeasurementsAcrossFourMeshes() {
        val report=mutableListOf("athlete\ttier\texercise\tlowest_skin_y_m\tshoulder_max_triangle_ratio\tbaseline_triangle_same_phase_ratio")
        val names=listOf("Dumbbell shoulder press","Dumbbell overhead triceps extension","Seated dumbbell shoulder press","Barbell overhead press","Close-grip lat pulldown",
            "Jumping jack","Burpee","Fire hydrant","Donkey kick","Dumbbell walking lunge","Kettlebell swing","Ab wheel rollout","Seated machine shoulder press",
            "Resistance band row","Resistance band pulldown","Band-assisted pull-up","Push-up","Incline push-up","Wall slides","Cat-cow","Incline dumbbell press","One-arm dumbbell row")
        for(variant in listOf(ExerciseAthleteVariant.Female,ExerciseAthleteVariant.Male)) for(economical in listOf(false,true)) {
            val model=model(variant,economical)
            val shoulderFaces=model.tv0.indices.filter { index ->
                val vertices=listOf(model.tv0[index],model.tv1[index],model.tv2[index])
                model.tPart[index].toInt() in BlenderPart.SKIN..BlenderPart.TOP_PANEL && vertices.all {
                    abs(model.vx[it]) in .12f.. .32f && model.vy[it] in 1.19f..1.51f
                }
            }
            fun ratio(face:Face,index:Int):Float {
                val ids=listOf(model.tv0[index],model.tv1[index],model.tv2[index])
                fun rest(i:Int)=V3(model.vx[i],model.vy[i],model.vz[i])
                val baseline=(0..2).maxOf { (rest(ids[it])-rest(ids[(it+1)%3])).length() }
                if(baseline<.004f)return 1f
                return (0..2).maxOf { (face.vertices[it]-face.vertices[(it+1)%3]).length() } / baseline
            }
            for(name in names) {
                val exercise=exercise(name)
                var low=Float.POSITIVE_INFINITY
                var stretch=1f
                for(step in 0..64) {
                    val sample=exerciseSample(exercise,step/64f)
                    val faces=buildModel(exercise,sample.position,false,mirrored=sample.mirrored,cyclePhase=sample.cyclePhase,economical=economical,athlete=variant)
                    for(index in model.tv0.indices) {
                        for(point in faces[index].vertices) low=min(low,point.y)
                    }
                    for(index in shoulderFaces) stretch=max(stretch,ratio(faces[index],index))
                }
                var exact="—"
                if(!economical && name in names.take(2)) {
                    val triangle=if(variant==ExerciseAthleteVariant.Female)2502 else 596
                    val position=if(name==names[0])1f else .25f
                    val fixed=ratio(buildModel(exercise,position,false,athlete=variant)[triangle],triangle)
                    exact=fixed.toString()
                    assertTrue(fixed<5f,"$variant $name seam still stretches $fixed times")
                }
                if (name == names.first()) {
                    val raised = buildModel(exercise,1f,false,economical=economical,athlete=variant)
                    for (index in model.tv0.indices) {
                        val ids = listOf(model.tv0[index],model.tv1[index],model.tv2[index])
                        for ((corner,id) in ids.withIndex()) {
                            if (model.vy[id] in 1.13f..1.22f && abs(model.vx[id]) < .17f) {
                                assertTrue(abs(raised[index].vertices[corner].x-model.vx[id]) < .02f,
                                    "$variant overhead press pulls the lower shirt sideways")
                            }
                        }
                    }
                }
                report += "$variant\t${if(economical)"economy" else "standard"}\t$name\t$low\t$stretch\t$exact"
            }
        }
        File("build/reports/release-fix-motion.tsv").apply { parentFile?.mkdirs();writeText(report.joinToString("\n")) }
    }

    @Test fun correctedMotionKeepsHandsPlantedAndEquipmentRigid() {
        val jack=exercise("Jumping jack")
        for(index in 54..57) {
            val start=exerciseSample(jack,index/64f)
            val finish=exerciseSample(jack,(index+1)/64f)
            for(side in 0..1) {
                val a=handBasis(jack,poseFor(jack,start.position),side,start.position)
                val b=handBasis(jack,poseFor(jack,finish.position),side,finish.position)
                assertTrue(a.palm.dot(b.palm)>.95f)
            }
        }
        for(index in 0..64) {
            val p=index/64f
            val press=poseFor(exercise("Seated machine shoulder press"),p)
            for(i in 0..1) {
                val side=if(i==0)-1f else 1f
                val lever=machineShoulderLever(side,p)
                assertTrue(abs((lever-machineShoulderPivot(side)).length()-.46f)<.001f)
                assertTrue((press.hands[i]+X*(side*.08f)-lever).length()<.003f)
            }
            val wheel=poseFor(exercise("Ab wheel rollout"),p)
            assertTrue(wheel.hands.all{abs(it.y-.125f)<.003f},"Wheel axle above floor at $p")
        }
        val walking=exercise("Dumbbell walking lunge")
        val positions = listOf(.07f,.22f,.37f).map { phase ->
            val sample=exerciseSample(walking,phase)
            poseFor(walking,sample.position).feet[1].z+phase*2f*WalkingLungeStride
        }
        assertTrue(positions.all { abs(it - positions.first()) < .001f },"Stance foot slides in world space")
        val swing=poseFor(exercise("Kettlebell swing"),0f)
        assertTrue(swing.hands.all{it.z < swing.feet.first().z},"Backswing stays in front of feet")
    }

    @Test fun cableFlyKeepsItsStanceAndBringsTheHandlesTogether() {
        val fly = exercise("Cable chest fly")
        val open = poseFor(fly,0f)
        val closed = poseFor(fly,1f)
        assertTrue(abs(open.feet[0].z - open.feet[1].z) > .30f)
        assertTrue((open.hands[0] - open.hands[1]).length() > 1.5f)
        assertTrue((closed.hands[0] - closed.hands[1]).length() < .15f)
        for (step in 0..64) {
            val pose = poseFor(fly,step/64f)
            assertEquals(open.feet,pose.feet)
            for (side in 0..1) {
                assertTrue(abs((pose.hands[side] - pose.shoulder(side)).length() - .58f) < .003f,
                    "Carry the same soft elbow bend throughout the fly")
            }
        }
    }

    @Test fun forwardLungeStepsBeforeLoweringBetweenPlantedFeet() {
        val lunge = exercise("Forward lunge")
        val start = poseFor(lunge,0f)
        val stepping = poseFor(lunge,.22f)
        val landed = poseFor(lunge,.42f)
        val bottom = poseFor(lunge,1f)
        assertTrue(stepping.feet[0].y - start.feet[0].y > .08f)
        assertTrue(landed.feet[0].z - start.feet[0].z > .60f)
        assertEquals(landed.feet[0],bottom.feet[0])
        assertEquals(start.feet[1],bottom.feet[1])
        assertTrue(bottom.hips.y < landed.hips.y - .20f)
        assertTrue(bottom.footPitch!![1] > .60f)
    }
}
