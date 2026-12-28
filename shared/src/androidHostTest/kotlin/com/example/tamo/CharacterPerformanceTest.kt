package com.example.tamo

import com.example.tamo.ui.*
import java.io.File
import java.lang.management.ManagementFactory
import kotlin.test.Test

/** Reproducible CPU benchmark, not a GPU FPS or physical-device measurement. */
class CharacterPerformanceTest {
    @Test fun measureCharacterPipeline() {
        val exercises = listOf("Leg extension", "Barbell bench press", "Landmine T-bar row")
            .map { name -> DemoExercises.first { it.name == name } }
        val bean = ManagementFactory.getThreadMXBean() as? com.sun.management.ThreadMXBean
        val id = Thread.currentThread().threadId()
        fun allocated() = bean?.getThreadAllocatedBytes(id) ?: 0L
        val results = mutableListOf<String>()
        for (e in exercises) {
            repeat(80) { buildModel(e, (it % 60) / 60f, true) }
            val bytes = allocated()
            val times = LongArray(240) { i ->
                val start = System.nanoTime()
                val faces = buildModel(e, (i % 60) / 60f, true)
                check(faces.isNotEmpty())
                System.nanoTime() - start
            }.sorted()
            val allocatedBytes = (allocated() - bytes) / 240
            val cameraStart = System.nanoTime()
            repeat(40) { sceneFrame(e, it * 2.17f) }
            val cameraMs = (System.nanoTime() - cameraStart) / 40e6
            val triangles = buildModel(e, .5f, true).sumOf { it.vertices.size - 2 }
            results += "${e.name}\t${times[120]/1e6}\t${times[227]/1e6}\t$allocatedBytes\t$cameraMs\t$triangles"
        }
        val label = System.getenv("TAMO_BENCHMARK_LABEL") ?: "current"
        File("build/reports/character-performance").apply { mkdirs() }
            .resolve("$label.tsv").writeText("exercise\tmesh_p50_ms\tmesh_p95_ms\tallocated_bytes_per_mesh\tnew_angle_ms\ttriangles\n" + results.joinToString("\n"))
        println(results.joinToString("\n"))
    }
}
