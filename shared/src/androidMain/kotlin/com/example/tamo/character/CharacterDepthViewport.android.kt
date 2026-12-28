package com.example.tamo.character

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.graphics.SurfaceTexture
import android.opengl.GLES20
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
import android.view.TextureView
import android.view.View
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.*

@Composable
internal actual fun CharacterDepthViewport(mesh:CharacterMesh,pose:FloatArray,yaw:Float,active:Boolean,modifier:Modifier,onReady:()->Unit,onFailure:()->Unit,onFrameBudget:(Int)->Unit,previous:CharacterMesh?,blend:Float) {
    val ready by rememberUpdatedState(onReady)
    val failure by rememberUpdatedState(onFailure)
    val budget by rememberUpdatedState(onFrameBudget)
    val scope=rememberCoroutineScope()
    AndroidView(factory={ context ->
        CharacterTexture(context,{ready()},{failure()},{scope.launch { CharacterMeshCache.trim() }},{budget(it)})
    },modifier=modifier,update={it.scene(mesh,pose,yaw,active,previous,blend)},onRelease={it.release()})
}

private data class AvatarRequest(val mesh:CharacterMesh,val pose:FloatArray,val yaw:Float,val active:Boolean,val previous:CharacterMesh?,val blend:Float)

/** Latest request wins. Only this worker owns GL; no work or asset parsing on UI input. */
private class CharacterTexture(context:Context,val ready:()->Unit,val failure:()->Unit,val trim:()->Unit,val frameBudget:(Int)->Unit):
    TextureView(context),TextureView.SurfaceTextureListener,ComponentCallbacks2 {
    private val thread=HandlerThread("TAMO-Avatar").apply{start()}
    private val worker=Handler(thread.looper)
    private val main=Handler(Looper.getMainLooper())
    private val pending=AtomicBoolean(false)
    @Volatile private var request:AvatarRequest?=null
    @Volatile private var released=false
    @Volatile private var generation=0
    private var renderer:AvatarRenderer?=null
    private var widthPixels=1;private var heightPixels=1
    private var viewWidth=1;private var viewHeight=1
    private var nativeTexture:SurfaceTexture?=null
    private fun resizeSurface() {
        val factor=min(1f,(if(budget.low)640f else 960f)/max(viewWidth,viewHeight))
        widthPixels=(viewWidth*factor).toInt().coerceAtLeast(1);heightPixels=(viewHeight*factor).toInt().coerceAtLeast(1)
        nativeTexture?.setDefaultBufferSize(widthPixels,heightPixels)
    }
    private var firstFrame=true
    private val budget=FrameBudget((context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).isLowRamDevice || Runtime.getRuntime().availableProcessors()<=2)
    private val app=context.applicationContext
    private val telemetry=RenderTelemetry("avatar",app.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE!=0)
    init { isOpaque=false;surfaceTextureListener=this;importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO;app.registerComponentCallbacks(this);main.post{if(!released)frameBudget(budget.targetFps)} }
    fun scene(mesh:CharacterMesh,pose:FloatArray,yaw:Float,active:Boolean,previous:CharacterMesh?,blend:Float) { request=AvatarRequest(mesh,pose,yaw,active,previous,blend);draw() }
    private fun draw() {
        if(released || !pending.compareAndSet(false,true))return
        val token=generation
        worker.post {
            var consumed:AvatarRequest?=null
            try {
                val scene=request ?: return@post
                consumed=scene
                if(released || token!=generation || !scene.active)return@post
                val renderer=renderer ?: return@post
                val start=System.nanoTime()
                renderer.render(scene,widthPixels,heightPixels)
                telemetry.frame(start)
                if(budget.record((System.nanoTime()-start)/1e6f)){resizeSurface();main.post{if(!released)frameBudget(budget.targetFps)}}
                if(firstFrame) { firstFrame=false;main.post{if(!released)ready()} }
            } catch(error:Throwable) { report(error,token) }
            finally { pending.set(false);if(consumed!=null && request!==consumed)draw() }
        }
    }
    private fun report(error:Throwable,token:Int) {
        Log.e("TAMO-3D","Character depth rendering failed",error)
        main.post { if(!released && token==generation)failure() }
    }
    override fun onSurfaceTextureAvailable(texture:SurfaceTexture,width:Int,height:Int) {
        val token=++generation
        worker.post {
            if(released || token!=generation)return@post
            try { renderer?.close();renderer=null;nativeTexture=texture;viewWidth=width;viewHeight=height;resizeSurface();renderer=AvatarRenderer(texture);firstFrame=true;draw() }
            catch(error:Throwable){report(error,token)}
        }
    }
    override fun onSurfaceTextureSizeChanged(texture:SurfaceTexture,width:Int,height:Int) { worker.post{viewWidth=width;viewHeight=height;resizeSurface();draw()} }
    override fun onSurfaceTextureUpdated(texture:SurfaceTexture)=Unit
    override fun onSurfaceTextureDestroyed(texture:SurfaceTexture):Boolean {
        generation++
        if(!worker.post { renderer?.close();renderer=null;nativeTexture=null;texture.release() })texture.release()
        return false
    }
    fun release() {
        if(released)return
        released=true;generation++;app.unregisterComponentCallbacks(this)
        worker.post { renderer?.close();renderer=null;request=null;thread.quitSafely() }
    }
    @Suppress("DEPRECATION")
    override fun onLowMemory()=trim()
    @Suppress("DEPRECATION")
    override fun onTrimMemory(level:Int) { if(level>=ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)trim() }
    override fun onConfigurationChanged(configuration:Configuration)=Unit
}

private class AvatarRenderer(texture:SurfaceTexture) {
    private val egl=EglWindow(texture)
    private var program=0
    private val vbos=IntArray(2)
    private val uploaded=arrayOfNulls<CharacterMesh>(2)
    private var closed=false
    private val uniforms=IntArray(5)
    private val attributes=IntArray(4)
    init {
        try {
            program=glProgram("""
                attribute vec3 aPosition;
                attribute vec3 aNormal;
                attribute vec3 aColor;
                attribute float aBone;
                uniform mat4 uBones[12];
                uniform vec3 uPivots[12];
                uniform vec2 uYaw;
                uniform vec2 uScale;
                varying vec3 vColor;
                void main() {
                    int bone=int(aBone);
                    mat4 skin=uBones[bone];
                    int parent=-1;
                    if(bone==2 || bone==3)parent=1;
                    if(bone==6)parent=2;
                    if(bone==7)parent=3;
                    if(bone==8)parent=4;
                    if(bone==9)parent=5;
                    vec3 p;
                    vec3 n;
                    if(parent>=0) {
                        vec3 joint=uPivots[bone];
                        float weight=1.0-smoothstep(joint.y-0.100,joint.y+0.020,aPosition.y);
                        mat3 r=mat3(uBones[parent])*(1.0-weight)+mat3(skin)*weight;
                        // Correct the joint-volume loss of linear matrix skinning.
                        r=mat3(normalize(r[0]),normalize(r[1]),normalize(r[2]));
                        p=(uBones[parent]*vec4(joint,1.0)).xyz+r*(aPosition-joint);
                        n=r*aNormal;
                    } else {
                        p=(skin*vec4(aPosition,1.0)).xyz;
                        n=mat3(skin)*aNormal;
                    }
                    float x=p.x*uYaw.x+p.z*uYaw.y;
                    float z=-p.x*uYaw.y+p.z*uYaw.x;
                    gl_Position=vec4(x*uScale.x,(p.y-1.04)*uScale.y,-z*0.4,1.0);
                    n=normalize(vec3(n.x*uYaw.x+n.z*uYaw.y,n.y,-n.x*uYaw.y+n.z*uYaw.x));
                    float key=max(dot(n,normalize(vec3(-0.35,0.65,0.8))),0.0);
                    float fill=max(dot(n,normalize(vec3(0.65,0.2,-0.4))),0.0);
                    float light=0.55+0.35*key+0.15*fill;
                    float rim=1.0-abs(n.z);rim=rim*rim*rim;
                    float signal=smoothstep(0.10,0.40,aColor.r-max(aColor.g,aColor.b));
                    vec3 color=aColor*min(light,1.0)+vec3(0.94,0.96,1.0)*rim*0.065;
                    color+=vec3(0.843,0.098,0.129)*signal*0.10;
                    vColor=min(color,vec3(1.0));
                }
            """.trimIndent(),"""
                precision mediump float;
                varying vec3 vColor;
                uniform float uOpacity;
                void main() {
                    gl_FragColor=vec4(vColor,uOpacity);
                }
            """.trimIndent())
            GLES20.glGenBuffers(2,vbos,0)
            listOf("uBones[0]","uYaw","uScale","uPivots[0]","uOpacity").forEachIndexed { i,name -> uniforms[i]=GLES20.glGetUniformLocation(program,name) }
            listOf("aPosition","aNormal","aColor","aBone").forEachIndexed { i,name -> attributes[i]=GLES20.glGetAttribLocation(program,name) }
            check((uniforms.toList()+attributes.toList()).all{it>=0})
            GLES20.glUseProgram(program)
            GLES20.glUniform3fv(uniforms[3],IndustrialBoneCount,industrialPivotValues,0)
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            Log.i("TAMO-3D","Character depth viewport initialized: ${GLES20.glGetString(GLES20.GL_VERSION)}")
        }catch(error:Throwable){close();throw error}
    }
    fun render(scene:AvatarRequest,width:Int,height:Int) {
        egl.makeCurrent()
        GLES20.glViewport(0,0,width,height);GLES20.glClearColor(0f,0f,0f,0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT);GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(uniforms[0],IndustrialBoneCount,false,scene.pose,0)
        val angle=scene.yaw*PI.toFloat()/180f
        GLES20.glUniform2f(uniforms[1],cos(angle),sin(angle))
        val scale=min(width/1.55f,height/2.18f)
        GLES20.glUniform2f(uniforms[2],2*scale/width,2*scale/height)
        fun draw(mesh:CharacterMesh,slot:Int,opacity:Float) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,vbos[slot])
            if(uploaded[slot]!==mesh) {
                val data=ByteBuffer.allocateDirect(mesh.bytes).order(ByteOrder.nativeOrder()).asFloatBuffer()
                data.put(mesh.vertices).flip()
                GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER,mesh.bytes,data,GLES20.GL_STATIC_DRAW)
                uploaded[slot]=mesh
                Log.i("TAMO-3D","Avatar mesh upload: ${mesh.vertexCount/3} triangles, ${mesh.bytes} bytes")
            }
            GLES20.glUniform1f(uniforms[4],opacity)
            val offsets=intArrayOf(0,3,6,9)
            for(i in 0..3) {GLES20.glEnableVertexAttribArray(attributes[i]);GLES20.glVertexAttribPointer(attributes[i],if(i==3)1 else 3,GLES20.GL_FLOAT,false,40,offsets[i]*4)}
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,mesh.vertexCount)
        }
        if(scene.previous!=null&&scene.blend<1f) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFuncSeparate(GLES20.GL_SRC_ALPHA,GLES20.GL_ONE_MINUS_SRC_ALPHA,GLES20.GL_ONE,GLES20.GL_ONE_MINUS_SRC_ALPHA)
            draw(scene.previous,1,1-scene.blend)
            GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
            draw(scene.mesh,0,scene.blend)
            GLES20.glDisable(GLES20.GL_BLEND)
        } else {
            if(uploaded[1]!=null) {GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,vbos[1]);GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER,0,null,GLES20.GL_STATIC_DRAW);uploaded[1]=null}
            draw(scene.mesh,0,1f)
        }
        check(GLES20.glGetError()==GLES20.GL_NO_ERROR)
        egl.swap()
    }
    fun close() {
        if(closed)return
        closed=true
        try { egl.makeCurrent();GLES20.glDeleteBuffers(2,vbos,0);if(program!=0)GLES20.glDeleteProgram(program) }
        finally {uploaded.fill(null);egl.close()}
    }
}
