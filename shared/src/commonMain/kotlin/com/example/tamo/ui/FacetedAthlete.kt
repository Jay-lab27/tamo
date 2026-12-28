package com.example.tamo.ui

import androidx.compose.ui.graphics.Color
import kotlin.math.*

internal fun MeshBuilder.referenceDeltoid(c:V3,scale:V3,axis:V3,front:V3,region:(V3)->Muscle?,color:(Muscle?)->Color) {
    val rings=3;val sides=8
    fun radial(v:Float,u:Float):V3 {val lat=-PI.toFloat()/2+v*PI.toFloat()/rings;val lon=u*2*PI.toFloat()/sides
        return right*(cos(lat)*cos(lon))+axis*sin(lat)+front*(cos(lat)*sin(lon))}
    fun point(r:V3)=c+right*(r.dot(right)*scale.x)+axis*(r.dot(axis)*scale.y)+front*(r.dot(front)*scale.z)
    for(v in 0 until rings)for(u in 0 until sides) {
        val ids=when(v){0->listOf((v+1) to u,(v+1) to ((u+1)%sides),v to u);rings-1->listOf(v to u,v to ((u+1)%sides),(v+1) to u);else->listOf(v to u,v to ((u+1)%sides),(v+1) to ((u+1)%sides),(v+1) to u)}
        val normals=ids.map{(row,col)->radial(row.toFloat(),col.toFloat())}
        val muscle=region(radial(v+.5f,u+.5f))
        faces+=Face(normals.map(::point),color(muscle),muscle,normals)
    }
}

/** Original polygonal anatomy, following the supplied mannequin reference.
 * Facial planes replace the former sphere, cartoon eyes and smile decals. */
internal fun facetedReferenceHead(style:String,economical:Boolean):List<Face> {
    val faces=mutableListOf<Face>()
    fun triangle(a:V3,b:V3,c:V3,color:Color) {
        var v=listOf(a,b,c);var n=polygonNormal(v)
        if(n.dot((a+b+c)*(1f/3))<0f){v=listOf(a,c,b);n=n*-1f}
        faces+=Face(v,color,normals=List(3){n})
    }
    fun quad(a:V3,b:V3,c:V3,d:V3,color:Color) {triangle(a,b,c,color);triangle(a,c,d,color)}
    val rows=listOf(floatArrayOf(-.130f,.047f,.057f),floatArrayOf(-.087f,.078f,.075f),floatArrayOf(-.020f,.100f,.083f),floatArrayOf(.052f,.096f,.083f),floatArrayOf(.108f,.076f,.066f))
    val count=if(economical)8 else 8
    val rings=rows.map{r->List(count){i->val a=i*2*PI.toFloat()/count;V3(cos(a)*r[1],r[0],sin(a)*r[2])}}
    for(r in 0 until rings.lastIndex)for(i in 0 until count) {
        val j=(i+1)%count
        quad(rings[r][i],rings[r][j],rings[r+1][j],rings[r+1][i],AthleteMaterials.skin)
    }
    for(i in 1 until count-1)triangle(rings[0][0],rings[0][i+1],rings[0][i],AthleteMaterials.skin)
    // Chiseled brow, cheek and nose planes; no painted cartoon expression.
    val bridge=V3(0f,.042f,.088f);val tip=V3(0f,-.023f,.104f);val base=V3(0f,-.045f,.081f)
    for(side in listOf(-1f,1f)) {
        val brow=V3(side*.068f,.048f,.076f);val cheek=V3(side*.064f,-.022f,.079f)
        triangle(bridge,brow,tip,AthleteMaterials.skin);triangle(brow,cheek,tip,AthleteMaterials.skin)
        triangle(tip,cheek,base,AthleteMaterials.skin)
        triangle(V3(side*.016f,-.076f,.077f),base,cheek,AthleteMaterials.skin)
    }
    facetedStyleScalp(style,economical)?.let { faces.addAll(it); return faces }
    val shift=when(style){"swept"->-.029f;"crop"->.012f;else->-.008f}
    val crown=V3(shift,if(style=="crop").137f else .153f,if(style=="swept").032f else -.012f)
    val hairline=List(count){i->val a=i*2*PI.toFloat()/count;V3(cos(a)*.104f,if(sin(a)>.1f).083f else -.024f,sin(a)*.090f)}
    val ridge=List(count){i->val a=i*2*PI.toFloat()/count;V3(cos(a)*.080f+shift*.4f,.122f,sin(a)*.066f)}
    for(i in 0 until count) {val j=(i+1)%count;quad(hairline[i],hairline[j],ridge[j],ridge[i],AthleteMaterials.hair);triangle(ridge[i],ridge[j],crown,AthleteMaterials.hair)}
    return faces
}

/** Side-parted, shoulder-length panels remain visible from the front, as in
 * the supplied female mannequin, rather than hiding a round hair mass at back. */
internal fun facetedReferenceBob():List<Face> {
    val result=mutableListOf<Face>()
    fun tri(a:V3,b:V3,c:V3,center:V3) {
        var points=listOf(a,b,c);var n=polygonNormal(points)
        if(n.dot((a+b+c)*(1f/3)-center)<0f){points=listOf(a,c,b);n=n*-1f}
        result+=Face(points,AthleteMaterials.hair,normals=List(3){n})
    }
    for(side in listOf(-1f,1f)) {
        val rows=listOf(listOf(V3(side*.112f,.075f,.010f),V3(side*.100f,.060f,-.082f),V3(side*.098f,.060f,.060f)),
            listOf(V3(side*.127f,-.060f,.015f),V3(side*.116f,-.070f,-.092f),V3(side*.108f,-.070f,.036f)),
            listOf(V3(side*.120f,-.200f,-.005f),V3(side*.095f,-.190f,-.080f),V3(side*.103f,-.170f,.026f)))
        val center=V3(side*.11f,-.06f,-.025f)
        for(r in 0..1)for(i in 0..2) {val j=(i+1)%3;tri(rows[r][i],rows[r][j],rows[r+1][j],center);tri(rows[r][i],rows[r+1][j],rows[r+1][i],center)}
        tri(rows.last()[0],rows.last()[2],rows.last()[1],center)
    }
    tri(V3(-.100f,.060f,-.082f),V3(.100f,.060f,-.082f),V3(.095f,-.190f,-.080f),V3(0f,-.06f,-.04f))
    tri(V3(-.100f,.060f,-.082f),V3(.095f,-.190f,-.080f),V3(-.095f,-.190f,-.080f),V3(0f,-.06f,-.04f))
    tri(V3(-.107f,.090f,.060f),V3(.060f,.122f,.070f),V3(-.069f,.020f,.091f),V3(0f,0f,0f))
    return result
}

/** Lossless rig attachment metadata survives triangulation. Hard triangle
 * normals produce the reference's broad geometric planes on every renderer. */
internal fun MeshBuilder.finishFacetedReference(start:Int,e:Exercise,pose:BodyPose,axis:V3,front:V3,highlight:Boolean,skinned:Boolean) {
    val source=faces.subList(start,faces.size).toList();faces.subList(start,faces.size).clear()
    val targets=muscleTargetsFor(e.name)
    fun strip(a:V3,b:V3,normal:V3,color:Color,bone:Int,muscle:Muscle?=null,width:Float=.0014f) {
        if((b-a).length()<.0001f)return
        val side=normal.cross((b-a).unit()).unit()*width
        val n=normal.unit();val lift=n*.0024f
        faces+=Face(listOf(a+lift-side,b+lift-side,b+lift+side,a+lift+side),color,muscle,List(4){n},attachment=bone,technical=true)
    }
    for(f in source) {
        // Sum once per source face, rather than allocating vectors for each
        // triangle's winding check on every animated frame.
        val expected=f.normals?.let { normals->
            var x=0f;var y=0f;var z=0f
            for(n in normals){x+=n.x;y+=n.y;z+=n.z}
            V3(x,y,z)
        }
        val a=f.vertices[0]
        for(i in 1 until f.vertices.lastIndex) {
            val b=f.vertices[i];val c=f.vertices[i+1]
            val ux=b.x-a.x;val uy=b.y-a.y;val uz=b.z-a.z
            val vx=c.x-a.x;val vy=c.y-a.y;val vz=c.z-a.z
            val nx=uy*vz-uz*vy;val ny=uz*vx-ux*vz;val nz=ux*vy-uy*vx
            val squared=nx*nx+ny*ny+nz*nz
            val inverse=if(squared>1e-20f)1f/sqrt(squared) else 0f
            var n=if(inverse>0f)V3(nx*inverse,ny*inverse,nz*inverse) else Y
            val flip=expected!=null&&n.dot(expected)<0f
            if(flip)n=n*-1f
            val j=if(flip)i+1 else i;val k=if(flip)i else i+1
            faces+=f.copy(vertices=listOf(a,f.vertices[j],f.vertices[k]),normals=listOf(n,n,n),
                vertexColors=f.vertexColors?.let{colors->listOf(colors[0],colors[j],colors[k])})
        }
        // Sparse surface-following quad cells reproduce the thigh engagement grid.
        // Static companion styling is decorative; exercise highlighting remains switchable.
        if(f.muscle==Muscle.Quads&&f.vertices.size==4) {
            val color=if(skinned)AthleteMaterials.seam else if(highlight)when(targets?.role(f.muscle)){MuscleRole.Primary->PrimaryMuscleColor;MuscleRole.Supporting->SupportingMuscleColor;else->Color(0xFF3C4246)} else Color(0xFF3C4246)
            val n=expected?.unit()?:polygonNormal(f.vertices)
            // Keep the guide wider than a subpixel on the 640px mobile surface.
            for(i in f.vertices.indices)strip(f.vertices[i],f.vertices[(i+1)%f.vertices.size],n,color,f.attachment,f.muscle,.0022f)
        }
    }
    val red=Color(0xFF9B3035)
    fun node(p:V3,bone:Int) {
        val x=pose.right*.006f;val y=axis*.006f;val z=front*.006f
        for(s in listOf(-1f,1f))for(t in listOf(-1f,1f)) {
            val v=listOf(p+x*s,p+y*t,p+z);val n=polygonNormal(v)
            faces+=Face(v,AthleteMaterials.seam,normals=List(3){n},attachment=bone,technical=true)
        }
    }
    val centers=listOf(0f to .137f,.14f to .130f,.19f to .132f,.31f to .123f,.46f to .127f,.60f to .137f,.74f to .139f,.89f to .120f,1f to .083f)
        .map{(h,d)->pose.hips+axis*(h*.51f)+front*(d+.003f+pose.spineCurve*sin(PI.toFloat()*h))}
    for(i in 0 until centers.lastIndex)strip(centers[i],centers[i+1],front,red,1)
    val collar=pose.shoulders+front*.085f
    for(i in 0..1) {
        val side=if(i==0)-1f else 1f
        val shoulder=pose.shoulder(i)+front*.067f
        val pelvis=pose.hips+pose.right*(side*.15f)+front*.112f
        strip(shoulder,collar,front,red,1);strip(pelvis,centers.first(),front,red,1)
        node(shoulder,2+i);node(pelvis,1)
        val elbow=pose.elbows[i]+front*.045f;val knee=pose.knees[i]+front*.055f
        node(elbow,6+i);node(knee,8+i)
    }
    for(i in 0..1) {
        val hip=pose.hips+pose.right*(if(i==0)-pose.hipWidth else pose.hipWidth)
        val direction=(pose.knees[i]-hip).unit()
        val rings=roundedLimbRings(hip,pose.knees[i],pose.feet[i],limbAnterior(direction,axis,front),true,economical)
        for(j in 0 until rings.lastIndex) {
            val a=rings[j];val b=rings[j+1]
            strip(a.center+a.front*(a.depth+.002f),b.center+b.front*(b.depth+.002f),a.front,red,if(a.zone==0)4+i else 8+i,width=.0009f)
        }
    }
}
