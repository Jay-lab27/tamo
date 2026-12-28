package com.example.tamo

import com.example.tamo.ui.*
import kotlin.math.*
import kotlin.test.*

class ExerciseAthleteTest {
    @Test fun bentArmAndLegSkinRemainClosedConnectedSurfaces() {
        for(leg in listOf(false,true))for(degrees in listOf(0,45,90,150))for(low in listOf(false,true)) {
            val length=if(leg).45f else .30f;val angle=degrees*PI.toFloat()/180
            val a=V3(0f,0f,0f);val joint=Y*length
            val end=joint+V3(0f,cos(angle)*length,sin(angle)*length)
            val builder=MeshBuilder(economical=low)
            builder.athleteLoft(roundedLimbRings(a,joint,end,Z,leg,low),material={_,_->AthleteMaterials.skin},capStart=true,capEnd=true)
            val edges=mutableMapOf<Set<V3>,Int>()
            for(face in builder.faces) {
                face.vertices.indices.forEach{i->val edge=setOf(face.vertices[i],face.vertices[(i+1)%face.vertices.size]);edges[edge]=(edges[edge]?:0)+1}
                assertTrue(face.normals!!.all{abs(it.length()-1)<.001f},"Invalid skin normal at $degrees degrees")
            }
            assertTrue(edges.values.all{it==2},"Open or duplicate skin seam at $degrees degrees, leg=$leg, low=$low")
        }
    }

    @Test fun attachedHairClearsTheFloorAndSupineBenchSupport() {
        for(e in DemoExercises)for(position in listOf(0f,.25f,.5f,.75f,1f)) {
            val pose=poseFor(e,position)
            val hair=buildModel(e,position,false).filter{it.color==AthleteMaterials.hair}.flatMap{it.vertices}
            assertTrue(hair.isNotEmpty(),"${e.name} has no reference hair")
            assertTrue(hair.all{it.y>=-.01f},"${e.name} hair penetrates the floor at $position: ${hair.minOf{it.y}}")
            val headFront=anatomicalFront(e,position)
            if(headFront.y>.9f&&e.animationSpec()!!.movement==Movement.Bench)
                assertTrue(hair.all{(it-pose.head).dot(headFront)>=-.141f||abs((it-pose.head).dot(pose.right))>.23f},"${e.name} hair penetrates its inclined bench plane")
        }
    }

    @Test fun standingShoesKeepTheirWhiteSolesOnTheExistingContactPlane() {
        val e=DemoExercises.first{it.name=="Bodyweight squat"}
        for(p in listOf(0f,.5f,1f))for(low in listOf(false,true)) {
            val soles=buildModel(e,p,false,economical=low).filter{it.color==AthleteMaterials.sole}.flatMap{it.vertices}
            assertTrue(soles.isNotEmpty())
            assertTrue(abs(soles.minOf{it.y})<.0001f,"Standing soles must meet the floor without moving the rig")
        }
    }

    @Test fun supportingPalmsAndForearmsMeetTheirSurfacesWithoutMovingWristTargets() {
        for(name in listOf("Push-up","Pike push-up","Bird dog","Cat-cow","Incline push-up","Wall push-up","Standing calf stretch")) {
            val e=DemoExercises.first{it.name==name}
            for(p in listOf(0f,.5f,1f)) {
                val pose=poseFor(e,p)
                for(i in 0..1) {
                    val palm=athletePalmCenter(e,pose,i)
                    if(pose.hands[i].y<.09f)assertTrue(abs(palm.y-.024f)<.0001f,"$name palm should rest on floor")
                    if(name=="Incline push-up")assertTrue(abs(palm.y-.404f)<.0001f)
                    if(name=="Wall push-up")assertTrue(abs(palm.z-.481f)<.0001f)
                    if(name=="Standing calf stretch")assertTrue(abs(palm.z-.661f)<.0001f)
                }
            }
        }
        val plank=poseFor(DemoExercises.first{it.name=="Plank"},0f)
        assertTrue(plank.elbows.all{abs(it.y-.06f)<.0001f},"The shaped forearm should meet the floor")
    }

    @Test fun ponytailGroomingBlendsWithoutPoppingAsTheHeadTilts() {
        for(name in listOf("Bodyweight squat","Romanian deadlift","Cat-cow","Crunch")) {
            val e=DemoExercises.first{it.name==name};var previous:List<V3>?=null
            for(i in 0..120) {
                val hair=buildModel(e,i/120f,false).filter{it.color==AthleteMaterials.hair}.flatMap{it.vertices}
                previous?.let{old->
                    assertEquals(old.size,hair.size)
                    assertTrue(old.indices.all{(old[it]-hair[it]).length()<.04f},"$name ponytail popped between sampled poses")
                }
                previous=hair
            }
        }
    }

    @Test fun seatedPonytailStaysInFrontOfTheBackrestOrOutsideItsWidth() {
        for(e in DemoExercises.filter(::athleteHasBackrest))for(p in listOf(0f,.5f,1f))for(low in listOf(false,true)) {
            val pose=poseFor(e,p);val front=anatomicalFront(e,p)
            val hair=buildModel(e,p,false,economical=low).filter{it.color==AthleteMaterials.hair}.flatMap{it.vertices}
            assertTrue(hair.all{(it-pose.head).dot(front)>=-.141f || abs((it-pose.head).dot(pose.right))>.23f},"${e.name} hair crosses its backed-seat clearance envelope")
        }
    }

    @Test fun floorStretchAndFloorPressRestOnTheirVisibleSupportSurfaces() {
        for(name in listOf("Seated hamstring stretch","Dumbbell floor press"))for(low in listOf(false,true)) {
            val e=DemoExercises.first{it.name==name}
            for(p in listOf(0f,.5f,1f)) {
                val model=buildModel(e,p,false,economical=low)
                val clothing=model.filter{it.color==AthleteMaterials.shorts||it.color==AthleteMaterials.shirt}.flatMap{it.vertices}
                val minimum=clothing.minOf{it.y}
                println("Floor contact: $name p=$p economical=$low minimumY=$minimum")
                assertTrue(minimum in -.001f.. .01f,"$name misses floor contact: minimumY=$minimum p=$p economical=$low")
                val soles=model.filter{it.color==AthleteMaterials.sole}.flatMap{it.vertices}
                assertTrue(abs(soles.minOf{it.y})<.0001f,"$name heel/sole must meet the floor")
                if(name=="Seated hamstring stretch")assertTrue(soles.maxOf{it.y}>.20f,"Hamstring stretch toes should point up")
                if(name=="Dumbbell floor press") {
                    assertTrue(soles.map{it.z}.average()<poseFor(e,p).feet.first().z-.01f,"Supine planted toes should point away from the hips")
                    assertTrue(abs(poseFor(e,p).head.y-.14f)<.0001f)
                    val hair=model.filter{it.color==AthleteMaterials.hair}.flatMap{it.vertices}
                    assertTrue(hair.minOf{it.y} in 0f.. .02f,"Floor press head must rest at floor height")
                }
            }
        }
    }
}
