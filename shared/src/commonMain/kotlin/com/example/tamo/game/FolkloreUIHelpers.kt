package com.example.tamo.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tamo.ui.*
import kotlin.math.min
import kotlin.math.roundToInt

internal val NightBg = Color(0xFF000000)
internal val DawnBg = Color(0xFF141414)
internal val EclipseBg = Color(0xFF1A0608)
internal val NothingBg = Color.Black
internal val NothingCard = Color(0xFF101012)
internal val NothingCardDark = Color(0xFF101012)
internal val NothingSurfaceLow = Color(0xFF101012)
internal val NothingBorder = Color(0xFF242429)
internal val NothingBorderStrong = Color(0xFF3A3A42)
internal val NothingText = Color(0xFFFFFFFF)
internal val NothingTextMuted = Color(0xFFA0A0A0)
internal val GoldC = Color(0xFFFFCF4A)
internal val DiwaC = Color(0xFFFFFFFF)
internal val CrimsonC = Color(0xFFD71920)
internal val UncommonGreen = Color(0xFF34D399)
internal val RareBlue = Color(0xFF4FB3FF)
internal val EpicPurple = Color(0xFFC06EFF)
internal val IceTint = ColorFilter.tint(Color(0x4679D9FF), BlendMode.SrcAtop)
internal val IconBoxShape = RoundedCornerShape(10.dp)
internal val SlotShape = RoundedCornerShape(10.dp)

internal enum class Blessing(val title: String, val detail: String, val maxRank: Int, val baseCost: Int) {
    Might("Tulis", "+5% damage per rank", 5, 80),
    Speed("Bagwis", "+5% move speed per rank", 5, 70),
    Hp("Baluti", "+15 max HP per rank", 5, 70),
    Magnet("Batobalani", "+15% magnet per rank", 5, 60),
    Luck("Agimat ng Palad", "+12% rare/legendary luck", 5, 90),
    Revival("Muling Buhay", "+1 second-wind revival", 1, 350)
}

internal fun blessingRank(s: PrototypeState, b: Blessing): Int = when (b) {
    Blessing.Might -> s.gameMightRank
    Blessing.Speed -> s.gameSpeedRank
    Blessing.Hp -> s.gameHpRank
    Blessing.Magnet -> s.gameMagnetRank
    Blessing.Luck -> s.gameLuckRank
    Blessing.Revival -> s.gameRevivalRank
}

internal fun blessingCost(s: PrototypeState, b: Blessing): Int = b.baseCost * (blessingRank(s, b) + 1)

internal fun buyBlessing(s: PrototypeState, b: Blessing): Boolean {
    val r = blessingRank(s, b)
    if (r >= b.maxRank) return false
    val cost = blessingCost(s, b)
    if (s.coins < cost) return false
    s.coins -= cost
    when (b) {
        Blessing.Might -> s.gameMightRank++
        Blessing.Speed -> s.gameSpeedRank++
        Blessing.Hp -> s.gameHpRank++
        Blessing.Magnet -> s.gameMagnetRank++
        Blessing.Luck -> s.gameLuckRank++
        Blessing.Revival -> s.gameRevivalRank++
    }
    return true
}

internal fun shortWeaponLabel(w: WeaponId): String = when (w) {
    WeaponId.Asin -> "ASIN"
    WeaponId.Anting -> "ANTING"
    WeaponId.Bolo -> "ITAK"
    WeaponId.Bawang -> "BAWANG"
    WeaponId.Kidlat -> "KIDLAT"
    WeaponId.Balisong -> "BALISONG"
    WeaponId.Tubig -> "TUBIG"
    WeaponId.AnitoSpirit -> "ANITO"
    WeaponId.AncestralFlame -> "FLAME"
    WeaponId.Sumpit -> "SUMPIT"
    WeaponId.Sibat -> "SIBAT"
    WeaponId.Kampilan -> "KAMPILAN"
    WeaponId.Pana -> "PANA"
    WeaponId.Latigo -> "LATIGO"
    WeaponId.Kalasag -> "KALASAG"
}

internal fun rarityColor(r: Rarity): Color = when (r) {
    Rarity.Common -> NothingTextMuted
    Rarity.Uncommon -> UncommonGreen
    Rarity.Rare -> RareBlue
    Rarity.Epic -> EpicPurple
    Rarity.Legendary -> GoldC
}

internal fun mmss(sec: Float): String {
    val s = if (sec.isFinite()) sec.toInt().coerceAtLeast(0) else 0
    return "${(s / 60).toString().padStart(2, '0')}:${(s % 60).toString().padStart(2, '0')}"
}

internal fun weaponSprite(atlas: FolkloreAtlas, id: WeaponId): ImageBitmap = when (id) {
    WeaponId.Asin -> atlas.salt
    WeaponId.Anting -> atlas.anting
    WeaponId.Bolo -> atlas.bolo
    WeaponId.Bawang -> atlas.bawang
    WeaponId.Kidlat -> atlas.kidlat
    WeaponId.Balisong -> atlas.balisong
    WeaponId.Tubig -> atlas.tubig
    WeaponId.AnitoSpirit -> atlas.anitoSpirit
    WeaponId.AncestralFlame -> atlas.ancestralFlame
    WeaponId.Sumpit -> atlas.sumpit
    WeaponId.Sibat -> atlas.sibat
    WeaponId.Kampilan -> atlas.kampilan
    WeaponId.Pana -> atlas.pana
    WeaponId.Latigo -> atlas.latigo
    WeaponId.Kalasag -> atlas.kalasag
}

internal fun passiveSprite(atlas: FolkloreAtlas, id: PassiveId): ImageBitmap = when (id) {
    PassiveId.Lakas -> atlas.lakasIcon
    PassiveId.Bilis -> atlas.bilisIcon
    PassiveId.Buhay -> atlas.buhayIcon
    PassiveId.Kamay -> atlas.kamayIcon
    PassiveId.Mata -> atlas.mataIcon
    PassiveId.Kambal -> atlas.kambalIcon
    PassiveId.Batobalani -> atlas.magnet
    PassiveId.Kalasag -> atlas.kalasagIcon
    PassiveId.Sigla -> atlas.siglaIcon
    PassiveId.Aral -> atlas.aralIcon
}

@Composable
internal fun PixelSprite(bmp: ImageBitmap, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val scale = min(this.size.width / bmp.width, this.size.height / bmp.height)
        val dw = (bmp.width * scale).roundToInt().coerceAtLeast(1)
        val dh = (bmp.height * scale).roundToInt().coerceAtLeast(1)
        val ox = ((this.size.width - dw) / 2f).roundToInt()
        val oy = ((this.size.height - dh) / 2f).roundToInt()
        drawImage(image = bmp, dstOffset = IntOffset(ox, oy), dstSize = IntSize(dw, dh), filterQuality = FilterQuality.None)
    }
}

@Composable
internal fun IntroStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = LocalTamoType.current.heading, color = NothingText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, fontFamily = LocalTamoType.current.mono, color = NothingTextMuted, fontSize = 9.5.sp, letterSpacing = 1.sp)
    }
}

@Composable
internal fun Dim(content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f))
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun AudioMixControls(
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    musicVol: Float,
    sfxVol: Float,
    muted: Boolean,
    onMusicChange: (Float) -> Unit,
    onSfxChange: (Float) -> Unit,
    onToggleMute: () -> Unit
) {
    val toggleInteraction = remember { MutableInteractionSource() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PixelVolumeBar("MUSIC", musicVol, Signal, onMusicChange)
        PixelVolumeBar("SFX", sfxVol, GoldC, onSfxChange)
        DotDivider()
        Row(
            Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 52.dp)
                .tamoPressScale(toggleInteraction)
                .clip(TileShape)
                .background(NothingBg)
                .border(1.dp, if (muted) CrimsonC.copy(alpha = 0.65f) else NothingBorder, TileShape)
                .clickable(interactionSource = toggleInteraction, indication = LocalIndication.current, role = Role.Switch) {
                    onToggleMute()
                    if (muted) audio.play(SoundCue.ButtonClick)
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PixelSprite(if (muted) atlas.soundOffIcon else atlas.soundOnIcon, 18.dp)
                Text("Game audio & music", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = NothingText)
            }
            NothingSwitch(checked = !muted)
        }
    }
}

@Composable
private fun PixelVolumeBar(label: String, value: Float, accent: Color, onChange: (Float) -> Unit) {
    val mono = LocalTamoType.current.mono
    val clamped = value.coerceIn(0f, 1f)
    val segments = 10
    val filled = (clamped * segments).roundToInt()
    val minusInteraction = remember { MutableInteractionSource() }
    val plusInteraction = remember { MutableInteractionSource() }

    Row(
        Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            label,
            fontFamily = mono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = NothingTextMuted,
            modifier = Modifier.width(46.dp)
        )
        Box(
            Modifier
                .size(40.dp)
                .tamoPressScale(minusInteraction)
                .clip(CircleShape)
                .background(NothingSurfaceLow)
                .border(1.dp, NothingBorder, CircleShape)
                .clickable(interactionSource = minusInteraction, indication = LocalIndication.current, role = Role.Button) {
                    onChange(((clamped - 0.1f) * 10f).roundToInt() / 10f)
                },
            contentAlignment = Alignment.Center
        ) {
            Text("-", fontFamily = mono, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NothingText)
        }
        Row(
            Modifier
                .weight(1f)
                .height(28.dp)
                .clip(TileShape)
                .background(NothingBg)
                .border(1.dp, NothingBorder, TileShape)
                .pointerInput(segments) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun updateAt(x: Float) {
                            val raw = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val snapped = (raw * 10f).roundToInt() / 10f
                            onChange(snapped)
                        }
                        updateAt(down.position.x)
                        down.consume()
                        while (true) {
                            val ev = awaitPointerEvent()
                            val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!c.pressed) break
                            updateAt(c.position.x)
                            c.consume()
                        }
                    }
                }
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (s in 1..segments) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (s <= filled) accent else NothingBorder)
                )
            }
        }
        Box(
            Modifier
                .size(40.dp)
                .tamoPressScale(plusInteraction)
                .clip(CircleShape)
                .background(NothingSurfaceLow)
                .border(1.dp, NothingBorder, CircleShape)
                .clickable(interactionSource = plusInteraction, indication = LocalIndication.current, role = Role.Button) {
                    onChange(((clamped + 0.1f) * 10f).roundToInt() / 10f)
                },
            contentAlignment = Alignment.Center
        ) {
            Text("+", fontFamily = mono, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NothingText)
        }
        Text(
            "${(clamped * 100).roundToInt()}%",
            fontFamily = mono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = NothingText,
            modifier = Modifier.width(36.dp)
        )
    }
}
