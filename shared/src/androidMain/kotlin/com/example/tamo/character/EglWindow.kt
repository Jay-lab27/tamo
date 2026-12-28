package com.example.tamo.character

import android.graphics.SurfaceTexture
import android.opengl.*

/** Displays are process-shared; destroying one thumbnail must not terminate another context. */
private object EglDisplayOwner {
    private var users=0
    private var display:EGLDisplay=EGL14.EGL_NO_DISPLAY
    @Synchronized fun acquire():EGLDisplay {
        if(users==0) {
            val candidate=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            check(candidate!=EGL14.EGL_NO_DISPLAY && EGL14.eglInitialize(candidate,IntArray(2),0,IntArray(2),0))
            display=candidate
        }
        users++
        return display
    }
    @Synchronized fun release() {
        check(users>0)
        users--
        if(users==0) { EGL14.eglTerminate(display);display=EGL14.EGL_NO_DISPLAY }
    }
}

internal class EglWindow(texture:SurfaceTexture) {
    private val display=EglDisplayOwner.acquire()
    private var context:EGLContext=EGL14.EGL_NO_CONTEXT
    private var surface:EGLSurface=EGL14.EGL_NO_SURFACE
    private var closed=false
    init {
        try {
            val attributes=intArrayOf(EGL14.EGL_RENDERABLE_TYPE,EGL14.EGL_OPENGL_ES2_BIT,EGL14.EGL_SURFACE_TYPE,EGL14.EGL_WINDOW_BIT,EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_ALPHA_SIZE,8,EGL14.EGL_DEPTH_SIZE,16,EGL14.EGL_NONE)
            val configs=arrayOfNulls<EGLConfig>(1);val count=IntArray(1)
            check(EGL14.eglChooseConfig(display,attributes,0,configs,0,1,count,0)&&count[0]>0)
            context=EGL14.eglCreateContext(display,configs[0],EGL14.EGL_NO_CONTEXT,intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE),0)
            check(context!=EGL14.EGL_NO_CONTEXT)
            surface=EGL14.eglCreateWindowSurface(display,configs[0],texture,intArrayOf(EGL14.EGL_NONE),0)
            check(surface!=EGL14.EGL_NO_SURFACE)
            makeCurrent()
            EGL14.eglSwapInterval(display,1)
        } catch(error:Throwable) { close();throw error }
    }
    fun makeCurrent() { check(!closed && EGL14.eglMakeCurrent(display,surface,surface,context)) }
    fun swap() { check(EGL14.eglSwapBuffers(display,surface)) { "EGL swap failed: ${EGL14.eglGetError()}" } }
    fun close() {
        if(closed)return
        closed=true
        EGL14.eglMakeCurrent(display,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT)
        if(surface!=EGL14.EGL_NO_SURFACE)EGL14.eglDestroySurface(display,surface)
        if(context!=EGL14.EGL_NO_CONTEXT)EGL14.eglDestroyContext(display,context)
        EGL14.eglReleaseThread()
        EglDisplayOwner.release()
    }
}

internal fun glProgram(vertex:String,fragment:String):Int {
    val shaders=mutableListOf<Int>()
    var program=0
    try {
        for((type,source) in listOf(GLES20.GL_VERTEX_SHADER to vertex,GLES20.GL_FRAGMENT_SHADER to fragment)) {
            val shader=GLES20.glCreateShader(type);shaders.add(shader)
            GLES20.glShaderSource(shader,source);GLES20.glCompileShader(shader)
            val status=IntArray(1);GLES20.glGetShaderiv(shader,GLES20.GL_COMPILE_STATUS,status,0)
            check(status[0]!=0) { GLES20.glGetShaderInfoLog(shader) }
        }
        program=GLES20.glCreateProgram()
        shaders.forEach { GLES20.glAttachShader(program,it) }
        GLES20.glLinkProgram(program)
        val status=IntArray(1);GLES20.glGetProgramiv(program,GLES20.GL_LINK_STATUS,status,0)
        check(status[0]!=0) { GLES20.glGetProgramInfoLog(program) }
        return program
    } catch(error:Throwable) { if(program!=0)GLES20.glDeleteProgram(program);throw error }
    finally { shaders.forEach { GLES20.glDeleteShader(it) } }
}
