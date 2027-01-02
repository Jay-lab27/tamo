package com.example.tamo.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.*

/** Shared, offline athlete. The existing constant-length BodyPose is the rig;
 * cached local meshes and ring topology are deformed by its joint frames.
 * No file parsing, texture loading or renderer creation occurs during playback. */
internal object AthleteMaterials {
    val skin=Color(0xFF8E8E93)
    val shirt=Color(0xFF1A1A1D)
    val shorts=Color(0xFF121214)
    val hair=Color(0xFF41474A)
    val shoe=Color(0xFF161619)
    val sole=Color(0xFF585E63)
    val ink=Color(0xFF0D0D10)
    val seam=Color(0xFFD71921)
}

/** Same base surface and rig for the coach and the equipped companion. */
internal data class AthleteWardrobe(
    val skin:Color=AthleteMaterials.skin,val top:Color=AthleteMaterials.shirt,
    val bottom:Color=AthleteMaterials.shorts,val hair:Color=AthleteMaterials.hair,
    val shoe:Color=AthleteMaterials.shoe,val sole:Color=AthleteMaterials.sole,
    val ink:Color=AthleteMaterials.ink,val sleeveCoverage:Float=0f,
    val legCoverage:Float=.48f,val midriff:Boolean=true,val hairMode:String="auto",
    val skinning:Boolean=false,
)

private data class CircleVertex(val x:Float,val z:Float)
private object AthleteTopology {
    val normal=List(12){val t=it*2f*PI.toFloat()/12;CircleVertex(cos(t),sin(t))}
    val economical=List(8){val t=it*2f*PI.toFloat()/8;CircleVertex(cos(t),sin(t))}
}

internal data class AthleteRing(
    val center:V3,val axis:V3,val front:V3,val width:Float,val depth:Float=width,
    val zone:Int=0,val fraction:Float=0f,
)

/** Each pair of rings shares exactly the same boundary vertices and normals.
 * The elbow/knee bend is a short quadratic skin bridge, not two exposed capped
 * cylinders and a separate joint sphere. Normals include profile curvature. */
internal fun MeshBuilder.athleteLoft(
    rings:List<AthleteRing>,
    region:(AthleteRing,V3)->Muscle?={_,_->null},
    material:(AthleteRing,Muscle?)->Color,
    capStart:Boolean=false,capEnd:Boolean=false,
    blendMaterials:Boolean=false,
    sculpt:Boolean=false,
) {
    // Preserve separate central/lateral back regions at the economical tier.
    val circle=if(economical&&!sculpt)AthleteTopology.economical else AthleteTopology.normal
    val count=circle.size
    val fronts=rings.map{r->(r.front-r.axis*r.front.dot(r.axis)).unit()}
    val across=rings.indices.map{rings[it].axis.cross(fronts[it]).unit()}
    val points=Array(rings.size){r->Array(count){i->
        val offset=if(r%2==0)0f else if(economical).10f else .06f
        val angle=i*2*PI.toFloat()/count+offset
        val c=CircleVertex(cos(angle),sin(angle))
        val chest=if(sculpt)sin(((rings[r].fraction-.55f)/.45f).coerceIn(0f,1f)*PI.toFloat())*.018f*sin(abs(c.x)*PI.toFloat())*c.z.coerceAtLeast(0f) else 0f
        rings[r].center+across[r]*(c.x*rings[r].width)+fronts[r]*(c.z*rings[r].depth+chest)
    }}
    val normals=Array(rings.size){r->Array(count){i->
        val lo=(r-1).coerceAtLeast(0);val hi=(r+1).coerceAtMost(rings.lastIndex)
        val along=points[hi][i]-points[lo][i]
        val around=points[r][(i+1)%count]-points[r][(i+count-1)%count]
        val cross=along.cross(around)
        val squared=cross.dot(cross)
        val radial=points[r][i]-rings[r].center
        var n=if(squared>1e-16f)cross*(1f/sqrt(squared)) else radial.unit()
        if(n.dot(radial)<0f)n=n*-1f
        n
    }}
    // Adjacent quads share these exact vertex samples. Evaluate the anatomical
    // mask once per vertex instead of allocating four Pair/map pipelines per quad.
    val vertexTints=if(!blendMaterials)null else Array(rings.size){r->Array(count){i->
        val radial=(across[r]*circle[i].x+fronts[r]*circle[i].z).unit()
        material(rings[r],region(rings[r],radial))
    }}
    for(r in 0 until rings.lastIndex) {
      val station=rings[r].copy(fraction=(rings[r].fraction+rings[r+1].fraction)/2)
      for(i in 0 until count) {
        val next=(i+1)%count
        val radial=(across[r]*(circle[i].x+circle[next].x)+fronts[r]*(circle[i].z+circle[next].z)).unit()
        val muscle=region(station,radial)
        val colors=vertexTints?.let{listOf(it[r][i],it[r][next],it[r+1][next],it[r+1][i])}
        faces.add(Face(listOf(points[r][i],points[r][next],points[r+1][next],points[r+1][i]),material(station,muscle),muscle,
            listOf(normals[r][i],normals[r][next],normals[r+1][next],normals[r+1][i]),colors))
      }
    }
    if(capStart)faces.add(Face(points.first().reversed(),material(rings.first(),null),normals=List(count){rings.first().axis*-1f}))
    if(capEnd)faces.add(Face(points.last().toList(),material(rings.last(),null),normals=List(count){rings.last().axis}))
}

private data class LimbProfile(val t:Float,val radius:Float)
private val ArmUpper=listOf(0f to .085f,.16f to .087f,.30f to .080f,.45f to .077f,.72f to .062f,.88f to .054f).map{LimbProfile(it.first,it.second)}
private val ArmLower=listOf(.13f to .055f,.30f to .060f,.52f to .053f,.77f to .041f,1f to .034f).map{LimbProfile(it.first,it.second)}
private val LegUpper=listOf(0f to .117f,.15f to .124f,.35f to .117f,.46f to .110f,.50f to .107f,.70f to .084f,.87f to .068f).map{LimbProfile(it.first,it.second)}
private val LegLower=listOf(.14f to .073f,.30f to .081f,.49f to .074f,.71f to .056f,.88f to .041f,1f to .034f).map{LimbProfile(it.first,it.second)}

internal fun roundedLimbRings(a:V3,joint:V3,end:V3,front:V3,leg:Boolean,economical:Boolean):List<AthleteRing> {
    val upper=(joint-a).unit();val lower=(end-joint).unit()
    val first=if(leg)LegUpper else ArmUpper;val second=if(leg)LegLower else ArmLower
    val result=ArrayList<AthleteRing>(first.size+second.size+3)
    var transported=(front-upper*front.dot(upper)).let{if(it.length()>.001f)it.unit() else upper.cross(X).unit()}
    fun add(center:V3,axis:V3,radius:Float,zone:Int,f:Float) {
        val candidate=transported-axis*transported.dot(axis)
        transported=if(candidate.length()>.001f)candidate.unit() else axis.cross(X).unit()
        result.add(AthleteRing(center,axis,transported,radius*(if(leg).92f else .87f),zone=zone,fraction=f))
    }
    for(s in first)add(a+(joint-a)*s.t,upper,s.radius,0,s.t)
    val start=a+(joint-a)*first.last().t;val finish=joint+(end-joint)*second.first().t
    val steps=if(economical)2 else 4
    for(i in 1 until steps) {
        val t=i.toFloat()/steps;val u=1-t
        val center=start*(u*u)+joint*(2*u*t)+finish*(t*t)
        val tangent=((joint-start)*u+(finish-joint)*t).unit()
        add(center,tangent,if(leg).066f else .053f,1,t)
    }
    for(s in second)add(joint+(end-joint)*s.t,lower,s.radius,2,s.t)
    return result
}

private fun MeshBuilder.appendLocal(mesh:List<Face>,origin:V3,right:V3,up:V3,front:V3) {
    fun rotate(v:V3)=right*v.x+up*v.y+front*v.z
    for(f in mesh)faces.add(f.copy(vertices=f.vertices.map{origin+rotate(it)},normals=f.normals?.map{n->(right*(n.x/right.dot(right))+up*(n.y/up.dot(up))+front*(n.z/front.dot(front))).unit()}))
}

private fun MeshBuilder.softLine(a:V3,b:V3,radius:Float,color:Color) {
    val axis=(b-a).unit();val front=if(abs(axis.z)<.85f)Z else Y
    athleteLoft(listOf(AthleteRing(a,axis,front,radius),AthleteRing(b,axis,front,radius)),material={_,_->color},capStart=true,capEnd=true)
}

/** Cached head coordinates use X/Y/Z, independent of exercise or camera. */
private fun makeAthleteHead(economical:Boolean,male:Boolean=false,style:String="fade"):List<Face> =
    facetedReferenceHead(style,economical)

private fun makePonytail(economical:Boolean,resting:Boolean,prone:Boolean=false):List<Face> {
    val b=MeshBuilder(economical=economical)
    val centers=if(resting)listOf(V3(.105f,.062f,-.060f),V3(.16f,.072f,-.061f),V3(.23f,.025f,-.052f),V3(.28f,-.060f,-.040f),V3(.31f,-.145f,-.018f),V3(.315f,-.170f,-.003f),V3(.32f,-.185f,.010f))
    else if(prone)listOf(V3(0f,.075f,-.123f),V3(.050f,.095f,-.185f),V3(.160f,.030f,-.180f),V3(.235f,-.045f,-.100f),V3(.260f,-.130f,-.010f),V3(.250f,-.190f,.070f),V3(.230f,-.210f,.090f))
    else listOf(V3(0f,.075f,-.123f),V3(0f,.112f,-.177f),V3(0f,.062f,-.221f),V3(0f,-.045f,-.237f),V3(0f,-.159f,-.231f),V3(0f,-.249f,-.251f),V3(0f,-.265f,-.280f))
    val radii=if(resting)listOf(.026f,.046f,.052f,.047f,.031f,.018f,.005f) else listOf(.026f,.050f,.064f,.063f,.050f,.027f,.005f)
    val rings=centers.indices.map{i->
        val axis=(centers[(i+1).coerceAtMost(centers.lastIndex)]-centers[(i-1).coerceAtLeast(0)]).unit()
        AthleteRing(centers[i],axis,X,radii[i],radii[i]*.87f)
    }
    b.athleteLoft(rings,material={_,_->AthleteMaterials.hair},capStart=true,capEnd=true)
    b.ball(centers.first(),V3(.033f,.030f,.027f),Color(0xFF424247),rings=4,sides=8)
    return b.faces.toList()
}

private fun makeTrainer(economical:Boolean):List<Face> {
    val b=MeshBuilder(economical=economical)
    fun ring(y:Float,x:Float,z:Float,center:Float)=AthleteRing(V3(0f,y,center),Y,Z,x,z)
    b.athleteLoft(listOf(ring(-.070f,.053f,.114f,.045f),ring(-.063f,.063f,.128f,.045f),ring(-.043f,.064f,.128f,.045f),ring(-.036f,.060f,.123f,.045f)),material={_,_->AthleteMaterials.sole},capStart=true,capEnd=true)
    b.athleteLoft(listOf(ring(-.036f,.060f,.122f,.045f),ring(-.012f,.058f,.112f,.040f),ring(.016f,.050f,.083f,.017f),ring(.047f,.039f,.048f,-.008f)),material={_,_->AthleteMaterials.shoe},capEnd=true)
    for(i in 0..2) {
        val z=.053f+i*.021f;val y=.019f-i*.007f
        b.softLine(V3(-.030f,y,z),V3(.030f,y,z),.004f,AthleteMaterials.sole)
    }
    return b.faces.toList()
}

private object AthleteLocalMeshes {
    val head by lazy{makeAthleteHead(false)}
    val lowHead by lazy{makeAthleteHead(true)}
    val maleHead by lazy{makeAthleteHead(false,true)}
    val lowMaleHead by lazy{makeAthleteHead(true,true)}
    val cropHead by lazy{makeAthleteHead(false,true,"crop")}
    val lowCropHead by lazy{makeAthleteHead(true,true,"crop")}
    val sweptHead by lazy{makeAthleteHead(false,true,"swept")}
    val lowSweptHead by lazy{makeAthleteHead(true,true,"swept")}
    val additionalHeads by lazy{additionalHairModes.associateWith{makeAthleteHead(false,style=hairScalpMode(it))}}
    val additionalDetails by lazy{additionalHairModes.associateWith(::facetedHairDetails)}
    val referenceBob by lazy{facetedReferenceBob()}
    val ponytail by lazy{makePonytail(false,false)}
    val lowPonytail by lazy{makePonytail(true,false)}
    val restingPonytail by lazy{makePonytail(false,true)}
    val lowRestingPonytail by lazy{makePonytail(true,true)}
    val pronePonytail by lazy{makePonytail(false,false,true)}
    val lowPronePonytail by lazy{makePonytail(true,false,true)}
    val trainer by lazy{makeTrainer(false)}
    val lowTrainer by lazy{makeTrainer(true)}
}

private val BackedBenchExercises=setOf("Seated dumbbell shoulder press","Incline dumbbell curl","Pec deck fly")
private val BackedMachineMovements=setOf(Movement.ChestPress,Movement.LegPress,Movement.LegExtension,Movement.LegCurl,Movement.ShoulderPress,Movement.HackSquat)
private val SupineFootMovements=setOf(Movement.Bench,Movement.Bridge,Movement.LyingExtension,Movement.Crunch,Movement.ReverseCrunch,Movement.DeadBug,Movement.HollowHold,Movement.SlidingCurl,Movement.FloorPress,Movement.LegRaise,Movement.BicycleCrunch,Movement.RussianTwist)
internal fun athleteHasBackrest(e:Exercise)=e.name in BackedBenchExercises || e.equipment=="Machine"&&e.animationSpec()?.movement in BackedMachineMovements

private fun MeshBuilder.posedPonytail(origin:V3,right:V3,up:V3,front:V3,backrest:Boolean,size:Float=1f) {
    if(size<=.001f)return
    val upright=if(economical)AthleteLocalMeshes.lowPonytail else AthleteLocalMeshes.ponytail
    val resting=if(backrest)1f else smoothStep((front.y-.25f)/.40f)
    val prone=smoothStep((-front.y-.20f)/.55f)
    val weight=max(resting,prone)
    val destination=if(resting>0f) {
        if(economical)AthleteLocalMeshes.lowRestingPonytail else AthleteLocalMeshes.restingPonytail
    } else if(economical)AthleteLocalMeshes.lowPronePonytail else AthleteLocalMeshes.pronePonytail
    if(size>=.999f&&weight<=0f){appendLocal(upright,origin,right,up,front);return}
    if(size>=.999f&&weight>=1f){appendLocal(destination,origin,right,up,front);return}
    fun rotate(v:V3)=right*v.x+up*v.y+front*v.z
    val anchor=V3(0f,.075f,-.08f)
    for(i in upright.indices) {
        val a=upright[i];val b=destination[i]
        faces.add(a.copy(vertices=a.vertices.indices.map{j->val v=a.vertices[j]*(1-weight)+b.vertices[j]*weight;origin+rotate(anchor+(v-anchor)*size)},
            normals=a.normals?.let{n->n.indices.map{j->val nn=n[j]*(1-weight)+(b.normals?.get(j) ?: n[j])*weight;rotate(if(nn.length()>.0001f)nn.unit() else n[j])}}))
    }
}

internal fun MeshBuilder.roundedTrainer(ankle:V3,forward:V3,up:V3,soleOffset:Float=.052f) {
    appendLocal(if(economical)AthleteLocalMeshes.lowTrainer else AthleteLocalMeshes.trainer,
        ankle+up*(.052f-soleOffset),up.cross(forward).unit(),up,forward)
}

private fun torsoRegion(h:Float,front:Float,lateral:Float):Muscle?=when {
    h<.15f->if(front>.45f)Muscle.HipFlexors else if(front<-.2f)Muscle.Glutes else null
    front>.40f&&h>=.60f&&lateral<.9f->Muscle.Pectorals
    front>.45f&&h<.60f&&lateral<.65f->Muscle.Abs
    front>-.25f&&lateral>.65f&&h<.46f->Muscle.Obliques
    front>-.15f&&lateral>.85f&&h in .46f.. .74f->Muscle.Serratus
    front<-.3f&&h<.46f&&lateral<.40f->Muscle.Erectors
    front<-.25f&&h in .30f.. .74f&&lateral>.30f->Muscle.Lats
    front<-.18f&&h in .60f.. .90f&&lateral>.85f->Muscle.RotatorCuff
    front<-.25f&&h in .74f.. .90f&&lateral>.25f->Muscle.Rhomboids
    front<-.25f&&h in .46f.. .90f->Muscle.MidLowerTraps
    front<-.15f&&h>=.90f->Muscle.UpperTraps
    else->null
}

/** Skin contact is offset from the wrist joint; the rig endpoint itself remains
 * stable for equipment and IK. Ease a lifting palm out of its contact frame. */
internal fun athletePalmCenter(e:Exercise,pose:BodyPose,i:Int,hand:HandBasis=handBasis(e,pose,i)):V3 {
    var center=pose.hands[i]+hand.along*.012f
    val spec=e.animationSpec() ?: return center
    if(spec.grip!=ExerciseGrip.Open)return center
    val wrist=pose.hands[i]
    when {
        wrist.y<.14f->{val weight=smoothStep((.14f-wrist.y)/.05f);center+=Y*((.024f-center.y)*weight)}
        e.name=="Incline push-up"->center=center.copy(y=.38f+.024f)
        e.name=="Wall push-up"->center=center.copy(z=.53f-.025f-.024f)
        spec.movement==Movement.CalfStretch->center=center.copy(z=.71f-.025f-.024f)
        abs(wrist.x)>.60f&&spec.movement in setOf(Movement.LegSwing,Movement.SingleCalf,Movement.QuadStretch)->center=center.copy(x=sign(wrist.x)*(.75f-.025f-.024f))
    }
    return center
}

internal fun buildRoundedExerciseAthlete(b:MeshBuilder,e:Exercise,pose:BodyPose,p:Float,axis:V3,front:V3,highlight:Boolean,athlete:ExerciseAthleteVariant=ExerciseAthleteVariant.Female,athleteBlend:Float=if(athlete==ExerciseAthleteVariant.Male)1f else 0f,wardrobe:AthleteWardrobe=AthleteWardrobe(),anatomyOnly:Boolean=false) {
    if(!wardrobe.skinning) {
        appendBlenderExerciseAthlete(b,e,pose,p,axis,front,highlight,anatomyOnly,athlete,athleteBlend)
        return
    }
    val male=athleteBlend.coerceIn(0f,1f)
    val begin=b.faces.size
    val skin=if(wardrobe.skinning)wardrobe.skin else lerp(Color(0xFFADB2B5),Color(0xFF585E62),male)
    val targets=muscleTargetsFor(e.name)
    fun target(m:Muscle?,base:Color)=if(!highlight)base else when(targets?.role(m)){MuscleRole.Primary->PrimaryMuscleColor;MuscleRole.Supporting->SupportingMuscleColor;else->base}
    fun finish(start:Int,bone:Int,group:Int=0,recolor:Boolean=false) {
        if(!wardrobe.skinning&&!recolor)return
        fun color(c:Color)=when(c) {
            AthleteMaterials.skin->skin;AthleteMaterials.shirt->wardrobe.top;AthleteMaterials.shorts->wardrobe.bottom
            AthleteMaterials.hair->wardrobe.hair;AthleteMaterials.shoe->wardrobe.shoe;AthleteMaterials.sole->wardrobe.sole;AthleteMaterials.ink->wardrobe.ink;else->c
        }
        for(i in start until b.faces.size) {val f=b.faces[i];b.faces[i]=f.copy(color=if(recolor)color(f.color) else f.color,vertexColors=if(recolor)f.vertexColors?.map(::color) else f.vertexColors,attachment=if(wardrobe.skinning)bone else f.attachment,group=group)}
    }
    var start=b.faces.size
    val torso=listOf(Triple(-.11f,.196f,.126f),Triple(0f,.218f,.137f),Triple(.155f,.203f,.130f),Triple(.17f,.202f,.132f),Triple(.31f,.182f,.123f),Triple(.46f,.185f,.127f),Triple(.50f,.193f,.130f),Triple(.53f,.200f,.133f),Triple(.56f,.206f,.135f),Triple(.60f,.214f,.137f),Triple(.74f,.239f,.139f),Triple(.89f,.243f,.120f),Triple(1f,.207f,.083f),Triple(1.065f,.063f,.061f)).map{(h,w,d)->
        val femaleWidth=if(h<.20f)1.04f else if(h<.60f).90f else .99f
        val maleWidth=if(h<.20f).96f else if(h<.60f).96f else 1.08f
        val width=w*(femaleWidth+(maleWidth-femaleWidth)*male)
        AthleteRing(pose.hips+axis*(h*.51f)+front*(pose.spineCurve*sin(PI.toFloat()*h.coerceIn(0f,1f))),axis,front,width,d,fraction=h)
    }
    fun torsoMaterial(h:Float):Color=when {
        h<.155f->wardrobe.bottom
        h<.17f->AthleteMaterials.seam
        h in .50f.. .56f&&wardrobe.midriff->wardrobe.top
        h<.50f&&wardrobe.midriff->lerp(skin,wardrobe.top,male)
        else->wardrobe.top
    }
    b.athleteLoft(torso,{r,v->torsoRegion(r.fraction,v.dot(front),abs(v.dot(pose.right)))},{r,m->target(m,torsoMaterial(r.fraction))},capStart=true,blendMaterials=highlight,sculpt=true)
    b.athleteLoft(listOf(AthleteRing(pose.shoulders+axis*.028f,axis,front,.057f),AthleteRing(pose.head-axis*.108f,axis,front,.054f)),material={_,_->skin})
    finish(start,1)
    val headUp=(axis*cos(pose.headPitch)+front*sin(pose.headPitch)).unit()
    val headFront=(front*cos(pose.headPitch)-axis*sin(pose.headPitch)).unit()
    val headOrigin=pose.head-headUp*.03f-headFront*(.045f*smoothStep((front.y-.25f)/.6f))
    start=b.faces.size
    val head=when(wardrobe.hairMode) {
        "crop"->if(b.economical)AthleteLocalMeshes.lowCropHead else AthleteLocalMeshes.cropHead
        "swept"->if(b.economical)AthleteLocalMeshes.lowSweptHead else AthleteLocalMeshes.sweptHead
        in additionalHairModes->AthleteLocalMeshes.additionalHeads.getValue(wardrobe.hairMode)
        else->if(b.economical)AthleteLocalMeshes.lowMaleHead else AthleteLocalMeshes.maleHead
    }
    b.appendLocal(head,headOrigin,pose.right*(.86f+.08f*male),headUp*.94f,headFront*.94f)
    finish(start,0,recolor=true)
    start=b.faces.size
    val hairMode=if(wardrobe.hairMode=="auto")"reference" else wardrobe.hairMode
    if(hairMode in additionalHairModes)
        b.appendLocal(AthleteLocalMeshes.additionalDetails.getValue(hairMode),headOrigin,
            pose.right*(.86f+.08f*male),headUp*.94f,headFront*.94f)
    if(hairMode=="ponytail")b.posedPonytail(pose.head,pose.right,headUp,headFront,athleteHasBackrest(e),if(wardrobe.hairMode=="auto")1f-male else 1f)
    if(hairMode=="bun")b.ball(pose.head-headFront*.145f+headUp*.08f,V3(.061f,.065f,.055f),AthleteMaterials.hair,headUp,headFront,rings=5,sides=12)
    if(hairMode=="bob"||hairMode=="reference"&&male<.999f) {
        val size=if(hairMode=="reference")1f-male else 1f
        val supported=athleteHasBackrest(e)||front.y>.25f
        b.appendLocal(AthleteLocalMeshes.referenceBob,headOrigin,pose.right*size,headUp*size,headFront*(size*if(supported).45f else size))
    }
    if(hairMode=="long") {
        val length=if(hairMode=="long").21f else .10f
        val size=if(hairMode=="reference")1f-male else 1f
        val supported=athleteHasBackrest(e)||front.y>.25f
        b.ball(pose.head-headFront*(if(supported).025f else .075f)-headUp*(length+.03f),V3(.117f,length+.065f,if(supported).075f else .087f)*size,AthleteMaterials.hair,headUp,headFront,rings=3,sides=8)
    }
    finish(start,0,1,recolor=true)
    for(i in 0..1) {
        val side=if(i==0)-1f else 1f;val shoulder=pose.shoulder(i);val hip=pose.hips+pose.right*(side*pose.hipWidth)
        val upper=(pose.elbows[i]-shoulder).unit();val lower=(pose.hands[i]-pose.elbows[i]).unit()
        val bend=lower-upper*lower.dot(upper)
        val hint=if(bend.length()>.025f)bend.unit() else front
        val projected=hint-upper*hint.dot(upper)
        val armFront=if(projected.length()>.001f)projected.unit() else upper.cross(pose.right).unit()
        start=b.faces.size
        b.referenceDeltoid(shoulder+upper*.020f,V3(.073f,.074f,.071f),axis,front,{radial->when {
            radial.dot(pose.right)*side>.55f&&abs(radial.dot(front))<.70f->Muscle.SideDelts
            radial.dot(front)>.35f->Muscle.FrontDelts
            radial.dot(front)<-.35f->Muscle.RearDelts
            radial.dot(pose.right)*side>.1f->Muscle.SideDelts
            else->null
        }},{target(it,skin)})
        b.athleteLoft(roundedLimbRings(shoulder,pose.elbows[i],pose.hands[i],armFront,false,b.economical),{r,v->
            when {
                r.zone==0&&r.fraction<.15f->when {v.dot(front)>.45f->Muscle.FrontDelts;v.dot(front)<-.4f->Muscle.RearDelts;else->Muscle.SideDelts}
                r.zone==0&&r.fraction>.18f->when{v.dot(armFront)>.45f->Muscle.Biceps;v.dot(armFront)<-.2f->Muscle.Triceps;r.fraction>.55f->Muscle.Brachialis;else->null}
                r.zone==2&&r.fraction<.90f->if(v.dot(pose.right)*side>.40f&&r.fraction<.55f)Muscle.Brachioradialis else if(v.dot(r.front)>.1f)Muscle.ForearmFlexors else null
                else->null
            }
        },{r,m->target(m,if(wardrobe.sleeveCoverage>=.99f || r.zone==0&&r.fraction<wardrobe.sleeveCoverage)wardrobe.top else if(r.zone==1)lerp(skin,Color.Black,.16f) else skin)},blendMaterials=highlight)
        if(wardrobe.skinning)for(j in start until b.faces.size) {val f=b.faces[j];val bone=if(f.vertices.sumOf{it.y.toDouble()}/f.vertices.size>pose.elbows[i].y+.015f)2+i else 6+i;b.faces[j]=f.copy(attachment=bone)}
        start=b.faces.size
        val hand=handBasis(e,pose,i)
        val palmCenter=athletePalmCenter(e,pose,i,hand)
        if((palmCenter-pose.hands[i]-hand.along*.012f).length()>.008f)b.softLine(pose.hands[i],palmCenter,.024f,skin)
        b.ball(palmCenter,V3(.041f,.050f,.024f),skin,hand.along,hand.palm,rings=5,sides=if(b.economical)8 else 10)
        val thumbDirection=(hand.along*.65f+hand.across*(side*.76f)).unit()
        b.ball(palmCenter+hand.across*(side*.033f)+hand.palm*.006f,V3(.017f,.031f,.017f),skin,thumbDirection,hand.palm,rings=4,sides=8)
        finish(start,6+i)
        val thighDirection=(pose.knees[i]-hip).unit()
        val thighFront=limbAnterior(thighDirection,axis,front)
        val thighLateral=(pose.right-thighDirection*pose.right.dot(thighDirection)).unit()
        val legRings=roundedLimbRings(hip,pose.knees[i],pose.feet[i],thighFront,true,b.economical)
        start=b.faces.size
        b.athleteLoft(legRings,{r,v->when {
            r.zone==0&&r.fraction<.12f->if(v.dot(front)<-.1f)Muscle.Glutes else null
            r.zone==0&&r.fraction<.90f->when{v.dot(thighLateral)*side<-.65f&&r.fraction<.78f->Muscle.Adductors;v.dot(thighFront)>.05f->Muscle.Quads;else->Muscle.Hamstrings}
            r.zone==2&&v.dot(limbAnterior((pose.feet[i]-pose.knees[i]).unit(),axis,front))<-.1f->if(r.fraction<.55f)Muscle.Gastrocnemius else if(r.fraction<.90f)Muscle.Soleus else null
            r.zone==2&&r.fraction in .10f.. .79f&&v.dot(limbAnterior((pose.feet[i]-pose.knees[i]).unit(),axis,front))>.1f->Muscle.TibialisAnterior
            else->null
        }},{r,m->target(m,if(wardrobe.legCoverage>=.99f || r.zone==0&&r.fraction<wardrobe.legCoverage)wardrobe.bottom else if(r.zone==1)lerp(skin,Color.Black,.16f) else skin)},blendMaterials=highlight)
        if(wardrobe.skinning)for(j in start until b.faces.size) {val f=b.faces[j];val bone=if(f.vertices.sumOf{it.y.toDouble()}/f.vertices.size>pose.knees[i].y+.015f)4+i else 8+i;b.faces[j]=f.copy(attachment=bone)}
        start=b.faces.size
        val movement=e.animationSpec()?.movement
        when {
            movement==Movement.SingleCalf&&i==0 || movement in setOf(Movement.CalfRaise,Movement.SeatedCalf)-> {
                val foot=calfFootRig(movement==Movement.SeatedCalf,p,side);val forward=(foot.toe-foot.heel).unit()
                b.roundedTrainer(foot.ankle,forward,forward.cross(X).unit())
            }
            movement==Movement.Lunge&&i==1->{val foot=lungeFootRig(p);val forward=(foot.toe-foot.heel).unit();b.roundedTrainer(foot.ankle,forward,forward.cross(X).unit())}
            movement==Movement.SledLegPress->b.roundedTrainer(pose.feet[i],V3(0f,.7071068f,-.7071068f),V3(0f,-.7071068f,-.7071068f),.043f)
            movement==Movement.LegPress->b.roundedTrainer(pose.feet[i],Y,Z*-1f)
            e.name=="Sumo deadlift"->{val yaw=side*.35f;b.roundedTrainer(pose.feet[i],V3(sin(yaw),0f,cos(yaw)),Y)}
            movement==Movement.HamstringStretch->b.roundedTrainer(pose.feet[i],Y,Z)
            movement in SupineFootMovements || e.name in setOf("Dumbbell chest fly","Incline dumbbell chest fly","Inverted row")-> {
                val shin=(pose.feet[i]-pose.knees[i]).unit()
                val neutral=limbAnterior(shin,axis,front)
                // A raised foot follows the shin's neutral ankle frame. Ease
                // toward a flat, outward-facing sole as it reaches the floor.
                val planted=smoothStep((.14f-pose.feet[i].y)/.05f)
                val forward=(neutral*(1-planted)-Z*planted).unit()
                b.roundedTrainer(pose.feet[i],forward,pose.right.cross(forward).unit())
            }
            else->{val forward=if(movement==Movement.QuadStretch&&i==1)(pose.feet[i]-pose.knees[i]).unit() else Z;b.roundedTrainer(pose.feet[i],forward,forward.cross(X).unit())}
        }
        finish(start,10+i,recolor=true)
    }
    b.finishFacetedReference(begin,e,pose,axis,front,highlight,wardrobe.skinning)
}
