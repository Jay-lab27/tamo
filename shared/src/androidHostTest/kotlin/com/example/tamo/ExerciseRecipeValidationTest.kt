package com.example.tamo

import com.example.tamo.ui.*
import java.io.File
import kotlin.math.*
import kotlin.test.*

/** Mechanical constraints are deliberately separate from professional form review. */
class ExerciseRecipeValidationTest {
    private fun exercise(name:String)=DemoExercises.first{it.name==name}
    private fun close(a:V3,b:V3,message:String,tolerance:Float=.0001f)=assertTrue((a-b).length()<tolerance,"$message: $a vs $b")
    private fun points(p:BodyPose)=listOf(p.hips,p.shoulders,p.head)+p.elbows+p.hands+p.knees+p.feet

    @Test fun everyCatalogEntryHasAnExplicitStableRecipeAndUnknownNamesNeverInheritOne() {
        val recipes=ExerciseAnimationRegistry.all
        assertEquals(DemoExercises.map{it.name}.toSet(),recipes.map{it.name}.toSet())
        assertEquals(recipes.size,recipes.map{it.id}.distinct().size)
        for(e in DemoExercises) {
            val spec=requireNotNull(e.animationSpec())
            assertEquals(guideFor(e.name)?.movement,spec.movement,e.name)
            assertEquals(e.name,ExerciseAnimationRegistry.exercise(spec.id)?.name)
            assertEquals(e.unilateral(),spec.sided,e.name)
            assertTrue(spec.cycleSeconds in 2f..12f,e.name)
        }
        assertNull(ExerciseAnimationRegistry.find("Unrecognized custom movement"))
        assertNull(guideFor("Unrecognized custom movement"))
        assertFailsWith<IllegalArgumentException>{poseFor(Exercise("Unrecognized custom movement","Core","Bodyweight"),0f)}
    }

    @Test fun everyPlaybackCycleIsFiniteRetargetedAndClosedOnBothSides() {
        val rows=mutableListOf("exercise\tside\tmaximum_bone_error\tlargest_120hz_joint_step_m\tseam_error_m\tfitness_review")
        for(e in DemoExercises)for(side in if(e.animationSpec()!!.alternating)ExerciseSide.entries else if(e.unilateral())listOf(ExerciseSide.Left,ExerciseSide.Right) else listOf(ExerciseSide.Left)) {
            val duration=e.animationSpec()!!.cycleSeconds
            val count=ceil(duration*120).toInt()
            var previous:BodyPose?=null;var first:BodyPose?=null;var error=0f;var step=0f
            for(i in 0..count) {
                val sample=exerciseSample(e,i.toFloat()/count,side)
                val raw=poseFor(e,sample.position,sample.cyclePhase)
                val p=if(sample.mirrored)raw.reflected() else raw
                assertTrue(points(p).all{it.x.isFinite()&&it.y.isFinite()&&it.z.isFinite()},e.name)
                error=max(error,abs((p.shoulders-p.hips).length()-.51f))
                for(limb in 0..1) {
                    error=max(error,abs((p.elbows[limb]-p.shoulder(limb)).length()-.30f))
                    error=max(error,abs((p.hands[limb]-p.elbows[limb]).length()-.29f))
                    error=max(error,abs((p.knees[limb]-p.hips-p.right*(if(limb==0)-.15f else .15f)).length()-.45f))
                    error=max(error,abs((p.feet[limb]-p.knees[limb]).length()-.45f))
                }
                previous?.let{old->step=max(step,points(old).zip(points(p)).maxOf{(a,b)->(a-b).length()})}
                if(first==null)first=p
                previous=p
            }
            val seam=points(first!!).zip(points(previous!!)).maxOf{(a,b)->(a-b).length()}
            assertTrue(error<.0001f,"${e.name} $side length error $error")
            assertTrue(seam<.0001f,"${e.name} $side loop seam $seam")
            // A generous 9.6 m/s bound detects discontinuities; it is not a form certification.
            assertTrue(step<.08f,"${e.name} $side snaps by $step m at 120Hz")
            rows+="${e.name}\t$side\t$error\t$step\t$seam\tProfessional validation pending"
        }
        File("build/reports/exercise-catalog/playback-constraints.tsv").apply{parentFile!!.mkdirs();writeText(rows.joinToString("\n"))}
    }

    @Test fun supportContactsAndEquipmentConstraintsHoldAcrossTheirFullRange() {
        for(i in 0..128) {
            val p=i/128f
            for(name in listOf("Reverse lunge","Dumbbell reverse lunge")) {
                val pose=poseFor(exercise(name),p)
                close(pose.feet[0],V3(-.15f,.07f,.04f),"$name front stance")
                close(pose.feet[1],lungeFootRig(p).ankle,"$name rear toe rig")
                assertTrue(pose.knees.minOf{it.y}>.04f,"$name knee through ground")
            }
            val step=poseFor(exercise("Dumbbell step-up"),p)
            close(step.feet[0],V3(-.16f,.37f,.32f),"Step-up support")
            if(step.feet[1].z>=-.01f)assertTrue(step.feet[1].y>=.37f-.0001f,"Trailing shoe strikes the step riser")
            for(name in listOf("Ankle rocks","Scapular push-up")) {
                val a=poseFor(exercise(name),0f);val b=poseFor(exercise(name),p)
                for(side in 0..1)close(a.feet[side],b.feet[side],"$name fixed ankle")
            }
            for(name in listOf("Farmer's carry","March in place")) {
                val pose=poseFor(exercise(name),p)
                pose.feet.filter{it.y<.07001f}.forEach{close(it,V3(it.x,.07f,.04f),"$name planted foot")}
            }
            for(name in listOf("Dumbbell curl","Hammer curl","Barbell curl","EZ-bar curl","Reverse barbell curl","Cable curl","Resistance band curl","Incline dumbbell curl","EZ-bar preacher curl")) {
                val a=poseFor(exercise(name),0f);val b=poseFor(exercise(name),p)
                for(side in 0..1)close(a.elbows[side],b.elbows[side],"$name stable elbow")
            }
            val smith=poseFor(exercise("Smith machine bench press"),p)
            close(V3(0f,0f,smith.hands[0].z),V3(0f,0f,poseFor(exercise("Smith machine bench press"),0f).hands[0].z),"Smith fixed vertical rail")
        }
        for(e in DemoExercises.filter{it.animationSpec()?.movement==Movement.Bench}) {
            val bottom=poseFor(e,1f)
            for(side in 0..1)close(bottom.hands[side]-bottom.elbows[side],Y*.29f,"${e.name} bottom wrist over elbow")
        }
        val floor=poseFor(exercise("Dumbbell floor press"),1f)
        floor.elbows.forEach{assertTrue(abs(it.y-.055f)<.0001f,"Floor press elbow must meet floor")}
        val stretch=poseFor(exercise("Standing calf stretch"),0f)
        assertTrue((stretch.feet[1]-stretch.hips-X*.15f).length()>.895f,"Calf stretch rear knee should be nearly extended")
        val negative=exercise("Negative pull-up")
        for(i in 0..64) {
            val phase=.82f+.139f*i/64
            val sample=exerciseSample(negative,phase)
            val pose=poseFor(negative,sample.position,sample.cyclePhase)
            close(pose.feet[1],V3(.52f,.55f,-.15f),"Negative pull-up step-supported reset")
            for(side in 0..1)close(pose.hands[side],V3(if(side==0)-.37f else .37f,2.02f,.04f),"Negative fixed bar")
        }
    }

    @Test fun sampledMeshesIncludeMirroredAndResetExtremesInsideEveryCameraEnvelope() {
        for(e in DemoExercises)for(angle in listOf(0f,35f,90f,180f,e.animationSpec()!!.cameraDegrees).distinct()) {
            for(i in 0..16) {
                val sample=exerciseSample(e,i/16f)
                for(mirror in if(e.unilateral())listOf(false,true) else listOf(false)) {
                    val model=projectModel(e,sample.position,angle,true,500f,360f,mirrored=mirror,cyclePhase=sample.cyclePhase)
                    for(face in model.faces)for(v in face.vertices)assertTrue(v.x in 0f..500f&&v.y in 0f..360f,"${e.name} clipped at $angle / $i / $mirror: $v")
                }
            }
        }
    }

    @Test fun addedMovementsKeepTheirSupportsAndShadingDataValid() {
        for(i in 0..64) {
            val p=i/64f
            val cat=poseFor(exercise("Cat-cow"),p)
            val start=poseFor(exercise("Cat-cow"),0f)
            for(side in 0..1) {
                close(start.hands[side],cat.hands[side],"Cat-cow palm contact")
                close(start.knees[side],cat.knees[side],"Cat-cow knee contact")
            }
            for(name in listOf("Standing leg swing","Alternating knee hug")) {
                close(poseFor(exercise(name),p).feet[1],V3(.15f,.07f,.04f),"$name standing foot")
            }
            val lateral=poseFor(exercise("Lateral lunge"),p)
            close(lateral.feet[0],V3(-.62f,.07f,.04f),"Lateral lunge stance")
            close(lateral.feet[1],V3(.62f,.07f,.04f),"Lateral lunge stance")
            val calf=poseFor(exercise("Single-leg calf raise"),p)
            close(calf.feet[0],calfFootRig(false,p,-1f).ankle,"Single-leg calf toe rig")
        }
        for(e in DemoExercises)for(p in listOf(0f,.5f,1f)) {
            for(face in buildModel(e,p,false))face.normals?.let{normals->
                assertEquals(face.vertices.size,normals.size,e.name)
                assertTrue(normals.all{it.x.isFinite()&&it.y.isFinite()&&it.z.isFinite()&&abs(it.length()-1)<.001f},"${e.name} invalid smooth normal")
            }
        }
        val state=PrototypeState(false)
        val custom=Exercise("My saved movement","Core","Bodyweight",custom=true)
        state.exercises.add(custom)
        val restored=PrototypeState(false)
        assertTrue(restored.restoreText(state.savedText()))
        assertTrue(restored.exercises.contains(custom))
        assertTrue(restored.exercises.containsAll(DemoExercises))
    }

    @Test fun economicalMeshesPreserveTargetsAndFramingWithLessGeometry() {
        for(e in DemoExercises) {
            val targets=muscleTargetsFor(e.name)!!
            for(p in listOf(0f,.5f,1f)) {
                val lower=buildModel(e,p,true,economical=true)
                val normal=buildModel(e,p,true)
                assertTrue(lower.sumOf{it.vertices.size-2}<normal.sumOf{it.vertices.size-2},"${e.name} economical geometry did not shrink")
                for(muscle in targets.primary+targets.supporting)assertTrue(lower.any{it.muscle==muscle},"${e.name} economical tier lost ${muscle.label}")
            }
            for(angle in listOf(0f,35f,90f,180f))for(i in 0..8) {
                val sample=exerciseSample(e,i/8f)
                val model=projectModel(e,sample.position,angle,true,500f,360f,mirrored=sample.mirrored,cyclePhase=sample.cyclePhase,economical=true)
                assertTrue(model.faces.all{it.vertices.all{v->v.x in 0f..500f&&v.y in 0f..360f}},"${e.name} economical tier clipped at $angle")
            }
        }
    }

    @Test fun legacyCustomExerciseWhoseNameJoinsTheCatalogKeepsItsOwnData() {
        val saved=Exercise("Cat-cow","Core","Dumbbells","Intermediate","9","7",custom=true)
        var state=PrototypeState(false)
        state.exercises.removeAll{it.name==saved.name};state.exercises.add(saved)
        repeat(3) {
            // The custom record still uses the existing name/muscle/equipment/difficulty/reps/load fields.
            val restored=PrototypeState(false)
            assertTrue(restored.restoreText(state.savedText()))
            val entry=restored.exercises.single{it.name==saved.name}
            assertEquals(saved,entry)
            assertEquals(SetTracking.LoadAndReps,entry.tracking())
            assertEquals(ExercisePurpose.Strength,entry.purpose())
            assertEquals(setOf("Dumbbells"),entry.requiredGymEquipment())
            assertNull(entry.animationSpec(),"A custom movement must not inherit a newly registered demo")
            state=restored
        }
        assertNotNull(ExerciseAnimationRegistry.exercise("exercise.cat_cow"),"The built-in guide retains its stable identity")
    }
}
