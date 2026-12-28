package com.example.tamo.character

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.*
import com.example.tamo.ui.V3
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.conflate
import kotlin.coroutines.coroutineContext
import kotlin.math.*

private val avatarPreparation=Dispatchers.Default.limitedParallelism(2)
internal data class AvatarCanvasFrame(val vertices:Vertices)
private data class AvatarCanvasRequest(val mesh:CharacterMesh,val pose:FloatArray,val yaw:Float,val previous:CharacterMesh?)

internal fun skinIndustrialVertex(p:V3,n:V3,bone:Int,pose:FloatArray):Pair<V3,V3> {
    val offset=bone*16
    fun column(base:Int,c:Int)=V3(pose[base+c],pose[base+c+1],pose[base+c+2])
    val parent=industrialParents[bone];val weight=industrialSkinWeight(bone,p.y)
    if(parent<0||weight>=.99999f) {
        val c0=column(offset,0);val c1=column(offset,4);val c2=column(offset,8)
        return (c0*p.x+c1*p.y+c2*p.z+column(offset,12)) to (c0*n.x+c1*n.y+c2*n.z).unit()
    }
    val base=parent*16;val joint=industrialPivots[bone]
    val c0=(column(base,0)*(1-weight)+column(offset,0)*weight).unit()
    val c1=(column(base,4)*(1-weight)+column(offset,4)*weight).unit()
    val c2=(column(base,8)*(1-weight)+column(offset,8)*weight).unit()
    val anchor=column(base,0)*joint.x+column(base,4)*joint.y+column(base,8)*joint.z+column(base,12)
    val local=p-joint
    return (anchor+c0*local.x+c1*local.y+c2*local.z) to (c0*n.x+c1*n.y+c2*n.z).unit()
}

/** One interpolated triangle batch, prepared and sorted off UI. */
internal suspend fun prepareAvatarCanvas(mesh:CharacterMesh,pose:FloatArray,yaw:Float,width:Int,height:Int):AvatarCanvasFrame {
    val v=mesh.vertices;val count=mesh.vertexCount/3
    val positions=FloatArray(mesh.vertexCount*2);val colors=IntArray(mesh.vertexCount);val depths=FloatArray(count)
    val ca=cos(yaw*PI.toFloat()/180);val sa=sin(yaw*PI.toFloat()/180)
    val scale=min(width/1.55f,height/2.18f)
    val key=V3(-.35f,.65f,.8f).unit();val fill=V3(.65f,.2f,-.4f).unit()
    for(i in 0 until mesh.vertexCount) {
        if(i%512==0)coroutineContext.ensureActive()
        val j=i*10
        val (p,normal)=skinIndustrialVertex(V3(v[j],v[j+1],v[j+2]),V3(v[j+3],v[j+4],v[j+5]),v[j+9].toInt(),pose)
        val z=-p.x*sa+p.z*ca
        positions[i*2]=width*.5f+(p.x*ca+p.z*sa)*scale
        positions[i*2+1]=height*.5f-(p.y-1.04f)*scale
        depths[i/3]+=z
        val n=V3(normal.x*ca+normal.z*sa,normal.y,-normal.x*sa+normal.z*ca).unit()
        val light=(.55f+.35f*max(0f,n.dot(key))+.15f*max(0f,n.dot(fill))).coerceAtMost(1f)
        val rim=(1-abs(n.z)).pow(3)*.065f
        val signal=((v[j+6]-max(v[j+7],v[j+8])-.10f)/.30f).coerceIn(0f,1f)*.10f
        colors[i]=Color((v[j+6]*light+rim*.94f+signal*.843f).coerceAtMost(1f),(v[j+7]*light+rim*.96f+signal*.098f).coerceAtMost(1f),(v[j+8]*light+rim+signal*.129f).coerceAtMost(1f)).toArgb()
    }
    val order=(0 until count).sortedBy{depths[it]}
    val sorted=FloatArray(positions.size);val tints=IntArray(colors.size)
    for((dest,source) in order.withIndex())for(k in 0..2) {
        val a=source*3+k;val b=dest*3+k
        sorted[b*2]=positions[a*2];sorted[b*2+1]=positions[a*2+1];tints[b]=colors[a]
    }
    return AvatarCanvasFrame(Vertices(VertexMode.Triangles,sorted,FloatArray(sorted.size),tints,ShortArray(0)))
}

@Composable
internal fun AnimatedCharacterCanvas(mesh:CharacterMesh,pose:FloatArray,yaw:Float,modifier:Modifier,active:Boolean,onReady:()->Unit={},previous:CharacterMesh?=null,blend:Float=1f) {
    var size by remember {mutableStateOf(IntSize.Zero)}
    var prepared by remember {mutableStateOf<AvatarCanvasFrame?>(null)}
    var old by remember {mutableStateOf<AvatarCanvasFrame?>(null)}
    val latest by rememberUpdatedState(AvatarCanvasRequest(mesh,pose,yaw,previous))
    LaunchedEffect(size,active) {
        if(active&&size.width>0&&size.height>0)snapshotFlow{latest}.conflate().collect {request->
            val frames=withContext(avatarPreparation) {
                prepareAvatarCanvas(request.mesh,request.pose,request.yaw,size.width,size.height) to
                    request.previous?.let{prepareAvatarCanvas(it,request.pose,request.yaw,size.width,size.height)}
            }
            prepared=frames.first;old=frames.second
        }
    }
    val paint=remember{Paint().apply{color=Color.White;isAntiAlias=true}}
    Canvas(modifier.onSizeChanged{size=it}) {
        old?.let{paint.color=Color.White.copy(alpha=1-blend);drawContext.canvas.drawVertices(it.vertices,BlendMode.Modulate,paint)}
        prepared?.let{paint.color=Color.White.copy(alpha=if(old!=null)blend else 1f);drawContext.canvas.drawVertices(it.vertices,BlendMode.Modulate,paint)}
    }
    LaunchedEffect(prepared!=null){if(prepared!=null)onReady()}
}

internal object CharacterPosterCache {
    private val mutex=Mutex()
    private val images=linkedMapOf<CharacterAppearance,ImageBitmap>()
    suspend fun get(appearance:CharacterAppearance):ImageBitmap=withContext(avatarPreparation) {
        mutex.withLock {
            images.remove(appearance)?.let{images[appearance]=it;return@withLock it}
            val mesh=CharacterMeshCache.get(appearance)
            val frame=prepareAvatarCanvas(mesh,IndustrialCharacterAnimator().sample(0f,1f,CharacterMotion.Idle,1f,true),0f,160,224)
            val bitmap=ImageBitmap(160,224);val canvas=androidx.compose.ui.graphics.Canvas(bitmap)
            CanvasDrawScope().draw(Density(1f),LayoutDirection.Ltr,canvas,Size(160f,224f)) {
                drawContext.canvas.drawVertices(frame.vertices,BlendMode.Modulate,Paint().apply{color=Color.White;isAntiAlias=true})
            }
            if(images.size>=16)images.remove(images.keys.first())
            images[appearance]=bitmap;bitmap
        }
    }
    suspend fun trim(){mutex.withLock{images.clear()}}
}

@Composable
internal fun CharacterPoster(appearance:CharacterAppearance,modifier:Modifier) {
    val image by produceState<ImageBitmap?>(null,appearance){value=CharacterPosterCache.get(appearance)}
    Canvas(modifier) {image?.let{bitmap->
        val scale=min(size.width/1.55f,size.height/2.18f)/(224f/2.18f)
        val width=(160*scale).roundToInt().coerceAtLeast(1);val height=(224*scale).roundToInt().coerceAtLeast(1)
        drawImage(bitmap,dstOffset=IntOffset(((size.width-width)/2).roundToInt(),((size.height-height)/2).roundToInt()),dstSize=IntSize(width,height))
    }}
}
