package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalLayoutDirection
import com.example.tamo.character.rememberRenderVisibility
import com.example.tamo.character.RenderFramePacer
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.conflate

/** Small original 3D mannequin renderer. Meshes, lighting and projection stay
 * local; no remote videos, proprietary gym-app assets or runtime engine. */
internal data class V3(val x: Float,val y: Float,val z: Float) {
    operator fun plus(b: V3)=V3(x+b.x,y+b.y,z+b.z)
    operator fun minus(b: V3)=V3(x-b.x,y-b.y,z-b.z)
    operator fun times(v: Float)=V3(x*v,y*v,z*v)
    fun dot(b: V3)=x*b.x+y*b.y+z*b.z
    fun cross(b: V3)=V3(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x)
    fun length()=sqrt(dot(this))
    fun unit()=this*(1f/length().coerceAtLeast(.0001f))
}
internal val X=V3(1f,0f,0f)
internal val Y=V3(0f,1f,0f)
internal val Z=V3(0f,0f,1f)
internal val PrimaryMuscleColor=Color(0xFFE31B23)
internal val SupportingMuscleColor=Color(0xFFB02C30)
internal class Face(var vertices: List<V3>,var color: Color,var muscle: Muscle? = null,var normals:List<V3>?=null,var vertexColors:List<Color>?=null,var attachment:Int=-1,var group:Int=0,var technical:Boolean=false) {
    fun update(v: List<V3>, c: Color, m: Muscle? = null, n: List<V3>? = null, vc: List<Color>? = null, a: Int = -1, g: Int = 0, t: Boolean = false): Face {
        vertices = v; color = c; muscle = m; normals = n; vertexColors = vc; attachment = a; group = g; technical = t
        return this
    }
    fun copy(vertices: List<V3> = this.vertices, color: Color = this.color, muscle: Muscle? = this.muscle, normals: List<V3>? = this.normals, vertexColors: List<Color>? = this.vertexColors, attachment: Int = this.attachment, group: Int = this.group, technical: Boolean = this.technical): Face {
        return Face(vertices, color, muscle, normals, vertexColors, attachment, group, technical)
    }
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Face) return false
        return vertices == other.vertices &&
            color == other.color &&
            muscle == other.muscle &&
            normals == other.normals &&
            vertexColors == other.vertexColors &&
            attachment == other.attachment &&
            group == other.group &&
            technical == other.technical
    }
    override fun hashCode(): Int {
        var result = vertices.hashCode()
        result = 31 * result + color.hashCode()
        result = 31 * result + (muscle?.hashCode() ?: 0)
        result = 31 * result + (normals?.hashCode() ?: 0)
        result = 31 * result + (vertexColors?.hashCode() ?: 0)
        result = 31 * result + attachment
        result = 31 * result + group
        result = 31 * result + technical.hashCode()
        return result
    }
}
internal fun polygonNormal(vertices:List<V3>):V3 {
    for(i in 1 until vertices.lastIndex) {
        val normal=(vertices[i]-vertices[0]).cross(vertices[i+1]-vertices[0])
        val squared=normal.dot(normal)
        if(squared>1e-20f)return normal*(1f/sqrt(squared))
    }
    return Y
}
internal data class BodyPose(
    val hips: V3,val shoulders: V3,val head: V3,
    val elbows: List<V3>,val hands: List<V3>,val knees: List<V3>,val feet: List<V3>,
    val hipWidth: Float=.15f,val shoulderWidth: Float=.25f,
    val shoulderLift:Float=0f,val right:V3=X,
    val spineCurve:Float=0f,val headPitch:Float=0f,
    val pelvisPitch:Float=0f,val footPitch:List<Float>?=null,
)
internal fun BodyPose.shoulder(i:Int)=shoulders+right*(if(i==0)-shoulderWidth else shoulderWidth)+Y*shoulderLift
private fun mix(a: V3,b: V3,t: Float)=a*(1-t)+b*t
internal data class LandmineRig(val anchor:V3,val direction:V3,val grip:V3,val tip:V3,val plate:V3)
internal fun landmineRig(p:Float):LandmineRig {
    val anchor=V3(0f,.05f,-1.24f);val angle=.355f+.135f*p
    val direction=V3(0f,sin(angle),cos(angle))
    return LandmineRig(anchor,direction,anchor+direction*1.48f,anchor+direction*1.85f,anchor+direction*1.70f)
}
internal data class CalfFootRig(val toe:V3,val ankle:V3,val heel:V3)
internal fun lungeFootRig(p:Float):CalfFootRig {
    val step=smoothStep(p/.30f);val a=.7f*step
    val toe=V3(.15f,.055f+.10f*sin(PI.toFloat()*step),.20f-.84f*step)
    fun rotated(y:Float,z:Float)=V3(0f,y*cos(a)-z*sin(a),y*sin(a)+z*cos(a))
    return CalfFootRig(toe,toe+rotated(.015f,-.16f),toe+rotated(-.003f,-.22f))
}
internal fun calfFootRig(seated:Boolean,p:Float,side:Float):CalfFootRig {
    val toe=V3(side*.18f,if(seated).145f else .055f,if(seated).56f else .20f)
    val a=.55f*p
    fun rotated(y:Float,z:Float)=V3(0f,y*cos(a)-z*sin(a),y*sin(a)+z*cos(a))
    return CalfFootRig(toe,toe+rotated(if(seated)-.025f else .015f,-.16f),toe+rotated(if(seated)-.045f else -.003f,-.22f))
}
internal fun joint(a: V3,b: V3,l1: Float,l2: Float,bend: V3): V3 {
    val axis=(b-a).unit();val d=(b-a).length().coerceIn(.001f,l1+l2-.00001f)
    val along=((l1*l1-l2*l2+d*d)/(2*d)).coerceIn(0f,l1)
    val preferred=bend-axis*axis.dot(bend)
    val side=if(preferred.length()>.0001f)preferred.unit() else axis.cross(if(abs(axis.x)<.8f)X else Z).unit()
    return a+axis*along+side*sqrt((l1*l1-along*along).coerceAtLeast(0f))
}
internal fun poseFor(e: Exercise,p: Float,cyclePhase:Float?=null): BodyPose {
    if (!e.custom) TrainingVariationCatalog.find(e.name)?.let { v ->
        return poseFor(DemoExercises.first { it.name == v.base }, p)
    }
    expandedPose(e,p,cyclePhase)?.let{return it}
    val m=requireNotNull(guideFor(e.name)){"No authored demonstration: ${e.name}"}.movement
    var hips=V3(0f,.94f,0f);var shoulders=V3(0f,1.45f,0f);var head=V3(0f,1.7f,0f)
    var feet=listOf(V3(-.18f,.07f,.04f),V3(.18f,.07f,.04f))
    var hands=listOf(V3(-.34f,.86f,.04f),V3(.34f,.86f,.04f))
    var armBend=V3(0f,0f,-1f);var legBend=Z
    var knees: List<V3>?=null
    var fixedElbows: List<V3>?=null
    when(m) {
        Movement.Squat -> {
            val front = e.name=="Barbell front squat"
            hips=V3(0f,.94f-(if(front).44f else .43f)*p,-(if(front).13f else .22f)*p)
            shoulders=V3(0f,1.45f-(if(front).43f else .38f)*p,(if(front).06f else .15f)*p)
            val sqAxis=(shoulders-hips).unit();val sqFwd=X.cross(sqAxis).unit()
            hands=if(front)listOf(-1f,1f).map{side->shoulders+X*(side*.22f)-sqAxis*.01f+sqFwd*.128f}
            else if(e.equipment in setOf("Barbell","Smith machine"))listOf(V3(-.40f,shoulders.y+.02f,shoulders.z-.11f),V3(.40f,shoulders.y+.02f,shoulders.z-.11f))
            else listOf(V3(-.13f,shoulders.y-.15f,shoulders.z+.35f),V3(.13f,shoulders.y-.15f,shoulders.z+.35f))
            if(front)fixedElbows=listOf(-1f,1f).map{side->shoulders+X*(side*.25f)-sqAxis*.06f+sqFwd*.29f}
            else if(e.equipment in setOf("Barbell","Smith machine")){fixedElbows=listOf(V3(-.37f,shoulders.y-.21f,shoulders.z-.14f),V3(.37f,shoulders.y-.21f,shoulders.z-.14f));armBend=V3(0f,-1f,-.35f)}
            if(e.equipment=="Smith machine"){shoulders=V3(0f,shoulders.y,0f);hands=hands.map{V3(it.x,it.y,-.11f)};fixedElbows=fixedElbows?.map{V3(it.x,it.y,-.14f)}}
        }
        Movement.PushUp,Movement.Plank,Movement.Pike -> {
            val h=if(m==Movement.Plank).25f else .27f*p
            hips=V3(0f,if(m==Movement.Pike).98f else .382f-h*.55f,-.04f)
            shoulders=V3(0f,if(m==Movement.Pike).66f-.20f*p else .64f-h,.64f)
            feet=listOf(V3(-.1f,.07f,-.86f),V3(.1f,.07f,-.86f))
            val handY=if(e.name=="Incline push-up").43f else .06f
            if(e.name=="Incline push-up") {hips+=Y*.15f;shoulders+=Y*.35f}
            hands=listOf(V3(-.32f,handY,.65f),V3(.32f,handY,.65f));armBend=V3(0f,0f,-1f)
            if(m==Movement.Plank) {
                hands=listOf(V3(-.24f,.06f,.99f),V3(.24f,.06f,.99f))
                fixedElbows=listOf(V3(-.24f,.09f,.70f),V3(.24f,.09f,.70f))
            }
            if(e.name=="Knee push-up") {
                knees=listOf(V3(-.13f,.06f,-.36f),V3(.13f,.06f,-.36f))
                feet=listOf(V3(-.13f,.29f,-.70f),V3(.13f,.29f,-.70f))
            } else knees=feet.mapIndexed{i,f->mix(hips+X*(if(i==0)-.15f else .15f),f,.5f)}
        }
        Movement.Bench -> {
            val incline=e.name.startsWith("Incline")
            val decline=e.name.startsWith("Decline")
            val tilt=when{incline->.6109f;decline->-.2793f;else->0f}
            hips=V3(0f,when{incline->.48f;decline->.56f;else->.51f},-.22f)
            shoulders=if(!incline&&!decline)V3(0f,.55f,.45f) else hips+V3(0f,sin(tilt),cos(tilt))*.51f
            knees=when {
                incline->listOf(V3(-.18f,.45f,-.62f),V3(.18f,.45f,-.62f))
                decline->listOf(V3(-.18f,.52f,-.64f),V3(.18f,.52f,-.64f))
                else->listOf(V3(-.18f,.42f,-.63f),V3(.18f,.42f,-.63f))
            }
            feet=when {
                incline->listOf(V3(-.22f,.07f,-.68f),V3(.22f,.07f,-.68f))
                decline->listOf(V3(-.20f,.18f,-.86f),V3(.20f,.18f,-.86f))
                else->listOf(V3(-.22f,.07f,-.66f),V3(.22f,.07f,-.66f))
            }
            val grip=if(e.name.startsWith("Close-grip")) .22f else .37f
            hands=listOf(V3(-grip,1.17f-.40f*p,.48f),V3(grip,1.17f-.40f*p,.48f));armBend=V3(0f,-1f,-.5f)
        }
        Movement.ShoulderPress -> {
            val seated=e.name.startsWith("Seated");val shift=if(seated)-.37f else 0f
            if(seated){hips+=Y*shift;shoulders+=Y*shift;knees=listOf(V3(-.16f,.53f,.40f),V3(.16f,.53f,.40f));feet=listOf(V3(-.18f,.07f,.38f),V3(.18f,.07f,.38f))}
            hands=listOf(V3(-.39f+.08f*p,1.28f+.75f*p+shift,.10f*(1-p)),V3(.39f-.08f*p,1.28f+.75f*p+shift,.10f*(1-p)))
            armBend=if(e.equipment=="Barbell")V3(0f,-1f,.55f) else V3(0f,-1f,-.3f)
        }
        Movement.Curl -> {
            val curl=-PI.toFloat()/2+p*2.45f
            fixedElbows=listOf(V3(-.31f,1.14f,.03f),V3(.31f,1.14f,.03f))
            hands=fixedElbows.map{it+V3(0f,sin(curl)*.28f,cos(curl)*.28f)}
            if(e.name in setOf("Concentration curl","EZ-bar preacher curl","Incline dumbbell curl")) {
                hips=V3(0f,.57f,0f);shoulders=V3(0f,1.08f,if(e.name=="Concentration curl").12f else -.08f)
                val conc=e.name=="Concentration curl"
                knees=listOf(V3(if(conc)-.35f else -.24f,.51f,if(conc).37f else .38f),V3(if(conc).35f else .24f,.51f,if(conc).37f else .38f));feet=listOf(V3(if(conc)-.37f else -.26f,.07f,.35f),V3(if(conc).37f else .26f,.07f,.35f))
                val preacher=e.name=="EZ-bar preacher curl";val concentration=e.name=="Concentration curl"
                fixedElbows=listOf(V3(if(concentration)-.17f else -.27f,if(preacher).85f else .77f,if(preacher).31f else .08f),V3(.27f,if(preacher).85f else .77f,if(preacher).31f else .08f))
                if(concentration)fixedElbows=listOf(V3(-.17f,.64f,.34f),fixedElbows[1])
                hands=fixedElbows.map{it+V3(0f,sin(curl)*.28f,cos(curl)*.28f)}
                if(concentration){hands=listOf(hands[0],V3(.32f,.575f,.34f));fixedElbows=listOf(fixedElbows[0],V3(.36f,.78f,.24f))}
            }
        }
        Movement.Hinge -> {
            hips=V3(0f,.94f-.10f*p,-.27f*p);shoulders=V3(0f,1.45f-.43f*p,.18f*p)
            hands=listOf(V3(-.29f,.84f-.42f*p,.155f),V3(.29f,.84f-.42f*p,.155f))
        }
        Movement.CableCrunch -> {
            val theta=.30f+.85f*p
            hips=V3(0f,.515f,-.03f)
            shoulders=hips+V3(0f,.51f*cos(theta),.51f*sin(theta))
            knees=listOf(V3(-.15f,.065f,0f),V3(.15f,.065f,0f))
            feet=knees.map{it+V3(0f,.015f,-sqrt(.45f*.45f-.015f*.015f))}
            val u=(shoulders-hips).unit()
            val f=X.cross(u).unit()
            fixedElbows=listOf(-1f,1f).map{side->shoulders+X*(side*.21f)-u*.06f+f*.29f}
            hands=listOf(-1f,1f).map{side->shoulders+X*(side*.135f)+u*.17f+f*.14f}
        }
        Movement.Pulldown -> {
            hips=V3(0f,.57f,0f);shoulders=V3(0f,1.08f,0f);feet=listOf(V3(-.18f,.07f,.36f),V3(.18f,.07f,.36f))
            knees=listOf(V3(-.15f,.53f,.40f),V3(.15f,.53f,.40f))
            if(e.equipment=="Resistance bands") {
                feet=listOf(V3(-.15f,.06f,-.38f),V3(.15f,.06f,-.38f))
                knees=listOf(V3(-.15f,.07f,.02f),V3(.15f,.07f,.02f))
            }
            hands=listOf(V3(-.42f,1.65f-.54f*p,.12f),V3(.42f,1.65f-.54f*p,.12f));armBend=V3(0f,-1f,.05f)
        }
        Movement.Row -> {
            if(e.name=="Inverted row") {
                hips=V3(0f,.36f+.16f*p,-.1f);shoulders=V3(0f,.5f+.25f*p,.48f)
                feet=listOf(V3(-.14f,.07f,-.84f),V3(.14f,.07f,-.84f));hands=listOf(V3(-.3f,1.05f,.50f),V3(.3f,1.05f,.50f));armBend=V3(0f,0f,-1f)
            } else if(e.name=="Resistance band row") {
                hands=listOf(V3(-.22f,1.16f,.57f-.51f*p),V3(.22f,1.16f,.57f-.51f*p))
                armBend=V3(0f,-.45f,-1f)
            } else {
                hips=V3(0f,.52f,0f);shoulders=V3(0f,1.03f,0f);feet=listOf(V3(-.18f,.1f,.68f),V3(.18f,.1f,.68f));knees=listOf(V3(-.16f,.36f,.38f),V3(.16f,.36f,.38f))
                hands=listOf(V3(-.18f,.87f,.61f-.43f*p),V3(.18f,.87f,.61f-.43f*p));armBend=V3(0f,-1f,-1f)
            }
        }
        Movement.Pushdown -> {hands=listOf(V3(-.18f,1.18f-.35f*p,.33f-.15f*p),V3(.18f,1.18f-.35f*p,.33f-.15f*p));armBend=V3(0f,-1f,-1f)}
        Movement.PullUp,Movement.Hang -> {
            val lift=if(m==Movement.PullUp).40f*p else 0f
            hips=V3(0f,.90f+lift,0f);shoulders=V3(0f,1.41f+lift,0f)
            feet=listOf(V3(-.13f,.05f+lift,-.15f),V3(.13f,.05f+lift,-.15f));hands=listOf(V3(-.37f,2.02f,.04f),V3(.37f,2.02f,.04f));armBend=V3(0f,-1f,if(e.name=="Chin-up").25f else .05f)
        }
        Movement.Lunge -> {
            val step=smoothStep(p/.30f);val depth=smoothStep((p-.30f)/.70f)
            hips=V3(0f,.94f-.14f*step-.20f*depth,.04f-.22f*step-.10f*depth);shoulders=hips+Y*.51f
            feet=listOf(V3(-.15f,.07f,.04f),lungeFootRig(p).ankle)
            val handX=if(e.equipment=="Dumbbells") .275f else .255f
            val elX=if(e.equipment=="Dumbbells") .272f else .262f
            hands=listOf(shoulders+V3(-handX,-.56f,.015f),shoulders+V3(handX,-.56f,.015f))
            fixedElbows=listOf(shoulders+V3(-elX,-.29f,-.025f),shoulders+V3(elX,-.29f,-.025f))
        }
        Movement.Bridge -> {hips=V3(0f,.18f+.28f*p,0f);shoulders=V3(0f,.174f,.52f);feet=listOf(V3(-.17f,.07f,-.58f),V3(.17f,.07f,-.58f));knees=listOf(V3(-.17f,.51f,-.36f),V3(.17f,.51f,-.36f));hands=listOf(V3(-.34f,.085f,-.02f),V3(.34f,.085f,-.02f));fixedElbows=listOf(V3(-.31f,.095f,.25f),V3(.31f,.095f,.25f))}
        Movement.CalfRaise -> {hips+=Y*(.10f*p);shoulders+=Y*(.10f*p);feet=feet.map{it+Y*(.10f*p)};hands=hands.map{it+Y*(.10f*p)}}
        Movement.ChestPress -> {
            hips=V3(0f,.57f,0f);shoulders=V3(0f,1.08f,0f)
            knees=listOf(V3(-.16f,.51f,.38f),V3(.16f,.51f,.38f));feet=listOf(V3(-.18f,.07f,.35f),V3(.18f,.07f,.35f))
            hands=listOf(V3(-.29f,1.05f+.07f*p,.14f+.42f*p),V3(.29f,1.05f+.07f*p,.14f+.42f*p));armBend=-Z
        }
        Movement.LegPress -> {
            hips=V3(0f,.5f,-.35f);shoulders=V3(0f,1.02f,-.50f)
            feet=listOf(V3(-.18f,.43f,.15f+.41f*p),V3(.18f,.43f,.15f+.41f*p));legBend=Y
            hands=listOf(V3(-.34f,.62f,-.25f),V3(.34f,.62f,-.25f))
        }
        Movement.LegExtension,Movement.LegCurl -> {
            hips=V3(0f,.60f,0f);shoulders=V3(0f,1.11f,0f)
            knees=listOf(V3(-.16f,.56f,.43f),V3(.16f,.56f,.43f))
            val angle=if(m==Movement.LegExtension)-PI.toFloat()/2+(PI.toFloat()/2-.05f)*p else -.1f-1.8f*p
            feet=knees.map{it+V3(0f,sin(angle)*.43f,cos(angle)*.43f)}
            hands=listOf(V3(-.34f,.63f,-.02f),V3(.34f,.63f,-.02f))
        }
        Movement.LateralRaise -> {
            val sweep=-1.36f+1.34f*p;val cosA=cos(sweep);val sinA=sin(sweep)
            armBend=V3(0f,-.35f,-.90f)
            hands=listOf(-1f,1f).map{side->shoulders+V3(side*(.25f+.565f*cosA),.565f*sinA,.05f+.08f*max(0f,cosA))}
        }
        Movement.FacePull -> {
            hands=listOf(-1f,1f).map{side->V3(side*(.10f+.28f*p),1.42f+.13f*p,.59f-.42f*p)};armBend=V3(0f,.48f,-.85f)
        }
        Movement.BentRow -> {
            hips=V3(0f,if(e.name=="Landmine T-bar row").87f else .90f,if(e.name=="Landmine T-bar row")-.24f else -.25f);shoulders=V3(0f,1.12f,.20f)
            hands=listOf(V3(-.30f,.52f+.330f*p,.22f-.120f*p),V3(.30f,.52f+.330f*p,.22f-.120f*p));armBend=-Z
            if(e.name=="Landmine T-bar row") {val grip=landmineRig(p).grip;hands=listOf(grip-X*.12f,grip+X*.12f)}
        }
        Movement.OverheadExtension -> {
            fixedElbows=listOf(V3(-.10f,1.70f,0f),V3(.10f,1.70f,0f))
            hands=listOf(V3(-.08f,1.93f-.33f*p,-.05f-.22f*p),V3(.08f,1.93f-.33f*p,-.05f-.22f*p))
        }
        Movement.Deadlift -> {
            hips=V3(0f,.94f-.27f*p,-.04f-.25f*p);shoulders=V3(0f,1.45f-.53f*p,.05f+.16f*p)
            val sumo=e.name.startsWith("Sumo");val stance=if(sumo).34f else .18f;val grip=if(sumo).19f else .31f
            feet=listOf(V3(-stance,.07f,-.05f),V3(stance,.07f,-.05f));hands=listOf(V3(-grip,.84f-.61f*p,.185f),V3(grip,.84f-.61f*p,.185f))
        }
        Movement.Fly -> {
            val flat=e.name=="Dumbbell chest fly";val seated=e.name=="Pec deck fly"
            if(flat){hips=V3(0f,.51f,-.22f);shoulders=V3(0f,.55f,.45f);knees=listOf(V3(-.18f,.42f,-.63f),V3(.18f,.42f,-.63f));feet=listOf(V3(-.22f,.07f,-.66f),V3(.22f,.07f,-.66f))}
            if(seated){hips=V3(0f,.57f,0f);shoulders=V3(0f,1.08f,0f);knees=listOf(V3(-.16f,.51f,.38f),V3(.16f,.51f,.38f));feet=listOf(V3(-.18f,.07f,.35f),V3(.18f,.07f,.35f))}
            val arc=-.20f+(PI.toFloat()/2+.20f)*p
            hands=listOf(-1f,1f).map{side->if(flat)V3(side*(.25f+.57f*sin(arc)),shoulders.y+.57f*cos(arc),.48f) else V3(side*(.25f+.57f*sin(arc)),shoulders.y-.04f,.57f*cos(arc))}
            armBend=if(flat)-Y else -Z
            if (e.equipment == "Cable") {
                hips = V3(0f,.915f,.035f)
                shoulders = hips + V3(0f,.506f,.064f).unit() * .51f
                feet = listOf(V3(-.17f,.07f,.25f), V3(.18f,.07f,-.18f))
                val sweep = .10f + 1.83f * p
                hands = listOf(-1f,1f).map { side ->
                    shoulders + V3(side * (.25f + .575f*cos(sweep)), -.065f, .575f*sin(sweep))
                }
                armBend = -Z
            }
        }
        Movement.FrontRaise -> {
            val a=-1.30f+1.34f*p
            fixedElbows=listOf(-1f,1f).map{side->shoulders+X*(side*.27f)+V3(0f,sin(a)*.29f,cos(a)*.29f)}
            hands=fixedElbows.mapIndexed{i,elbow->val side=if(i==0)-1f else 1f
                elbow+X*(side*-.02f)+V3(0f,sin(a+.16f)*.275f,cos(a+.16f)*.275f)}
        }
        Movement.ReverseFly -> {
            hips=V3(0f,.90f,-.25f);shoulders=V3(0f,1.12f,.20f)
            val sweep=-1.45f+1.47f*p
            hands=listOf(-1f,1f).map{side->shoulders+V3(side*(.25f+.55f*cos(sweep)),.55f*sin(sweep),.04f-.06f*p)}
            armBend=V3(0f,-.25f,-.95f)
        }
        Movement.Shrug -> {
            val lift = .105f * p
            shoulders += Y * lift
            if (e.equipment == "Barbell") {
                hands = listOf(V3(-.27f, .895f + lift, .14f), V3(.27f, .895f + lift, .14f))
                fixedElbows = listOf(V3(-.268f, 1.175f + lift, .04f), V3(.268f, 1.175f + lift, .04f))
            } else {
                hands = listOf(V3(-.275f, .885f + lift, .02f), V3(.275f, .885f + lift, .02f))
                fixedElbows = listOf(V3(-.272f, 1.165f + lift, -.025f), V3(.272f, 1.165f + lift, -.025f))
            }
            armBend = V3(0f, 0f, -1f)
        }
        Movement.OneArmRow,Movement.Kickback -> {
            hips=V3(0f,.90f,-.25f);shoulders=V3(0f,1.12f,.20f);armBend=-Z
            if(m==Movement.OneArmRow){knees=listOf(V3(-.25f,.48f,-.12f),V3(.25f,.50f,-.25f));feet=listOf(V3(-.25f,.07f,-.12f),V3(.25f,.50f,-.65f));hands=listOf(V3(-.30f,.52f+.40f*p,.22f-.20f*p),V3(.25f,.53f,.30f))}
            else {fixedElbows=listOf(V3(-.28f,.98f,-.02f),V3(.26f,1.02f,.10f));hands=listOf(fixedElbows[0]+V3(0f,-.27f*(1-p),-.28f*p),V3(.22f,.64f,.03f))}
        }
        Movement.LyingExtension -> {
            hips=V3(0f,.51f,-.22f);shoulders=V3(0f,.55f,.45f);knees=listOf(V3(-.18f,.42f,-.63f),V3(.18f,.42f,-.63f));feet=listOf(V3(-.22f,.07f,-.66f),V3(.22f,.07f,-.66f))
            fixedElbows=listOf(V3(-.18f,.85f,.47f),V3(.18f,.85f,.47f));hands=fixedElbows.map{it+V3(0f,.28f*(1-p),.28f*p)}
        }
        Movement.Dip -> {
            hips=V3(0f,1.07f-.30f*p,0f);shoulders=V3(0f,1.58f-.30f*p,.10f)
            hands=listOf(V3(-.32f,1.0f,0f),V3(.32f,1.0f,0f));knees=listOf(V3(-.15f,.67f-.30f*p,-.10f),V3(.15f,.67f-.30f*p,-.10f));feet=listOf(V3(-.15f,.53f-.30f*p,-.43f),V3(.15f,.53f-.30f*p,-.43f));armBend=-Z
        }
        Movement.SplitSquat -> {
            hips=V3(0f,.94f-.27f*p,0f);shoulders=V3(0f,1.45f-.27f*p,.05f)
            feet=listOf(V3(-.16f,.07f,.30f),V3(.16f,.47f,-.65f))
            val handX=if(e.equipment=="Dumbbells") .275f else .255f
            val elX=if(e.equipment=="Dumbbells") .272f else .262f
            hands=listOf(V3(-handX,shoulders.y-.56f,shoulders.z+.015f),V3(handX,shoulders.y-.56f,shoulders.z+.015f))
            fixedElbows=listOf(shoulders+V3(-elX,-.29f,-.025f),shoulders+V3(elX,-.29f,-.025f))
        }
        Movement.HipThrust -> {
            hips=V3(0f,.28f+.28f*p,0f);shoulders=V3(0f,.57f,-.48f);feet=listOf(V3(-.18f,.07f,.48f),V3(.18f,.07f,.48f));knees=listOf(V3(-.18f,.51f,.45f),V3(.18f,.51f,.45f))
            hands=listOf(hips+V3(-.33f,.07f,0f),hips+V3(.33f,.07f,0f))
        }
        Movement.LyingLegCurl -> {
            hips=V3(0f,.62f,-.05f);shoulders=V3(0f,.60f,.48f);knees=listOf(V3(-.16f,.57f,-.49f),V3(.16f,.57f,-.49f))
            val a=.08f+1.52f*p;feet=knees.map{it+V3(0f,sin(a)*.43f,-cos(a)*.43f)};hands=listOf(V3(-.28f,.48f,.70f),V3(.28f,.48f,.70f))
        }
        Movement.SeatedCalf -> {
            hips=V3(0f,.57f,0f);shoulders=V3(0f,1.08f,0f);knees=listOf(V3(-.16f,.51f+.07f*p,.40f),V3(.16f,.51f+.07f*p,.40f));feet=listOf(V3(-.18f,.12f+.07f*p,.40f),V3(.18f,.12f+.07f*p,.40f));hands=listOf(V3(-.28f,.69f,.35f),V3(.28f,.69f,.35f))
        }
        Movement.Crunch,Movement.ReverseCrunch -> {
            hips=V3(0f,.16f+.08f*(if(m==Movement.ReverseCrunch)p else 0f),-.05f);shoulders=V3(0f,.16f+.19f*(if(m==Movement.Crunch)p else 0f),.45f)
            if(m==Movement.Crunch){knees=listOf(V3(-.16f,.48f,-.35f),V3(.16f,.48f,-.35f));feet=listOf(V3(-.18f,.07f,-.58f),V3(.18f,.07f,-.58f));hands=listOf(shoulders+V3(-.10f,.10f,-.04f),shoulders+V3(.10f,.10f,-.04f));fixedElbows=listOf(shoulders+V3(-.30f,-.04f,-.18f),shoulders+V3(.30f,-.04f,-.18f))}
            else {knees=listOf(V3(-.16f,.60f+.05f*p,-.05f+.20f*p),V3(.16f,.60f+.05f*p,-.05f+.20f*p));feet=knees.map{it+V3(0f,-.08f,-.38f)};hands=listOf(V3(-.34f,.085f,-.08f),V3(.34f,.085f,-.08f));fixedElbows=listOf(V3(-.31f,.095f,.19f),V3(.31f,.095f,.19f))}
        }
        Movement.HangingKneeRaise -> {
            hips=V3(0f,.90f+.06f*p,-.03f);shoulders=V3(0f,1.41f,-.09f);hands=listOf(V3(-.37f,2.02f,.04f),V3(.37f,2.02f,.04f))
            knees=listOf(V3(-.15f,.48f+.49f*p,.01f+.38f*p),V3(.15f,.48f+.49f*p,.01f+.38f*p));feet=knees.map{it+V3(0f,-.40f,.03f)};armBend=-Z
        }
        Movement.CableCrunch -> {
            hips=V3(0f,.515f,-.03f);shoulders=V3(0f,1.00f,.12f);knees=listOf(V3(-.15f,.065f,0f),V3(.15f,.065f,0f));feet=listOf(V3(-.15f,.08f,-.45f),V3(.15f,.08f,-.45f));hands=listOf(shoulders+V3(-.135f,.12f,.18f),shoulders+V3(.135f,.12f,.18f))
        }
        Movement.StepUp -> {
            hips=V3(0f,.94f+.30f*p,.10f*p);shoulders=V3(0f,1.45f+.30f*p,.10f*p)
            val lift=smoothStep(p/.45f);val forward=smoothStep((p-.45f)/.55f)
            feet=listOf(V3(-.16f,.37f,.32f),V3(.16f,.07f+.30f*lift+.05f*sin(PI.toFloat()*forward),-.18f+.32f*forward))
            hands=listOf(V3(-.275f,shoulders.y-.56f,shoulders.z+.015f),V3(.275f,shoulders.y-.56f,shoulders.z+.015f))
            fixedElbows=listOf(shoulders+V3(-.272f,-.29f,-.025f),shoulders+V3(.272f,-.29f,-.025f))
        }
        Movement.SledLegPress -> {
            hips=V3(0f,.40f,-.35f);shoulders=V3(0f,.65f,-.80f)
            feet=listOf(V3(-.18f,.68f+.23f*p,.15f+.23f*p),V3(.18f,.68f+.23f*p,.15f+.23f*p));legBend=Y
            hands=listOf(V3(-.34f,.45f,-.25f),V3(.34f,.45f,-.25f))
        }
        else->error("Missing authored pose: ${e.name}")
    }
    // Retarget authored paths to one constant-length skeleton. End-effectors are
    // solved before equipment is built, so handles follow the actual hand pose.
    var shoulderLift=0f
    if(m==Movement.Shrug){val lift=.105f*p;shoulders-=Y*lift;shoulderLift=lift}
    if(m in setOf(Movement.Bridge,Movement.HipThrust))hips=shoulders+(hips-shoulders).unit()*.51f
    else shoulders=hips+(shoulders-hips).unit()*.51f
    when(m) {
        Movement.PushUp,Movement.Plank -> {
            val incline=e.name=="Incline push-up";val knee=e.name=="Knee push-up";val diamond=e.name=="Diamond push-up"
            val length=if(knee).96f else 1.41f
            val base=if(knee)V3(0f,.07f,-.45f) else V3(0f,.07f,if(incline)-.66f else -.90f)
            val height=when{m==Movement.Plank->.36f;incline->1.04f-.34f*p;knee->.64f-.36f*p;diamond->.65f-.35f*p;else->.655f-.385f*p}
            val slope=asin(((height-base.y)/length).coerceIn(-.99f,.99f))
            val direction=V3(0f,sin(slope),cos(slope))
            hips=base+direction*(if(knee).45f else .90f);shoulders=hips+direction*.51f
            if(knee) {
                knees=listOf(base-X*.15f,base+X*.15f)
                feet=knees.map{it+V3(0f,.206f,-.40f)}
            } else {feet=listOf(base-X*.15f,base+X*.15f);knees=feet.map{it+direction*.45f}}
            if(m==Movement.Plank) {
                fixedElbows=listOf(V3(-.25f,.074f,shoulders.z),V3(.25f,.074f,shoulders.z))
                hands=fixedElbows.map{it+Z*.29f}
            } else hands=listOf(V3(-.32f,if(incline).43f else .07f,if(incline).65f else .52f),V3(.32f,if(incline).43f else .07f,if(incline).65f else .52f))
        }
        Movement.Pike -> {
            val base=V3(0f,.07f,-.35f);val hipY=.92f-.05f*p
            hips=V3(0f,hipY,base.z+sqrt(.90f*.90f-(hipY-base.y).pow(2)))
            val a=.96f-.42f*p;shoulders=hips+V3(0f,-cos(a)*.51f,sin(a)*.51f)
            feet=listOf(base-X*.15f,base+X*.15f);knees=feet.map{mix(it,hips+X*(if(it.x<0)-.15f else .15f),.5f)}
            hands=listOf(V3(-.32f,.075f,.52f),V3(.32f,.075f,.52f))
        }
        Movement.Row -> if(e.name=="Inverted row") {
            val base=V3(0f,.07f,-.84f);val height=.48f+.37f*p
            val slope=asin((height-base.y)/1.41f);val direction=V3(0f,sin(slope),cos(slope))
            hips=base+direction*.90f;shoulders=hips+direction*.51f
            feet=listOf(base-X*.15f,base+X*.15f);knees=feet.map{it+direction*.45f}
        }
        Movement.Bench,Movement.LyingExtension -> {
            if(m==Movement.Bench) {
                val torso=(shoulders-hips).unit();val front=torso.cross(X).unit()
                val incline=e.name.startsWith("Incline")
                val grip=when{e.name.startsWith("Close-grip")->.22f;e.equipment=="Dumbbells"->.385f;else->.37f}
                val dx=grip-.25f;val r=if(e.name.startsWith("Decline")) .176f else .195f;val b=.58f*torso.y
                val c=r*r+.29f*.29f+dx*dx-.30f*.30f-.58f*front.y*r
                val t=(-b+sqrt((b*b-4*c).coerceAtLeast(0f)))/2
                val bottoms=listOf(-1f,1f).map{side->shoulders+X*(side*grip)-torso*t+front*r}
                hands=bottoms.mapIndexed{i,bottom->val side=if(i==0)-1f else 1f
                    val topGrip=if(e.equipment=="Dumbbells").29f else grip
                    val dz=if(e.equipment=="Smith machine")(bottom.z-shoulders.z) else (bottom.z-shoulders.z)*(if(incline).85f else .55f)
                    val topDx=topGrip-.25f
                    val top=shoulders+V3(side*topGrip,sqrt((.588f*.588f-topDx*topDx-dz*dz).coerceAtLeast(.01f)),dz)
                    mix(top,bottom,p)}
                fixedElbows=hands.map{it-Y*.29f}
            }
            else {fixedElbows=listOf(shoulders+V3(-.18f,.29f,.02f),shoulders+V3(.18f,.29f,.02f));val a=PI.toFloat()/2*p;hands=fixedElbows.map{it+V3(0f,cos(a)*.29f,sin(a)*.29f)}}
        }
        Movement.Fly -> if(e.name in setOf("Dumbbell chest fly","Incline dumbbell chest fly")){val a=-.125f+1.38f*p;hands=listOf(-1f,1f).map{side->shoulders+V3(side*(.25f+.555f*sin(a)),.555f*cos(a),.03f)};armBend=V3(0f,-1f,-.25f)}
        Movement.Hinge -> {
            val grip=if(e.equipment=="Dumbbells").35f else .29f
            hands=listOf(-1f,1f).map{side->V3(side*grip,shoulders.y-sqrt((.588f*.588f-(grip-.25f).pow(2)-(shoulders.z-.155f).pow(2)).coerceAtLeast(.1f)),.155f)}
        }
        Movement.Deadlift -> {
            val hinge=p.pow(.66f)
            val a=(if(e.name.startsWith("Sumo")) 1.04f else 1.25f)*hinge+.06f*(1-hinge)
            val barY=.85f-.62f*p;val barZ=.185f;val grip=if(e.name.startsWith("Sumo")) .19f else .31f
            val shZ=.05f+.16f*p
            shoulders=V3(0f,barY+sqrt(.588f*.588f-(grip-.25f).pow(2)-(barZ-shZ).pow(2)),shZ)
            hips=shoulders-V3(0f,cos(a),sin(a))*.51f
            hands=listOf(V3(-grip,barY,barZ),V3(grip,barY,barZ))
            if(e.name=="Sumo deadlift")knees=listOf(hips+V3(-.29f,-.15f,.26f),hips+V3(.29f,-.15f,.26f))
        }
        Movement.Squat -> {
            if(e.equipment=="Smith machine")shoulders=V3(0f,hips.y+sqrt(.51f*.51f-hips.z*hips.z),0f)
            val sqAxis=(shoulders-hips).unit();val sqFwd=X.cross(sqAxis).unit()
            hands=when {
                e.name=="Barbell front squat"->{fixedElbows=listOf(-1f,1f).map{side->shoulders+X*(side*.25f)-sqAxis*.06f+sqFwd*.29f};listOf(-1f,1f).map{side->shoulders+X*(side*.22f)-sqAxis*.01f+sqFwd*.128f}}
                e.equipment in setOf("Barbell","Smith machine")->{fixedElbows=listOf(shoulders+V3(-.37f,-.21f,-.14f),shoulders+V3(.37f,-.21f,-.14f));listOf(shoulders+V3(-.40f,.02f,-.11f),shoulders+V3(.40f,.02f,-.11f))}
                e.name=="Goblet squat"->{fixedElbows=listOf(shoulders+V3(-.18f,-.25f,.09f),shoulders+V3(.18f,-.25f,.09f));listOf(shoulders+V3(-.09f,-.07f,.20f),shoulders+V3(.09f,-.07f,.20f))}
                else->listOf(shoulders+V3(-.13f,-.15f,.35f),shoulders+V3(.13f,-.15f,.35f))
            }
        }
        Movement.Pushdown -> {
            shoulders=hips+V3(0f,.506f,.064f)
            fixedElbows=listOf(shoulders+V3(-.245f,-.293f,.065f),shoulders+V3(.245f,-.293f,.065f))
            val a=-.42f+1.56f*p
            val flare=if(e.name=="Rope triceps pushdown") .05f*p else 0f
            hands=fixedElbows.mapIndexed{i,elbow->elbow+V3((if(i==0)-1f else 1f)*flare,-.29f*sin(a),.29f*cos(a))}
        }
        Movement.OverheadExtension -> {
            val elX = if (e.equipment == "Cable") .175f else .180f
            val handIn = if (e.equipment == "Cable") .075f else .095f
            val elY = sqrt((.30f * .30f - (.25f - elX).pow(2) - .02f * .02f).coerceAtLeast(.01f))
            fixedElbows = listOf(shoulders + V3(-elX, elY, .02f), shoulders + V3(elX, elY, .02f))
            val r = sqrt((.29f * .29f - handIn * handIn).coerceAtLeast(.01f))
            val a = 2.15f * p
            hands = fixedElbows.mapIndexed { i, elbow -> elbow + V3(if (i == 0) handIn else -handIn, r * cos(a), -r * sin(a)) }
        }
        Movement.Kickback -> {
            val torso=(shoulders-hips).unit();val elbow=shoulders-X*.25f-torso*.30f
            val a=-.36f+(atan2(torso.z,torso.y)+.26f)*p
            fixedElbows=listOf(elbow,V3(.27f,.96f,-.01f))
            hands=listOf(elbow+V3(0f,-.29f*cos(a),-.29f*sin(a)),V3(.24f,.68f,.03f))
        }
        Movement.HipThrust -> {
            val hipAxis=(shoulders-hips).unit();val hipFront=X.cross(hipAxis).unit()
            val bar=hips+hipFront*.170f+hipAxis*.02f
            hands=listOf(bar-X*.33f,bar+X*.33f)
        }
        Movement.OneArmRow -> {
            // The supporting knee and palm rest on the bench throughout the rep.
            hips=V3(0f,.93f,-.30f);shoulders=hips+V3(0f,.10f,sqrt(.51f*.51f-.10f*.10f))
            val knee=V3(.25f,.51f,hips.z+sqrt(.45f*.45f-.42f*.42f-.10f*.10f))
            knees=listOf(V3(-.25f,.50f,-.16f),knee)
            feet=listOf(V3(-.25f,.07f,-.12f),knee-Z*.45f)
            hands=listOf(V3(-.30f,.52f+.38f*p,.22f-.20f*p),V3(.25f,.50f,.30f))
        }
        Movement.Curl -> {
            if(e.name=="Incline dumbbell curl")shoulders=hips+V3(0f,cos(.52f),-sin(.52f))*.51f
            if(e.name=="Concentration curl")shoulders=hips+V3(0f,.70f,.714f).unit()*.51f
            val forwardBar = e.name in setOf("Barbell curl","EZ-bar curl","Reverse barbell curl","Cable curl","Cable hammer curl")
            val dbSupinated = e.name in setOf("Dumbbell curl","Incline dumbbell curl")
            val elbowX = when {
                forwardBar -> .278f
                e.name=="Hammer curl" -> .275f
                dbSupinated -> .268f
                else -> .258f
            }
            val elbowDepth = when {
                forwardBar -> .112f
                e.name=="Incline dumbbell curl" -> .010f
                dbSupinated -> .065f
                else -> .030f
            }
            val elbowDx = elbowX - .25f
            fixedElbows=listOf(-1f,1f).map{side->shoulders+V3(side*elbowX,-sqrt((.30f*.30f-elbowDx*elbowDx-elbowDepth*elbowDepth).coerceAtLeast(.001f)),elbowDepth)}
            if(e.name=="Concentration curl")fixedElbows=listOf(shoulders+V3(-.17f,-sqrt(.30f*.30f-.08f*.08f-.02f*.02f),-.02f),V3(.36f,.78f,.24f))
            // The shared grip targets set both palms and the bar axis. Start the arc
            // forward of the thighs, with the upper arms tucked cleanly beside the ribs.
            val curl=when {
                forwardBar -> -1.24f+2.27f*p
                e.name=="Concentration curl" -> -1.32f+2.08f*p
                e.name=="Incline dumbbell curl" -> -1.48f+2.40f*p
                e.name=="Dumbbell curl" -> -1.24f+2.30f*p
                else -> -PI.toFloat()/2+2.55f*p
            }
            hands=fixedElbows.mapIndexed{i,elbow->
                val side=if(i==0)-1f else 1f
                val outX=when {
                    e.name=="Concentration curl" && i==0 -> .025f
                    dbSupinated -> side*.028f
                    e.name=="Hammer curl" -> side*.012f
                    else -> 0f
                }
                val r=sqrt((.29f*.29f-outX*outX).coerceAtLeast(.01f))
                elbow+V3(outX,r*sin(curl),r*cos(curl))
            }
            if(e.name=="Concentration curl")hands=listOf(hands[0],V3(.32f,.575f,.34f))
            if(e.name=="EZ-bar preacher curl") {
                shoulders=hips+V3(0f,sqrt(.51f*.51f-.13f*.13f),.13f)
                fixedElbows=listOf(-1f,1f).map{side->shoulders+V3(side*.22f,-sqrt(.09f-.03f*.03f-.215f*.215f),.215f)}
                val a=-.32f+1.40f*p;hands=fixedElbows.map{it+V3(0f,.29f*sin(a),.29f*cos(a))}
            }
        }
        Movement.CalfRaise,Movement.SeatedCalf -> {
            val seated=m==Movement.SeatedCalf
            feet=listOf(-1f,1f).map{calfFootRig(seated,p,it).ankle}
            val lift=feet[0].y-if(seated).12f else .07f
            if(seated)knees=feet.map{it+Y*.39f}
            else {
                hips=V3(0f,.94f+lift,0f);shoulders=hips+Y*.51f
                val handX=if(e.equipment=="Dumbbells") .275f else .255f
                val elX=if(e.equipment=="Dumbbells") .272f else .262f
                hands=listOf(V3(-handX,.89f+lift,.02f),V3(handX,.89f+lift,.02f))
                fixedElbows=listOf(shoulders+V3(-elX,-.29f,-.025f),shoulders+V3(elX,-.29f,-.025f))
            }
        }
        Movement.HangingKneeRaise -> {
            val barBack=-.09f
            shoulders=V3(0f,2.02f-sqrt(.589f*.589f-.12f*.12f-(.04f-barBack).pow(2)),barBack)
            hips=shoulders-V3(0f,cos(.18f*p),-.06f-sin(.18f*p)).unit()*.51f
            val a=1.70f*p;knees=listOf(-1f,1f).map{side->hips+V3(side*.15f,-.45f*cos(a),.45f*sin(a))}
            val tuck=-.42f*(1-p);feet=knees.map{it+V3(0f,-.45f*cos(tuck),.45f*sin(tuck))}
        }
        Movement.PullUp,Movement.Hang -> {
            val lift=if(m==Movement.PullUp).37f*p else 0f
            val bodyZ=if(m==Movement.PullUp)-.085f-.055f*p else -.095f
            val startY=2.02f-sqrt(.589f*.589f-.12f*.12f-(.04f-bodyZ).pow(2))
            val y=startY+lift
            shoulders=V3(0f,y,bodyZ);hips=shoulders-V3(0f,.993f,-.118f)*.51f
            feet=feet.map{V3(it.x,it.y+y-(1.41f+lift),hips.z-.09f)}
        }
        Movement.ChestPress -> {
            hands=listOf(-1f,1f).map{side->V3(side*(.35f-.08f*p),.99f+.03f*p,.17f+.36f*p)}
            fixedElbows=listOf(-1f,1f).map{side->V3(side*(.39f-.06f*p),.91f+.04f*p,-.07f+.30f*p)}
        }
        Movement.LegExtension,Movement.LegCurl -> {
            knees=listOf(V3(-.15f,.56f,sqrt(.45f*.45f-.04f*.04f)),V3(.15f,.56f,sqrt(.45f*.45f-.04f*.04f)))
            val a=if(m==Movement.LegExtension)-PI.toFloat()/2+(PI.toFloat()/2-.05f)*p else -.10f-1.80f*p
            feet=knees.map{it+V3(0f,sin(a)*.45f,cos(a)*.45f)}
        }
        Movement.LyingLegCurl -> {
            knees=listOf(hips+V3(-.15f,0f,-.45f),hips+V3(.15f,0f,-.45f));val a=.08f+1.52f*p
            feet=knees.map{it+V3(0f,sin(a)*.45f,-cos(a)*.45f)}
        }
        Movement.ShoulderPress -> {
            if(e.equipment=="Barbell") {
                val barZ=.210f*(1f-smoothStep(((p-.48f)/.52f).coerceIn(0f,1f)))
                hands=listOf(-1f,1f).map{side->shoulders+V3(side*.30f,.06f+.525f*p,barZ)}
                fixedElbows=listOf(-1f,1f).map{side->shoulders+V3(side*(.31f-.02f*p),-.18f+.46f*p,.265f*(1f-p))}
            }
            else {
                // Smooth scapular-plane press arc: elbows glide cleanly underneath wrists with forearms vertical.
                hands=listOf(-1f,1f).map{side->shoulders+V3(side*(.39f-.12f*p),.12f+.455f*p,.13f*(1f-p))}
                fixedElbows=listOf(-1f,1f).map{side->shoulders+V3(side*(.41f-.12f*p),-.17f+.45f*p,.16f*(1f-p))}
            }
        }
        Movement.CableCrunch -> {
            val theta=.30f+.85f*p
            hips=V3(0f,.515f,-.03f)
            shoulders=hips+V3(0f,.51f*cos(theta),.51f*sin(theta))
            knees=listOf(V3(-.15f,.065f,0f),V3(.15f,.065f,0f))
            feet=knees.map{it+V3(0f,.015f,-sqrt(.45f*.45f-.015f*.015f))}
            val u=(shoulders-hips).unit()
            val f=X.cross(u).unit()
            fixedElbows=listOf(-1f,1f).map{side->shoulders+X*(side*.21f)-u*.06f+f*.29f}
            hands=listOf(-1f,1f).map{side->shoulders+X*(side*.135f)+u*.17f+f*.14f}
        }
        Movement.Pulldown -> {
            if(e.equipment=="Resistance bands") {
                hips=V3(0f,.515f,0f);shoulders=hips+Y*.51f
                knees=listOf(V3(-.15f,.065f,0f),V3(.15f,.065f,0f))
                feet=knees.map{it+V3(0f,.015f,-sqrt(.45f*.45f-.015f*.015f))}
            }
            if(e.name=="Close-grip lat pulldown") {
                hands=listOf(-1f,1f).map{side->shoulders+V3(side*.13f,.55f-.56f*p,.18f)}
                fixedElbows=listOf(-1f,1f).map{side->shoulders+V3(side*(.24f+.02f*p),.27f-.48f*p,.22f-.06f*p)}
            } else {
                hands=listOf(-1f,1f).map{side->shoulders+V3(side*.42f,.54f-.56f*p,.16f)}
                fixedElbows=listOf(-1f,1f).map{side->shoulders+V3(side*(.36f+.04f*p),.26f-.52f*p,.08f)}
            }
        }
        else->Unit
    }
    fun reachable(root:V3,end:V3,reach:Float):V3 {
        val x=end.x-root.x;val yz=V3(0f,end.y-root.y,end.z-root.z)
        val length=sqrt((reach*reach-x*x).coerceAtLeast(.001f))
        return if(yz.length()>length)root+X*x+yz.unit()*length else end
    }
    val shoulderRoots=listOf(shoulders+V3(-.25f,shoulderLift,0f),shoulders+V3(.25f,shoulderLift,0f))
    hands=hands.mapIndexed{i,h->reachable(shoulderRoots[i],h,.58999f)}
    if(m !in setOf(Movement.LegExtension,Movement.LegCurl,Movement.LyingLegCurl))feet=feet.mapIndexed{i,f->reachable(hips+X*(if(i==0)-.15f else .15f),f,.8998f)}
    val elbows=hands.mapIndexed{i,h->val root=shoulderRoots[i];joint(root,h,.30f,.29f,fixedElbows?.get(i)?.minus(root) ?: (armBend+X*(if(i==0)-.8f else .8f)))}
    // A machine's anatomical knee axis is its mechanical pivot. Preserve the
    // explicit circular rig even at near-full extension (IK is singular there).
    val solvedKnees=if(m in setOf(Movement.LegExtension,Movement.LegCurl,Movement.LyingLegCurl))knees!!
        else feet.mapIndexed{i,f->val root=hips+X*(if(i==0)-.15f else .15f);joint(root,f,.45f,.45f,knees?.get(i)?.minus(root) ?: legBend)}
    val axis=(shoulders-hips).unit();head=if(m in setOf(Movement.Bridge,Movement.ReverseCrunch))V3(0f,.152f,shoulders.z+.24f) else shoulders+axis*.24f
    val headPitch = when {
        m == Movement.HipThrust -> .42f
        m == Movement.CableCrunch -> .28f * p
        e.name == "Barbell front squat" -> -.20f - .25f * p
        else -> 0f
    }
    val spineCurve = if (m == Movement.CableCrunch) .26f * p else 0f
    return BodyPose(hips,shoulders,head,elbows,hands,solvedKnees,feet,shoulderLift=shoulderLift,spineCurve=spineCurve,headPitch=headPitch)
}
private operator fun V3.unaryMinus()=this*(-1f)
private fun bodyFront(e: Exercise,pose: BodyPose): V3 {
    val baseName=TrainingVariationCatalog.find(e.name)?.base ?: e.name
    val front=pose.right.cross((pose.shoulders-pose.hips).unit()).unit()
    val m=guideFor(e.name)?.movement
    return if(m in listOf(Movement.Bench,Movement.Bridge,Movement.LyingExtension,Movement.Crunch,Movement.ReverseCrunch,Movement.DeadBug,Movement.HollowHold,Movement.SlidingCurl,Movement.FloorPress,Movement.HamstringStretch,Movement.BicycleCrunch,Movement.SitUp,Movement.FlutterKicks)||(m==Movement.LegRaise&&e.equipment=="Bodyweight")||(baseName in setOf("Dumbbell chest fly","Incline dumbbell chest fly","Single-leg glute bridge"))||baseName=="Inverted row")-front else front
}
internal fun anatomicalFront(e: Exercise,p: Float)=bodyFront(e,poseFor(e,p))
/** Follow flexion around the body's lateral axis, including hip flexion past
 * 90 degrees. Projecting world-forward alone flips the thigh in a deep seat. */
internal fun limbAnterior(distalAxis:V3,torsoAxis:V3,torsoFront:V3):V3 {
    val sign=if(torsoFront.dot((-torsoAxis).cross(X))<0f)-1f else 1f
    return distalAxis.cross(X).unit()*sign
}
private fun projectedFront(axis: V3,preferred: V3): V3 {
    val projected=preferred-axis*preferred.dot(axis)
    return if(projected.length()>.01f)projected.unit() else axis.cross(X).unit()
}
internal data class HandBasis(val along:V3,val palm:V3,val across:V3)
internal fun handBasis(e:Exercise,pose:BodyPose,i:Int,p:Float=0f):HandBasis {
    if(i==1&&e.name=="One-arm dumbbell row")return HandBasis(Z,-Y,-X)
    if(i==1&&e.name in setOf("Concentration curl","Dumbbell triceps kickback","Single-arm cable lateral raise")) {
        val restAlong=(pose.hands[1]-pose.elbows[1]).unit()
        return HandBasis(restAlong,projectedFront(restAlong,pose.right*-1f),projectedFront(restAlong,pose.right*-1f).cross(restAlong).unit())
    }
    var along=(pose.hands[i]-pose.elbows[i]).unit();val side=if(i==0)-1f else 1f
    val spec=e.animationSpec();val torso=(pose.shoulders-pose.hips).unit()
    if (spec?.movement == Movement.JumpingJack) {
        // Open palms turn forward with the shoulder. This vector stays orthogonal
        // to the lateral arm arc on both the rise and the mirrored descent.
        val palm = projectedFront(along, Z)
        return HandBasis(along,palm,palm.cross(along).unit())
    }
    if (spec?.movement == Movement.WallSlide) {
        val palm = projectedFront(along, -Z)
        return HandBasis(along,palm,palm.cross(along).unit())
    }
    if(spec?.grip==ExerciseGrip.Open && spec.movement!=Movement.SidePlank) {
        val weight=smoothStep((.14f-pose.hands[i].y)/.05f)
        val floorDirection=if(spec.movement in setOf(Movement.Bridge,Movement.SlidingCurl,Movement.ReverseCrunch,Movement.FlutterKicks)||(spec.movement==Movement.LegRaise&&e.equipment=="Bodyweight"))-Z else Z
        along=(along*(1-weight)+floorDirection*weight).unit()
    }
    if(spec?.grip==ExerciseGrip.Open && e.name=="Incline push-up")along=Z
    if(spec?.movement==Movement.BenchDip){along=Z;return HandBasis(Z,-Y,-X*(side))}
    if(spec?.movement==Movement.RussianTwist){along=Z;return HandBasis(Z,pose.right*-side,Y*-side)}
    if(spec?.movement==Movement.ArnoldPress){
        val palmArnold=projectedFront(along,V3(side*sin(PI.toFloat()*p),0f,-cos(PI.toFloat()*p)))
        return HandBasis(along,palmArnold,palmArnold.cross(along).unit())
    }
    val wallSupport = spec?.movement in setOf(Movement.LegSwing, Movement.SingleCalf, Movement.QuadStretch) &&
        abs(pose.hands[i].x) > .60f
    if(spec?.grip==ExerciseGrip.Open && (e.name=="Wall push-up"||spec.movement==Movement.CalfStretch||wallSupport))along=Y
    val palmHint=when(spec?.grip) {
        ExerciseGrip.Supinated->along.cross(pose.right)
        ExerciseGrip.Neutral->when(spec.movement) {
            Movement.Fly->along.cross(torso)*-side
            Movement.LateralRaise,Movement.ReverseFly->along.cross(Z)*side
            else->pose.right*-side
        }
        ExerciseGrip.Open->if(e.name=="Wall push-up"||spec.movement==Movement.CalfStretch)Z else if(wallSupport)X*(if(pose.hands[i].x>0)1f else -1f) else -Y
        ExerciseGrip.Goblet->if(e.name=="Goblet squat")(Y*.65f-X*(side*.75f)).unit() else Y
        ExerciseGrip.FrontRack->Y
        else->if(spec?.movement in setOf(Movement.Bench,Movement.FloorPress,Movement.LyingExtension))-torso else along.cross(pose.right)*-1f
    }
    val palm=projectedFront(along,palmHint)
    return HandBasis(along,palm,palm.cross(along).unit())
}
internal class MeshBuilder(var right:V3=X,var economical:Boolean=false) {
    val faces=mutableListOf<Face>()
    private val pool = mutableListOf<Face>()
    var sx: FloatArray? = null
    var sy: FloatArray? = null
    var sz: FloatArray? = null
    val bones = Array(15) { Mat3Bone() }

    fun clear(newRight: V3, newEconomical: Boolean) {
        pool.addAll(faces)
        faces.clear()
        right = newRight
        economical = newEconomical
    }
    
    fun getFace(vertices: List<V3>, color: Color, muscle: Muscle? = null, normals: List<V3>? = null, vertexColors: List<Color>? = null, attachment: Int = -1, group: Int = 0, technical: Boolean = false): Face {
        if (pool.isNotEmpty()) {
            return pool.removeAt(pool.lastIndex).update(vertices, color, muscle, normals, vertexColors, attachment, group, technical)
        }
        return Face(vertices, color, muscle, normals, vertexColors, attachment, group, technical)
    }

    fun quad(a:V3,b:V3,c:V3,d:V3,color:Color,muscle:Muscle?=null){faces.add(getFace(listOf(a,b,c,d),color,muscle))}
    fun muscleTube(a:V3,b:V3,r1:Float,r2:Float,preferredFront:V3,region:(Float,V3)->Muscle?,color:(Muscle?,Float)->Color) {
        val axis=(b-a).unit();val front=projectedFront(axis,preferredFront);val side=axis.cross(front).unit()
        val rings=floatArrayOf(0f,.12f,.30f,.55f,.78f,.90f,1f);val segments=if(economical)12 else 16
        fun radial(t:Float)=front*cos(t)+side*sin(t)
        for(i in 0 until segments) {
            val t1=i*2*PI.toFloat()/segments;val t2=(i+1)*2*PI.toFloat()/segments
            val v1=radial(t1);val v2=radial(t2);val middle=radial((t1+t2)/2)
            fun point(f:Float,v:V3)=mix(a,b,f)+v*(r1+(r2-r1)*f)
            var j=0
            while(j<rings.lastIndex) {
                val muscle=region((rings[j]+rings[j+1])/2,middle)
                val shade=color(muscle,(rings[j]+rings[j+1])/2)
                var end=j+1
                while(end<rings.lastIndex && region((rings[end]+rings[end+1])/2,middle)==muscle && color(muscle,(rings[end]+rings[end+1])/2)==shade)end++
                val n1=(v1+axis*((r1-r2)/(b-a).length())).unit();val n2=(v2+axis*((r1-r2)/(b-a).length())).unit()
                faces.add(getFace(listOf(point(rings[j],v1),point(rings[j],v2),point(rings[end],v2),point(rings[end],v1)),shade,muscle,listOf(n1,n2,n2,n1)))
                j=end
            }
        }
    }
    fun muscleBall(c:V3,scale:V3,axis:V3,front:V3,region:(V3)->Muscle?,color:(Muscle?)->Color) {
        val rings=8;val sides=if(economical)10 else 12
        fun radial(v:Float,u:Float):V3 {val lat=-PI.toFloat()/2+v*PI.toFloat()/rings;val lon=u*2*PI.toFloat()/sides
            return right*(cos(lat)*cos(lon))+axis*sin(lat)+front*(cos(lat)*sin(lon))}
        fun point(v:Float,u:Float):V3 {val r=radial(v,u)
            return c+right*(r.dot(right)*scale.x)+axis*(r.dot(axis)*scale.y)+front*(r.dot(front)*scale.z)}
        val points=Array(rings+1){v->Array(sides){u->point(v.toFloat(),u.toFloat())}}
        val normals=Array(rings+1){v->Array(sides){u->val r=radial(v.toFloat(),u.toFloat());(right*(r.dot(right)/scale.x)+axis*(r.dot(axis)/scale.y)+front*(r.dot(front)/scale.z)).unit()}}
        for(v in 0 until rings)for(u in 0 until sides){val muscle=region(radial(v+.5f,u+.5f))
            val next=(u+1)%sides
            val a=points[v][u];val b=points[v][next];val c=points[v+1][next];val d=points[v+1][u]
            val na=normals[v][u];val nb=normals[v][next];val nc=normals[v+1][next];val nd=normals[v+1][u]
            when(v){0->faces.add(getFace(listOf(a,c,d),color(muscle),muscle,listOf(na,nc,nd)));rings-1->faces.add(getFace(listOf(a,b,c),color(muscle),muscle,listOf(na,nb,nc)));else->faces.add(getFace(listOf(a,b,c,d),color(muscle),muscle,listOf(na,nb,nc,nd)))}}
    }
    fun tube(a: V3,b: V3,r1: Float,r2: Float,color: Color,segments: Int=12) {
        val axis=(b-a).unit();val side=axis.cross(if(abs(axis.y)<.85f)Y else X).unit();val other=axis.cross(side).unit()
        for(i in 0 until segments) {
            val t1=i*2f*PI.toFloat()/segments;val t2=(i+1)*2f*PI.toFloat()/segments
            val v1=side*cos(t1)+other*sin(t1);val v2=side*cos(t2)+other*sin(t2)
            quad(a+v1*r1,a+v2*r1,b+v2*r2,b+v1*r2,color)
        }
        faces.add(getFace((0 until segments).map{val t=it*2f*PI.toFloat()/segments;b+side*(cos(t)*r2)+other*(sin(t)*r2)},color))
    }
    fun ball(c:V3,scale:V3,color:Color,up:V3=Y,front:V3=Z,rings:Int=6,sides:Int=if(economical)8 else 10) {
        val across=up.cross(front).unit()
        fun point(v:Int,u:Int):V3 {val lat=-PI.toFloat()/2+v*PI.toFloat()/rings;val lon=u*2*PI.toFloat()/sides
            return c+across*(cos(lat)*cos(lon)*scale.x)+up*(sin(lat)*scale.y)+front*(cos(lat)*sin(lon)*scale.z)}
        val points=Array(rings+1){v->Array(sides){u->point(v,u)}}
        val normals=Array(rings+1){v->Array(sides){u->val r=points[v][u]-c;(across*(r.dot(across)/(scale.x*scale.x))+up*(r.dot(up)/(scale.y*scale.y))+front*(r.dot(front)/(scale.z*scale.z))).unit()}}
        for(v in 0 until rings)for(u in 0 until sides) {
            val next=(u+1)%sides
            val a=points[v][u];val b=points[v][next];val d=points[v+1][u];val e=points[v+1][next]
            val na=normals[v][u];val nb=normals[v][next];val nd=normals[v+1][u];val ne=normals[v+1][next]
            when(v){0->faces.add(getFace(listOf(a,e,d),color,normals=listOf(na,ne,nd)));rings-1->faces.add(getFace(listOf(a,b,e),color,normals=listOf(na,nb,ne)));else->faces.add(getFace(listOf(a,b,e,d),color,normals=listOf(na,nb,ne,nd)))}
        }
    }
    fun chamferBox(center:V3,half:V3,color:Color,across:V3=X,up:V3=Y,front:V3=Z) {
        val outline=listOf(-.65f to -1f,.65f to -1f,1f to -.65f,1f to .65f,.65f to 1f,-.65f to 1f,-1f to .65f,-1f to -.65f)
        val bottom=outline.map{(x,z)->center+across*(x*half.x)-up*half.y+front*(z*half.z)}
        val top=outline.map{(x,z)->center+across*(x*half.x*.82f)+up*half.y+front*(z*half.z*.90f)}
        for(i in outline.indices){val n=(i+1)%8;quad(bottom[i],bottom[n],top[n],top[i],color)}
        faces.add(getFace(bottom.reversed(),color));faces.add(getFace(top,color))
    }
    fun trainer(ankle:V3,forward:V3,up:V3,upper:Color,sole:Color,soleOffset:Float=.052f) {
        val across=up.cross(forward).unit()
        chamferBox(ankle+forward*.045f-up*soleOffset,V3(.060f,.018f,.126f),sole,across,up,forward)
        chamferBox(ankle+forward*.040f-up*.012f,V3(.056f,.030f,.115f),upper,across,up,forward)
    }
    fun scalp(c:V3,up:V3,front:V3,color:Color) {
        fun point(r:Int,i:Int):V3 {
            val t=i*2*PI.toFloat()/12;val start=if(sin(t)>.25f).34f else -.12f
            val latitude=start+(PI.toFloat()/2-start)*r/3
            return c+right*(.119f*cos(latitude)*cos(t))+up*(.148f*sin(latitude))+front*(.118f*cos(latitude)*sin(t))
        }
        for(r in 0..2)for(i in 0..11){val j=(i+1)%12;val points=listOf(point(r,i),point(r,j),point(r+1,j),point(r+1,i))
            faces.add(getFace(points,color,normals=points.map{(it-c).unit()}))}
    }
    fun box(center:V3,half:V3,color:Color,across:V3=X,up:V3=Y,front:V3=Z){
        val p=listOf(V3(-1f,-1f,-1f),V3(1f,-1f,-1f),V3(1f,1f,-1f),V3(-1f,1f,-1f),V3(-1f,-1f,1f),V3(1f,-1f,1f),V3(1f,1f,1f),V3(-1f,1f,1f)).map{center+across*(it.x*half.x)+up*(it.y*half.y)+front*(it.z*half.z)}
        listOf(listOf(0,3,2,1),listOf(4,5,6,7),listOf(0,1,5,4),listOf(3,7,6,2),listOf(1,2,6,5),listOf(0,4,7,3)).forEach{q->quad(p[q[0]],p[q[1]],p[q[2]],p[q[3]],color)}
    }
    fun pad(a:V3,b:V3,width:Float,thickness:Float,color:Color) {
        val across=right*width;val normal=right.cross((b-a).unit())*thickness
        quad(a-across-normal,a+across-normal,b+across-normal,b-across-normal,color)
        quad(a-across+normal,b-across+normal,b+across+normal,a+across+normal,color)
        quad(a-across-normal,b-across-normal,b-across+normal,a-across+normal,color)
        quad(a+across-normal,a+across+normal,b+across+normal,b+across-normal,color)
        quad(a-across-normal,a-across+normal,a+across+normal,a+across-normal,color)
        quad(b-across-normal,b+across-normal,b+across+normal,b-across+normal,color)
    }
}
internal fun buildModel(requested: Exercise,p: Float,highlight: Boolean,anatomyOnly: Boolean=false,cyclePhase:Float?=null,mirrored:Boolean=false,economical:Boolean=false,athlete:ExerciseAthleteVariant=ExerciseAthleteVariant.Female,athleteBlend:Float=if(athlete==ExerciseAthleteVariant.Male)1f else 0f, b: MeshBuilder = MeshBuilder()): List<Face> {
    val e = if (requested.custom) requested else TrainingVariationCatalog.find(requested.name)?.let { v ->
        DemoExercises.first { it.name == v.base }
    } ?: requested
    val pose=if(anatomyOnly)BodyPose(V3(0f,.94f,0f),V3(0f,1.45f,0f),V3(0f,1.69f,0f),listOf(V3(-.28f,1.17f,.01f),V3(.28f,1.17f,.01f)),listOf(V3(-.33f,.94f,.05f),V3(.33f,.94f,.05f)),listOf(V3(-.16f,.51f,.04f),V3(.16f,.51f,.04f)),listOf(V3(-.18f,.07f,.04f),V3(.18f,.07f,.04f))) else poseFor(requested,p,cyclePhase)
    b.clear(pose.right, economical)
    val dark=Color(0xFF53535B);val gear=Color(0xFF8E8E93)
    val axis=(pose.shoulders-pose.hips).unit();val normal=if(anatomyOnly)Z else bodyFront(e,pose)
    buildRoundedExerciseAthlete(b,e,pose,p,axis,normal,highlight,athlete,athleteBlend,anatomyOnly=anatomyOnly)
    if(anatomyOnly)return if(mirrored)reflectedExerciseFaces(b.faces) else b.faces
    val movement=guideFor(e.name)?.movement
    when (e.name) {
        "Treadmill walking" -> {
            b.box(V3(0f,.035f,0f),V3(.43f,.035f,.72f),dark)
            for (x in listOf(-.37f,.37f)) {
                b.tube(V3(x,.07f,-.60f),V3(x,.07f,.50f),.025f,.025f,gear)
                b.tube(V3(x,.07f,.48f),V3(x,.92f,.65f),.028f,.028f,gear)
            }
            b.box(V3(0f,.94f,.65f),V3(.43f,.045f,.06f),dark)
        }
        "Stationary cycling" -> {
            b.tube(V3(-.16f,.35f,.22f),V3(.16f,.35f,.22f),.175f,.175f,dark)
            b.tube(V3(0f,.35f,.22f),V3(0f,.70f,.02f),.035f,.035f,gear)
            b.tube(V3(0f,.35f,.22f),V3(0f,.91f,.40f),.035f,.035f,gear)
            b.tube(V3(-.20f,.69f,.02f),V3(.20f,.69f,.02f),.055f,.055f,dark)
            b.tube(V3(-.30f,1.12f,.48f),V3(.30f,1.12f,.48f),.025f,.025f,gear)
        }
        "Rowing machine" -> {
            b.box(V3(0f,.055f,.10f),V3(.22f,.045f,.76f),dark)
            b.tube(V3(-.20f,.10f,.78f),V3(.20f,.10f,.78f),.03f,.03f,gear)
            b.box(V3(0f,.18f,.60f),V3(.25f,.055f,.14f),dark)
            b.tube(V3(-.18f,.22f,.58f),V3(.18f,.22f,.58f),.025f,.025f,gear)
        }
        "Elliptical trainer" -> {
            for (x in listOf(-.18f,.18f)) {
                b.box(V3(x,.12f,.04f),V3(.12f,.035f,.34f),dark)
                b.tube(V3(x,.06f,-.34f),V3(x,.72f,-.05f),.025f,.025f,gear)
                b.tube(V3(x,.06f,.40f),V3(x,.72f,.12f),.025f,.025f,gear)
                b.tube(V3(x,.72f,-.05f),V3(x,.72f,.12f),.026f,.026f,dark)
            }
            b.tube(V3(-.36f,.68f,.16f),V3(.36f,.68f,.16f),.025f,.025f,gear)
        }
        "Stair climbing machine" -> {
            b.box(V3(0f,.055f,.02f),V3(.38f,.055f,.50f),dark)
            for (x in listOf(-.31f,.31f)) {
                b.tube(V3(x,.10f,-.25f),V3(x,.10f,.35f),.025f,.025f,gear)
                b.tube(V3(x,.10f,.35f),V3(x,1.30f,.48f),.028f,.028f,gear)
            }
            b.tube(V3(-.31f,1.30f,.48f),V3(.31f,1.30f,.48f),.03f,.03f,dark)
        }
        else -> Unit
    }
    if(movement==Movement.Bench||movement==Movement.LyingExtension||e.name in setOf("Dumbbell chest fly","Incline dumbbell chest fly")){
        // Match the pad to the measured back plane, including the head support.
        val inclineBench=e.name.startsWith("Incline")
        val tail=pose.hips-axis*(if(inclineBench).06f else .25f)-normal*.195f
        val top=pose.head+axis*.14f-normal*.195f
        b.pad(tail,top,.20f,.055f,dark)
        if(inclineBench) {
            b.pad(V3(0f,.33f,-.14f),V3(0f,.36f,-.42f),.19f,.048f,dark)
            b.box(V3(0f,.17f,-.35f),V3(.05f,.17f,.035f),gear)
            b.box(V3(0f,.025f,-.35f),V3(.20f,.025f,.035f),dark)
            val rear=mix(tail,top,.82f);val halfHeight=(rear.y-.055f).coerceAtLeast(.06f)/2
            b.box(V3(0f,halfHeight,rear.z),V3(.055f,halfHeight,.035f),gear)
            b.box(V3(0f,.025f,rear.z),V3(.20f,.025f,.035f),dark)
        } else {
            listOf(mix(tail,top,.12f),mix(tail,top,.88f)).forEach{point->
                val halfHeight=(point.y-.055f).coerceAtLeast(.06f)/2
                b.box(V3(0f,halfHeight,point.z),V3(.055f,halfHeight,.035f),gear)
                b.box(V3(0f,.025f,point.z),V3(.24f,.025f,.035f),dark)
            }
            if(e.name.startsWith("Decline")) {
                b.tube(V3(-.30f,.46f,-.64f),V3(.30f,.46f,-.64f),.055f,.055f,dark)
                b.tube(V3(-.30f,.24f,-.78f),V3(.30f,.24f,-.78f),.045f,.045f,dark)
            }
        }
    }
    if(movement==Movement.BenchDip)b.box(V3(0f,.225f,-.36f),V3(.44f,.225f,.21f),dark)
    if(movement==Movement.HackSquat) {
        val backBottom=pose.hips-axis*.10f-normal*.19f;val backTop=pose.head+axis*.08f-normal*.19f
        b.pad(backBottom,backTop,.24f,.05f,dark)
        val rail=V3(0f,.866f,-.50f)
        for(x in listOf(-.38f,.38f)) {
            b.tube(V3(x,.05f,.62f),V3(x,.05f,.62f)+rail*1.75f,.032f,.032f,gear)
            b.tube(V3(x,.04f,-.62f),V3(x,.04f,.66f),.032f,.032f,gear)
            b.tube(pose.shoulders+V3(x*.55f,.11f,-.02f),pose.shoulders+V3(x*.55f,-.03f,.16f),.055f,.055f,dark)
        }
        b.pad(V3(0f,.06f,.36f),V3(0f,.36f,.66f),.34f,.045f,dark)
    }
    if(e.name=="Chest-supported dumbbell row") {
        val incline=axis
        val padBot=pose.hips-incline*.18f+normal*.145f
        val padTop=pose.shoulders-incline*.055f+normal*.145f
        b.pad(padBot,padTop,.15f,.045f,dark)
        b.box(V3(0f,padBot.y*.5f,padBot.z),V3(.05f,padBot.y*.5f,.035f),gear)
        val midPad=mix(padBot,padTop,.38f)
        b.box(V3(0f,midPad.y*.5f,midPad.z),V3(.05f,midPad.y*.5f,.035f),gear)
    }
    if(e.name in setOf("Lat pulldown","Close-grip lat pulldown","Seated cable row")) {
        b.box(V3(0f,.41f,-.03f),V3(.22f,.05f,.24f),dark)
        b.box(V3(0f,.2f,-.03f),V3(.05f,.2f,.08f),gear)
        if(e.name in listOf("Lat pulldown","Close-grip lat pulldown")) {
            b.tube(V3(-.30f,.65f,.29f),V3(.30f,.65f,.29f),.065f,.065f,dark)
            b.tube(V3(.30f,.22f,.29f),V3(.30f,.65f,.29f),.025f,.025f,gear)
        } else for(x in listOf(-.18f,.18f))b.box(V3(x,.15f,.78f),V3(.10f,.12f,.035f),dark)
    }
    if(movement in setOf(Movement.LegSwing,Movement.SingleCalf,Movement.QuadStretch)) {
        val x=if(movement==Movement.QuadStretch)-.75f else .75f
        for(z in listOf(-.40f,.40f))b.box(V3(x,.80f,z),V3(.025f,.80f,.025f),gear)
        b.box(V3(x,1.60f,0f),V3(.025f,.025f,.42f),gear)
        pose.hands.filter{abs(it.x)>.60f}.forEach{h->b.box(V3(x,h.y,h.z),V3(.025f,.075f,.07f),gear)}
    }
    if(e.name=="Wall push-up"||movement==Movement.CalfStretch) {
        // An open wall frame shows the contact plane without hiding the body.
        val z=if(e.name=="Wall push-up").53f else .71f
        for(x in listOf(-.60f,.60f))b.box(V3(x,1f,z),V3(.025f,1f,.025f),gear)
        for(y in listOf(.03f,1.97f))b.box(V3(0f,y,z),V3(.60f,.025f,.025f),gear)
        pose.hands.forEach{b.box(V3(it.x,it.y,z),V3(.07f,.08f,.025f),gear)}
    }
    if(e.name=="Incline push-up"){
        b.box(V3(0f,.340f,.72f),V3(.49f,.04f,.26f),dark)
        for (x in listOf(-.38f,.38f)) for (z in listOf(.55f,.89f)) {
            b.box(V3(x,.17f,z),V3(.033f,.17f,.033f),gear)
        }
    }
    if(e.name=="Decline push-up")b.box(V3(0f,.19f,-.94f),V3(.40f,.19f,.22f),dark)
    if (movement == Movement.WallSit) b.box(V3(0f,.85f,-.39f),V3(.65f,.85f,.025f),gear)
    if (e.name == "Wall tibialis raise") {
        for (x in listOf(-.60f,.60f)) b.box(V3(x,1f,-.37f),V3(.025f,1f,.025f),gear)
        for (y in listOf(.025f,1.975f)) b.box(V3(0f,y,-.37f),V3(.60f,.025f,.025f),gear)
    }
    if (movement == Movement.WallSlide) b.box(V3(0f,1.11f,-.16f),V3(.72f,1.11f,.025f),gear)
    if(movement==Movement.ChestStretch){b.box(V3(-.61f,1.0f,0f),V3(.035f,1f,.10f),gear);b.box(V3(0f,2.0f,0f),V3(.65f,.035f,.10f),gear)}
    if(movement==Movement.SlidingCurl)pose.feet.forEach{b.box(it+V3(0f,-.055f,0f),V3(.09f,.015f,.14f),gear)}
    if(e.name in setOf("Band-assisted pull-up","Negative pull-up")) {
        if (e.name == "Negative pull-up") b.box(V3(.55f,.2325f,-.15f),V3(.22f,.2325f,.22f),dark)
        else {
            val anchor=V3(0f,2.03f,.04f)
            val pad=pose.feet[0]+V3(0f,-.066f,.065f)
            val width=.056f
            val tension=(1f-p).coerceIn(0f,1f)
            val band=Color(0xFF667582)
            for (side in listOf(-1f,1f)) {
                val lower=pad+X*(width*side)
                val mid=mix(anchor,lower,.53f)+X*(side*.08f*(1f-tension))
                b.tube(anchor+X*(side*.015f),mid,.013f,.013f,band)
                b.tube(mid,lower,.013f,.013f,band)
            }
            b.tube(pad-X*width,pad+X*width,.013f,.013f,band)
        }
    }
    if(e.name=="Single-arm cable lateral raise") {
        val anchor=V3(.72f,.08f,.40f);b.tube(pose.hands[0],anchor,.008f,.008f,gear);b.box(V3(.78f,.80f,.40f),V3(.06f,.80f,.06f),gear);b.box(V3(.78f,.08f,.40f),V3(.20f,.08f,.15f),dark)
    }
    if(movement==Movement.ReversePecDeck) {
        b.box(V3(0f,.43f,0f),V3(.24f,.05f,.27f),dark);b.box(V3(0f,.21f,0f),V3(.05f,.21f,.08f),gear)
        b.pad(V3(0f,.70f,.19f),V3(0f,1.20f,.19f),.20f,.05f,dark)
        for(i in 0..1){val side=if(i==0)-1f else 1f;val pivot=V3(side*.25f,1.55f,0f);val column=V3(side*.70f,1.55f,.80f)
            b.tube(V3(column.x,.05f,column.z),column,.03f,.03f,gear);b.tube(column,pivot,.03f,.03f,gear);b.tube(pivot,pose.hands[i]+Y*.12f,.025f,.025f,gear);b.tube(pose.hands[i]-Y*.10f,pose.hands[i]+Y*.12f,.022f,.022f,dark)}
    }
    if(e.equipment=="Machine"&&movement in setOf(Movement.ChestPress,Movement.LegPress,Movement.LegExtension,Movement.LegCurl)) {
        val seatZ=if(movement==Movement.LegPress)-.28f else .10f
        val seatY=if(movement==Movement.LegExtension||movement==Movement.LegCurl).46f else .43f
        b.box(V3(0f,seatY,seatZ),V3(.28f,.05f,.29f),dark)
        b.box(V3(0f,seatY/2,seatZ),V3(.06f,seatY/2,.10f),gear)
        val backZ=if(movement==Movement.LegPress)-.65f else -.20f
        b.pad(V3(0f,seatY,backZ+.10f),V3(0f,1.18f,backZ-.10f),.23f,.055f,dark)
        b.box(V3(.53f,.45f,-.32f),V3(.13f,.45f,.14f),gear)
        for(y in listOf(.18f,.24f,.30f,.36f))b.box(V3(.53f,y,-.16f),V3(.10f,.02f,.04f),dark)
        if(movement==Movement.ChestPress) {
            pose.hands.forEachIndexed{i,h->val side=if(i==0)-1f else 1f
                val pivot=V3(side*.43f,1.56f,-.22f)
                val handleTop=h+Y*.10f
                val handleBot=h-Y*.09f
                b.tube(V3(side*.43f,.06f,-.22f),pivot,.032f,.032f,gear)
                b.tube(pivot,handleTop,.024f,.024f,gear)
                b.tube(handleBot,handleTop,.024f,.024f,dark)
            }
        } else if(movement==Movement.LegPress) {
            val plateZ=pose.feet.first().z+.12f
            b.box(V3(0f,.48f,plateZ),V3(.34f,.27f,.045f),dark)
            for(x in listOf(-.32f,.32f)) {
                b.tube(V3(x,.12f,-.1f),V3(x,.12f,1.02f),.035f,.035f,gear)
                b.tube(V3(x,.12f,plateZ),V3(x,.48f,plateZ),.025f,.025f,gear)
            }
        } else {
            val shin=limbAnterior((pose.feet[0]-pose.knees[0]).unit(),axis,normal)
            val roller=mix(pose.feet[0],pose.feet[1],.5f)+shin*(if(movement==Movement.LegCurl)-.065f else .065f)
            b.tube(roller-X*.30f,roller+X*.30f,.065f,.065f,dark)
            b.tube(V3(.32f,pose.knees[0].y,pose.knees[0].z),roller+X*.32f,.03f,.03f,gear)
            if(movement==Movement.LegCurl)b.tube(V3(-.29f,.68f,.29f),V3(.29f,.68f,.29f),.065f,.065f,dark)
        }
    }
    if(e.name in setOf("Seated dumbbell shoulder press","Seated machine shoulder press","Concentration curl","Incline dumbbell curl","EZ-bar preacher curl","Pec deck fly","Seated calf raise")) {
        b.box(V3(0f,.43f,0f),V3(.25f,.05f,.27f),dark);b.box(V3(0f,.21f,0f),V3(.05f,.21f,.08f),gear)
        if(e.name in setOf("Seated dumbbell shoulder press","Seated machine shoulder press","Incline dumbbell curl","Pec deck fly")) {
            val brBot=pose.hips-axis*.10f-normal*.195f;val brTop=pose.head+axis*.10f-normal*.195f
            b.pad(brBot,brTop,.22f,.05f,dark)
            val strutTop=mix(brBot,brTop,.72f)-normal*.045f
            b.tube(V3(0f,.21f,0f),strutTop,.03f,.03f,gear)
        }
        if(e.name=="Seated machine shoulder press")for(i in 0..1) {
            val side=if(i==0)-1f else 1f;val h=pose.hands[i];val post=machineShoulderPivot(side)
            b.tube(V3(post.x,.05f,post.z),post,.03f,.03f,gear)
            b.tube(post,machineShoulderLever(side,p),.025f,.025f,gear)
            b.tube(h-X*.08f,h+X*.08f,.025f,.025f,dark)
        }
        if(e.name=="EZ-bar preacher curl") {
            b.pad(V3(0f,.92f,.12f),V3(0f,.68f,.36f),.29f,.030f,dark)
            b.tube(V3(0f,.05f,.24f),V3(0f,.78f,.24f),.03f,.03f,gear)
        }
        if(e.name=="Seated calf raise") {
            val y=pose.knees.first().y+.09f
            b.box(V3(0f,y,.34f),V3(.29f,.06f,.10f),dark)
            b.box(V3(0f,.05f,.54f),V3(.32f,.05f,.07f),gear)
            b.tube(V3(.38f,.08f,.34f),V3(.38f,.96f,.34f),.03f,.03f,gear)
            b.box(V3(.38f,y,.34f),V3(.055f,.065f,.055f),gear)
            b.tube(V3(.38f,y,.34f),V3(.65f,y,.34f),.02f,.02f,gear)
            b.tube(V3(.46f,y,.34f),V3(.54f,y,.34f),.16f,.16f,dark)
        }
        if(e.name=="Pec deck fly")for(i in 0..1) {
            val side=if(i==0)-1f else 1f;val h=pose.hands[i];val pivot=V3(side*.25f,1.45f,0f);val column=V3(side*.56f,1.45f,-.28f)
            b.tube(V3(column.x,.06f,column.z),column,.03f,.03f,gear);b.tube(column,pivot,.03f,.03f,gear);b.tube(pivot,h+Y*.12f,.025f,.025f,gear);b.tube(h-Y*.10f,h+Y*.12f,.025f,.025f,dark)
        }
    }
    if(movement==Movement.OneArmRow){b.box(V3(.25f,.39f,.04f),V3(.26f,.055f,.72f),dark);for(z in listOf(-.5f,.56f))b.box(V3(.25f,.17f,z),V3(.24f,.17f,.035f),gear)}
    if(movement==Movement.SplitSquat&&e.name!="Bodyweight split squat")b.box(V3(0f,.20f,-.72f),V3(.42f,.20f,.17f),dark)
    if(movement==Movement.StepUp)b.box(V3(0f,.15f,.37f),V3(.40f,.15f,.26f),dark)
    if(movement==Movement.HipThrust)b.box(V3(0f,.22f,-.62f),V3(.50f,.22f,.20f),dark)
    if(movement==Movement.LyingLegCurl) {
        b.pad(V3(0f,.45f,-.6f),V3(0f,.43f,.76f),.26f,.06f,dark)
        for(z in listOf(-.46f,.58f))b.box(V3(0f,.20f,z),V3(.24f,.20f,.035f),gear)
        val shin=limbAnterior((pose.feet[0]-pose.knees[0]).unit(),axis,normal)
        val roller=mix(pose.feet[0],pose.feet[1],.5f)-shin*.065f
        b.tube(roller-X*.30f,roller+X*.30f,.065f,.065f,dark);b.tube(V3(.34f,pose.knees[0].y,pose.knees[0].z),roller+X*.34f,.03f,.03f,gear)
    }
    if(movement==Movement.SledLegPress) {
        b.pad(V3(0f,.24f,-.35f),V3(0f,.49f,-.85f),.25f,.06f,dark)
        val plate=mix(pose.feet[0],pose.feet[1],.5f)+V3(0f,.07f,.07f)
        b.pad(plate+V3(0f,-.20f,.20f),plate+V3(0f,.20f,-.20f),.34f,.04f,dark)
        for(x in listOf(-.37f,.37f)) {
            b.tube(V3(x,.42f,-.06f),V3(x,1.24f,.76f),.03f,.03f,gear)
            b.tube(V3(x,.05f,-.40f),V3(x,.42f,-.06f),.03f,.03f,gear)
            b.tube(V3(x,.05f,.76f),V3(x,1.24f,.76f),.03f,.03f,gear)
        }
        b.tube(plate-X*.55f,plate+X*.55f,.025f,.025f,gear)
        for(x in listOf(-.46f,.46f))b.tube(plate+X*(x-.04f),plate+X*(x+.04f),.15f,.15f,dark)
    }
    if(movement==Movement.Dip)for(x in listOf(-.32f,.32f)) {
        b.tube(V3(x,1f,-.35f),V3(x,1f,.45f),.03f,.03f,gear)
        for(z in listOf(-.30f,.40f))b.tube(V3(x,.03f,z),V3(x,1f,z),.03f,.03f,gear)
    }
    if(movement in listOf(Movement.PullUp,Movement.Hang,Movement.HangingKneeRaise)||(movement==Movement.LegRaise&&e.equipment=="Pull-up bar")||e.name=="Inverted row") {
        val barY=if(e.name=="Inverted row")1.05f else if(movement==Movement.LegRaise&&e.equipment=="Pull-up bar")2.12f else 2.03f;val barZ=if(e.name=="Inverted row").50f else .04f
        b.tube(V3(-.65f,barY,barZ),V3(.65f,barY,barZ),.025f,.025f,gear)
        for(x in listOf(-.65f,.65f))b.tube(V3(x,0f,barZ),V3(x,barY,barZ),.025f,.025f,gear)
    }
    if(e.name=="Landmine T-bar row") {
        val rig=landmineRig(p)
        b.tube(rig.anchor,rig.tip,.022f,.022f,gear)
        b.tube(rig.plate-rig.direction*.038f,rig.plate+rig.direction*.038f,.115f,.115f,dark)
        b.tube(rig.plate-rig.direction*.042f,rig.plate+rig.direction*.042f,.042f,.042f,gear)
        b.tube(rig.grip-X*.16f,rig.grip+X*.16f,.02f,.02f,gear)
        b.box(rig.anchor,V3(.16f,.045f,.20f),gear)
    } else if(e.equipment in setOf("Barbell","EZ-bar","Smith machine")){
        val bar=when {
            e.name=="Barbell front squat"->mix(pose.hands[0],pose.hands[1],.5f)
            e.name=="Barbell good morning"->{val u=(pose.shoulders-pose.hips).unit();val f=X.cross(u).unit();pose.shoulders+u*.02f-f*.11f}
            movement==Movement.Squat->pose.shoulders+V3(0f,.02f,-.11f)
            movement==Movement.HipThrust->mix(pose.hands[0],pose.hands[1],.5f)
            else->mix(pose.hands[0],pose.hands[1],.5f)
        }
        b.tube(bar-X*.75f,bar+X*.75f,.018f,.018f,gear)
        for(side in listOf(-1f,1f)){val c=bar+X*(.56f*side);val radius=if(movement==Movement.Deadlift).23f else .18f;b.tube(c-X*.055f,c+X*.055f,radius,radius,dark);b.tube(c-X*.058f,c+X*.058f,.055f,.055f,gear)}
        if(e.equipment=="EZ-bar")for(side in listOf(-1f,1f))b.tube(bar+X*(side*.10f)+Z*.035f,bar+X*(side*.28f)-Z*.035f,.025f,.025f,gear)
        if(e.equipment=="Smith machine")for(x in listOf(-.73f,.73f)){b.tube(V3(x,.02f,bar.z),V3(x,2.05f,bar.z),.03f,.03f,gear);b.box(V3(x,.03f,bar.z),V3(.12f,.03f,.30f),dark);b.box(V3(x,.38f,bar.z),V3(.07f,.04f,.08f),dark)}
        if(movement==Movement.HipThrust)b.tube(bar-X*.18f,bar+X*.18f,.065f,.065f,dark)
    } else if(e.equipment=="Dumbbells") {
        if(e.name=="Goblet squat") {
            val c=mix(pose.hands[0],pose.hands[1],.5f)-Y*.08f
            b.tube(c-Y*.12f,c+Y*.12f,.016f,.016f,gear)
            for(side in listOf(-1f,1f))b.box(c+Y*(.11f*side),V3(.085f,.045f,.085f),dark)
        } else if(movement==Movement.OverheadExtension) {
            val handMid=mix(pose.hands[0],pose.hands[1],.5f)
            val elbowMid=mix(pose.elbows[0],pose.elbows[1],.5f)
            val dbAxis=(handMid-elbowMid).unit()
            val dbSide=dbAxis.cross(X).unit()
            val c=handMid+dbAxis*.03f
            b.tube(c-dbAxis*.115f,c+dbAxis*.115f,.016f,.016f,gear)
            for(side in listOf(-1f,1f))b.box(c+dbAxis*(.105f*side),V3(.085f,.042f,.085f),dark,X,dbAxis,dbSide)
        } else pose.hands.forEachIndexed{i,h->if(i==0||e.name !in setOf("One-arm dumbbell row","Concentration curl","Dumbbell triceps kickback")) {
            val hand=handBasis(e,pose,i,p);val sideSign=if(i==0)-1f else 1f
            val direction=when(movement) {
                Movement.ShoulderPress,Movement.Bench,Movement.FloorPress,Movement.Thruster -> X
                Movement.Lunge,Movement.SplitSquat,Movement.StepUp,Movement.CalfRaise,Movement.Shrug,Movement.Carry,Movement.ForwardLunge -> Z
                Movement.ArnoldPress -> {
                    val rot=smoothStep((p/.7f).coerceAtMost(1f))
                    V3(cos(PI.toFloat()*rot),0f,sideSign*sin(PI.toFloat()*rot)).unit()
                }
                else -> hand.across
            }
            val dbUp=projectedFront(direction,hand.along)
            val dbFront=direction.cross(dbUp).unit()
            b.tube(h-direction*.102f,h+direction*.102f,.015f,.015f,gear)
            for(side in listOf(-1f,1f))b.box(h+direction*(.095f*side),V3(.042f,.056f,.056f),dark,direction,dbUp,dbFront)
        }}
    } else if(e.equipment in listOf("Cable","Resistance bands")&&e.name!="Single-arm cable lateral raise"&&movement !in listOf(Movement.CableKickback,Movement.LateralBandWalk,Movement.PallofPress)) {
        val towerZ=1.02f
        val anchor=when(movement){
            Movement.Row->V3(0f,if(e.equipment=="Resistance bands") 1.14f else .88f,1.12f)
            Movement.Curl->if(e.equipment=="Cable")V3(0f,.08f,towerZ) else V3(0f,.02f,.03f)
            Movement.FacePull->V3(0f,1.55f,towerZ)
            Movement.OverheadExtension->V3(0f,.10f,-.95f)
            Movement.Pulldown->if(e.equipment=="Cable")V3(0f,2.08f,.20f) else V3(0f,2.08f,towerZ)
            Movement.Pushdown->V3(0f,2.08f,.48f)
            Movement.CableCrunch->V3(0f,2.02f,.70f)
            Movement.StraightPulldown->V3(0f,2.08f,.76f)
            else->V3(0f,2.08f,towerZ)
        }
        val colZ=if(movement==Movement.Row)1.12f else if(movement==Movement.OverheadExtension)-.95f else towerZ
        if(movement==Movement.BandPullApart) {
            b.tube(pose.hands[0],pose.hands[1],.012f,.012f,gear)
        } else if(movement==Movement.Fly) {
            pose.hands.forEachIndexed { i, hand ->
                val anchor = V3(if(i==0)-.95f else .95f,1.40f,-.15f)
                val grip = handBasis(e,pose,i,p).across * .061f
                b.tube(hand,anchor,.009f,.009f,gear)
                b.tube(hand-grip,hand+grip,.015f,.015f,dark)
                b.box(V3(anchor.x,1f,anchor.z),V3(.035f,1f,.05f),gear)
            }
        } else {
            if(e.equipment=="Cable") {
                b.box(V3(0f,1.02f,colZ),V3(.042f,1.02f,.042f),gear);b.box(V3(0f,.14f,colZ),V3(.18f,.14f,.12f),dark)
                if(abs(anchor.z-colZ)>.05f)b.tube(V3(0f,anchor.y,colZ),anchor,.028f,.028f,gear)
            }
            val h=mix(pose.hands[0],pose.hands[1],.5f)
            if (e.equipment == "Resistance bands" && movement in setOf(Movement.Row,Movement.Pulldown)) {
                val post=anchor+Z*.045f
                b.tube(V3(post.x,.065f,post.z),post+Y*.11f,.033f,.033f,dark)
                b.box(V3(post.x,.045f,post.z),V3(.19f,.045f,.15f),dark)
                b.tube(anchor-X*.055f,anchor+X*.055f,.026f,.026f,gear)
            }
            if(e.equipment=="Resistance bands")pose.hands.forEachIndexed{i,h->b.tube(h,if(movement==Movement.Curl)pose.feet[i]-Y*.05f else anchor,.009f,.009f,gear)}
            else if(e.name in setOf("Cable face pull","Rope triceps pushdown","Cable overhead triceps extension","Cable crunch","Cable hammer curl")) {
                val junction=when(movement) {
                    Movement.OverheadExtension -> h - Z*.14f
                    Movement.CableCrunch -> h + Y*.14f + Z*.06f
                    else -> h + Z*.14f + Y*.06f
                }
                pose.hands.forEach{b.tube(it,junction,.014f,.014f,dark);b.ball(it,V3(.025f,.025f,.025f),dark)}
                b.tube(junction,anchor,.008f,.008f,gear)
            } else {
                val width=if(e.name=="Close-grip lat pulldown").12f else if(movement==Movement.Pulldown).53f else if(movement==Movement.Row).23f else .36f
                b.tube(h-X*width,h+X*width,.022f,.022f,dark);b.tube(h,anchor,.008f,.008f,gear)
            }
        }
    }
    val eqDark=Color(0xFF282C33);val eqMid=Color(0xFF4F5663);val eqMetal=Color(0xFF9EA6B2);val eqBand=Color(0xFFC84B31)
    when(movement) {
        Movement.HipAbduction,Movement.HipAdduction->{
            val seatC=V3(0f,pose.hips.y-.045f,pose.hips.z+.06f)
            b.chamferBox(seatC,V3(.22f,.04f,.24f),eqMid)
            b.box(V3(0f,(seatC.y-.04f)*.5f,seatC.z),V3(.055f,(seatC.y-.04f)*.5f,.055f),eqDark)
            val backDir=(pose.shoulders-pose.hips).unit();val backNorm=X.cross(backDir).unit()
            b.chamferBox(mix(pose.hips,pose.shoulders,.48f)-backNorm*.14f,V3(.18f,.28f,.035f),eqMid,X,backDir,backNorm)
            b.box(V3(0f,.24f,.66f),V3(.14f,.20f,.10f),eqDark)
            b.tube(V3(0f,.04f,seatC.z),V3(0f,.04f,.66f),.032f,.032f,eqDark)
            b.tube(V3(0f,.04f,.28f),V3(.58f,.04f,.28f),.030f,.030f,eqDark)
            b.box(V3(.58f,.52f,.28f),V3(.13f,.50f,.14f),eqDark)
            for(y in listOf(.18f,.25f,.32f,.39f,.46f))b.box(V3(.58f,y,.43f),V3(.10f,.022f,.025f),eqMid)
            val sign=if(movement==Movement.HipAbduction)1f else -1f
            listOf(-1f to 0,1f to 1).forEach{(side,idx)->
                val thighAnchor=mix(pose.hips+V3(side*.14f,0f,0f),pose.knees[idx],.72f)
                val shinFront=(pose.knees[idx]-(pose.hips+V3(side*.14f,0f,0f))).unit()
                val padC=thighAnchor+X*(side*sign*.078f)
                val piv=V3(side*.18f,seatC.y,seatC.z+.16f)
                b.tube(piv,padC,.020f,.020f,eqMetal)
                b.tube(padC-shinFront*.085f,padC+shinFront*.085f,.040f,.040f,eqDark)
                b.tube(V3(pose.hands[idx].x,seatC.y,pose.hands[idx].z),pose.hands[idx]+Y*.04f,.015f,.015f,eqDark)
            }
        }
        Movement.CableKickback->{
            b.box(V3(0f,1.02f,.74f),V3(.08f,1.00f,.08f),eqDark)
            b.box(V3(0f,.12f,.80f),V3(.18f,.12f,.18f),eqDark)
            pose.hands.forEach{h->b.tube(V3(0f,h.y,.68f),h,.016f,.016f,eqMetal)}
            b.tube(pose.feet[0]-Y*.025f,pose.feet[0]+Y*.045f,.056f,.056f,eqDark)
            b.tube(V3(0f,.14f,.64f),pose.feet[0]+Z*.04f,.006f,.006f,eqMetal)
        }
        Movement.LateralBandWalk->{
            val l=mix(pose.knees[0],pose.feet[0],.22f)-X*.055f;val r=mix(pose.knees[1],pose.feet[1],.22f)+X*.055f
            val fOff=Z*.055f;val bOff=-Z*.055f
            b.tube(l+fOff,r+fOff,.012f,.012f,eqBand);b.tube(l+bOff,r+bOff,.012f,.012f,eqBand)
            b.tube(l+fOff,l+bOff,.012f,.012f,eqBand);b.tube(r+fOff,r+bOff,.012f,.012f,eqBand)
        }
        Movement.BackExtension->{
            val fDir=V3(0f,-.56f,-.60f).unit()
            b.box(V3(0f,.025f,-.52f),V3(.26f,.025f,.44f),eqDark)
            b.tube(V3(0f,.19f,-.86f),V3(0f,.75f,-.19f),.036f,.036f,eqDark)
            b.tube(V3(0f,.04f,-.18f),V3(0f,.75f,-.19f),.034f,.034f,eqMetal)
            b.chamferBox(pose.hips+V3(0f,-.085f,.01f),V3(.22f,.045f,.13f),eqMid,X,(Y-fDir*.4f).unit(),fDir)
            val ankleMid=mix(pose.feet[0],pose.feet[1],.5f);val shinNorm=X.cross(fDir).unit()
            b.tube(ankleMid-X*.24f-shinNorm*.065f,ankleMid+X*.24f-shinNorm*.065f,.040f,.040f,eqDark)
            b.box(ankleMid-fDir*.08f-shinNorm*.03f,V3(.24f,.02f,.10f),eqMetal,X,fDir,shinNorm)
        }
        Movement.SeatedMachineRow->{
            b.chamferBox(V3(0f,.51f,.06f),V3(.18f,.04f,.18f),eqMid)
            b.box(V3(0f,.24f,.06f),V3(.05f,.24f,.05f),eqDark)
            b.tube(V3(0f,.04f,.06f),V3(0f,.04f,.76f),.032f,.032f,eqDark)
            b.tube(V3(0f,.04f,.64f),V3(0f,.86f,.24f),.030f,.030f,eqDark)
            b.chamferBox(V3(0f,.98f,.21f),V3(.14f,.18f,.035f),eqMid)
            for(side in listOf(-1f,1f))b.tube(V3(side*.24f,.04f,.76f),V3(side*.24f,1.08f,.76f),.026f,.026f,eqDark)
            b.tube(V3(-.24f,.04f,.76f),V3(.58f,.04f,.76f),.028f,.028f,eqDark)
            b.box(V3(.58f,.56f,.76f),V3(.13f,.54f,.14f),eqDark)
            for(y in listOf(.18f,.25f,.32f,.39f,.46f,.53f))b.box(V3(.58f,y,.91f),V3(.10f,.022f,.025f),eqMid)
            listOf(-1f to 0,1f to 1).forEach{(side,idx)->
                val h=pose.hands[idx]
                b.tube(V3(side*.24f,1.06f,.76f),h,.019f,.019f,eqMetal)
                b.tube(h-Y*.09f,h+Y*.09f,.018f,.018f,eqDark)
            }
        }
        Movement.AbWheel->{
            val midH=mix(pose.hands[0],pose.hands[1],.5f)
            b.tube(midH-X*.025f,midH+X*.025f,.125f,.125f,eqDark,16)
            b.tube(midH-X*.028f,midH+X*.028f,.072f,.072f,eqBand,14)
            b.tube(pose.hands[0]-X*.045f,pose.hands[1]+X*.045f,.018f,.018f,eqMetal)
        }
        Movement.PallofPress->{
            val midH=mix(pose.hands[0],pose.hands[1],.5f)
            b.tube(midH-Y*.07f,midH+Y*.07f,.016f,.016f,eqDark)
            b.tube(midH+Y*.05f,midH+X*.09f,.008f,.008f,eqDark)
            b.tube(midH-Y*.05f,midH+X*.09f,.008f,.008f,eqDark)
            if(e.equipment=="Cable") {
                b.box(V3(.95f,.96f,.16f),V3(.14f,.96f,.14f),eqDark)
                b.tube(midH+X*.09f,V3(.82f,1.22f,.16f),.006f,.006f,eqMetal)
            } else {
                b.tube(V3(.95f,0f,.16f),V3(.95f,1.75f,.16f),.032f,.032f,eqDark)
                b.box(V3(.95f,.02f,.16f),V3(.16f,.02f,.16f),eqDark)
                b.tube(midH+X*.09f,V3(.92f,1.22f,.16f),.011f,.011f,eqBand)
            }
        }
        Movement.KettlebellSwing->{
            val midH=mix(pose.hands[0],pose.hands[1],.5f)
            val armDir=(midH-(pose.shoulders+Y*.03f)).unit()
            val kbCenter=midH+armDir*.145f
            b.tube(pose.hands[0]-X*.045f,pose.hands[1]+X*.045f,.017f,.017f,eqMetal)
            b.tube(pose.hands[0]-X*.04f,kbCenter-X*.055f,.016f,.018f,eqMetal)
            b.tube(pose.hands[1]+X*.04f,kbCenter+X*.055f,.016f,.018f,eqMetal)
            b.ball(kbCenter,V3(.095f,.095f,.095f),eqDark,armDir,X)
        }
        Movement.JumpRope->{
            pose.hands.forEach{h->b.tube(h-Y*.03f,h+Y*.09f,.015f,.015f,eqDark)}
            val tipL=pose.hands[0]-Y*.03f;val tipR=pose.hands[1]-Y*.03f
            val theta=2f*PI.toFloat()*p;val pivY=(tipL.y+tipR.y)*.5f;val pivZ=(tipL.z+tipR.z)*.5f
            val yAmp=if(cos(theta)>=0f).96f else pivY-.015f
            val ropePts=(0..14).map{i->val t=i/14f;val lat=sin(PI.toFloat()*t)
                val xBow=-sin(2f*PI.toFloat()*t)*(.10f+.16f*(-sin(theta)).coerceAtLeast(0f))
                V3(tipL.x*(1f-t)+tipR.x*t+xBow,pivY+lat*yAmp*cos(theta),pivZ+lat*.88f*sin(theta))}
            for(i in 0 until ropePts.lastIndex)b.tube(ropePts[i],ropePts[i+1],.007f,.007f,eqBand,6)
        }
        else->{}
    }
    if (e.name == "Dumbbell walking lunge") {
        // Camera follows the athlete. The markings pass under each stationary world-space foot.
        val shift=(p*WalkingLungeStride*2f)%.15f
        val grid=Color(0xFF272D32)
        for(i in -6..7) {
            val line=i*.15f-shift
            if (line in -.90f.. .90f) b.quad(V3(-.9f,0f,line-.001f),V3(.9f,0f,line-.001f),V3(.9f,0f,line+.001f),V3(-.9f,0f,line+.001f),grid)
            val x=i*.15f
            if(i<=6)b.quad(V3(x-.001f,0f,-.9f),V3(x-.001f,0f,.9f),V3(x+.001f,0f,.9f),V3(x+.001f,0f,-.9f),grid)
        }
    }
    return if(mirrored)reflectedExerciseFaces(b.faces) else b.faces
}
private fun reflectedExerciseFaces(faces: List<Face>) =
    faces.map { face -> face.copy(vertices=face.vertices.map(V3::reflected),normals=face.normals?.map(V3::reflected)) }
internal data class ProjectedFace(val vertices: List<Offset>,val color: Color,val vertexColors:List<Color>?=null,val reciprocalDepth:List<Float>?=null)
internal data class ProjectedModel(val faces: List<ProjectedFace>,val floor: Offset)
internal data class SceneFrame(val centerHeight:Float,val centerX:Float,val centerY:Float,val spanX:Float,val spanY:Float) {
    fun scale(width:Float,height:Float)=min(width*.88f/spanX,height*.86f/spanY)
}
internal data class ModelBounds(val minimum:V3,val maximum:V3)
@kotlin.concurrent.Volatile private var boundsCache:Map<String,ModelBounds> = emptyMap()
@kotlin.concurrent.Volatile private var frameCache:Map<String,SceneFrame> = emptyMap()
private val UpdatedExerciseFraming = setOf(
    "Dumbbell walking lunge","Burpee","Kettlebell swing","Ab wheel rollout",
    "Seated machine shoulder press","Resistance band row","Resistance band pulldown","Wall slides","Incline push-up",
    "Cable chest fly","Forward lunge","Dumbbell shrug","Barbell shrug",
    "Glute bridge","Single-leg glute bridge","Sliding hamstring curl","Reverse crunch",
    "Dumbbell lateral raise","Single-arm cable lateral raise","Bent-over reverse fly",
    "Decline barbell bench press","Decline dumbbell chest press","Dumbbell chest fly","Incline dumbbell chest fly",
    "Dumbbell overhead triceps extension","Cable overhead triceps extension","Dumbbell triceps kickback",
    "Hip hinge drill","Cat-cow","Mountain climber","Bicycle crunch","Arnold press",
    "Resistance band pull-apart","Machine hip abduction","Machine hip adduction","Seated machine row",
    "Lateral band walk","High knees",
    "Bench dip","Russian twist","Superman hold","Side plank","Lying leg curl","Leg extension","Seated leg curl",
    "Hanging leg raise","Parallel-bar dip","Single-leg calf raise","Inverted row","Donkey kick","Fire hydrant",
    "Bird dog","Chest-supported dumbbell row","Lying leg raise",
    "Ankle rocks","Standing quadriceps stretch","Standing leg swing","Jumping jack","Back extension",
    "Sumo deadlift","Lateral lunge","Dumbbell shoulder press","Seated dumbbell shoulder press",
    "Triceps pushdown","Rope triceps pushdown","Straight-arm cable pulldown","Lat pulldown","Close-grip lat pulldown",
    "Dumbbell curl","Hammer curl","Barbell curl","EZ-bar curl","Reverse barbell curl","Cable curl","Cable hammer curl",
    "Resistance band curl","Incline dumbbell curl","Dumbbell bench press","Incline dumbbell press","Dumbbell floor press",
    "Dumbbell thruster","Machine chest press","Dumbbell reverse lunge","Dumbbell calf raise",
    "Dumbbell Bulgarian split squat","Dumbbell step-up","Farmer's carry","Seated cable row","Cable face pull",
    "Goblet squat","Dumbbell Romanian deadlift","Bent-over dumbbell row","One-arm dumbbell row","Dumbbell front raise",
    "Concentration curl","Standing calf raise","Reverse lunge","Bodyweight split squat","Cable crunch","Jump rope"
)
internal fun modelBounds(e:Exercise,atlas:Boolean=false):ModelBounds {
    if (!e.custom && !atlas) TrainingVariationCatalog.find(e.name)?.let { v ->
        return modelBounds(DemoExercises.first { it.name == v.base })
    }
    if (!atlas && !e.custom && e.name !in UpdatedExerciseFraming) BakedExerciseBounds.forExercise(e.name)?.let { return it }
    val key="${e.name}|$atlas"
    boundsCache[key]?.let{return it}
    return calculateModelBounds(e,atlas).also {
        boundsCache=(if(boundsCache.size>=160)emptyMap() else boundsCache)+(key to it)
    }
}

/** Offline authoring/validation path; custom models retain this conservative fallback. */
internal fun calculateModelBounds(e:Exercise,atlas:Boolean=false):ModelBounds {
    // Shared rig, female groom and 2.5 cm analytic width allowance cover both
    // body profiles without rebuilding camera bounds or shifting framing on switch.
    var low=V3(-.5f,0f,0f);var high=V3(.5f,0f,0f)
    (if(atlas)listOf(0f) else (0..16).map{it/16f}).forEach { p ->
        buildModel(e,p,false,atlas).forEach { f -> f.vertices.forEach { v ->
            low=V3(min(low.x,v.x),min(low.y,v.y),min(low.z,v.z))
            high=V3(max(high.x,v.x),max(high.y,v.y),max(high.z,v.z))
        } }
    }
    if (!atlas && e.name == "Jump squat") (0..64).forEach { i ->
        val sample=exerciseSample(e,i/64f)
        buildModel(e,sample.position,false,cyclePhase=sample.cyclePhase).forEach { f -> f.vertices.forEach { v ->
            low=V3(min(low.x,v.x),min(low.y,v.y),min(low.z,v.z))
            high=V3(max(high.x,v.x),max(high.y,v.y),max(high.z,v.z))
        } }
    }
    // Include the supported eccentric reset outside the normal descent trajectory.
    if(!atlas && e.animationSpec()?.motion==ExerciseMotion.EccentricReset)(0..32).forEach {i->
        val sample=exerciseSample(e,i/32f)
        buildModel(e,sample.position,false,cyclePhase=sample.cyclePhase).forEach{f->f.vertices.forEach{v->
            low=V3(min(low.x,v.x),min(low.y,v.y),min(low.z,v.z));high=V3(max(high.x,v.x),max(high.y,v.y),max(high.z,v.z))}}
    }
    val width=max(abs(low.x),abs(high.x));low=low.copy(x=-width);high=high.copy(x=width)
    if(!atlas){val padding=V3(.025f,.025f,.025f);low-=padding;high+=padding}
    return ModelBounds(low,high)
}
internal fun sceneFrame(e:Exercise,angle:Float,atlas:Boolean=false):SceneFrame {
    val normalized=((angle%360f)+360f)%360f
    val key="${e.name}|$normalized|$atlas";frameCache[key]?.let{return it}
    val height=if(atlas).95f else when(guideFor(e.name)?.movement){Movement.PushUp,Movement.Plank,Movement.Pike,Movement.MountainClimber,Movement.SupermanHold,Movement.BenchDip->.45f;Movement.Bridge,Movement.Crunch,Movement.ReverseCrunch,Movement.BicycleCrunch,Movement.RussianTwist->.30f;Movement.LegRaise->if(e.equipment=="Pull-up bar").95f else .30f;Movement.Bench,Movement.LyingExtension,Movement.HipThrust,Movement.LyingLegCurl,Movement.SledLegPress->.65f;else->.95f}
    val a=normalized*PI.toFloat()/180;val ca=cos(a);val sa=sin(a);val ce=cos(.17f);val se=sin(.17f)
    var minX=Float.POSITIVE_INFINITY;var maxX=Float.NEGATIVE_INFINITY;var minY=Float.POSITIVE_INFINITY;var maxY=Float.NEGATIVE_INFINITY
    fun include(v:V3){val c=v-V3(0f,height,0f);val x=c.x*ca+c.z*sa;val z=-c.x*sa+c.z*ca;val y=c.y*ce-z*se;val depth=c.y*se+z*ce;val perspective=4.8f/(4.8f-depth)
        minX=min(minX,x*perspective);maxX=max(maxX,x*perspective);minY=min(minY,y*perspective);maxY=max(maxY,y*perspective)}
    // An eight-corner envelope is conservative at every azimuth. It is cached
    // independently of the camera, so dragging never rebuilds five meshes.
    val bounds=modelBounds(e,atlas)
    for(x in listOf(bounds.minimum.x,bounds.maximum.x))for(y in listOf(bounds.minimum.y,bounds.maximum.y))for(z in listOf(bounds.minimum.z,bounds.maximum.z))include(V3(x,y,z))
    val frame=SceneFrame(height,(minX+maxX)/2,(minY+maxY)/2,(maxX-minX).coerceAtLeast(.5f),(maxY-minY).coerceAtLeast(.5f))
    frameCache=(if(frameCache.size>=128)emptyMap() else frameCache)+(key to frame)
    return frame
}
/** Shared projection for the native Canvas and the host-side visual audit. */
internal fun projectModel(e: Exercise,p: Float,azimuth: Float,highlight: Boolean,width:Float,height:Float,anatomyOnly: Boolean=false,mirrored:Boolean=false,cyclePhase:Float?=null,economical:Boolean=false,athlete:ExerciseAthleteVariant=ExerciseAthleteVariant.Female,athleteBlend:Float=if(athlete==ExerciseAthleteVariant.Male)1f else 0f,depthTest:Boolean=false, b: MeshBuilder = MeshBuilder()): ProjectedModel {
    val faces=buildModel(e,p,highlight,anatomyOnly,cyclePhase,mirrored,economical,athlete,athleteBlend, b)
    val a=azimuth*PI.toFloat()/180;val elevation=.17f
    val frame=sceneFrame(e,azimuth,anatomyOnly);val centerHeight=frame.centerHeight
    fun camera(v:V3):V3{val centered=v-V3(0f,centerHeight,0f);val x=centered.x*cos(a)+centered.z*sin(a);val z=-centered.x*sin(a)+centered.z*cos(a)
        return V3(x,centered.y*cos(elevation)-z*sin(elevation),centered.y*sin(elevation)+z*cos(elevation))}
    val transformed=faces.map{f->f to f.vertices.map(::camera)}
    val scale=frame.scale(width,height)
    fun project(v:V3):Offset{val perspective=4.8f/(4.8f-v.z);return Offset(width*.5f+(v.x*perspective-frame.centerX)*scale,height*.50f-(v.y*perspective-frame.centerY)*scale)}
    val floor=project(camera(V3(0f,0f,0f)))
    val keyLight=V3(-.35f,.72f,.80f).unit();val fillLight=V3(.65f,.35f,.30f).unit();val backFill=V3(.15f,-.25f,-.90f).unit()
    fun smoothstep(a:Float,b:Float,x:Float):Float{val t=((x-a)/(b-a)).coerceIn(0f,1f);return t*t*(3f-2f*t)}
    fun lit(color:Color,n:V3):Color {
        val rim=1f-abs(n.z)
        val key=n.dot(keyLight).coerceAtLeast(0f)
        val fill=n.dot(fillLight).coerceAtLeast(0f)
        val back=n.dot(backFill).coerceAtLeast(0f)
        val redDom=smoothstep(.18f,.48f,color.red-max(color.green,color.blue))
        val isMuscle=redDom*(1f-smoothstep(.20f,.30f,color.green))
        val baseLight=(.58f+.28f*key+.14f*fill+.10f*back).coerceIn(.56f,1f)
        val muscleFloor=(.80f+.16f*key+.08f*fill+.06f*back).coerceIn(.80f,1.06f)
        val light=baseLight+(muscleFloor-baseLight)*isMuscle
        val rimFade=smoothstep(.18f,.38f,max(color.red,max(color.green,color.blue)))*(1f-.70f*isMuscle)
        val edge=rim*rim*rim*.045f*rimFade
        val primaryMask=smoothstep(.68f,.84f,color.red)*isMuscle
        val lift=isMuscle*(.06f+.025f*primaryMask)
        return Color(
            (color.red*light+edge*.94f+color.red*lift).coerceAtMost(1f),
            (color.green*light+edge*.96f+color.green*lift).coerceAtMost(1f),
            (color.blue*light+edge+color.blue*lift).coerceAtMost(1f),1f
        )
    }
    val ordered=if(depthTest)transformed else transformed.sortedBy{it.second.sumOf{v->v.z.toDouble()}/it.second.size}
    val projected=ordered.map{(face,v)->
        val n=face.normals?.let{normals->val sum=normals.fold(V3(0f,0f,0f)){a,b->a+b}.unit();camera(sum+Y*centerHeight).unit()} ?: polygonNormal(v)
        val colors=face.normals?.mapIndexed{index,normal->lit(face.vertexColors?.get(index)?:face.color,camera(normal+Y*centerHeight).unit())}
        ProjectedFace(v.map(::project),lit(face.color,n),colors,if(depthTest)v.map{1f/(4.8f-it.z)} else null)
    }
    return ProjectedModel(projected,floor)
}
/** Prepare the depth-tested fallback away from scrolling and touch input. */
@Composable
internal fun CachedExerciseModel(e:Exercise,p:Float,angle:Float,highlight:Boolean,modifier:Modifier,anatomyOnly:Boolean=false,mirrored:Boolean=false,cyclePhase:Float?=null,athlete:ExerciseAthleteVariant=LocalExerciseAthleteVariant.current,athleteBlend:Float=if(athlete==ExerciseAthleteVariant.Male)1f else 0f) {
    if(anatomyOnly) {
        CachedExerciseRaster(e,0f,angle,true,512,modifier,mirrored)
        return
    }
    var measured by remember{mutableStateOf(IntSize.Zero)}
    val maleMesh = athlete == ExerciseAthleteVariant.Male || athleteBlend >= .5f
    var prepared by remember(e,highlight,maleMesh){mutableStateOf<PreparedExerciseCanvas?>(null)}
    val latest by rememberUpdatedState(ExerciseCanvasRequest(e,p,angle,highlight,mirrored,cyclePhase,athlete,athleteBlend))
    LaunchedEffect(measured,e,highlight,maleMesh) {
        val dimensions=measured
        if(dimensions.width<=0||dimensions.height<=0)return@LaunchedEffect
        val raster=exerciseRaster(dimensions,512)
        val builder=MeshBuilder()
        snapshotFlow{latest}.conflate().collect {request->
            prepared=withContext(ExerciseRasterDispatcher) {
                val model=projectModel(request.exercise,request.position,request.angle,request.highlight,raster.width.toFloat(),raster.height.toFloat(),false,request.mirrored,request.cyclePhase,economical=true,athlete=request.athlete,athleteBlend=request.blend,depthTest=true, b=builder)
                PreparedExerciseCanvas(raster.render(model),model.floor)
            }
        }
    }
    Canvas(modifier.onSizeChanged{measured=it}) {
        drawRect(Color.Black)
        prepared?.let{frame->
            val radius=min(size.width*.32f,size.height*.35f)
            val floor=Offset(frame.floor.x*size.width/frame.image.width,frame.floor.y*size.height/frame.image.height)
            drawOval(Color(0xFF3B3B42),Offset(floor.x-radius,floor.y-radius*.15f),androidx.compose.ui.geometry.Size(radius*2,radius*.30f),style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            drawImage(frame.image,dstSize=IntSize(size.width.toInt(),size.height.toInt()))
        }
    }
}

private data class PreparedExerciseCanvas(val image:ImageBitmap,val floor:Offset)
private data class ExerciseCanvasRequest(val exercise:Exercise,val position:Float,val angle:Float,val highlight:Boolean,val mirrored:Boolean,val cyclePhase:Float?,val athlete:ExerciseAthleteVariant,val blend:Float)

/** Two bounded, composition-owned raster caches replace thousands of repeated
 * static Path draws. Projection and rasterization both run away from UI input.
 * Each image is at most 512 x 512 (1 MiB); no global bitmap retention.
 */
private val ExerciseRasterDispatcher=Dispatchers.Default.limitedParallelism(2)

private fun exerciseRaster(dimensions: IntSize, maximum: Int): ExerciseDepthRaster {
    val scale=min(1f,maximum.toFloat()/max(dimensions.width,dimensions.height))
    val width=(dimensions.width*scale).roundToInt().coerceAtLeast(1)
    val height=(dimensions.height*scale).roundToInt().coerceAtLeast(1)
    return ExerciseDepthRaster(width,height)
}

@Composable
private fun CachedExerciseRaster(e:Exercise,p:Float,angle:Float,anatomyOnly:Boolean,maximum:Int,modifier:Modifier,mirrored:Boolean=false) {
    val athlete=LocalExerciseAthleteVariant.current
    var measured by remember { mutableStateOf(IntSize.Zero) }
    val prepared by key(e,athlete,mirrored) { produceState<PreparedExerciseCanvas?>(null,p,angle,anatomyOnly,maximum,measured) {
        if(measured.width<=0 || measured.height<=0)return@produceState
        value=null
        val dimensions=measured
        value=withContext(ExerciseRasterDispatcher) {
            val raster=exerciseRaster(dimensions,maximum)
            val model=projectModel(e,p,angle,true,raster.width.toFloat(),raster.height.toFloat(),
                anatomyOnly=anatomyOnly,mirrored=mirrored,economical=!anatomyOnly,athlete=athlete,depthTest=true)
            PreparedExerciseCanvas(raster.render(model),model.floor)
        }
    } }
    Canvas(modifier.onSizeChanged{measured=it}) {
        prepared?.let { frame ->
            val yScale=size.height/frame.image.height
            drawOval(Color.Black.copy(alpha=.07f),Offset(size.width*.18f,(frame.floor.y-9f)*yScale),
                androidx.compose.ui.geometry.Size(size.width*.64f,18f*yScale))
            drawImage(frame.image,dstSize=IntSize(size.width.toInt(),size.height.toInt()))
        }
    }
}
/** Current library page only: bounded raster preparation never blocks scrolling. */
@Composable
fun ExerciseThumbnail(e: Exercise,modifier:Modifier=Modifier) {
    val bg=MaterialTheme.colorScheme.surfaceContainer
    val hasDemo=e.animationSpec()!=null
    Box(modifier.background(bg,IndustrialShape).semantics {
        if(hasDemo) contentDescription="${e.displayName()} movement preview"
    },contentAlignment=Alignment.Center) {
        if(hasDemo) CachedExerciseRaster(e,.2f,35f,false,224,Modifier.fillMaxSize())
        else Glyph("train",Modifier.size(20.dp),MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable
fun ExerciseDemonstration(e: Exercise,nextExercise:Exercise?=null,compact:Boolean=false,onFullGuide:(()->Unit)?=null) {
    val spec=remember(e.name){e.animationSpec()}
    val guide=guideFor(e.name)
    if(spec==null || guide==null) {
        Empty("No 3D demo available","You can still add this exercise to a routine and log its sets.")
        return
    }
    val reduced=LocalReducedMotion.current
    var playing by remember(e.name){mutableStateOf(!reduced&&!e.staticHold())}
    val phase = remember(e.name){mutableFloatStateOf(demoPhase(e,0f))}
    val visibility=rememberRenderVisibility()
    var targetFps by remember { mutableIntStateOf(60) }
    var side by remember(e.name){mutableStateOf(if(spec.alternating)ExerciseSide.Alternate else if(spec.canonicalRight)ExerciseSide.Right else ExerciseSide.Left)}
    var reverse by remember(e.name){mutableStateOf(false)}
    // Only the next recipe's conservative envelope is prepared, never the library.
    LaunchedEffect(e.name,nextExercise?.name,playing,visibility.active,targetFps) {
        if(!playing && visibility.active && targetFps==60 && nextExercise?.animationSpec()!=null)
            withContext(Dispatchers.Default){modelBounds(nextExercise)}
    }
    var speed by remember(e.name){mutableStateOf("1×")}
    var shortRange by remember(e.name){mutableStateOf(false)}
    var angle by remember(e.name){mutableFloatStateOf(spec.cameraDegrees)}
    var dragging by remember(e.name){mutableStateOf(false)}
    var highlight by remember(e.name){mutableStateOf(true)}
    LaunchedEffect(reduced){if(reduced)playing=false}
    LaunchedEffect(playing,speed,visibility.active,targetFps) {
        if(!playing || !visibility.active)return@LaunchedEffect
        var last=0L
        val pacer=RenderFramePacer()
        var elapsed=0f
        while(kotlinx.coroutines.currentCoroutineContext().isActive) withFrameNanos { now ->
            if(last==0L)last=now
            elapsed+=((now-last)/1e9f).coerceIn(0f,.1f);last=now
            if(pacer.shouldRender(now,targetFps)) {
                phase.floatValue=(phase.floatValue+elapsed*(if(speed=="0.5×").5f else 1f)/spec.cycleSeconds)%1f
                elapsed=0f
            }
        }
    }
    val smoothAngle=animateFloatAsState(angle,tween(if(reduced||dragging)0 else 220))
    Panel {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Kicker("MOVEMENT DEMONSTRATION",Modifier.weight(1f));Kicker(if(e.staticHold())"HOLD" else if(e.name=="Negative pull-up")"LOWER / RESET" else "LOOP",red=true)}
            Column(Modifier.fillMaxWidth().background(Color.Black,IndustrialShape).padding(12.dp)) {
            ExerciseAthletePicker()
            AnimatedExerciseViewport(e,phase,smoothAngle,highlight,side,reverse,visibility.active,{targetFps=it},if(shortRange) .56f else 1f,
                Modifier.fillMaxWidth().height(if (compact) 140.dp else 185.dp).then(visibility.modifier).pointerInput(e.name) {
                    detectHorizontalDragGestures(onDragStart={dragging=true},onDragEnd={dragging=false},onDragCancel={dragging=false}) { change,drag -> change.consume();angle+=drag/size.width.coerceAtLeast(1)*360f }
                }.semantics{contentDescription="${e.name}, shaded 3D movement demonstration, ${if(playing)"playing" else "paused"}"})
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!e.staticHold()) {
                    ChipPill(if (playing) "Pause demo" else "Play demo", false) { playing = !playing }
                    ChipPill(speed, false) { speed = if (speed == "1×") "0.5×" else "1×" }
                }
                if (!compact) {
                    ChipPill("3D Highlights", highlight) { highlight = !highlight }
                }
            }
            val heading=abs(((angle+180f)%360f+360f)%360f-180f)
            Chips(listOf("Front","3/4 View","Side","Back"),when{heading<22.5f->"Front";heading>135f->"Back";heading>67.5f->"Side";else->"3/4 View"}){selected->
                val target=when(selected){"Front"->0f;"Side"->90f;"Back"->180f;else->45f}
                angle+=((target-angle+180f)%360f+360f)%360f-180f
            }
            Text(guide.setup,fontSize=13.sp)
            guide.steps.take(2).forEach { cue ->
                Text(cue,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if(onFullGuide!=null) TextButton(onClick=onFullGuide,contentPadding=PaddingValues(0.dp)){
                Text("Open full form guide",fontSize=12.sp)
            }
            if(spec.sided) {
                if(e.name=="Dumbbell walking lunge")Text("Both sides alternate. Choose which leg leads.",fontSize=12.sp)
                Chips(if(spec.alternating && e.name!="Dumbbell walking lunge")listOf("Left","Right","Alternate") else listOf("Left","Right"),if(side==ExerciseSide.Alternate && e.name=="Dumbbell walking lunge")"Left" else side.label){selected->
                playing=false;side=ExerciseSide.entries.first{it.label==selected};phase.floatValue=demoPhase(e,0f)
                }
            }
            if(spec.movement==Movement.ArmCircle)Chips(listOf("Forward","Reverse"),if(reverse)"Reverse" else "Forward"){reverse=it=="Reverse"}
            if (spec.movement in setOf(Movement.AbWheel,Movement.WallSlide)) {
                Chips(listOf("Full range","Short range"),if(shortRange)"Short range" else "Full range") { shortRange=it=="Short range" }
                if (shortRange) Text(if(spec.movement==Movement.AbWheel) "Keep the rollout short enough to hold your ribs and pelvis steady." else "Stop below the point where contact with the wall becomes difficult.",fontSize=12.sp)
            }
            ExercisePhaseCue(e,phase)
            if(!e.staticHold()) {
                ExerciseScrubber(e,phase){playing=false}
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){TextButton(onClick={playing=false;phase.floatValue=demoPhase(e,0f)}){Text("Start position")};TextButton(onClick={playing=false;phase.floatValue=demoPhase(e,1f)}){Text("End position")}}
            } else Text("Static position · breathe normally and finish the hold before alignment changes.",fontSize=12.sp)
            if (compact) {
            Disclosure(if(e.purpose()==ExercisePurpose.Cooldown)"Stretch regions" else "Muscles on the demo") {
            ToggleRow(if(e.purpose()==ExercisePurpose.Cooldown)"Highlight stretch regions" else "Highlight target muscles",highlight){highlight=it}
            val exMap = remember(e.name, e.muscle) { exerciseAnatomyMapping(e.name, e.muscle) }
            val femaleDemo = LocalExerciseAthleteVariant.current == ExerciseAthleteVariant.Female
            AnatomicalDualBodyMapCard(
                title = if (e.purpose() == ExercisePurpose.Cooldown) "STRETCH FOCUS" else "ANATOMICAL TARGETS",
                subtitleTag = "[ ${if (femaleDemo) "FEMALE" else "MALE"} ]",
                caption = buildString {
                    if (exMap.primaryLabel.isNotBlank()) append("Primary: ${exMap.primaryLabel}")
                    if (exMap.supportingLabel.isNotBlank()) append(" · Supporting: ${exMap.supportingLabel}")
                },
                female = femaleDemo,
                mode = MuscleMapVisualMode.PrimarySecondary,
                visualState = AnatomicalMuscleVisualState(primaryZones = exMap.primaryZones, secondaryZones = exMap.secondaryZones),
                highlightPrimaryRed = highlight,
                darkCard = true
            )
            if(highlight && e.name in setOf("Triceps pushdown","Rope triceps pushdown","Reverse pec deck","Resistance band pull-apart")) {
                TextButton(onClick={angle+=((180f-angle+180f)%360f+360f)%360f-180f}) { Text("Rotate 3D demo to back view") }
            }
            Text("Primary highlights indicate main movers; slate-blue highlights indicate assisting and stabilizing muscles.",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            }
    }
}

@Composable
private fun AnimatedExerciseViewport(e:Exercise,phase:FloatState,angle:State<Float>,highlight:Boolean,side:ExerciseSide,reverse:Boolean,active:Boolean,budget:(Int)->Unit,range:Float,modifier:Modifier) {
    val sample=if(e.animationSpec()!=null)exerciseSample(e,phase.floatValue,side,reverse) else return
    val variant=LocalExerciseAthleteVariant.current
    val blend=animateFloatAsState(if(variant==ExerciseAthleteVariant.Male)1f else 0f,tween(if(LocalReducedMotion.current)0 else 220))
    ExerciseViewport(e,sample.position*range,angle.value,highlight,modifier,active,budget,sample.mirrored,sample.cyclePhase,variant,blend.value)
}

@Composable
private fun ExercisePhaseCue(e:Exercise,phase:FloatState) {
    val spec=e.animationSpec() ?: return
    val sample=exerciseSample(e,phase.floatValue)
    val cue=when {
        spec.motion==ExerciseMotion.Hold->"Hold steadily · breathe normally"
        spec.motion==ExerciseMotion.EccentricReset->if((sample.cyclePhase ?: 0f)<.72f)"Lower slowly · controlled eccentric" else "Assisted reset · foot on step"
        spec.motion==ExerciseMotion.Orbit->"Continuous controlled motion · breathe normally"
        spec.movement==Movement.CatCow->if(phase.floatValue<.5f)"Breathe out gently as you round" else "Breathe in gently as you release"
        else->"Controlled range · ${spec.cycleSeconds} seconds per cycle · breathe throughout"
    }
    Text(cue,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ExerciseScrubber(e:Exercise,phase:MutableFloatState,onScrub:()->Unit) {
    val currentOnScrub by rememberUpdatedState(onScrub)
    val active=MaterialTheme.colorScheme.primary
    val inactive=MaterialTheme.colorScheme.surfaceVariant
    val rtl=LocalLayoutDirection.current==LayoutDirection.Rtl
    fun seek(value:Float) {currentOnScrub();phase.floatValue=demoPhase(e,value.coerceIn(0f,1f))}
    fun touch(x:Float,width:Int,inset:Float) {
        val value=((x-inset)/(width-2*inset).coerceAtLeast(1f)).coerceIn(0f,1f)
        seek(if(rtl)1f-value else value)
    }
    // Read phase in draw/semantics/input scopes, never as a layout parameter.
    // A live Material Slider value remeasures its track at every animation tick.
    Canvas(Modifier.fillMaxWidth().height(48.dp)
        .semantics {
            contentDescription="Exercise position"
            progressBarRangeInfo=ProgressBarRangeInfo(demoPosition(e,phase.floatValue),0f..1f)
            setProgress {seek(it);true}
        }
        .onKeyEvent {event->
            if(event.type!=KeyEventType.KeyDown)false else {
                val value=demoPosition(e,phase.floatValue)
                val step=if(rtl)-.05f else .05f
                when(event.key) {
                    Key.DirectionLeft->{seek(value-step);true}
                    Key.DirectionRight->{seek(value+step);true}
                    Key.MoveHome->{seek(0f);true}
                    Key.MoveEnd->{seek(1f);true}
                    else->false
                }
            }
        }.focusable()
        .pointerInput(e.name,rtl) {
            val inset=12.dp.toPx()
            detectTapGestures {touch(it.x,size.width,inset)}
        }
        .pointerInput(e.name,rtl) {
            val inset=12.dp.toPx()
            detectHorizontalDragGestures(onDragStart={touch(it.x,size.width,inset)}) {change,_->
                change.consume();touch(change.position.x,size.width,inset)
            }
        }) {
        val inset=12.dp.toPx();val y=size.height/2
        val value=demoPosition(e,phase.floatValue).coerceIn(0f,1f)
        val left=Offset(inset,y);val right=Offset(size.width-inset,y)
        val thumb=Offset(inset+(size.width-2*inset)*(if(rtl)1f-value else value),y)
        drawLine(inactive,left,right,4.dp.toPx(),StrokeCap.Round)
        drawLine(active,if(rtl)right else left,thumb,4.dp.toPx(),StrokeCap.Round)
        drawCircle(active,8.dp.toPx(),thumb)
    }
}
