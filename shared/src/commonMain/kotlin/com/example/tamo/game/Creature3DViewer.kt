package com.example.tamo.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tamo.ui.LocalTamoType
import com.example.tamo.ui.TileShape
import kotlinx.coroutines.delay
import kotlin.math.*

internal data class VoxelBlock(
    val x: Float,
    val y: Float,
    val z: Float,
    val sizeZ: Float,
    val baseColor: Color,
    val emissive: Boolean = false
)

internal class Voxel3DModel(
    val blocks: List<VoxelBlock>,
    val accentColor: Color,
    val hasHalo: Boolean,
    val hasParticles: Boolean,
    val span: Float
)

internal fun buildCreature3DModel(
    blueprint: SpriteBlueprint,
    type: EnemyType,
    skin: EnemySkinDef?
): Voxel3DModel {
    val rows = blueprint.frameA
    val h = rows.size
    val w = rows.maxOfOrNull { it.length } ?: 1
    val grid = Array(h) { y -> CharArray(w) { x -> rows[y].getOrNull(x) ?: '.' } }

    val tintCol = skin?.let { Color(it.primaryTintHex) }
    val accCol = skin?.let { Color(it.accentHex) } ?: when (type) {
        EnemyType.ApolakiTrial -> Color(0xFFFFCF4A)
        EnemyType.MariaMakiling -> Color(0xFF56F2D6)
        EnemyType.SarimanokGuardian -> Color(0xFFFF8838)
        EnemyType.AncientAswang -> Color(0xFFE03448)
        else -> Color(0xFFFFCF4A)
    }

    fun colorFor(ch: Char): Color {
        val base = blueprint.palette[ch] ?: Color.Gray
        if (skin == null) return base
        return when {
            ch == 'o' -> base
            ch in blueprint.eyeChars -> accCol
            else -> lerp(base, tintCol!!, if (skin.hornOrWingStyle == 2) 0.56f else 0.48f)
        }
    }

    fun isSolid(x: Int, y: Int): Boolean =
        y in 0 until h && x in 0 until w && grid[y][x] != '.' && grid[y][x] != ' '

    fun interiorDepth(x: Int, y: Int): Int {
        var d = 0
        for (r in 1..4) {
            if (isSolid(x - r, y) && isSolid(x + r, y) && isSolid(x, y - r) && isSolid(x, y + r)) d++
            else break
        }
        return d
    }

    val blocks = ArrayList<VoxelBlock>(w * h * 4)
    val cx = (w - 1) / 2f
    val cy = (h - 1) / 2f
    val rx = (w * 0.48f).coerceAtLeast(3f)
    val ry = (h * 0.50f).coerceAtLeast(3f)

    // Species silhouette profile parameters so rotated side views have true figurine volume & zero hollow gaps
    val maxCoreHalfZ = when {
        type.boss -> 3.6f
        type in setOf(EnemyType.Kapre, EnemyType.Sarangay, EnemyType.Berberoka, EnemyType.Bungisngis, EnemyType.Batibat) -> 3.1f
        type in setOf(EnemyType.Tikbalang, EnemyType.Sigbin, EnemyType.Aswang, EnemyType.Balbal) -> 2.7f
        type == EnemyType.Nuno -> 2.9f
        else -> 2.35f
    }

    val isQuadrupedOrSnout = type in setOf(EnemyType.Tikbalang, EnemyType.Sigbin, EnemyType.Aswang, EnemyType.Balbal, EnemyType.Sarangay)
    val isWinged = type in setOf(EnemyType.Manananggal, EnemyType.SarimanokGuardian, EnemyType.Berbalang, EnemyType.AncientAswang)
    val zStep = 0.68f

    for (y in 0 until h) {
        val ny = y - cy
        val yNorm = ny / ry
        for (x in 0 until w) {
            val ch = grid[y][x]
            if (ch == '.' || ch == ' ') continue

            val nx = x - cx
            val xNorm = nx / rx
            val col = colorFor(ch)
            val depth = interiorDepth(x, y)
            val isOutline = ch == 'o'
            val isEye = ch in blueprint.eyeChars

            // Smooth anatomical ellipsoidal depth + interior core fullness
            val radialSq = (xNorm * xNorm * 0.78f + yNorm * yNorm * 0.52f).coerceIn(0f, 0.96f)
            val ellipsoid = sqrt(1f - radialSq)
            val baseHalfZ = when {
                isOutline -> (maxCoreHalfZ * 0.36f * ellipsoid).coerceAtLeast(0.75f)
                else -> (maxCoreHalfZ * (0.45f + 0.22f * depth.coerceAtMost(3)) * ellipsoid).coerceIn(0.95f, maxCoreHalfZ)
            }

            // Species Z-offset bias for true 3D side silhouette (snouts forward, wings angled back, mounds flared at base)
            var zBias = 0f
            var halfZ = baseHalfZ
            if (isQuadrupedOrSnout) {
                when {
                    yNorm < -0.18f -> { zBias += 1.25f; halfZ *= 1.05f } // protruding muzzle / skull forward
                    yNorm > 0.35f -> zBias += if ((x + y) % 2 == 0) 0.45f else -0.45f // alternating stride legs
                    else -> zBias -= 0.35f
                }
            }
            if (isWinged && abs(xNorm) > 0.42f && yNorm in -0.55f..0.45f) {
                // Sweep outer wing pixels backwards in -Z to create a real V-shaped wing profile
                val wingExt = (abs(xNorm) - 0.42f) * 3.4f
                zBias -= (0.9f + wingExt)
                halfZ = halfZ.coerceAtMost(1.05f)
            }
            if (type == EnemyType.Nuno && yNorm > 0.15f) {
                // Flared circular anthill base
                halfZ = (halfZ + 0.9f).coerceAtMost(3.4f)
            }
            if (type == EnemyType.MariaMakiling && abs(xNorm) > 0.32f && yNorm > -0.1f) {
                // Draped cloak trailing back slightly
                zBias -= 0.75f
            }
            if (isEye) {
                zBias += 0.35f
            }

            // Fill continuous Z-column so 90-degree rotation has zero vertical cracks
            val steps = ((halfZ * 2f) / zStep).roundToInt().coerceAtLeast(2)
            for (s in 0..steps) {
                val frac = s.toFloat() / steps
                val z = zBias - halfZ + frac * (halfZ * 2f)
                val shadeTone = when {
                    s == 0 -> lerp(col, Color.Black, 0.24f)
                    s == steps -> col
                    else -> lerp(col, Color.Black, 0.10f * (1f - frac))
                }
                blocks += VoxelBlock(nx, ny, z, zStep, shadeTone, emissive = isEye && s >= steps - 1)
            }
        }
    }

    // Species-specific sculptural 3D appendages (snouts, cigars, shields, coiled serpent tail, fanned wings)
    when (type) {
        EnemyType.Bakunawa -> {
            val bodyCol = tintCol?.let { lerp(Color(0xFF144E52), it, 0.5f) } ?: Color(0xFF144E52)
            val bellyCol = accCol
            for (seg in 1..11) {
                val ang = seg * 0.55f
                val tx = -seg * 1.15f + sin(ang) * 2.2f
                val ty = cy * 0.28f + cos(ang * 0.8f) * 2.0f
                val tz = -seg * 1.35f - cos(ang) * 1.2f
                val rad = (2.1f - seg * 0.12f).coerceAtLeast(0.7f)
                for (rz in -1..1) for (ry in -1..1) {
                    if (abs(rz) + abs(ry) <= 1 || seg < 6) {
                        val c = if (ry == 1) bellyCol else bodyCol
                        blocks += VoxelBlock(tx, ty + ry * 0.72f, tz + rz * 0.72f, rad, c)
                    }
                }
                // Glowing dorsal crest fin along spine
                if (seg % 2 == 1) {
                    blocks += VoxelBlock(tx, ty - 1.35f, tz, 0.8f, accCol, emissive = true)
                }
            }
            // Projecting lower jaw & twin barbels forward (+Z)
            for (jaw in 1..3) {
                blocks += VoxelBlock(0f, 1.5f, maxCoreHalfZ + jaw * 0.65f, 0.9f, bodyCol)
                blocks += VoxelBlock(-1.6f, 0.5f, maxCoreHalfZ + jaw * 0.7f, 0.6f, accCol, emissive = true)
                blocks += VoxelBlock(1.6f, 0.5f, maxCoreHalfZ + jaw * 0.7f, 0.6f, accCol, emissive = true)
            }
        }
        EnemyType.Kapre -> {
            // Iconic Kapre hand-carved tabako cigar extending straight forward (+Z) with glowing ember tip
            for (step in 1..4) {
                val z = maxCoreHalfZ + step * 0.68f
                val col = if (step == 4) Color(0xFFFF6A2E) else Color(0xFF5D3A24)
                blocks += VoxelBlock(2.2f, -1.6f, z, 0.85f, col, emissive = step == 4)
            }
        }
        EnemyType.Tikbalang -> {
            // Long equine snout jutting forward (+Z) + twin swept ears
            for (step in 1..4) {
                val z = maxCoreHalfZ * 0.75f + step * 0.65f
                blocks += VoxelBlock(0f, -cy * 0.42f + step * 0.25f, z, 1.2f, Color(0xFF6B4C35))
                blocks += VoxelBlock(-0.7f, -cy * 0.42f + step * 0.25f, z, 0.9f, Color(0xFF4F3624))
                blocks += VoxelBlock(0.7f, -cy * 0.42f + step * 0.25f, z, 0.9f, Color(0xFF4F3624))
            }
        }
        EnemyType.SarimanokGuardian, EnemyType.Manananggal, EnemyType.AncientAswang, EnemyType.Berbalang -> {
            // Layered swept-back 3D wings in negative Z space
            val wingSpan = if (type.boss) 7 else 5
            for (side in listOf(-1f, 1f)) {
                for (step in 1..wingSpan) {
                    val wx = side * (cx * 0.55f + step * 0.95f)
                    val wy = -cy * 0.15f - step * 0.42f
                    val wz = -1.3f - step * 0.78f
                    val featherCol = if (step >= wingSpan - 1) accCol else tintCol ?: Color(0xFF3E2942)
                    blocks += VoxelBlock(wx, wy, wz, 0.95f, featherCol, emissive = type == EnemyType.SarimanokGuardian && step == wingSpan)
                    blocks += VoxelBlock(wx, wy + 0.9f, wz, 0.85f, lerp(featherCol, Color.Black, 0.2f))
                }
            }
        }
        EnemyType.ApolakiTrial -> {
            // Curved solar crest behind helmet (-Z) + forward spear hilt (+Z)
            for (i in 0..8) {
                val a = -PI.toFloat() * 0.85f + i * (PI.toFloat() * 0.7f / 8f)
                blocks += VoxelBlock(cos(a) * (cx * 0.95f), -cy * 0.35f + sin(a) * (cx * 0.85f), -1.8f, 0.9f, accCol, emissive = i % 2 == 0)
            }
            for (step in 1..4) {
                blocks += VoxelBlock(cx * 0.72f, 0.5f, 0.8f + step * 0.75f, 0.85f, Color(0xFFFFD86B), emissive = step == 4)
            }
        }
        EnemyType.Bungisngis, EnemyType.Sarangay -> {
            // Sculpted curved tusks / bull horns jutting forward in +Z
            for (side in listOf(-1f, 1f)) {
                for (step in 1..3) {
                    blocks += VoxelBlock(side * (2.6f + step * 0.5f), -cy * 0.2f - step * 0.6f, maxCoreHalfZ * 0.75f + step * 0.62f, 0.85f, Color(0xFFEAE0C8))
                }
            }
        }
        else -> Unit
    }

    // Add skin horns / halo crown in 3D space
    val style = skin?.hornOrWingStyle ?: 0
    if (style == 1) {
        for (side in listOf(-1f, 1f)) {
            for (step in 1..3) {
                blocks += VoxelBlock(side * (2.5f + step * 0.8f), -cy - step * 0.9f, 0.5f + step * 0.45f, 0.9f, accCol, emissive = step == 3)
            }
        }
    }

    return Voxel3DModel(
        blocks = blocks,
        accentColor = accCol,
        hasHalo = style == 2,
        hasParticles = skin?.hasParticles == true || type.boss,
        span = max(w, h).toFloat()
    )
}

@Composable
internal fun Creature3DInspector(
    type: EnemyType,
    skin: EnemySkinDef?,
    atlas: FolkloreAtlas,
    locked: Boolean,
    modifier: Modifier = Modifier
) {
    val blueprint = remember(type) { atlas.enemyBlueprints.getValue(type) }
    val model = remember(type, skin) { buildCreature3DModel(blueprint, type, skin) }

    var yaw by remember(type, skin) { mutableStateOf(0.45f) }
    var pitch by remember(type, skin) { mutableStateOf(-0.18f) }
    var zoom by remember(type, skin) { mutableStateOf(1.05f) }
    var autoSpin by remember(type) { mutableStateOf(true) }
    var animTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(autoSpin) {
        while (true) {
            delay(33L)
            animTime += 0.033f
            if (autoSpin) yaw += 0.018f
        }
    }

    val mono = LocalTamoType.current.mono
    val accent = if (locked) Color(0xFF74747E) else model.accentColor

    Column(
        modifier
            .fillMaxWidth()
            .clip(FolkloreCardShape)
            .background(Color(0xFF101012))
            .border(1.dp, Color(0xFF242429), FolkloreCardShape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(216.dp)
                .clip(FolklorePillShape)
                .background(Color(0xFF000000))
                .border(1.dp, Color(0xFF242429), FolklorePillShape)
                .pointerInput(type) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        autoSpin = false
                        yaw += dragAmount.x * 0.012f
                        pitch = (pitch - dragAmount.y * 0.010f).coerceIn(-0.95f, 0.95f)
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f + 6f
                val baseUnit = (min(size.width, size.height) / (model.span * 1.48f)) * zoom
                val cosY = cos(yaw); val sinY = sin(yaw)
                val cosP = cos(pitch); val sinP = sin(pitch)
                val bobY = sin(animTime * 2.4f) * 0.30f

                // Subtle horizon stage floor & Nothing-OS tactical micro dot-matrix backdrop
                val horizonY = cy + model.span * baseUnit * 0.24f
                drawRect(
                    color = accent.copy(alpha = if (locked) 0.03f else 0.07f),
                    topLeft = Offset(0f, horizonY),
                    size = Size(size.width, size.height - horizonY)
                )
                drawRect(
                    color = accent.copy(alpha = if (locked) 0.12f else 0.22f),
                    topLeft = Offset(0f, horizonY),
                    size = Size(size.width, 1.5f)
                )

                val dotStep = 20f
                val dotCol = accent.copy(alpha = if (locked) 0.10f else 0.15f)
                var gx = dotStep
                while (gx < size.width) {
                    var gy = dotStep
                    while (gy < horizonY) {
                        drawRect(dotCol, Offset(gx - 0.75f, gy - 0.75f), Size(1.5f, 1.5f))
                        gy += dotStep
                    }
                    gx += dotStep
                }

                // Pixel-stepped stone pedestal & turntable base ring under figurine
                val ringY = cy + model.span * baseUnit * 0.45f
                val ringRx = model.span * baseUnit * 0.46f
                val ringRy = ringRx * 0.30f
                val plinthRows = 6
                for (r in -plinthRows..plinthRows) {
                    val norm = r.toFloat() / plinthRows
                    val wFrac = sqrt((1f - norm * norm).coerceAtLeast(0f))
                    val barW = ringRx * 1.72f * wFrac
                    val py = ringY + norm * ringRy * 0.92f
                    val col = if (abs(r) == plinthRows) Color(0xFF283036) else Color(0xFF15191D)
                    drawRect(col, Offset(cx - barW / 2f, py), Size(barW, 3f))
                }
                for (deg in 0 until 360 step 10) {
                    val rad = deg * (PI.toFloat() / 180f) + yaw
                    val px = ((cx + cos(rad) * ringRx) / 2f).roundToInt() * 2f
                    val py = ((ringY + sin(rad) * ringRy) / 2f).roundToInt() * 2f
                    val major = deg % 90 == 0
                    drawRect(
                        accent.copy(alpha = if (major) 0.75f else 0.32f),
                        Offset(px - (if (major) 1f else 0f), py - (if (major) 1f else 0f)),
                        Size(if (major) 4f else 2.5f, if (major) 4f else 2.5f)
                    )
                }
                // Stepped pixel contact shadow directly beneath creature
                for (row in -2..2) {
                    val barW = ringRx * 0.98f * (1f - abs(row) * 0.24f)
                    drawRect(
                        Color.Black.copy(alpha = 0.82f),
                        Offset(cx - barW / 2f, ringY + row * 2.5f),
                        Size(barW, 2.5f)
                    )
                }

                data class Projected(val sx: Float, val sy: Float, val depth: Float, val w: Float, val col: Color)
                val projected = ArrayList<Projected>(model.blocks.size + 24)
                val camDist = 44f
                val lx = 0.48f; val ly = -0.62f; val lz = 0.62f

                for (b in model.blocks) {
                    val x1 = b.x * cosY - b.z * sinY
                    val z1 = b.x * sinY + b.z * cosY
                    val by = b.y + bobY
                    val y2 = by * cosP - z1 * sinP
                    val z2 = by * sinP + z1 * cosP

                    val persp = camDist / (camDist - z2).coerceAtLeast(10f)
                    val sx = cx + x1 * baseUnit * persp
                    val sy = cy + y2 * baseUnit * persp
                    val blockW = baseUnit * persp * 1.18f

                    // Crisp 4-step quantized directional voxel lighting
                    val rawFacing = ((z1 / 3f).coerceIn(-0.4f, 0.8f) * lz + (-by / model.span).coerceIn(-0.4f, 0.5f) * (-ly) + (x1 / model.span) * lx)
                    val quantizedStep = ((0.70f + rawFacing * 0.48f).coerceIn(0.45f, 1.24f) * 5f).roundToInt() / 5f
                    val rawCol = if (locked) Color(0xFF1A1A22) else b.baseColor
                    val litCol = when {
                        locked -> if (quantizedStep > 0.9f) Color(0xFF23232D) else rawCol
                        b.emissive -> lerp(rawCol, Color.White, 0.30f)
                        quantizedStep > 1f -> lerp(rawCol, Color.White, (quantizedStep - 1f) * 0.42f)
                        else -> lerp(rawCol, Color.Black, (1f - quantizedStep) * 0.52f)
                    }
                    projected += Projected(sx, sy, z2, blockW, litCol)
                }

                // Pixel-voxel halo ring for Celestial / Golden / Legendary skins
                if (model.hasHalo && !locked) {
                    val haloR = model.span * 0.34f
                    val haloY = -model.span * 0.58f + bobY
                    for (i in 0 until 12) {
                        val a = i * (2f * PI.toFloat() / 12f) + animTime * 1.2f
                        val hx = cos(a) * haloR
                        val hz = sin(a) * haloR
                        val x1 = hx * cosY - hz * sinY
                        val z1 = hx * sinY + hz * cosY
                        val y2 = haloY * cosP - z1 * sinP
                        val z2 = haloY * sinP + z1 * cosP
                        val persp = camDist / (camDist - z2).coerceAtLeast(10f)
                        projected += Projected(
                            cx + x1 * baseUnit * persp,
                            cy + y2 * baseUnit * persp,
                            z2,
                            baseUnit * 0.58f * persp,
                            accent
                        )
                    }
                }

                // Crisp pixel ember sparks (quantized size, zero soft bokeh spheres)
                if (model.hasParticles && !locked) {
                    val orbitR = model.span * 0.56f
                    for (i in 0 until 6) {
                        val a = animTime * 1.4f + i * 1.047f
                        val px = cos(a) * orbitR
                        val pz = sin(a) * orbitR
                        val py = sin(animTime * 2.1f + i) * (model.span * 0.24f)
                        val x1 = px * cosY - pz * sinY
                        val z1 = px * sinY + pz * cosY
                        val y2 = py * cosP - z1 * sinP
                        val z2 = py * sinP + z1 * cosP
                        val persp = camDist / (camDist - z2).coerceAtLeast(10f)
                        projected += Projected(
                            cx + x1 * baseUnit * persp,
                            cy + y2 * baseUnit * persp,
                            z2,
                            baseUnit * 0.42f * persp,
                            accent
                        )
                    }
                }

                projected.sortBy { it.depth }
                for (p in projected) {
                    val px = (p.sx - p.w / 2f).roundToInt().toFloat()
                    val py = (p.sy - p.w / 2f).roundToInt().toFloat()
                    val sz = p.w.roundToInt().coerceAtLeast(2).toFloat()
                    drawRect(color = p.col, topLeft = Offset(px, py), size = Size(sz, sz))
                }
            }

            Text(
                "3D VOXEL · DRAG TO ROTATE",
                fontFamily = mono,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
                color = Color(0xFFA0A0A0),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            )
            Text(
                "${((yaw * 180f / PI.toFloat()) % 360f).roundToInt()}°",
                fontFamily = mono,
                fontSize = 9.sp,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            )
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InspectorChip("- ZOOM") { zoom = (zoom - 0.2f).coerceAtLeast(0.65f) }
            InspectorChip("+ ZOOM") { zoom = (zoom + 0.2f).coerceAtMost(2.2f) }
            InspectorChip(if (autoSpin) "PAUSE SPIN" else "AUTO SPIN", active = autoSpin) { autoSpin = !autoSpin }
            InspectorChip("RESET") {
                yaw = 0.45f; pitch = -0.18f; zoom = 1.05f; autoSpin = true
            }
        }
    }
}

@Composable
private fun RowScope.InspectorChip(label: String, active: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .weight(1f)
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .background(if (active) Color.White else Color(0xFF000000))
            .border(1.dp, if (active) Color.White else Color(0xFF242429), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontFamily = LocalTamoType.current.mono,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color.Black else Color(0xFFA0A0A0),
            maxLines = 1
        )
    }
}
