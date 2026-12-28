package com.example.tamo.ui

import android.graphics.Bitmap
import android.os.Debug
import android.os.Process
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.tamo.character.RenderFramePacer
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private class ReviewSamples {
    private var name=""
    private var measuring=false
    private var began=0L
    private var first:CompletableDeferred<Unit>?=null
    private var firstSwap=0L
    private var triangles=0
    private val times=ArrayList<ExerciseRenderObservation>()
    private var last:ExerciseRenderObservation?=null
    @Synchronized fun prepare(exercise:String):CompletableDeferred<Unit> {
        name=exercise;times.clear();measuring=false;began=System.nanoTime();firstSwap=0L;triangles=0
        return CompletableDeferred<Unit>().also{first=it}
    }
    @Synchronized fun frame(value:ExerciseRenderObservation) {
        if(value.name!=name)return
        last=value
        triangles=maxOf(triangles,value.triangles)
        if(firstSwap==0L){firstSwap=value.completedNanos;first?.complete(Unit)}
        if(measuring && times.size<2048)times.add(value)
    }
    @Synchronized fun start(){times.clear();measuring=true}
    @Synchronized fun finish():List<ExerciseRenderObservation>{measuring=false;return times.toList()}
    @Synchronized fun firstMilliseconds()=(firstSwap-began)/1e6
    @Synchronized fun maximumTriangles()=triangles
    @Synchronized fun presented(exercise:Exercise,phase:Float,angle:Float,highlight:Boolean)=last?.let{ExerciseRenderDiagnostics.matches(it,exercise,phase,angle,highlight)}==true
}

/** Used only by the debug-manifest review activity. Not part of app navigation. */
@Composable
fun ExerciseCatalogReview(output:File,label:String,dark:Boolean=false,minimumMillis:Long=3600,exercises:List<Exercise> = DemoExercises,reviewViews:Boolean=false,highlight:Boolean=true,athlete:ExerciseAthleteVariant=ExerciseAthleteVariant.Female,reviewPhases:List<Float> = emptyList(),measurePlayback:Boolean=true,onComplete:()->Unit={}) {
    val samples=remember{ReviewSamples()}
    var current by remember{mutableStateOf<Exercise?>(null)}
    var index by remember{mutableIntStateOf(0)}
    val phase=remember{mutableFloatStateOf(0f)}
    var fps by remember{mutableIntStateOf(60)}
    var status by remember{mutableStateOf("Preparing")}
    var camera by remember{mutableStateOf<Float?>(null)}
    val results=remember{JSONArray()}
    val theme=if(dark)darkColorScheme(surfaceContainer=Color(0xFF141416),background=Color(0xFF0A0A0B)) else lightColorScheme(surfaceContainer=Color.White,background=Color(0xFFF3F3F1))
    DisposableEffect(samples){ExerciseRenderDiagnostics.listener=samples::frame;onDispose{ExerciseRenderDiagnostics.listener=null}}
    LaunchedEffect(label) {
        output.mkdirs()
        for((i,e) in exercises.withIndex()) {
            camera=null
            index=i;status="Loading";phase.floatValue=ExerciseRenderDiagnostics.startPhase(e)
            val ready=samples.prepare(e.name)
            current=e
            val record=JSONObject().put("index",i).put("exercise",e.name).put("purpose",e.purpose().name).put("movement",guideFor(e.name)?.movement?.name).put("equipment",e.equipment).put("static",ExerciseRenderDiagnostics.isStatic(e)).put("form_validation","Professional review pending")
            try {
                withTimeout(15000){ready.await()}
                record.put("first_swap_ms",samples.firstMilliseconds())
                repeat(3){withFrameNanos{}}
                captureReview(output,"${i.toString().padStart(3,'0')}-start")
                if(measurePlayback) {
                    status="Measuring"
                    val duration=reviewDurationMillis(e,minimumMillis)
                    val cpuStart=Process.getElapsedCpuTime()
                    val start=System.nanoTime()
                    samples.start()
                    val pacer=RenderFramePacer()
                    while(System.nanoTime()-start<duration*1_000_000L) {
                        withFrameNanos { now ->
                            if(pacer.shouldRender(now,fps)) {
                                phase.floatValue=(ExerciseRenderDiagnostics.startPhase(e)+(now-start)/1_000_000f/duration)%1f
                            }
                        }
                    }
                    val end=System.nanoTime();val cpuEnd=Process.getElapsedCpuTime()
                    val frames=samples.finish()
                    val durations=frames.map{(it.completedNanos-it.startedNanos)/1e6}.sorted()
                    val intervals=frames.zipWithNext{a,b->(b.completedNanos-a.completedNanos)/1e6}.sorted()
                    record.put("observation_ms",(end-start)/1e6).put("process_cpu_percent_one_core",(cpuEnd-cpuStart)*1e8/(end-start))
                        .put("rendered_frames",frames.size).put("selected_fps",fps)
                        .put("swap_fps",if(frames.size>1)(frames.size-1)*1e9/(frames.last().completedNanos-frames.first().completedNanos) else JSONObject.NULL)
                        .put("render_cpu_swap_p50_ms",if(durations.isNotEmpty())durations[durations.size/2] else JSONObject.NULL)
                        .put("render_cpu_swap_p95_ms",if(durations.isNotEmpty())durations[((durations.size-1)*.95).toInt()] else JSONObject.NULL)
                        .put("swap_interval_p50_ms",if(intervals.isNotEmpty())intervals[intervals.size/2] else JSONObject.NULL)
                        .put("swap_interval_p95_ms",if(intervals.isNotEmpty())intervals[((intervals.size-1)*.95).toInt()] else JSONObject.NULL)
                        .put("maximum_triangles",samples.maximumTriangles())
                        .put("gpu_occupancy",JSONObject.NULL)
                    record.put("pss_kib",withContext(Dispatchers.Default){Debug.getPss()})
                }
                phase.floatValue=if(ExerciseRenderDiagnostics.isStatic(e))0f else ExerciseRenderDiagnostics.endPhase(e)
                withTimeout(8000) {
                    while(!samples.presented(e,phase.floatValue,ExerciseRenderDiagnostics.defaultAngle(e),highlight))delay(16)
                }
                repeat(2){withFrameNanos{}}
                captureReview(output,"${i.toString().padStart(3,'0')}-end")
                if(reviewViews) {
                    val views=JSONArray()
                    for((endpoint,value) in listOf("start" to 0f,"end" to 1f))for(angle in listOf(0f,45f,90f,180f)) {
                        phase.floatValue=if(value==0f)ExerciseRenderDiagnostics.startPhase(e) else ExerciseRenderDiagnostics.endPhase(e)
                        camera=angle
                        withTimeout(8000) {
                            while(!samples.presented(e,phase.floatValue,angle,highlight))delay(16)
                        }
                        repeat(3){withFrameNanos{}}
                        val file="${i.toString().padStart(3,'0')}-$endpoint-${angle.toInt()}"
                        captureReview(output,file)
                        views.put(JSONObject().put("endpoint",endpoint).put("angle",angle).put("png","$file.png"))
                    }
                    record.put("views",views)
                }
                if(reviewPhases.isNotEmpty()) {
                    val captures=JSONArray()
                    val angles=if(reviewViews)listOf(0f,90f,180f) else listOf(ExerciseRenderDiagnostics.defaultAngle(e))
                    for((step,value) in reviewPhases.withIndex())for(angle in angles) {
                        phase.floatValue=value
                        camera=angle
                        withTimeout(8000) {
                            while(!samples.presented(e,value,angle,highlight))delay(16)
                        }
                        repeat(3){withFrameNanos{}}
                        val file="${i.toString().padStart(3,'0')}-phase-${step.toString().padStart(2,'0')}-${angle.toInt()}"
                        captureReview(output,file)
                        captures.put(JSONObject().put("phase",value).put("angle",angle).put("png","$file.png"))
                    }
                    record.put("phases",captures)
                }
                record.put("status","rendered")
            }catch(cancelled:CancellationException){if(cancelled !is TimeoutCancellationException)throw cancelled;record.put("status","failed").put("error",cancelled.toString())}
            catch(error:Throwable){record.put("status","failed").put("error",error.toString())}
            results.put(record)
            withContext(Dispatchers.IO){File(output,"$label.json").writeText(JSONObject().put("label",label).put("theme",if(dark)"Dark" else "Light").put("highlight",highlight).put("completed",i+1).put("expected",exercises.size).put("results",results).toString(2))}
            Log.i("TAMO-AUDIT","$label ${i+1}/${exercises.size} ${e.name}: ${record.optString("status")}")
        }
        current=null;status="Complete";onComplete()
    }
    MaterialTheme(colorScheme=theme) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(16.dp).statusBarsPadding(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text("Exercise renderer review: $label",style=MaterialTheme.typography.titleMedium)
                Text("${index+1} / ${exercises.size} · $status")
                current?.let { e ->
                    Text(e.name,style=MaterialTheme.typography.titleLarge)
                    ExerciseAuditViewport(e,phase,{fps=it},Modifier.fillMaxWidth().height(300.dp),camera,highlight,athlete)
                    Text("${e.purpose().label} · ${e.equipment}")
                }
            }
        }
    }
}

private suspend fun captureReview(output:File,name:String) {
    val bitmap=ExerciseRenderDiagnostics.capture() ?: error("No presented native TextureView")
    withContext(Dispatchers.IO) {
        try{File(output,"$name.png").outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))}}
        finally{bitmap.recycle()}
    }
}

private fun reviewDurationMillis(e:Exercise,minimum:Long)=maxOf(minimum,ExerciseRenderDiagnostics.nominalDurationMillis(e))
