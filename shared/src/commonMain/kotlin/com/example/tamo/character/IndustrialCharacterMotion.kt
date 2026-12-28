package com.example.tamo.character

import com.example.tamo.ui.*
import kotlin.math.*

internal const val IndustrialBoneCount=12
internal val industrialParents=intArrayOf(1,-1,1,1,1,1,2,3,4,5,8,9)
internal val industrialPivots:List<V3> by lazy {
    val p=industrialRestPose
    listOf(p.head,p.hips,p.shoulder(0),p.shoulder(1),p.hips-X*.15f,p.hips+X*.15f,
        p.elbows[0],p.elbows[1],p.knees[0],p.knees[1],p.feet[0],p.feet[1])
}
internal val industrialPivotValues:FloatArray by lazy {industrialPivots.flatMap{listOf(it.x,it.y,it.z)}.toFloatArray()}

internal fun industrialSkinWeight(bone:Int,y:Float):Float {
    if(bone !in setOf(2,3,6,7,8,9))return 1f
    val pivot=industrialPivots[bone].y
    val t=((pivot+.020f-y)/.12f).coerceIn(0f,1f)
    return t*t*(3f-2f*t)
}
internal fun transformCharacterPoint(m:FloatArray,p:V3):V3=V3(
    m[0]*p.x+m[4]*p.y+m[8]*p.z+m[12],
    m[1]*p.x+m[5]*p.y+m[9]*p.z+m[13],
    m[2]*p.x+m[6]*p.y+m[10]*p.z+m[14])

private fun rotateAt(p:V3,x:Float=0f,z:Float=0f):FloatArray {
    val cx=cos(x);val sx=sin(x);val cz=cos(z);val sz=sin(z)
    return identityMatrix().also {m->
        m[0]=cz;m[1]=sz;m[4]=-sz*cx;m[5]=cz*cx;m[6]=sx;m[8]=sz*sx;m[9]=-cz*sx;m[10]=cx
        val q=transformCharacterPoint(m,p);m[12]=p.x-q.x;m[13]=p.y-q.y;m[14]=p.z-q.z
    }
}

/** Exact rest/posed endpoint alignment; no bone scale is introduced by IK. */
private fun alignSegment(restA:V3,restB:V3,a:V3,b:V3):FloatArray {
    val u=(restB-restA).unit();val v=(b-a).unit();val cross=u.cross(v)
    var qw=1+u.dot(v);var qx=cross.x;var qy=cross.y;var qz=cross.z
    if(qw<.00001f) {val axis=u.cross(if(abs(u.x)<.8f)X else Z).unit();qx=axis.x;qy=axis.y;qz=axis.z;qw=0f}
    val length=sqrt(qx*qx+qy*qy+qz*qz+qw*qw)
    qx/=length;qy/=length;qz/=length;qw/=length
    val m=identityMatrix()
    m[0]=1-2*(qy*qy+qz*qz);m[1]=2*(qx*qy+qz*qw);m[2]=2*(qx*qz-qy*qw)
    m[4]=2*(qx*qy-qz*qw);m[5]=1-2*(qx*qx+qz*qz);m[6]=2*(qy*qz+qx*qw)
    m[8]=2*(qx*qz+qy*qw);m[9]=2*(qy*qz-qx*qw);m[10]=1-2*(qx*qx+qy*qy)
    val rotated=transformCharacterPoint(m,restA)
    m[12]=a.x-rotated.x;m[13]=a.y-rotated.y;m[14]=a.z-rotated.z
    return m
}

/** Shared twelve-bone FK/IK rig. Stance feet stay at their bind contacts;
 * in-place locomotion lifts only the swing foot. Hip motion is solved above
 * the contacts instead of translating the shoes through the floor.
 */
internal class IndustrialCharacterAnimator {
    private var locomotion=0f
    private var run=0f
    private var gait=0f
    private val arms=FloatArray(8)
    fun sample(seconds:Float,delta:Float,motion:CharacterMotion,eventAge:Float,reduced:Boolean):FloatArray {
        val dt=delta.coerceIn(0f,.1f)
        val blend=if(reduced)1f else 1-exp(-dt/.10f)
        val twoPi = 2f * PI.toFloat()
        val moving=!reduced&&(motion==CharacterMotion.Walk||motion==CharacterMotion.Run)
        locomotion+=((if(moving)1f else 0f)-locomotion)*blend
        run+=((if(!reduced&&motion==CharacterMotion.Run)1f else 0f)-run)*blend
        if(!reduced)gait=(gait+dt*(1.25f+run*1.15f)*locomotion)%1f
        val breathe=if(reduced || motion!=CharacterMotion.Idle)0f else sin(seconds*twoPi/3.8f)*.0035f
        val celebration=if(!reduced&&motion==CharacterMotion.Celebrate&&eventAge in 0f..2.6f)sin(eventAge/2.6f*PI.toFloat()).pow(2) else 0f
        val acknowledge=if(!reduced&&eventAge in 0f.. .7f)sin(eventAge/.7f*PI.toFloat()).pow(2) else 0f
        val waveCycle=if(!reduced&&motion==CharacterMotion.Wave)sin(seconds*twoPi/3.0f*4f) else 0f
        val flexCycle=if(!reduced&&motion==CharacterMotion.Flex)(sin(seconds*twoPi/3.0f*2f)+1f)*0.5f else 0f
        val stretchCycle=if(!reduced&&motion==CharacterMotion.Stretch)sin(seconds*twoPi/3.2f) else 0f
        val jumpPhase=if(!reduced&&motion==CharacterMotion.Jump)((seconds/1.2f)%1f) else 0f
        val jumpAir=if(!reduced&&motion==CharacterMotion.Jump&&jumpPhase in 0.2f..0.7f)sin((jumpPhase-0.2f)/0.5f*PI.toFloat()).pow(1.05f) else 0f
        val ramp = motionEntryRamp(eventAge, 0.45f)
        val extraRootLift=when {
            reduced -> 0f
            motion==CharacterMotion.Flex -> flexCycle*.008f*ramp
            motion==CharacterMotion.Stretch -> (1f-abs(stretchCycle))*.010f*ramp
            motion==CharacterMotion.Jump -> jumpAir*.12f - (if(jumpAir==0f&&jumpPhase>0f)sin(jumpPhase*twoPi).coerceAtLeast(0f)*.015f else 0f)
            else -> 0f
        }
        val lift=breathe-.025f*locomotion+.007f*locomotion*abs(cos(gait*twoPi))+extraRootLift
        val rootLeanZ=when {
            reduced -> 0f
            moving -> sin(gait*twoPi)*.009f*locomotion
            motion==CharacterMotion.Stretch -> stretchCycle*.05f*ramp
            motion==CharacterMotion.Wave -> -.025f*ramp
            else -> 0f
        }
        val root=rotateAt(industrialRestPose.hips,run*.10f,rootLeanZ)
        root[13]+=lift
        val poses=Array(IndustrialBoneCount){identityMatrix()}
        poses[1]=root
        val headTilt=when {
            reduced -> 0f
            motion==CharacterMotion.Wave -> .055f*ramp
            motion==CharacterMotion.Stretch -> stretchCycle*.04f*ramp
            motion==CharacterMotion.Idle -> sin(seconds*twoPi/3.8f)*.025f
            else -> 0f
        }
        poses[0]=multiplyMatrix(root,rotateAt(industrialPivots[0],z=acknowledge*.035f+headTilt))
        for(i in 0..1) {
            val side=if(i==0)-1f else 1f
            val wave=sin((gait+i*.5f)*twoPi)
            val targets=when {
                reduced || moving || motion==CharacterMotion.Idle || motion==CharacterMotion.Celebrate ->
                    floatArrayOf(-wave*(.28f+run*.24f)*locomotion,side*(celebration*2.15f+acknowledge*.08f),-locomotion*(.10f+run*.50f),side*celebration*.16f)
                motion==CharacterMotion.Wave -> if(i==1) floatArrayOf(0f,1.95f*ramp,-.12f*ramp,(.22f+waveCycle*.38f)*ramp) else floatArrayOf(0f,-.08f*ramp,-.08f*ramp,0f)
                motion==CharacterMotion.Flex -> floatArrayOf(0f,side*(1.45f+flexCycle*.06f)*ramp,0f,side*(1.32f+flexCycle*.18f)*ramp)
                motion==CharacterMotion.Stretch -> floatArrayOf(0f,(side*2.14f+stretchCycle*.16f)*ramp,0f,-side*.12f*ramp)
                motion==CharacterMotion.Jump -> floatArrayOf(0f,side*(.12f+jumpAir*1.95f),-.12f,side*jumpAir*.15f)
                else -> floatArrayOf(0f,0f,0f,0f)
            }
            for(j in 0..3)arms[i*4+j]+=(targets[j]-arms[i*4+j])*blend
            poses[2+i]=multiplyMatrix(root,rotateAt(industrialPivots[2+i],arms[i*4],arms[i*4+1]))
            poses[6+i]=multiplyMatrix(poses[2+i],rotateAt(industrialPivots[6+i],arms[i*4+2],arms[i*4+3]))
            val phase=(gait+i*.5f)%1f
            val swing=if(phase<.5f)0f else sin((phase-.5f)*twoPi).pow(2)*locomotion
            val foot=if(!reduced&&motion==CharacterMotion.Jump&&jumpAir>0f) {
                val footSpread = if (jumpAir > 0.002f) side * .10f * jumpAir else 0f
                industrialRestPose.feet[i]+V3(footSpread,jumpAir*.12f,0f)
            } else {
                industrialRestPose.feet[i]+V3(0f,swing*(.075f+run*.065f),if(phase<.5f)0f else sin((phase-.5f)*4*PI.toFloat())*swing*(.10f+run*.06f))
            }
            val restHip=industrialPivots[4+i];val restKnee=industrialPivots[8+i];val restFoot=industrialPivots[10+i]
            val hip=transformCharacterPoint(root,restHip)
            val knee=joint(hip,foot,(restKnee-restHip).length(),(restFoot-restKnee).length(),Z)
            poses[4+i]=alignSegment(restHip,restKnee,hip,knee)
            poses[8+i]=alignSegment(restKnee,restFoot,knee,foot)
            poses[10+i]=rotateAt(restFoot,x=-swing*.09f).also{m->m[12]+=foot.x-restFoot.x;m[13]+=foot.y-restFoot.y;m[14]+=foot.z-restFoot.z}
        }
        return FloatArray(IndustrialBoneCount*16).also{result->poses.forEachIndexed{i,m->m.copyInto(result,i*16)}}
    }
}
