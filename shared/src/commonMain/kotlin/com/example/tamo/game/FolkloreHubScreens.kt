package com.example.tamo.game

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tamo.ui.*
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Nothing OS-inspired 9:16 Portrait Hub Screens for Bukang-Liwayway:
 * 1. FolkloreHomeMenu (Minimalist monochrome layout focused on character + red PLAY CTA)
 * 2. FolkloreModeSelectScreen (Editorial list with thin dividers & restrained telemetry)
 * 3. FolkloreCharacterSelectScreen (Large character stage on pure #000000 with prev/next arrows)
 * 4. FolkloreProfileScreen (Monochrome career metrics, Shrine Blessings, Armory & Grimoire)
 */

@Composable
internal fun FolkloreHomeMenu(
    state: PrototypeState,
    atlas: FolkloreAtlas,
    starter: WeaponId,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenModes: () -> Unit,
    onOpenCharacters: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenWardrobe: () -> Unit,
    onOpenVault: () -> Unit,
    onExit: () -> Unit,
    onStart: () -> Unit
) {
    val meta = state.folkloreMeta
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val idleOk = !state.reducedMotion && !state.gamePerformanceMode
    val dailyHash = remember { localDay().hashCode() and 0x7FFFFFFF }
    val effectiveRealm = if (meta.selectedMode == GameMode.DailyChallenge) {
        RealmTheme.entries[dailyHash % RealmTheme.entries.size]
    } else meta.selectedRealm

    val pulsePhase by if (!idleOk) remember { mutableFloatStateOf(0f) } else {
        rememberInfiniteTransition(label = "hero_pulse").animateFloat(
            initialValue = 0f,
            targetValue = 6.283185f,
            animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing)),
            label = "phase"
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. TOP BAR: Minimalist <- TAMO + TAMO GAME identity | Level + Profile icon + Settings icon
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val exitInteraction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .size(42.dp)
                        .tamoPressScale(exitInteraction)
                        .clip(CircleShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBorder, CircleShape)
                        .clickable(interactionSource = exitInteraction, indication = LocalIndication.current, role = Role.Button, onClick = onExit),
                    contentAlignment = Alignment.Center
                ) {
                    Glyph("back", Modifier.size(16.dp), palette.ivoryText)
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                        Text("TAMO GAME", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, color = palette.ivoryText)
                    }
                    Text(
                        "EXIT TO TAMO · LV ${state.level.toString().padStart(2, '0')}",
                        fontFamily = mono,
                        fontSize = 9.sp,
                        color = palette.slateAsh
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBorder, CircleShape)
                        .clickable {
                            audio.play(SoundCue.ButtonClick)
                            onOpenShop()
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${state.coins}c", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                }
                val profInteraction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .size(42.dp)
                        .tamoPressScale(profInteraction)
                        .clip(CircleShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBorder, CircleShape)
                        .clickable(interactionSource = profInteraction, indication = LocalIndication.current, role = Role.Button) {
                            audio.play(SoundCue.ButtonClick)
                            onOpenProfile()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Glyph("profile", Modifier.size(17.dp), palette.ivoryText)
                }
                val gearInteraction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .size(42.dp)
                        .tamoPressScale(gearInteraction)
                        .clip(CircleShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBorder, CircleShape)
                        .clickable(interactionSource = gearInteraction, indication = LocalIndication.current, role = Role.Button) {
                            audio.play(SoundCue.ButtonClick)
                            onOpenSettings()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Glyph("settings", Modifier.size(17.dp), palette.ivoryText)
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // 2. CENTER: Large animated character on open black canvas + crisp typographic identity (zero card clutter)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "PHILIPPINE MYTHICAL SURVIVAL",
                fontFamily = mono,
                fontSize = 9.5.sp,
                letterSpacing = 1.6.sp,
                color = palette.slateAsh
            )
            Spacer(Modifier.height(4.dp))
            DotValue("BUKANG-LIWAYWAY", fontSize = 25.sp, color = palette.ivoryText)

            Spacer(Modifier.height(10.dp))

            val charInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clickable(interactionSource = charInteraction, indication = null, role = Role.Button) {
                        audio.play(SoundCue.ButtonClick)
                        onOpenCharacters()
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                FolkloreCrestPedestal(
                    accent = palette.dawnCrimson,
                    pulsePhase = pulsePhase,
                    modifier = Modifier.width(244.dp).height(90.dp).align(Alignment.BottomCenter)
                )
                Box(Modifier.padding(bottom = 26.dp)) {
                    Avatar(state.appearance, 148.dp, idle = idleOk)
                }
            }

            Spacer(Modifier.height(8.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            audio.play(SoundCue.ButtonClick)
                            onOpenCharacters()
                        }
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    FolkloreWeaponGraphic(weapon = starter, size = 20.dp)
                    Text(
                        starter.title.uppercase(),
                        fontFamily = head,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = palette.ivoryText
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.stonePanel.copy(alpha = 0.85f))
                        .border(1.dp, palette.engravedBorder, CircleShape)
                        .clickable {
                            audio.play(SoundCue.ButtonClick)
                            onOpenCharacters()
                        }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FolkloreSkillGraphic(skill = meta.selectedActiveSkill, size = 14.dp)
                    Text(
                        "${meta.selectedArchetype.title.uppercase()} · ${meta.selectedActiveSkill.title.uppercase()} · ${effectiveRealm.title.uppercase()}",
                        fontFamily = mono,
                        fontSize = 8.5.sp,
                        letterSpacing = 0.6.sp,
                        color = palette.slateAsh,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. BOTTOM ZONE: Selected Mode & Personal Best line + Dominant Red PLAY CTA + Clean Utility Links
        Column(
            Modifier.fillMaxWidth().widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NothingDotRule(leadRedDot = true)

            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        audio.play(SoundCue.ButtonClick)
                        onOpenModes()
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("MODE // ${meta.selectedMode.badge}", fontFamily = mono, fontSize = 9.sp, letterSpacing = 1.sp, color = palette.slateAsh)
                    Text(meta.selectedMode.title, fontFamily = head, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("BEST RECORD", fontFamily = mono, fontSize = 8.5.sp, color = palette.slateAsh)
                    Text(
                        if (state.gameBestSeconds > 0) "${mmss(state.gameBestSeconds.toFloat())} · LV ${state.gameBestLevel.coerceAtLeast(1)}"
                        else "FIRST HUNT",
                        fontFamily = mono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.ivoryText
                    )
                }
                Spacer(Modifier.width(8.dp))
                Glyph("chevron", Modifier.size(14.dp), palette.slateAsh)
            }

            FolklorePrimaryPlayButton(
                label = "PLAY",
                subtitle = "${meta.selectedMode.title.uppercase()} · ${effectiveRealm.tagalog.uppercase()}",
                palette = palette,
                onClick = onStart
            )

            // Minimalist text/mono navigation strip (fixed height so .fillMaxHeight() never expands Row)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .border(1.dp, palette.engravedBorder, CircleShape)
                    .clip(CircleShape)
                    .background(palette.stonePanel),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val links = listOf(
                    Triple("MODES", false, onOpenModes),
                    Triple("WEAPONS", false, onOpenCharacters),
                    Triple("WARDROBE", false, onOpenWardrobe),
                    Triple(if (meta.pendingChests > 0) "VAULT (${meta.pendingChests})" else "VAULT", meta.pendingChests > 0, onOpenVault)
                )
                links.forEachIndexed { idx, (lbl, alert, action) ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                audio.play(SoundCue.ButtonClick)
                                action()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (alert) Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                            Text(
                                lbl,
                                fontFamily = mono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = if (alert) palette.ivoryText else palette.slateAsh,
                                maxLines = 1
                            )
                        }
                    }
                    if (idx < links.lastIndex) {
                        Box(Modifier.width(1.dp).height(18.dp).background(palette.engravedBorder))
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ 2. Editorial Game Mode Selection

@Composable
internal fun FolkloreModeSelectScreen(
    state: PrototypeState,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    onBack: () -> Unit,
    onStartMode: () -> Unit
) {
    val meta = state.folkloreMeta
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val starter = WeaponId.entries.firstOrNull { it.name == state.gameStarter } ?: WeaponId.Asin
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val dailyHash = remember { localDay().hashCode() and 0x7FFFFFFF }
    val dailyRealm = RealmTheme.entries[dailyHash % RealmTheme.entries.size]
    val dailyMutatorLabel = when ((dailyHash ushr 4) % 4) {
        0 -> "Blood Eclipse (+20% XP, Swifter Foes)"
        1 -> "Monsoon Lightning (Storm Strikes)"
        2 -> "Diwata Winds (Healing Breezes)"
        else -> "Spirit Tide (+Dense Waves, +25% Luck)"
    }
    val deployRealm = if (meta.selectedMode == GameMode.DailyChallenge) dailyRealm else meta.selectedRealm

    Column(Modifier.fillMaxSize().background(palette.obsidianDeep)) {
        FolkloreSubHeader(
            title = "Game Modes",
            kicker = "01 // SELECT TRIAL",
            palette = palette,
            onBack = onBack
        )

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.Top
        ) {
            GameMode.entries.forEachIndexed { index, m ->
                val selected = meta.selectedMode == m
                val difficultyDots = when (m) {
                    GameMode.Endless -> 2
                    GameMode.MythicalHunt -> 3
                    GameMode.DailyChallenge -> 3
                    GameMode.BossRush -> 4
                    GameMode.BloodMoon -> 5
                }
                val bestModeSec = when (m) {
                    GameMode.DailyChallenge -> maxOf(meta.modeBestSeconds[m] ?: 0, meta.dailyChallengeBestSec)
                    else -> meta.modeBestSeconds[m] ?: if (m == GameMode.Endless) state.gameBestSeconds else 0
                }
                val rewardText = when (m) {
                    GameMode.DailyChallenge -> "CHEST +35F · ${m.rewardMul}X"
                    else -> "${m.rewardMul}X FRAGS · +${(m.luckBonus * 100).roundToInt()}% LUCK"
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(if (selected) palette.stonePanel else Color.Transparent)
                        .clickable {
                            meta.selectedMode = m
                            state.touchFolkloreMeta()
                            audio.play(SoundCue.ButtonClick)
                        }
                        .padding(horizontal = 6.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            (index + 1).toString().padStart(2, '0'),
                            fontFamily = mono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) palette.dawnCrimson else palette.mutedDim
                        )
                        NothingModeGlyph(mode = m, selected = selected, palette = palette)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                m.title,
                                fontFamily = head,
                                fontSize = if (palette.highReadability) 20.sp else 18.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.ivoryText
                            )
                            Text(
                                m.subtitle,
                                fontSize = if (palette.highReadability) 13.sp else 12.sp,
                                lineHeight = 17.sp,
                                color = palette.slateAsh
                            )
                        }
                        if (selected) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(palette.dawnCrimson))
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth().padding(start = 28.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("DIFF", fontFamily = mono, fontSize = 9.sp, color = palette.mutedDim)
                            for (d in 1..5) {
                                Box(
                                    Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (d <= difficultyDots) (if (selected) palette.dawnCrimson else palette.ivoryText) else palette.engravedBorder)
                                )
                            }
                        }
                        Text(
                            if (bestModeSec > 0) "BEST ${mmss(bestModeSec.toFloat())}" else "NO RECORD",
                            fontFamily = mono,
                            fontSize = 9.5.sp,
                            color = if (bestModeSec > 0) palette.ivoryText else palette.mutedDim
                        )
                        Text(
                            rewardText,
                            fontFamily = mono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.slateAsh
                        )
                    }

                    if (m == GameMode.DailyChallenge && selected) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 28.dp, top = 4.dp)
                                .border(1.dp, palette.engravedBorder, FolklorePillShape)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("TODAY'S FIXED SEED · ${localDay()}", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = palette.dawnCrimson)
                            Text("Realm: ${dailyRealm.title}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.ivoryText)
                            Text("Mutator: $dailyMutatorLabel", fontSize = 11.5.sp, color = palette.slateAsh)
                        }
                    }

                    if (m == GameMode.MythicalHunt && selected) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 28.dp, top = 4.dp)
                                .border(1.dp, palette.engravedBorder, FolklorePillShape)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("HUNT CONTRACT TARGET", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = palette.dawnCrimson)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HuntContracts.forEachIndexed { idx, c ->
                                    val cSel = meta.selectedHuntIndex == idx
                                    Box(
                                        Modifier
                                            .clip(CircleShape)
                                            .background(if (cSel) palette.ivoryText else palette.obsidianDeep)
                                            .border(1.dp, if (cSel) palette.ivoryText else palette.engravedBorder, CircleShape)
                                            .clickable {
                                                meta.selectedHuntIndex = idx
                                                state.touchFolkloreMeta()
                                                audio.play(SoundCue.ButtonClick)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(c.title, fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (cSel) palette.obsidianDeep else palette.slateAsh)
                                    }
                                }
                            }
                            val activeC = HuntContracts[meta.selectedHuntIndex.coerceIn(0, HuntContracts.lastIndex)]
                            Text(
                                "Hunt ${activeC.targetKills} ${activeC.targetEnemy.title}, ${activeC.targetElites} Elites -> Slay ${activeC.bossTarget.title}",
                                fontSize = 11.5.sp,
                                color = palette.slateAsh
                            )
                        }
                    }
                }
                HorizontalDivider(color = palette.engravedBorder, thickness = 1.dp)
            }
            Spacer(Modifier.height(16.dp))
        }

        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            FolklorePrimaryPlayButton(
                label = "START ${meta.selectedMode.title}",
                subtitle = "${starter.title.uppercase()} · ${deployRealm.title.uppercase()}",
                palette = palette,
                onClick = onStartMode
            )
        }
    }
}

// ------------------------------------------------------------------ 3. Minimalist Weapon & Skill Loadout Selection

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FolkloreCharacterSelectScreen(
    state: PrototypeState,
    atlas: FolkloreAtlas,
    starter: WeaponId,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    onBack: () -> Unit,
    onCustomizeLook: () -> Unit,
    onStartHunt: () -> Unit
) {
    @Suppress("UNUSED_PARAMETER") val unusedAtlas = atlas
    val meta = state.folkloreMeta
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val idleOk = !state.reducedMotion && !state.gamePerformanceMode
    val dailyHash = remember { localDay().hashCode() and 0x7FFFFFFF }
    val effectiveRealm = if (meta.selectedMode == GameMode.DailyChallenge) {
        RealmTheme.entries[dailyHash % RealmTheme.entries.size]
    } else meta.selectedRealm

    val weapons = WeaponId.entries
    val currentIdx = weapons.indexOf(starter).coerceAtLeast(0)
    val activeWeapon = weapons[currentIdx]
    val profile = weaponProfile(activeWeapon)
    val activeSkill = meta.equippedActiveSkills.firstOrNull() ?: meta.selectedActiveSkill
    val skillColor = skillElementColor(activeSkill)
    val matchingSynergies = WeaponSynergies.filter { it.weaponA == activeWeapon || it.weaponB == activeWeapon }
    var previewEvolved by remember(activeWeapon) { mutableStateOf(false) }
    val stageAccent = if (previewEvolved) Color(0xFFFFCF4A) else profile.elementColor

    val pulsePhase by if (!idleOk) remember { mutableFloatStateOf(0f) } else {
        rememberInfiniteTransition(label = "weapon_stage").animateFloat(
            initialValue = 0f,
            targetValue = 6.283185f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
            label = "phase"
        )
    }

    Column(Modifier.fillMaxSize().background(Color.Black)) {
        FolkloreSubHeader(
            title = "Select Weapon",
            kicker = "WEAPON // ${(currentIdx + 1).toString().padStart(2, '0')} OF ${weapons.size.toString().padStart(2, '0')}",
            palette = palette,
            onBack = onBack
        )

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Pure Black Weapon + Character Loadout Showcase Stage with prev/next arrows & live VFX preview
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val prevInteraction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .size(46.dp)
                        .tamoPressScale(prevInteraction)
                        .clip(CircleShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBorder, CircleShape)
                        .clickable(interactionSource = prevInteraction, indication = LocalIndication.current, role = Role.Button) {
                            val nextIdx = (currentIdx - 1 + weapons.size) % weapons.size
                            state.gameStarter = weapons[nextIdx].name
                            audio.play(SoundCue.ButtonClick)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Glyph("back", Modifier.size(16.dp), palette.ivoryText)
                }

                Row(
                    modifier = Modifier.weight(1f).height(194.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    Box(
                        Modifier.width(142.dp).height(186.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        FolkloreCrestPedestal(
                            accent = stageAccent,
                            pulsePhase = pulsePhase,
                            modifier = Modifier.width(142.dp).height(62.dp).align(Alignment.BottomCenter)
                        )
                        Box(Modifier.padding(bottom = 18.dp)) {
                            Avatar(state.appearance, 124.dp, idle = idleOk)
                        }
                    }
                    val floatY = if (idleOk) (sin(pulsePhase) * 3f).dp else 0.dp
                    Column(
                        modifier = Modifier
                            .offset(y = floatY)
                            .clickable {
                                previewEvolved = !previewEvolved
                                audio.play(SoundCue.ButtonClick)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .size(94.dp)
                                .clip(FolkloreCardShape)
                                .background(Color(0xFF0A0B0E))
                                .border(1.5.dp, stageAccent.copy(alpha = 0.88f), FolkloreCardShape),
                            contentAlignment = Alignment.Center
                        ) {
                            FolkloreWeaponShowcaseVfx(
                                weapon = activeWeapon,
                                evolved = previewEvolved,
                                phase = pulsePhase,
                                modifier = Modifier.fillMaxSize()
                            )
                            FolkloreWeaponGraphic(weapon = activeWeapon, evolved = previewEvolved, size = 62.dp)
                        }
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(Color.Black)
                                .border(1.dp, stageAccent.copy(alpha = 0.72f), CircleShape)
                                .padding(horizontal = 9.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(Modifier.size(4.dp).clip(CircleShape).background(stageAccent))
                            Text(
                                "${shortWeaponLabel(activeWeapon)} · ${if (previewEvolved) "EVO" else "BASE"}",
                                fontFamily = mono,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = if (previewEvolved) Color(0xFFFFCF4A) else palette.ivoryText
                            )
                        }
                    }
                }

                val nextInteraction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .size(46.dp)
                        .tamoPressScale(nextInteraction)
                        .clip(CircleShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBorder, CircleShape)
                        .clickable(interactionSource = nextInteraction, indication = LocalIndication.current, role = Role.Button) {
                            val nextIdx = (currentIdx + 1) % weapons.size
                            state.gameStarter = weapons[nextIdx].name
                            audio.play(SoundCue.ButtonClick)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Glyph("forward", Modifier.size(16.dp), palette.ivoryText)
                }
            }

            // Minimal dot selector indicator for all 11 weapons
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                weapons.forEachIndexed { idx, _ ->
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .height(5.dp)
                            .width(if (idx == currentIdx) 18.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (idx == currentIdx) profile.elementColor else palette.engravedBright)
                    )
                }
            }

            // Bold Weapon Name, Element Tag, Customize Look Action & Description
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        profile.element.uppercase(),
                        fontFamily = mono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = profile.elementColor
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "CUSTOMIZE LOOK ->",
                            fontFamily = mono,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.dawnCrimson,
                            modifier = Modifier
                                .clip(CircleShape)
                                .border(1.dp, palette.engravedBorder, CircleShape)
                                .clickable {
                                    audio.play(SoundCue.ButtonClick)
                                    onCustomizeLook()
                                }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                        Text("LV ${state.level}", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                    }
                }
                Text(activeWeapon.title, fontFamily = head, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                Text(activeWeapon.blurb, fontSize = if (palette.highReadability) 13.5.sp else 12.5.sp, color = palette.slateAsh, lineHeight = 18.sp)
            }

            NothingDotRule(leadRedDot = true)

            // Weapon Performance Profile Bars
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroStatBar("DAMAGE", "${profile.powerPct}%", profile.powerPct / 100f, profile.elementColor, palette)
                HeroStatBar("CADENCE", "${profile.speedPct}%", profile.speedPct / 100f, palette.ivoryText, palette)
                HeroStatBar("REACH", "${profile.reachPct}%", profile.reachPct / 100f, palette.ivoryText, palette)
                HeroStatBar("CONTROL", "${profile.controlPct}%", profile.controlPct / 100f, palette.ivoryText, palette)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                listOf(
                    Triple("EDGE", activeWeapon.strength, profile.elementColor),
                    Triple("TRADEOFF", activeWeapon.weakness, Color(0xFFFF8A72))
                ).forEach { (label, copy, accent) ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(FolkloreCardShape)
                            .background(palette.stonePanel)
                            .border(1.dp, accent.copy(alpha = 0.38f), FolkloreCardShape)
                            .padding(horizontal = 11.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(label, fontFamily = mono, fontSize = 8.5.sp, letterSpacing = 0.9.sp, fontWeight = FontWeight.Bold, color = accent)
                        Text(copy, fontSize = 11.5.sp, lineHeight = 15.sp, color = palette.ivoryText)
                    }
                }
            }

            // Evolution Path & Synergies Card
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(FolkloreCardShape)
                    .background(palette.stonePanel)
                    .border(1.dp, palette.engravedBorder, FolkloreCardShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                        Text("EVOLUTION FORMULA", fontFamily = mono, fontSize = 9.sp, letterSpacing = 1.sp, color = palette.mutedDim, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(1.dp, palette.engravedBorder, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            "PAIR · ${activeWeapon.partner.title.uppercase()}",
                            fontFamily = mono,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.ivoryText
                        )
                    }
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(FolklorePillShape)
                        .background(Color.Black)
                        .border(1.dp, palette.engravedBorder, FolklorePillShape)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier.size(34.dp).clip(FolklorePillShape).background(Color(0xFF0E0E10)).border(1.dp, palette.engravedBorder, FolklorePillShape),
                        contentAlignment = Alignment.Center
                    ) { FolkloreWeaponGraphic(activeWeapon, size = 22.dp) }
                    Text("+", fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh)
                    Box(
                        Modifier.size(34.dp).clip(FolklorePillShape).background(Color(0xFF0E0E10)).border(1.dp, palette.engravedBorder, FolklorePillShape),
                        contentAlignment = Alignment.Center
                    ) { FolklorePassiveGraphic(activeWeapon.partner, size = 22.dp) }
                    Text("->", fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFCF4A))
                    Box(
                        Modifier.size(40.dp).clip(FolklorePillShape).background(Color(0xFF141108)).border(1.2.dp, Color(0xFFFFCF4A).copy(alpha = 0.75f), FolklorePillShape),
                        contentAlignment = Alignment.Center
                    ) { FolkloreWeaponGraphic(activeWeapon, evolved = true, size = 28.dp) }
                    Column(Modifier.weight(1f).padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(activeWeapon.evolvedTitle, fontFamily = head, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFCF4A))
                        Text(activeWeapon.evolveBlurb, fontSize = 11.5.sp, color = palette.slateAsh, lineHeight = 15.5.sp)
                    }
                }

                if (matchingSynergies.isNotEmpty()) {
                    HorizontalDivider(color = palette.engravedBorder)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("WEAPON SYNERGIES", fontFamily = mono, fontSize = 9.sp, letterSpacing = 1.sp, color = palette.mutedDim, fontWeight = FontWeight.Bold)
                        matchingSynergies.forEach { syn ->
                            val partnerWeapon = if (syn.weaponA == activeWeapon) syn.weaponB else syn.weaponA
                            val partnerColor = weaponProfile(partnerWeapon).elementColor
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(FolklorePillShape)
                                    .background(Color.Black)
                                    .border(1.dp, partnerColor.copy(alpha = 0.40f), FolklorePillShape)
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(34.dp)
                                        .clip(FolklorePillShape)
                                        .background(Color(0xFF0E0E10))
                                        .border(1.dp, partnerColor.copy(alpha = 0.55f), FolklorePillShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    FolkloreWeaponGraphic(partnerWeapon, size = 22.dp)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            syn.title,
                                            fontFamily = head,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.ivoryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Box(
                                            Modifier
                                                .clip(CircleShape)
                                                .background(partnerColor.copy(alpha = 0.12f))
                                                .border(1.dp, partnerColor.copy(alpha = 0.5f), CircleShape)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                "+ ${shortWeaponLabel(partnerWeapon)}",
                                                fontFamily = mono,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = partnerColor
                                            )
                                        }
                                    }
                                    Text(
                                        syn.effectBlurb,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.5.sp,
                                        color = palette.slateAsh
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.engravedBorder)

            // Hero Class / Archetype Selector (unlocks all 5 HeroArchetype classes)
            val activeArch = meta.selectedArchetype
            val archPerks = remember(activeArch) {
                buildList {
                    if (activeArch.bonusMightPct > 0) add("+${activeArch.bonusMightPct}% MIGHT")
                    if (activeArch.bonusSpeedPct > 0) add("+${activeArch.bonusSpeedPct}% SPD")
                    if (activeArch.bonusHp > 0) add("+${activeArch.bonusHp} HP")
                    if (activeArch.bonusAreaPct > 0) add("+${activeArch.bonusAreaPct}% AREA")
                    if (activeArch.bonusCooldownPct > 0) add("-${activeArch.bonusCooldownPct}% CD")
                    if (activeArch.bonusLuckPct > 0) add("+${activeArch.bonusLuckPct}% LUCK")
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("HERO CLASS", fontFamily = mono, fontSize = 9.5.sp, color = palette.slateAsh)
                    Text("${activeArch.title.uppercase()} · ${activeArch.role.uppercase()}", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroArchetype.entries.forEach { arch ->
                        val isSel = activeArch == arch
                        Column(
                            Modifier
                                .widthIn(min = 112.dp)
                                .clip(FolklorePillShape)
                                .background(if (isSel) palette.ivoryText else palette.stonePanel)
                                .border(1.2.dp, if (isSel) palette.ivoryText else palette.engravedBorder, FolklorePillShape)
                                .clickable {
                                    meta.selectedArchetype = arch
                                    state.touchFolkloreMeta()
                                    audio.play(SoundCue.ButtonClick)
                                }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (isSel) Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                                Text(
                                    arch.title,
                                    fontFamily = head,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) palette.obsidianDeep else palette.ivoryText
                                )
                            }
                            Text(
                                arch.role.uppercase(),
                                fontFamily = mono,
                                fontSize = 8.5.sp,
                                color = if (isSel) palette.mutedDim else palette.slateAsh
                            )
                        }
                    }
                }
                Text(activeArch.lore, fontSize = 11.5.sp, color = palette.slateAsh, lineHeight = 16.sp)
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    archPerks.forEach { perk ->
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(Color.Black)
                                .border(1.dp, palette.engravedBorder, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(perk, fontFamily = mono, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                        }
                    }
                    if (activeWeapon != activeArch.defaultWeapon || activeSkill != activeArch.defaultActive) {
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(palette.stonePanel)
                                .border(1.dp, palette.dawnCrimson.copy(alpha = 0.75f), CircleShape)
                                .clickable {
                                    state.gameStarter = activeArch.defaultWeapon.name
                                    if (activeArch.defaultActive in meta.unlockedActiveSkills) {
                                        meta.setPrimaryActiveSkill(activeArch.defaultActive)
                                    }
                                    state.touchFolkloreMeta()
                                    audio.play(SoundCue.ButtonClick)
                                }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                if (activeArch.defaultActive in meta.unlockedActiveSkills) "USE SIGNATURE KIT" else "SIGNATURE SKILL · BUY BELOW",
                                fontFamily = mono,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.dawnCrimson
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.engravedBorder)

            // Skills and purchasable active-skill slots
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("ACTIVE SKILLS", fontFamily = mono, fontSize = 9.5.sp, color = palette.slateAsh)
                    Text(
                        "${meta.equippedActiveSkills.size}/${meta.unlockedSkillSlots} EQUIPPED · ${meta.unlockedActiveSkills.size}/${ActiveSkillId.entries.size} OWNED",
                        fontFamily = mono,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = skillColor
                    )
                }
                val nextSlot = meta.unlockedSkillSlots + 1
                val slotCost = when (nextSlot) { 2 -> 220; 3 -> 460; 4 -> 820; else -> 0 }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(FolklorePillShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBorder, FolklorePillShape)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("SKILL SLOTS · ${meta.unlockedSkillSlots}/4", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                        Text("BALANCE · ${state.coins} COINS", fontFamily = mono, fontSize = 8.sp, color = palette.slateAsh)
                    }
                    val canBuySlot = nextSlot <= 4 && state.coins >= slotCost
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (canBuySlot) Color(0xFF1A231D) else Color.Black)
                            .border(1.dp, if (canBuySlot) UncommonGreen else palette.engravedBorder, CircleShape)
                            .clickable(enabled = canBuySlot) {
                                state.coins -= slotCost
                                meta.unlockedSkillSlots = nextSlot
                                state.touchFolkloreMeta()
                                audio.play(SoundCue.CoinPickup)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            if (nextSlot <= 4) "UNLOCK ${nextSlot} · ${slotCost}C" else "ALL SLOTS OPEN",
                            fontFamily = mono,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canBuySlot) UncommonGreen else palette.mutedDim
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActiveSkillId.entries.forEach { sk ->
                        val owned = sk in meta.unlockedActiveSkills
                        val equipped = sk in meta.equippedActiveSkills
                        val canEquip = owned && !equipped && meta.equippedActiveSkills.size < meta.unlockedSkillSlots
                        val canBuy = !owned && state.coins >= sk.costCoins
                        val col = skillElementColor(sk)
                        Column(
                            Modifier
                                .width(154.dp)
                                .clip(FolklorePillShape)
                                .background(if (equipped) col.copy(alpha = 0.13f) else palette.stonePanel)
                                .border(1.2.dp, if (equipped) col else palette.engravedBorder, FolklorePillShape)
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                FolkloreSkillGraphic(sk, size = 25.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(sk.title, fontFamily = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${sk.cooldownSec.toInt()}s CD · ${sk.costCoins}c", fontFamily = mono, fontSize = 8.sp, color = col)
                                }
                            }
                            Text(sk.blurb, fontSize = 10.sp, lineHeight = 13.sp, color = palette.slateAsh, minLines = 2, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            val action = when {
                                equipped && meta.equippedActiveSkills.size == 1 -> "ONLY EQUIPPED SKILL"
                                equipped -> "REMOVE FROM SLOTS"
                                canEquip -> "EQUIP IN OPEN SLOT"
                                owned -> "BUY ANOTHER SLOT TO EQUIP"
                                canBuy -> "BUY FOR ${sk.costCoins} COINS"
                                else -> "NEED ${sk.costCoins - state.coins} MORE COINS"
                            }
                            val actionEnabled = equipped && meta.equippedActiveSkills.size > 1 || canEquip || canBuy
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(if (actionEnabled) col.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.65f))
                                    .border(1.dp, if (actionEnabled) col.copy(alpha = 0.75f) else palette.engravedBorder, CircleShape)
                                    .clickable(enabled = actionEnabled) {
                                        when {
                                            equipped -> meta.removeActiveSkill(sk)
                                            owned -> meta.equipActiveSkill(sk)
                                            else -> {
                                                state.coins -= sk.costCoins
                                                meta.unlockedActiveSkills += sk
                                                meta.equipActiveSkill(sk)
                                                audio.play(SoundCue.CoinPickup)
                                            }
                                        }
                                        meta.selectedActiveSkill = meta.equippedActiveSkills.firstOrNull() ?: meta.selectedActiveSkill
                                        state.touchFolkloreMeta()
                                        if (owned) audio.play(SoundCue.ButtonClick)
                                    }
                                    .padding(horizontal = 7.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(action, fontFamily = mono, fontSize = 7.2.sp, fontWeight = FontWeight.Bold, color = if (actionEnabled) col else palette.mutedDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Text("The first active skill is free. Buy skills and up to three extra slots with run coins.", fontSize = 10.5.sp, color = palette.mutedDim, lineHeight = 14.sp)
            }

            HorizontalDivider(color = palette.engravedBorder)

            // Quick Jump All Weapons Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ALL WEAPONS", fontFamily = mono, fontSize = 9.5.sp, color = palette.slateAsh)
                    Text(activeWeapon.title.uppercase(), fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                }
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WeaponId.entries.forEach { w ->
                        val isSel = activeWeapon == w
                        Row(
                            Modifier
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(if (isSel) palette.ivoryText else palette.stonePanel)
                                .border(1.dp, if (isSel) palette.ivoryText else palette.engravedBorder, CircleShape)
                                .clickable {
                                    state.gameStarter = w.name
                                    audio.play(SoundCue.ButtonClick)
                                }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FolkloreWeaponGraphic(w, size = 18.dp)
                            Text(
                                shortWeaponLabel(w),
                                fontFamily = mono,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) palette.obsidianDeep else palette.slateAsh
                            )
                        }
                    }
                }
            }

            // Compact Mythical Realm Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("REALM ARENA", fontFamily = mono, fontSize = 9.5.sp, color = palette.slateAsh)
                    Text(meta.selectedRealm.tagalog.uppercase(), fontFamily = mono, fontSize = 9.5.sp, color = palette.ivoryText)
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RealmTheme.entries.forEach { r ->
                        val isSel = meta.selectedRealm == r
                        Row(
                            Modifier
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(if (isSel) palette.ivoryText else palette.stonePanel)
                                .border(1.dp, if (isSel) palette.ivoryText else palette.engravedBorder, CircleShape)
                                .clickable {
                                    meta.selectedRealm = r
                                    state.touchFolkloreMeta()
                                    audio.play(SoundCue.ButtonClick)
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSel) Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                            Text(
                                r.title,
                                fontFamily = mono,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) palette.obsidianDeep else palette.slateAsh
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        Column(Modifier.fillMaxWidth().background(Color.Black)) {
            HorizontalDivider(color = palette.engravedBorder)
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                FolklorePrimaryPlayButton(
                    label = "DEPLOY · ${activeWeapon.title.uppercase()}",
                    subtitle = "${activeSkill.title.uppercase()} · ${meta.selectedRealm.tagalog.uppercase()}",
                    palette = palette,
                    onClick = onStartHunt
                )
            }
        }
    }
}

@Composable
private fun HeroStatBar(label: String, valText: String, frac: Float, fill: Color, palette: FolklorePalette) {
    val mono = LocalTamoType.current.mono
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, fontFamily = mono, fontSize = 9.sp, color = palette.slateAsh, modifier = Modifier.width(74.dp))
        NothingFlatMeter(fraction = frac.coerceIn(0.05f, 1f), fillColor = fill, trackColor = palette.engravedBorder, height = 3.dp, modifier = Modifier.weight(1f))
        Text(valText, fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText, textAlign = TextAlign.End, modifier = Modifier.width(42.dp))
    }
}

// ------------------------------------------------------------------ 4. Minimalist Profile & Career Hub

@Composable
internal fun FolkloreProfileScreen(
    state: PrototypeState,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    nav: Navigator,
    onOpenVault: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val meta = state.folkloreMeta
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    var subTab by remember { mutableIntStateOf(0) } // 0 Career & Shrine, 1 Armory, 2 Grimoire

    val bestiaryPct = ((meta.discoveredEnemies.size * 100f) / EnemyType.entries.size).roundToInt().coerceIn(0, 100)
    val achPct = ((meta.unlockedGameAchievements.size * 100f) / GameAchievementCatalog.size.coerceAtLeast(1)).roundToInt().coerceIn(0, 100)
    val totalSurvHours = meta.totalSurvivalSeconds / 3600
    val totalSurvMins = (meta.totalSurvivalSeconds % 3600) / 60
    val totalSurvText = if (totalSurvHours > 0) "${totalSurvHours}h ${totalSurvMins}m" else mmss(meta.totalSurvivalSeconds.toFloat())

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        FolkloreTabHeader(
            title = "Profile",
            kicker = "TAMO // LV ${state.level.toString().padStart(2, '0')}",
            palette = palette,
            trailing = {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBorder, CircleShape)
                        .clickable { audio.play(SoundCue.ButtonClick); onOpenSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Glyph("settings", Modifier.size(17.dp), palette.ivoryText)
                }
            }
        )

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (subTab != 1) {
                // Hero & Stats Summary Strip (hidden when Armory stage is expanded)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(FolkloreCardShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBorder, FolkloreCardShape)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(1.dp, palette.engravedBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Avatar(state.appearance, 56.dp, idle = !state.reducedMotion && !state.gamePerformanceMode)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(state.name.ifBlank { "Myth Hunter" }, fontFamily = head, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${state.coins}c · ${meta.cosmeticFragments}F", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                            if (meta.equippedTitle.isNotBlank()) {
                                Text("· ${meta.equippedTitle.uppercase()}", fontFamily = mono, fontSize = 9.5.sp, color = palette.dawnCrimson)
                            }
                        }
                    }
                }
            }

        // Sub-navigation pill strip
        Row(
            Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(palette.stonePanel)
                .border(1.dp, palette.engravedBorder, CircleShape)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("CAREER" to 0, "ARMORY" to 1, "GRIMOIRE" to 2).forEach { (label, id) ->
                val sel = subTab == id
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .background(if (sel) palette.ivoryText else Color.Transparent)
                        .clickable { subTab = id; audio.play(SoundCue.ButtonClick) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (sel) palette.obsidianDeep else palette.slateAsh, maxLines = 1)
                }
            }
        }

        when (subTab) {
            0 -> {
                val stats = listOf(
                    "GAMES PLAYED" to "${state.gameRuns}",
                    "TOTAL SURVIVAL" to totalSurvText,
                    "BEST RECORD" to mmss(state.gameBestSeconds.toFloat()),
                    "ENEMIES SLAIN" to "${meta.totalKills}",
                    "BOSSES" to "${state.gameBosses}",
                    "BESTIARY" to "${meta.discoveredEnemies.size}/${EnemyType.entries.size} ($bestiaryPct%)",
                    "ACHIEVEMENTS" to "${meta.unlockedGameAchievements.size}/${GameAchievementCatalog.size} ($achPct%)",
                    "BEST LEVEL" to "LV ${state.gameBestLevel.coerceAtLeast(1)}"
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.engravedBorder, FolkloreCardShape)
                        .clip(FolkloreCardShape)
                ) {
                    stats.chunked(2).forEachIndexed { rIdx, row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEachIndexed { cIdx, (k, v) ->
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .background(palette.stonePanel)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(k, fontFamily = mono, fontSize = 8.5.sp, color = palette.slateAsh, letterSpacing = 0.8.sp)
                                    DotValue(v, fontSize = 16.sp, color = palette.ivoryText)
                                }
                                if (cIdx == 0) Box(Modifier.width(1.dp).height(62.dp).background(palette.engravedBorder))
                            }
                        }
                        if (rIdx < 3) HorizontalDivider(color = palette.engravedBorder)
                    }
                }

                // Permanent Shrine Blessings as a clean hairline list
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("01 // SHRINE BLESSINGS", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                    Text("${state.coins} COINS", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh)
                }
                NothingDotRule(leadRedDot = true)
                Column(Modifier.fillMaxWidth()) {
                    Blessing.entries.forEach { b ->
                        val rank = blessingRank(state, b)
                        val maxed = rank >= b.maxRank
                        val cost = blessingCost(state, b)
                        val canAfford = !maxed && state.coins >= cost
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(enabled = canAfford) {
                                    if (buyBlessing(state, b)) {
                                        audio.play(SoundCue.CoinPickup)
                                        nav.notify("${b.title} Lv${rank + 1}")
                                    }
                                }
                                .padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${b.title} · LV $rank/${b.maxRank}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.ivoryText)
                                Text(b.detail, fontSize = 11.5.sp, color = palette.slateAsh)
                            }
                            Text(
                                if (maxed) "MAX" else "${cost}c",
                                fontFamily = mono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (maxed) palette.ivoryText else if (canAfford) palette.dawnCrimson else palette.mutedDim
                            )
                        }
                        HorizontalDivider(color = palette.engravedBorder)
                    }
                }
            }
            1 -> FolkloreArmoryScreen(
                state = state,
                atlas = atlas,
                audio = audio,
                palette = palette,
                nav = nav,
                initialSubTab = 0,
                embedded = true,
                onOpenVault = onOpenVault
            )
            2 -> {
                Text("01 // WEAPON EVOLUTIONS", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                NothingDotRule(leadRedDot = true)
                Column(Modifier.fillMaxWidth()) {
                    WeaponId.entries.forEach { w ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FolkloreWeaponGraphic(w, size = 24.dp)
                            Text("+", fontFamily = mono, fontSize = 11.sp, color = palette.mutedDim)
                            FolklorePassiveGraphic(w.partner, size = 22.dp)
                            Text("->", fontFamily = mono, fontSize = 10.sp, color = Color(0xFFFFCF4A))
                            FolkloreWeaponGraphic(w, evolved = true, size = 26.dp)
                            Column(Modifier.weight(1f)) {
                                Text(w.evolvedTitle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.ivoryText)
                                Text("${w.title} + ${w.partner.title}", fontFamily = mono, fontSize = 9.5.sp, color = palette.slateAsh)
                            }
                        }
                        HorizontalDivider(color = palette.engravedBorder)
                    }
                }
                Text("02 // DUAL SYNERGIES", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                NothingDotRule()
                Column(Modifier.fillMaxWidth()) {
                    WeaponSynergies.forEach { syn ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FolkloreWeaponGraphic(syn.weaponA, size = 22.dp)
                            Text("&", fontFamily = mono, fontSize = 10.sp, color = palette.dawnCrimson)
                            FolkloreWeaponGraphic(syn.weaponB, size = 22.dp)
                            Column(Modifier.weight(1f)) {
                                Text(syn.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.ivoryText)
                                Text(syn.effectBlurb, fontSize = 11.5.sp, color = palette.slateAsh)
                            }
                        }
                        HorizontalDivider(color = palette.engravedBorder)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        }
    }
}
