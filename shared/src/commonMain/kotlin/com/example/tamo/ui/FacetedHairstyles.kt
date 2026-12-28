package com.example.tamo.ui

import androidx.compose.ui.graphics.Color
import kotlin.math.*

/** Head-local geometry shared by the character preview and the animated companion. */
internal val additionalHairModes = setOf("buzz", "quiff", "mohawk", "spacebuns", "braids", "wavy", "coveredBraids", "coveredWavy",
    "curlytop", "topknot", "highpuff", "sidebraid", "coveredSideBraid", "curtains", "coveredCurtains")

internal fun hairScalpMode(style: String) = when (style) {
    "coveredBraids", "coveredWavy", "coveredSideBraid", "coveredCurtains", "curlytop", "topknot" -> "buzz"
    "highpuff", "curtains" -> "spacebuns"
    "sidebraid" -> "braids"
    else -> style
}

private class HairGeometry {
    val faces = mutableListOf<Face>()

    fun triangle(a: V3, b: V3, c: V3, inside: V3, color: Color) {
        val points = listOf(a, b, c)
        val normal = polygonNormal(points)
        val flip = normal.dot((a + b + c) * (1f / 3f) - inside) < 0f
        faces += Face(if (flip) listOf(a, c, b) else points, color,
            normals = List(3) { if (flip) normal * -1f else normal })
    }

    fun shell(rings: List<List<V3>>, color: Color) {
        val centers = rings.map { ring -> ring.reduce { a, b -> a + b } * (1f / ring.size) }
        for (r in 0 until rings.lastIndex) for (i in rings[r].indices) {
            val j = (i + 1) % rings[r].size
            val a = rings[r][i]; val b = rings[r][j]
            val c = rings[r + 1][j]; val d = rings[r + 1][i]
            val inside = (centers[r] + centers[r + 1]) * .5f
            triangle(a, b, c, inside, color)
            triangle(a, c, d, inside, color)
        }
        for (r in listOf(0, rings.lastIndex)) {
            val ring = rings[r]; val center = centers[r]
            val neighbor = centers[if (r == 0) 1 else r - 1]
            val inside = center * .9f + neighbor * .1f
            for (i in ring.indices) triangle(center, ring[i], ring[(i + 1) % ring.size], inside, color)
        }
    }

    fun bun(center: V3, radii: V3, twist: Float) {
        val rings = listOf(-.94f, -.62f, 0f, .62f, .94f).map { h ->
            val radius = sqrt(1f - h * h)
            List(9) { i ->
                val angle = i * 2f * PI.toFloat() / 9f + h * twist
                center + V3(cos(angle) * radii.x * radius, h * radii.y, sin(angle) * radii.z * radius)
            }
        }
        shell(rings, AthleteMaterials.hair)
    }

    fun lock(points: List<V3>, widths: List<Float>, depths: List<Float>) {
        val rings = points.indices.map { i ->
            val axis = (points[(i + 1).coerceAtMost(points.lastIndex)] -
                points[(i - 1).coerceAtLeast(0)]).unit()
            val cross = axis.cross(Z)
            val across = if (cross.length() > .001f) cross.unit() else X
            val front = across.cross(axis).unit()
            List(6) { j ->
                val angle = j * 2f * PI.toFloat() / 6f
                points[i] + across * (cos(angle) * widths[i]) + front * (sin(angle) * depths[i])
            }
        }
        shell(rings, AthleteMaterials.hair)
    }

    fun crest(sections: List<FloatArray>) {
        // Each section contains z, base height, peak height, half-width and sideways lean.
        val rings = sections.map { (z, base, peak, width, lean) ->
            val height = peak - base
            listOf(V3(-width, base, z), V3(-width * .72f, base + height * .67f, z),
                V3(lean, peak, z), V3(width * .72f, base + height * .64f, z), V3(width, base, z))
        }
        shell(rings, AthleteMaterials.hair)
    }
}

/** The old cuts retain their original scalp. New cuts have individually shaped hairlines. */
internal fun facetedStyleScalp(style: String, economical: Boolean): List<Face>? {
    if (style !in additionalHairModes) return null
    val geometry = HairGeometry()
    val count = if (economical) 10 else 12
    val parted = style in setOf("spacebuns", "braids", "wavy")
    val scalpColor = if (style == "mohawk") AthleteMaterials.skin else AthleteMaterials.hair
    val hairline = List(count) { i ->
        val angle = i * 2f * PI.toFloat() / count
        val x = cos(angle); val z = sin(angle)
        val y = when {
            parted && z > .1f -> .087f - abs(x) * .052f
            style == "buzz" || style == "mohawk" -> if (z > .1f) .078f else .004f
            style == "quiff" && z > .1f -> .073f + x * .016f
            else -> if (z > .1f) .082f else -.027f
        }
        V3(x * .105f, y, z * .092f)
    }
    val ridge = List(count) { i ->
        val angle = i * 2f * PI.toFloat() / count
        V3(cos(angle) * .081f + if (style == "quiff") -.014f else 0f,
            if (style == "buzz" || style == "mohawk") .111f else .125f,
            sin(angle) * .069f)
    }
    val crown = V3(if (style == "quiff") -.025f else 0f,
        if (style == "buzz" || style == "mohawk") .121f else .140f,
        if (style == "quiff") .027f else -.008f)
    val inside = V3(0f, .025f, 0f)
    for (i in 0 until count) {
        val j = (i + 1) % count
        geometry.triangle(hairline[i], hairline[j], ridge[j], inside, scalpColor)
        geometry.triangle(hairline[i], ridge[j], ridge[i], inside, scalpColor)
        geometry.triangle(ridge[i], ridge[j], crown, inside, scalpColor)
    }
    return geometry.faces
}

/** Raised crests, buns, plaits and waves are closed solids attached to the head. */
internal fun facetedHairDetails(style: String): List<Face> {
    val g = HairGeometry()
    when (style) {
        "quiff" -> g.crest(listOf(
            floatArrayOf(.112f, .075f, .128f, .029f, -.012f),
            floatArrayOf(.088f, .084f, .188f, .061f, -.025f),
            floatArrayOf(.042f, .097f, .180f, .068f, -.031f),
            floatArrayOf(-.012f, .105f, .145f, .050f, -.024f),
            floatArrayOf(-.057f, .094f, .121f, .024f, -.009f)))
        "mohawk" -> g.crest(listOf(
            floatArrayOf(.097f, .071f, .100f, .011f, 0f),
            floatArrayOf(.080f, .084f, .148f, .021f, .014f),
            floatArrayOf(.061f, .093f, .190f, .024f, .021f),
            floatArrayOf(.046f, .099f, .143f, .026f, .009f),
            floatArrayOf(.015f, .104f, .207f, .028f, .025f),
            floatArrayOf(-.004f, .105f, .151f, .028f, .010f),
            floatArrayOf(-.032f, .100f, .190f, .024f, .021f),
            floatArrayOf(-.048f, .088f, .140f, .022f, .009f),
            floatArrayOf(-.070f, .065f, .158f, .019f, .017f),
            floatArrayOf(-.094f, .018f, .067f, .010f, 0f)))
        "spacebuns" -> for (side in listOf(-1f, 1f)) {
            g.bun(V3(side * .112f, .103f, -.028f), V3(.053f, .057f, .054f), side * .62f)
        }
        "curtains", "coveredCurtains" -> for (side in listOf(-1f, 1f)) {
            val points = listOf(V3(side * .006f, .113f, .057f), V3(side * .030f, .108f, .086f),
                V3(side * .063f, .080f, .087f), V3(side * .090f, .038f, .062f),
                V3(side * .102f, -.004f, .027f))
            val widths = listOf(.008f, .019f, .022f, .018f, .003f)
            val depths = listOf(.009f, .015f, .017f, .014f, .003f)
            val first = if (style == "coveredCurtains") 2 else 0
            g.lock(points.drop(first), widths.drop(first), depths.drop(first))
        }
        "curlytop" -> {
            // Overlapping coils form a rounded crown with an uneven edge.
            for (row in 0..2) for (column in 0..3) {
                val x = (column - 1.5f) * .042f + if (row == 1) .009f else 0f
                val z = .065f - row * .051f
                val y = .119f + (1f - abs(column - 1.5f) / 2f) * .025f - abs(row - 1) * .008f
                g.bun(V3(x, y, z), V3(.035f, .036f, .037f), (row + column) * .23f)
            }
        }
        "topknot" -> {
            g.bun(V3(0f, .138f, -.035f), V3(.036f, .027f, .036f), .2f)
            g.bun(V3(0f, .167f, -.042f), V3(.053f, .046f, .052f), .9f)
        }
        "highpuff" -> {
            g.bun(V3(-.046f, .143f, -.055f), V3(.096f, .076f, .076f), .6f)
            for (i in 0..4) {
                val angle = i * 2f * PI.toFloat() / 5f
                g.bun(V3(-.046f + cos(angle) * .069f, .151f + sin(angle) * .042f, -.041f),
                    V3(.036f, .036f, .047f), i * .3f)
            }
        }
        "braids", "coveredBraids", "sidebraid", "coveredSideBraid" -> for (side in
            if (style == "sidebraid" || style == "coveredSideBraid") listOf(1f) else listOf(-1f, 1f)) {
            for (i in 0..4) for (strand in listOf(-1f, 1f)) {
                val y = -.025f - i * .057f
                val z = -.050f + i.coerceAtMost(2) * .035f
                val x = side * (.097f + i * .003f)
                val s = strand * if (i % 2 == 0) 1f else -1f
                val taper = 1f - i * .085f
                g.lock(listOf(V3(x - s * .021f, y, z),
                    V3(x + s * .002f, y - .020f, z + .012f * strand),
                    V3(x + s * .019f, y - .042f, z + .007f * strand),
                    V3(x + s * .013f, y - .063f, z)),
                    listOf(.006f, .025f * taper, .022f * taper, .005f),
                    listOf(.006f, .023f * taper, .020f * taper, .005f))
            }
            val x = side * .11f
            g.lock(listOf(V3(x, -.301f, .025f), V3(x, -.322f, .027f), V3(x + side * .007f, -.354f, .021f)),
                listOf(.014f, .020f, .002f), listOf(.013f, .015f, .002f))
        }
        "wavy", "coveredWavy" -> {
            // Side and back locks bend in alternating directions to form a shoulder-length lob.
            for (side in listOf(-1f, 1f)) for (column in 0..2) {
                val z = .035f - column * .054f
                val x = side * (.101f - column * .008f)
                val points = (0..6).map { i ->
                    val t = i / 6f
                    V3(x + side * sin(t * 2f * PI.toFloat() + column * .65f) * .018f,
                        .046f - t * (.285f + column * .008f),
                        z + sin(t * 2f * PI.toFloat() + column) * .015f)
                }
                g.lock(points, listOf(.020f, .034f, .033f, .034f, .032f, .025f, .005f),
                    listOf(.020f, .033f, .033f, .033f, .030f, .024f, .005f))
            }
            for (column in -1..1) {
                val points = (0..6).map { i ->
                    val t = i / 6f
                    V3(column * .052f + sin(t * 2f * PI.toFloat() + column) * .013f,
                        .045f - t * .292f, -.084f - sin(t * 2f * PI.toFloat()) * .015f)
                }
                g.lock(points, listOf(.027f, .038f, .038f, .037f, .036f, .027f, .006f),
                    listOf(.018f, .027f, .028f, .028f, .026f, .021f, .005f))
            }
        }
    }
    return g.faces
}
