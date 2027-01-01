package com.example.tamo.ui

import kotlin.math.*

/** End-effector paths use the same measured skeleton as the original library. */
private fun rig(hips:V3,shoulders:V3,hands:List<V3>,feet:List<V3>,knees:List<V3>?=null,elbows:List<V3>?=null,right:V3=X,shoulderLift:Float=0f):BodyPose {
    val chest=hips+(shoulders-hips).unit()*.51f
    fun reachable(root:V3,end:V3,d:Float)=if((end-root).length()>d)root+(end-root).unit()*d else end
    val roots=listOf(chest-right*.25f+Y*shoulderLift,chest+right*.25f+Y*shoulderLift)
    val wrists=hands.mapIndexed{i,h->reachable(roots[i],h,.58999f)}
    val ankles=feet.mapIndexed{i,f->reachable(hips+right*(if(i==0)-.15f else .15f),f,.8998f)}
    val arms=wrists.mapIndexed{i,h->joint(roots[i],h,.30f,.29f,elbows?.get(i)?.minus(roots[i])?:V3(if(i==0)-.8f else .8f,-.3f,-.8f))}
    val legs=ankles.mapIndexed{i,f->val root=hips+right*(if(i==0)-.15f else .15f);joint(root,f,.45f,.45f,knees?.get(i)?.minus(root)?:Z)}
    return BodyPose(hips,chest,chest+(chest-hips).unit()*.24f,arms,wrists,legs,ankles,shoulderLift=shoulderLift,right=right)
}
private fun base(name:String,p:Float)=poseFor(DemoExercises.first{it.name==name},p)
private fun BodyPose.withHands(h:List<V3>)=rig(hips,shoulders,h,feet,knees,elbows,right,shoulderLift)

internal fun expandedPose(e:Exercise,p:Float,cyclePhase:Float?=null):BodyPose? {
    val entry=expandedEntry(e.name)?:return null
    when(e.name) {
        "Band-assisted pull-up"->{
            val b=base("Pull-up",p)
            val workingFoot=b.feet[0]+V3(.11f,.04f,.10f)
            return rig(b.hips,b.shoulders,b.hands,listOf(workingFoot,b.feet[1]+V3(0f,.12f,-.11f)),b.knees,b.elbows)
        }
        "Negative pull-up"->{val b=base("Pull-up",1-p);val phase=cyclePhase ?: return b
            val foot=b.feet[1];val support=V3(.52f,.55f,-.15f)
            val end=when {
                phase<.72f->foot
                phase<.82f->{val t=smoothStep((phase-.72f)/.10f)
                    V3(foot.x+(support.x-foot.x)*t,foot.y+(support.y-foot.y)*t+.04f*sin(PI.toFloat()*t),foot.z+(support.z-foot.z)*t)}
                phase<.96f->support
                else->{val t=smoothStep((phase-.96f)/.04f)
                    V3(support.x+(foot.x-support.x)*t,support.y+(foot.y-support.y)*t+.06f*sin(PI.toFloat()*t),support.z+(foot.z-support.z)*t)}
            }
            val stepBlend=when {
                phase<.72f->0f
                phase<.82f->smoothStep((phase-.72f)/.10f)
                phase<.96f->1f
                else->1f-smoothStep((phase-.96f)/.04f)
            }
            val stepKnee=b.knees[1]*(1f-stepBlend)+V3(.38f,max(b.hips.y-.38f,.84f),-.06f)*stepBlend
            return rig(b.hips,b.shoulders,b.hands,listOf(b.feet[0],end),listOf(b.knees[0],stepKnee),b.elbows)
        }
        "Scapular pull-up"->{val b=base("Dead hang",0f);val lift=.07f*p
            return b.copy(hips=b.hips+Y*lift,shoulders=b.shoulders+Y*lift,head=b.head+Y*lift,knees=b.knees.map{it+Y*lift},feet=b.feet.map{it+Y*lift},shoulderLift=-lift)}
        "Diamond push-up"->{val b=base("Push-up",p*.90f)
            val hands=listOf(V3(-.11f,.085f,.52f),V3(.11f,.085f,.52f))
            val elbows=listOf(b.shoulders+V3(-.30f,.02f,-.26f),b.shoulders+V3(.30f,.02f,-.26f))
            return rig(b.hips,b.shoulders,hands,b.feet,b.knees,elbows)}
        "Scapular push-up"->{
            val foot=V3(0f,.07f,-.90f);val height=.565f+.050f*p
            val a=asin((height-foot.y)/1.4098f);val axis=V3(0f,sin(a),cos(a))
            val h=foot+axis*.8998f;val c=h+axis*.51f
            val hands=listOf(V3(-.23f,.07f,.40f),V3(.23f,.07f,.40f))
            val rootY=.07f+sqrt(.589f*.589f-.02f*.02f-(c.z-.40f).pow(2))
            return rig(h,c,hands,listOf(foot-X*.15f,foot+X*.15f),shoulderLift=rootY-c.y)
        }
        "Wall push-up","Decline push-up"->{val wall=e.name=="Wall push-up";val foot=V3(0f,if(wall).07f else .45f,if(wall)-.61f else -.90f)
            val y=if(wall)1.39f-.20f*p else .65f-.36f*p;val a=asin((y-foot.y)/1.41f);val axis=V3(0f,sin(a),cos(a));val hips=foot+axis*.90f
            val handY=if(wall)1.35f else .07f;val handZ=if(wall).46f else .52f
            return rig(hips,hips+axis*.51f,listOf(V3(-.32f,handY,handZ),V3(.32f,handY,handZ)),listOf(foot-X*.15f,foot+X*.15f),listOf(foot-X*.15f+axis*.45f,foot+X*.15f+axis*.45f))}
        "Bodyweight split squat"->{val b=base("Dumbbell Bulgarian split squat",p)
            val hands=listOf(b.shoulders+V3(-.255f,-.56f,.015f),b.shoulders+V3(.255f,-.56f,.015f))
            val elbows=listOf(b.shoulders+V3(-.262f,-.29f,-.025f),b.shoulders+V3(.262f,-.29f,-.025f))
            return rig(b.hips,b.shoulders,hands,listOf(V3(-.16f,.07f,.30f),V3(.16f,.07f,-.48f)),elbows=elbows).copy(footPitch=listOf(0f,.70f*p))}
        "Single-leg glute bridge"->{val b=base("Glute bridge",p);val lifted=b.hips+V3(.15f,.64f,-.50f)
            return rig(b.hips,b.shoulders,b.hands,listOf(b.feet[0],lifted),listOf(b.knees[0],b.hips+V3(.15f,.43f,-.10f)),b.elbows).copy(head=b.head)}
        "Single-arm cable lateral raise"->{val b=base("Dumbbell lateral raise",p);return b.withHands(listOf(b.hands[0],V3(.34f,.86f,.04f)))}
        "Hip hinge drill"->{
            val b=base("Romanian deadlift",p)
            val hands=listOf(b.hips+V3(-.22f,-.02f,.08f),b.hips+V3(.22f,-.02f,.08f))
            val elbows=listOf(b.shoulders+V3(-.33f,-.25f,-.08f),b.shoulders+V3(.33f,-.25f,-.08f))
            return rig(b.hips,b.shoulders,hands,b.feet,b.knees,elbows)
        }
        "Incline dumbbell chest fly"->{val b=base("Incline dumbbell press",0f);val a=-.125f+1.38f*p
            val arcZ=b.shoulders.z-.18f
            val elbows=listOf(-1f,1f).map{side->V3(side*(.25f+.29f*sin(a)),b.shoulders.y+.29f*cos(a)-.05f,arcZ-.04f)}
            return rig(b.hips,b.shoulders,listOf(-1f,1f).map{side->V3(side*(.25f+.555f*sin(a)),b.shoulders.y+.555f*cos(a),arcZ)},b.feet,b.knees,elbows=elbows)}
        "Close-grip lat pulldown"->{
            val h=V3(0f,.57f,0f);val c=h+Y*.51f
            val hands=listOf(-1f,1f).map{side->V3(side*.11f,1.64f-.56f*p,.14f)}
            val elbows=listOf(-1f,1f).map{side->V3(side*.22f,1.35f-.49f*p,.22f)}
            return rig(h,c,hands,listOf(V3(-.18f,.07f,.38f),V3(.18f,.07f,.38f)),listOf(V3(-.16f,.53f,.40f),V3(.16f,.53f,.40f)),elbows)
        }
        "Chest-supported dumbbell row"->{
            val h=V3(0f,.48f,-.22f);val tilt=.6109f;val c=h+V3(0f,sin(tilt),cos(tilt))*.51f
            val hands=listOf(-1f,1f).map{side->c+V3(side*.31f,-.52f+.28f*p,.03f-.17f*p)}
            val elbows=listOf(-1f,1f).map{side->c+V3(side*.31f,-.24f+.26f*p,-.04f-.18f*p)}
            return rig(h,c,hands,listOf(V3(-.24f,.07f,-.96f),V3(.24f,.07f,-.96f)),listOf(V3(-.21f,.20f,-.54f),V3(.21f,.20f,-.54f)),elbows).copy(footPitch=listOf(.58f,.58f))
        }
        "Seated machine shoulder press"->{
            val h=V3(0f,.57f,0f);val c=h+Y*.51f
            val hands=listOf(-1f,1f).map{side->machineShoulderLever(side,p)-X*(side*.08f)}
            val elbows=listOf(-1f,1f).map{side->c+V3(side*(.40f-.10f*p),-.04f+.32f*p,.12f*(1f-p)+.03f*p)}
            return rig(h,c,hands,listOf(V3(-.18f,.07f,.38f),V3(.18f,.07f,.38f)),listOf(V3(-.16f,.53f,.40f),V3(.16f,.53f,.40f)),elbows)
        }
        "Barbell good morning"->{
            val a=1.02f*p;val feet=listOf(V3(-.16f,.07f,.04f),V3(.16f,.07f,.04f))
            val kShift=-.05f*p;val knees=listOf(V3(-.16f,.51f,.04f+kShift),V3(.16f,.51f,.04f+kShift))
            val h=V3(0f,.94f-.06f*p,-.02f-.16f*p);val c=h+V3(0f,cos(a),sin(a))*.51f
            val u=(c-h).unit();val f=X.cross(u).unit();val barCenter=c+u*.02f-f*.11f
            val hands=listOf(barCenter-X*.40f,barCenter+X*.40f)
            val elbows=listOf(c-X*.40f-u*.10f-f*.28f,c+X*.40f-u*.10f-f*.28f)
            return rig(h,c,hands,feet,knees,elbows)
        }
    }
    val standing=base("Dumbbell curl",0f)
    val hips=standing.hips;val chest=standing.shoulders
    return when(entry.guide.movement) {
        Movement.BenchDip->{
            val h=V3(0f,.52f-.25f*p,.04f);val c=h+V3(0f,.50f,-.10f).unit()*.51f
            val hands=listOf(V3(-.25f,.46f,-.15f),V3(.25f,.46f,-.15f))
            val elbows=hands.map{it+V3(0f,.24f*(1-.30f*p),-.15f)}
            val feet=listOf(V3(-.15f,.07f,.78f),V3(.15f,.07f,.78f))
            rig(h,c,hands,feet,elbows=elbows)
        }
        Movement.JumpingJack->{
            val stance=.15f+.21f*p;val hop=.08f*sin(PI.toFloat()*p)
            val h=V3(0f,.94f+hop-.02f*p,0f);val c=h+Y*.51f
            val angle=-1.48f+3.18f*p;val elAngle=angle+.06f*(1f-p)-.32f*p
            val hands=listOf(-1f,1f).map{side->c+V3(side*(.25f+.545f*cos(angle)),.545f*sin(angle),.04f)}
            val elbows=listOf(-1f,1f).map{side->c+V3(side*(.25f+.295f*cos(elAngle)),.295f*sin(elAngle),.01f)}
            val kneeX=(.15f+stance)*.5f
            val knees=listOf(V3(-kneeX,.51f+hop,.10f),V3(kneeX,.51f+hop,.10f))
            rig(h,c,hands,listOf(V3(-stance,.07f+hop,.04f),V3(stance,.07f+hop,.04f)),knees,elbows)
        }
        Movement.MountainClimber->{
            val wL=if(p<.5f)sin(p*2*PI.toFloat()).pow(2) else 0f
            val wR=if(p>=.5f)sin((p-.5f)*2*PI.toFloat()).pow(2) else 0f
            val h=V3(0f,.545f,-.04f);val c=h+V3(0f,.095f,sqrt(.51f*.51f-.095f*.095f))
            val hands=listOf(V3(-.26f,.07f,.46f),V3(.26f,.07f,.46f))
            val feet=listOf(V3(-.15f,.07f+.22f*wL,-.80f+.44f*wL),V3(.15f,.07f+.22f*wR,-.80f+.44f*wR))
            val knees=listOf(V3(-.15f,.32f+.16f*wL,-.38f+.44f*wL),V3(.15f,.32f+.16f*wR,-.38f+.44f*wR))
            val pitchL=1.02f*(1f-smoothStep(wL/.18f))
            val pitchR=1.02f*(1f-smoothStep(wR/.18f))
            rig(h,c,hands,feet,knees).copy(footPitch=listOf(pitchL,pitchR))
        }
        Movement.LegRaise->if(e.equipment=="Pull-up bar"){
            val b=base("Dead hang",0f);val a=1.54f*p
            val up=Y*.095f;val bh=b.hips+up;val bc=b.shoulders+up
            val knees=listOf(-1f,1f).map{side->bh+V3(side*.15f,-.45f*cos(a),.45f*sin(a))}
            val feet=knees.map{it+V3(0f,-.4498f*cos(a-.06f*p),.4498f*sin(a-.06f*p))}
            rig(bh,bc,b.hands.map{it+up},feet,knees,b.elbows.map{it+up})
        } else {
            val h=V3(0f,.16f,-.05f);val c=h+V3(0f,.02f,sqrt(.51f*.51f-.02f*.02f));val a=.08f+1.40f*p
            val knees=listOf(-1f,1f).map{side->h+V3(side*.15f,.45f*sin(a),-.45f*cos(a))}
            val feet=knees.map{it+V3(0f,.4498f*sin(a-.06f),-.4498f*cos(a-.06f))}
            val hands=listOf(V3(-.32f,.085f,-.02f),V3(.32f,.085f,-.02f));val elbows=listOf(V3(-.30f,.11f,.25f),V3(.30f,.11f,.25f))
            rig(h,c,hands,feet,knees,elbows).copy(head=V3(0f,.14f,c.z+.24f))
        }
        Movement.BicycleCrunch->{
            val cyc=sin(2f*PI.toFloat()*p);val h=V3(0f,.16f,-.05f);val tw=.44f*cyc
            val c=h+V3(.075f*cyc,.28f,sqrt(.51f*.51f-.28f*.28f-(.075f*cyc).pow(2)))
            val right=V3(cos(tw),0f,-sin(tw))
            val hands=listOf(c-right*.21f+V3(0f,.21f,-.02f),c+right*.21f+V3(0f,.21f,-.02f))
            val elbows=listOf(c-right*.44f+V3(0f,.12f,.02f),c+right*.44f+V3(0f,.12f,.02f))
            val aL=.96f-.70f*(-cyc).coerceAtLeast(0f)+.68f*cyc.coerceAtLeast(0f)
            val aR=.96f-.70f*(cyc).coerceAtLeast(0f)+.68f*(-cyc).coerceAtLeast(0f)
            val kL=h+V3(-.15f,.45f*sin(aL),-.45f*cos(aL));val kR=h+V3(.15f,.45f*sin(aR),-.45f*cos(aR))
            val sL=.04f+.18f*(-cyc).coerceAtLeast(0f)-.22f*cyc.coerceAtLeast(0f)
            val sR=.04f+.18f*(cyc).coerceAtLeast(0f)-.22f*(-cyc).coerceAtLeast(0f)
            val fL=kL+V3(0f,.4498f*sin(sL),-.4498f*cos(sL));val fR=kR+V3(0f,.4498f*sin(sR),-.4498f*cos(sR))
            rig(h,c,hands,listOf(fL,fR),listOf(kL,kR),elbows,right=right).copy(head=c+(c-h).unit()*.24f)
        }
        Movement.RussianTwist->{
            val h=V3(0f,.16f,-.10f);val c=h+V3(0f,.38f,-sqrt(.51f*.51f-.38f*.38f))
            val tw=.52f*sin(2f*PI.toFloat()*p);val right=V3(cos(tw),0f,-sin(tw));val fwd=V3(sin(tw),0f,cos(tw))
            val hands=listOf(c-right*.045f+fwd*.33f-Y*.21f,c+right*.045f+fwd*.33f-Y*.21f)
            val elbows=listOf(c-right*.26f+fwd*.14f-Y*.20f,c+right*.26f+fwd*.14f-Y*.20f)
            rig(h,c,hands,listOf(V3(-.14f,.26f,.48f),V3(.14f,.26f,.48f)),listOf(V3(-.15f,.44f,.22f),V3(.15f,.44f,.22f)),elbows,right=right)
        }
        Movement.SupermanHold->{
            val h=V3(0f,.13f,-.05f);val c=h+V3(0f,.09f,sqrt(.51f*.51f-.09f*.09f))
            val hands=listOf(c+V3(-.22f,.18f,.54f),c+V3(.22f,.18f,.54f))
            val elbows=listOf(c+V3(-.24f,.09f,.28f),c+V3(.24f,.09f,.28f))
            rig(h,c,hands,listOf(V3(-.14f,.24f,-.94f),V3(.14f,.24f,-.94f)),listOf(V3(-.14f,.18f,-.50f),V3(.14f,.18f,-.50f)),elbows)
        }
        Movement.ForwardLunge->{
            if (e.name == "Dumbbell walking lunge") return walkingLungePose(p)
            val stride = (p / .42f).coerceIn(0f,1f)
            val plant = smoothStep(stride)
            val depth = smoothStep((p - .42f) / .58f)
            val hips = V3(0f,.94f - .06f*plant - .23f*depth,.04f + .28f*plant + .03f*depth)
            val chest = hips + V3(0f,.51f,.055f*depth).unit() * .51f
            val lead = V3(-.15f,.07f + .092f*sin(PI.toFloat()*stride).pow(2),.04f + .65f*plant)
            val support = V3(.15f,.07f,.04f)
            val hands = listOf(-1f,1f).map { side -> hips + V3(side*.22f,.06f,.04f) }
            val elbows = listOf(-1f,1f).map { side -> chest + V3(side*.30f,-.26f,-.10f) }
            rig(hips,chest,hands,listOf(lead,support),elbows=elbows).copy(footPitch = listOf(0f,.72f*depth))
        }
        Movement.Burpee -> burpeePose(p)
        Movement.ArnoldPress->{
            val startY=.02f
            val rot=smoothStep((p/.7f).coerceAtMost(1f))
            val hands=listOf(-1f,1f).map{side->chest+V3(side*(.19f+.19f*rot-.07f*p),startY+(.583f-startY)*p,.25f*(1-rot))}
            val elbows=listOf(-1f,1f).map{side->chest+V3(side*(.21f+.18f*rot),-.22f+.51f*p,.19f*(1-rot))}
            rig(hips,chest,hands,standing.feet,elbows=elbows)
        }
        Movement.Thruster->{
            val q=smoothStep(p);val drive=smoothStep(((p-.32f)/.68f).coerceAtLeast(0f))
            val h=V3(0f,.52f+.42f*q,-.20f*(1-q));val c=V3(0f,1.02f+.43f*q,.07f*(1-q))
            val hands=listOf(-1f,1f).map{side->c+V3(side*(.29f+.02f*drive),.08f+.503f*drive,.19f*(1-drive))}
            val elbows=listOf(-1f,1f).map{side->c+V3(side*(.28f+.03f*drive),-.17f+.46f*drive,.24f*(1-drive))}
            rig(h,c,hands,listOf(V3(-.18f,.07f,.04f),V3(.18f,.07f,.04f)),listOf(V3(-.18f,.49f,.28f-.23f*q),V3(.18f,.49f,.28f-.23f*q)),elbows)
        }
        Movement.BandPullApart->{
            val a=-.10f+1.38f*p
            val hands=listOf(-1f,1f).map{side->chest+V3(side*(.25f+.565f*sin(a)),-.10f,.565f*cos(a))}
            val elbows=listOf(-1f,1f).map{side->chest+V3(side*(.25f+.31f*sin(a)-.04f*cos(a)),-.14f,.31f*cos(a)-.05f)}
            rig(hips,chest,hands,standing.feet,elbows=elbows)
        }
        Movement.HackSquat->{
            val slide=.36f*p;val rail=V3(0f,.866f,-.50f)
            val h=V3(0f,.84f,.06f)-rail*slide;val c=h+rail*.51f
            val feet=listOf(V3(-.18f,.16f,.48f),V3(.18f,.16f,.48f))
            val hands=listOf(c+V3(-.35f,-.06f,.26f),c+V3(.35f,-.06f,.26f))
            val elbows=listOf(c+V3(-.34f,-.22f,.08f),c+V3(.34f,-.22f,.08f))
            rig(h,c,hands,feet,elbows=elbows)
        }
        Movement.SidePlank->{val axis=V3(0f,.34f,sqrt(1-.34f*.34f));val right=V3(0f,axis.z,-axis.y);val foot=V3(0f,.12f,-.90f);val h=foot+axis*sqrt(.90f*.90f-.10f*.10f);val c=h+axis*.51f
            val root=c-right*.25f;val elbow=V3(sqrt((.30f*.30f-(root.y-.076f).pow(2)).coerceAtLeast(.001f)),.076f,root.z)
            rig(h,c,listOf(elbow+X*.29f,h+V3(-.04f,.18f,.04f)),listOf(foot-right*.05f,foot+right*.05f),elbows=listOf(elbow,c+right*.28f-Z*.14f),right=right)}
        Movement.DeadBug->{val h=V3(0f,.16f,-.05f);val c=h+V3(0f,.02f,sqrt(.51f*.51f-.02f*.02f));val a=1.30f*p;val b=.27f*p
            val knees=listOf(h+V3(-.15f,.45f*cos(a),-.45f*sin(a)),h+V3(.15f,.45f,0f))
            val feet=listOf(knees[0]+V3(0f,-.45f*sin(b),-.45f*cos(b)),knees[1]-Z*.45f)
            val hands=listOf(c+V3(-.25f,.58f,0f),c+V3(.25f,.58f*cos(1.4f*p),.58f*sin(1.4f*p)))
            rig(h,c,hands,feet,knees).copy(head=V3(0f,.14f,c.z+.24f))}
        Movement.BirdDog->{val h=V3(0f,.51f,0f);val c=h+V3(0f,.14f,sqrt(.51f*.51f-.14f*.14f));val a=PI.toFloat()/2*p
            val knees=listOf(h+V3(-.15f,-.45f*cos(a),-.45f*sin(a)),V3(.15f,.06f,0f))
            val feet=listOf(knees[0]+V3(0f,.02f*(1-p),-.45f),knees[1]+V3(0f,.02f,-.4495f))
            rig(h,c,listOf(c+V3(-.25f,-.58f,0f),c+V3(.25f,-.58f*cos(a),.58f*sin(a))),feet,knees)}
        Movement.HollowHold->{val h=V3(0f,.16f,-.05f);val c=h+V3(0f,.17f,sqrt(.51f*.51f-.17f*.17f))
            rig(h,c,listOf(c+V3(-.25f,.05f,.57f),c+V3(.25f,.05f,.57f)),listOf(V3(-.15f,.20f,-.94f),V3(.15f,.20f,-.94f)))}
        Movement.WallSit->{val h=V3(0f,.51f,-.235f);rig(h,h+Y*.51f,listOf(V3(-.24f,.59f,.18f),V3(.24f,.59f,.18f)),listOf(V3(-.18f,.07f,.23f),V3(.18f,.07f,.23f)),listOf(V3(-.15f,.51f,.215f),V3(.15f,.51f,.215f)))}
        Movement.SlidingCurl->{val shoulders=V3(0f,.17f,.52f);val h=shoulders+V3(0f,.20f,-sqrt(.51f*.51f-.20f*.20f));val z=-.54f-.22f*p
            rig(h,shoulders,listOf(V3(-.34f,.085f,-.02f),V3(.34f,.085f,-.02f)),listOf(V3(-.17f,.07f,z),V3(.17f,.07f,z)),listOf(V3(-.17f,.49f,-.30f),V3(.17f,.49f,-.30f)),elbows=listOf(V3(-.31f,.095f,.25f),V3(.31f,.095f,.25f))).copy(head=V3(0f,.152f,.76f))}
        Movement.StraightPulldown->{val c=hips+V3(0f,.495f,.122f);val a=-.50f+1.62f*p;rig(hips,c,listOf(-1f,1f).map{side->c+V3(side*.25f,-.58f*sin(a),.58f*cos(a))},standing.feet)}
        Movement.ReversePecDeck->{val h=V3(0f,.57f,0f);val c=h+Y*.51f;val a=1.48f*p
            rig(h,c,listOf(-1f,1f).map{side->c+V3(side*(.25f+.57f*sin(a)),0f,.57f*cos(a))},listOf(V3(-.18f,.07f,.35f),V3(.18f,.07f,.35f)),listOf(V3(-.16f,.51f,.38f),V3(.16f,.51f,.38f)))}
        Movement.Carry->{val a=2*PI.toFloat()*p;val feet=listOf(-1f,1f).map{side->val swing=(sin(a)*side).coerceAtLeast(0f).pow(2)
                V3(side*.18f,.07f+(if(e.name=="March in place").18f else .065f)*swing,.04f+.12f*sin(2*a)*swing)}
            val hands=if(e.name=="Farmer's carry")listOf(V3(-.275f,.89f,.02f),V3(.275f,.89f,.02f)) else listOf(-1f,1f).map{side->chest+V3(side*.26f,-.46f,.08f+.20f*sin(a)*-side)}
            val elbows=if(e.name=="Farmer's carry")listOf(chest+V3(-.272f,-.29f,-.025f),chest+V3(.272f,-.29f,-.025f)) else listOf(-1f,1f).map{side->chest+V3(side*.27f,-.27f,-.08f+.10f*sin(a)*-side)}
            rig(hips,chest,hands,feet,elbows=elbows)}
        Movement.ArmCircle->{val a=2*PI.toFloat()*p;rig(hips,chest,listOf(-1f,1f).map{side->chest+V3(side*.81f,.18f*cos(a),.18f*sin(a))},standing.feet)}
        Movement.WallSlide -> {
            val a = -.55f + 1.48f * p
            val elbows = listOf(-1f,1f).map { side -> chest + V3(side*(.25f+.25f*cos(a)),.26f*sin(a),-.078f) }
            val hands = elbows.map { it + Y*.282f }
            rig(hips,chest,hands,standing.feet,elbows=elbows)
        }
        Movement.AnkleRock,Movement.CalfStretch->{val stretch=entry.guide.movement==Movement.CalfStretch;val h=V3(0f,if(stretch).74f else .85f-.03f*p,if(stretch).10f else -.06f+.16f*p);val c=h+V3(0f,if(stretch).49f else .51f,if(stretch).14f else 0f)
            val hands=if(stretch)listOf(V3(-.25f,1.30f,.65f),V3(.25f,1.30f,.65f)) else listOf(h+V3(-.24f,.10f,.05f),h+V3(.24f,.10f,.05f))
            val kFront=V3(-.15f,.50f-.04f*p,.36f+.15f*p);val kBack=V3(.15f,.46f,-.13f+.12f*p)
            rig(h,c,hands,listOf(V3(-.15f,.07f,.35f),V3(.15f,.07f,if(stretch)-.50f else -.36f)),if(stretch)null else listOf(kFront,kBack))}
        Movement.HipFlexorStretch->{val h=V3(0f,.50f,-.05f);rig(h,h+Y*.51f,listOf(V3(-.18f,.56f,.30f),V3(-.10f,.56f,.34f)),listOf(V3(-.15f,.07f,.40f),V3(.15f,.07f,-.60f)),listOf(V3(-.15f,.50f,.39f),V3(.15f,.06f,-.15f)))}
        Movement.ChestStretch->{val ch=hips+Y*.51f+Z*.14f;val elbows=listOf(V3(-.54f,1.43f,0f),ch+V3(.265f,-.28f,-.03f));rig(hips+Z*.14f,ch,listOf(V3(-.54f,1.72f,0f),ch+V3(.26f,-.56f,.015f)),listOf(V3(-.15f,.07f,.22f),V3(.15f,.07f,0f)),elbows=elbows)}
        Movement.FloorPress->{val h=V3(0f,.137f,-.22f);val c=h+V3(0f,.01f,sqrt(.51f*.51f-.01f*.01f))
            val dx=sqrt(.30f*.30f-(c.y-.055f).pow(2)-.02f*.02f)
            val elbows=listOf(-1f,1f).map{side->V3(side*(.25f+dx),.055f,c.z+.02f)}
            val hands=elbows.mapIndexed{i,elbow->val top=c+V3(if(i==0)-.28f else .28f,.586f,.02f)
                top*(1-p)+(elbow+Y*.29f)*p}
            rig(h,c,hands,listOf(V3(-.22f,.07f,-.66f),V3(.22f,.07f,-.66f)),listOf(V3(-.18f,.47f,-.52f),V3(.18f,.47f,-.52f)),elbows).copy(head=V3(0f,.14f,c.z+.24f))}
        Movement.ArmSwing->{val a=-.45f+1.45f*p
            rig(hips,chest,listOf(-1f,1f).map{side->chest+V3(side*.28f,-.58f*cos(a),.58f*sin(a))},standing.feet)}
        Movement.KneeHug->{
            val neutral=atan2(.04f,.87f);val bend=acos(sqrt(.87f*.87f+.04f*.04f)/.90f)
            val a=neutral+bend+1.9f*p;val shin=(neutral-bend)*(1-p)
            val knee=hips+V3(-.15f,-.45f*cos(a),.45f*sin(a))
            val foot=knee+V3(0f,-.45f*cos(shin),.45f*sin(shin))
            val reach=smoothStep((p-.4f)/.6f)
            val startHands=listOf(chest+V3(-.255f,-.56f,.02f),chest+V3(.255f,-.56f,.02f))
            val hands=listOf(-1f,1f).mapIndexed{i,side->startHands[i]*(1-reach)+(knee+V3(side*.08f,-.05f,.04f))*reach}
            val elbows=listOf(-1f,1f).map{side->val hang=chest+V3(side*.262f,-.29f,-.025f);val hug=chest+V3(side*.28f,-.22f,.18f);hang*(1-reach)+hug*reach}
            rig(hips,chest,hands,listOf(foot,V3(.15f,.07f,.04f)),listOf(knee,hips+V3(.15f,-.45f*cos(neutral+bend),.45f*sin(neutral+bend))),elbows)}
        Movement.LegSwing->{val a=-.35f+1.15f*p
            val elbows=listOf(chest+V3(-.265f,-.29f,-.025f),V3(.46f,1.34f,-.04f))
            rig(hips,chest,listOf(V3(-.26f,.89f,.02f),V3(.68f,1.38f,0f)),listOf(hips+V3(-.15f,-.87f*cos(a),.87f*sin(a)),V3(.15f,.07f,.04f)),elbows=elbows)}
        Movement.CatCow -> {
            val b=base("Bird dog",0f)
            val round=2f*p-1f
            val pelvicRock=.065f*round
            val kneeCenter=(b.knees[0]+b.knees[1])*.5f
            val hips=kneeCenter+V3(0f,.45f*cos(pelvicRock),.45f*sin(pelvicRock))
            val c=V3(0f,.555f+.014f*round,b.shoulders.z-.010f*round)
            val body=rig(hips,c,b.hands,b.feet,b.knees,b.elbows)
            val curve=if(round>=0f)-.135f*round else -.110f*round
            val head=if(round>=0f).42f*round else .34f*round
            val pelvis=if(round>=0f)-.26f*round else -.24f*round
            return body.copy(spineCurve=curve,pelvisPitch=pelvis,headPitch=head)
        }
        Movement.LateralLunge->{val h=V3(-.20f*p,.83f-.162f*p,0f);val a=.25f*p;val c=h+V3(0f,cos(a),sin(a))*.51f
            rig(h,c,listOf(c+V3(-.13f,-.12f,.34f),c+V3(.13f,-.12f,.34f)),listOf(V3(-.62f,.07f,.04f),V3(.62f,.07f,.04f)),listOf(V3(-.52f,.50f,.34f),V3(.50f,.42f,.10f)))}
        Movement.SingleCalf->{val ankle=calfFootRig(false,p,-1f).ankle;val lift=ankle.y-.07f;val h=hips+Y*lift;val c=h+Y*.51f
            val knee=h+V3(.15f,-.42f,-sqrt(.45f*.45f-.42f*.42f))
            val elbows=listOf(c+V3(-.265f,-.29f,-.025f),V3(.46f,1.32f,-.04f))
            rig(h,c,listOf(V3(-.26f,.89f+lift,.02f),V3(.68f,1.38f,0f)),listOf(ankle,knee+V3(0f,.20f,-sqrt(.45f*.45f-.20f*.20f))),listOf(h+V3(-.15f,-.43f,.12f),knee),elbows)}
        Movement.QuadStretch->{val knee=hips+V3(.15f,-.45f,0f);val ankle=knee+V3(0f,.42f,-sqrt(.45f*.45f-.42f*.42f))
            rig(hips,chest,listOf(V3(-.68f,1.38f,0f),ankle),listOf(V3(-.15f,.07f,.04f),ankle),listOf(hips+V3(-.15f,-.43f,.10f),knee))}
        Movement.HamstringStretch->{val h=V3(0f,.138f,-.05f);val c=h+V3(0f,.60f,-.80f)*.51f
            rig(h,c,listOf(V3(-.16f,.16f,-.83f),V3(.16f,.16f,-.83f)),listOf(V3(-.15f,.083f,-.94f),V3(.15f,.083f,-.94f)),listOf(V3(-.15f,.18f,-.49f),V3(.15f,.18f,-.49f)))}
        Movement.HipAbduction,Movement.HipAdduction->{
            val spread=if(entry.guide.movement==Movement.HipAbduction).02f+.44f*p else .46f-.44f*p
            val h=V3(0f,.57f,0f);val c=h+Y*.51f
            val knees=listOf(-1f,1f).map{side->h+V3(side*(.15f+spread*.66f),-.05f,.42f)}
            val feet=knees.map{it+V3(0f,-.44f,.06f)}
            val hands=listOf(V3(-.30f,.63f,.06f),V3(.30f,.63f,.06f))
            rig(h,c,hands,feet,knees)
        }
        Movement.CableKickback->{
            val h=V3(0f,.94f,0f);val c=h+V3(0f,.48f,.17f).unit()*.51f
            val a=.30f+.50f*p
            val s=.78f+.06f*p
            val kL=h+V3(-.15f,-.45f*cos(a),-.45f*sin(a));val fL=kL+V3(0f,-.45f*cos(s),-.45f*sin(s))
            val hands=listOf(V3(-.16f,1.20f,.54f),V3(.16f,1.20f,.54f))
            rig(h,c,hands,listOf(fL,V3(.15f,.07f,.04f)),listOf(kL,V3(.15f,.50f,.06f)))
        }
        Movement.DonkeyKick->{
            val h=V3(0f,.51f,0f);val c=h+V3(0f,.04f,sqrt(.51f*.51f-.04f*.04f))
            val a=-.22f+1.65f*p
            val kL=h+V3(-.15f,-.45f*cos(a),-.45f*sin(a))
            val fL=kL+V3(0f,.449f*sin(a+.22f),-.449f*cos(a+.22f))
            val hands=listOf(V3(-.18f,.07f,.49f),V3(.18f,.07f,.49f))
            rig(h,c,hands,listOf(fL,V3(.15f,.08f,-.449f)),listOf(kL,V3(.15f,.07f,0f)))
        }
        Movement.FireHydrant->{
            val h=V3(0f,.51f,0f);val c=h+V3(0f,.04f,sqrt(.51f*.51f-.04f*.04f))
            val a=.08f+1.05f*p
            val kL=h+V3(-.15f-.44f*sin(a),-.44f*cos(a),.02f)
            val fL=kL+V3(-.06f*sin(a),.01f,-.448f)
            val hands=listOf(V3(-.18f,.07f,.49f),V3(.18f,.07f,.49f))
            rig(h,c,hands,listOf(fL,V3(.15f,.08f,-.449f)),listOf(kL,V3(.15f,.07f,0f)))
        }
        Movement.LateralBandWalk->{
            val s=smoothStep((p/.55f).coerceAtMost(1f));val trail=smoothStep(((p-.45f)/.55f).coerceAtLeast(0f))
            val xLead=-.15f-.34f*s;val xTrail=.15f-.26f*trail
            val h=V3(-.15f*(s+trail),.85f-.02f*sin(PI.toFloat()*p),-.06f);val c=h+V3(0f,.49f,.13f).unit()*.51f
            val fL=V3(xLead,.07f+.045f*sin(PI.toFloat()*((p/.55f).coerceIn(0f,1f))),.04f)
            val fR=V3(xTrail,.07f+.045f*sin(PI.toFloat()*(((p-.45f)/.55f).coerceIn(0f,1f))),.04f)
            val knees=listOf(V3((h.x-.15f+xLead)*.5f,.51f,.21f),V3((h.x+.15f+xTrail)*.5f,.51f,.21f))
            val hands=listOf(c+V3(-.07f,-.16f,.29f),c+V3(.07f,-.16f,.29f))
            rig(h,c,hands,listOf(fL,fR),knees)
        }
        Movement.BackExtension->{
            val h=V3(0f,.81f,-.18f);val a=-.55f+1.26f*p
            val c=h+V3(0f,sin(a),cos(a))*.51f
            val fDir=V3(0f,-.56f,-.60f).unit()
            val legAnt=fDir.cross(X).unit()
            val feet=listOf(-1f,1f).map{side->h+V3(side*.14f,0f,0f)+fDir*.88f}
            val knees=listOf(-1f,1f).map{side->h+V3(side*.14f,0f,0f)+fDir*.44f+legAnt*.03f}
            val right=X;val up=(c-h).unit();val front=right.cross(up).unit()
            val hands=listOf(c-right*.08f-up*.10f+front*.11f,c+right*.08f-up*.10f+front*.11f)
            val elbows=listOf(c-right*.23f-up*.22f+front*.05f,c+right*.23f-up*.22f+front*.05f)
            rig(h,c,hands,feet,knees,elbows)
        }
        Movement.SeatedMachineRow->{
            val h=V3(0f,.57f,0f);val c=h+Y*.51f
            val hands=listOf(-1f,1f).map{side->c+V3(side*.22f,-.05f-.09f*p,.56f-.40f*p)}
            val elbows=listOf(-1f,1f).map{side->c+V3(side*(.26f+.02f*p),-.09f-.02f*p,.28f-.48f*p)}
            rig(h,c,hands,listOf(V3(-.18f,.07f,.36f),V3(.18f,.07f,.36f)),listOf(V3(-.16f,.52f,.40f),V3(.16f,.52f,.40f)),elbows)
        }
        Movement.AbWheel->{
            val q=smoothStep(p)
            val h=V3(0f,.46f-.205f*q,-.43f+.365f*q)
            val incline=.42f-.33f*q
            val c=h+V3(0f,incline,sqrt(1f-incline*incline))*.51f
            val hands=listOf(-1f,1f).map{V3(it*.12f,.125f,.09f+.896f*q)}
            val elbows=listOf(-1f,1f).mapIndexed{i,side->val sh=c+X*(side*.25f);(sh+hands[i])*.5f+V3(side*.02f,.02f,-.02f)}
            val knees=listOf(V3(-.15f,.085f,-.45f),V3(.15f,.085f,-.45f))
            val feet=knees.map{it+V3(0f,-.015f,-.442f)}
            rig(h,c,hands,feet,knees,elbows)
        }
        Movement.PallofPress->{
            val h=V3(0f,.88f,0f);val c=h+V3(0f,.505f,.06f)
            val hands=listOf(-1f,1f).map{side->V3(side*.035f,1.22f,.16f+.40f*p)}
            val elbows=listOf(-1f,1f).map{side->c+V3(side*(.26f-.10f*p),-.22f,.05f+.24f*p)}
            rig(h,c,hands,listOf(V3(-.18f,.07f,.04f),V3(.18f,.07f,.04f)),listOf(V3(-.18f,.50f,.14f),V3(.18f,.50f,.14f)),elbows)
        }
        Movement.SitUp->{
            val a=.06f+1.16f*p
            val h=V3(0f,.16f,-.05f);val c=h+V3(0f,sin(a),cos(a))*.51f
            val torsoAxis=(c-h).unit();val up=torsoAxis.cross(X).unit()
            val elbows=listOf(c-X*.28f+up*.06f,c+X*.28f+up*.06f)
            val hands=listOf(c-X*.10f+torsoAxis*.14f+up*.05f,c+X*.10f+torsoAxis*.14f+up*.05f)
            val knees=listOf(V3(-.16f,.47f,-.42f),V3(.16f,.47f,-.42f))
            val feet=listOf(V3(-.17f,.07f,-.68f),V3(.17f,.07f,-.68f))
            rig(h,c,hands,feet,knees,elbows).copy(head=c+torsoAxis*.24f)
        }
        Movement.FlutterKicks->{
            val cyc=sin(2f*PI.toFloat()*p)
            val h=V3(0f,.16f,-.05f);val c=h+V3(0f,.09f,sqrt(.51f*.51f-.09f*.09f))
            val aL=.30f+.16f*cyc;val aR=.30f-.16f*cyc
            val kL=h+V3(-.14f,.45f*sin(aL),-.45f*cos(aL));val kR=h+V3(.14f,.45f*sin(aR),-.45f*cos(aR))
            val fL=kL+V3(0f,.449f*sin(aL-.05f),-.449f*cos(aL-.05f))
            val fR=kR+V3(0f,.449f*sin(aR-.05f),-.449f*cos(aR-.05f))
            val hands=listOf(V3(-.30f,.085f,-.04f),V3(.30f,.085f,-.04f))
            val elbows=listOf(V3(-.28f,.11f,.22f),V3(.28f,.11f,.22f))
            rig(h,c,hands,listOf(fL,fR),listOf(kL,kR),elbows).copy(head=V3(0f,.14f,c.z+.24f))
        }
        Movement.KettlebellSwing->{
            val q=smoothStep(p)
            val hipDrive=smoothStep((q/.72f).coerceAtMost(1f))
            val h=V3(0f,.82f+.12f*hipDrive,-.285f*(1-hipDrive))
            val tilt=1.02f*(1-hipDrive)
            val c=h+V3(0f,cos(tilt),sin(tilt))*.51f
            val swing=-.38f+1.92f*q
            val handMid=c+V3(0f,-.548f*cos(swing),.548f*sin(swing))
            val hands=listOf(handMid-X*.05f,handMid+X*.05f)
            val elbows=listOf(-1f,1f).mapIndexed{i,side->val sh=c+X*(side*.25f);(sh+hands[i])*.5f+V3(side*.02f,-.02f,-.03f)}
            val knees=listOf(V3(-.29f,.49f,.09f-.04f*q),V3(.29f,.49f,.09f-.04f*q))
            rig(h,c,hands,listOf(V3(-.28f,.07f,.04f),V3(.28f,.07f,.04f)),knees,elbows)
        }
        Movement.JumpRope->{
            val cyc=sin(2f*PI.toFloat()*p);val cosC=cos(2f*PI.toFloat()*p)
            val hop=.075f*((1f-cosC)*.5f)
            val h=V3(0f,.94f+hop,0f);val c=h+Y*.51f
            val elbows=listOf(-1f,1f).map{side->c+V3(side*.27f,-.27f,-.02f)}
            val hands=listOf(-1f,1f).map{side->c+V3(side*.34f,-.38f+.03f*cyc,.20f+.03f*cosC)}
            val feet=listOf(V3(-.16f,.07f+hop,.04f),V3(.16f,.07f+hop,.04f))
            val knees=listOf(V3(-.16f,.50f+hop-.02f*(1f-hop/.075f),.09f),V3(.16f,.50f+hop-.02f*(1f-hop/.075f),.09f))
            rig(h,c,hands,feet,knees,elbows)
        }
        Movement.HighKnees->{
            val phaseL=if(p<.5f)sin(p*2*PI.toFloat()).pow(2) else 0f
            val phaseR=if(p>=.5f)sin((p-.5f)*2*PI.toFloat()).pow(2) else 0f
            val bounce=.04f*(phaseL+phaseR)
            val h=V3(0f,.94f+bounce,0f);val c=h+V3(0f,.508f,.04f)
            val kL=h+V3(-.15f,-.43f+.42f*phaseL,.06f+.30f*phaseL)
            val kR=h+V3(.15f,-.43f+.42f*phaseR,.06f+.30f*phaseR)
            val fL=kL+V3(0f,-.44f,.04f*(1-phaseL)-.05f*phaseL)
            val fR=kR+V3(0f,-.44f,.04f*(1-phaseR)-.05f*phaseR)
            val elbows=listOf(c+V3(-.28f,-.23f-.02f*phaseR,-.16f+.30f*phaseR),c+V3(.28f,-.23f-.02f*phaseL,-.16f+.30f*phaseL))
            val hands=listOf(elbows[0]+V3(0f,-.06f+.21f*phaseR,.27f-.03f*phaseR),elbows[1]+V3(0f,-.06f+.21f*phaseL,.27f-.03f*phaseL))
            rig(h,c,hands,listOf(fL,fR),listOf(kL,kR),elbows)
        }
        else->null
    }
}
internal fun demoPosition(e:Exercise,phase:Float):Float=exerciseSample(e,phase).position
internal fun demoPhase(e:Exercise,p:Float):Float {
    val spec=e.animationSpec() ?: return 0f
    val position=p.coerceIn(0f,1f)
    if(spec.motion==ExerciseMotion.Orbit)return position
    // Invert smoothstep for the eccentric segment, using a bounded binary search.
    if(spec.motion==ExerciseMotion.EccentricReset) {
        var lo=0f;var hi=1f
        repeat(20){val middle=(lo+hi)/2;if(smoothStep(middle)<position)lo=middle else hi=middle}
        return .72f*(lo+hi)/2
    }
    return acos(1-2*position)/(2*PI.toFloat())/(if(spec.alternating)2 else 1)
}
internal fun Exercise.staticHold()=animationSpec()?.motion==ExerciseMotion.Hold


internal const val WalkingLungeStride = .60f

private fun walkingLungePose(phase: Float): BodyPose {
    val strideTime = phase.coerceIn(0f,1f) * 2f
    val t = strideTime % 1f
    val lead = if (strideTime < 1f || strideTime >= 2f) 0 else 1
    val shift = WalkingLungeStride * t
    val step = (t / .75f).coerceAtMost(1f)
    val plant = smoothStep(step)
    val lower = sin(PI.toFloat() * ((t-.25f)/.75f).coerceIn(0f,1f)).pow(2)
    val hips = V3(0f,.91f-.235f*lower,.045f*lower)
    val chest = hips+V3(0f,.51f,.045f*lower)
    val feet = (0..1).map { i ->
        val x = if(i==0)-.17f else .17f
        if (i == lead) V3(x,.07f+.105f*sin(PI.toFloat()*step),WalkingLungeStride*(2f*plant-.5f)-shift)
        else V3(x,.07f,WalkingLungeStride*.5f-shift)
    }
    val hands = listOf(-1f,1f).map { side -> chest+V3(side*.275f,-.56f,.015f) }
    val elbows = listOf(-1f,1f).map { side -> chest+V3(side*.272f,-.29f,-.025f) }
    return rig(hips,chest,hands,feet,elbows=elbows).copy(footPitch=(0..1).map { if(it==lead) 0f else .75f*lower })
}

internal fun machineShoulderPivot(side: Float) = V3(side*.40f,1.49f,-.38f)

internal fun machineShoulderLever(side: Float, position: Float): V3 {
    val angle=-.46f+.82f*position
    return machineShoulderPivot(side)+V3(0f,.46f*sin(angle),.46f*cos(angle))
}

private fun burpeePose(position: Float): BodyPose {
    // Athletic burpee sequence: upright stand -> squat hand-plant -> hip-cleared sagittal step-back -> crisp plank/push-up dip.
    val t=position.coerceIn(0f,1f)
    fun ramp(from: Float,to: Float) = ((t-from)/(to-from)).coerceIn(0f,1f)
    fun blend(a:V3,b:V3,k:Float)=a*(1-k)+b*k
    val crouch=ramp(0f,.56f)
    val extend=ramp(.48f,.95f)
    val press=smoothStep(ramp(.86f,1f))
    val steps=listOf(ramp(.26f,.82f),ramp(.33f,.89f))
    val midStep=sin(PI.toFloat()*((steps[0]+steps[1])*.5f)).pow(2)
    val hipsBase=blend(blend(V3(0f,.94f,0f),V3(0f,.52f,-.15f),crouch), V3(0f,.41f-.04f*press,-.04f),extend)
    val hips=hipsBase+Y*(.19f*midStep)
    // Parameterize chest by torso angle so chest-to-hip length stays exact 0.51m (zero head velocity spike) and hands stay planted.
    val theta=(.04f*(1f-crouch)+1.30f*crouch)*(1f-extend)+(1.12f+.26f*press)*extend+.44f*midStep
    val chest=hips+V3(0f,.51f*cos(theta),.51f*sin(theta))
    val hands=listOf(-1f,1f).map{side->blend(V3(side*.26f,.89f,.02f),V3(side*.27f,.07f,.45f),crouch)}
    val feet=steps.mapIndexed { i, sc ->
        val x=if(i==0)-.16f else .16f
        V3(x,.07f+.12f*sin(PI.toFloat()*sc).pow(2),.035f-.905f*sc)
    }
    val kneeGuides=steps.mapIndexed { index, sc ->
        val side=if(index==0)-1f else 1f
        val socket=hips+X*(side*.15f)
        val leg=(feet[index]-socket).unit()
        val sagittal=leg.cross(X).unit()
        val outward=sagittal.cross(leg).unit()*side
        val turn=.16f*sin(PI.toFloat()*sc).pow(2)
        socket+(sagittal*cos(turn)+outward*sin(turn))*.45f
    }
    val elbows=listOf(-1f,1f).map { side ->
        val standEl=chest+V3(side*.265f,-.29f,-.025f)
        val crouchEl=chest+V3(side*.29f,-.16f,-.16f)
        val plankEl=chest+V3(side*(.29f+.06f*press),-.12f+.14f*press,-.14f-.16f*press)
        blend(blend(standEl,crouchEl,crouch),plankEl,extend)
    }
    return rig(hips,chest,hands,feet,knees=kneeGuides,elbows=elbows).copy(footPitch=steps.map { .92f*it })
}
