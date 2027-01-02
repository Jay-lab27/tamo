package com.example.tamo.game

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tamo.ui.*
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Nothing OS-inspired 9:16 Portrait Meta Screens for Bukang-Liwayway:
 * 1. Collection (Bestiary numbered catalogue + 3D Inspector, Boss Compendium, Vault & Forge)
 * 2. Wrapped Monochromatic Cosmetic Armory
 * 3. Achievements (Monochromatic editorial list + restrained rarity tags)
 * 4. Rarity-Scaled Reward Reveal (Minimalist anticipation -> Common..Legendary climax)
 * 5. Settings (Black #000000, White #FFFFFF, 4 sections: AUDIO, DISPLAY, GAMEPLAY, ACCESS)
 */

@Composable
private fun CollectionSegmentBar(
    options: List<Pair<String, Int>>,
    selectedIndex: Int,
    palette: FolklorePalette,
    onSelect: (Int) -> Unit
) {
    val mono = LocalTamoType.current.mono
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(palette.stonePanel)
            .border(1.dp, palette.engravedBorder, CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (label, index) ->
            val sel = selectedIndex == index
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(CircleShape)
                    .background(if (sel) palette.ivoryText else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontFamily = mono,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = if (sel) palette.obsidianDeep else palette.slateAsh,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun FolkloreCollectionScreen(
    state: PrototypeState,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    nav: Navigator,
    initialSection: Int = 0,
    onRevealLoot: (LootReveal) -> Unit
) {
    var section by remember(initialSection) { mutableIntStateOf(initialSection.coerceIn(0, 2)) }
    var inspectingEnemy by remember { mutableStateOf<EnemyType?>(null) }

    val activeInspect = inspectingEnemy
    if (activeInspect != null && section == 0) {
        CreatureInspectionScreen(
            active = activeInspect,
            state = state,
            atlas = atlas,
            audio = audio,
            palette = palette,
            nav = nav,
            onBack = {
                inspectingEnemy = null
                audio.play(SoundCue.ButtonClick)
            }
        )
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val mono = LocalTamoType.current.mono
        FolkloreTabHeader(
            title = "Collection",
            kicker = "TAMO // CODEX & VAULT",
            palette = palette,
            trailing = {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBorder, CircleShape)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PixelSprite(atlas.fragmentIcon, 12.dp)
                    Text("${state.folkloreMeta.cosmeticFragments}F", fontFamily = mono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                }
            }
        )

        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CollectionSegmentBar(
                options = listOf(
                    "CREATURES" to 0,
                    "BOSSES" to 1,
                    if (state.folkloreMeta.pendingChests > 0) "VAULT (${state.folkloreMeta.pendingChests})" to 2 else "VAULT" to 2
                ),
                selectedIndex = section,
                palette = palette,
                onSelect = {
                    section = it
                    audio.play(SoundCue.ButtonClick)
                }
            )

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (section) {
                    0 -> BestiaryGridContent(state, atlas, audio, palette) { e ->
                        inspectingEnemy = e
                        audio.play(SoundCue.ButtonClick)
                    }
                    1 -> BossCompendiumTabContent(state, atlas, audio, palette)
                    else -> RewardsVaultTabContent(state, atlas, audio, palette, onRevealLoot)
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

// ------------------------------------------------------------------ Bestiary Monochrome Catalogue + 3D Preview

@Composable
private fun BestiaryGridContent(
    state: PrototypeState,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    onInspect: (EnemyType) -> Unit
) {
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val meta = state.folkloreMeta
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    var filter by remember { mutableStateOf("ALL") }

    val discoveredCount = meta.discoveredEnemies.size
    val totalCreatures = EnemyType.entries.size
    val unlockedSkinsCount = meta.unlockedEnemySkins.size
    val totalSkins = FolkloreCatalog.enemySkins.size
    val pct = ((discoveredCount * 100f) / totalCreatures.coerceAtLeast(1)).roundToInt().coerceIn(0, 100)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(
                "$discoveredCount/$totalCreatures DISCOVERED · $unlockedSkinsCount/$totalSkins SKINS",
                fontFamily = mono,
                fontSize = 9.5.sp,
                color = palette.slateAsh
            )
            DotValue("$pct%", fontSize = 18.sp, color = palette.ivoryText)
        }
        NothingFlatMeter(
            fraction = (discoveredCount.toFloat() / totalCreatures).coerceIn(0f, 1f),
            fillColor = palette.dawnCrimson,
            trackColor = palette.engravedBorder,
            height = 3.dp
        )
    }

    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("ALL", "DISCOVERED", "LOCKED", "COMMON", "UNCOMMON", "RARE", "BOSSES").forEach { tab ->
            val sel = filter == tab
            Box(
                Modifier
                    .heightIn(min = 36.dp)
                    .clip(CircleShape)
                    .background(if (sel) palette.ivoryText else palette.stonePanel)
                    .border(1.dp, if (sel) palette.ivoryText else palette.engravedBorder, CircleShape)
                    .clickable { filter = tab; audio.play(SoundCue.ButtonClick) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(tab, fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (sel) palette.obsidianDeep else palette.slateAsh)
            }
        }
    }

    NothingDotRule(leadRedDot = true)

    val list = EnemyType.entries.filter { e ->
        when (filter) {
            "DISCOVERED" -> e in meta.discoveredEnemies
            "LOCKED" -> e !in meta.discoveredEnemies
            "COMMON" -> e.category == EnemyCategory.Common
            "UNCOMMON" -> e.category == EnemyCategory.Uncommon
            "RARE" -> e.category == EnemyCategory.Rare
            "BOSSES" -> e.boss
            else -> true
        }
    }

    // Minimalist numbered catalogue (colorful creature art framed strictly in monochrome UI chrome)
    Column(Modifier.fillMaxWidth()) {
        list.forEach { e ->
            val indexNum = (EnemyType.entries.indexOf(e) + 1).toString().padStart(2, '0')
            val disc = e in meta.discoveredEnemies
            val activeSkin = meta.activeSkinFor(e)
            val bmp = if (disc) atlas.spriteFor(e, activeSkin, false).a else atlas.lockIcon
            val skinsOwned = FolkloreCatalog.skinsFor(e).count { it.id in meta.unlockedEnemySkins }
            val skinsTotal = FolkloreCatalog.skinsFor(e).size
            val slainCount = meta.enemyKills[e] ?: meta.bossDefeats[e] ?: 0

            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onInspect(e) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "#$indexNum",
                    fontFamily = mono,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (disc) palette.ivoryText else palette.mutedDim,
                    modifier = Modifier.width(30.dp)
                )

                val catTint = when {
                    !disc -> Color(0xFF101012)
                    e.boss -> Color(0xFF281016)
                    e.category == EnemyCategory.Rare -> Color(0xFF1F1830)
                    e.category == EnemyCategory.Uncommon -> Color(0xFF14222D)
                    else -> Color(0xFF15241D)
                }
                val catTick = when {
                    !disc -> palette.mutedDim
                    e.boss -> palette.dawnCrimson
                    e.category == EnemyCategory.Rare -> EpicPurple
                    e.category == EnemyCategory.Uncommon -> RareBlue
                    else -> UncommonGreen
                }
                Box(
                    Modifier
                        .size(54.dp)
                        .clip(FolklorePillShape)
                        .background(palette.stonePanel)
                        .border(1.dp, if (disc && e.boss) palette.dawnCrimson.copy(alpha = 0.45f) else palette.engravedBorder, FolklorePillShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        if (disc) {
                            drawRect(catTint.copy(alpha = 0.65f), Offset(0f, size.height * 0.46f), Size(size.width, size.height * 0.54f))
                            val shW = size.width * 0.62f
                            val shH = 4.dp.toPx()
                            drawRect(Color.Black.copy(alpha = 0.72f), Offset((size.width - shW) * 0.5f, size.height * 0.78f), Size(shW, shH))
                            drawRect(catTick.copy(alpha = 0.85f), Offset(5.dp.toPx(), 5.dp.toPx()), Size(3.dp.toPx(), 3.dp.toPx()))
                        }
                    }
                    PixelSprite(bmp, if (disc) 42.dp else 22.dp)
                }

                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (disc) e.title else "UNDISCOVERED #$indexNum",
                            fontFamily = head,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (disc) palette.ivoryText else palette.mutedDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (e.boss) {
                            Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(e.category.label.uppercase(), fontFamily = mono, fontSize = 9.sp, color = palette.slateAsh)
                        Text("·", color = palette.mutedDim, fontSize = 9.sp)
                        Text(
                            if (disc) "SLAIN $slainCount" else "LOCKED",
                            fontFamily = mono,
                            fontSize = 9.sp,
                            color = if (disc) palette.ivoryText else palette.mutedDim
                        )
                        Text("·", color = palette.mutedDim, fontSize = 9.sp)
                        Text(
                            "$skinsOwned/$skinsTotal SKINS",
                            fontFamily = mono,
                            fontSize = 9.sp,
                            color = if (skinsOwned > 0) palette.ivoryText else palette.mutedDim
                        )
                    }
                }

                Glyph("chevron", Modifier.size(14.dp), palette.slateAsh)
            }
            HorizontalDivider(color = palette.engravedBorder, thickness = 1.dp)
        }
    }
}

@Composable
private fun CreatureInspectionScreen(
    active: EnemyType,
    state: PrototypeState,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    nav: Navigator,
    onBack: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val meta = state.folkloreMeta
    val mono = LocalTamoType.current.mono
    val isDiscovered = active in meta.discoveredEnemies
    val kills = meta.enemyKills[active] ?: 0
    val bossKills = meta.bossDefeats[active] ?: 0
    val skins = FolkloreCatalog.skinsFor(active)
    val equippedSkin = meta.activeSkinFor(active)
    var selectedSkinPreview by remember(active) { mutableStateOf(equippedSkin) }
    val previewSkin = selectedSkinPreview?.takeIf { it.enemy == active }
    val idxNum = (EnemyType.entries.indexOf(active) + 1).toString().padStart(2, '0')

    Column(Modifier.fillMaxSize().background(Color.Black)) {
        FolkloreSubHeader(
            title = if (isDiscovered) active.title else "Undiscovered #$idxNum",
            kicker = "#$idxNum // ${active.category.label.uppercase()} · ${active.habitat.uppercase()}",
            palette = palette,
            onBack = onBack
        )

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Creature3DInspector(
                type = active,
                skin = previewSkin,
                atlas = atlas,
                locked = !isDiscovered && previewSkin == null
            )

            if (isDiscovered) {
                Text(active.lore, fontSize = if (palette.highReadability) 14.sp else 13.sp, lineHeight = 20.sp, color = palette.ivoryText)

                // Clean monochrome 4-column tabular telemetry box
                Row(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.engravedBorder, FolklorePillShape)
                        .background(palette.stonePanel, FolklorePillShape)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IntroStat("HP", active.hp.toInt().toString())
                    IntroStat("SPEED", active.speed.toInt().toString())
                    IntroStat("DMG", active.damage.toInt().toString())
                    IntroStat(if (active.boss) "SLAIN" else "DEFEATED", (if (active.boss) bossKills else kills).toString())
                }

                FolkloreActionButton(
                    label = "SHARE DISCOVERY CARD",
                    palette = palette,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    state.shareSource = "Bukang-Liwayway"
                    state.shareSessionId = "bestiary:${active.name}"
                    state.shareCharacter = true
                    state.shareRoute = null
                    state.shareRouteVisible = false
                    state.shareTemplateEnabled = true
                    if (state.sharePhoto == null) state.shareTemplate = "Black + red"
                    audio.play(SoundCue.ButtonClick)
                    nav.go(Route.Share)
                }
            } else {
                Text(
                    "Creature not yet encountered in battle. Venture into hunts matching its habitat (${active.habitat}) to unlock lore and telemetry.",
                    fontSize = 13.sp,
                    color = palette.slateAsh,
                    lineHeight = 19.sp
                )
            }

            NothingDotRule(leadRedDot = true)

            Text(
                "APPEARANCES (${skins.count { it.id in meta.unlockedEnemySkins }}/${skins.size} UNLOCKED)",
                fontFamily = mono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = palette.ivoryText
            )

            Column(Modifier.fillMaxWidth()) {
                SkinRow(
                    title = "Original Folklore Form",
                    rarity = Rarity.Common,
                    lore = "Base mythical creature morphology.",
                    unlockHint = "Discovered in battle",
                    unlocked = isDiscovered,
                    equipped = equippedSkin == null,
                    previewing = previewSkin == null,
                    craftCost = 0,
                    canCraft = false,
                    bmp = if (isDiscovered) atlas.enemies.getValue(active).a else atlas.lockIcon,
                    palette = palette,
                    onPreview = { selectedSkinPreview = null; audio.play(SoundCue.ButtonClick) },
                    onEquip = {
                        meta.equippedEnemySkins.remove(active)
                        state.touchFolkloreMeta()
                        audio.play(SoundCue.ButtonClick)
                        nav.notify("Equipped Original ${active.title}")
                    },
                    onCraft = {}
                )
                HorizontalDivider(color = palette.engravedBorder)

                skins.forEach { sk ->
                    val isUnlocked = sk.id in meta.unlockedEnemySkins
                    val isEquipped = meta.equippedEnemySkins[active] == sk.id
                    val skinBmp = if (isDiscovered || isUnlocked) atlas.spriteFor(active, sk, false).a else atlas.lockIcon
                    val canCraft = !isUnlocked && meta.cosmeticFragments >= sk.rarity.craftCost
                    SkinRow(
                        title = sk.title,
                        rarity = sk.rarity,
                        lore = sk.lore,
                        unlockHint = sk.unlockHint,
                        unlocked = isUnlocked,
                        equipped = isEquipped,
                        previewing = previewSkin?.id == sk.id,
                        craftCost = sk.rarity.craftCost,
                        canCraft = canCraft,
                        bmp = skinBmp,
                        palette = palette,
                        onPreview = { selectedSkinPreview = sk; audio.play(SoundCue.ButtonClick) },
                        onEquip = {
                            if (isEquipped) meta.equippedEnemySkins.remove(active)
                            else meta.equippedEnemySkins[active] = sk.id
                            state.touchFolkloreMeta()
                            audio.play(SoundCue.ButtonClick)
                        },
                        onCraft = {
                            if (FolkloreLootEngine.craftReward(meta, "skin:${sk.id}")) {
                                meta.equippedEnemySkins[active] = sk.id
                                selectedSkinPreview = sk
                                state.touchFolkloreMeta()
                                audio.play(SoundCue.ChestOpen)
                                nav.notify("Forged & equipped ${sk.title}!")
                            }
                        }
                    )
                    HorizontalDivider(color = palette.engravedBorder)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SkinRow(
    title: String,
    rarity: Rarity,
    lore: String,
    unlockHint: String,
    unlocked: Boolean,
    equipped: Boolean,
    previewing: Boolean,
    craftCost: Int,
    canCraft: Boolean,
    bmp: androidx.compose.ui.graphics.ImageBitmap,
    palette: FolklorePalette,
    onPreview: () -> Unit,
    onEquip: () -> Unit,
    onCraft: () -> Unit
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading

    Column(
        Modifier
            .fillMaxWidth()
            .background(if (previewing) palette.stonePanel else Color.Transparent)
            .clickable(onClick = onPreview)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(FolklorePillShape)
                    .background(Color(0xFF14181A))
                    .border(1.dp, if (previewing) palette.dawnCrimson else palette.engravedBorder, FolklorePillShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    if (unlocked) {
                        val shW = size.width * 0.58f
                        drawRect(Color.Black.copy(alpha = 0.65f), Offset((size.width - shW) * 0.5f, size.height * 0.78f), Size(shW, 3.dp.toPx()))
                    }
                }
                PixelSprite(bmp, 32.dp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontFamily = head, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                    FolkloreRarityBadge(rarity)
                }
                Text(if (unlocked) lore else "Unlock: $unlockHint", fontSize = 11.5.sp, color = palette.slateAsh)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(CircleShape)
                    .background(if (previewing) palette.stoneRaised else Color.Black)
                    .border(1.dp, if (previewing) palette.ivoryText else palette.engravedBorder, CircleShape)
                    .clickable(onClick = onPreview),
                contentAlignment = Alignment.Center
            ) {
                Text(if (previewing) "PREVIEWING" else "3D PREVIEW", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
            }
            if (unlocked) {
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .background(if (equipped) palette.ivoryText else palette.stonePanel)
                        .border(1.dp, if (equipped) palette.ivoryText else palette.engravedBright, CircleShape)
                        .clickable(onClick = onEquip),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (equipped) "EQUIPPED" else "EQUIP SKIN", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (equipped) Color.Black else palette.ivoryText)
                }
            } else if (craftCost > 0) {
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .background(if (canCraft) palette.ivoryText else Color.Black)
                        .border(1.dp, if (canCraft) palette.ivoryText else palette.engravedBorder, CircleShape)
                        .clickable(enabled = canCraft, onClick = onCraft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (canCraft) "FORGE ($craftCost F)" else "NEED $craftCost F", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (canCraft) Color.Black else palette.mutedDim)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Vault & Fragment Forge

@Composable
internal fun RewardsVaultTabContent(
    state: PrototypeState,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    onRevealLoot: (LootReveal) -> Unit
) {
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val meta = state.folkloreMeta
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    var showRates by remember { mutableStateOf(false) }
    var forgeFilter by remember { mutableStateOf<RewardCategory?>(null) }

    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, palette.engravedBorder, FolkloreCardShape)
            .background(palette.stonePanel, FolkloreCardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                    Text("RELIC VAULT // EARNED ONLY", fontFamily = mono, fontSize = 9.sp, color = palette.slateAsh, fontWeight = FontWeight.Bold)
                }
                DotValue("${meta.pendingChests} CHESTS", fontSize = 22.sp, color = palette.ivoryText)
            }
            PixelSprite(atlas.chestLegendary, 42.dp)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .border(1.dp, palette.engravedBorder, FolklorePillShape)
                .background(Color.Black, FolklorePillShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IntroStat("FRAGMENTS", meta.cosmeticFragments.toString())
            IntroStat("UNLOCKED", "${meta.unlockedRewards.size}/${FolkloreCatalog.rewardCatalog.size}")
            IntroStat("PITY", "${meta.dryEpicPityCount}/30")
        }

        FolklorePrimaryPlayButton(
            label = if (meta.pendingChests > 0) "Open Relic Chest (${meta.pendingChests})" else "Claim Chest (120 Coins)",
            palette = palette,
            enabled = meta.pendingChests > 0 || state.coins >= 120,
            showPlayIcon = false,
            onClick = {
                val usingPending = meta.pendingChests > 0
                if (usingPending) meta.pendingChests-- else state.coins -= 120
                val reveal = FolkloreLootEngine.openRewardChest(meta, Random.Default, luckBonus = state.gameLuckRank * 0.08f)
                reveal.item.tamoCosmeticId?.let { if (it !in state.owned) state.owned.add(it) }
                meta.evaluateGameAchievements(
                    state.gameBestSeconds, state.gameBosses,
                    onCoinsGranted = { state.coins += it },
                    onTamoCosmeticGranted = { if (it !in state.owned) state.owned.add(it) }
                )
                state.touchFolkloreMeta()
                onRevealLoot(reveal)
            }
        )

        FolkloreActionButton(
            label = if (showRates) "HIDE DROP PROBABILITIES" else "VIEW EXACT DROP PROBABILITIES",
            palette = palette,
            modifier = Modifier.fillMaxWidth()
        ) {
            showRates = !showRates
            audio.play(SoundCue.ButtonClick)
        }

        if (showRates) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.engravedBorder, FolklorePillShape)
                    .background(Color.Black, FolklorePillShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("DISCLOSED DROP RATES", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                Rarity.entries.forEach { r ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(r.label, fontFamily = mono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = rarityColor(r))
                        Text("${r.dropChancePct}% · DUP +${r.fragmentValue}F", fontFamily = mono, fontSize = 10.sp, color = palette.slateAsh)
                    }
                }
                Text(
                    "Gentle pity guarantee: after 30 consecutive non-Epic+ opens, next chest guarantees Epic+. Zero combat advantage.",
                    fontSize = 11.sp,
                    color = palette.slateAsh
                )
            }
        }
    }

    NothingDotRule(leadRedDot = true)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("FRAGMENT FORGE // ${meta.cosmeticFragments}F", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
        Text("DIRECT CRAFT", fontFamily = mono, fontSize = 9.sp, color = palette.slateAsh)
    }

    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val cats = listOf<RewardCategory?>(null) + RewardCategory.entries
        cats.forEach { c ->
            val sel = forgeFilter == c
            Box(
                Modifier
                    .heightIn(min = 36.dp)
                    .clip(CircleShape)
                    .background(if (sel) palette.ivoryText else palette.stonePanel)
                    .border(1.dp, if (sel) palette.ivoryText else palette.engravedBorder, CircleShape)
                    .clickable { forgeFilter = c; audio.play(SoundCue.ButtonClick) }
                    .padding(horizontal = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text((c?.label ?: "All").uppercase(), fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.Black else palette.slateAsh)
            }
        }
    }

    val items = FolkloreCatalog.rewardCatalog.filter { forgeFilter == null || it.category == forgeFilter }
    Column(Modifier.fillMaxWidth()) {
        items.forEach { item ->
            val owned = item.id in meta.unlockedRewards
            val canCraft = !owned && meta.cosmeticFragments >= item.rarity.craftCost
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(FolklorePillShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBorder, FolklorePillShape),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = item.enemySkinId?.let { sId ->
                        FolkloreCatalog.skinsById[sId]?.let { atlas.spriteFor(it.enemy, it, false).a }
                    } ?: atlas.fragmentIcon
                    PixelSprite(bmp, 26.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.title, fontFamily = head, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        FolkloreRarityBadge(item.rarity)
                    }
                    Text("${item.category.label} · ${item.description}", fontSize = 11.sp, color = palette.slateAsh, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    Modifier
                        .sizeIn(minWidth = 68.dp, minHeight = 36.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                owned -> palette.stonePanel
                                canCraft -> palette.ivoryText
                                else -> Color.Black
                            }
                        )
                        .border(1.dp, if (owned) palette.engravedBright else if (canCraft) palette.ivoryText else palette.engravedBorder, CircleShape)
                        .clickable(enabled = canCraft) {
                            if (FolkloreLootEngine.craftReward(meta, item.id)) {
                                item.tamoCosmeticId?.let { if (it !in state.owned) state.owned.add(it) }
                                state.touchFolkloreMeta()
                                audio.play(SoundCue.ChestOpen)
                            }
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (owned) "OWNED" else "${item.rarity.craftCost}F",
                        fontFamily = mono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (owned) palette.ivoryText else if (canCraft) Color.Black else palette.mutedDim
                    )
                }
            }
            HorizontalDivider(color = palette.engravedBorder)
        }
    }
}

// ------------------------------------------------------------------ Monochromatic Wrapped Cosmetic Armory

@Composable
internal fun CosmeticLoadoutTabContent(
    state: PrototypeState,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    nav: Navigator
) {
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val meta = state.folkloreMeta
    val palette = folklorePaletteFor(state)
    val mono = LocalTamoType.current.mono

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("COSMETIC ARMORY // ZERO COMBAT ADVANTAGE", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh)
        NothingDotRule(leadRedDot = true)

        ArmorySlotGrid(
            title = "WEAPON SKIN",
            items = WeaponSkinId.entries.map { ws ->
                ArmoryGridItem(
                    label = ws.title,
                    rarity = ws.rarity,
                    unlocked = ws == WeaponSkinId.Default || "wskin:${ws.name}" in meta.unlockedRewards,
                    selected = meta.equippedWeaponSkin == ws,
                    onSelect = { meta.equippedWeaponSkin = ws; state.touchFolkloreMeta(); audio.play(SoundCue.ButtonClick) }
                )
            },
            palette = palette
        )

        ArmorySlotGrid(
            title = "PLAYER AURA",
            items = GameAuraId.entries.map { au ->
                ArmoryGridItem(
                    label = au.title,
                    rarity = au.rarity,
                    unlocked = au == GameAuraId.None || "aura:${au.name}" in meta.unlockedRewards,
                    selected = meta.equippedAura == au,
                    onSelect = { meta.equippedAura = au; state.touchFolkloreMeta(); audio.play(SoundCue.ButtonClick) }
                )
            },
            palette = palette
        )

        ArmorySlotGrid(
            title = "ENEMY DEATH EFFECT",
            items = DeathEffectId.entries.map { df ->
                ArmoryGridItem(
                    label = df.title,
                    rarity = df.rarity,
                    unlocked = df == DeathEffectId.SoulBurst || "dfx:${df.name}" in meta.unlockedRewards,
                    selected = meta.equippedDeathEffect == df,
                    onSelect = { meta.equippedDeathEffect = df; state.touchFolkloreMeta(); audio.play(SoundCue.ButtonClick) }
                )
            },
            palette = palette
        )

        ArmorySlotGrid(
            title = "VICTORY EFFECT",
            items = VictoryEffectId.entries.map { vf ->
                ArmoryGridItem(
                    label = vf.title,
                    rarity = vf.rarity,
                    unlocked = vf == VictoryEffectId.DawnRays || "vfx:${vf.name}" in meta.unlockedRewards,
                    selected = meta.equippedVictoryEffect == vf,
                    onSelect = { meta.equippedVictoryEffect = vf; state.touchFolkloreMeta(); audio.play(SoundCue.ButtonClick) }
                )
            },
            palette = palette
        )

        val titles = FolkloreCatalog.rewardCatalog.filter { it.category == RewardCategory.Title }
        ArmorySlotGrid(
            title = "EQUIPPED TITLE",
            items = listOf(
                ArmoryGridItem("None", Rarity.Common, unlocked = true, selected = meta.equippedTitle.isBlank()) {
                    meta.equippedTitle = ""; state.touchFolkloreMeta(); audio.play(SoundCue.ButtonClick)
                }
            ) + titles.map { t ->
                ArmoryGridItem(t.title, t.rarity, unlocked = t.id in meta.unlockedRewards, selected = meta.equippedTitle == (t.playerTitle ?: "")) {
                    meta.equippedTitle = t.playerTitle ?: ""; state.touchFolkloreMeta(); audio.play(SoundCue.ButtonClick)
                }
            },
            palette = palette
        )

        val badges = FolkloreCatalog.rewardCatalog.filter { it.category == RewardCategory.Badge }
        ArmorySlotGrid(
            title = "PROFILE BADGE",
            items = listOf(
                ArmoryGridItem("None", Rarity.Common, unlocked = true, selected = meta.equippedBadge.isBlank()) {
                    meta.equippedBadge = ""; state.touchFolkloreMeta(); audio.play(SoundCue.ButtonClick)
                }
            ) + badges.map { b ->
                ArmoryGridItem(b.title, b.rarity, unlocked = b.id in meta.unlockedRewards, selected = meta.equippedBadge == (b.badgeTitle ?: "")) {
                    meta.equippedBadge = b.badgeTitle ?: ""; state.touchFolkloreMeta(); audio.play(SoundCue.ButtonClick)
                }
            },
            palette = palette
        )
    }
}

private data class ArmoryGridItem(
    val label: String,
    val rarity: Rarity,
    val unlocked: Boolean,
    val selected: Boolean,
    val onSelect: () -> Unit
)

@Composable
private fun ArmorySlotGrid(title: String, items: List<ArmoryGridItem>, palette: FolklorePalette) {
    val mono = LocalTamoType.current.mono
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
        items.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { it ->
                    val rCol = rarityColor(it.rarity)
                    Row(
                        Modifier
                            .weight(1f)
                            .clip(FolklorePillShape)
                            .background(if (it.selected) palette.ivoryText else palette.stonePanel)
                            .border(
                                1.dp,
                                when {
                                    it.selected -> palette.ivoryText
                                    it.unlocked -> palette.engravedBright
                                    else -> palette.engravedBorder
                                },
                                FolklorePillShape
                            )
                            .clickable(enabled = it.unlocked, onClick = it.onSelect)
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                it.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (it.selected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    it.selected -> Color.Black
                                    it.unlocked -> palette.ivoryText
                                    else -> palette.mutedDim
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (!it.unlocked) "LOCKED · ${it.rarity.label}" else if (it.selected) "ACTIVE" else it.rarity.label,
                                fontFamily = mono,
                                fontSize = 8.5.sp,
                                color = if (it.selected) palette.dawnCrimson else if (it.unlocked) rCol else palette.mutedDim
                            )
                        }
                        if (!it.unlocked) Glyph("lock", Modifier.size(13.dp), palette.mutedDim)
                        else if (it.selected) Glyph("check", Modifier.size(14.dp), palette.dawnCrimson)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ------------------------------------------------------------------ Rarity-Scaled Reward Reveal Screen

@Composable
private fun RewardPreviewVisual(
    item: RewardItemDef,
    atlas: FolkloreAtlas,
    size: Dp
) {
    val col = when (item.rarity) {
        Rarity.Common -> Color.White
        else -> rarityColor(item.rarity)
    }
    val skin = item.enemySkinId?.let { FolkloreCatalog.skinsById[it] }
    if (skin != null) {
        PixelSprite(atlas.spriteFor(skin.enemy, skin, false).a, size)
    } else {
        when (item.category) {
            RewardCategory.WeaponSkin -> FolkloreWeaponGraphic(
                weapon = WeaponId.Balisong,
                evolved = item.rarity.ordinal >= Rarity.Epic.ordinal,
                size = size * 0.88f
            )
            RewardCategory.PlayerAura -> FolkloreSkillGraphic(
                skill = ActiveSkillId.AnitoSurge,
                size = size * 0.86f
            )
            RewardCategory.HeroCosmetic -> Glyph("shirt", Modifier.size(size * 0.68f), col)
            RewardCategory.DeathEffect -> Glyph("flame", Modifier.size(size * 0.68f), col)
            RewardCategory.VictoryEffect -> Glyph("trophy", Modifier.size(size * 0.68f), col)
            RewardCategory.Badge -> Glyph("award", Modifier.size(size * 0.68f), col)
            RewardCategory.Title -> Glyph("target", Modifier.size(size * 0.68f), col)
            RewardCategory.SpecialAnimation -> Glyph("bolt", Modifier.size(size * 0.68f), col)
            RewardCategory.EnemySkin -> PixelSprite(atlas.chestOpen, size)
        }
    }
}

@Composable
internal fun LootRevealOverlay(
    reveal: LootReveal,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    reducedMotion: Boolean,
    remainingChests: Int = 0,
    onOpenNext: (() -> Unit)? = null,
    onClose: () -> Unit
) {
    val r = reveal.rarity
    val rCol = when (r) {
        Rarity.Common -> Color.White
        Rarity.Uncommon -> UncommonGreen
        Rarity.Rare -> RareBlue
        Rarity.Epic -> EpicPurple
        Rarity.Legendary -> GoldC
    }
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val haptics = LocalHapticFeedback.current
    val densityPx = LocalDensity.current.density

    val winIndex = 27
    val stripItems = remember(reveal) {
        val rng = Random(reveal.item.id.hashCode() xor (r.ordinal * 4099) xor (reveal.fragmentsGranted * 131))
        val catalog = FolkloreCatalog.rewardCatalog
        val epics = FolkloreCatalog.rewardsByRarity(Rarity.Epic)
        val legendaries = FolkloreCatalog.rewardsByRarity(Rarity.Legendary)
        val rares = FolkloreCatalog.rewardsByRarity(Rarity.Rare)
        List(34) { idx ->
            when (idx) {
                winIndex -> reveal.item
                winIndex - 1 -> (if (r.ordinal >= Rarity.Epic.ordinal) legendaries else epics).ifEmpty { catalog }.let { it[rng.nextInt(it.size)] }
                winIndex + 1 -> (if (r == Rarity.Legendary) epics else rares).ifEmpty { catalog }.let { it[rng.nextInt(it.size)] }
                winIndex - 2, winIndex + 2 -> rares.ifEmpty { catalog }.let { it[rng.nextInt(it.size)] }
                else -> catalog[rng.nextInt(catalog.size)]
            }
        }
    }

    var stage by remember(reveal) { mutableIntStateOf(if (reducedMotion) 2 else 0) } // 0 = slam, 1 = roulette tape, 2 = climax
    var surgeActive by remember(reveal) { mutableStateOf(false) }
    var skipRequested by remember(reveal) { mutableStateOf(false) }
    var chestBounce by remember(reveal) { mutableFloatStateOf(if (reducedMotion) 1f else 1.38f) }
    var trauma by remember(reveal) { mutableFloatStateOf(0f) }
    var impactFlash by remember(reveal) { mutableFloatStateOf(0f) }
    var burstSec by remember(reveal) { mutableFloatStateOf(0f) }
    val scrollIndexAnim = remember(reveal) { Animatable(0f) }

    LaunchedEffect(reveal, stage) {
        var prevNs = 0L
        var sawEffect = false
        var idleFrames = 0
        while (idleFrames < 30) {
            withFrameNanos { ns ->
                if (prevNs != 0L) {
                    val dt = ((ns - prevNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    if (trauma > 0f) trauma = (trauma - dt * 2.5f).coerceAtLeast(0f)
                    if (impactFlash > 0f) impactFlash = (impactFlash - dt * 3.6f).coerceAtLeast(0f)
                    chestBounce += (1f - chestBounce) * min(1f, dt * 13f)
                    if (stage == 2 && burstSec < 2.8f) burstSec += dt
                }
                prevNs = ns
                val effectActive = trauma > 0.01f || impactFlash > 0.01f ||
                    abs(chestBounce - 1f) > 0.01f || (stage == 2 && burstSec < 2.8f)
                if (effectActive) {
                    sawEffect = true
                    idleFrames = 0
                } else if (sawEffect) {
                    idleFrames++
                }
            }
        }
    }

    fun playFinalClimax() {
        impactFlash = if (reducedMotion) 0f else if (r.ordinal >= Rarity.Epic.ordinal) 1.0f else 0.55f
        trauma = if (reducedMotion) 0f else when (r) {
            Rarity.Legendary -> 1.0f
            Rarity.Epic -> 0.72f
            Rarity.Rare -> 0.42f
            else -> 0.22f
        }
        chestBounce = 1.34f
        audio.play(
            when (r) {
                Rarity.Common -> SoundCue.RevealCommon
                Rarity.Uncommon -> SoundCue.RevealUncommon
                Rarity.Rare -> SoundCue.RevealRare
                Rarity.Epic -> SoundCue.RevealEpic
                Rarity.Legendary -> SoundCue.RevealLegendary
            }
        )
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    LaunchedEffect(reveal, skipRequested) {
        if (reducedMotion || skipRequested) {
            stage = 2
            scrollIndexAnim.snapTo(winIndex.toFloat())
            surgeActive = r.ordinal >= Rarity.Rare.ordinal || reveal.pityTriggered
            playFinalClimax()
            return@LaunchedEffect
        }

        // Stage 0: Chest Drop Slam & Tremor
        stage = 0
        chestBounce = 1.42f
        trauma = 0.50f
        audio.play(SoundCue.ChestShake)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        delay(210L)
        audio.play(SoundCue.ChestShake)
        trauma = 0.62f
        delay(180L)

        // Stage 1: Roulette Tape Spin with Ascending Ticks & Tier Escalation Surge
        stage = 1
        val spinDurationMs = when (r) {
            Rarity.Legendary -> 2400
            Rarity.Epic -> 2050
            Rarity.Rare -> 1750
            Rarity.Uncommon -> 1450
            Rarity.Common -> 1250
        }
        var lastCrossed = -1
        var firedSurge = false
        val targetPosition = if (r.ordinal >= Rarity.Rare.ordinal || reveal.pityTriggered) {
            (winIndex - 0.52f) // Near-miss edge tease before last-moment nudge onto winner!
        } else {
            winIndex.toFloat()
        }

        scrollIndexAnim.animateTo(
            targetValue = targetPosition,
            animationSpec = tween(durationMillis = spinDurationMs, easing = CubicBezierEasing(0.08f, 0.90f, 0.16f, 1.0f))
        ) {
            val crossed = floor(value).toInt()
            if (crossed > lastCrossed) {
                lastCrossed = crossed
                audio.play(SoundCue.ChestTick)
                if (crossed >= winIndex - 6) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
            if (!firedSurge && value >= winIndex - 4f && (r.ordinal >= Rarity.Rare.ordinal || reveal.pityTriggered)) {
                firedSurge = true
                surgeActive = true
                audio.play(SoundCue.ChestEscalate)
            }
        }

        if (targetPosition < winIndex.toFloat()) {
            // Megabonk casino last-moment edge slip directly onto jackpot tile!
            delay(160L)
            audio.play(SoundCue.ChestCoinTick)
            trauma = 0.45f
            scrollIndexAnim.animateTo(
                targetValue = winIndex.toFloat(),
                animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing)
            )
            delay(130L)
        } else {
            delay(140L)
        }

        // Stage 2: Jackpot Climax
        stage = 2
        playFinalClimax()
    }

    val shakeIntensity = if (!reducedMotion) trauma * trauma * 10f else 0f
    val shakeX = sin(burstSec * 50f + chestBounce * 18f) * shakeIntensity
    val shakeY = cos(burstSec * 41f + chestBounce * 14f) * shakeIntensity * 0.7f
    val stageColor = if (stage < 2 && !surgeActive) Color.White else rCol
    val activeTierHighlight = when {
        stage == 2 -> r
        surgeActive -> r
        else -> {
            val idx = floor(scrollIndexAnim.value).toInt().coerceIn(0, stripItems.lastIndex)
            stripItems[idx].rarity
        }
    }

    val collectionLocation = when (reveal.item.category) {
        RewardCategory.EnemySkin -> "Bestiary -> Skins"
        RewardCategory.HeroCosmetic -> "Profile -> TAMO Wardrobe"
        else -> "Profile -> Armory -> ${reveal.item.category.label}"
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.96f))
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } },
        contentAlignment = Alignment.Center
    ) {
        TreasureJackpotStageCanvas(
            rarity = if (stage == 2) r else activeTierHighlight,
            accentColor = stageColor,
            burstActive = stage == 2,
            burstProgressSec = burstSec,
            impactFlash = impactFlash,
            reducedMotion = reducedMotion,
            seedKey = reveal.item.id.hashCode() xor reveal.fragmentsGranted,
            originYFraction = 0.40f,
            modifier = Modifier.fillMaxSize()
        )

        val revealPalette = remember { FolklorePalette() }
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .graphicsLayer {
                    translationX = shakeX * densityPx
                    translationY = shakeY * densityPx
                }
                .padding(horizontal = 20.dp, vertical = 22.dp)
                .clip(FolkloreCardShape)
                .background(revealPalette.stonePanel.copy(alpha = 0.96f))
                .border(
                    if (stage == 2 && r.ordinal >= Rarity.Epic.ordinal) 2.dp else 1.2.dp,
                    if (stage == 0) revealPalette.engravedBorder else stageColor,
                    FolkloreCardShape
                )
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (stage == 0) {
                Box(
                    Modifier
                        .size(92.dp)
                        .graphicsLayer {
                            scaleX = chestBounce
                            scaleY = chestBounce
                        },
                    contentAlignment = Alignment.Center
                ) {
                    PixelSprite(atlas.chestLegendary, 78.dp)
                }
                DotValue("OPENING RELIC...", fontSize = 20.sp, color = Color.White)
                Text("SPINNING FORTUNE REEL", fontFamily = mono, fontSize = 10.sp, color = revealPalette.slateAsh, letterSpacing = 1.sp)
            } else if (stage == 1) {
                // Stage 1: Gambling Roulette Strip under Crimson Selector Needle
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(1.dp, if (surgeActive) rCol else revealPalette.engravedBright, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (surgeActive) revealPalette.dawnCrimson else Color.White))
                    Text(
                        if (surgeActive) "OVERDRIVE SURGE DETECTED!!" else "ROULETTE SPINNING...",
                        fontFamily = mono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (surgeActive) rCol else Color.White,
                        letterSpacing = 1.sp
                    )
                }

                // Horizontal Casino Roulette Frame (only renders visible cards near needle; zero wrapping)
                BoxWithConstraints(
                    Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                        .clip(FolkloreCardShape)
                        .background(Color.Black)
                        .border(1.5.dp, if (surgeActive) rCol else revealPalette.engravedBright, FolkloreCardShape)
                ) {
                    val viewportW = maxWidth
                    val cardW = 76.dp
                    val gap = 8.dp
                    val stepPx = (cardW + gap).value * densityPx
                    val centerOffsetPx = ((viewportW - cardW) * 0.5f).value * densityPx
                    val currentPos = scrollIndexAnim.value
                    val minVisible = (floor(currentPos).toInt() - 3).coerceAtLeast(0)
                    val maxVisible = (floor(currentPos).toInt() + 4).coerceAtMost(stripItems.lastIndex)

                    for (cardIdx in minVisible..maxVisible) {
                        key(cardIdx) {
                            val cardItem = stripItems[cardIdx]
                            val cCol = when (cardItem.rarity) {
                                Rarity.Common -> Color.White
                                else -> rarityColor(cardItem.rarity)
                            }
                            val cardX = centerOffsetPx + (cardIdx - currentPos) * stepPx
                            Column(
                                Modifier
                                    .align(Alignment.CenterStart)
                                    .graphicsLayer { translationX = cardX }
                                    .width(cardW)
                                    .height(90.dp)
                                    .clip(FolklorePillShape)
                                    .background(Color(0xFF101014))
                                    .border(
                                        if (cardItem.rarity.ordinal >= Rarity.Epic.ordinal) 1.5.dp else 1.dp,
                                        cCol.copy(alpha = if (cardItem.rarity == Rarity.Common) 0.45f else 0.90f),
                                        FolklorePillShape
                                    )
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                                    RewardPreviewVisual(cardItem, atlas, 46.dp)
                                }
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(cCol)
                                )
                            }
                        }
                    }

                    // Center Crimson Selector Needle + Top/Bottom Caps
                    Box(
                        Modifier
                            .align(Alignment.Center)
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .background(revealPalette.dawnCrimson)
                    )
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(revealPalette.dawnCrimson)
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(revealPalette.dawnCrimson)
                    )
                }

                // Live Rarity Escalation Ladder
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Rarity.entries.forEach { ladderR ->
                        val lit = activeTierHighlight.ordinal >= ladderR.ordinal
                        val lCol = if (ladderR == Rarity.Common) Color.White else rarityColor(ladderR)
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (lit) lCol.copy(alpha = 0.22f) else Color.Black)
                                .border(1.dp, if (lit) lCol else revealPalette.engravedBorder, CircleShape)
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                ladderR.label.take(3),
                                fontFamily = mono,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (lit) lCol else revealPalette.mutedDim
                            )
                        }
                    }
                }

                FolkloreActionButton("SLAM OPEN >>", revealPalette, modifier = Modifier.fillMaxWidth()) {
                    audio.play(SoundCue.ButtonClick)
                    skipRequested = true
                }
            } else {
                // Stage 2: Climax Presentation
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(1.dp, if (r == Rarity.Legendary) revealPalette.dawnCrimson else rCol, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (r == Rarity.Legendary) revealPalette.dawnCrimson else rCol))
                    Text(
                        when (r) {
                            Rarity.Legendary -> "LEGENDARY JACKPOT!!"
                            Rarity.Epic -> "EPIC TREASURE!!"
                            Rarity.Rare -> "RARE DISCOVERY"
                            Rarity.Uncommon -> "UNCOMMON REWARD"
                            Rarity.Common -> "COMMON REWARD"
                        },
                        fontFamily = mono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (r == Rarity.Legendary) GoldC else rCol,
                        letterSpacing = 1.sp
                    )
                }

                Box(
                    Modifier
                        .size(112.dp)
                        .graphicsLayer {
                            scaleX = chestBounce
                            scaleY = chestBounce
                        }
                        .clip(FolkloreCardShape)
                        .background(Color.Black)
                        .border(if (r.ordinal >= Rarity.Epic.ordinal) 2.dp else 1.2.dp, rCol.copy(alpha = 0.85f), FolkloreCardShape),
                    contentAlignment = Alignment.Center
                ) {
                    RewardPreviewVisual(reveal.item, atlas, 78.dp)
                }

                DotValue(
                    reveal.item.title.uppercase(),
                    fontSize = if (r == Rarity.Legendary) 21.sp else 18.5.sp,
                    color = if (r == Rarity.Legendary) GoldC else Color.White
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FolkloreRarityBadge(r)
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(1.dp, if (!reveal.isDuplicate) Color.White else revealPalette.engravedBorder, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            if (!reveal.isDuplicate) "NEW UNLOCK" else "DUPLICATE -> +${reveal.fragmentsGranted}F",
                            fontFamily = mono,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!reveal.isDuplicate) Color.White else rCol
                        )
                    }
                }

                Text(reveal.item.description, fontSize = 13.sp, lineHeight = 19.sp, color = revealPalette.slateAsh, textAlign = TextAlign.Center)
                Text("STORED // ${collectionLocation.uppercase()}", fontFamily = mono, fontSize = 9.5.sp, color = revealPalette.slateAsh)

                if (reveal.pityTriggered) {
                    Text("PITY SAFEGUARD ACTIVE (30/30)", fontFamily = mono, fontSize = 9.5.sp, color = GoldC)
                }

                Spacer(Modifier.height(4.dp))

                if (remainingChests > 0 && onOpenNext != null) {
                    FolklorePrimaryPlayButton(
                        label = "OPEN NEXT CHEST ($remainingChests LEFT)",
                        palette = revealPalette,
                        showPlayIcon = false,
                        onClick = {
                            audio.play(SoundCue.ButtonClick)
                            onOpenNext()
                        }
                    )
                    FolkloreActionButton(
                        label = "CONTINUE",
                        palette = revealPalette,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            audio.play(SoundCue.ButtonClick)
                            onClose()
                        }
                    )
                } else if (r == Rarity.Legendary) {
                    FolklorePrimaryPlayButton(
                        label = "Continue",
                        palette = revealPalette,
                        showPlayIcon = false,
                        onClick = onClose
                    )
                } else {
                    FolkloreActionButton(
                        label = "CONTINUE",
                        palette = revealPalette,
                        inverted = true,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onClose
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Monochromatic Achievements List

@Composable
internal fun FolkloreAchievementsScreen(
    state: PrototypeState,
    audio: FolkloreAudioController,
    palette: FolklorePalette
) {
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val meta = state.folkloreMeta
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    var catFilter by remember { mutableStateOf<GameAchievementCategory?>(null) }
    var statusFilter by remember { mutableStateOf("All") }

    val unlockedCount = meta.unlockedGameAchievements.size
    val totalCount = GameAchievementCatalog.size

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        FolkloreTabHeader(
            title = "Feats & Milestones",
            kicker = "TAMO // ACHIEVEMENTS",
            palette = palette,
            trailing = {
                DotValue("${unlockedCount.toString().padStart(2, '0')}/$totalCount", fontSize = 18.sp, color = palette.ivoryText)
            }
        )

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NothingFlatMeter(
                fraction = (unlockedCount.toFloat() / totalCount.coerceAtLeast(1)).coerceIn(0f, 1f),
                fillColor = palette.dawnCrimson,
                trackColor = palette.engravedBorder,
                height = 3.dp
            )

        // Status filter strip (monochrome)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Unlocked", "In Progress", "Locked").forEach { st ->
                val sel = statusFilter == st
                Box(
                    Modifier
                        .heightIn(min = 36.dp)
                        .clip(CircleShape)
                        .background(if (sel) palette.ivoryText else palette.stonePanel)
                        .border(1.dp, if (sel) palette.ivoryText else palette.engravedBorder, CircleShape)
                        .clickable { statusFilter = st; audio.play(SoundCue.ButtonClick) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(st.uppercase(), fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.Black else palette.slateAsh)
                }
            }
        }

        // Category strip
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val cats = listOf<GameAchievementCategory?>(null) + GameAchievementCategory.entries
            cats.forEach { c ->
                val sel = catFilter == c
                Box(
                    Modifier
                        .heightIn(min = 36.dp)
                        .clip(CircleShape)
                        .background(if (sel) palette.stoneRaised else Color.Black)
                        .border(1.dp, if (sel) palette.dawnCrimson else palette.engravedBorder, CircleShape)
                        .clickable { catFilter = c; audio.play(SoundCue.ButtonClick) }
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text((c?.label ?: "All").uppercase(), fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (sel) palette.ivoryText else palette.slateAsh)
                }
            }
        }

        NothingDotRule(leadRedDot = true)

        val list = GameAchievementCatalog.filter { def ->
            val catOk = catFilter == null || def.category == catFilter
            val done = def.id in meta.unlockedGameAchievements
            val (cur, _) = meta.gameAchievementProgress(def, state.gameBestSeconds, state.gameBosses)
            val statusOk = when (statusFilter) {
                "Unlocked" -> done
                "In Progress" -> !done && cur > 0
                "Locked" -> !done && cur == 0
                else -> true
            }
            catOk && statusOk
        }

        if (list.isEmpty()) {
            Text("NO ACHIEVEMENTS MATCH CURRENT FILTER.", fontFamily = mono, fontSize = 11.sp, color = palette.slateAsh, modifier = Modifier.padding(vertical = 20.dp))
        } else {
            Column(Modifier.fillMaxWidth()) {
                list.forEach { def ->
                    val done = def.id in meta.unlockedGameAchievements
                    val (cur, tgt) = meta.gameAchievementProgress(def, state.gameBestSeconds, state.gameBosses)
                    val rewardColor = rarityColor(def.rarity)
                    val rewardName = def.rewardItemId?.let { FolkloreCatalog.rewardsById[it]?.title }
                    val iconName = when (def.category) {
                        GameAchievementCategory.Survival -> "clock"
                        GameAchievementCategory.Combat -> "flame"
                        GameAchievementCategory.Bosses -> "trophy"
                        GameAchievementCategory.Collection -> "book"
                        GameAchievementCategory.Challenge -> "bolt"
                        GameAchievementCategory.Exploration -> "map"
                    }

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(FolklorePillShape)
                                .background(if (done) palette.stonePanel else Color.Black)
                                .border(1.dp, if (done) palette.ivoryText else palette.engravedBorder, FolklorePillShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Glyph(iconName, Modifier.size(18.dp), if (done) palette.ivoryText else palette.mutedDim)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (done) Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                                    Text(def.title, fontFamily = head, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = if (done) palette.ivoryText else palette.slateAsh, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                // Monochromatic screen with rarity color scoped ONLY to the rarity identity tag
                                FolkloreRarityBadge(def.rarity, if (done) "COMPLETED" else def.rarity.label, useRarityColor = true)
                            }
                            Text(def.description, fontSize = if (palette.highReadability) 12.5.sp else 11.5.sp, color = palette.slateAsh)
                            NothingFlatMeter(
                                fraction = if (done) 1f else (cur.toFloat() / tgt).coerceIn(0f, 1f),
                                fillColor = if (done) palette.ivoryText else palette.dawnCrimson,
                                trackColor = palette.engravedBorder,
                                height = 2.dp
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("$cur / $tgt", fontFamily = mono, fontSize = 9.5.sp, color = palette.mutedDim)
                                Text(
                                    "+${def.rewardFragments}F · +${def.rewardCoins}c" + (rewardName?.let { " · $it" } ?: ""),
                                    fontFamily = mono,
                                    fontSize = 9.5.sp,
                                    color = rewardColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = palette.engravedBorder, thickness = 1.dp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        }
    }
}

// ------------------------------------------------------------------ Boss Compendium Tab

@Composable
internal fun BossCompendiumTabContent(
    state: PrototypeState,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    palette: FolklorePalette = folklorePaletteFor(state)
) {
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val meta = state.folkloreMeta
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    var inspectBoss by remember { mutableStateOf(EnemyType.Bakunawa) }

    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        EnemyType.majorBosses.forEach { b ->
            val sel = inspectBoss == b
            Box(
                Modifier
                    .heightIn(min = 36.dp)
                    .clip(CircleShape)
                    .background(if (sel) palette.ivoryText else palette.stonePanel)
                    .border(1.dp, if (sel) palette.ivoryText else palette.engravedBorder, CircleShape)
                    .clickable { inspectBoss = b; audio.play(SoundCue.ButtonClick) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(b.title.uppercase(), fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.Black else palette.slateAsh)
            }
        }
    }

    val boss = inspectBoss
    val kills = meta.bossDefeats[boss] ?: 0
    val bossSkin = meta.activeSkinFor(boss)
    val guide = bossCombatGuide(boss)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                    Text("MAJOR BOSS // ${boss.eliteTitle.uppercase()}", fontFamily = mono, fontSize = 9.5.sp, color = palette.slateAsh, fontWeight = FontWeight.Bold)
                }
                Text(boss.title, fontFamily = head, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
            }
            Text("SLAIN: $kills", fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
        }

        Creature3DInspector(type = boss, skin = bossSkin, atlas = atlas, locked = false)

        Text(boss.lore, fontSize = 13.sp, lineHeight = 19.sp, color = palette.slateAsh)

        Row(
            Modifier
                .fillMaxWidth()
                .border(1.dp, palette.engravedBorder, FolklorePillShape)
                .background(palette.stonePanel, FolklorePillShape)
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IntroStat("BASE HP", boss.hp.toInt().toString())
            IntroStat("DMG", boss.damage.toInt().toString())
            IntroStat("SPEED", boss.speed.toInt().toString())
            IntroStat("ARENA", boss.habitat.substringBefore(" "))
        }

        NothingDotRule(leadRedDot = true)
        Text("COMBAT TELEGRAPHS & PHASES", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
        Column(Modifier.fillMaxWidth()) {
            guide.forEach { (phaseTitle, detail) ->
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(phaseTitle, fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.dawnCrimson)
                    Text(detail, fontSize = 12.sp, color = palette.slateAsh)
                }
                HorizontalDivider(color = palette.engravedBorder)
            }
        }
    }
}

private fun bossCombatGuide(boss: EnemyType): List<Pair<String, String>> = when (boss) {
    EnemyType.Bakunawa -> listOf(
        "PHASE I · MOON-EATER" to "Fires radial blood-moon orb barrages and telegraphed red Lunar Strike circles.",
        "PHASE II (<55% HP) · BLOOD ECLIPSE" to "Enrages sky crimson, triples strike circles, and performs rapid dashed lunges."
    )
    EnemyType.MariaMakiling -> listOf(
        "PHASE I · MOUNTAIN GUARDIAN" to "Raises telegraphed thorny vine snares on the ground and summons Engkanto spirits.",
        "PHASE II (<55% HP) · FOREST TEMPEST" to "Unleashes wider 7-petal arcane volleys and rapid overlapping thorn hazards."
    )
    EnemyType.SarimanokGuardian -> listOf(
        "PHASE I · SKY SOVEREIGN" to "Telegraphs golden aerial dive lanes across the arena and fires rainbow feather rings.",
        "PHASE II (<55% HP) · SOLAR PLUME" to "Chains high-speed aerial charges immediately following 12-feather bursts."
    )
    EnemyType.ApolakiTrial -> listOf(
        "PHASE I · WARLORD'S TEST" to "Projects dual rotating cross-sunbeam laser telegraphs before igniting solar beams.",
        "PHASE II (<55% HP) · SOLAR OVERDRIVE" to "Fires 4-way cross-sunbeams, rapid target flares, and fiery spear dashes."
    )
    EnemyType.AncientAswang -> listOf(
        "PHASE I · STALKER BEAST" to "Alternates fierce beast dashes with wide 5-claw shadow bolt arcs.",
        "PHASE II (<55% HP) · WINGED HORROR" to "Summons lesser Aswang packmates and rains twin lunar strikes.",
        "PHASE III (<28% HP) · ECLIPSE PHANTOM" to "Telegraphs crimson destination sigils to teleport-ambush with radial blood novas."
    )
    else -> emptyList()
}

// ------------------------------------------------------------------ Nothing OS 4-Section Settings Screen

@Composable
internal fun FolkloreSettingsScreen(
    state: PrototypeState,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    onBack: () -> Unit
) {
    val mono = LocalTamoType.current.mono
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    var cat by remember { mutableIntStateOf(0) } // 0 AUDIO, 1 DISPLAY, 2 GAMEPLAY, 3 ACCESS
    var showSupportDialog by remember { mutableStateOf(false) }
    var supportBanner by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(Color.Black)) {
        FolkloreSubHeader(
            title = "Settings",
            kicker = "AUDIO · DISPLAY · GAMEPLAY · ACCESSIBILITY",
            palette = palette,
            onBack = onBack
        )

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("AUDIO" to 0, "DISPLAY" to 1, "GAMEPLAY" to 2, "ACCESS" to 3).forEach { (label, id) ->
                val sel = cat == id
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .background(if (sel) palette.ivoryText else palette.stonePanel)
                        .border(1.dp, if (sel) palette.ivoryText else palette.engravedBorder, CircleShape)
                        .clickable { cat = id; audio.play(SoundCue.ButtonClick) }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.Black else palette.slateAsh, maxLines = 1, softWrap = false)
                }
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (cat) {
                0 -> {
                    Text("01 // AUDIO & HAPTICS", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh, modifier = Modifier.padding(top = 4.dp))
                    FolkloreToggleRow(
                        title = "Mute All Game Audio",
                        subtitle = "Silences music, combat SFX & ceremonial cues.",
                        checked = state.gameMuted || !state.sound,
                        palette = palette
                    ) {
                        state.gameMuted = !state.gameMuted
                        if (!state.gameMuted) audio.play(SoundCue.ButtonClick)
                    }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreSliderRow("Master Volume", state.gameMasterVol, palette = palette) { state.gameMasterVol = it }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreSliderRow("Music", state.gameMusicVol, palette = palette) { state.gameMusicVol = it }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreSliderRow("Sound Effects", state.gameSfxVol, palette = palette) { state.gameSfxVol = it; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreSliderRow("Fanfare & Cues", state.gameVoiceVol, palette = palette) { state.gameVoiceVol = it; audio.play(SoundCue.BossRoar) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreToggleRow(
                        title = "Vibration",
                        subtitle = "Haptic pulse on impact, level-up & chest reveal.",
                        checked = state.gameVibration && state.haptics,
                        palette = palette
                    ) { state.gameVibration = !state.gameVibration; audio.play(SoundCue.ButtonClick) }
                }

                1 -> {
                    Text("02 // DISPLAY & VISUALS", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh, modifier = Modifier.padding(top = 4.dp))
                    FolkloreSegmentedRow(
                        title = "Graphics Quality",
                        options = listOf("Low" to 0, "Medium" to 1, "High" to 2),
                        selected = state.gameGraphicsQuality,
                        palette = palette
                    ) { state.gameGraphicsQuality = it; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreSegmentedRow(
                        title = "Visual Effects",
                        options = listOf("Low" to 0, "Medium" to 1, "High" to 2),
                        selected = state.gameVfxQuality,
                        palette = palette
                    ) { state.gameVfxQuality = it; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreToggleRow(
                        title = "Screen Shake",
                        subtitle = "Camera impact trauma on critical strikes & boss slams.",
                        checked = state.gameScreenShake,
                        palette = palette
                    ) { state.gameScreenShake = !state.gameScreenShake; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreToggleRow(
                        title = "Damage Numbers",
                        subtitle = "Display numerical damage & healing ticks on hit.",
                        checked = state.gameDamageNumbers,
                        palette = palette
                    ) { state.gameDamageNumbers = !state.gameDamageNumbers; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreToggleRow(
                        title = "Battery Performance Mode",
                        subtitle = "Reduces ambient particles for steady frame timing.",
                        checked = state.gamePerformanceMode,
                        palette = palette
                    ) { state.gamePerformanceMode = !state.gamePerformanceMode; audio.play(SoundCue.ButtonClick) }
                }

                2 -> {
                    Text("03 // GAMEPLAY & CONTROLS", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh, modifier = Modifier.padding(top = 4.dp))
                    FolkloreToggleRow(
                        title = "Auto-Pause",
                        subtitle = "Automatically pauses run when app leaves foreground.",
                        checked = state.gameAutoPause,
                        palette = palette
                    ) { state.gameAutoPause = !state.gameAutoPause; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreSliderRow(
                        title = "Control Sensitivity",
                        value = state.gameTouchSensitivity,
                        minVal = 0.6f,
                        maxVal = 1.6f,
                        step = 0.1f,
                        palette = palette,
                        valueFormatter = { "${(it * 100).roundToInt()}%" }
                    ) { state.gameTouchSensitivity = it }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreToggleRow(
                        title = "Gameplay Assistance",
                        subtitle = "Adds +18% Diwa & Coin pickup magnetism comfort.",
                        checked = state.gameAimAssist,
                        palette = palette
                    ) { state.gameAimAssist = !state.gameAimAssist; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreSegmentedRow(
                        title = "Stick Mode",
                        options = listOf("Floating" to 0, "Anchored" to 1),
                        selected = state.gameControlLayout,
                        palette = palette
                    ) { state.gameControlLayout = it; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreSegmentedRow(
                        title = "HUD Scale",
                        options = listOf("Compact" to 0, "Standard" to 1, "Large" to 2),
                        selected = state.gameButtonSize,
                        palette = palette
                    ) { state.gameButtonSize = it; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreToggleRow(
                        title = "Off-Screen Threat Indicators",
                        subtitle = "Edge markers for Bosses, Elites & Relic Chests.",
                        checked = state.gameDamageIndicators,
                        palette = palette
                    ) { state.gameDamageIndicators = !state.gameDamageIndicators; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreToggleRow(
                        title = "Floating Number Drift",
                        subtitle = "Animates hit numbers upward (off = crisp static).",
                        checked = state.gameFloatingDamage,
                        palette = palette
                    ) { state.gameFloatingDamage = !state.gameFloatingDamage; audio.play(SoundCue.ButtonClick) }
                }

                3 -> {
                    Text("04 // ACCESSIBILITY", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh, modifier = Modifier.padding(top = 4.dp))
                    FolkloreToggleRow(
                        title = "Reduced Motion",
                        subtitle = "Disables idle animation, camera shake & screen flashes.",
                        checked = state.reducedMotion,
                        palette = palette
                    ) { state.reducedMotion = !state.reducedMotion; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreToggleRow(
                        title = "Readability",
                        subtitle = "Enlarges menu/HUD text & strengthens border contrast.",
                        checked = state.gameHighReadability,
                        palette = palette
                    ) { state.gameHighReadability = !state.gameHighReadability; audio.play(SoundCue.ButtonClick) }
                    HorizontalDivider(color = palette.engravedBorder)
                    FolkloreSegmentedRow(
                        title = "Color Accessibility",
                        options = listOf("Standard" to 0, "Deutan" to 1, "Protan" to 2, "Tritan" to 3),
                        selected = state.gameColorMode,
                        palette = palette
                    ) { state.gameColorMode = it; audio.play(SoundCue.ButtonClick) }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = palette.engravedBorder)
            Text(
                "05 // FEEDBACK & TAMO WEBSITE",
                fontFamily = mono,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.slateAsh,
                modifier = Modifier.padding(top = 6.dp)
            )
            if (supportBanner.isNotBlank()) {
                Text(supportBanner, fontFamily = mono, fontSize = 10.sp, color = palette.dawnCrimson)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FolkloreActionButton(
                    label = "FEEDBACK",
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    accent = palette.dawnCrimson
                ) {
                    audio.play(SoundCue.ButtonClick)
                    showSupportDialog = true
                }
                FolkloreActionButton(
                    label = "WEBSITE",
                    palette = palette,
                    modifier = Modifier.weight(1f)
                ) {
                    audio.play(SoundCue.ButtonClick)
                    launchTamoWebsite(uriHandler, clipboard) { supportBanner = it }
                }
            }

            Spacer(Modifier.height(6.dp))
            FolkloreActionButton("RESTORE DEFAULT SETTINGS", palette, modifier = Modifier.fillMaxWidth()) {
                state.gameMasterVol = 1.0f; state.gameMusicVol = 0.75f; state.gameSfxVol = 0.85f; state.gameVoiceVol = 0.90f; state.gameMuted = false
                state.gameGraphicsQuality = 2; state.gameVfxQuality = 2; state.gameScreenShake = true; state.gameDamageNumbers = true; state.gamePerformanceMode = false
                state.gameAutoPause = true; state.gameDamageIndicators = true; state.gameFloatingDamage = true; state.gameAimAssist = true
                state.gameTouchSensitivity = 1.0f; state.gameControlLayout = 0; state.gameButtonSize = 1; state.gameVibration = true
                state.gameHighReadability = false; state.gameColorMode = 0
                audio.play(SoundCue.ButtonClick)
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showSupportDialog) {
        TamoFeedbackWebsiteDialog(
            darkSurface = true,
            appArea = "TAMO GAME",
            onOpenFeedbackForm = null,
            onOpenAbout = null,
            onNotify = { supportBanner = it },
            onDismiss = { showSupportDialog = false }
        )
    }
}
