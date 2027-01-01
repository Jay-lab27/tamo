package com.example.tamo.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import com.example.tamo.character.EglWindow
import com.example.tamo.character.glProgram
import com.example.tamo.character.FrameBudget
import com.example.tamo.character.DeliveredFrameBudget
import com.example.tamo.character.RenderTelemetry
import android.app.ActivityManager
import android.opengl.GLES20
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
import android.view.TextureView
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.viewinterop.AndroidView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.*

internal actual fun exerciseDepthImage(width: Int, height: Int, pixels: IntArray): ImageBitmap =
    Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()

@Composable
internal actual fun ExerciseViewport(e:Exercise,p:Float,angle:Float,highlight:Boolean,modifier:Modifier,active:Boolean,onFrameBudget:(Int)->Unit,mirrored:Boolean,cyclePhase:Float?,athlete:ExerciseAthleteVariant,athleteBlend:Float) {
    var fallback by remember(e.name){mutableStateOf(false)}
    val background=Color.Black
    val budget by rememberUpdatedState(onFrameBudget)
    if(fallback){SideEffect{budget(30)};CachedExerciseModel(e,p,angle,highlight,modifier,mirrored=mirrored,cyclePhase=cyclePhase,athlete=athlete,athleteBlend=athleteBlend)}
    else Box(modifier.background(background)){AndroidView(
        factory={context->ExerciseTexture(context,{fallback=true},{budget(it)})},
        modifier=Modifier.fillMaxSize(),
        update={it.scene(SceneRequest(e,p,angle,highlight,background,active,mirrored,cyclePhase,athlete,athleteBlend))},
        onRelease={it.release()},
    )}
}

private data class SceneRequest(val exercise:Exercise,val position:Float,val angle:Float,val highlight:Boolean,val background:Color,val active:Boolean,val mirrored:Boolean,val cyclePhase:Float?,val athlete:ExerciseAthleteVariant,val athleteBlend:Float)

private fun SceneRequest.sameHighlightAs(other: SceneRequest?) =
    other != null && exercise == other.exercise && highlight == other.highlight &&
        athlete == other.athlete && (athleteBlend >= .5f) == (other.athleteBlend >= .5f)

/** TextureView participates in normal Compose scrolling/clipping. The EGL
 * context and all mesh work live on one owned thread, released with the view. */
private class ExerciseTexture(context:Context,val failed:()->Unit,val frameBudget:(Int)->Unit):TextureView(context),TextureView.SurfaceTextureListener {
    private val thread=HandlerThread("TAMO-3D").apply{start()}
    private val worker=Handler(thread.looper)
    private val main=Handler(Looper.getMainLooper())
    private val pending=AtomicBoolean(false)
    @Volatile private var request:SceneRequest?=null
    @Volatile private var revealPending = false
    @Volatile private var generation=0
    @Volatile private var released=false
    private var renderer:ExerciseGlRenderer?=null
    private var pixelWidth=1;private var pixelHeight=1
    private val budget=FrameBudget((context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).isLowRamDevice || Runtime.getRuntime().availableProcessors()<=2)
    private val delivery=DeliveredFrameBudget()
    private val lowQuality get()=budget.low || delivery.low
    private var lastScene:SceneRequest?=null
    private val telemetry=RenderTelemetry("exercise",context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE!=0)
    private var nativeTexture:SurfaceTexture?=null
    private var viewWidth=1;private var viewHeight=1
    private var firstFrame=true
    private fun sizeSurface() {
        val factor=min(1f,(if(lowQuality)640f else 1080f)/max(viewWidth,viewHeight))
        pixelWidth=(viewWidth*factor).toInt().coerceAtLeast(1);pixelHeight=(viewHeight*factor).toInt().coerceAtLeast(1)
        nativeTexture?.setDefaultBufferSize(pixelWidth,pixelHeight)
    }
    init {alpha=0f;surfaceTextureListener=this;importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO;main.post{if(!released)frameBudget(budget.targetFps)};if(context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE!=0)ExerciseRenderDiagnostics.attach(this)}
    fun scene(value:SceneRequest) {
        val previous = request
        if (value == previous) return
        if (!value.sameHighlightAs(previous)) {
            alpha = 0f
            revealPending = true
        }
        request = value
        draw()
    }
    private fun draw() {
        if(released||!pending.compareAndSet(false,true))return
        val token=generation
        worker.post {
            var consumed:SceneRequest?=null
            try {
                if(released||token!=generation)return@post
                val value=request ?: return@post
                consumed=value
                if(!value.active || renderer==null){delivery.pause();return@post}
                val now=System.nanoTime()
                val previous=lastScene
                val start=System.nanoTime()
                renderer?.render(value,pixelWidth,pixelHeight,lowQuality)
                if(firstFrame || revealPending) {
                    firstFrame=false
                    main.post {
                        if(!released && token==generation && value.sameHighlightAs(request)) {
                            revealPending = false
                            alpha = 1f
                        }
                    }
                }
                val completed=System.nanoTime()
                ExerciseRenderDiagnostics.listener?.invoke(ExerciseRenderObservation(value.exercise.name,value.position,start,completed,
                    renderer?.triangleCount ?: 0,value.angle,value.mirrored,value.cyclePhase,value.highlight))
                telemetry.frame(start)
                val costChanged=budget.record((System.nanoTime()-start)/1e6f)
                // A model switch includes one-time envelope/mesh work. Do not
                // count that loading gap as sustained animation frame delivery.
                val deliveryChanged=if(previous!=null && (previous.position!=value.position || previous.cyclePhase!=value.cyclePhase))delivery.record(now,value.exercise.name) else {delivery.pause();false}
                if(costChanged || deliveryChanged) {
                    sizeSurface()
                    val fps=if(lowQuality)30 else 60
                    Log.i("TAMO-3D","Exercise pacing selected $fps FPS from measured cost/delivery")
                    main.post{if(!released)frameBudget(fps)}
                }
                lastScene=value
            } catch(error:Throwable) {
                if(!released&&token==generation){Log.e("TAMO-3D","GPU scene failed; using local Canvas fallback",error);main.post{if(!released)failed()}}
            } finally { pending.set(false);if(consumed!=null && request!==consumed)draw() }
        }
    }

    override fun onSurfaceTextureAvailable(texture:SurfaceTexture,width:Int,height:Int) {
        val token=++generation
        worker.post {
            if(released||token!=generation)return@post
            try {renderer?.close();renderer=null;firstFrame=true;nativeTexture=texture;viewWidth=width;viewHeight=height;sizeSurface();renderer=ExerciseGlRenderer(texture);draw()}
            catch(error:Throwable){Log.e("TAMO-3D","Could not create EGL scene",error);main.post{if(!released)failed()}}
        }
    }
    override fun onSurfaceTextureSizeChanged(texture:SurfaceTexture,width:Int,height:Int){worker.post{viewWidth=width;viewHeight=height;sizeSurface();draw()}}
    override fun onSurfaceTextureUpdated(texture:SurfaceTexture)=Unit
    override fun onSurfaceTextureDestroyed(texture:SurfaceTexture):Boolean {
        alpha=0f
        generation++
        // Release the native window after pending GL work, including when
        // Compose releases the view before TextureView reports destruction.
        if(!worker.post{renderer?.close();renderer=null;nativeTexture=null;texture.release()})texture.release()
        return false
    }
    fun release(){if(released)return;released=true;generation++;ExerciseRenderDiagnostics.detach(this);worker.post{renderer?.close();renderer=null;request=null;thread.quitSafely()}}
}

private class ExerciseGlRenderer(texture:SurfaceTexture) {
    private val egl=EglWindow(texture)
    private var program=0
    private var vbo=0
    private var vertexCount=0
    val triangleCount get()=vertexCount/3
    private var closed=false
    private var lastMeshKey:List<Any?>?=null
    private var lastBackground:Color?=null
    private var buffer:FloatBuffer=ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var staging=FloatArray(0)
    private var shadowExercise:Exercise?=null
    private var shadowBackground:Color?=null
    private var shadow=FloatArray(0)
    private val locations=mutableMapOf<String,Int>()
    private val builder = MeshBuilder()
    init {
        try {
        val vertex="""
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            uniform vec2 uRotation;
            uniform vec4 uFrame;
            uniform float uHeight;
            uniform float uMirror;
            uniform float uPulse;
            varying vec3 vColor;
            vec3 camera(vec3 p) {
                float x=p.x*uRotation.x+p.z*uRotation.y;
                float z=-p.x*uRotation.y+p.z*uRotation.x;
                return vec3(x,p.y*0.98558477-z*0.16918235,p.y*0.16918235+z*0.98558477);
            }
            void main() {
                vec3 p=camera(aPosition*vec3(uMirror,1.0,1.0)-vec3(0.0,uHeight,0.0));
                float w=4.8-p.z;
                gl_Position=vec4(p.x*uFrame.x-uFrame.z*w,p.y*uFrame.y-uFrame.w*w,1.02020202*w-0.20202020,w);
                vec3 normal=camera(aNormal*vec3(uMirror,1.0,1.0));
                if(dot(normal,normal)<0.1) {
                    float kinetic=smoothstep(0.10,0.40,aColor.r-max(aColor.g,aColor.b));
                    vColor=min(aColor*(1.0+0.12*uPulse*kinetic),vec3(1.0));
                } else {
                    normal=normalize(normal);
                    float key=max(dot(normal,normalize(vec3(-0.35,0.72,0.80))),0.0);
                    float fill=max(dot(normal,normalize(vec3(0.65,0.35,0.30))),0.0);
                    float backFill=max(dot(normal,normalize(vec3(0.15,-0.25,-0.90))),0.0);
                    float rim=1.0-abs(normal.z);rim=rim*rim*rim;
                    float redDom=smoothstep(0.18,0.48,aColor.r-max(aColor.g,aColor.b));
                    float isMuscle=redDom*(1.0-smoothstep(0.20,0.30,aColor.g));
                    float baseLight=clamp(0.58+0.28*key+0.14*fill+0.10*backFill,0.56,1.0);
                    float muscleLight=mix(baseLight,clamp(0.80+0.16*key+0.08*fill+0.06*backFill,0.80,1.06),isMuscle);
                    float rimFade=smoothstep(0.18,0.38,max(aColor.r,max(aColor.g,aColor.b)))*(1.0-0.70*isMuscle);
                    vec3 color=aColor*muscleLight+vec3(0.94,0.96,1.0)*rim*0.045*rimFade;
                    float primaryMask=smoothstep(0.68,0.84,aColor.r)*isMuscle;
                    color+=aColor*isMuscle*(0.06+0.025*primaryMask);
                    vColor=min(color,vec3(1.0));
                }
            }
        """.trimIndent()
        val fragment="""
            precision mediump float;
            varying vec3 vColor;
            void main() {
                // Matte diffuse/rim and schematic emission vary smoothly over
                // the mesh. Interpolation avoids repeating lighting per pixel.
                gl_FragColor=vec4(vColor,1.0);
            }
        """.trimIndent()
        program=glProgram(vertex,fragment)
        val ids=IntArray(1);GLES20.glGenBuffers(1,ids,0);vbo=ids[0]
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        // Muscle patches use both mesh windings. Depth testing, not painter
        // ordering, determines which body/equipment surface is visible.
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        listOf("uRotation","uFrame","uHeight","uMirror","uPulse").forEach{locations[it]=GLES20.glGetUniformLocation(program,it)}
        listOf("aPosition","aNormal","aColor").forEach{locations[it]=GLES20.glGetAttribLocation(program,it)}
        Log.i("TAMO-3D","Native depth viewport initialized: ${GLES20.glGetString(GLES20.GL_VERSION)}")
        val samples=IntArray(1);GLES20.glGetIntegerv(GLES20.GL_SAMPLES,samples,0)
        Log.i("TAMO-3D","Exercise edge samples: ${samples[0]}")
        }catch(error:Throwable){close();throw error}
    }
    private val emptyGround = FloatArray(0)
    private fun groundShadow(scene:SceneRequest):FloatArray {
        if (scene.exercise.name == "Dumbbell walking lunge") return emptyGround
        if(shadowExercise==scene.exercise && shadowBackground==scene.background)return shadow
        val pose=poseFor(scene.exercise,0f)
        val center=V3(pose.hips.x,.001f,pose.hips.z)
        val packed=ArrayList<Float>(10_000)
        fun emit(point:V3,color:Color) {
            packed.add(point.x);packed.add(point.y);packed.add(point.z)
            packed.add(0f);packed.add(0f);packed.add(0f)
            packed.add(color.red);packed.add(color.green);packed.add(color.blue)
        }
        fun triangle(a:V3,b:V3,c:V3,color:Color){emit(a,color);emit(b,color);emit(c,color)}
        fun gridLine(a:V3,b:V3) {
            val side=Y.cross((b-a).unit())*.0008f;val tint=Color(0xFF20252A)
            triangle(a-side,b-side,b+side,tint);triangle(a-side,b+side,a+side,tint)
        }
        for(i in -6..6) {
            val d=i*.15f
            gridLine(center+V3(d,0f,-.90f),center+V3(d,0f,.90f))
            gridLine(center+V3(-.90f,0f,d),center+V3(.90f,0f,d))
        }
        val ring=Color(0xFF3B3B42)
        for(radius in listOf(.52f,.46f))for(i in 0 until 64) {
            val a=i*2*PI.toFloat()/64;val b=(i+1)*2*PI.toFloat()/64
            fun point(angle:Float,r:Float)=center+V3(cos(angle)*r,0f,sin(angle)*r*.88f)
            val p0=point(a,radius);val p1=point(b,radius);val p2=point(b,radius-.0028f);val p3=point(a,radius-.0028f)
            triangle(p0,p1,p2,ring);triangle(p0,p2,p3,ring)
        }
        for(x in -4..4)for(z in -4..4)if(x*x+z*z<18) {
            val p=center+V3(x*.103f,0f,z*.093f);val d=.003f
            triangle(p+V3(-d,0f,0f),p+V3(0f,0f,d),p+V3(d,0f,0f),Color(0xFF25252B))
            triangle(p+V3(-d,0f,0f),p+V3(d,0f,0f),p+V3(0f,0f,-d),Color(0xFF25252B))
        }
        val marker=center+V3(0f,.0001f,.46f)
        triangle(marker+V3(-.012f,0f,0f),marker+V3(0f,0f,.025f),marker+V3(.012f,0f,0f),Color(0xFFD71921))
        shadowExercise=scene.exercise;shadowBackground=scene.background;shadow=packed.toFloatArray()
        return shadow
    }
    fun render(scene:SceneRequest,width:Int,height:Int,economical:Boolean) {
        val frame=sceneFrame(scene.exercise,scene.angle);val scale=frame.scale(width.toFloat(),height.toFloat());val angle=scene.angle*PI.toFloat()/180
        egl.makeCurrent()
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,vbo)
        val meshKey=listOf(scene.exercise,scene.position,scene.highlight,scene.cyclePhase,economical,scene.athlete,scene.athleteBlend)
        if(lastMeshKey!=meshKey || lastBackground!=scene.background) {
            val shadow=groundShadow(scene)
            val faces=buildModel(scene.exercise,scene.position,scene.highlight,cyclePhase=scene.cyclePhase,economical=economical,athlete=scene.athlete,athleteBlend=scene.athleteBlend,b=builder)
            vertexCount=faces.sumOf{(it.vertices.size-2)*3}+shadow.size/9
            val values=vertexCount*9
            if(buffer.capacity()<values)buffer=ByteBuffer.allocateDirect(values*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            if(staging.size<values)staging=FloatArray(values)
            buffer.clear()
            var offset=0
            fun emit(v:V3,n:V3,color:Color) {
                staging[offset++]=v.x;staging[offset++]=v.y;staging[offset++]=v.z
                staging[offset++]=n.x;staging[offset++]=n.y;staging[offset++]=n.z
                staging[offset++]=color.red;staging[offset++]=color.green;staging[offset++]=color.blue
            }
            for(f in faces) {
                val normal=if(f.normals==null)polygonNormal(f.vertices) else Y
                for(i in 1 until f.vertices.lastIndex) {
                    emit(f.vertices[0],f.normals?.get(0) ?: normal,f.vertexColors?.get(0) ?: f.color);emit(f.vertices[i],f.normals?.get(i) ?: normal,f.vertexColors?.get(i) ?: f.color);emit(f.vertices[i+1],f.normals?.get(i+1) ?: normal,f.vertexColors?.get(i+1) ?: f.color)
                }
            }
            shadow.copyInto(staging,offset);offset+=shadow.size
            check(offset==values){"Exercise vertex stream size mismatch"}
            // One bulk transfer replaces nine DirectFloatBuffer calls for
            // every emitted vertex. Both arrays retain their peak capacity.
            buffer.put(staging,0,values)
            buffer.flip()
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER,values*4,buffer,GLES20.GL_DYNAMIC_DRAW)
            lastMeshKey=meshKey
            lastBackground=scene.background
        }
        GLES20.glViewport(0,0,width,height);GLES20.glClearColor(scene.background.red,scene.background.green,scene.background.blue,1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT);GLES20.glUseProgram(program)
        GLES20.glUniform2f(locations.getValue("uRotation"),cos(angle),sin(angle))
        GLES20.glUniform1f(locations.getValue("uHeight"),frame.centerHeight)
        GLES20.glUniform1f(locations.getValue("uPulse"),(.5f+.5f*sin(scene.position*PI.toFloat())).coerceIn(0f,1f))
        GLES20.glUniform1f(locations.getValue("uMirror"),if(scene.mirrored)-1f else 1f)
        GLES20.glUniform4f(locations.getValue("uFrame"),2*scale*4.8f/width,2*scale*4.8f/height,2*frame.centerX*scale/width,2*frame.centerY*scale/height)
        listOf("aPosition" to 0,"aNormal" to 3,"aColor" to 6).forEach{(name,offset)->val index=locations.getValue(name);GLES20.glEnableVertexAttribArray(index);GLES20.glVertexAttribPointer(index,3,GLES20.GL_FLOAT,false,36,offset*4)}
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,vertexCount)
        check(GLES20.glGetError()==GLES20.GL_NO_ERROR){"OpenGL drawing error"}
        egl.swap()
    }
    fun close() {
        if(closed)return
        closed=true
        try { egl.makeCurrent();if(vbo!=0)GLES20.glDeleteBuffers(1,intArrayOf(vbo),0);if(program!=0)GLES20.glDeleteProgram(program) }
        finally { lastMeshKey=null;staging=FloatArray(0);shadow=FloatArray(0);shadowExercise=null;shadowBackground=null;egl.close() }
    }
}
