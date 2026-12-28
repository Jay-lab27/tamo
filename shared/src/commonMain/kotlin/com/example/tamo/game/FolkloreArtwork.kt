package com.example.tamo.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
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
}

internal fun skillElementColor(skill: ActiveSkillId): Color = when (skill) {
    ActiveSkillId.AgimatShield -> Color(0xFF4FB3FF)
    ActiveSkillId.BakunawaWrath -> Color(0xFFD71920)
    ActiveSkillId.DiwataBlessing -> Color(0xFF34D399)
    ActiveSkillId.AnitoSurge -> Color(0xFF4AF2D8)
    ActiveSkillId.ApolakiDash -> Color(0xFFFF8833)
}

@Composable
internal fun FolkloreWeaponGraphic(
    weapon: WeaponId,
    evolved: Boolean = false,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val profile = weaponProfile(weapon)
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w.coerceAtMost(h)
        if (evolved) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFCF4A).copy(alpha = 0.42f), profile.elementColor.copy(alpha = 0.16f), Color.Transparent)
                ),
                radius = s * 0.52f
            )
            drawCircle(
                color = Color(0xFFFFCF4A).copy(alpha = 0.85f),
                radius = s * 0.47f,
                style = Stroke(width = s * 0.035f)
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(profile.elementColor.copy(alpha = 0.22f), Color.Transparent)
                ),
                radius = s * 0.48f
            )
        }
        drawWeaponArt(weapon, s, evolved)
    }
}

@Composable
internal fun FolkloreSkillGraphic(
    skill: ActiveSkillId,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val accent = skillElementColor(skill)
    Canvas(modifier.size(size)) {
        val s = this.size.width.coerceAtMost(this.size.height)
        drawCircle(
            brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.26f), Color.Transparent)),
            radius = s * 0.50f
        )
        drawSkillArt(skill, s)
    }
}

@Composable
internal fun FolklorePassiveGraphic(
    passive: PassiveId,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.size(size)) {
        val s = this.size.width.coerceAtMost(this.size.height)
        drawPassiveArt(passive, s)
    }
}

@Composable
internal fun FolkloreMiscGraphic(
    kind: Int,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.size(size)) {
        val s = this.size.width.coerceAtMost(this.size.height)
        when (kind) {
            4 -> { // Suman leaf-wrapped rice cake heal
                val p = Path().apply {
                    moveTo(s * 0.14f, s * 0.58f)
                    quadraticTo(s * 0.30f, s * 0.22f, s * 0.82f, s * 0.36f)
                    quadraticTo(s * 0.72f, s * 0.78f, s * 0.14f, s * 0.58f)
                    close()
                }
                drawPath(p, Color(0xFF34A853))
                drawPath(p, Color(0xFF0A140C), style = Stroke(s * 0.05f, join = StrokeJoin.Round))
                drawLine(Color(0xFFE8DCA8), Offset(s * 0.36f, s * 0.36f), Offset(s * 0.44f, s * 0.62f), s * 0.06f, StrokeCap.Round)
                drawLine(Color(0xFFE8DCA8), Offset(s * 0.56f, s * 0.38f), Offset(s * 0.62f, s * 0.63f), s * 0.06f, StrokeCap.Round)
            }
            5 -> { // Ancient gold barilla coin stack
                for (row in 0..1) {
                    val cy = if (row == 0) s * 0.58f else s * 0.42f
                    drawOval(Color(0xFFB87814), Offset(s * 0.20f, cy - s * 0.14f), Size(s * 0.60f, s * 0.34f))
                    drawOval(Color(0xFFFFCF4A), Offset(s * 0.20f, cy - s * 0.20f), Size(s * 0.60f, s * 0.32f))
                    drawOval(Color(0xFFFFF3A8), Offset(s * 0.30f, cy - s * 0.13f), Size(s * 0.38f, s * 0.18f), style = Stroke(s * 0.03f))
                }
            }
            else -> { // Radiant 4-point evolution emblem
                val star = Path().apply {
                    moveTo(s * 0.50f, s * 0.08f)
                    lineTo(s * 0.60f, s * 0.40f)
                    lineTo(s * 0.92f, s * 0.50f)
                    lineTo(s * 0.60f, s * 0.60f)
                    lineTo(s * 0.50f, s * 0.92f)
                    lineTo(s * 0.40f, s * 0.60f)
                    lineTo(s * 0.08f, s * 0.50f)
                    lineTo(s * 0.40f, s * 0.40f)
                    close()
                }
                drawPath(star, Color(0xFFFFCF4A))
                drawCircle(Color.White, s * 0.11f, Offset(s * 0.50f, s * 0.50f))
            }
        }
    }
}

private fun DrawScope.drawWeaponArt(weapon: WeaponId, s: Float, evolved: Boolean) {
    val ink = Color(0xFF0B0E14)
    val strokeW = (s * 0.045f).coerceAtLeast(1.2f)
    when (weapon) {
        WeaponId.Asin -> {
            // Faceted crystal cluster over carved dark-stone purifier dish
            val main = Path().apply {
                moveTo(s * 0.50f, s * 0.14f)
                lineTo(s * 0.67f, s * 0.42f)
                lineTo(s * 0.60f, s * 0.72f)
                lineTo(s * 0.40f, s * 0.72f)
                lineTo(s * 0.33f, s * 0.42f)
                close()
            }
            val left = Path().apply {
                moveTo(s * 0.31f, s * 0.30f)
                lineTo(s * 0.42f, s * 0.48f)
                lineTo(s * 0.38f, s * 0.72f)
                lineTo(s * 0.22f, s * 0.58f)
                close()
            }
            val right = Path().apply {
                moveTo(s * 0.72f, s * 0.32f)
                lineTo(s * 0.79f, s * 0.58f)
                lineTo(s * 0.62f, s * 0.72f)
                lineTo(s * 0.59f, s * 0.48f)
                close()
            }
            drawPath(left, Color(0xFF79C6F2))
            drawPath(left, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawPath(right, if (evolved) Color(0xFFFFE58F) else Color(0xFF4FB3FF))
            drawPath(right, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawPath(main, Color.White)
            drawPath(Path().apply {
                moveTo(s * 0.50f, s * 0.14f)
                lineTo(s * 0.67f, s * 0.42f)
                lineTo(s * 0.50f, s * 0.72f)
                close()
            }, Color(0xFFBBEFFF))
            drawPath(main, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            // Salt dish base
            val dish = Path().apply {
                moveTo(s * 0.18f, s * 0.69f)
                lineTo(s * 0.82f, s * 0.69f)
                lineTo(s * 0.72f, s * 0.84f)
                lineTo(s * 0.28f, s * 0.84f)
                close()
            }
            drawPath(dish, Color(0xFF283444))
            drawPath(dish, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawLine(Color.White, Offset(s * 0.22f, s * 0.26f), Offset(s * 0.22f, s * 0.18f), strokeW * 0.7f, StrokeCap.Round)
            drawLine(Color.White, Offset(s * 0.18f, s * 0.22f), Offset(s * 0.26f, s * 0.22f), strokeW * 0.7f, StrokeCap.Round)
        }

        WeaponId.Anting -> {
            // Sacred crimson cord loop + engraved pyramidal gold Agimat medallion + ruby eye
            drawCircle(Color(0xFFD71920), radius = s * 0.11f, center = Offset(s * 0.50f, s * 0.18f), style = Stroke(strokeW * 1.1f))
            val triOuter = Path().apply {
                moveTo(s * 0.50f, s * 0.22f)
                lineTo(s * 0.84f, s * 0.80f)
                lineTo(s * 0.16f, s * 0.80f)
                close()
            }
            val triInner = Path().apply {
                moveTo(s * 0.50f, s * 0.36f)
                lineTo(s * 0.71f, s * 0.72f)
                lineTo(s * 0.29f, s * 0.72f)
                close()
            }
            drawPath(triOuter, Brush.linearGradient(listOf(Color(0xFFFFF1A8), Color(0xFFFFC13B), Color(0xFFB87410))))
            drawPath(triOuter, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawPath(triInner, Color(0xFF5A3706))
            drawCircle(if (evolved) Color(0xFF4AF2D8) else Color(0xFFD71920), s * 0.105f, Offset(s * 0.50f, s * 0.58f))
            drawCircle(Color.White, s * 0.035f, Offset(s * 0.47f, s * 0.55f))
            // Sunburst rays around triangle vertices
            for (angDeg in listOf(-90f, 30f, 150f, -30f, 90f, -150f)) {
                val r = angDeg * PI.toFloat() / 180f
                drawLine(
                    Color(0xFFFFE082),
                    Offset(s * 0.50f + cos(r) * s * 0.15f, s * 0.58f + sin(r) * s * 0.15f),
                    Offset(s * 0.50f + cos(r) * s * 0.21f, s * 0.58f + sin(r) * s * 0.21f),
                    strokeW * 0.55f,
                    StrokeCap.Round
                )
            }
        }

        WeaponId.Bolo -> {
            // Traditional curved Filipino Itak blade: broad clipped belly bevel + fuller + brass guard + kamagong grip
            val blade = Path().apply {
                moveTo(s * 0.34f, s * 0.62f)
                lineTo(s * 0.68f, s * 0.14f)
                lineTo(s * 0.85f, s * 0.16f) // clipped broad belly tip
                quadraticTo(s * 0.72f, s * 0.50f, s * 0.44f, s * 0.70f)
                close()
            }
            val bevel = Path().apply {
                moveTo(s * 0.74f, s * 0.17f)
                lineTo(s * 0.85f, s * 0.16f)
                quadraticTo(s * 0.72f, s * 0.50f, s * 0.44f, s * 0.70f)
                lineTo(s * 0.40f, s * 0.65f)
                close()
            }
            drawPath(blade, Color(0xFFAEC0D4))
            drawPath(bevel, if (evolved) Color(0xFFFF7A7A) else Color(0xFFF3F8FF))
            drawPath(blade, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            // Blade fuller line
            drawLine(Color(0xFF56687A), Offset(s * 0.42f, s * 0.59f), Offset(s * 0.69f, s * 0.24f), strokeW * 0.6f, StrokeCap.Round)
            // Brass bolster & hardwood grip
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.30f, s * 0.58f), Offset(s * 0.46f, s * 0.73f), strokeW * 1.9f, StrokeCap.Round)
            drawLine(Color(0xFF6B3D22), Offset(s * 0.36f, s * 0.66f), Offset(s * 0.19f, s * 0.84f), strokeW * 2.2f, StrokeCap.Round)
            drawLine(ink, Offset(s * 0.36f, s * 0.66f), Offset(s * 0.19f, s * 0.84f), strokeW * 0.65f, StrokeCap.Round)
        }

        WeaponId.Bawang -> {
            // Luminous garlic ward circle + layered violet-cream sculpted bulb cloves + stem
            drawCircle(
                color = (if (evolved) Color(0xFF34D399) else Color(0xFFC06EFF)).copy(alpha = 0.55f),
                radius = s * 0.40f,
                style = Stroke(strokeW * 0.7f)
            )
            val centerClove = Path().apply {
                moveTo(s * 0.50f, s * 0.17f)
                lineTo(s * 0.56f, s * 0.34f)
                quadraticTo(s * 0.67f, s * 0.60f, s * 0.50f, s * 0.78f)
                quadraticTo(s * 0.33f, s * 0.60f, s * 0.44f, s * 0.34f)
                close()
            }
            val leftClove = Path().apply {
                moveTo(s * 0.44f, s * 0.34f)
                quadraticTo(s * 0.21f, s * 0.44f, s * 0.26f, s * 0.70f)
                quadraticTo(s * 0.36f, s * 0.80f, s * 0.50f, s * 0.78f)
                close()
            }
            val rightClove = Path().apply {
                moveTo(s * 0.56f, s * 0.34f)
                quadraticTo(s * 0.79f, s * 0.44f, s * 0.74f, s * 0.70f)
                quadraticTo(s * 0.64f, s * 0.80f, s * 0.50f, s * 0.78f)
                close()
            }
            drawPath(leftClove, Color(0xFFCBA6EB))
            drawPath(leftClove, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawPath(rightClove, Color(0xFFB384DD))
            drawPath(rightClove, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawPath(centerClove, Color(0xFFFBF5FF))
            drawPath(centerClove, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawLine(Color(0xFF7D529E), Offset(s * 0.50f, s * 0.16f), Offset(s * 0.53f, s * 0.27f), strokeW, StrokeCap.Round)
        }

        WeaponId.Kidlat -> {
            // Jagged twin-layered sky thunderbolt with crisp azure outer crackle and white-hot core
            val bolt = Path().apply {
                moveTo(s * 0.58f, s * 0.11f)
                lineTo(s * 0.27f, s * 0.52f)
                lineTo(s * 0.49f, s * 0.52f)
                lineTo(s * 0.37f, s * 0.89f)
                lineTo(s * 0.74f, s * 0.44f)
                lineTo(s * 0.52f, s * 0.44f)
                close()
            }
            drawPath(bolt, Brush.linearGradient(listOf(Color(0xFFFFF6B8), Color(0xFFFFCF4A), if (evolved) Color(0xFF4FB3FF) else Color(0xFFFF8833))))
            drawPath(bolt, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawLine(Color.White, Offset(s * 0.54f, s * 0.22f), Offset(s * 0.38f, s * 0.47f), strokeW * 0.65f, StrokeCap.Round)
            drawLine(Color(0xFF69D7FF), Offset(s * 0.20f, s * 0.36f), Offset(s * 0.28f, s * 0.40f), strokeW * 0.7f, StrokeCap.Round)
            drawLine(Color(0xFF69D7FF), Offset(s * 0.73f, s * 0.60f), Offset(s * 0.81f, s * 0.65f), strokeW * 0.7f, StrokeCap.Round)
        }

        WeaponId.Balisong -> {
            // Batangas butterfly knife opened symmetrically: sleek stiletto clip-blade + V twin slotted handles
            val blade = Path().apply {
                moveTo(s * 0.50f, s * 0.11f)
                lineTo(s * 0.59f, s * 0.47f)
                lineTo(s * 0.41f, s * 0.47f)
                close()
            }
            drawPath(blade, Color(0xFFCFDDE9))
            drawPath(Path().apply {
                moveTo(s * 0.50f, s * 0.11f)
                lineTo(s * 0.59f, s * 0.47f)
                lineTo(s * 0.50f, s * 0.47f)
                close()
            }, Color.White)
            drawPath(blade, ink, style = Stroke(strokeW * 0.9f, join = StrokeJoin.Round))
            rotate(-22f, Offset(s * 0.44f, s * 0.49f)) {
                drawRoundRect(
                    color = if (evolved) Color(0xFFFFCF4A) else Color(0xFF475769),
                    topLeft = Offset(s * 0.37f, s * 0.48f),
                    size = Size(s * 0.11f, s * 0.38f),
                    cornerRadius = CornerRadius(s * 0.04f)
                )
                drawCircle(Color(0xFFFFCF4A), s * 0.025f, Offset(s * 0.425f, s * 0.57f))
                drawCircle(Color(0xFFFFCF4A), s * 0.025f, Offset(s * 0.425f, s * 0.69f))
            }
            rotate(22f, Offset(s * 0.56f, s * 0.49f)) {
                drawRoundRect(
                    color = if (evolved) Color(0xFFFFCF4A) else Color(0xFF2D3947),
                    topLeft = Offset(s * 0.52f, s * 0.48f),
                    size = Size(s * 0.11f, s * 0.38f),
                    cornerRadius = CornerRadius(s * 0.04f)
                )
                drawCircle(Color(0xFFFFCF4A), s * 0.025f, Offset(s * 0.575f, s * 0.57f))
                drawCircle(Color(0xFFFFCF4A), s * 0.025f, Offset(s * 0.575f, s * 0.69f))
            }
        }

        WeaponId.Tubig -> {
            // Faceted crystal phial filled with luminous aqua water & holy drop glint
            val flask = Path().apply {
                moveTo(s * 0.42f, s * 0.23f)
                lineTo(s * 0.58f, s * 0.23f)
                lineTo(s * 0.58f, s * 0.34f)
                cubicTo(s * 0.78f, s * 0.44f, s * 0.78f, s * 0.78f, s * 0.50f, s * 0.84f)
                cubicTo(s * 0.22f, s * 0.78f, s * 0.22f, s * 0.44f, s * 0.42f, s * 0.34f)
                close()
            }
            drawPath(flask, Color(0xFF103442))
            val liquid = Path().apply {
                moveTo(s * 0.30f, s * 0.56f)
                quadraticTo(s * 0.50f, s * 0.49f, s * 0.70f, s * 0.56f)
                cubicTo(s * 0.71f, s * 0.75f, s * 0.56f, s * 0.82f, s * 0.50f, s * 0.82f)
                cubicTo(s * 0.44f, s * 0.82f, s * 0.29f, s * 0.75f, s * 0.30f, s * 0.56f)
                close()
            }
            drawPath(liquid, Brush.verticalGradient(listOf(if (evolved) Color(0xFFFFE58F) else Color(0xFF69F0DC), Color(0xFF179C8C))))
            drawPath(flask, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawRoundRect(Color(0xFF9C6635), Offset(s * 0.43f, s * 0.14f), Size(s * 0.14f, s * 0.10f), CornerRadius(s * 0.03f))
            // Highlight sheen & cross sparkle
            drawLine(Color.White.copy(alpha = 0.85f), Offset(s * 0.36f, s * 0.47f), Offset(s * 0.33f, s * 0.62f), strokeW * 0.7f, StrokeCap.Round)
            drawCircle(Color.White, s * 0.04f, Offset(s * 0.56f, s * 0.65f))
        }

        WeaponId.AnitoSpirit -> {
            // Sculpted luminous Anito spirit mask-wisp with glowing golden eyes & drifting spectral tail
            val wisp = Path().apply {
                moveTo(s * 0.50f, s * 0.15f)
                cubicTo(s * 0.78f, s * 0.16f, s * 0.82f, s * 0.48f, s * 0.65f, s * 0.64f)
                lineTo(s * 0.70f, s * 0.86f)
                lineTo(s * 0.54f, s * 0.75f)
                lineTo(s * 0.50f, s * 0.89f)
                lineTo(s * 0.43f, s * 0.74f)
                lineTo(s * 0.30f, s * 0.84f)
                lineTo(s * 0.35f, s * 0.64f)
                cubicTo(s * 0.18f, s * 0.48f, s * 0.22f, s * 0.16f, s * 0.50f, s * 0.15f)
                close()
            }
            drawPath(wisp, Brush.verticalGradient(listOf(Color(0xFFC8FFF4), Color(0xFF4AF2D8), if (evolved) Color(0xFFFFCF4A) else Color(0xFF157D78))))
            drawPath(wisp, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            // Carved spiritual headdress brow line & glowing eyes
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.35f, s * 0.30f), Offset(s * 0.65f, s * 0.30f), strokeW * 0.8f, StrokeCap.Round)
            drawOval(ink, Offset(s * 0.34f, s * 0.40f), Size(s * 0.11f, s * 0.12f))
            drawOval(ink, Offset(s * 0.55f, s * 0.40f), Size(s * 0.11f, s * 0.12f))
            drawCircle(Color.White, s * 0.03f, Offset(s * 0.39f, s * 0.45f))
            drawCircle(Color.White, s * 0.03f, Offset(s * 0.60f, s * 0.45f))
        }

        WeaponId.AncestralFlame -> {
            // Layered solar hearthfire tongue inside an ancient clay/brass dapogan brazier
            val outerFlame = Path().apply {
                moveTo(s * 0.52f, s * 0.12f)
                cubicTo(s * 0.72f, s * 0.30f, s * 0.78f, s * 0.54f, s * 0.65f, s * 0.72f)
                lineTo(s * 0.35f, s * 0.72f)
                cubicTo(s * 0.22f, s * 0.55f, s * 0.29f, s * 0.34f, s * 0.42f, s * 0.24f)
                quadraticTo(s * 0.43f, s * 0.36f, s * 0.50f, s * 0.32f)
                close()
            }
            val innerFlame = Path().apply {
                moveTo(s * 0.50f, s * 0.28f)
                cubicTo(s * 0.63f, s * 0.44f, s * 0.63f, s * 0.62f, s * 0.52f, s * 0.71f)
                lineTo(s * 0.45f, s * 0.71f)
                cubicTo(s * 0.37f, s * 0.58f, s * 0.40f, s * 0.42f, s * 0.50f, s * 0.28f)
                close()
            }
            drawPath(outerFlame, Brush.verticalGradient(listOf(if (evolved) Color(0xFFFFD84D) else Color(0xFFFF8C2B), Color(0xFFD71920))))
            drawPath(outerFlame, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawPath(innerFlame, Color(0xFFFFF1A8))
            // Ancient brazier ring
            val brazier = Path().apply {
                moveTo(s * 0.23f, s * 0.70f)
                lineTo(s * 0.77f, s * 0.70f)
                lineTo(s * 0.69f, s * 0.85f)
                lineTo(s * 0.31f, s * 0.85f)
                close()
            }
            drawPath(brazier, Color(0xFF8C4622))
            drawPath(brazier, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.25f, s * 0.71f), Offset(s * 0.75f, s * 0.71f), strokeW * 0.8f, StrokeCap.Round)
            drawCircle(Color(0xFFFFCF4A), s * 0.032f, Offset(s * 0.25f, s * 0.29f))
            drawCircle(Color(0xFFFF6E38), s * 0.028f, Offset(s * 0.76f, s * 0.24f))
        }

        WeaponId.Sumpit -> {
            // Segmented diagonal Kawayan bamboo blowpipe + rattan rings + emerald venom dart
            drawLine(Color(0xFF439448), Offset(s * 0.16f, s * 0.84f), Offset(s * 0.70f, s * 0.30f), strokeW * 2.6f, StrokeCap.Round)
            drawLine(Color(0xFF8DE07A), Offset(s * 0.16f, s * 0.82f), Offset(s * 0.69f, s * 0.29f), strokeW * 0.85f, StrokeCap.Round)
            // Bamboo node collar & rattan binding
            for (f in listOf(0.32f, 0.56f, 0.78f)) {
                val nx = s * (0.16f + 0.54f * f)
                val ny = s * (0.84f - 0.54f * f)
                drawLine(Color(0xFF6B4226), Offset(nx - s * 0.05f, ny - s * 0.05f), Offset(nx + s * 0.05f, ny + s * 0.05f), strokeW * 1.1f, StrokeCap.Round)
            }
            // Launched toxic blow-dart at upper right
            drawLine(Color(0xFFE8F6FF), Offset(s * 0.73f, s * 0.27f), Offset(s * 0.86f, s * 0.14f), strokeW * 0.9f, StrokeCap.Round)
            drawCircle(if (evolved) Color(0xFFC06EFF) else Color(0xFF34D399), s * 0.05f, Offset(s * 0.86f, s * 0.14f))
        }

        WeaponId.Sibat -> {
            // Barbed leaf war-spearhead, crimson tassel collar & hardwood pike shaft
            drawLine(Color(0xFF6B4226), Offset(s * 0.16f, s * 0.84f), Offset(s * 0.59f, s * 0.41f), strokeW * 1.7f, StrokeCap.Round)
            // Crimson collar & warrior tassel
            drawLine(Color(0xFFD71920), Offset(s * 0.50f, s * 0.40f), Offset(s * 0.60f, s * 0.50f), strokeW * 1.4f, StrokeCap.Round)
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.53f, s * 0.46f), Offset(s * 0.61f, s * 0.62f), strokeW * 0.8f, StrokeCap.Round)
            val head = Path().apply {
                moveTo(s * 0.88f, s * 0.12f)
                lineTo(s * 0.74f, s * 0.43f)
                lineTo(s * 0.63f, s * 0.40f)
                lineTo(s * 0.57f, s * 0.37f)
                lineTo(s * 0.57f, s * 0.26f)
                close()
            }
            drawPath(head, Color(0xFFDCE7F2))
            drawPath(Path().apply {
                moveTo(s * 0.88f, s * 0.12f)
                lineTo(s * 0.63f, s * 0.40f)
                lineTo(s * 0.57f, s * 0.26f)
                close()
            }, Color(0xFF93A6B8))
            drawPath(head, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            if (evolved) {
                drawLine(Color(0xFFFFCF4A), Offset(s * 0.62f, s * 0.38f), Offset(s * 0.84f, s * 0.16f), strokeW * 0.65f, StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawSkillArt(skill: ActiveSkillId, s: Float) {
    val ink = Color(0xFF0A0D12)
    val strokeW = (s * 0.045f).coerceAtLeast(1.2f)
    when (skill) {
        ActiveSkillId.AgimatShield -> {
            val shield = Path().apply {
                moveTo(s * 0.50f, s * 0.12f)
                lineTo(s * 0.82f, s * 0.25f)
                lineTo(s * 0.78f, s * 0.59f)
                quadraticTo(s * 0.68f, s * 0.82f, s * 0.50f, s * 0.89f)
                quadraticTo(s * 0.32f, s * 0.82f, s * 0.22f, s * 0.59f)
                lineTo(s * 0.18f, s * 0.25f)
                close()
            }
            drawPath(shield, Brush.verticalGradient(listOf(Color(0xFF69D7FF), Color(0xFF1D629C))))
            drawPath(shield, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            val innerSigil = Path().apply {
                moveTo(s * 0.50f, s * 0.30f)
                lineTo(s * 0.66f, s * 0.60f)
                lineTo(s * 0.34f, s * 0.60f)
                close()
            }
            drawPath(innerSigil, Color(0xFFFFCF4A), style = Stroke(strokeW * 0.9f, join = StrokeJoin.Round))
            drawCircle(Color.White, s * 0.055f, Offset(s * 0.50f, s * 0.49f))
        }

        ActiveSkillId.BakunawaWrath -> {
            // Devoured crimson crescent moon encircled by coiled horned serpent jaws
            drawCircle(Color(0xFFD71920), s * 0.27f, Offset(s * 0.50f, s * 0.50f))
            drawCircle(Color(0xFF121016), s * 0.18f, Offset(s * 0.59f, s * 0.43f))
            drawArc(
                color = Color(0xFFFFCF4A),
                startAngle = 35f,
                sweepAngle = 265f,
                useCenter = false,
                topLeft = Offset(s * 0.15f, s * 0.15f),
                size = Size(s * 0.70f, s * 0.70f),
                style = Stroke(strokeW * 1.6f, cap = StrokeCap.Round)
            )
            // Fanged dragon sparks
            drawLine(Color.White, Offset(s * 0.73f, s * 0.62f), Offset(s * 0.84f, s * 0.72f), strokeW * 0.9f, StrokeCap.Round)
            drawLine(Color.White, Offset(s * 0.67f, s * 0.71f), Offset(s * 0.75f, s * 0.82f), strokeW * 0.9f, StrokeCap.Round)
        }

        ActiveSkillId.DiwataBlessing -> {
            // Sacred forest lotus chalice & rising emerald healing sparkles
            val centerPetal = Path().apply {
                moveTo(s * 0.50f, s * 0.14f)
                quadraticTo(s * 0.67f, s * 0.40f, s * 0.50f, s * 0.74f)
                quadraticTo(s * 0.33f, s * 0.40f, s * 0.50f, s * 0.14f)
                close()
            }
            val leftLeaf = Path().apply {
                moveTo(s * 0.16f, s * 0.36f)
                quadraticTo(s * 0.40f, s * 0.40f, s * 0.48f, s * 0.74f)
                quadraticTo(s * 0.22f, s * 0.70f, s * 0.16f, s * 0.36f)
                close()
            }
            val rightLeaf = Path().apply {
                moveTo(s * 0.84f, s * 0.36f)
                quadraticTo(s * 0.60f, s * 0.40f, s * 0.52f, s * 0.74f)
                quadraticTo(s * 0.78f, s * 0.70f, s * 0.84f, s * 0.36f)
                close()
            }
            drawPath(leftLeaf, Color(0xFF1F9A66))
            drawPath(rightLeaf, Color(0xFF1F9A66))
            drawPath(centerPetal, Brush.verticalGradient(listOf(Color(0xFFA7FFD6), Color(0xFF34D399))))
            drawPath(centerPetal, ink, style = Stroke(strokeW * 0.85f, join = StrokeJoin.Round))
            // Healing cross glint
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.50f, s * 0.40f), Offset(s * 0.50f, s * 0.58f), strokeW * 1.1f, StrokeCap.Round)
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.41f, s * 0.49f), Offset(s * 0.59f, s * 0.49f), strokeW * 1.1f, StrokeCap.Round)
        }

        ActiveSkillId.AnitoSurge -> {
            // Constellation vortex of 4 teal-gold spirit wisps around central ancestral sigil
            drawCircle(Color(0xFF4AF2D8).copy(alpha = 0.6f), s * 0.30f, style = Stroke(strokeW * 0.9f))
            drawCircle(Color(0xFFFFCF4A), s * 0.12f)
            for (k in 0..3) {
                val a = k * 1.5708f + 0.45f
                val cx = s * 0.50f + cos(a) * s * 0.30f
                val cy = s * 0.50f + sin(a) * s * 0.30f
                drawCircle(Color(0xFF4AF2D8), s * 0.085f, Offset(cx, cy))
                drawCircle(Color.White, s * 0.035f, Offset(cx, cy))
            }
        }

        ActiveSkillId.ApolakiDash -> {
            // Sunburst spear streak slicing across blazing amber motion trails
            drawLine(Color(0xFFFF6E38), Offset(s * 0.14f, s * 0.78f), Offset(s * 0.56f, s * 0.36f), strokeW * 1.6f, StrokeCap.Round)
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.22f, s * 0.84f), Offset(s * 0.48f, s * 0.58f), strokeW * 1.0f, StrokeCap.Round)
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.14f, s * 0.62f), Offset(s * 0.40f, s * 0.36f), strokeW * 1.0f, StrokeCap.Round)
            val sunArrow = Path().apply {
                moveTo(s * 0.86f, s * 0.14f)
                lineTo(s * 0.64f, s * 0.54f)
                lineTo(s * 0.56f, s * 0.44f)
                lineTo(s * 0.46f, s * 0.36f)
                close()
            }
            drawPath(sunArrow, Brush.linearGradient(listOf(Color.White, Color(0xFFFFCF4A))))
            drawPath(sunArrow, ink, style = Stroke(strokeW * 0.8f, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawPassiveArt(passive: PassiveId, s: Float) {
    val ink = Color(0xFF0B0E14)
    val strokeW = (s * 0.045f).coerceAtLeast(1.1f)
    when (passive) {
        PassiveId.Lakas -> {
            // Crimson iron fist / power chevron
            drawCircle(Color(0xFFD71920).copy(alpha = 0.22f), s * 0.44f)
            val arm = Path().apply {
                moveTo(s * 0.26f, s * 0.78f)
                lineTo(s * 0.26f, s * 0.38f)
                lineTo(s * 0.45f, s * 0.20f)
                lineTo(s * 0.74f, s * 0.26f)
                lineTo(s * 0.74f, s * 0.54f)
                lineTo(s * 0.54f, s * 0.58f)
                lineTo(s * 0.54f, s * 0.78f)
                close()
            }
            drawPath(arm, Color(0xFFE03C3C))
            drawPath(arm, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.35f, s * 0.34f), Offset(s * 0.63f, s * 0.34f), strokeW * 0.8f, StrokeCap.Round)
        }
        PassiveId.Bilis -> {
            // Sweeping wind wing in azure
            val wing = Path().apply {
                moveTo(s * 0.16f, s * 0.70f)
                quadraticTo(s * 0.36f, s * 0.18f, s * 0.86f, s * 0.20f)
                lineTo(s * 0.66f, s * 0.42f)
                lineTo(s * 0.78f, s * 0.46f)
                lineTo(s * 0.54f, s * 0.64f)
                lineTo(s * 0.64f, s * 0.68f)
                lineTo(s * 0.34f, s * 0.80f)
                close()
            }
            drawPath(wing, Color(0xFF4FB3FF))
            drawPath(wing, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
        }
        PassiveId.Buhay -> {
            val heart = Path().apply {
                moveTo(s * 0.50f, s * 0.82f)
                cubicTo(s * 0.12f, s * 0.56f, s * 0.14f, s * 0.22f, s * 0.36f, s * 0.22f)
                cubicTo(s * 0.45f, s * 0.22f, s * 0.50f, s * 0.30f, s * 0.50f, s * 0.34f)
                cubicTo(s * 0.50f, s * 0.30f, s * 0.55f, s * 0.22f, s * 0.64f, s * 0.22f)
                cubicTo(s * 0.86f, s * 0.22f, s * 0.88f, s * 0.56f, s * 0.50f, s * 0.82f)
                close()
            }
            drawPath(heart, Color(0xFFFF4B66))
            drawPath(heart, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawCircle(Color.White.copy(alpha = 0.85f), s * 0.06f, Offset(s * 0.35f, s * 0.37f))
        }
        PassiveId.Kamay -> {
            // Golden celerity hourglass
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.28f, s * 0.18f), Offset(s * 0.72f, s * 0.18f), strokeW * 1.3f, StrokeCap.Round)
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.28f, s * 0.82f), Offset(s * 0.72f, s * 0.82f), strokeW * 1.3f, StrokeCap.Round)
            val glass = Path().apply {
                moveTo(s * 0.31f, s * 0.22f)
                lineTo(s * 0.69f, s * 0.22f)
                lineTo(s * 0.52f, s * 0.50f)
                lineTo(s * 0.69f, s * 0.78f)
                lineTo(s * 0.31f, s * 0.78f)
                lineTo(s * 0.48f, s * 0.50f)
                close()
            }
            drawPath(glass, Color(0xFFD8F3FF))
            drawPath(glass, ink, style = Stroke(strokeW * 0.85f, join = StrokeJoin.Round))
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.50f, s * 0.52f), Offset(s * 0.50f, s * 0.74f), strokeW * 0.9f, StrokeCap.Round)
        }
        PassiveId.Mata -> {
            // Mystic Diwata All-Seeing Eye
            val eye = Path().apply {
                moveTo(s * 0.12f, s * 0.50f)
                quadraticTo(s * 0.50f, s * 0.18f, s * 0.88f, s * 0.50f)
                quadraticTo(s * 0.50f, s * 0.82f, s * 0.12f, s * 0.50f)
                close()
            }
            drawPath(eye, Color.White)
            drawPath(eye, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawCircle(Color(0xFF4AF2D8), s * 0.15f, Offset(s * 0.50f, s * 0.50f))
            drawCircle(ink, s * 0.07f, Offset(s * 0.50f, s * 0.50f))
            drawCircle(Color.White, s * 0.03f, Offset(s * 0.46f, s * 0.46f))
        }
        PassiveId.Kambal -> {
            // Mirrored twin diamond blades
            for (dx in listOf(-s * 0.17f, s * 0.17f)) {
                val shard = Path().apply {
                    moveTo(s * 0.50f + dx, s * 0.16f)
                    lineTo(s * 0.62f + dx, s * 0.50f)
                    lineTo(s * 0.50f + dx, s * 0.84f)
                    lineTo(s * 0.38f + dx, s * 0.50f)
                    close()
                }
                drawPath(shard, Color(0xFFFFCF4A))
                drawPath(shard, ink, style = Stroke(strokeW * 0.9f, join = StrokeJoin.Round))
            }
        }
        PassiveId.Batobalani -> {
            drawArc(
                color = Color(0xFFD71920),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(s * 0.24f, s * 0.26f),
                size = Size(s * 0.52f, s * 0.54f),
                style = Stroke(strokeW * 2.2f, cap = StrokeCap.Butt)
            )
            drawLine(Color(0xFFDCE7F2), Offset(s * 0.24f, s * 0.24f), Offset(s * 0.24f, s * 0.42f), strokeW * 2.2f)
            drawLine(Color(0xFFDCE7F2), Offset(s * 0.76f, s * 0.24f), Offset(s * 0.76f, s * 0.42f), strokeW * 2.2f)
        }
        PassiveId.Kalasag -> {
            val kite = Path().apply {
                moveTo(s * 0.20f, s * 0.20f)
                lineTo(s * 0.80f, s * 0.20f)
                lineTo(s * 0.76f, s * 0.60f)
                lineTo(s * 0.50f, s * 0.86f)
                lineTo(s * 0.24f, s * 0.60f)
                close()
            }
            drawPath(kite, Color(0xFF9FB0C2))
            drawPath(kite, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.50f, s * 0.28f), Offset(s * 0.50f, s * 0.74f), strokeW * 1.1f, StrokeCap.Round)
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.30f, s * 0.44f), Offset(s * 0.70f, s * 0.44f), strokeW * 1.1f, StrokeCap.Round)
        }
        PassiveId.Sigla -> {
            val burst = Path().apply {
                for (i in 0 until 8) {
                    val r = if (i % 2 == 0) s * 0.40f else s * 0.16f
                    val a = i * (PI.toFloat() / 4f) - (PI.toFloat() / 2f)
                    val x = s * 0.50f + cos(a) * r
                    val y = s * 0.50f + sin(a) * r
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(burst, Brush.radialGradient(listOf(Color(0xFFFFF3A8), Color(0xFFFF6E38))))
            drawPath(burst, ink, style = Stroke(strokeW * 0.85f, join = StrokeJoin.Round))
        }
        PassiveId.Aral -> {
            drawRoundRect(Color(0xFF3378BA), Offset(s * 0.22f, s * 0.16f), Size(s * 0.56f, s * 0.68f), CornerRadius(s * 0.08f))
            drawRoundRect(ink, Offset(s * 0.22f, s * 0.16f), Size(s * 0.56f, s * 0.68f), CornerRadius(s * 0.08f), style = Stroke(strokeW))
            drawLine(Color(0xFFFFCF4A), Offset(s * 0.34f, s * 0.34f), Offset(s * 0.66f, s * 0.34f), strokeW * 0.9f, StrokeCap.Round)
            drawLine(Color(0xFFC8EFFF), Offset(s * 0.34f, s * 0.50f), Offset(s * 0.66f, s * 0.50f), strokeW * 0.8f, StrokeCap.Round)
            drawLine(Color(0xFFC8EFFF), Offset(s * 0.34f, s * 0.64f), Offset(s * 0.56f, s * 0.64f), strokeW * 0.8f, StrokeCap.Round)
        }
    }
}
