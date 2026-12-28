package com.example.tamo

import com.example.tamo.ui.*
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class FloorContactAuditTest {
    @Test fun posedContactSurfacesStayAboveTheFloor() {
        val names = setOf("Resistance band pulldown", "Fire hydrant", "Donkey kick", "Cat-cow", "Ab wheel rollout", "Burpee", "Push-up", "Forward lunge")
        val rows = mutableListOf("exercise\tavatar\ttier\tphase\tpart\tbones\trest\tposed")
        val penetrations = mutableListOf<String>()
        for (variant in ExerciseAthleteVariant.entries) for (economical in listOf(false,true)) {
            val mesh = when (variant) {
                ExerciseAthleteVariant.Female -> if (economical) BakedBlenderAthleteStore.femaleEcon else BakedBlenderAthleteStore.female
                ExerciseAthleteVariant.Male -> if (economical) BakedBlenderAthleteStore.maleEcon else BakedBlenderAthleteStore.male
            }
            for (exercise in DemoExercises.filter { it.name in names }) {
                val minima = mutableMapOf<Int, Pair<Float, String>>()
                for (index in 0..64) {
                    val phase = index/64f
                    val sample = exerciseSample(exercise, phase)
                    val pose = buildModel(exercise, sample.position, false, cyclePhase = sample.cyclePhase,
                        mirrored = sample.mirrored, economical = economical, athlete = variant)
                    for (face in mesh.tv0.indices) {
                        val part = mesh.tPart[face].toInt()
                        val indices = intArrayOf(mesh.tv0[face], mesh.tv1[face], mesh.tv2[face])
                        for ((corner, point) in pose[face].vertices.withIndex()) {
                            val v = indices[corner]
                            val region = if(part >= BlenderPart.SHOE) 3 else when(mesh.vb0[v].toInt()) {
                                in 7..8 -> 1
                                in 9..14 -> 2
                                else -> 0
                            }
                            if (point.y >= (minima[region]?.first ?: Float.POSITIVE_INFINITY)) continue
                            val rest = V3(mesh.vx[v], mesh.vy[v], mesh.vz[v])
                            minima[region] = point.y to "${exercise.name}\t$variant\t$economical\t$phase\t$part\t${mesh.vb0[v]}/${mesh.vb1[v]}\t$rest\t$point"
                        }
                    }
                }
                rows.addAll(minima.toSortedMap().values.map { it.second })
                val lowest = minima.values.minBy { it.first }
                if (lowest.first < -.002f) penetrations += lowest.second
            }
        }
        File("build/reports/floor-contact-audit.tsv").writeText(rows.joinToString("\n"))
        assertTrue(penetrations.isEmpty(), penetrations.joinToString("\n"))
    }
}
