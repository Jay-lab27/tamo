package com.example.tamo.character

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import kotlin.math.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tamo.shared.generated.resources.Res

/** Flat source pixels only: x/y coordinates, original colors and 2D joint masks.
 * No depth, lighting, 3D model, EGL context or extruded surfaces. */
internal class PixelCharacterMesh(val xy: FloatArray, val colors: IntArray, val bones: IntArray)

internal fun buildPixelCharacterMesh(source: CharacterPixels): PixelCharacterMesh {
    val xy = ArrayList<Float>(); val colors = ArrayList<Int>(); val bones = ArrayList<Int>()
    fun point(x: Int, y: Int, color: Int, bone: Int) {
        xy.add((x - 40f) / 56f); xy.add((112f - y) / 56f)
        colors.add(color); bones.add(bone)
    }
    for (y in 0 until CharacterPixelHeight) {
        var x = 0
        while (x < CharacterPixelWidth) {
            val color = source.colors[y * 80 + x]; val bone = source.attachments[y * 80 + x]
            val start = x++
            while (x < 80 && source.colors[y * 80 + x] == color && source.attachments[y * 80 + x] == bone) x++
            if (color ushr 24 == 0) continue
            point(start, y, color, bone); point(x, y, color, bone); point(x, y + 1, color, bone)
            point(start, y, color, bone); point(x, y + 1, color, bone); point(start, y + 1, color, bone)
        }
    }
    return PixelCharacterMesh(xy.toFloatArray(), colors.toIntArray(), bones.toIntArray())
}

private object PixelCharacterCache {
    private val mutex = Mutex()
    private var atlas: CharacterAtlas? = null
    private val meshes = linkedMapOf<CharacterAppearance, PixelCharacterMesh>()
    suspend fun get(appearance: CharacterAppearance): PixelCharacterMesh = withContext(Dispatchers.Default) {
        mutex.withLock {
            meshes.remove(appearance)?.let { meshes[appearance] = it; return@withLock it }
            val source = atlas ?: CharacterAtlas.decode(Res.readBytes("files/character.atlas")).also { atlas = it }
            val mesh = buildPixelCharacterMesh(source.pixels(characterSlices(appearance)))
            if (meshes.size >= 4) meshes.remove(meshes.keys.first())
            meshes[appearance] = mesh
            mesh
        }
    }
}

/** Continuous 3/4 horizontal head-turn warp, leading-ear depth tuck & torso 3/4 narrowing. */
private fun warpDirectionalPixel(
    x: Float,
    y: Float,
    bone: Int,
    lookX: Float,
    lookY: Float,
): Pair<Float, Float> {
    val turn = lookX.coerceIn(-1f, 1f)
    val side = abs(turn)
    if (side <= 0.01f && abs(lookY - 0.15f) <= 0.05f) return x to y

    if (bone == 0) {
        val px = 40f + x * 56f
        val py = 112f - y * 56f
        // Lock neck base (py = 58) smoothly to 0 so tilted chin meets torso collar cleanly.
        val wy = when {
            py < 24f -> (0.42f + 0.58f * (py / 24f).coerceIn(0f, 1f))
            py <= 46f -> 1f
            else -> (1f - ((py - 46f) / 12f).coerceIn(0f, 1f))
        }
        // Tuck leading-side ear smoothly behind turned cheek so outer silhouette turns 3/4!
        val isEarRow = py in 34f..48f
        val isLeadingEar = isEarRow && ((turn > 0f && px >= 58f) || (turn < 0f && px <= 22f))
        if (isLeadingEar) {
            val dir = if (turn > 0f) 1f else -1f
            val earDepth = ((abs(px - 40f) - 18f) / 8f).coerceIn(0f, 1f)
            return (x - dir * side * earDepth * (2.6f / 56f)) to y
        }
        val ux = ((px - 40f) / 21f).coerceIn(-1f, 1f)
        val wx = (1f - ux * ux).coerceAtLeast(0f)
        val dx = turn * wx * wy * (3.6f / 56f)
        // Subtle vertical gaze only on strong vertical motion so side sprints stay upright & level.
        val vertBias = if (abs(lookY) > 0.45f) -lookY.coerceIn(-1f, 1f) * 0.55f / 56f else 0f
        return (x + dx) to (y + vertBias * wx * wy)
    }

    // Subtle 3/4 silhouette narrowing on torso/hips & asymmetric shoulder tuck
    if (side > 0.05f) {
        if (bone == 1) {
            return (x * (1f - 0.08f * side) + turn * (0.4f / 56f)) to y
        }
        if (bone in setOf(2, 3, 6, 7)) {
            val isLeftArm = bone == 2 || bone == 6
            val tuckPx = if ((turn > 0f && isLeftArm) || (turn < 0f && !isLeftArm)) 2.1f else 0.7f
            return (x * (1f - 0.06f * side) + turn * tuckPx / 56f) to y
        }
    }
    return x to y
}

/** Apply the original ten-part animation to flat artwork; preserve its palette. */
internal fun pixelCharacterPositions(
    mesh: PixelCharacterMesh,
    pose: FloatArray,
    width: Int,
    height: Int,
    lookX: Float = 0f,
    lookY: Float = 1f,
): FloatArray {
    val pixelScale = minOf(width / 80f, height / 112f).toInt().coerceAtLeast(1)
    val scale = 56f * pixelScale
    val left = width / 2f; val top = (height - 112f * pixelScale) / 2f
    return FloatArray(mesh.xy.size).also { output ->
        for (i in mesh.bones.indices) {
            val bone = mesh.bones[i]; val base = bone * 16
            val rawX = mesh.xy[i * 2]; val rawY = mesh.xy[i * 2 + 1]
            val (x, y) = warpDirectionalPixel(rawX, rawY, bone, lookX, lookY)
            val weight = characterSkinWeight(bone, rawY)
            val parent = characterParents[bone]
            var px = pose[base] * x + pose[base + 4] * y + pose[base + 12]
            var py = pose[base + 1] * x + pose[base + 5] * y + pose[base + 13]
            if (weight < 1f) {
                val (pxParent, pyParent) = warpDirectionalPixel(rawX, rawY, if (parent >= 0) parent else bone, lookX, lookY)
                val other = parent * 16
                val ox = if (parent >= 0) pose[other] * pxParent + pose[other + 4] * pyParent + pose[other + 12] else pxParent
                val oy = if (parent >= 0) pose[other + 1] * pxParent + pose[other + 5] * pyParent + pose[other + 13] else pyParent
                px = ox * (1 - weight) + px * weight; py = oy * (1 - weight) + py * weight
            }
            output[i * 2] = left + px * scale
            output[i * 2 + 1] = top + 112f * pixelScale - py * scale
        }
    }
}

private data class PixelFrameRequest(
    val mesh: PixelCharacterMesh,
    val pose: FloatArray,
    val lookX: Float,
    val lookY: Float,
)

/** Blink progress in 0f..1f (1f = eyes fully shut) on a ~3.6s natural cadence. */
internal fun blinkClosure(seconds: Float): Float {
    val cycle = seconds % 3.6f
    return when {
        cycle in 3.36f..3.50f -> sin(((cycle - 3.36f) / 0.14f) * PI.toFloat())
        else -> 0f
    }.coerceIn(0f, 1f)
}

/** Transforms a 2D pixel-space point (0..80, 0..112) using bone 0/limb transform + directional warp. */
private fun transformBonePoint(
    px: Float,
    py: Float,
    pose: FloatArray,
    boneOffset: Int,
    width: Float,
    height: Float,
    lookX: Float = 0f,
    lookY: Float = 1f,
): Offset {
    val pixelScale = minOf(width / 80f, height / 112f).toInt().coerceAtLeast(1)
    val scale = 56f * pixelScale
    val left = width / 2f
    val top = (height - 112f * pixelScale) / 2f
    val (nx, ny) = warpDirectionalPixel((px - 40f) / 56f, (112f - py) / 56f, boneOffset / 16, lookX, lookY)
    val x = pose[boneOffset] * nx + pose[boneOffset + 4] * ny + pose[boneOffset + 12]
    val y = pose[boneOffset + 1] * nx + pose[boneOffset + 5] * ny + pose[boneOffset + 13]
    return Offset(left + x * scale, top + 112f * pixelScale - y * scale)
}

private fun DrawScope.drawWarpedQuad(
    x0: Float, y0: Float, x1: Float, y1: Float,
    pose: FloatArray, color: Color, lookX: Float, lookY: Float,
) {
    val tl = transformBonePoint(x0, y0, pose, 0, size.width, size.height, lookX, lookY)
    val tr = transformBonePoint(x1, y0, pose, 0, size.width, size.height, lookX, lookY)
    val br = transformBonePoint(x1, y1, pose, 0, size.width, size.height, lookX, lookY)
    val bl = transformBonePoint(x0, y1, pose, 0, size.width, size.height, lookX, lookY)
    drawPath(Path().apply { moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close() }, color)
}

private fun DrawScope.drawDirectionalGaze(
    appearance: CharacterAppearance,
    pose: FloatArray,
    lookX: Float,
    lookY: Float,
) {
    val turn = lookX.coerceIn(-1f, 1f)
    if (abs(turn) <= 0.12f || !appearance.allowsEyeBlink()) return
    val female = appearance.type == CharacterType.Female
    val eyeTop = if (female) 37f else 35f
    val eyeBottom = 44f
    // High-contrast crisp narrowed iris so trailing sclera clearly reads left vs right at game scale
    val irisW = if (female) 3.8f else 3.3f
    val sclera = Color(0xFFFFFDF6)
    val irisColor = appearance.eyes.color
    val vertShift = lookY.coerceIn(-1f, 1f) * 0.65f
    val irisTop = (eyeTop + vertShift).coerceIn(eyeTop, eyeBottom - 3f)
    val irisBot = (eyeBottom + vertShift).coerceIn(eyeTop + 3f, eyeBottom)
    val t = ((turn + 1f) * 0.5f).coerceIn(0f, 1f)
    val catchCol = Color.White.copy(alpha = 0.85f)

    for (eyeStart in listOf(27f, 47f)) {
        val eyeEnd = eyeStart + 7f
        drawWarpedQuad(eyeStart, eyeTop, eyeEnd, eyeBottom, pose, sclera, lookX, lookY)
        val ix0 = eyeStart + t * (7f - irisW)
        val ix1 = ix0 + irisW
        drawWarpedQuad(ix0, irisTop, ix1, irisBot, pose, irisColor, lookX, lookY)
        // Bright 1px pixel eye catchlight shifted toward leading edge
        val hx0 = if (turn >= 0f) ix1 - 1.3f else ix0 + 0.2f
        val hy0 = irisTop + 0.6f
        drawWarpedQuad(hx0, hy0, hx0 + 1.1f, hy0 + 1.2f, pose, catchCol, lookX, lookY)
    }
}

private fun DrawScope.drawEyeBlinkOverlay(
    appearance: CharacterAppearance,
    pose: FloatArray,
    blink: Float,
    lookX: Float = 0f,
    lookY: Float = 1f,
) {
    if (blink <= 0.05f || !appearance.allowsEyeBlink()) return
    val female = appearance.type == CharacterType.Female
    val bottomY = 35f + 9f * blink
    val skin = appearance.skin.color
    val lash = Color(0xFF1E171A)
    val shifted = abs(lookX) > 0.12f
    val leftXStart = if (shifted) 27f else if (female) 28f else 29f
    val rightXStart = if (shifted) 47f else 46f
    val eyeWidth = if (shifted) 7f else if (female) 7f else 6f

    for (xStart in listOf(leftXStart, rightXStart)) {
        val tl = transformBonePoint(xStart, 35f, pose, 0, size.width, size.height, lookX, lookY)
        val tr = transformBonePoint(xStart + eyeWidth, 35f, pose, 0, size.width, size.height, lookX, lookY)
        val br = transformBonePoint(xStart + eyeWidth, bottomY, pose, 0, size.width, size.height, lookX, lookY)
        val bl = transformBonePoint(xStart, bottomY, pose, 0, size.width, size.height, lookX, lookY)
        val lidPath = Path().apply {
            moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
        }
        drawPath(lidPath, skin)
        if (blink > 0.35f) {
            val lashTopY = (bottomY - 1.15f).coerceAtLeast(35f)
            val ltl = transformBonePoint(xStart, lashTopY, pose, 0, size.width, size.height, lookX, lookY)
            val ltr = transformBonePoint(xStart + eyeWidth, lashTopY, pose, 0, size.width, size.height, lookX, lookY)
            val lashPath = Path().apply {
                moveTo(ltl.x, ltl.y); lineTo(ltr.x, ltr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
            }
            drawPath(lashPath, lash.copy(alpha = 0.88f * blink))
        }
    }
}

private fun DrawScope.drawMotionAccents(
    motion: CharacterMotion,
    seconds: Float,
    pose: FloatArray
) {
    val pixelScale = minOf(size.width / 80f, size.height / 112f).toInt().coerceAtLeast(1)
    val left = size.width / 2f
    val top = (size.height - 112f * pixelScale) / 2f
    val spriteW = 80f * pixelScale
    val spriteH = 112f * pixelScale
    val signal = Color(0xFFD71921)
    val chalk = Color(0xFFF5F5F5)

    // Subtle ground contact shadow beneath the character's shoes that shrinks during hops/jumps.
    val torsoLift = pose[16 + 13].coerceAtLeast(0f)
    val airFactor = (torsoLift / 0.14f).coerceIn(0f, 1f)
    val shadowWidth = spriteW * (0.44f - 0.16f * airFactor)
    val shadowHeight = (4.5f * pixelScale).coerceAtLeast(4f) * (1f - 0.25f * airFactor)
    drawOval(
        color = Color.Black.copy(alpha = 0.26f - 0.12f * airFactor),
        topLeft = Offset(left - shadowWidth / 2f, top + spriteH - shadowHeight * 0.72f),
        size = Size(shadowWidth, shadowHeight)
    )

    when (motion) {
        CharacterMotion.Wave -> {
            val handTip = transformBonePoint(61f, 88f, pose, 7 * 16, size.width, size.height)
            val arcCenter = Offset(handTip.x + pixelScale * 1.5f, handTip.y - pixelScale * 1.5f)
            val pulse = (sin(seconds * 10f) + 1f) * 0.5f
            val r = (3.4f * pixelScale).coerceAtLeast(6f)
            drawArc(
                color = signal.copy(alpha = 0.55f + 0.35f * pulse),
                startAngle = -75f,
                sweepAngle = 78f,
                useCenter = false,
                topLeft = Offset(arcCenter.x - r, arcCenter.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = (pixelScale * 0.8f).coerceAtLeast(1.8f))
            )
            val rOuter = r * 1.65f
            drawArc(
                color = signal.copy(alpha = 0.25f + 0.35f * (1f - pulse)),
                startAngle = -70f,
                sweepAngle = 68f,
                useCenter = false,
                topLeft = Offset(arcCenter.x - rOuter, arcCenter.y - rOuter),
                size = Size(rOuter * 2f, rOuter * 2f),
                style = Stroke(width = (pixelScale * 0.6f).coerceAtLeast(1.4f))
            )
        }
        CharacterMotion.Flex -> {
            val pulse = (sin(seconds * 2f * PI.toFloat() * 0.85f) + 1f) * 0.5f
            val tickLen = (2.8f * pixelScale).coerceAtLeast(5f)
            val strokeW = (pixelScale * 0.75f).coerceAtLeast(1.6f)
            for (side in listOf(-1f, 1f)) {
                val hand = transformBonePoint(if (side < 0) 19f else 61f, 86f, pose, if (side < 0) 6 * 16 else 7 * 16, size.width, size.height)
                val center = Offset(hand.x + side * pixelScale * 3.5f, hand.y - pixelScale * 2f)
                for (angleDeg in listOf(-32f, 0f, 32f)) {
                    val rad = (if (side < 0) 180f - angleDeg else angleDeg) * PI.toFloat() / 180f
                    val dir = Offset(cos(rad), sin(rad))
                    val start = center + dir * (tickLen * (0.45f + 0.35f * pulse))
                    val end = start + dir * tickLen
                    drawLine(signal.copy(alpha = 0.50f + 0.45f * pulse), start, end, strokeW)
                }
            }
        }
        CharacterMotion.Celebrate -> {
            val strokeW = (pixelScale * 0.65f).coerceAtLeast(1.5f)
            val armSize = (2.2f * pixelScale).coerceAtLeast(4f)
            for (idx in 0..3) {
                val phase = (seconds * 0.9f + idx * 0.25f) % 1f
                val alpha = sin(phase * PI.toFloat()).coerceIn(0f, 1f) * 0.85f
                val side = if (idx % 2 == 0) -1f else 1f
                val cx = left + side * spriteW * (0.28f + (idx / 2) * 0.14f)
                val cy = top + spriteH * (0.36f - phase * 0.24f)
                val color = (if (idx % 2 == 0) signal else chalk).copy(alpha = alpha)
                drawLine(color, Offset(cx - armSize, cy), Offset(cx + armSize, cy), strokeW)
                drawLine(color, Offset(cx, cy - armSize), Offset(cx, cy + armSize), strokeW)
            }
        }
        CharacterMotion.Jump -> {
            if (airFactor > 0.25f) {
                val strokeW = (pixelScale * 0.6f).coerceAtLeast(1.4f)
                val lineLen = (4f * pixelScale).coerceAtLeast(6f)
                for (side in listOf(-1f, 1f)) {
                    val lx = left + side * spriteW * 0.36f
                    val ly = top + spriteH * (0.72f + 0.08f * airFactor)
                    drawLine(signal.copy(alpha = 0.55f * airFactor), Offset(lx, ly), Offset(lx, ly + lineLen), strokeW)
                }
            }
        }
        CharacterMotion.Stretch -> {
            val phase = (sin(seconds * 2f * PI.toFloat() / 3.2f) + 1f) * 0.5f
            val dotR = (pixelScale * 0.95f).coerceAtLeast(2f)
            drawCircle(signal.copy(alpha = 0.35f + 0.35f * phase), dotR, Offset(left, top + 6f * pixelScale))
        }
        else -> Unit
    }
}

@Composable
internal fun AnimatedPixelCharacter(
    appearance: CharacterAppearance,
    motion: CharacterMotion,
    active: Boolean,
    reduced: Boolean,
    modifier: Modifier,
    lookX: Float = 0f,
    lookY: Float = 1f,
) {
    var mesh by remember { mutableStateOf<PixelCharacterMesh?>(null) }
    val animator = remember { CharacterAnimator() }
    var displayLookX by remember { mutableFloatStateOf(if (reduced) 0f else lookX) }
    var displayLookY by remember { mutableFloatStateOf(if (reduced) 1f else lookY) }
    var pose by remember { mutableStateOf(animator.sample(0f, 1f, motion, 1f, true, displayLookX, displayLookY)) }
    var eventAge by remember { mutableFloatStateOf(0f) }
    var seconds by remember { mutableFloatStateOf(0f) }
    val currentMotion by rememberUpdatedState(motion)
    val currentLookX by rememberUpdatedState(lookX)
    val currentLookY by rememberUpdatedState(lookY)
    LaunchedEffect(appearance) { mesh = PixelCharacterCache.get(appearance); eventAge = 0f }
    LaunchedEffect(motion) { eventAge = 0f }
    LaunchedEffect(active, reduced) {
        if (reduced) {
            displayLookX = 0f
            displayLookY = 1f
            pose = animator.sample(seconds, 1f, currentMotion, 1f, true, 0f, 1f)
            return@LaunchedEffect
        }
        if (!active) return@LaunchedEffect
        val pacer = RenderFramePacer(); var last = 0L
        while (isActive) withFrameNanos { now ->
            if (pacer.shouldRender(now, 30)) {
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceIn(0f, .1f)
                last = now; seconds += dt; eventAge += dt
                val lookBlend = if (dt == 0f) 1f else 1f - exp(-dt / 0.045f)
                displayLookX += (currentLookX.coerceIn(-1f, 1f) - displayLookX) * lookBlend
                displayLookY += (currentLookY.coerceIn(-1f, 1f) - displayLookY) * lookBlend
                pose = animator.sample(seconds, dt, currentMotion, eventAge, false, displayLookX, displayLookY)
            }
        }
    }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var frame by remember { mutableStateOf<Vertices?>(null) }
    val request by rememberUpdatedState(mesh?.let { PixelFrameRequest(it, pose, displayLookX, displayLookY) })
    LaunchedEffect(size, active) {
        if (active && size.width > 0 && size.height > 0) snapshotFlow { request }.conflate().collect { value ->
            if (value != null) frame = withContext(Dispatchers.Default) {
                val xy = pixelCharacterPositions(value.mesh, value.pose, size.width, size.height, value.lookX, value.lookY)
                Vertices(VertexMode.Triangles, xy, FloatArray(xy.size), value.mesh.colors, ShortArray(0))
            }
        }
    }
    BoxWithConstraints(modifier.onSizeChanged { size = it }, contentAlignment = Alignment.Center) {
        if (frame == null) {
            val density = LocalDensity.current
            val scale = with(density) { minOf(maxWidth.toPx() / 80, maxHeight.toPx() / 112).toInt().coerceAtLeast(1) }
            CharacterPreview(appearance, pixelsPerUnit = scale)
        } else {
            AnimatedAuraLayer(appearance.aura, animated = active && !reduced)
            val paint = remember { Paint().apply { color = Color.White; isAntiAlias = false } }
            val blink = if (active && !reduced) blinkClosure(seconds) else 0f
            Canvas(Modifier.fillMaxSize()) {
                if (active && !reduced) drawMotionAccents(currentMotion, seconds, pose)
                frame?.let { drawContext.canvas.drawVertices(it, BlendMode.Modulate, paint) }
                drawDirectionalGaze(appearance, pose, displayLookX, displayLookY)
                if (blink > 0.05f) drawEyeBlinkOverlay(appearance, pose, blink, displayLookX, displayLookY)
            }
        }
    }
}
