package com.example.tamo.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class WeaponDisplayProfile(
    val element: String,
    val elementColor: Color,
    val powerPct: Int,
    val speedPct: Int,
    val reachPct: Int,
    val controlPct: Int
)

internal fun weaponProfile(id: WeaponId): WeaponDisplayProfile = when (id) {
    WeaponId.Asin -> WeaponDisplayProfile("Sacred Crystal", Color(0xFF8BE2FF), 58, 86, 62, 65)
    WeaponId.Anting -> WeaponDisplayProfile("Golden Talisman", Color(0xFFFFCF4A), 62, 68, 80, 74)
    WeaponId.Bolo -> WeaponDisplayProfile("Tempered Steel", Color(0xFFE03C3C), 86, 72, 68, 82)
    WeaponId.Bawang -> WeaponDisplayProfile("Mystic Herb", Color(0xFFC06EFF), 48, 76, 86, 84)
    WeaponId.Kidlat -> WeaponDisplayProfile("Sky Tempest", Color(0xFF4FB3FF), 90, 62, 92, 58)
    WeaponId.Balisong -> WeaponDisplayProfile("Razor Wind", Color(0xFFCFDCE8), 72, 94, 84, 52)
    WeaponId.Tubig -> WeaponDisplayProfile("Spring Tide", Color(0xFF4AF2D8), 66, 60, 88, 80)
    WeaponId.AnitoSpirit -> WeaponDisplayProfile("Ancestral Soul", Color(0xFF6CF7DE), 74, 78, 96, 66)
    WeaponId.AncestralFlame -> WeaponDisplayProfile("Solar Hearth", Color(0xFFFF6E38), 88, 70, 76, 72)
    WeaponId.Sumpit -> WeaponDisplayProfile("Venom Reed", Color(0xFF34D399), 60, 88, 82, 92)
    WeaponId.Sibat -> WeaponDisplayProfile("War Pike", Color(0xFFFFA94D), 84, 74, 90, 78)
    WeaponId.Kampilan -> WeaponDisplayProfile("Heavy Cleave", Color(0xFFFFB94D), 96, 38, 92, 48)
    WeaponId.Pana -> WeaponDisplayProfile("Hawk Archer", Color(0xFF9AFF80), 92, 44, 100, 36)
    WeaponId.Latigo -> WeaponDisplayProfile("Storm Lash", Color(0xFFFF8A72), 48, 96, 92, 86)
    WeaponId.Kalasag -> WeaponDisplayProfile("Spirit Guard", Color(0xFF4FB3FF), 44, 58, 58, 100)
}

internal fun skillElementColor(skill: ActiveSkillId): Color = when (skill) {
    ActiveSkillId.AgimatShield -> Color(0xFF4FB3FF)
    ActiveSkillId.BakunawaWrath -> Color(0xFFD71920)
    ActiveSkillId.DiwataBlessing -> Color(0xFF34D399)
    ActiveSkillId.AnitoSurge -> Color(0xFF4AF2D8)
    ActiveSkillId.ApolakiDash -> Color(0xFFFF8833)
}

internal fun passiveElementColor(passive: PassiveId): Color = when (passive) {
    PassiveId.Lakas -> Color(0xFFE03C3C)
    PassiveId.Bilis -> Color(0xFF66CFFF)
    PassiveId.Buhay -> Color(0xFFFF5C77)
    PassiveId.Kamay -> Color(0xFFFFCF4A)
    PassiveId.Mata -> Color(0xFF5CF7DF)
    PassiveId.Kambal -> Color(0xFFFFCF4A)
    PassiveId.Batobalani -> Color(0xFFE03C3C)
    PassiveId.Kalasag -> Color(0xFF9CB0C4)
    PassiveId.Sigla -> Color(0xFFFFBE3B)
    PassiveId.Aral -> Color(0xFF66CFFF)
}

private fun DrawScope.drawPixelPattern16(
    rows: List<String>,
    palette: Map<Char, Color>,
    scaleFraction: Float = 0.84f
) {
    val w = size.width
    val h = size.height
    val s = w.coerceAtMost(h)
    val gridCount = 16
    val cell = (s * scaleFraction) / gridCount
    val originX = (w - cell * gridCount) * 0.5f
    val originY = (h - cell * gridCount) * 0.5f
    val pad = 0.35f // Prevent hairline gaps under non-integer density scaling
    for (ry in rows.indices) {
        val row = rows[ry]
        for (rx in row.indices) {
            val col = palette[row[rx]] ?: continue
            drawRect(
                color = col,
                topLeft = Offset(originX + rx * cell, originY + ry * cell),
                size = Size(cell + pad, cell + pad)
            )
        }
    }
}

private fun DrawScope.drawQuantizedRing(
    cx: Float,
    cy: Float,
    radius: Float,
    px: Float,
    color: Color,
    stepDeg: Int = 20,
    phaseOffset: Float = 0f
) {
    var deg = 0
    while (deg < 360) {
        val rad = deg * (PI.toFloat() / 180f) + phaseOffset
        val qx = ((cx + cos(rad) * radius) / px).roundToInt() * px
        val qy = ((cy + sin(rad) * radius) / px).roundToInt() * px
        drawRect(color, Offset(qx - px * 0.5f, qy - px * 0.5f), Size(px, px))
        deg += stepDeg
    }
}

@Composable
internal fun FolkloreWeaponGraphic(
    weapon: WeaponId,
    evolved: Boolean = false,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val profile = weaponProfile(weapon)
    val rows = remember(weapon) { WeaponPixelArt.uiPattern(weapon) }
    val pal = if (evolved) WeaponPixelArt.EVOLVED_PALETTE else WeaponPixelArt.PALETTE
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w.coerceAtMost(h)
        val px = (s / 18f).coerceAtLeast(1.5f)
        if (evolved) {
            // Pixel-stepped golden relic ring + inner subtle tint square
            val pad = s * 0.14f
            drawRect(
                color = Color(0xFFFFCF4A).copy(alpha = 0.14f),
                topLeft = Offset(pad, pad),
                size = Size(s - pad * 2f, s - pad * 2f)
            )
            drawQuantizedRing(w * 0.5f, h * 0.5f, s * 0.45f, px * 0.9f, Color(0xFFFFCF4A).copy(alpha = 0.78f), stepDeg = 18)
        } else {
            val pad = s * 0.20f
            drawRect(
                color = profile.elementColor.copy(alpha = 0.10f),
                topLeft = Offset(pad, pad),
                size = Size(s - pad * 2f, s - pad * 2f)
            )
        }

        drawPixelPattern16(rows, pal, scaleFraction = 0.82f)

        if (evolved) {
            val cell = (s * 0.82f) / 16f
            val originX = (w - cell * 16f) * 0.5f
            val originY = (h - cell * 16f) * 0.5f
            val spSize = cell * 1.1f
            val sx = originX + cell * 1.6f
            val sy = originY + cell * 1.6f
            drawRect(Color(0xFFFFF3A8), Offset(sx - spSize * 0.5f, sy - spSize * 1.4f), Size(spSize, spSize * 2.8f))
            drawRect(Color(0xFFFFF3A8), Offset(sx - spSize * 1.4f, sy - spSize * 0.5f), Size(spSize * 2.8f, spSize))
        }
    }
}

@Composable
internal fun FolkloreSkillGraphic(
    skill: ActiveSkillId,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val accent = skillElementColor(skill)
    val rows = remember(skill) { WeaponPixelArt.skillPattern(skill) }
    Canvas(modifier.size(size)) {
        val s = this.size.width.coerceAtMost(this.size.height)
        val pad = s * 0.18f
        drawRect(
            color = accent.copy(alpha = 0.12f),
            topLeft = Offset(pad, pad),
            size = Size(s - pad * 2f, s - pad * 2f)
        )
        drawPixelPattern16(rows, WeaponPixelArt.PALETTE, scaleFraction = 0.84f)
    }
}

@Composable
internal fun FolklorePassiveGraphic(
    passive: PassiveId,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val accent = passiveElementColor(passive)
    val rows = remember(passive) { WeaponPixelArt.passivePattern(passive) }
    Canvas(modifier.size(size)) {
        val s = this.size.width.coerceAtMost(this.size.height)
        val pad = s * 0.22f
        drawRect(
            color = accent.copy(alpha = 0.10f),
            topLeft = Offset(pad, pad),
            size = Size(s - pad * 2f, s - pad * 2f)
        )
        drawPixelPattern16(rows, WeaponPixelArt.PALETTE, scaleFraction = 0.84f)
    }
}

@Composable
internal fun FolkloreMiscGraphic(
    kind: Int,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val rows = remember(kind) { WeaponPixelArt.miscPattern(kind) }
    Canvas(modifier.size(size)) {
        drawPixelPattern16(rows, WeaponPixelArt.PALETTE, scaleFraction = 0.86f)
    }
}

/**
 * Crisp pixel-quantized weapon showcase animation used behind [FolkloreWeaponGraphic]
 * on the weapon loadout stage. Uses pixel blocks, stepped pixel arcs, and diamond glints
 * instead of smooth anti-aliased circles/ovals.
 */
@Composable
internal fun FolkloreWeaponShowcaseVfx(
    weapon: WeaponId,
    evolved: Boolean,
    phase: Float,
    modifier: Modifier = Modifier
) {
    val profile = weaponProfile(weapon)
    val accent = if (evolved) Color(0xFFFFCF4A) else profile.elementColor
    val secondary = if (evolved) Color(0xFFD71920) else profile.elementColor.copy(alpha = 0.72f)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val s = w.coerceAtMost(h)
        val cx = w * 0.5f
        val cy = h * 0.5f
        val cycle = (phase / (2f * PI.toFloat())).mod(1f)
        val px = (s * 0.046f).roundToInt().coerceAtLeast(2).toFloat()

        fun qRect(x: Float, y: Float, rw: Float, rh: Float, col: Color) {
            val qx = ((x / px).roundToInt() * px)
            val qy = ((y / px).roundToInt() * px)
            drawRect(col, Offset(qx, qy), Size(rw, rh))
        }

        fun qDot(x: Float, y: Float, mul: Float, col: Color) {
            val sz = px * mul
            qRect(x - sz * 0.5f, y - sz * 0.5f, sz, sz, col)
        }

        when (weapon) {
            WeaponId.Asin -> {
                for (k in 0 until 6) {
                    val ang = phase + k * (2f * PI.toFloat() / 6f)
                    val rr = s * (0.33f + 0.05f * sin(phase * 2f + k))
                    val sx = cx + cos(ang) * rr
                    val sy = cy + sin(ang) * rr
                    val col = if (k % 2 == 0) Color.White else accent
                    qDot(sx, sy, if (k % 2 == 0) 1.2f else 0.95f, col.copy(alpha = 0.9f))
                    if (k % 2 == 0) qDot(sx, sy - px, 0.55f, accent.copy(alpha = 0.65f))
                }
                drawQuantizedRing(cx, cy, s * 0.40f, px * 0.75f, accent.copy(alpha = 0.24f), stepDeg = 30, phaseOffset = -phase * 0.4f)
            }
            WeaponId.Anting -> {
                for (i in 0 until 6) {
                    val a = phase * 1.4f + i * (PI.toFloat() / 3f)
                    val rx = cx + cos(a) * s * 0.37f
                    val ry = cy + sin(a) * s * 0.37f
                    val c = if (i % 2 == 0) Color(0xFFFFCF4A) else Color(0xFFD71920)
                    qDot(rx, ry, 1.3f, c)
                    qDot(rx, ry, 0.6f, Color.White)
                }
                drawQuantizedRing(cx, cy, s * 0.37f, px * 0.7f, accent.copy(alpha = 0.34f), stepDeg = 20, phaseOffset = phase * 0.6f)
            }
            WeaponId.Bolo -> {
                val swing = (cycle * 1.35f).coerceIn(0f, 1f)
                val alpha = (1f - swing).coerceIn(0f, 1f)
                val arcDeg = -140f + swing * 240f
                val r = s * 0.39f
                for (step in -5..5) {
                    val a = (arcDeg + step * 11f) * (PI.toFloat() / 180f)
                    val sx = cx + cos(a) * r
                    val sy = cy + sin(a) * r
                    qDot(sx, sy, 1.35f, accent.copy(alpha = 0.85f * alpha))
                    if (step in -3..3) {
                        qDot(cx + cos(a) * r * 0.90f, cy + sin(a) * r * 0.90f, 0.85f, Color.White.copy(alpha = 0.92f * alpha))
                    }
                }
            }
            WeaponId.Bawang -> {
                for (wave in 0..1) {
                    val u = (cycle + wave * 0.5f) % 1f
                    val rr = s * (0.21f + u * 0.25f)
                    val al = (1f - u).coerceIn(0f, 1f) * 0.75f
                    drawQuantizedRing(cx, cy, rr, px * 0.8f, accent.copy(alpha = al), stepDeg = 24, phaseOffset = phase * 0.5f)
                }
                for (dot in 0 until 6) {
                    val a = -phase + dot * (PI.toFloat() / 3f)
                    qDot(cx + cos(a) * s * 0.37f, cy + sin(a) * s * 0.37f, 1.0f, secondary)
                }
            }
            WeaponId.Kidlat -> {
                val snap = ((phase * 3f).toInt() and 3)
                val jitter = if (snap % 2 == 0) 1f else -1f
                val pts = listOf(
                    Offset(cx + s * 0.14f, cy - s * 0.42f),
                    Offset(cx - s * 0.08f * jitter, cy - s * 0.14f),
                    Offset(cx + s * 0.12f * jitter, cy + s * 0.08f),
                    Offset(cx - s * 0.14f, cy + s * 0.40f)
                )
                for (i in 0 until pts.lastIndex) {
                    val a = pts[i]; val b = pts[i + 1]
                    for (st in 0..6) {
                        val f = st / 6f
                        val bx = a.x + (b.x - a.x) * f
                        val by = a.y + (b.y - a.y) * f
                        qDot(bx, by, 1.3f, Color(0xFF4FB3FF).copy(alpha = 0.72f))
                        qDot(bx, by, 0.7f, Color.White)
                    }
                }
                drawQuantizedRing(pts.last().x, pts.last().y, s * (0.12f + cycle * 0.18f), px * 0.75f, accent.copy(alpha = 0.55f), stepDeg = 45)
            }
            WeaponId.Balisong -> {
                val r = s * 0.38f
                val baseDeg = phase * (180f / PI.toFloat()) * 2.2f
                for (blade in 0..1) {
                    for (st in 0..5) {
                        val a = (baseDeg + blade * 180f + st * 14f) * (PI.toFloat() / 180f)
                        qDot(cx + cos(a) * r, cy + sin(a) * r, 1.15f - st * 0.1f, accent.copy(alpha = 0.85f - st * 0.1f))
                    }
                }
            }
            WeaponId.Tubig -> {
                for (b in 0 until 6) {
                    val u = (cycle + b * 0.17f) % 1f
                    val bx = cx + sin(u * 5f + b * 1.3f) * s * 0.27f
                    val by = cy + s * (0.36f - u * 0.72f)
                    val al = (1f - u) * 0.90f
                    qDot(bx, by, 1.0f, if (b % 2 == 0) Color.White.copy(alpha = al) else accent.copy(alpha = al))
                }
                for (dx in -4..4) {
                    qDot(cx + dx * px * 1.6f, cy + s * 0.32f, 0.85f, accent.copy(alpha = 0.42f))
                }
            }
            WeaponId.AnitoSpirit -> {
                for (wisp in 0 until 4) {
                    val t = phase + wisp * 1.57f
                    val wx = cx + cos(t) * s * 0.36f
                    val wy = cy + sin(t * 2f) * s * 0.22f
                    qDot(wx, wy, 1.45f, accent.copy(alpha = 0.42f))
                    qDot(wx, wy, 0.75f, Color.White.copy(alpha = 0.95f))
                }
            }
            WeaponId.AncestralFlame -> {
                for (eIdx in 0 until 7) {
                    val u = (cycle + eIdx * 0.14f) % 1f
                    val ex = cx + sin(u * 7f + eIdx * 1.9f) * s * 0.28f
                    val ey = cy + s * (0.34f - u * 0.76f)
                    val col = when {
                        u < 0.35f -> Color(0xFFFFF3A8)
                        u < 0.7f -> Color(0xFFFF8833)
                        else -> Color(0xFFD71920)
                    }.copy(alpha = (1f - u) * 0.92f)
                    qDot(ex, ey, (1.3f - u * 0.65f).coerceAtLeast(0.55f), col)
                }
            }
            WeaponId.Sumpit -> {
                for (m in 0 until 4) {
                    val u = (cycle + m * 0.25f) % 1f
                    val sx = cx - s * 0.18f + u * s * 0.58f
                    val sy = cy + s * 0.18f - u * s * 0.58f
                    val al = (1f - u) * 0.92f
                    qDot(sx, sy, 0.95f, Color(0xFF9AFF80).copy(alpha = al))
                    qDot(sx - px, sy + px, 0.75f, accent.copy(alpha = al * 0.75f))
                    qDot(sx - px * 2f, sy + px * 2f, 0.55f, accent.copy(alpha = al * 0.45f))
                }
            }
            WeaponId.Sibat -> {
                val u = cycle
                val al = if (u < 0.78f) (1f - u / 0.78f) else 0f
                val p1x = cx - s * 0.32f; val p1y = cy + s * 0.32f
                val p2x = p1x + u * s * 0.76f; val p2y = p1y - u * s * 0.76f
                for (st in 0..5) {
                    val f = st / 5f
                    val bx = p1x + (p2x - p1x) * f
                    val by = p1y + (p2y - p1y) * f
                    qDot(bx, by, 1.15f, accent.copy(alpha = 0.78f * al))
                    if (st >= 3) qDot(bx, by, 0.65f, Color.White.copy(alpha = 0.95f * al))
                }
                drawQuantizedRing(p2x, p2y, s * (0.08f + u * 0.16f), px * 0.75f, secondary.copy(alpha = 0.65f * al), stepDeg = 45)
            }
            WeaponId.Kampilan -> {
                val swing = (cycle * 1.1f).coerceIn(0f, 1f)
                val alpha = (1f - swing).coerceIn(0f, 1f)
                val arcDeg = -155f + swing * 260f
                for (step in -7..7) {
                    val a = (arcDeg + step * 8f) * (PI.toFloat() / 180f)
                    val rr = s * (0.30f + (7 - kotlin.math.abs(step)) * 0.012f)
                    qDot(cx + cos(a) * rr, cy + sin(a) * rr, 1.55f, accent.copy(alpha = 0.84f * alpha))
                    if (step % 2 == 0) qDot(cx + cos(a) * rr * 0.88f, cy + sin(a) * rr * 0.88f, 0.72f, Color.White.copy(alpha = alpha))
                }
            }
            WeaponId.Pana -> {
                val flight = cycle
                for (feather in 0..2) {
                    val u = (flight + feather * 0.18f) % 1f
                    val x = cx - s * 0.28f + u * s * 0.56f
                    val y = cy + s * 0.20f - u * s * 0.55f
                    qDot(x, y, 1.2f, Color(0xFF9AFF80).copy(alpha = (1f - u) * 0.9f))
                    qDot(x - px, y + px, 0.72f, accent.copy(alpha = (1f - u) * 0.75f))
                }
                drawQuantizedRing(cx + s * 0.30f, cy - s * 0.30f, s * (0.08f + flight * 0.12f), px * 0.7f, accent.copy(alpha = 0.45f * (1f - flight)), stepDeg = 45)
            }
            WeaponId.Latigo -> {
                val lash = cycle
                val arc = -205f + lash * 300f
                val alpha = 1f - lash
                for (step in 0..12) {
                    val a = (arc + step * 8f) * (PI.toFloat() / 180f)
                    val rr = s * (0.16f + step * 0.025f)
                    qDot(cx + cos(a) * rr, cy + sin(a) * rr, 1.25f, accent.copy(alpha = alpha * (1f - step * 0.035f)))
                }
            }
            WeaponId.Kalasag -> {
                val pulse = 1f - cycle
                drawQuantizedRing(cx, cy, s * (0.22f + cycle * 0.20f), px, accent.copy(alpha = pulse * 0.55f), stepDeg = 22, phaseOffset = phase * 0.3f)
                for (i in 0..5) {
                    val a = phase + i * (PI.toFloat() / 3f)
                    qDot(cx + cos(a) * s * 0.31f, cy + sin(a) * s * 0.31f, 1.1f, Color.White.copy(alpha = pulse * 0.8f))
                }
            }
        }
    }
}
