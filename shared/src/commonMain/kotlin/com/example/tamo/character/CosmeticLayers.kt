package com.example.tamo.character

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import com.example.tamo.ui.LocalReducedMotion
import org.jetbrains.compose.resources.DrawableResource
import tamo.shared.generated.resources.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Resource mapping for code-native cosmetic layers; artwork is authored by build_cosmetic_assets.py.
private fun resource(value:CostumeStyle,female:Boolean):DrawableResource?=when(value){
    CostumeStyle.None->null
    CostumeStyle.AshenWarden->if(female)Res.drawable.cos_costume_ashenwarden_female else Res.drawable.cos_costume_ashenwarden_male
    CostumeStyle.BriarExile->if(female)Res.drawable.cos_costume_briarexile_female else Res.drawable.cos_costume_briarexile_male
    CostumeStyle.CathedralSentinel->if(female)Res.drawable.cos_costume_cathedralsentinel_female else Res.drawable.cos_costume_cathedralsentinel_male
    CostumeStyle.DuskRonin->if(female)Res.drawable.cos_costume_duskronin_female else Res.drawable.cos_costume_duskronin_male
    CostumeStyle.Frostgrave->if(female)Res.drawable.cos_costume_frostgrave_female else Res.drawable.cos_costume_frostgrave_male
    CostumeStyle.Dawnrelic->if(female)Res.drawable.cos_costume_dawnrelic_female else Res.drawable.cos_costume_dawnrelic_male
    CostumeStyle.VisayanPintado->if(female)Res.drawable.cos_costume_visayanpintado_female else Res.drawable.cos_costume_visayanpintado_male
    CostumeStyle.HighlandKalasag->if(female)Res.drawable.cos_costume_highlandkalasag_female else Res.drawable.cos_costume_highlandkalasag_male
    CostumeStyle.TagalogMaginoo->if(female)Res.drawable.cos_costume_tagalogmaginoo_female else Res.drawable.cos_costume_tagalogmaginoo_male
    CostumeStyle.LanaoLangkit->if(female)Res.drawable.cos_costume_lanaolangkit_female else Res.drawable.cos_costume_lanaolangkit_male
    CostumeStyle.TboliDreamweaver->if(female)Res.drawable.cos_costume_tbolidreamweaver_female else Res.drawable.cos_costume_tbolidreamweaver_male
    CostumeStyle.LakanBukangLiwayway->if(female)Res.drawable.cos_costume_lakanbukangliwayway_female else Res.drawable.cos_costume_lakanbukangliwayway_male

    CostumeStyle.Santa->if(female)Res.drawable.cos_costume_santa_female else Res.drawable.cos_costume_santa_male
    CostumeStyle.Elf->if(female)Res.drawable.cos_costume_elf_female else Res.drawable.cos_costume_elf_male
    CostumeStyle.SnowParka->if(female)Res.drawable.cos_costume_snowparka_female else Res.drawable.cos_costume_snowparka_male
    CostumeStyle.Gingerbread->if(female)Res.drawable.cos_costume_gingerbread_female else Res.drawable.cos_costume_gingerbread_male
    CostumeStyle.Vampire->if(female)Res.drawable.cos_costume_vampire_female else Res.drawable.cos_costume_vampire_male
    CostumeStyle.Witch->if(female)Res.drawable.cos_costume_witch_female else Res.drawable.cos_costume_witch_male
    CostumeStyle.Skeleton->if(female)Res.drawable.cos_costume_skeleton_female else Res.drawable.cos_costume_skeleton_male
    CostumeStyle.Pumpkin->if(female)Res.drawable.cos_costume_pumpkin_female else Res.drawable.cos_costume_pumpkin_male
    CostumeStyle.Wizard->if(female)Res.drawable.cos_costume_wizard_female else Res.drawable.cos_costume_wizard_male
    CostumeStyle.Knight->if(female)Res.drawable.cos_costume_knight_female else Res.drawable.cos_costume_knight_male
    CostumeStyle.Ninja->if(female)Res.drawable.cos_costume_ninja_female else Res.drawable.cos_costume_ninja_male
    CostumeStyle.Samurai->if(female)Res.drawable.cos_costume_samurai_female else Res.drawable.cos_costume_samurai_male
    CostumeStyle.Astronaut->if(female)Res.drawable.cos_costume_astronaut_female else Res.drawable.cos_costume_astronaut_male
    CostumeStyle.SpacePilot->if(female)Res.drawable.cos_costume_spacepilot_female else Res.drawable.cos_costume_spacepilot_male
    CostumeStyle.Pirate->if(female)Res.drawable.cos_costume_pirate_female else Res.drawable.cos_costume_pirate_male
    CostumeStyle.Detective->if(female)Res.drawable.cos_costume_detective_female else Res.drawable.cos_costume_detective_male
    CostumeStyle.Medic->if(female)Res.drawable.cos_costume_medic_female else Res.drawable.cos_costume_medic_male
    CostumeStyle.Firefighter->if(female)Res.drawable.cos_costume_firefighter_female else Res.drawable.cos_costume_firefighter_male
    CostumeStyle.CyberRunner->if(female)Res.drawable.cos_costume_cyberrunner_female else Res.drawable.cos_costume_cyberrunner_male
    CostumeStyle.Champion->if(female)Res.drawable.cos_costume_champion_female else Res.drawable.cos_costume_champion_male
}
private fun resource(value:ShopTop,female:Boolean):DrawableResource?=when(value){
    ShopTop.None->null
    ShopTop.SignalTee->if(female)Res.drawable.cos_top_signaltee_female else Res.drawable.cos_top_signaltee_male
    ShopTop.SlateTrack->if(female)Res.drawable.cos_top_slatetrack_female else Res.drawable.cos_top_slatetrack_male
    ShopTop.StoneHood->if(female)Res.drawable.cos_top_stonehood_female else Res.drawable.cos_top_stonehood_male
    ShopTop.LevelTen->if(female)Res.drawable.cos_top_levelten_female else Res.drawable.cos_top_levelten_male
    ShopTop.Varsity->if(female)Res.drawable.cos_top_varsity_female else Res.drawable.cos_top_varsity_male
    ShopTop.Jersey->if(female)Res.drawable.cos_top_jersey_female else Res.drawable.cos_top_jersey_male
    ShopTop.Tech->if(female)Res.drawable.cos_top_tech_female else Res.drawable.cos_top_tech_male
    ShopTop.Denim->if(female)Res.drawable.cos_top_denim_female else Res.drawable.cos_top_denim_male
    ShopTop.Puffer->if(female)Res.drawable.cos_top_puffer_female else Res.drawable.cos_top_puffer_male
    ShopTop.Flannel->if(female)Res.drawable.cos_top_flannel_female else Res.drawable.cos_top_flannel_male
    ShopTop.Dragon->if(female)Res.drawable.cos_top_dragon_female else Res.drawable.cos_top_dragon_male
    ShopTop.Knit->if(female)Res.drawable.cos_top_knit_female else Res.drawable.cos_top_knit_male
}
private fun resource(value:ShopBottom,female:Boolean):DrawableResource?=when(value){
    ShopBottom.None->null
    ShopBottom.Burgundy->if(female)Res.drawable.cos_bottom_burgundy_female else Res.drawable.cos_bottom_burgundy_male
    ShopBottom.Cargo->if(female)Res.drawable.cos_bottom_cargo_female else Res.drawable.cos_bottom_cargo_male
    ShopBottom.Racing->if(female)Res.drawable.cos_bottom_racing_female else Res.drawable.cos_bottom_racing_male
    ShopBottom.Armored->if(female)Res.drawable.cos_bottom_armored_female else Res.drawable.cos_bottom_armored_male
    ShopBottom.Winter->if(female)Res.drawable.cos_bottom_winter_female else Res.drawable.cos_bottom_winter_male
    ShopBottom.Galaxy->if(female)Res.drawable.cos_bottom_galaxy_female else Res.drawable.cos_bottom_galaxy_male
}
private fun resource(value:ShopShoes):DrawableResource?=when(value){
    ShopShoes.None->null
    ShopShoes.Chalk->Res.drawable.cos_shoes_chalk
    ShopShoes.HighTops->Res.drawable.cos_shoes_hightops
    ShopShoes.Runner->Res.drawable.cos_shoes_runner
    ShopShoes.Boots->Res.drawable.cos_shoes_boots
    ShopShoes.Flame->Res.drawable.cos_shoes_flame
    ShopShoes.Crystal->Res.drawable.cos_shoes_crystal
    ShopShoes.Sandals->Res.drawable.cos_shoes_sandals
}
private fun resource(value:Headwear):DrawableResource?=when(value){
    Headwear.None->null
    Headwear.RustedHelm->Res.drawable.cos_hat_rustedhelm
    Headwear.PilgrimHood->Res.drawable.cos_hat_pilgrimhood
    Headwear.HollowCirclet->Res.drawable.cos_hat_hollowcirclet
    Headwear.PutongCrimson->Res.drawable.cos_hat_putongcrimson
    Headwear.PisSiyabit->Res.drawable.cos_hat_pissiyabit
    Headwear.SinagCrown->Res.drawable.cos_hat_sinagcrown

    Headwear.SignalBand->Res.drawable.cos_hat_signalband
    Headwear.Beanie->Res.drawable.cos_hat_beanie
    Headwear.Cap->Res.drawable.cos_hat_cap
    Headwear.Bucket->Res.drawable.cos_hat_bucket
    Headwear.Santa->Res.drawable.cos_hat_santa
    Headwear.Elf->Res.drawable.cos_hat_elf
    Headwear.Witch->Res.drawable.cos_hat_witch
    Headwear.Pumpkin->Res.drawable.cos_hat_pumpkin
    Headwear.Wizard->Res.drawable.cos_hat_wizard
    Headwear.Crown->Res.drawable.cos_hat_crown
    Headwear.CatEars->Res.drawable.cos_hat_catears
    Headwear.Antlers->Res.drawable.cos_hat_antlers
    Headwear.Space->Res.drawable.cos_hat_space
    Headwear.Pirate->Res.drawable.cos_hat_pirate
    Headwear.Laurel->Res.drawable.cos_hat_laurel
}
private fun resource(value:FaceWear):DrawableResource?=when(value){
    FaceWear.None->null
    FaceWear.Studio->Res.drawable.cos_face_studio
    FaceWear.RoundFrames->Res.drawable.cos_face_roundframes
    FaceWear.Shades->Res.drawable.cos_face_shades
    FaceWear.StarShades->Res.drawable.cos_face_starshades
    FaceWear.Visor->Res.drawable.cos_face_visor
    FaceWear.Masquerade->Res.drawable.cos_face_masquerade
    FaceWear.Monocle->Res.drawable.cos_face_monocle
}
private fun resource(value:BackWear):DrawableResource?=when(value){
    BackWear.None->null
    BackWear.CinderMantle->Res.drawable.cos_back_cindermantle
    BackWear.MossCloak->Res.drawable.cos_back_mosscloak
    BackWear.IvoryCape->Res.drawable.cos_back_ivorycape
    BackWear.Alampay->Res.drawable.cos_back_alampay
    BackWear.Kalasag->Res.drawable.cos_back_kalasag
    BackWear.Kampilan->Res.drawable.cos_back_kampilan

    BackWear.Cape->Res.drawable.cos_back_cape
    BackWear.BatWings->Res.drawable.cos_back_batwings
    BackWear.AngelWings->Res.drawable.cos_back_angelwings
    BackWear.Jetpack->Res.drawable.cos_back_jetpack
    BackWear.Katana->Res.drawable.cos_back_katana
    BackWear.Backpack->Res.drawable.cos_back_backpack
}
@Composable
internal fun BoxScope.AnimatedAuraLayer(aura: CharacterAura, animated: Boolean = true) {
    val res = resource(aura) ?: return
    if (!animated) { CharacterLayer(res); return }
    val visibility = rememberRenderVisibility()
    if (LocalReducedMotion.current || !visibility.active) {
        Box(Modifier.matchParentSize().then(visibility.modifier)) { CharacterLayer(res) }
        return
    }
    val transition = rememberInfiniteTransition()
    val cycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (aura == CharacterAura.Volt) 1400 else 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (aura == CharacterAura.Volt) 700 else 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    val primaryColor=when(aura) {
        CharacterAura.Ember->Color(0xFFB9604B)
        CharacterAura.Frost->Color(0xFF7BAABF)
        CharacterAura.Volt->Color(0xFF9ABD6B)
        CharacterAura.Starlight->Color(0xFFA38EC2)
        CharacterAura.Champion->Color(0xFFBD9854)
        CharacterAura.Ashfall->Color(0xFFADA08A)
        CharacterAura.Wisp->Color(0xFF8CAEB8)
        CharacterAura.Fireflies->Color(0xFFAEEB4B)
        CharacterAura.Sinag->Color(0xFFE4B852)
        CharacterAura.None->Color.Transparent
    }
    val secondaryColor=if(aura==CharacterAura.None)Color.Transparent else Color.White

    Canvas(Modifier.fillMaxSize().then(visibility.modifier)) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.54f
        val radius = size.minDimension * (0.48f + 0.08f * pulse)

        // Core atmospheric glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryColor.copy(alpha = 0.38f + 0.16f * pulse), primaryColor.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius
            ),
            radius = radius,
            center = Offset(cx, cy)
        )

        // Subtle ground glow at the character's feet (no spinning ring)
        val ringW = size.width * (0.60f + 0.05f * pulse)
        val ringH = size.height * 0.10f
        val ringTop = size.height * 0.85f
        drawOval(
            color = primaryColor.copy(alpha = 0.20f + 0.12f * pulse),
            topLeft = Offset(cx - ringW * 0.5f, ringTop),
            size = Size(ringW, ringH)
        )

        val unit = (size.minDimension / 40f).coerceAtLeast(2.2f)
        when (aura) {
            CharacterAura.Ember, CharacterAura.Ashfall -> {
                for (i in 0..9) {
                    val p = (cycle + i * 0.10f) % 1f
                    val sway = sin(p * PI * 3 + i).toFloat() * size.width * 0.05f
                    val px = cx + cos(i * 1.15) .toFloat() * size.width * (0.14f + (i % 3) * 0.09f) + sway
                    val py = size.height * (0.88f - p * 0.78f)
                    val a = ((1f - p) * sin(p * PI).toFloat() * 1.35f).coerceIn(0f, 1f)
                    val col = if (i % 2 == 0) primaryColor else secondaryColor
                    drawDiamond(col.copy(alpha = a), Offset(px, py), unit * (1.5f - p * 0.6f))
                }
            }
            CharacterAura.Frost -> {
                // Softly falling frost crystals
                for (i in 0..8) {
                    val p = (cycle + i * 0.111f) % 1f
                    val sway = sin(p * PI * 2 + i).toFloat() * size.width * 0.04f
                    val px = size.width * (0.14f + (i / 8f) * 0.72f) + sway
                    val py = size.height * (0.10f + p * 0.78f)
                    val a = (sin(p * PI).toFloat() * 1.1f).coerceIn(0f, 1f)
                    drawStarFlare(secondaryColor.copy(alpha = a), Offset(px, py), unit * 1.45f)
                }
            }
            CharacterAura.Starlight -> {
                // Stationary twinkling 4-point stars
                val spots = listOf(
                    0.20f to 0.22f, 0.80f to 0.20f, 0.15f to 0.48f, 0.85f to 0.46f,
                    0.24f to 0.72f, 0.78f to 0.74f, 0.36f to 0.14f, 0.66f to 0.15f
                )
                spots.forEachIndexed { i, (sx, sy) ->
                    val phase = ((cycle + i * 0.125f) % 1f) * PI * 2
                    val twinkle = (0.25f + 0.75f * ((sin(phase) + 1.0) * 0.5).toFloat()).coerceIn(0f, 1f)
                    val col = if (i % 2 == 0) secondaryColor else primaryColor
                    drawStarFlare(col.copy(alpha = twinkle), Offset(size.width * sx, size.height * sy), unit * (1.0f + 0.8f * twinkle))
                }
            }
            CharacterAura.Volt -> {
                val boltStroke = Stroke(width = (unit * 0.75f).coerceAtLeast(1.6f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                for (i in 0..3) {
                    val phase = (cycle * 2f + i * 0.25f) % 1f
                    val vis = if (phase < 0.65f) (1f - phase / 0.65f) else 0f
                    if (vis > 0.05f) {
                        val side = if (i % 2 == 0) -1f else 1f
                        val bx = cx + side * size.width * (0.25f + (i / 2) * 0.08f)
                        val by = size.height * (0.26f + (i % 2) * 0.18f)
                        val bolt = Path().apply {
                            moveTo(bx, by)
                            lineTo(bx - side * unit * 2.2f, by + unit * 3.5f)
                            lineTo(bx + side * unit * 1.2f, by + unit * 4.2f)
                            lineTo(bx - side * unit * 1.8f, by + unit * 8.5f)
                        }
                        drawPath(bolt, if (i % 2 == 0) primaryColor.copy(alpha = vis) else secondaryColor.copy(alpha = vis), style = boltStroke)
                    }
                }
            }
            CharacterAura.Champion -> {
                // Radiant golden sunbeams + rising victory sparks
                val rayStroke = Stroke(width = (unit * 0.8f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                for (i in 0..7) {
                    val a = -PI + (i / 7.0) * PI
                    val inner = size.minDimension * 0.22f
                    val outer = size.minDimension * (0.42f + 0.08f * pulse)
                    drawLine(
                        secondaryColor.copy(alpha = 0.28f + 0.24f * pulse),
                        Offset(cx + cos(a).toFloat() * inner, cy + sin(a).toFloat() * inner),
                        Offset(cx + cos(a).toFloat() * outer, cy + sin(a).toFloat() * outer),
                        strokeWidth = rayStroke.width
                    )
                }
                for (i in 0..6) {
                    val p = (cycle + i * 0.14f) % 1f
                    val px = cx + cos(i * 1.3).toFloat() * size.width * 0.28f
                    val py = size.height * (0.85f - p * 0.72f)
                    drawStarFlare(secondaryColor.copy(alpha = (1f - p).coerceIn(0f, 1f)), Offset(px, py), unit * 1.4f)
                }
            }
            CharacterAura.Sinag -> {
                // Rotating pre-colonial eight-rayed solar mandala behind the warrior + golden incense sparks
                val rayStroke = Stroke(width = (unit * 0.82f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                for (i in 0..7) {
                    val a = cycle * PI * 2.0 + (i / 8.0) * PI * 2.0
                    val inner = size.minDimension * 0.20f
                    val outer = size.minDimension * (0.43f + 0.07f * pulse)
                    drawLine(
                        primaryColor.copy(alpha = 0.34f + 0.26f * pulse),
                        Offset(cx + cos(a).toFloat() * inner, cy + sin(a).toFloat() * inner),
                        Offset(cx + cos(a).toFloat() * outer, cy + sin(a).toFloat() * outer),
                        strokeWidth = rayStroke.width
                    )
                }
                for (i in 0..6) {
                    val p = (cycle + i * 0.142f) % 1f
                    val px = cx + cos(i * 1.65).toFloat() * size.width * 0.28f
                    val py = size.height * (0.86f - p * 0.74f)
                    drawStarFlare(secondaryColor.copy(alpha = (1f - p).coerceIn(0f, 1f)), Offset(px, py), unit * 1.35f)
                }
            }
            CharacterAura.Fireflies -> {
                // Gently bobbing balete grove fireflies & warm chartreuse-gold embers
                val spots = listOf(0.18f to 0.28f, 0.82f to 0.25f, 0.16f to 0.56f, 0.84f to 0.54f, 0.22f to 0.80f, 0.78f to 0.78f)
                spots.forEachIndexed { i, (sx, sy) ->
                    val ph = ((cycle + i * 0.166f) % 1f) * PI * 2.0
                    val px = size.width * sx + sin(ph).toFloat() * unit * 1.6f
                    val py = size.height * sy + cos(ph * 1.2).toFloat() * unit * 2.0f
                    val glow = (0.42f + 0.58f * ((sin(ph * 2.0) + 1.0) * 0.5).toFloat()).coerceIn(0f, 1f)
                    drawCircle(primaryColor.copy(alpha = 0.45f * glow), unit * 1.85f, Offset(px, py))
                    drawCircle(secondaryColor.copy(alpha = glow), unit * 0.75f, Offset(px, py))
                }
            }
            CharacterAura.Wisp -> {
                // Gently floating spirit wisps breathing beside the character
                val anchors = listOf(0.22f to 0.36f, 0.78f to 0.34f, 0.20f to 0.64f, 0.80f to 0.62f)
                anchors.forEachIndexed { i, (ax, ay) ->
                    val phase = ((cycle + i * 0.25f) % 1f) * PI * 2
                    val px = size.width * ax + sin(phase).toFloat() * unit * 1.4f
                    val py = size.height * ay + cos(phase).toFloat() * unit * 2.2f
                    val a = 0.55f + 0.35f * sin(phase).toFloat()
                    drawCircle(primaryColor.copy(alpha = a.coerceIn(0.2f, 0.9f)), unit * 1.7f, Offset(px, py))
                    drawCircle(secondaryColor.copy(alpha = a.coerceIn(0.3f, 1f)), unit * 0.85f, Offset(px, py))
                }
            }
            CharacterAura.None -> Unit
        }
    }

    val scale = 0.98f + 0.07f * pulse
    val floatY = (pulse - 0.5f) * -6f
    val layerAlpha = 0.84f + 0.16f * pulse
    Box(
        Modifier.matchParentSize().graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = floatY
            alpha = layerAlpha
        }
    ) {
        CharacterLayer(res)
    }
}

private fun DrawScope.drawDiamond(color: Color, center: Offset, radius: Float) {
    val p = Path().apply {
        moveTo(center.x, center.y - radius * 1.35f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius * 1.35f)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawStarFlare(color: Color, center: Offset, radius: Float) {
    val inner = radius * 0.28f
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(p, color)
}

private fun resource(value:CharacterAura):DrawableResource?=when(value){
    CharacterAura.None->null
    CharacterAura.Ashfall->Res.drawable.cos_aura_ashfall
    CharacterAura.Wisp->Res.drawable.cos_aura_wisp
    CharacterAura.Fireflies->Res.drawable.cos_aura_fireflies
    CharacterAura.Sinag->Res.drawable.cos_aura_sinag

    CharacterAura.Ember->Res.drawable.cos_aura_ember
    CharacterAura.Frost->Res.drawable.cos_aura_frost
    CharacterAura.Volt->Res.drawable.cos_aura_volt
    CharacterAura.Starlight->Res.drawable.cos_aura_starlight
    CharacterAura.Champion->Res.drawable.cos_aura_champion
}

internal fun cosmeticBackLayers(a:CharacterAppearance, layer:(DrawableResource, Color?, Float)->Unit){
    fun emit(resource:DrawableResource) = layer(resource, null, 0f)
    if(a.costume==CostumeStyle.Vampire)emit(Res.drawable.cos_back_cape)
    if(a.backWear==BackWear.None)when(a.costume){
        CostumeStyle.AshenWarden->emit(Res.drawable.cos_armorback_ashenwarden)
        CostumeStyle.BriarExile->emit(Res.drawable.cos_armorback_briarexile)
        CostumeStyle.CathedralSentinel->emit(Res.drawable.cos_armorback_cathedralsentinel)
        CostumeStyle.DuskRonin->emit(Res.drawable.cos_armorback_duskronin)
        CostumeStyle.Frostgrave->emit(Res.drawable.cos_armorback_frostgrave)
        CostumeStyle.Dawnrelic->emit(Res.drawable.cos_armorback_dawnrelic)
        CostumeStyle.VisayanPintado->emit(Res.drawable.cos_armorback_visayanpintado)
        CostumeStyle.HighlandKalasag->emit(Res.drawable.cos_armorback_highlandkalasag)
        CostumeStyle.TagalogMaginoo->emit(Res.drawable.cos_armorback_tagalogmaginoo)
        CostumeStyle.LanaoLangkit->emit(Res.drawable.cos_armorback_lanaolangkit)
        CostumeStyle.TboliDreamweaver->emit(Res.drawable.cos_armorback_tbolidreamweaver)
        CostumeStyle.LakanBukangLiwayway->emit(Res.drawable.cos_armorback_lakanbukangliwayway)
        else->Unit
    }
    resource(a.backWear)?.let{emit(it)}
}
internal fun cosmeticClothingLayers(a:CharacterAppearance, layer:(DrawableResource, Color?, Float)->Unit){
    fun emit(resource:DrawableResource) = layer(resource, null, 0f)
    val female=a.type==CharacterType.Female
    if(a.costume==CostumeStyle.None){resource(a.shopBottom,female)?.let{emit(it)};resource(a.shopTop,female)?.let{emit(it)}}
    else resource(a.costume,female)?.let{emit(it)}
    resource(a.shopShoes)?.let{emit(it)}
}
internal fun cosmeticFrontLayers(a:CharacterAppearance, layer:(DrawableResource, Color?, Float)->Unit){
    fun emit(resource:DrawableResource) = layer(resource, null, 0f)
    val female=a.type==CharacterType.Female
    resource(a.faceWear)?.let{emit(it)}
    val armorHelm=if(a.helmetVisible)when(a.costume){
        CostumeStyle.AshenWarden->Res.drawable.cos_armorhelm_ashenwarden
        CostumeStyle.BriarExile->Res.drawable.cos_armorhelm_briarexile
        CostumeStyle.CathedralSentinel->Res.drawable.cos_armorhelm_cathedralsentinel
        CostumeStyle.DuskRonin->Res.drawable.cos_armorhelm_duskronin
        CostumeStyle.Frostgrave->Res.drawable.cos_armorhelm_frostgrave
        CostumeStyle.Dawnrelic->Res.drawable.cos_armorhelm_dawnrelic
        CostumeStyle.VisayanPintado->if(female)Res.drawable.cos_armorhelm_visayanpintado_female else Res.drawable.cos_armorhelm_visayanpintado_male
        CostumeStyle.HighlandKalasag->if(female)Res.drawable.cos_armorhelm_highlandkalasag_female else Res.drawable.cos_armorhelm_highlandkalasag_male
        CostumeStyle.TagalogMaginoo->if(female)Res.drawable.cos_armorhelm_tagalogmaginoo_female else Res.drawable.cos_armorhelm_tagalogmaginoo_male
        CostumeStyle.LanaoLangkit->if(female)Res.drawable.cos_armorhelm_lanaolangkit_female else Res.drawable.cos_armorhelm_lanaolangkit_male
        CostumeStyle.TboliDreamweaver->if(female)Res.drawable.cos_armorhelm_tbolidreamweaver_female else Res.drawable.cos_armorhelm_tbolidreamweaver_male
        CostumeStyle.LakanBukangLiwayway->if(female)Res.drawable.cos_armorhelm_lakanbukangliwayway_female else Res.drawable.cos_armorhelm_lakanbukangliwayway_male
        else->null
    }else null
    val hat=resource(a.headwear)?:armorHelm?:when(a.costume){
        CostumeStyle.Santa->Res.drawable.cos_hat_santa
        CostumeStyle.Elf->Res.drawable.cos_hat_elf
        CostumeStyle.SnowParka->Res.drawable.cos_hat_beanie
        CostumeStyle.Witch->Res.drawable.cos_hat_witch
        CostumeStyle.Pumpkin->Res.drawable.cos_hat_pumpkin
        CostumeStyle.Wizard->Res.drawable.cos_hat_wizard
        CostumeStyle.Ninja->Res.drawable.cos_hat_ninja
        CostumeStyle.Samurai->Res.drawable.cos_hat_samurai
        CostumeStyle.Astronaut->Res.drawable.cos_hat_space
        CostumeStyle.SpacePilot->Res.drawable.cos_hat_spacepilot
        CostumeStyle.Pirate->Res.drawable.cos_hat_pirate
        CostumeStyle.Detective->Res.drawable.cos_hat_detective
        CostumeStyle.Medic->Res.drawable.cos_hat_medic
        CostumeStyle.Firefighter->Res.drawable.cos_hat_firefighter
        CostumeStyle.CyberRunner->Res.drawable.cos_hat_cyber
        CostumeStyle.Champion->Res.drawable.cos_hat_laurel
        else->null
    }
    hat?.let{emit(it)}
}
