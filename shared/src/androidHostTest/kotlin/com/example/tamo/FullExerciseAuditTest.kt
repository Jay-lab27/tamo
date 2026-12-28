package com.example.tamo

import com.example.tamo.ui.*
import java.io.File
import java.lang.management.ManagementFactory
import kotlin.math.*
import kotlin.test.*

/** Catalog-wide measurements, with no claim of clinical/coach certification. */
class FullExerciseAuditTest {
    @Test fun exportEveryRegisteredExercise() {
        val out=File("build/reports/exercise-catalog").apply{mkdirs()}
        val label=System.getenv("TAMO_EXERCISE_AUDIT_LABEL") ?: "current"
        val bean=ManagementFactory.getThreadMXBean() as? com.sun.management.ThreadMXBean
        val id=Thread.currentThread().threadId()
        val rows=mutableListOf<String>()
        for(e in DemoExercises) {
            val guide=guideFor(e.name)
            val poses=(0..64).map{poseFor(e,it/64f)}
            var error=0f
            for(p in poses) {
                error=max(error,abs((p.shoulders-p.hips).length()-.51f))
                for(i in 0..1) {
                    error=max(error,abs((p.elbows[i]-p.shoulder(i)).length()-.30f))
                    error=max(error,abs((p.hands[i]-p.elbows[i]).length()-.29f))
                    error=max(error,abs((p.knees[i]-p.hips-p.right*(if(i==0)-.15f else .15f)).length()-.45f))
                    error=max(error,abs((p.feet[i]-p.knees[i]).length()-.45f))
                }
            }
            repeat(12){buildModel(e,it/12f,true)}
            val bytes=bean?.getThreadAllocatedBytes(id) ?: 0L
            val times=LongArray(40){i->val start=System.nanoTime();buildModel(e,(i%20)/20f,true);System.nanoTime()-start}.sorted()
            val allocated=((bean?.getThreadAllocatedBytes(id) ?: 0L)-bytes)/40
            val faces=buildModel(e,.5f,true)
            repeat(12){buildModel(e,it/12f,true,economical=true)}
            val lowBytes=bean?.getThreadAllocatedBytes(id) ?: 0L
            val lowTimes=LongArray(40){i->val start=System.nanoTime();buildModel(e,(i%20)/20f,true,economical=true);System.nanoTime()-start}.sorted()
            val lowAllocated=((bean?.getThreadAllocatedBytes(id) ?: 0L)-lowBytes)/40
            val lowFaces=buildModel(e,.5f,true,economical=true)
            val sides=(0..1).map { side ->
                val origin=poses.first().feet[side]
                poses.maxOf{(it.feet[side]-origin).length()}
            }
            rows+=listOf(e.name,e.purpose().name,e.equipment,guide?.movement?.name ?: "MISSING",e.staticHold(),
                error,faces.sumOf{it.vertices.size-2},times[20]/1e6,times[37]/1e6,allocated,
                poses.minOf{it.feet.minOf{f->f.y}},sides[0],sides[1],"Professional form validation pending",
                lowFaces.sumOf{it.vertices.size-2},lowTimes[20]/1e6,lowTimes[37]/1e6,lowAllocated).joinToString("\t")
        }
        File(out,"$label.tsv").writeText("exercise\tpurpose\tequipment\tmovement\tstatic\tmaximum_bone_error\ttriangles\tmesh_p50_ms\tmesh_p95_ms\tallocated_bytes\tminimum_ankle_y\tleft_foot_travel\tright_foot_travel\tform_status\teconomical_triangles\teconomical_mesh_p50_ms\teconomical_mesh_p95_ms\teconomical_allocated_bytes\n"+rows.joinToString("\n"))
        File(out,"catalog-names.txt").writeText(DemoExercises.joinToString("\n"){it.name})
        assertEquals(DemoExercises.size,DemoExercises.map{it.name}.distinct().size)
        assertTrue(DemoExercises.all{guideFor(it.name)!=null})
        println("Measured ${rows.size} registered exercises; categories=${DemoExercises.groupingBy{it.purpose()}.eachCount()}")
    }
}
