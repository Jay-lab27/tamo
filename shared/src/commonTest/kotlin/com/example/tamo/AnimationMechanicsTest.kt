package com.example.tamo

import com.example.tamo.ui.*
import kotlin.math.*
import kotlin.test.*

class AnimationMechanicsTest {
    @Test fun shrugShoulderLiftUsesARoundedSymmetricSocketField() {
        val center=shrugShoulderLiftWeight(.105f,1.4f,1.425f)
        val near=shrugShoulderLiftWeight(.24f,1.4f,1.425f)
        val edge=shrugShoulderLiftWeight(.36f,1.4f,1.425f)
        assertTrue(center>.99f,"Shoulder socket should receive full lift")
        assertTrue(near>0f&&near<center,"Trapezius lift should taper across the shoulder cap")
        assertTrue(edge<near,"Lift should fade smoothly before the upper arm")
        assertEquals(near,shrugShoulderLiftWeight(-.24f,1.4f,1.425f),.0001f)
    }

    private fun exercise(name:String)=DemoExercises.first{it.name==name}
    private fun close(expected:Float,actual:Float,label:String)=assertTrue(abs(expected-actual)<.002f,"$label: expected $expected, got $actual")
    @Test fun allCatalogAnimationsUseOneConstantLengthSkeleton() {
        DemoExercises.forEach{e->(0..64).forEach{frame->
            val p=poseFor(e,frame/64f)
            close(.51f,(p.shoulders-p.hips).length(),"${e.name} torso at $frame")
            for(i in 0..1){
                close(.30f,(p.elbows[i]-p.shoulder(i)).length(),"${e.name} upper arm $i at $frame")
                close(.29f,(p.hands[i]-p.elbows[i]).length(),"${e.name} forearm $i at $frame")
                close(.45f,(p.knees[i]-p.hips-p.right*(if(i==0)-.15f else .15f)).length(),"${e.name} thigh $i at $frame")
                close(.45f,(p.feet[i]-p.knees[i]).length(),"${e.name} shin $i at $frame")
            }
        }}
    }
    @Test fun landmineIsRigidAnchoredAndHeldThroughoutTheArc() {
        val e=exercise("Landmine T-bar row");val root=landmineRig(0f).anchor
        (0..64).forEach{i->val p=i/64f;val rig=landmineRig(p);val body=poseFor(e,p)
            close(0f,(rig.anchor-root).length(),"Fixed landmine base")
            close(1.85f,(rig.tip-rig.anchor).length(),"Rigid bar")
            close(1.48f,(rig.grip-rig.anchor).length(),"Fixed grip radius")
            close(1.70f,(rig.plate-rig.anchor).length(),"Fixed plate sleeve")
            val center=(body.hands[0]+body.hands[1])*.5f
            close(0f,(center-rig.grip).length(),"Hands stay on handle")
            close(.24f,(body.hands[1]-body.hands[0]).length(),"Grip width")
        }
    }
    @Test fun supportedAndStandingFeetDoNotSlideOrFloat() {
        val standing=setOf(Movement.Squat,Movement.Hinge,Movement.BentRow,Movement.Deadlift,Movement.Curl,Movement.ShoulderPress,Movement.FrontRaise,Movement.ReverseFly,Movement.Shrug,Movement.FacePull,Movement.Pushdown,Movement.OverheadExtension)
        DemoExercises.filter{guideFor(it.name)?.movement in standing}.forEach{e->
            val start=poseFor(e,0f)
            (0..32).forEach{frame->val body=poseFor(e,frame/32f)
                val planted = if (e.name in setOf("Pistol squat", "Single-leg Romanian deadlift")) listOf(1) else listOf(0,1)
                for(i in planted)close(0f,(body.feet[i]-start.feet[i]).length(),"${e.name} planted foot $i at $frame")
            }
        }
    }
    @Test fun smithBarsStayOnFixedRailsAndMachineKneesStayAtTheirPivots() {
        listOf("Smith machine squat","Smith machine bench press").forEach{name->
            val e=exercise(name);val start=poseFor(e,0f).hands
            (0..32).forEach{i->val hands=poseFor(e,i/32f).hands;hands.forEachIndexed{n,h->close(start[n].x,h.x,"$name grip X");close(start[n].z,h.z,"$name rail Z")}}
        }
        listOf("Leg extension","Seated leg curl","Lying leg curl").forEach{name->
            val e=exercise(name);val start=poseFor(e,0f)
            (0..32).forEach{i->val body=poseFor(e,i/32f);for(n in 0..1)close(0f,(body.knees[n]-start.knees[n]).length(),"$name knee pivot")}
        }
    }
    @Test fun floorPressesAndInvertedRowsKeepAContinuousBodyLine() {
        listOf("Push-up","Incline push-up","Inverted row","Plank").forEach{name->
            (0..32).forEach{i->val p=poseFor(exercise(name),i/32f);val leg=(p.hips-(p.feet[0]+p.feet[1])*.5f).unit();val torso=(p.shoulders-p.hips).unit()
                assertTrue(leg.dot(torso)>.998f,"$name bends through the trunk at $i")}
        }
    }
    @Test fun calfRaisesKeepRigidFeetAndPlantedToes() {
        listOf(false,true).forEach{seated->val start=calfFootRig(seated,0f,-1f)
            (0..64).forEach{i->val foot=calfFootRig(seated,i/64f,-1f)
                close(0f,(foot.toe-start.toe).length(),"Planted toe")
                close((start.ankle-start.toe).length(),(foot.ankle-foot.toe).length(),"Rigid ankle arc")
                close((start.heel-start.toe).length(),(foot.heel-foot.toe).length(),"Rigid foot")
                val e=exercise(if(seated)"Seated calf raise" else "Dumbbell calf raise")
                close(0f,(poseFor(e,i/64f).feet[0]-foot.ankle).length(),"Skeleton follows foot")
            }
        }
    }
    @Test fun hangingMovementsKeepTheirHandsOnTheFixedBar() {
        listOf("Pull-up","Chin-up","Dead hang","Hanging knee raise").forEach{name->
            val e=exercise(name)
            (0..64).forEach{i->val p=poseFor(e,i/64f)
                p.hands.forEachIndexed{n,h->close(0f,(h-V3(if(n==0)-.37f else .37f,2.02f,.04f)).length(),"$name fixed grip")}
            }
        }
    }
    @Test fun oneArmRowsKeepTheSupportingPalmAndKneeOnTheBench() {
        val e=exercise("One-arm dumbbell row");val start=poseFor(e,0f)
        (0..64).forEach{i->val p=poseFor(e,i/64f)
            close(0f,(p.hands[1]-start.hands[1]).length(),"Bench palm")
            close(0f,(p.knees[1]-start.knees[1]).length(),"Bench knee")
            close(.50f,p.hands[1].y,"Palm on bench")
            close(.51f,p.knees[1].y,"Knee on bench")
        }
    }
    @Test fun motionIsContinuousThroughTheWholeLoop() {
        DemoExercises.forEach{e->var previous=poseFor(e,0f)
            for(i in 1..180){val phase=i/180f;val p=(1-cos(phase*2*PI.toFloat()))*.5f;val next=poseFor(e,p)
                val a=listOf(previous.hips,previous.shoulders,previous.head)+previous.elbows+previous.hands+previous.knees+previous.feet
                val b=listOf(next.hips,next.shoulders,next.head)+next.elbows+next.hands+next.knees+next.feet
                a.zip(b).forEach{(x,y)->assertTrue((x-y).length()<.06f,"${e.name} snaps between frames $i")};previous=next
            }
        }
    }
    @Test fun shrugElevatesBothShouldersAndHandsCleanlyAndClearsThighs() {
        listOf("Dumbbell shrug", "Barbell shrug").forEach { name ->
            val e = exercise(name)
            val rest = poseFor(e, 0f)
            val peak = poseFor(e, 1f)
            close(0f, (peak.shoulders - rest.shoulders).length(), "$name chest center stays planted")
            for (i in 0..1) {
                close(0.105f, peak.shoulder(i).y - rest.shoulder(i).y, "$name shoulder elevation")
                close(0.105f, peak.hands[i].y - rest.hands[i].y, "$name hand elevation")
                close(0f, peak.hands[i].x - rest.hands[i].x, "$name horizontal hand stability")
            }
            if (name == "Barbell shrug") {
                assertTrue(rest.hands.all { it.z >= 0.12f }, "Barbell shrug bar clears thighs")
            }
        }
    }
}
