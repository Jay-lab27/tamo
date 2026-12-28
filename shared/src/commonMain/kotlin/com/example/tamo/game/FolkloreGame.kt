package com.example.tamo.game

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.tamo.character.CharacterMotion
import com.example.tamo.ui.*
import kotlinx.coroutines.delay
import kotlin.math.*

data class RunSummaryNotes(
    val unlockedSkins: List<EnemySkinDef> = emptyList(),
    val unlockedAchievements: List<GameAchievementDef> = emptyList(),
    val newlyDiscovered: List<EnemyType> = emptyList(),
    val isNewBestTime: Boolean = false,
    val previousBestSeconds: Int = 0
)

@Composable
fun FolkloreGameScreen(state: PrototypeState, nav: Navigator, previewArg: String = "") {
    val startModeFromArg = remember(previewArg) {
        previewArg.equals("HUD", true) ||
            previewArg.equals("BossHUD", true) ||
            previewArg.equals("LevelUp", true) ||
            previewArg.equals("Pause", true) ||
            previewArg.equals("Result", true) ||
            previewArg.equals("Victory", true)
    }
    var runId by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(startModeFromArg) }
    var claimed by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(previewArg.equals("Pause", true)) }
    var showPauseSettings by remember { mutableStateOf(false) }
    var destination by remember {
        mutableStateOf(
            when (previewArg.lowercase()) {
                "armory", "wardrobe", "shop", "look" -> GameDestination.Armory
                "modes" -> GameDestination.Modes
                "characters", "heroes", "weapons", "loadout" -> GameDestination.Characters
                "collection", "bestiary", "vault", "bosses" -> GameDestination.Collection
                "achievements", "feats" -> GameDestination.Achievements
                "profile" -> GameDestination.Profile
                "settings" -> GameDestination.Settings
                else -> GameDestination.Home
            }
        )
    }
    var settingsReturnDest by remember { mutableStateOf(GameDestination.Home) }
    var armoryInitialSubTab by remember(previewArg) {
        mutableIntStateOf(
            when (previewArg.lowercase()) {
                "shop" -> 1
                "look" -> 2
                else -> 0
            }
        )
    }
    var collectionInitialSection by remember {
        mutableIntStateOf(
            when (previewArg.lowercase()) {
                "bosses" -> 1
                "vault" -> 2
                else -> 0
            }
        )
    }
    var activeReveal by remember {
        mutableStateOf<LootReveal?>(
            if (previewArg.equals("Reveal", true)) {
                val sampleItem = FolkloreCatalog.rewardCatalog.firstOrNull { it.rarity == Rarity.Legendary }
                    ?: FolkloreCatalog.rewardCatalog.first()
                LootReveal(sampleItem, rarity = sampleItem.rarity, isDuplicate = false, fragmentsGranted = 0, pityTriggered = false)
            } else null
        )
    }
    var achievementToast by remember { mutableStateOf<GameAchievementDef?>(null) }
    var lastRunSummary by remember(runId) { mutableStateOf(RunSummaryNotes()) }

    val atlas = remember { FolkloreAtlas() }
    val meta = state.folkloreMeta
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val palette = folklorePaletteFor(state)

    val starter = remember(state.gameStarter) {
        WeaponId.entries.firstOrNull { it.name == state.gameStarter } ?: WeaponId.Asin
    }
    val hero = remember(
        runId, starter, meta.selectedArchetype, meta.selectedActiveSkill, state.gameMightRank, state.gameSpeedRank,
        state.gameHpRank, state.gameMagnetRank, state.gameLuckRank, state.gameRevivalRank
    ) {
        val st = state.companionStats
        HeroStats(
            appLevel = state.level,
            strength = st.strength,
            agility = st.agility,
            speed = st.speed,
            health = st.health,
            startWeapon = starter,
            bonusMightPct = state.gameMightRank * 5,
            bonusSpeedPct = state.gameSpeedRank * 5,
            bonusHp = state.gameHpRank * 15,
            bonusMagnetPct = state.gameMagnetRank * 15,
            bonusLuckPct = state.gameLuckRank * 12,
            revivals = state.gameRevivalRank,
            archetype = meta.selectedArchetype,
            activeSkill = meta.selectedActiveSkill
        )
    }

    val engine = remember(runId, previewArg) {
        val todayKey = localDay()
        val seed = if (meta.selectedMode == GameMode.DailyChallenge) todayKey.hashCode() else kotlin.random.Random.nextInt()
        val contract = HuntContracts[meta.selectedHuntIndex.coerceIn(0, HuntContracts.lastIndex)]
        val equippedSkins = meta.equippedEnemySkins.mapNotNull { (e, sId) ->
            if (sId in meta.unlockedEnemySkins) FolkloreCatalog.skinsById[sId]?.let { e to it } else null
        }.toMap()
        val runCfg = RunConfig(
            mode = if (previewArg.equals("Victory", true) || previewArg.equals("BossHUD", true)) GameMode.BossRush else meta.selectedMode,
            realm = meta.selectedRealm,
            contract = contract,
            equippedEnemySkins = equippedSkins,
            weaponSkin = meta.equippedWeaponSkin,
            deathEffect = meta.equippedDeathEffect,
            victoryEffect = meta.equippedVictoryEffect,
            aura = meta.equippedAura,
            specialAnim = meta.equippedSpecialAnim,
            dayKey = todayKey
        )
        FolkloreEngine(hero, seed = seed, config = runCfg).also { eng ->
            eng.assistEnabled = state.gameAimAssist
            eng.showDamageNumbers = state.gameDamageNumbers
            eng.floatingPopupsEnabled = state.gameFloatingDamage
            if (previewArg.equals("Result", true)) {
                repeat(120) {
                    if (eng.state == RunState.LevelUp) eng.choose(0)
                    if (eng.state == RunState.Chest) eng.dismissChest()
                    eng.update(0.05f)
                }
                eng.abandon()
            } else if (previewArg.equals("Victory", true)) {
                var guard = 0
                while (eng.state != RunState.Won && eng.state != RunState.Lost && guard < 6000) {
                    if (eng.state == RunState.LevelUp) eng.choose(0)
                    if (eng.state == RunState.Chest) eng.dismissChest()
                    eng.update(0.05f)
                    eng.enemies.forEach { if (it.type.boss && it.bossPhase > 0) it.hp = 0.01f }
                    guard++
                }
            } else if (previewArg.equals("BossHUD", true)) {
                repeat(90) {
                    if (eng.state == RunState.LevelUp) eng.choose(0)
                    if (eng.state == RunState.Chest) eng.dismissChest()
                    eng.update(0.05f)
                }
            } else if (previewArg.equals("LevelUp", true)) {
                var guard = 0
                while (eng.state != RunState.LevelUp && guard < 120) {
                    if (eng.pickups.none { it.kind == 0 }) {
                        eng.pickups.add(Pickup(eng.px, eng.py, kind = 0, value = 25))
                    }
                    eng.update(0.05f)
                    guard++
                }
            } else if (previewArg.equals("HUD", true)) {
                repeat(60) {
                    if (eng.state == RunState.LevelUp) eng.choose(0)
                    if (eng.state == RunState.Chest) eng.dismissChest()
                    eng.update(0.05f)
                }
            }
        }
    }
    var uiRevision by remember(runId) { mutableLongStateOf(engine.revision) }
    val audio = rememberFolkloreAudio()

    // Lifecycle auto-pause when leaving foreground mid-hunt
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, started, state.gameAutoPause, engine) {
        val observer = LifecycleEventObserver { _, event ->
            if ((event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) &&
                started && state.gameAutoPause && engine.state == RunState.Playing
            ) {
                paused = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Dynamic engine sync for live Gameplay/Graphics settings changes mid-run or from Pause Settings
    LaunchedEffect(engine, state.gameAimAssist, state.gameDamageNumbers, state.gameFloatingDamage) {
        engine.assistEnabled = state.gameAimAssist
        engine.showDamageNumbers = state.gameDamageNumbers
        engine.floatingPopupsEnabled = state.gameFloatingDamage
    }

    fun claim() {
        if (claimed || !started) return
        claimed = true
        val prevBest = state.gameBestSeconds
        val runSecs = engine.time.toInt()
        val xp = engine.rewardXp()
        val coins = engine.rewardCoins()
        if (xp > 0) state.earn(xp)
        if (coins > 0) state.coins += coins
        state.gameRuns++
        state.gameBestSeconds = max(state.gameBestSeconds, runSecs)
        state.gameBestLevel = max(state.gameBestLevel, engine.level)
        if (engine.bossesSlainCount > 0) state.gameBosses += engine.bossesSlainCount
        state.lastHuntModeTitle = engine.config.mode.title
        state.lastHuntSeconds = runSecs
        state.lastHuntKills = engine.kills
        state.lastHuntStage = engine.stageIndex
        state.lastHuntBosses = engine.bossesSlainCount
        state.lastHuntXp = xp

        // Persist expanded career & survival telemetry
        meta.visitedRealms += engine.currentRealm
        meta.totalSurvivalSeconds += runSecs
        meta.modeBestSeconds[engine.config.mode] = max(meta.modeBestSeconds[engine.config.mode] ?: 0, runSecs)

        engine.seenEnemies.forEach { meta.discoveredEnemies += it }
        engine.sessionKillsByType.forEach { (t, c) ->
            meta.discoveredEnemies += t
            meta.enemyKills[t] = (meta.enemyKills[t] ?: 0) + c
        }
        engine.sessionBossesByType.forEach { (b, c) ->
            meta.bossDefeats[b] = (meta.bossDefeats[b] ?: 0) + c
        }
        meta.totalKills += engine.kills
        meta.elitesDefeated += engine.elitesSlain
        meta.longestNoHitStreakSec = max(meta.longestNoHitStreakSec, engine.bestNoHitStreakSec.toInt())
        meta.noHitBossKills += engine.noHitBossKills
        meta.limitedWeaponBossKills += engine.limitedWeaponBossKills
        if (engine.survivedBloodMoon) meta.survivedBloodMoonEvent = true
        meta.cosmeticFragments += engine.fragmentsEarned
        meta.pendingChests += engine.earnedLootChests

        if (engine.config.mode == GameMode.DailyChallenge) {
            val today = localDay()
            if (engine.won && meta.dailyChallengeCompletedDay != today) {
                meta.dailyChallengeCompletedDay = today
                meta.pendingChests++
                meta.cosmeticFragments += 35
            }
            meta.dailyChallengeBestSec = max(meta.dailyChallengeBestSec, runSecs)
        }
        if (engine.config.mode == GameMode.MythicalHunt && engine.won) {
            meta.cosmeticFragments += engine.config.contract.rewardFragments
            state.coins += engine.config.contract.rewardCoins
        }

        val skinsUnlocked = meta.checkKillSkinUnlocks()
        val achsUnlocked = meta.evaluateGameAchievements(
            bestSeconds = state.gameBestSeconds,
            totalBosses = state.gameBosses,
            onCoinsGranted = { state.coins += it },
            onTamoCosmeticGranted = { if (it !in state.owned) state.owned.add(it) }
        )
        if (achsUnlocked.isNotEmpty()) {
            audio.play(SoundCue.AchievementUnlock)
            achievementToast = achsUnlocked.first()
        }
        lastRunSummary = RunSummaryNotes(
            unlockedSkins = skinsUnlocked,
            unlockedAchievements = achsUnlocked,
            newlyDiscovered = engine.newlyDiscoveredThisRun.toList(),
            isNewBestTime = runSecs > prevBest && runSecs > 0,
            previousBestSeconds = prevBest
        )
        state.touchFolkloreMeta()
        state.evaluateAchievements("folklore")
    }

    LaunchedEffect(achievementToast) {
        if (achievementToast != null) {
            delay(3600L)
            achievementToast = null
        }
    }

    LaunchedEffect(engine.state, started) {
        if (started && (engine.state == RunState.Won || engine.state == RunState.Lost)) {
            claim()
        }
    }

    DisposableEffect(engine, started, activeReveal, destination, showPauseSettings) {
        nav.backGuard = {
            when {
                activeReveal != null -> { activeReveal = null; true }
                !started -> when (destination) {
                    GameDestination.Settings -> { destination = settingsReturnDest; true }
                    GameDestination.Modes, GameDestination.Characters -> { destination = GameDestination.Home; true }
                    GameDestination.Armory, GameDestination.Collection, GameDestination.Achievements, GameDestination.Profile -> { destination = GameDestination.Home; true }
                    GameDestination.Home -> false
                }
                showPauseSettings -> { showPauseSettings = false; true }
                engine.state == RunState.Won || engine.state == RunState.Lost -> {
                    claim()
                    started = false
                    claimed = false
                    paused = false
                    runId++
                    true
                }
                else -> { paused = !paused; true }
            }
        }
        onDispose { nav.backGuard = null }
    }

    fun startRun() {
        audio.play(SoundCue.StartRun)
        claimed = false
        paused = false
        showPauseSettings = false
        runId++
        started = true
    }

    Box(Modifier.fillMaxSize().background(palette.obsidianDeep)) {
        if (!started) {
            LaunchedEffect(state.sound, state.gameMuted, state.gameMasterVol, state.gameMusicVol, state.gameSfxVol, state.gameVoiceVol) {
                audio.updateMix(
                    soundEnabled = state.sound && !state.gameMuted,
                    paused = false,
                    intensity = 0f,
                    bossActive = false,
                    bossPhase2 = false,
                    musicVolume = state.gameMusicVol,
                    sfxVolume = state.gameSfxVol,
                    masterVolume = state.gameMasterVol,
                    voiceVolume = state.gameVoiceVol
                )
            }

            // Full-bleed illustrated Philippine fantasy atmosphere behind hub screens
            FolkloreWorldBackdrop(
                realm = meta.selectedRealm,
                mode = meta.selectedMode,
                reducedMotion = state.reducedMotion,
                graphicsQuality = state.gameGraphicsQuality,
                performanceMode = state.gamePerformanceMode,
                dimScene = destination != GameDestination.Home
            )

            val showBottomBar = destination in setOf(
                GameDestination.Home,
                GameDestination.Armory,
                GameDestination.Collection,
                GameDestination.Achievements,
                GameDestination.Profile
            )

            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = destination,
                        transitionSpec = {
                            if (state.reducedMotion) EnterTransition.None togetherWith ExitTransition.None
                            else fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                        },
                        label = "game_dest"
                    ) { dest ->
                        when (dest) {
                            GameDestination.Home -> FolkloreHomeMenu(
                                state = state,
                                atlas = atlas,
                                starter = starter,
                                audio = audio,
                                palette = palette,
                                onOpenProfile = { destination = GameDestination.Profile },
                                onOpenSettings = {
                                    settingsReturnDest = GameDestination.Home
                                    destination = GameDestination.Settings
                                },
                                onOpenModes = { destination = GameDestination.Modes },
                                onOpenCharacters = { destination = GameDestination.Characters },
                                onOpenShop = {
                                    armoryInitialSubTab = 1
                                    destination = GameDestination.Armory
                                },
                                onOpenWardrobe = {
                                    armoryInitialSubTab = 0
                                    destination = GameDestination.Armory
                                },
                                onOpenVault = {
                                    collectionInitialSection = 2
                                    destination = GameDestination.Collection
                                },
                                onExit = { nav.back() },
                                onStart = ::startRun
                            )
                            GameDestination.Armory -> FolkloreArmoryScreen(
                                state = state,
                                atlas = atlas,
                                audio = audio,
                                palette = palette,
                                nav = nav,
                                initialSubTab = armoryInitialSubTab,
                                onOpenVault = {
                                    collectionInitialSection = 2
                                    destination = GameDestination.Collection
                                }
                            )
                            GameDestination.Modes -> FolkloreModeSelectScreen(
                                state = state,
                                audio = audio,
                                palette = palette,
                                onBack = { destination = GameDestination.Home },
                                onStartMode = ::startRun
                            )
                            GameDestination.Characters -> FolkloreCharacterSelectScreen(
                                state = state,
                                atlas = atlas,
                                starter = starter,
                                audio = audio,
                                palette = palette,
                                onBack = { destination = GameDestination.Home },
                                onCustomizeLook = {
                                    armoryInitialSubTab = 2
                                    destination = GameDestination.Armory
                                },
                                onStartHunt = ::startRun
                            )
                            GameDestination.Collection -> FolkloreCollectionScreen(
                                state = state,
                                atlas = atlas,
                                audio = audio,
                                palette = palette,
                                nav = nav,
                                initialSection = collectionInitialSection,
                                onRevealLoot = { activeReveal = it }
                            )
                            GameDestination.Achievements -> FolkloreAchievementsScreen(
                                state = state,
                                audio = audio,
                                palette = palette
                            )
                            GameDestination.Profile -> FolkloreProfileScreen(
                                state = state,
                                atlas = atlas,
                                audio = audio,
                                palette = palette,
                                nav = nav,
                                onOpenVault = {
                                    collectionInitialSection = 2
                                    destination = GameDestination.Collection
                                },
                                onOpenSettings = {
                                    settingsReturnDest = GameDestination.Profile
                                    destination = GameDestination.Settings
                                }
                            )
                            GameDestination.Settings -> FolkloreSettingsScreen(
                                state = state,
                                audio = audio,
                                palette = palette,
                                onBack = { destination = settingsReturnDest }
                            )
                        }
                    }
                }

                if (showBottomBar) {
                    FolkloreBottomNavBar(
                        currentDest = destination,
                        pendingChests = meta.pendingChests,
                        palette = palette,
                        onSelect = { next ->
                            audio.play(SoundCue.ButtonClick)
                            if (next == GameDestination.Collection) collectionInitialSection = 0
                            if (next == GameDestination.Armory) armoryInitialSubTab = 0
                            destination = next
                        }
                    )
                }
            }
        } else {
            @Suppress("UNUSED_EXPRESSION") uiRevision
            GameWorld(
                engine = engine,
                state = state,
                atlas = atlas,
                audio = audio,
                palette = palette,
                paused = paused,
                onRevision = { uiRevision = it },
                onPause = {
                    audio.play(SoundCue.ButtonClick)
                    showPauseSettings = false
                    paused = true
                }
            )
            when {
                engine.state == RunState.Won || engine.state == RunState.Lost ->
                    ResultOverlay(
                        engine = engine,
                        state = state,
                        atlas = atlas,
                        palette = palette,
                        summary = lastRunSummary,
                        onOpenRewards = {
                            if (meta.pendingChests > 0) {
                                meta.pendingChests--
                                val rev = FolkloreLootEngine.openRewardChest(meta, kotlin.random.Random.Default, luckBonus = state.gameLuckRank * 0.08f)
                                rev.item.tamoCosmeticId?.let { if (it !in state.owned) state.owned.add(it) }
                                state.touchFolkloreMeta()
                                activeReveal = rev
                            } else {
                                claim()
                                started = false
                                claimed = false
                                paused = false
                                collectionInitialSection = 2
                                destination = GameDestination.Collection
                                runId++
                            }
                        },
                        onMainMenu = {
                            claim()
                            nav.notify("+${engine.rewardXp()} XP · +${engine.rewardCoins()} coins")
                            started = false
                            claimed = false
                            paused = false
                            destination = GameDestination.Home
                            runId++
                        },
                        onRetry = {
                            audio.play(SoundCue.StartRun)
                            claim()
                            claimed = false
                            paused = false
                            runId++
                        },
                        onShare = {
                            claim()
                            state.shareSource = "Bukang-Liwayway"
                            state.shareSessionId = ""
                            state.shareCharacter = true
                            state.shareRoute = null
                            state.shareRouteVisible = false
                            state.shareTemplateEnabled = true
                            if (state.sharePhoto == null) state.shareTemplate = "Black + red"
                            audio.play(SoundCue.ButtonClick)
                            nav.go(Route.Share)
                        }
                    )
                paused -> PauseOverlay(
                    engine = engine,
                    state = state,
                    atlas = atlas,
                    audio = audio,
                    palette = palette,
                    showSettings = showPauseSettings,
                    onOpenSettings = { showPauseSettings = true },
                    onCloseSettings = { showPauseSettings = false },
                    onResume = {
                        audio.play(SoundCue.ButtonClick)
                        paused = false
                    },
                    onRestart = {
                        audio.play(SoundCue.StartRun)
                        paused = false
                        claimed = false
                        runId++
                    },
                    onMainMenu = {
                        paused = false
                        started = false
                        claimed = false
                        destination = GameDestination.Home
                        runId++
                    }
                )
                engine.state == RunState.Chest -> ChestOverlay(engine, atlas, audio, palette, state.gameVibration && state.haptics) { uiRevision = engine.revision }
                engine.state == RunState.LevelUp -> LevelUpOverlay(engine, atlas, audio, palette, state.reducedMotion) { uiRevision = engine.revision }
            }
        }

        // Animated Achievement Unlock Banner overlay (hidden on ResultOverlay which has its own unlocks box)
        AnimatedVisibility(
            visible = achievementToast != null && engine.state != RunState.Won && engine.state != RunState.Lost,
            enter = if (state.reducedMotion) fadeIn() else slideInVertically { -it } + fadeIn(),
            exit = if (state.reducedMotion) fadeOut() else slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            achievementToast?.let { ach ->
                val rCol = rarityColor(ach.rarity)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .clip(FolkloreCardShape)
                        .background(Color.Black.copy(alpha = 0.96f))
                        .border(1.dp, palette.engravedBright, FolkloreCardShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(palette.dawnCrimson))
                    Glyph("trophy", Modifier.size(18.dp), Color.White)
                    Column(Modifier.weight(1f)) {
                        Text("UNLOCKED // ${ach.rarity.label}", fontFamily = LocalTamoType.current.mono, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = rCol)
                        Text(ach.title, fontFamily = LocalTamoType.current.heading, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text("+${ach.rewardFragments}F", fontFamily = LocalTamoType.current.mono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        activeReveal?.let { rev ->
            LootRevealOverlay(
                reveal = rev,
                atlas = atlas,
                audio = audio,
                reducedMotion = state.reducedMotion,
                onClose = { activeReveal = null }
            )
        }
    }
}

// ------------------------------------------------------------------- World & Portrait HUD

@Composable
private fun GameWorld(
    engine: FolkloreEngine,
    state: PrototypeState,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    paused: Boolean,
    onRevision: (Long) -> Unit,
    onPause: () -> Unit
) {
    var frame by remember { mutableLongStateOf(0L) }
    var hud by remember { mutableIntStateOf(0) }
    var moving by remember { mutableStateOf(false) }
    var facingLeft by remember { mutableStateOf(false) }
    var stickOrigin by remember { mutableStateOf<Offset?>(null) }
    var stickPos by remember { mutableStateOf(Offset.Zero) }
    var activeToast by remember(engine) { mutableStateOf<String?>(null) }
    var toastTimer by remember(engine) { mutableFloatStateOf(0f) }

    val pausedNow by rememberUpdatedState(paused)
    val measurer = rememberTextMeasurer()
    val popupStyle = TextStyle(fontFamily = LocalTamoType.current.mono, fontWeight = FontWeight.Bold, fontSize = if (state.gameHighReadability) 12.5.sp else 11.sp)
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(engine, paused, engine.revision) {
        if (paused || engine.state != RunState.Playing) {
            stickOrigin = null
            engine.moveInX = 0f
            engine.moveInY = 0f
        }
    }

    LaunchedEffect(engine) {
        var last = 0L
        var n = 0
        var lastState = engine.state
        var lastRevision = engine.revision
        var lastHurt = false
        while (true) {
            withFrameNanos { t ->
                val active = !pausedNow && engine.state == RunState.Playing
                if (last != 0L && active) {
                    val dt = ((t - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    engine.update(dt)
                    if (toastTimer > 0f) {
                        toastTimer -= dt
                        if (toastTimer <= 0f) activeToast = null
                    }
                    if (activeToast == null && engine.activeToastQueue.isNotEmpty()) {
                        activeToast = engine.activeToastQueue.removeFirst()
                        toastTimer = 2.8f
                    }
                }
                last = t
                if (active) frame = t
                n++

                if (engine.pendingCues.isNotEmpty()) {
                    for (c in engine.pendingCues) audio.play(c)
                    engine.pendingCues.clear()
                }
                if (n % 4 == 0 || engine.state != lastState) {
                    val hasBoss = engine.bossAlive || engine.enemies.any { it.elite && !it.dead }
                    val intensity = (engine.enemies.size / 22f).coerceIn(0f, 1f)
                    audio.updateMix(
                        soundEnabled = state.sound && !state.gameMuted,
                        paused = pausedNow || engine.state != RunState.Playing,
                        intensity = intensity,
                        bossActive = hasBoss,
                        bossPhase2 = engine.bossPhase2,
                        musicVolume = state.gameMusicVol,
                        sfxVolume = state.gameSfxVol,
                        masterVolume = state.gameMasterVol,
                        voiceVolume = state.gameVoiceVol
                    )
                }
                val isMoving = hypot(engine.moveInX, engine.moveInY) > 0.08f
                if (isMoving != moving) moving = isMoving
                if (abs(engine.faceX) > 0.15f) {
                    val left = engine.faceX < 0f
                    if (left != facingLeft) facingLeft = left
                }
                val useVib = state.gameVibration && state.haptics
                val isHurt = engine.hurtFlash > 0.2f
                if (useVib && isHurt && !lastHurt) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                lastHurt = isHurt
                if (useVib && engine.state != lastState && (engine.state == RunState.LevelUp || engine.state == RunState.Chest)) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                if (engine.revision != lastRevision) {
                    lastRevision = engine.revision
                    onRevision(lastRevision)
                    stickOrigin = null
                    engine.moveInX = 0f
                    engine.moveInY = 0f
                }
                if (n % 5 == 0 || engine.state != lastState) {
                    hud++
                    lastState = engine.state
                }
            }
        }
    }

    val density = LocalDensity.current.density
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().pointerInput(engine, state.gameTouchSensitivity, state.gameControlLayout) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (pausedNow || engine.state != RunState.Playing) return@awaitEachGesture
                val maxR = (54.dp.toPx() / state.gameTouchSensitivity.coerceIn(0.6f, 1.6f)).coerceIn(28f, 120f)
                var origin = if (state.gameControlLayout == 1) {
                    Offset(78.dp.toPx(), size.height - 96.dp.toPx())
                } else down.position
                stickOrigin = origin
                stickPos = down.position
                while (true) {
                    val ev = awaitPointerEvent()
                    if (pausedNow || engine.state != RunState.Playing) break
                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!c.pressed) break
                    var dx = c.position.x - origin.x
                    var dy = c.position.y - origin.y
                    val l = hypot(dx, dy)
                    if (l > maxR && state.gameControlLayout == 0) {
                        val k = (l - maxR) / l
                        origin = Offset(origin.x + dx * k, origin.y + dy * k)
                        dx = c.position.x - origin.x
                        dy = c.position.y - origin.y
                    }
                    val len = hypot(dx, dy)
                    if (len > 6f) {
                        engine.moveInX = (dx / maxR).coerceIn(-1f, 1f)
                        engine.moveInY = (dy / maxR).coerceIn(-1f, 1f)
                    } else {
                        engine.moveInX = 0f
                        engine.moveInY = 0f
                    }
                    stickOrigin = origin
                    stickPos = c.position
                    c.consume()
                }
                stickOrigin = null
                engine.moveInX = 0f
                engine.moveInY = 0f
            }
        }) {
            @Suppress("UNUSED_EXPRESSION") frame
            drawWorld(
                e = engine,
                atlas = atlas,
                density = density,
                measurer = measurer,
                popupStyle = popupStyle,
                shakeEnabled = state.gameScreenShake && !state.reducedMotion,
                vfxQuality = if (state.gamePerformanceMode) 0 else state.gameVfxQuality,
                graphicsQuality = if (state.gamePerformanceMode) 0 else state.gameGraphicsQuality,
                showThreatIndicators = state.gameDamageIndicators,
                dangerAccent = palette.dangerFill
            )
            // Render virtual joystick (anchored guide or active drag)
            val activeOrigin = stickOrigin ?: if (state.gameControlLayout == 1) Offset(78.dp.toPx(), size.height - 96.dp.toPx()) else null
            activeOrigin?.let { o ->
                val ringR = (50.dp.toPx() / state.gameTouchSensitivity.coerceIn(0.6f, 1.6f)).coerceIn(32f, 96f)
                val px = 3.dp.toPx()
                drawPixelRing(o.x, o.y, ringR, palette.ivoryText.copy(alpha = if (stickOrigin != null) 0.34f else 0.14f), pxSize = px, stepDeg = 10)
                if (stickOrigin != null) {
                    val kx = (stickPos.x / px).roundToInt() * px
                    val ky = (stickPos.y / px).roundToInt() * px
                    val knobPx = 11.dp.toPx()
                    drawRect(Color.Black.copy(alpha = 0.65f), Offset(kx - knobPx / 2f - px, ky - knobPx / 2f - px), Size(knobPx + px * 2f, knobPx + px * 2f))
                    drawRect(palette.ivoryText.copy(alpha = 0.92f), Offset(kx - knobPx / 2f, ky - knobPx / 2f), Size(knobPx, knobPx))
                }
            }
        }

        val heroMotion = if (moving && engine.state == RunState.Playing && !paused) CharacterMotion.Run else CharacterMotion.Idle
        Box(
            Modifier
                .align(Alignment.Center)
                .offset(y = (-18).dp)
                .width(68.dp)
                .graphicsLayer { scaleX = if (facingLeft) -1f else 1f }
        ) {
            Avatar(
                state.appearance,
                68.dp,
                motion = heroMotion,
                idle = !state.reducedMotion && !state.gamePerformanceMode && engine.state == RunState.Playing && !paused
            )
        }

        PortraitHud(
            engine = engine,
            atlas = atlas,
            palette = palette,
            buttonSizePref = state.gameButtonSize,
            stamp = hud,
            activeToast = activeToast,
            onPause = onPause
        )

        // LOWER THUMB ZONE: Bottom-Left Active Abilities Dock + Bottom-Right Radial Cooldown Skill Orb
        @Suppress("UNUSED_EXPRESSION") hud
        val wList = engine.weapons.entries.toList()
        val pList = engine.passives.entries.toList()
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .safeDrawingPadding()
                .padding(start = 12.dp, bottom = 14.dp, end = 92.dp)
                .clip(FolklorePillShape)
                .background(Color.Black.copy(alpha = 0.80f))
                .border(1.dp, palette.engravedBorder, FolklorePillShape)
                .padding(horizontal = 6.dp, vertical = 5.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            wList.forEach { entry ->
                EquippedMicroChip(
                    weapon = entry.key,
                    starBmp = atlas.starIcon,
                    lvl = entry.value,
                    evolved = engine.isEvolved(entry.key),
                    palette = palette
                )
            }
            pList.forEach { entry ->
                EquippedMicroChip(
                    passive = entry.key,
                    starBmp = atlas.starIcon,
                    lvl = entry.value,
                    evolved = false,
                    isPassive = true,
                    palette = palette
                )
            }
        }

        val cd = engine.activeCooldown
        val maxCd = (engine.hero.activeSkill.cooldownSec * engine.cooldownMul).coerceAtLeast(1f)
        val ready = cd <= 0.05f
        val cdFrac = if (ready) 1f else (1f - (cd / maxCd).coerceIn(0f, 1f))
        val skillAccent = skillElementColor(engine.hero.activeSkill)
        val skillSize = when (state.gameButtonSize) {
            0 -> 54.dp
            2 -> 74.dp
            else -> 64.dp
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .safeDrawingPadding()
                .padding(end = 14.dp, bottom = 14.dp)
                .size(skillSize)
                .clip(CircleShape)
                .background(if (ready) palette.stonePanel else Color.Black.copy(alpha = 0.84f))
                .clickable(enabled = ready && !paused && engine.state == RunState.Playing) {
                    engine.triggerActiveSkill()
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(palette.engravedBorder, style = stroke)
                if (ready) {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(skillAccent.copy(alpha = 0.28f), Color.Transparent)),
                        radius = size.minDimension * 0.48f
                    )
                }
                drawArc(
                    color = if (ready) skillAccent else Color.White.copy(alpha = 0.85f),
                    startAngle = -90f,
                    sweepAngle = 360f * cdFrac,
                    useCenter = false,
                    style = stroke
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                FolkloreSkillGraphic(
                    skill = engine.hero.activeSkill,
                    size = if (state.gameButtonSize == 2) 28.dp else 23.dp
                )
                Text(
                    if (ready) "SKILL" else "${cd.roundToInt()}s",
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (ready) Color.White else palette.slateAsh
                )
            }
        }
    }
}

@Composable
private fun PortraitHud(
    engine: FolkloreEngine,
    atlas: FolkloreAtlas,
    palette: FolklorePalette,
    buttonSizePref: Int,
    stamp: Int,
    activeToast: String?,
    onPause: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION") stamp
    val mono = LocalTamoType.current.mono
    val hpFrac = (engine.hp / engine.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val xpFrac = (engine.xp / engine.xpTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val pauseSize = when (buttonSizePref) {
        0 -> 40.dp
        2 -> 50.dp
        else -> 44.dp
    }

    Box(Modifier.fillMaxWidth().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // 1. Sleek Full-Width Monochromatic XP Track
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(palette.stoneRaised)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(xpFrac)
                        .fillMaxHeight()
                        .background(Color.White)
                )
            }

            // 2. Top Telemetry Bar: LV + HP | Dot-Matrix Stopwatch & Kills | Monochrome Pause
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(FolklorePillShape)
                    .background(Color.Black.copy(alpha = 0.84f))
                    .border(1.dp, palette.engravedBorder, FolklorePillShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "LV ${engine.level.toString().padStart(2, '0')}",
                            fontFamily = mono,
                            fontSize = if (palette.highReadability) 11.sp else 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.ivoryText
                        )
                        Text(
                            "${engine.hp.toInt()}/${engine.maxHp.toInt()}" + if (engine.shieldHp > 0f) "+${engine.shieldHp.toInt()}" else "",
                            fontFamily = mono,
                            fontSize = if (palette.highReadability) 10.5.sp else 9.5.sp,
                            color = if (hpFrac < 0.28f) palette.dangerFill else palette.slateAsh
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(palette.stoneRaised)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(hpFrac)
                                .fillMaxHeight()
                                .background(palette.dangerFill)
                        )
                        if (engine.shieldHp > 0f) {
                            val shFrac = (engine.shieldHp / engine.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            Box(Modifier.fillMaxWidth(shFrac).fillMaxHeight().background(Color.White.copy(alpha = 0.72f)))
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    DotValue(mmss(engine.time), fontSize = if (palette.highReadability) 18.sp else 16.sp, color = palette.ivoryText)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("STG ${engine.stageIndex}", fontFamily = mono, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            PixelSprite(atlas.skullIcon, 9.dp)
                            Text("${engine.kills}", fontFamily = mono, color = palette.ivoryText, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            PixelSprite(atlas.coin, 9.dp)
                            Text("${engine.coinsEarned}", fontFamily = mono, color = palette.slateAsh, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                val pauseInteraction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .size(pauseSize)
                        .tamoPressScale(pauseInteraction)
                        .clip(CircleShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.engravedBright, CircleShape)
                        .clickable(interactionSource = pauseInteraction, indication = LocalIndication.current, role = Role.Button, onClick = onPause),
                    contentAlignment = Alignment.Center
                ) {
                    Glyph("pause", Modifier.size(14.dp), Color.White)
                }
            }

            // 3. Boss or Elite Health Bar (monochrome frame with Nothing Red warning line)
            if (engine.bossAlive && engine.currentBossType != null) {
                val bType = engine.currentBossType!!
                val phaseLabel = if (engine.currentBossPhase == 0) "ENTERING" else "PHASE ${engine.currentBossPhase}"
                BossHudBar(
                    portrait = atlas.enemies[bType]?.a ?: atlas.chestLegendary,
                    name = "${bType.title.uppercase()} // $phaseLabel",
                    hp = engine.bossHp,
                    maxHp = engine.bossMax,
                    accent = palette.dangerFill,
                    palette = palette
                )
            } else {
                val mini = engine.enemies.toList().firstOrNull { it.elite && !it.dead && !it.type.boss }
                if (mini != null) {
                    BossHudBar(
                        portrait = atlas.spriteFor(mini.type, mini.skin, true).a,
                        name = "ELITE // ${mini.type.eliteTitle.ifBlank { mini.type.title }.uppercase()}",
                        hp = mini.hp,
                        maxHp = mini.maxHp,
                        accent = palette.ivoryText,
                        palette = palette
                    )
                }
            }

            if (engine.config.mode == GameMode.MythicalHunt) {
                val c = engine.config.contract
                Box(
                    Modifier
                        .align(Alignment.Start)
                        .clip(FolklorePillShape)
                        .background(Color.Black.copy(alpha = 0.84f))
                        .border(1.dp, palette.engravedBorder, FolklorePillShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "${c.targetEnemy.title}: ${engine.huntContractProgress}/${c.targetKills} · ELITES: ${engine.huntElitesProgress}/${c.targetElites}",
                        fontFamily = mono,
                        fontSize = 8.5.sp,
                        color = palette.ivoryText
                    )
                }
            }

            if (engine.bannerTimer > 0f && engine.bannerText.isNotBlank()) {
                Row(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.90f))
                        .border(1.dp, palette.engravedBright, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(palette.dawnCrimson))
                    Text(engine.bannerText, fontFamily = mono, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                }
            }

            if (activeToast != null) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.90f))
                        .border(1.dp, palette.engravedBright, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(activeToast, fontFamily = mono, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun EquippedMicroChip(
    weapon: WeaponId? = null,
    passive: PassiveId? = null,
    starBmp: ImageBitmap,
    lvl: Int,
    evolved: Boolean,
    isPassive: Boolean = false,
    palette: FolklorePalette = FolklorePalette()
) {
    val borderCol = when {
        evolved -> Color(0xFFFFCF4A)
        isPassive -> palette.engravedBorder
        else -> palette.engravedBorder
    }
    Row(
        Modifier
            .height(26.dp)
            .clip(SlotShape)
            .background(palette.stonePanel)
            .border(1.dp, borderCol, SlotShape)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        when {
            weapon != null -> FolkloreWeaponGraphic(weapon = weapon, evolved = evolved, size = 16.dp)
            passive != null -> FolklorePassiveGraphic(passive = passive, size = 15.dp)
        }
        if (evolved) PixelSprite(starBmp, 9.dp)
        else Text("$lvl", fontFamily = LocalTamoType.current.mono, color = if (isPassive) palette.slateAsh else Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BossHudBar(
    portrait: ImageBitmap,
    name: String,
    hp: Float,
    maxHp: Float,
    accent: Color,
    palette: FolklorePalette
) {
    val mono = LocalTamoType.current.mono
    val frac = (hp / maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(FolklorePillShape)
            .background(Color.Black.copy(alpha = 0.88f))
            .border(1.dp, accent.copy(alpha = 0.85f), FolklorePillShape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
                PixelSprite(portrait, 15.dp)
                Text(name, fontFamily = mono, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            }
            Text("${hp.toInt().coerceAtLeast(0)}/${maxHp.toInt().coerceAtLeast(1)}", fontFamily = mono, color = palette.slateAsh, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
        }
        NothingFlatMeter(fraction = frac, fillColor = accent, trackColor = palette.stoneRaised, height = 4.dp)
    }
}

@Composable
private fun SlotCell(weapon: WeaponId?, starBmp: ImageBitmap, lvl: Int, evolved: Boolean, palette: FolklorePalette = FolklorePalette()) {
    Box(
        Modifier
            .size(width = 40.dp, height = 28.dp)
            .clip(SlotShape)
            .background(palette.stonePanel)
            .border(1.dp, if (evolved) Color(0xFFFFCF4A) else palette.engravedBorder, SlotShape),
        contentAlignment = Alignment.Center
    ) {
        if (weapon != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                FolkloreWeaponGraphic(weapon = weapon, evolved = evolved, size = 18.dp)
                if (evolved) PixelSprite(starBmp, 10.dp)
                else Text("$lvl", fontFamily = LocalTamoType.current.mono, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PassiveCell(bmp: ImageBitmap?, lvl: Int, palette: FolklorePalette = FolklorePalette()) {
    Box(
        Modifier
            .size(width = 36.dp, height = 22.dp)
            .clip(SlotShape)
            .background(palette.stonePanel)
            .border(1.dp, palette.engravedBorder, SlotShape),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                PixelSprite(bmp, 12.dp)
                Text("$lvl", fontFamily = LocalTamoType.current.mono, color = palette.slateAsh, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ------------------------------------------------------------------ Nothing OS Overlays

@Composable
private fun LevelUpOverlay(
    engine: FolkloreEngine,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    reducedMotion: Boolean,
    onSync: () -> Unit
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val firstChoice = remember { FocusRequester() }
    val visibleChoices = remember(engine.choices) { engine.choices.take(3) }
    var confirmingIndex by remember(engine.choices) { mutableIntStateOf(-1) }

    LaunchedEffect(visibleChoices) { runCatching { firstChoice.requestFocus() } }
    LaunchedEffect(confirmingIndex) {
        if (confirmingIndex >= 0) {
            if (!reducedMotion) delay(160L)
            val chosen = confirmingIndex
            confirmingIndex = -1
            engine.choose(chosen)
            onSync()
        }
    }

    Dim {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(palette.dawnCrimson))
                Text("LEVEL ${engine.level.toString().padStart(2, '0')} // PICK 1 OF ${visibleChoices.size}", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh, letterSpacing = 1.sp)
            }
            DotValue("LEVEL UP", fontSize = 26.sp, color = palette.ivoryText)
        }

        NothingDotRule(leadRedDot = true)

        visibleChoices.forEachIndexed { i, u ->
            val isEvo = u.detail.contains("EVOLVE") || u.kind == 6
            val rarCol = if (isEvo) palette.dawnCrimson else rarityColor(u.rarity)
            val curLvl = u.weapon?.let { engine.weaponLevel(it) } ?: u.passive?.let { engine.passiveLevel(it) } ?: 0
            val lvlTag = when {
                isEvo -> "EVOLVE"
                u.kind == 0 || u.kind == 2 -> "NEW"
                curLvl > 0 -> "LV $curLvl -> ${curLvl + u.levelsGain}"
                else -> "SUPPLY"
            }
            var focused by remember { mutableStateOf(false) }
            val isConfirming = confirmingIndex == i
            val choiceInteraction = remember { MutableInteractionSource() }

            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .sizeIn(minHeight = 76.dp)
                    .tamoPressScale(choiceInteraction, enabled = confirmingIndex < 0)
                    .clip(FolkloreCardShape)
                    .background(if (isConfirming) Color.White else palette.stonePanel)
                    .border(
                        if (isConfirming || focused) 1.5.dp else 1.dp,
                        when {
                            isConfirming -> palette.dawnCrimson
                            focused -> palette.ivoryText
                            else -> palette.engravedBright
                        },
                        FolkloreCardShape
                    )
                    .let { if (i == 0) it.focusRequester(firstChoice) else it }
                    .onFocusChanged { focused = it.isFocused }
                    .focusable()
                    .clickable(interactionSource = choiceInteraction, indication = LocalIndication.current, enabled = confirmingIndex < 0, role = Role.Button) {
                        audio.play(SoundCue.ButtonClick)
                        confirmingIndex = i
                    }
            ) {
                Box(Modifier.width(3.dp).fillMaxHeight().background(rarCol))
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        Modifier
                            .size(50.dp)
                            .clip(FolklorePillShape)
                            .background(Color.Black)
                            .border(1.dp, if (isEvo) Color(0xFFFFCF4A) else rarCol.copy(alpha = 0.65f), FolklorePillShape),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            u.weapon != null -> FolkloreWeaponGraphic(weapon = u.weapon, evolved = isEvo, size = 36.dp)
                            u.passive != null -> FolklorePassiveGraphic(passive = u.passive, size = 32.dp)
                            else -> FolkloreMiscGraphic(kind = u.kind, size = 30.dp)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                u.title,
                                fontFamily = head,
                                color = if (isConfirming) Color.Black else palette.ivoryText,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                lvlTag,
                                fontFamily = mono,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isConfirming) palette.dawnCrimson else palette.ivoryText
                            )
                        }
                        Text(
                            u.detail,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = if (isConfirming) palette.engravedBright else palette.slateAsh,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        FolkloreRarityBadge(if (isEvo) Rarity.Legendary else u.rarity)
                    }
                }
            }
        }

        if (engine.rerollsLeft > 0) {
            FolkloreActionButton(
                "REROLL (${engine.rerollsLeft} LEFT)",
                palette,
                modifier = Modifier.fillMaxWidth(),
                enabled = confirmingIndex < 0
            ) {
                audio.play(SoundCue.ButtonClick)
                engine.reroll()
                onSync()
            }
        }
    }
}

@Composable
private fun ChestOverlay(
    engine: FolkloreEngine,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    hapticsEnabled: Boolean,
    onSync: () -> Unit
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val tier = engine.chestTier
    val rewards = engine.chestRewards
    val hasEvo = rewards.any { it.kind == 6 }
    val tierColor = if (hasEvo) GoldC else when (tier) {
        Rarity.Common -> Color.White
        else -> rarityColor(tier)
    }

    val reelEntries = remember {
        WeaponId.entries.map { it to null as PassiveId? } + PassiveId.entries.map { null as WeaponId? to it }
    }

    var rolling by remember(rewards) { mutableStateOf(true) }
    var reelIndex by remember(rewards) { mutableIntStateOf(0) }
    var revealedCount by remember(rewards) { mutableIntStateOf(0) }
    var displayedCoins by remember(rewards) { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    val actionFocus = remember { FocusRequester() }

    LaunchedEffect(rolling, revealedCount) {
        if (!rolling && revealedCount >= rewards.size) runCatching { actionFocus.requestFocus() }
    }

    LaunchedEffect(rewards) {
        val ticks = when (rewards.size) {
            5 -> 20
            3 -> 14
            else -> 9
        }
        for (step in 0 until ticks) {
            if (!rolling) break
            reelIndex = (reelIndex + 1) % reelEntries.size
            displayedCoins = (engine.chestBonusCoins * (step + 1) / ticks)
            audio.play(SoundCue.ChestTick)
            if (hapticsEnabled && step % 2 == 0) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            delay(42L + (step * step / 3).toLong())
        }
        rolling = false
        displayedCoins = engine.chestBonusCoins
        audio.play(
            when (tier) {
                Rarity.Legendary -> SoundCue.RevealLegendary
                Rarity.Epic -> SoundCue.RevealEpic
                Rarity.Rare -> SoundCue.RevealRare
                Rarity.Uncommon -> SoundCue.RevealUncommon
                Rarity.Common -> SoundCue.ChestOpen
            }
        )
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        for (k in 1..rewards.size) {
            revealedCount = k
            delay(150L)
        }
    }

    Dim {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(FolkloreCardShape)
                .background(palette.stonePanel)
                .border(1.5.dp, tierColor, FolkloreCardShape)
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val chestBmp = when {
                !rolling -> atlas.chestOpen
                tier == Rarity.Legendary -> atlas.chestLegendary
                tier == Rarity.Epic -> atlas.chestEpic
                tier == Rarity.Rare -> atlas.chestRare
                tier == Rarity.Uncommon -> atlas.chestUncommon
                else -> atlas.chest
            }
            PixelSprite(chestBmp, 64.dp)
            FolkloreRarityBadge(
                tier,
                when {
                    hasEvo -> "EVOLUTION RELIC"
                    tier == Rarity.Legendary -> "LEGENDARY · 5X"
                    tier == Rarity.Epic || tier == Rarity.Rare -> "${tier.label} · ${rewards.size}X"
                    else -> "${tier.label} CHEST"
                }
            )
            DotValue("RELIC CHEST", fontSize = 24.sp, color = Color.White)
            Text("+$displayedCoins COINS · +20 HP", fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh)
        }

        if (rolling) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(FolkloreCardShape)
                        .background(Color.Black)
                        .border(1.5.dp, tierColor, FolkloreCardShape),
                    contentAlignment = Alignment.Center
                ) {
                    val (rw, rp) = reelEntries[reelIndex]
                    when {
                        rw != null -> FolkloreWeaponGraphic(weapon = rw, size = 48.dp)
                        rp != null -> FolklorePassiveGraphic(passive = rp, size = 44.dp)
                    }
                }
            }
            FolkloreActionButton("SKIP ROLL", palette, modifier = Modifier.fillMaxWidth()) {
                rolling = false
                displayedCoins = engine.chestBonusCoins
                revealedCount = rewards.size
            }
        } else {
            rewards.take(revealedCount).forEach { u ->
                val uCol = if (u.kind == 6) GoldC else tierColor
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(FolklorePillShape)
                        .background(palette.stonePanel)
                        .border(1.dp, uCol.copy(alpha = 0.7f), FolklorePillShape)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(FolklorePillShape)
                            .background(Color.Black)
                            .border(1.dp, uCol.copy(alpha = 0.55f), FolklorePillShape),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            u.weapon != null -> FolkloreWeaponGraphic(weapon = u.weapon, evolved = u.kind == 6, size = 32.dp)
                            u.passive != null -> FolklorePassiveGraphic(passive = u.passive, size = 30.dp)
                            else -> FolkloreMiscGraphic(kind = u.kind, size = 28.dp)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(u.title, fontFamily = head, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        Text(u.detail, fontSize = 12.sp, color = palette.slateAsh)
                    }
                }
            }
            if (revealedCount >= rewards.size) {
                FolklorePrimaryPlayButton(
                    label = "COLLECT",
                    palette = palette,
                    showPlayIcon = false,
                    modifier = Modifier.focusRequester(actionFocus),
                    onClick = { engine.dismissChest(); onSync() }
                )
            }
        }
    }
}

@Composable
private fun PauseOverlay(
    engine: FolkloreEngine,
    state: PrototypeState,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    showSettings: Boolean,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    if (showSettings) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.96f))) {
            FolkloreSettingsScreen(state, audio, palette, onBack = onCloseSettings)
        }
        return
    }

    var pendingConfirm by remember { mutableStateOf<String?>(null) } // "restart" | "menu"
    val mono = LocalTamoType.current.mono
    val resumeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { resumeFocus.requestFocus() } }

    // Lighter 74% dim overlay so gameplay arena subtly shows behind Pause menu
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.76f))
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(FolkloreCardShape)
                    .background(palette.stonePanel.copy(alpha = 0.94f))
                    .border(1.dp, palette.engravedBorder, FolkloreCardShape)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(palette.dawnCrimson))
                    Text("${engine.config.mode.title.uppercase()} // STAGE ${engine.stageIndex}", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh)
                }
                DotValue("PAUSED", fontSize = 26.sp, color = palette.ivoryText)

                Row(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.engravedBorder, FolklorePillShape)
                        .background(Color.Black, FolklorePillShape)
                        .padding(vertical = 10.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IntroStat("TIME", mmss(engine.time))
                    IntroStat("KILLS", engine.kills.toString())
                    IntroStat("LEVEL", "LV ${engine.level}")
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val wList = engine.weapons.entries.toList()
                    for (i in 0 until FolkloreEngine.MAX_WEAPONS) {
                        val entry = wList.getOrNull(i)
                        SlotCell(
                            weapon = entry?.key,
                            starBmp = atlas.starIcon,
                            lvl = entry?.value ?: 0,
                            evolved = entry != null && engine.isEvolved(entry.key),
                            palette = palette
                        )
                    }
                }
            }

            if (pendingConfirm != null) {
                val isRestart = pendingConfirm == "restart"
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(FolkloreCardShape)
                        .background(palette.stonePanel)
                        .border(1.dp, palette.dawnCrimson, FolkloreCardShape)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        if (isRestart) "RESTART ACTIVE RUN?" else "EXIT TO MAIN MENU?",
                        fontFamily = mono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.dawnCrimson
                    )
                    Text(
                        if (isRestart) "Progress in the current run will reset to 00:00."
                        else "Leaving now ends the active survival run.",
                        fontSize = 12.5.sp,
                        color = palette.slateAsh
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FolkloreActionButton("CANCEL", palette, Modifier.weight(1f)) { pendingConfirm = null }
                        FolklorePrimaryPlayButton(
                            label = if (isRestart) "CONFIRM RESTART" else "CONFIRM EXIT",
                            palette = palette,
                            showPlayIcon = false,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                pendingConfirm = null
                                if (isRestart) onRestart() else onMainMenu()
                            }
                        )
                    }
                }
            } else {
                FolkloreActionButton(
                    label = "RESUME",
                    palette = palette,
                    inverted = true,
                    modifier = Modifier.fillMaxWidth().focusRequester(resumeFocus),
                    onClick = onResume
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FolkloreActionButton("RESTART", palette, Modifier.weight(1f)) {
                        audio.play(SoundCue.ButtonClick)
                        pendingConfirm = "restart"
                    }
                    FolkloreActionButton("SETTINGS", palette, Modifier.weight(1f)) {
                        audio.play(SoundCue.ButtonClick)
                        onOpenSettings()
                    }
                }
                FolkloreActionButton("EXIT", palette, accent = palette.dawnCrimson, modifier = Modifier.fillMaxWidth()) {
                    audio.play(SoundCue.ButtonClick)
                    pendingConfirm = "menu"
                }
            }
        }
    }
}

@Composable
private fun ResultOverlay(
    engine: FolkloreEngine,
    state: PrototypeState,
    atlas: FolkloreAtlas,
    palette: FolklorePalette,
    summary: RunSummaryNotes,
    onOpenRewards: () -> Unit,
    onMainMenu: () -> Unit,
    onRetry: () -> Unit,
    onShare: () -> Unit
) {
    val win = engine.won
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val claimFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { claimFocus.requestFocus() } }

    Dim {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(FolkloreCardShape)
                .background(palette.stonePanel)
                .border(1.dp, if (win) Color.White else palette.dawnCrimson, FolkloreCardShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (win) Color.White else palette.dawnCrimson))
                    Text(
                        if (win) "DAWN BREAKS // VICTORY" else "DEFEAT // SHADOW PREVAILS",
                        fontFamily = mono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (win) Color.White else palette.dawnCrimson,
                        letterSpacing = 1.sp
                    )
                }
                if (summary.isNewBestTime) {
                    Text("NEW BEST", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.dawnCrimson)
                } else if (summary.previousBestSeconds > 0) {
                    Text("BEST ${mmss(max(summary.previousBestSeconds, engine.time.toInt()).toFloat())}", fontFamily = mono, fontSize = 9.5.sp, color = palette.slateAsh)
                }
            }

            DotValue(
                if (win) "VICTORY" else "GAME OVER",
                fontSize = 30.sp,
                color = Color.White
            )

            Text(
                if (win) "${engine.config.mode.title} Cleared · ${engine.bossesSlainCount} Bosses Defeated"
                else "Survived ${mmss(engine.time)} in ${engine.currentRealm.title}",
                fontSize = 12.5.sp,
                color = palette.slateAsh
            )

            NothingDotRule(leadRedDot = !win)

            Row(
                Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.engravedBorder, FolklorePillShape)
                    .background(Color.Black, FolklorePillShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IntroStat("TIME", mmss(engine.time))
                IntroStat("KILLS", engine.kills.toString())
                IntroStat("LEVEL", engine.level.toString())
                IntroStat("BOSSES", engine.bossesSlainCount.toString())
            }

            Text(
                "+${engine.rewardXp()} XP  ·  +${engine.rewardCoins()} COINS  ·  +${engine.fragmentsEarned}F  ·  +${engine.earnedLootChests} CHESTS",
                fontFamily = mono,
                color = Color.White,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (summary.unlockedAchievements.isNotEmpty() || summary.unlockedSkins.isNotEmpty() || summary.newlyDiscovered.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(FolkloreCardShape)
                    .background(palette.stonePanel)
                    .border(1.dp, palette.engravedBorder, FolkloreCardShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("DISCOVERIES & UNLOCKS", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.ivoryText)
                if (summary.newlyDiscovered.isNotEmpty()) {
                    val shown = summary.newlyDiscovered.take(4).joinToString(", ") { it.title }
                    val extra = (summary.newlyDiscovered.size - 4).coerceAtLeast(0)
                    Text(
                        "Bestiary (${summary.newlyDiscovered.size}): $shown" + if (extra > 0) " +$extra" else "",
                        fontFamily = mono,
                        fontSize = 10.sp,
                        color = palette.slateAsh
                    )
                }
                summary.unlockedSkins.take(3).forEach { sk ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Skin: ${sk.title}", fontFamily = mono, fontSize = 10.sp, color = palette.ivoryText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        FolkloreRarityBadge(sk.rarity, useRarityColor = true)
                    }
                }
                summary.unlockedAchievements.take(3).forEach { a ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${a.title} (+${a.rewardFragments}F)", fontFamily = mono, fontSize = 10.sp, color = palette.ivoryText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        FolkloreRarityBadge(a.rarity, useRarityColor = true)
                    }
                }
                val totalExtras = (summary.unlockedSkins.size - 3).coerceAtLeast(0) + (summary.unlockedAchievements.size - 3).coerceAtLeast(0)
                if (totalExtras > 0) {
                    Text("+$totalExtras additional rewards added to Collection.", fontFamily = mono, fontSize = 9.5.sp, color = palette.slateAsh)
                }
            }
        }

        if (engine.weaponDamage.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(FolkloreCardShape)
                    .background(palette.stonePanel)
                    .border(1.dp, palette.engravedBorder, FolkloreCardShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("ARSENAL DAMAGE", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh)
                engine.weaponDamage.entries.sortedByDescending { it.value }.take(4).forEach { (w, dmg) ->
                    val evo = engine.isEvolved(w)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FolkloreWeaponGraphic(weapon = w, evolved = evo, size = 22.dp)
                        if (evo) PixelSprite(atlas.starIcon, 11.dp)
                        Text(
                            if (evo) w.evolvedTitle else "${w.title} Lv${engine.weaponLevel(w)}",
                            Modifier.weight(1f),
                            fontFamily = head,
                            fontSize = 13.sp,
                            color = palette.ivoryText
                        )
                        Text("${dmg.toInt()}", fontFamily = mono, fontSize = 10.5.sp, color = palette.slateAsh)
                    }
                }
            }
        }

        FolklorePrimaryPlayButton(
            label = if (win) "PLAY AGAIN" else "RETRY",
            palette = palette,
            modifier = Modifier.focusRequester(claimFocus),
            onClick = onRetry
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FolkloreActionButton(
                label = if (state.folkloreMeta.pendingChests > 0) "VIEW REWARDS (${state.folkloreMeta.pendingChests})" else "VIEW REWARDS",
                palette = palette,
                inverted = state.folkloreMeta.pendingChests > 0,
                modifier = Modifier.weight(1f),
                onClick = onOpenRewards
            )
            FolkloreActionButton(
                label = "MAIN MENU",
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = onMainMenu
            )
        }
        FolkloreActionButton("SHARE HUNT", palette, modifier = Modifier.fillMaxWidth(), onClick = onShare)
    }
}

// ----------------------------------------------------------------- World Rendering

private fun DrawScope.drawWorld(
    e: FolkloreEngine,
    atlas: FolkloreAtlas,
    density: Float,
    measurer: TextMeasurer,
    popupStyle: TextStyle,
    shakeEnabled: Boolean,
    vfxQuality: Int,
    graphicsQuality: Int,
    showThreatIndicators: Boolean,
    dangerAccent: Color
) {
    val realm = e.currentRealm
    val baseSky = Color(realm.bgHex)
    val eventTint = when {
        e.activeEvent == WorldEventType.BloodMoon || (e.bossPhase2 && e.bossAlive) -> EclipseBg
        else -> baseSky
    }
    drawRect(eventTint)
    val w = size.width / density
    val h = size.height / density

    val (sx, sy) = if (!shakeEnabled) (0f to 0f) else e.shakeOffset(e.time, maxPx = 11f)

    scale(density, density, Offset.Zero) {
        translate(w / 2f - e.px + sx, h / 2f - e.py + sy) {
            drawGroundAndProps(e, atlas, w, h, realm, graphicsQuality)

            for (d in e.decals.toList()) {
                if (abs(d.x - e.px) > w / 2f + d.radius || abs(d.y - e.py) > h / 2f + d.radius) continue
                val fade = (d.life / d.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                when (d.kind) {
                    0 -> {
                        drawPixel(atlas.shadowLarge, d.x, d.y, (d.radius / 9f).coerceIn(0.8f, 2f))
                        drawPixelRing(d.x, d.y, d.radius * 0.68f, GoldC.copy(alpha = 0.42f * fade), pxSize = 2.5f, stepDeg = 18)
                    }
                    1 -> {
                        drawPixel(atlas.shadowLarge, d.x, d.y, (d.radius / 8f).coerceIn(1f, 2.4f))
                        for (k in 0..5) {
                            val a = k * 1.047f + 0.3f
                            for (st in 1..4) {
                                val rx = ((d.x + cos(a) * d.radius * (st / 4f)) / 3f).roundToInt() * 3f
                                val ry = ((d.y + sin(a) * d.radius * (st / 4f)) / 3f).roundToInt() * 3f
                                drawRect(dangerAccent.copy(alpha = 0.6f * fade), Offset(rx, ry), Size(3f, 3f))
                            }
                        }
                    }
                    else -> drawPixelRing(d.x, d.y, d.radius, Color(0xFFB78CFF).copy(alpha = 0.48f * fade), pxSize = 2.5f, stepDeg = 16)
                }
            }

            for (gh in e.groundHazards.toList()) {
                if (abs(gh.x - e.px) > w / 2f + gh.radius || abs(gh.y - e.py) > h / 2f + gh.radius) continue
                val hazCol = when (gh.kind) {
                    0 -> Color(0xFFD99B4A)
                    1 -> EpicPurple
                    2 -> UncommonGreen
                    else -> Color(0xFFFF6E38)
                }
                if (gh.telegraph > 0f) {
                    drawPixelRing(gh.x, gh.y, gh.radius, hazCol.copy(alpha = 0.85f), pxSize = 3f, stepDeg = 16)
                } else {
                    val fade = (gh.life / gh.maxLife.coerceAtLeast(0.01f)).coerceIn(0.2f, 1f)
                    val step = 10f
                    val rSq = (gh.radius * 0.88f) * (gh.radius * 0.88f)
                    var dy = -gh.radius + 4f
                    while (dy <= gh.radius - 4f) {
                        var dx = -gh.radius + 4f
                        while (dx <= gh.radius - 4f) {
                            if (dx * dx + dy * dy <= rSq && (((dx.toInt() + dy.toInt()) and 1) == 0)) {
                                drawRect(hazCol.copy(alpha = 0.36f * fade), Offset(gh.x + dx, gh.y + dy), Size(3f, 3f))
                            }
                            dx += step
                        }
                        dy += step
                    }
                    drawPixelRing(gh.x, gh.y, gh.radius, hazCol.copy(alpha = 0.78f * fade), pxSize = 3f, stepDeg = 12)
                }
            }

            for (fl in e.flasks.toList()) {
                val p = fl.progress.coerceIn(0f, 1f)
                val fx = fl.startX + (fl.targetX - fl.startX) * p
                val fy = fl.startY + (fl.targetY - fl.startY) * p
                val arcLift = sin(p * PI.toFloat()) * 40f
                drawPixel(atlas.shadowSmall, fx, fy + 1f, 1f)
                rotate(p * 360f, Offset(fx, fy - arcLift)) {
                    drawPixel(atlas.tubig, fx, fy - arcLift, 1.4f)
                }
            }

            for (pool in e.pools.toList()) {
                if (abs(pool.x - e.px) > w / 2f + pool.radius || abs(pool.y - e.py) > h / 2f + pool.radius) continue
                val fade = (pool.life / pool.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                val c = if (pool.kind == 1) Color(0xFFFF7A33) else if (pool.evolved) GoldC else DiwaC
                val pulseR = pool.radius * (0.94f + 0.06f * sin(e.time * 6f))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(c.copy(alpha = 0.34f * fade), c.copy(alpha = 0.12f * fade), Color.Transparent),
                        center = Offset(pool.x, pool.y),
                        radius = pulseR
                    ),
                    radius = pulseR,
                    center = Offset(pool.x, pool.y)
                )
                drawCircle(c.copy(alpha = 0.65f * fade), pulseR, Offset(pool.x, pool.y), style = Stroke(2f))
                drawPixelRing(pool.x, pool.y, pool.radius * 0.55f, c.copy(alpha = 0.45f * fade), pxSize = 2.5f, stepDeg = 30, phaseOffset = e.time * 1.6f)
            }

            for (bs in e.bossStrikes.toList()) {
                val p = (1f - bs.timer / bs.maxTimer.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                val ringC = if (bs.hurtsEnemies) RareBlue else dangerAccent
                drawCircle(ringC.copy(alpha = 0.14f), bs.radius, Offset(bs.x, bs.y))
                drawCircle(ringC.copy(alpha = 0.85f), bs.radius, Offset(bs.x, bs.y), style = Stroke(2.2f))
                drawCircle(GoldC.copy(alpha = 0.85f), bs.radius * p, Offset(bs.x, bs.y), style = Stroke(2f))
            }

            for (bb in e.bossBeams.toList()) {
                val isFiring = bb.timer <= 0f
                val col = when {
                    isFiring && bb.kind == 0 -> GoldC
                    isFiring -> Color(0xFF4AF2D8)
                    else -> dangerAccent.copy(alpha = 0.65f)
                }
                val dx = bb.x2 - bb.x1
                val dy = bb.y2 - bb.y1
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                val stepPx = if (isFiring) 5f else 9f
                val steps = (dist / stepPx).toInt().coerceAtMost(96)
                val pxSz = if (isFiring) (bb.width * 0.55f).coerceIn(5f, 12f) else 4f
                for (i in 0..steps) {
                    val frac = i / steps.coerceAtLeast(1).toFloat()
                    val bx = ((bb.x1 + dx * frac) / 3f).roundToInt() * 3f
                    val by = ((bb.y1 + dy * frac) / 3f).roundToInt() * 3f
                    drawRect(col, Offset(bx - pxSz / 2f, by - pxSz / 2f), Size(pxSz, pxSz))
                    if (isFiring && i % 2 == 0) {
                        val coreSz = (pxSz * 0.48f).coerceAtLeast(2.5f)
                        drawRect(Color.White, Offset(bx - coreSz / 2f, by - coreSz / 2f), Size(coreSz, coreSz))
                    }
                }
            }

            val ar = e.auraRadius()
            if (ar > 0f) {
                val wardColor = Color(0xFF8BE8A2)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.Transparent, wardColor.copy(alpha = 0.08f), wardColor.copy(alpha = 0.16f)),
                        center = Offset(e.px, e.py),
                        radius = ar
                    ),
                    radius = ar,
                    center = Offset(e.px, e.py)
                )
                drawCircle(wardColor.copy(alpha = 0.48f), ar, Offset(e.px, e.py), style = Stroke(1.8f))
                val dots = if (vfxQuality == 0) 10 else 18
                for (i in 0 until dots) {
                    val a = e.time * 0.9f + i * (2f * PI.toFloat() / dots)
                    val ax = e.px + cos(a) * ar
                    val ay = e.py + sin(a) * ar
                    drawCircle(Color(0xFFC06EFF).copy(alpha = 0.72f), 2.2f, Offset(ax, ay))
                }
            }

            for (pr in e.props.toList()) {
                if (pr.dead || abs(pr.x - e.px) > w / 2f + 24f || abs(pr.y - e.py) > h / 2f + 24f) continue
                drawPixel(atlas.shadowSmall, pr.x, pr.y + 7f, 1.7f)
                drawPixel(atlas.banga, pr.x, pr.y, 1.8f)
            }

            for (p in e.pickups.toList()) {
                if (abs(p.x - e.px) > w / 2f + 28f || abs(p.y - e.py) > h / 2f + 28f) continue
                val bob = sin(e.time * 5f + p.x * 0.1f) * 1.5f
                when (p.kind) {
                    0 -> drawPixel(if (p.value >= 3) atlas.diwaGold else atlas.diwaCyan, p.x, p.y + bob, 1.5f)
                    1 -> drawPixel(atlas.coin, p.x, p.y + bob, 1.5f)
                    2 -> drawPixel(atlas.suman, p.x, p.y + bob, 1.7f)
                    3 -> {
                        val glowC = rarityColor(p.tier)
                        drawPixelRing(p.x, p.y, 18f, glowC.copy(alpha = 0.7f), pxSize = 3f, stepDeg = 30, phaseOffset = e.time * 2f)
                        drawPixel(atlas.shadowMed, p.x, p.y + 9f, 1.5f)
                        val cBmp = when (p.tier) {
                            Rarity.Legendary -> atlas.chestLegendary
                            Rarity.Epic -> atlas.chestEpic
                            Rarity.Rare -> atlas.chestRare
                            Rarity.Uncommon -> atlas.chestUncommon
                            Rarity.Common -> atlas.chest
                        }
                        drawPixel(cBmp, p.x, p.y + bob * 0.6f, 2.1f)
                    }
                    4 -> drawPixel(atlas.magnet, p.x, p.y + bob, 1.7f)
                    5 -> drawPixel(atlas.rosary, p.x, p.y + bob, 1.8f)
                    7 -> drawPixel(atlas.fragmentIcon, p.x, p.y + bob, 1.7f)
                    else -> drawPixel(atlas.clock, p.x, p.y + bob, 1.7f)
                }
            }

            val auraCfg = e.config.aura
            if (auraCfg != GameAuraId.None && vfxQuality >= 1) {
                val auraCol = Color(auraCfg.colorHex)
                drawPixelRing(e.px, e.py - 4f, 34f + sin(e.time * 4f) * 3f, auraCol.copy(alpha = 0.45f), pxSize = 3f, stepDeg = 15, phaseOffset = e.time * 1.4f)
            }
            if (e.shieldHp > 0f) {
                drawPixelRing(e.px, e.py - 12f, 26f, RareBlue.copy(alpha = 0.8f), pxSize = 3f, stepDeg = 15, phaseOffset = -e.time * 2f)
            }
            drawPixelRing(e.px, e.py - 8f, 44f, Color(0xFFFFD88A).copy(alpha = 0.08f), pxSize = 3f, stepDeg = 18)
            drawPixel(atlas.shadowMed, e.px, e.py + 1f, 1.7f)
            if (e.hurtFlash > 0f) drawPixelRing(e.px, e.py - 12f, 20f, dangerAccent.copy(alpha = (e.hurtFlash * 1.8f).coerceIn(0f, 1f)), pxSize = 3f, stepDeg = 15)

            val sorted = e.enemies.toList().sortedBy { it.y }
            val frozen = e.freezeTimer > 0f
            for (en in sorted) {
                if (en.chargeTelegraph > 0f) {
                    val pulse = 0.45f + 0.55f * sin(e.time * 24f)
                    for (step in 1..10) {
                        val pxStep = en.x + en.chargeVx * (step * 14f)
                        val pyStep = en.y + en.chargeVy * (step * 14f)
                        drawRect(dangerAccent.copy(alpha = pulse * 0.85f), Offset(pxStep - 3f, pyStep - 3f), Size(6f, 6f))
                    }
                }
                if (abs(en.x - e.px) > w / 2f + 90f || abs(en.y - e.py) > h / 2f + 90f) continue
                drawEnemySprite(en, atlas, e.time, frozen, e.bossPhase2)
            }

            val skinTrail = Color(e.config.weaponSkin.trailHex)
            for (p in e.projectiles.toList()) {
                if (abs(p.x - e.px) > w / 2f + 24f || abs(p.y - e.py) > h / 2f + 24f) continue
                val spd = hypot(p.vx, p.vy).coerceAtLeast(1f)
                val tx = -p.vx / spd
                val ty = -p.vy / spd
                when (p.kind) {
                    0 -> {
                        drawLine(skinTrail.copy(alpha = 0.5f), Offset(p.x, p.y), Offset(p.x + tx * 12f, p.y + ty * 12f), 2.5f, cap = StrokeCap.Round)
                        drawPixel(atlas.salt, p.x, p.y, 1.05f)
                    }
                    2 -> {
                        drawLine(skinTrail.copy(alpha = 0.65f), Offset(p.x, p.y), Offset(p.x + tx * 18f, p.y + ty * 18f), 2.8f, cap = StrokeCap.Round)
                        val deg = atan2(p.vy, p.vx) * 180f / PI.toFloat() + 45f
                        rotate(deg, Offset(p.x, p.y)) { drawPixel(atlas.balisong, p.x, p.y, 1.15f) }
                    }
                    3 -> {
                        drawCircle(GoldC.copy(alpha = 0.35f), 9f, Offset(p.x, p.y))
                        drawPixel(atlas.bossOrb, p.x, p.y, 1.9f)
                    }
                    4 -> {
                        drawCircle(DiwaC.copy(alpha = 0.25f), 9f, Offset(p.x, p.y))
                        drawPixelRing(p.x, p.y, 8f, DiwaC.copy(alpha = 0.7f), pxSize = 2f, stepDeg = 60)
                        drawPixel(atlas.anitoSpirit, p.x, p.y, 1.05f)
                    }
                    5 -> {
                        drawCircle(Color(0xFFFF6E38).copy(alpha = 0.32f), 9f, Offset(p.x, p.y))
                        drawLine(Color(0xFFFFA94D).copy(alpha = 0.65f), Offset(p.x, p.y), Offset(p.x + tx * 14f, p.y + ty * 14f), 3.2f, cap = StrokeCap.Round)
                        drawPixel(atlas.ancestralFlame, p.x, p.y, 1.10f)
                    }
                    6 -> {
                        drawLine(UncommonGreen.copy(alpha = 0.75f), Offset(p.x, p.y), Offset(p.x + tx * 14f, p.y + ty * 14f), 2.2f, cap = StrokeCap.Round)
                        drawPixel(atlas.sumpit, p.x, p.y, 1.0f)
                    }
                    7 -> {
                        drawLine(Color(0xFFFFCF4A).copy(alpha = 0.45f), Offset(p.x, p.y), Offset(p.x + tx * 20f, p.y + ty * 20f), 2.6f, cap = StrokeCap.Round)
                        val deg = atan2(p.vy, p.vx) * 180f / PI.toFloat() + 45f
                        rotate(deg, Offset(p.x, p.y)) { drawPixel(atlas.sibat, p.x, p.y, 1.25f) }
                    }
                    else -> {
                        drawCircle(Color(0xFFB54DFF).copy(alpha = 0.25f), 8f, Offset(p.x, p.y))
                        drawPixel(atlas.spiritBolt, p.x, p.y, 1.3f)
                    }
                }
            }

            for (pt in e.orbitAmulets()) {
                val (ax, ay) = pt
                val trailA = atan2(ay - e.py, ax - e.px) - 0.18f
                val rOrb = e.orbitRadius()
                drawLine(
                    GoldC.copy(alpha = 0.55f),
                    Offset(ax, ay),
                    Offset(e.px + cos(trailA) * rOrb, e.py + sin(trailA) * rOrb),
                    3.2f,
                    cap = StrokeCap.Round
                )
                drawCircle(GoldC.copy(alpha = 0.20f), 11f, Offset(ax, ay))
                drawPixel(atlas.anting, ax, ay, 1.25f)
            }

            if (vfxQuality >= 1) {
                val step = if (vfxQuality == 1) 2 else 1
                val fxList = e.fx.toList()
                var i = 0
                while (i < fxList.size) {
                    drawFx(fxList[i], e.config.weaponSkin, e.config.deathEffect)
                    i += step
                }
            }

            for (pop in e.popups.toList()) {
                if (abs(pop.x - e.px) > w / 2f + 20f || abs(pop.y - e.py) > h / 2f + 20f) continue
                val alpha = (pop.life / 0.55f).coerceIn(0f, 1f)
                val col = when {
                    pop.isHeal -> UncommonGreen
                    pop.critical -> GoldC
                    else -> Color.White
                }.copy(alpha = alpha)
                val txt = if (pop.isHeal) "+${pop.value}" else pop.value.toString()
                drawText(measurer, txt, Offset(pop.x - 7f, pop.y - 7f), style = popupStyle.copy(color = Color.Black.copy(alpha = alpha * 0.9f)))
                drawText(measurer, txt, Offset(pop.x - 8f, pop.y - 8f), style = popupStyle.copy(color = col))
            }

            if (vfxQuality >= 1) drawRealmWeather(e, w, h, realm, vfxQuality)
            if (graphicsQuality >= 1 && (e.activeEvent == WorldEventType.BaleteMist || realm == RealmTheme.MistMountain)) {
                drawMistRibbons(e, atlas, w, h)
            }
        }

        if (showThreatIndicators) {
            for (p in e.pickups.toList()) if (p.kind == 3) drawEdgeMarker(p.x - e.px, p.y - e.py, w, h, rarityColor(p.tier))
            for (en in e.enemies.toList()) {
                if (en.type.boss) drawEdgeMarker(en.x - e.px, en.y - e.py, w, h, dangerAccent)
                else if (en.elite && !en.dead) drawEdgeMarker(en.x - e.px, en.y - e.py, w, h, GoldC)
            }
        }
    }

    val edgeCol = when {
        e.freezeTimer > 0f -> Color(0xFF4FB3FF).copy(alpha = 0.24f)
        e.activeEvent == WorldEventType.BloodMoon || (e.bossPhase2 && e.bossAlive) -> dangerAccent.copy(alpha = 0.22f + 0.08f * sin(e.time * 4f))
        e.activeEvent == WorldEventType.BaleteMist -> Color(0xFF1A2826).copy(alpha = 0.58f)
        else -> Color.Black.copy(alpha = 0.40f)
    }
    drawRect(
        Brush.radialGradient(
            colors = listOf(Color.Transparent, edgeCol),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = max(size.width, size.height) * 0.65f
        )
    )

    if (shakeEnabled && e.screenFlash > 0.01f) {
        val flashCol = when (e.screenFlashKind) {
            0 -> Color(0xFFFFF5B8)
            1 -> GoldC
            2 -> dangerAccent
            4 -> Color(0xFFFFAA33)
            else -> DiwaC
        }
        drawRect(flashCol.copy(alpha = e.screenFlash.coerceIn(0f, 0.35f)))
    }
}

private fun DrawScope.drawMistRibbons(e: FolkloreEngine, atlas: FolkloreAtlas, w: Float, h: Float) {
    for (i in 0..3) {
        val speed = 12f + i * 4f
        val mx = e.px - w / 2f + (((e.time * speed + i * 118f) % (w + 180f)) - 90f)
        val my = e.py - h / 2f + ((i + 0.5f) * (h / 4f)) + sin(e.time * 0.5f + i) * 10f
        drawPixel(if ((i and 1) == 0) atlas.mistA else atlas.mistB, mx, my, 4.5f)
    }
}

private fun DrawScope.drawRealmWeather(e: FolkloreEngine, w: Float, h: Float, realm: RealmTheme, vfxQuality: Int) {
    val weather = when (e.activeEvent) {
        WorldEventType.BloodMoon -> WeatherType.BloodMotes
        WorldEventType.MonsoonStorm -> WeatherType.MonsoonRain
        WorldEventType.VolcanicAsh -> WeatherType.VolcanicEmbers
        else -> realm.weather
    }
    val cell = if (vfxQuality <= 1) 132f else 96f
    val x0 = floor((e.px - w / 2f) / cell).toInt()
    val x1 = ceil((e.px + w / 2f) / cell).toInt()
    val y0 = floor((e.py - h / 2f) / cell).toInt()
    val y1 = ceil((e.py + h / 2f) / cell).toInt()
    for (iy in y0..y1) for (ix in x0..x1) {
        val hsh = (ix * 83492791) xor (iy * 297121507)
        if ((hsh and 3) != 0) continue
        val t = e.time * 1.4f + (hsh and 31)
        val fx = ix * cell + 48f + sin(t) * 20f
        val fy = iy * cell + 48f + cos(t * 0.8f) * 16f
        val glow = (0.35f + 0.65f * max(0f, sin(t * 2.3f)))
        when (weather) {
            WeatherType.MonsoonRain -> {
                val ry = ((e.time * 180f + (hsh and 63)) % cell) + iy * cell
                val rx = ix * cell + 28f + ((hsh ushr 4) and 63)
                drawLine(RareBlue.copy(alpha = 0.42f), Offset(rx, ry), Offset(rx - 5f, ry + 14f), 1.5f)
            }
            WeatherType.VolcanicEmbers -> {
                drawRect(Color(0xFFFF6E38).copy(alpha = glow), Offset(fx - 1.5f, fy - 1.5f), Size(3f, 3f))
            }
            WeatherType.BloodMotes -> {
                drawRect(CrimsonC.copy(alpha = glow * 0.9f), Offset(fx - 1.5f, fy - 1.5f), Size(3f, 3f))
            }
            WeatherType.FloatingSpores -> {
                drawRect(DiwaC.copy(alpha = glow * 0.7f), Offset(fx - 1.5f, fy - 1.5f), Size(3f, 3f))
            }
            WeatherType.Sunbeams -> {
                drawRect(GoldC.copy(alpha = glow * 0.8f), Offset(fx - 1.5f, fy - 1.5f), Size(3f, 3f))
            }
            else -> {
                drawRect(Color(0xFFD6FF7A).copy(alpha = glow * 0.25f), Offset(fx - 3f, fy - 3f), Size(6f, 6f))
                drawRect(Color(0xFFF3FFB0).copy(alpha = glow), Offset(fx - 1f, fy - 1f), Size(2f, 2f))
            }
        }
    }
}

private fun DrawScope.drawPixelRing(
    cx: Float, cy: Float, radius: Float, color: Color,
    pxSize: Float = 3f, stepDeg: Int = 10, phaseOffset: Float = 0f
) {
    var deg = 0
    while (deg < 360) {
        val rad = deg * (PI.toFloat() / 180f) + phaseOffset
        val qx = ((cx + cos(rad) * radius) / pxSize).roundToInt() * pxSize
        val qy = ((cy + sin(rad) * radius) / pxSize).roundToInt() * pxSize
        drawRect(color, Offset(qx, qy), Size(pxSize, pxSize))
        deg += stepDeg
    }
}

private fun DrawScope.drawEdgeMarker(dx: Float, dy: Float, w: Float, h: Float, color: Color) {
    if (abs(dx) <= w / 2f - 14f && abs(dy) <= h / 2f - 14f) return
    val a = atan2(dy, dx)
    val mx = (w / 2f + cos(a) * (w / 2f - 18f)).coerceIn(16f, w - 16f)
    val my = (h / 2f + sin(a) * (h / 2f - 28f)).coerceIn(110f, h - 24f)
    drawRect(Color.Black.copy(alpha = 0.85f), Offset(mx - 6f, my - 6f), Size(12f, 12f))
    drawRect(color, Offset(mx - 4f, my - 4f), Size(8f, 8f))
}

private fun DrawScope.drawGroundAndProps(e: FolkloreEngine, atlas: FolkloreAtlas, w: Float, h: Float, realm: RealmTheme, graphicsQuality: Int) {
    val tile = 48f
    val x0 = floor((e.px - w / 2f - tile) / tile).toInt()
    val x1 = ceil((e.px + w / 2f + tile) / tile).toInt()
    val y0 = floor((e.py - h / 2f - tile) / tile).toInt()
    val y1 = ceil((e.py + h / 2f + tile) / tile).toInt()
    val tiles = atlas.realmGroundTiles[realm] ?: atlas.groundTiles
    val count = tiles.size

    for (iy in y0..y1) for (ix in x0..x1) {
        val hsh = ((ix * 73856093) xor (iy * 19349663) xor ((ix * 11 + iy * 7) * 83492791)) and 0x7FFFFFFF
        val bmp = tiles[hsh % count]
        drawImage(
            bmp,
            dstOffset = IntOffset((ix * tile).roundToInt(), (iy * tile).roundToInt()),
            dstSize = IntSize(tile.toInt() + 1, tile.toInt() + 1),
            filterQuality = FilterQuality.None
        )
    }

    if (graphicsQuality == 0) return
    val frameB = ((e.time * 5f).toInt() and 1) == 1
    val swayB = ((e.time * 1.8f).toInt() and 1) == 1
    for (iy in y0..y1) for (ix in x0..x1) {
        val hsh = (ix * 73856093) xor (iy * 19349663)
        val u = hsh and 0xFF
        val cx = ix * tile + 24f
        val cy = iy * tile + 24f
        when (realm) {
            RealmTheme.AncientBarangay -> when {
                u < 3 -> { drawPixel(atlas.shadowLarge, cx, cy + 16f, 1.8f); drawPixel(atlas.bahayKubo, cx, cy - 6f, 2.2f) }
                u in 4..8 -> { drawPixel(atlas.shadowLarge, cx, cy + 14f, 1.2f); drawPixel(if (swayB) atlas.bambooB else atlas.bamboo, cx, cy, 1.9f) }
                u == 14 -> { drawPixel(atlas.shadowSmall, cx, cy + 12f, 1.3f); drawPixel(if (frameB) atlas.torchB else atlas.torchA, cx, cy, 2f) }
            }
            RealmTheme.TempleRuins -> when {
                u < 5 -> { drawPixel(atlas.shadowLarge, cx, cy + 15f, 1.4f); drawPixel(atlas.anitoIdol, cx, cy - 2f, 2.1f) }
                u in 8..13 -> drawPixel(atlas.stone, cx, cy + 4f, 1.9f)
                u == 14 -> { drawPixel(atlas.shadowSmall, cx, cy + 12f, 1.3f); drawPixel(if (frameB) atlas.torchB else atlas.torchA, cx, cy, 2f) }
            }
            RealmTheme.MoonlitMangrove -> when {
                u < 7 -> { drawPixel(atlas.shadowLarge, cx, cy + 14f, 1.4f); drawPixel(atlas.mangroveRoot, cx, cy, 2.1f) }
                u in 9..12 -> drawPixel(atlas.stone, cx, cy + 4f, 1.6f)
            }
            RealmTheme.VolcanicWasteland -> when {
                u < 5 -> drawPixel(atlas.volcanicVent, cx, cy + 4f, 2.2f)
                u in 8..13 -> drawPixel(atlas.stone, cx, cy + 4f, 1.9f)
                u == 14 -> { drawPixel(atlas.shadowSmall, cx, cy + 12f, 1.3f); drawPixel(if (frameB) atlas.torchB else atlas.torchA, cx, cy, 2f) }
            }
            RealmTheme.CursedTerraces -> when {
                u < 6 -> drawPixel(atlas.riceTerraceRidge, cx, cy + 8f, 2.4f)
                u in 8..12 -> drawPixel(atlas.stone, cx, cy + 4f, 1.7f)
                u == 14 -> { drawPixel(atlas.shadowSmall, cx, cy + 12f, 1.3f); drawPixel(if (frameB) atlas.torchB else atlas.torchA, cx, cy, 2f) }
            }
            else -> when {
                u < 6 -> { drawPixel(atlas.shadowLarge, cx, cy + 16f, 1.25f); drawPixel(if (swayB) atlas.bambooB else atlas.bamboo, cx, cy, 2f) }
                u == 7 -> { drawPixel(atlas.shadowLarge, cx, cy + 15f, 1.5f); drawPixel(atlas.balete, cx, cy - 4f, 2.2f) }
                u in 8..13 -> drawPixel(atlas.stone, cx, cy + 4f, 1.8f)
                u == 14 -> {
                    drawPixel(atlas.shadowSmall, cx, cy + 12f, 1.3f)
                    drawPixelRing(cx, cy - 6f, 34f, Color(0xFFFF8822).copy(alpha = 0.12f), pxSize = 3f, stepDeg = 20, phaseOffset = e.time)
                    drawPixel(if (frameB) atlas.torchB else atlas.torchA, cx, cy, 2f)
                }
            }
        }
    }
}

private fun DrawScope.drawEnemySprite(en: Enemy, atlas: FolkloreAtlas, time: Float, frozen: Boolean, bossPhase2: Boolean) {
    val sp = atlas.spriteFor(en.type, en.skin, en.elite)
    val baseScale = when (en.type) {
        EnemyType.Tiyanak, EnemyType.Duwende -> 1.45f
        EnemyType.Nuno, EnemyType.MangkukulamFamiliar -> 1.55f
        EnemyType.Aswang, EnemyType.Manananggal, EnemyType.Engkanto, EnemyType.Balbal, EnemyType.Berbalang -> 1.65f
        EnemyType.Bungisngis, EnemyType.Tikbalang, EnemyType.Batibat -> 1.8f
        EnemyType.Kapre, EnemyType.Sigbin -> 2.0f
        EnemyType.Sarangay, EnemyType.Berberoka -> 2.25f
        EnemyType.Bakunawa, EnemyType.MariaMakiling, EnemyType.SarimanokGuardian, EnemyType.ApolakiTrial, EnemyType.AncientAswang -> 2.75f
    }
    val pixelScale = baseScale * (if (en.elite && !en.type.boss) 1.32f else 1f)

    if (en.elite && !en.type.boss) {
        val pulse = 0.7f + 0.3f * sin(time * 6f)
        drawPixelRing(en.x, en.y, en.radius * 1.45f, GoldC.copy(alpha = 0.65f * pulse), pxSize = 3f, stepDeg = 18, phaseOffset = time * 2f)
    }
    if (en.skin?.hasParticles == true && !en.type.boss) {
        val acc = Color(en.skin!!.accentHex)
        drawPixelRing(en.x, en.y, en.radius * 1.25f, acc.copy(alpha = 0.45f), pxSize = 2.5f, stepDeg = 45, phaseOffset = time * 2.5f)
    }

    if (en.type.boss) {
        val auraCol = if (bossPhase2) GoldC else CrimsonC
        val pulse = 0.75f + 0.25f * sin(time * 5f)
        drawPixelRing(en.x, en.y, en.radius * 1.15f, auraCol.copy(alpha = 0.8f * pulse), pxSize = 3.5f, stepDeg = 12, phaseOffset = time * 1.5f)
        drawPixelRing(en.x, en.y, en.radius * 1.55f, CrimsonC.copy(alpha = 0.4f * pulse), pxSize = 3f, stepDeg = 18, phaseOffset = -time)
        if (en.type == EnemyType.Bakunawa) {
            val dir = if (en.facingLeft) -1f else 1f
            for (i in 8 downTo 1) {
                val a = en.phase * 0.65f - i * 0.52f
                val bx = en.x - dir * i * 9f + cos(a) * 6f
                val by = en.y + sin(a) * 12f + i * 2.5f
                val sc = (2.6f - i * 0.18f).coerceAtLeast(1.1f)
                if (i == 8) drawPixel(atlas.bakunawaTail, bx, by, sc, flipX = en.facingLeft)
                else drawPixel(atlas.bakunawaBody, bx, by, sc)
            }
        }
    }

    val hop = if (!frozen && (en.type == EnemyType.Tiyanak || en.type == EnemyType.Duwende)) abs(sin(en.phase * 2.4f)) * 7f else 0f
    drawPixel(if (en.radius >= 20f) atlas.shadowLarge else atlas.shadowMed, en.x, en.y + en.radius * 0.82f, (en.radius / 11f).coerceIn(1f, 2.2f))

    val useB = if (frozen) false else (((time * 6f + en.phase) % 2f) >= 1f)
    val bmp = when {
        en.flash > 0f -> if (useB) sp.flashB else sp.flashA
        useB -> sp.b
        else -> sp.a
    }
    val bob = when {
        frozen -> 0f
        en.type in setOf(EnemyType.Manananggal, EnemyType.Engkanto, EnemyType.MangkukulamFamiliar, EnemyType.Berbalang, EnemyType.SarimanokGuardian) -> sin(en.phase * 2.2f) * 3.5f
        else -> -hop
    }
    val tint = when {
        frozen && en.flash <= 0f -> IceTint
        en.burnTimer > 0f && en.flash <= 0f -> ColorFilter.tint(Color(0x44FF6E38), BlendMode.SrcAtop)
        en.poisonTimer > 0f && en.flash <= 0f -> ColorFilter.tint(Color(0x4434D399), BlendMode.SrcAtop)
        else -> null
    }
    if (en.hitSquash > 0.01f) {
        val sx = 1f + en.hitSquash * 0.9f
        val sy = (1f - en.hitSquash * 0.7f).coerceAtLeast(0.65f)
        scale(sx, sy, Offset(en.x, en.y + bob)) {
            drawPixel(bmp, en.x, en.y + bob, pixelScale, flipX = en.facingLeft, filter = tint)
        }
    } else {
        drawPixel(bmp, en.x, en.y + bob, pixelScale, flipX = en.facingLeft, filter = tint)
    }

    if (frozen) {
        drawPixel(atlas.frostFlake, en.x - en.radius * 0.7f, en.y - en.radius * 0.6f, 1.4f)
        drawPixel(atlas.frostFlake, en.x + en.radius * 0.7f, en.y + en.radius * 0.2f, 1.2f)
    }

    if (en.elite && !en.type.boss) {
        drawPixel(atlas.eliteCrown, en.x, en.y - en.radius - 19f + bob, 1.3f)
        val bw = 28f
        val frac = (en.hp / en.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        drawRect(Color.Black.copy(alpha = 0.85f), Offset(en.x - bw / 2f - 1f, en.y - en.radius - 11f), Size(bw + 2f, 5f))
        drawRect(GoldC, Offset(en.x - bw / 2f, en.y - en.radius - 10f), Size(bw * frac, 3f))
    }
}

private fun DrawScope.drawPixel(
    bmp: ImageBitmap, cx: Float, cy: Float, scale: Float,
    flipX: Boolean = false, filter: ColorFilter? = null
) {
    val dw = (bmp.width * scale).roundToInt().coerceAtLeast(1)
    val dh = (bmp.height * scale).roundToInt().coerceAtLeast(1)
    val ox = (cx - dw / 2f).roundToInt()
    val oy = (cy - dh / 2f).roundToInt()
    if (flipX) {
        scale(-1f, 1f, Offset(cx, cy)) {
            drawImage(bmp, dstOffset = IntOffset(ox, oy), dstSize = IntSize(dw, dh), filterQuality = FilterQuality.None, colorFilter = filter)
        }
    } else {
        drawImage(bmp, dstOffset = IntOffset(ox, oy), dstSize = IntSize(dw, dh), filterQuality = FilterQuality.None, colorFilter = filter)
    }
}

private fun DrawScope.drawFx(f: Fx, weaponSkin: WeaponSkinId, deathEffect: DeathEffectId) {
    val t = 1f - f.life / f.maxLife
    val skinCol = Color(weaponSkin.trailHex)
    when (f.kind) {
        0 -> {
            // Crisp sweeping Itak/Bolo razor crescent slash arc
            val angDeg = atan2(f.y2, f.x2) * 180f / PI.toFloat()
            val a = (1f - t).coerceIn(0f, 1f)
            val r = f.size * (0.88f + 0.14f * t)
            drawArc(
                color = skinCol.copy(alpha = 0.85f * a),
                startAngle = angDeg - 58f,
                sweepAngle = 116f,
                useCenter = false,
                topLeft = Offset(f.x - r, f.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 8f * a + 2f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = 0.95f * a),
                startAngle = angDeg - 44f,
                sweepAngle = 88f,
                useCenter = false,
                topLeft = Offset(f.x - r * 1.03f, f.y - r * 1.03f),
                size = Size(r * 2.06f, r * 2.06f),
                style = Stroke(width = 3.2f * a + 1f, cap = StrokeCap.Round)
            )
        }
        1 -> {
            // High-voltage jagged Kidlat thunderbolt + forked spark & ground shockwave
            val alpha = (1f - t).coerceIn(0f, 1f)
            var px = f.x; var py = f.y
            val seed = (f.x * 31f + f.y * 17f).toInt()
            for (i in 1..6) {
                val nx = f.x + (f.x2 - f.x) * i / 6f + (((seed * i) % 18) - 9f) * (if (i == 6) 0f else 1f)
                val ny = f.y + (f.y2 - f.y) * i / 6f
                drawLine(Color(0xFF4FB3FF).copy(alpha = 0.55f * alpha), Offset(px, py), Offset(nx, ny), 7.5f * alpha + 1.5f, cap = StrokeCap.Round)
                drawLine(GoldC.copy(alpha = 0.85f * alpha), Offset(px, py), Offset(nx, ny), 4.0f * alpha + 1f, cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = alpha), Offset(px, py), Offset(nx, ny), 1.8f, cap = StrokeCap.Round)
                px = nx; py = ny
            }
            drawCircle(Color(0xFF4FB3FF).copy(alpha = 0.65f * alpha), 10f + t * 22f, Offset(f.x2, f.y2), style = Stroke(2.4f))
        }
        2 -> drawCircle(GoldC.copy(alpha = 0.78f * (1f - t)), f.size * (0.4f + t), Offset(f.x, f.y), style = Stroke(2.5f))
        4 -> drawCircle(GoldC.copy(alpha = 0.72f * (1f - t)), f.size * t, Offset(f.x, f.y), style = Stroke(2.2f))
        5 -> {
            val alpha = (1f - t).coerceIn(0f, 1f)
            drawCircle(DiwaC.copy(alpha = 0.25f * alpha), f.size * (0.2f + t), Offset(f.x, f.y))
            drawCircle(DiwaC.copy(alpha = 0.88f * alpha), f.size * (0.2f + t), Offset(f.x, f.y), style = Stroke(3.5f * alpha + 1f))
        }
        6 -> {
            val alpha = (1f - t).coerceIn(0f, 1f)
            drawCircle(CrimsonC.copy(alpha = 0.85f * alpha), f.size * (0.5f + t * 0.7f), Offset(f.x, f.y), style = Stroke(3.5f))
            drawCircle(GoldC.copy(alpha = 0.9f * alpha), f.size * (0.3f + t), Offset(f.x, f.y), style = Stroke(2.4f))
        }
        7 -> {
            val alpha = (1f - t).coerceIn(0f, 1f)
            val (c1, c2) = when (deathEffect) {
                DeathEffectId.BambooAsh -> UncommonGreen to DiwaC
                DeathEffectId.CrimsonShatter -> CrimsonC to GoldC
                DeathEffectId.GoldenPetals -> GoldC to Color(0xFFFF9AA8)
                DeathEffectId.EclipseSupernova -> GoldC to EpicPurple
                DeathEffectId.SoulBurst -> Color(0xFFB78CFF) to Color(0xFFFF6E7A)
            }
            for (k in 0..5) {
                val a = k * 1.047f + t * 0.6f
                val dist = f.size * (0.25f + t * 0.95f)
                val sz = (4.5f * (1f - t)).coerceAtLeast(1.5f)
                val c = if (k % 2 == 0) c1 else c2
                drawRect(c.copy(alpha = alpha), Offset(f.x + cos(a) * dist - sz / 2f, f.y + sin(a) * dist - sz / 2f - t * 6f), Size(sz, sz))
            }
            if (deathEffect == DeathEffectId.EclipseSupernova) {
                drawPixelRing(f.x, f.y, f.size * (0.4f + t * 1.1f), GoldC.copy(alpha = 0.6f * alpha), pxSize = 2.5f, stepDeg = 24)
            }
        }
        8 -> {
            val baseAng = atan2(f.y2, f.x2)
            val alpha = (1f - t).coerceIn(0f, 1f)
            for (k in -1..2) {
                val a = baseAng + k * 0.42f
                val dist = f.size * (0.3f + t * 1.3f)
                val sz = (3.5f * (1f - t * 0.6f)).coerceAtLeast(1.5f)
                drawRect(
                    if (k == 0) GoldC.copy(alpha = alpha) else Color.White.copy(alpha = alpha),
                    Offset(f.x + cos(a) * dist - sz / 2f, f.y + sin(a) * dist - sz / 2f),
                    Size(sz, sz)
                )
            }
        }
        9 -> {
            val a = (1f - t).coerceIn(0f, 1f)
            drawLine(skinCol.copy(alpha = a), Offset(f.x, f.y), Offset(f.x2, f.y2), 5f)
            drawLine(Color.White.copy(alpha = a), Offset(f.x, f.y), Offset(f.x2, f.y2), 2f)
        }
        10 -> drawPixelRing(f.x, f.y, f.size * (0.5f + t * 0.7f), EpicPurple.copy(alpha = 1f - t), pxSize = 3f, stepDeg = 20)
        11 -> {
            val c = if (f.colorHint != 0L) Color(f.colorHint) else GoldC
            val alpha = (1f - t).coerceIn(0f, 1f)
            val rad = f.size * (0.25f + t * 0.9f)
            drawCircle(c.copy(alpha = 0.22f * alpha), rad, Offset(f.x, f.y))
            drawCircle(c.copy(alpha = alpha), rad, Offset(f.x, f.y), style = Stroke(width = 4.2f * alpha + 1.5f))
            drawCircle(Color.White.copy(alpha = 0.75f * alpha), rad * 0.7f, Offset(f.x, f.y), style = Stroke(width = 1.8f))
        }
        else -> {
            val dist = f.size * (0.3f + t * 0.9f)
            val alpha = (1f - t).coerceIn(0f, 1f)
            for (k in 0..3) {
                val a = k * 1.57f + 0.78f
                drawRect(Color.White.copy(alpha = alpha), Offset(f.x + cos(a) * dist - 1.5f, f.y + sin(a) * dist - 1.5f), Size(3f, 3f))
            }
        }
    }
}
