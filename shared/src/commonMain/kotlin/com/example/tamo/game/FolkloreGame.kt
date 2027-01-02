package com.example.tamo.game

import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.ui.layout.onSizeChanged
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
            previewArg.equals("Chest", true) ||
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
        runId, starter, meta.selectedArchetype, meta.selectedActiveSkill, meta.equippedActiveSkills.toList(), state.gameMightRank, state.gameSpeedRank,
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
            activeSkill = meta.selectedActiveSkill,
            activeSkills = meta.equippedActiveSkills.take(meta.unlockedSkillSlots.coerceIn(1, 4)).ifEmpty { listOf(meta.selectedActiveSkill) }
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
            } else if (previewArg.equals("Chest", true)) {
                eng.weapons[WeaponId.Asin] = FolkloreEngine.MAX_LEVEL
                eng.passives[PassiveId.Lakas] = 1
                eng.weapons[WeaponId.Balisong] = 2
                eng.passives[PassiveId.Kalasag] = 1
                eng.pickups.add(Pickup(eng.px, eng.py, 3, 5, Rarity.Legendary))
                eng.update(0.05f)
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

    fun syncPartialExit() {
        if (claimed || !started) return
        if (engine.kills <= 0 && engine.newlyDiscoveredThisRun.isEmpty() && engine.time < 5f) return
        claimed = true
        val runSecs = engine.time.toInt()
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
        meta.checkKillSkinUnlocks()
        meta.evaluateGameAchievements(
            bestSeconds = state.gameBestSeconds,
            totalBosses = state.gameBosses,
            onCoinsGranted = { state.coins += it },
            onTamoCosmeticGranted = { if (it !in state.owned) state.owned.add(it) }
        )
        state.touchFolkloreMeta()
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
                        revision = uiRevision,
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
                    revision = uiRevision,
                    onOpenSettings = { showPauseSettings = true },
                    onCloseSettings = { showPauseSettings = false },
                    onResume = {
                        audio.play(SoundCue.ButtonClick)
                        paused = false
                    },
                    onRestart = {
                        audio.play(SoundCue.StartRun)
                        syncPartialExit()
                        paused = false
                        claimed = false
                        runId++
                    },
                    onMainMenu = {
                        syncPartialExit()
                        paused = false
                        started = false
                        claimed = false
                        destination = GameDestination.Home
                        runId++
                    }
                )
                engine.state == RunState.Chest -> ChestOverlay(
                    engine = engine,
                    atlas = atlas,
                    audio = audio,
                    palette = palette,
                    hapticsEnabled = state.gameVibration && state.haptics,
                    reducedMotion = state.reducedMotion,
                    screenShake = state.gameScreenShake,
                    revision = uiRevision,
                    onSync = { uiRevision = engine.revision }
                )
                engine.state == RunState.LevelUp -> LevelUpOverlay(
                    engine = engine,
                    atlas = atlas,
                    audio = audio,
                    palette = palette,
                    reducedMotion = state.reducedMotion,
                    revision = uiRevision
                ) { uiRevision = engine.revision }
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
                remainingChests = meta.pendingChests,
                onOpenNext = if (meta.pendingChests > 0) {
                    {
                        meta.pendingChests--
                        val next = FolkloreLootEngine.openRewardChest(
                            meta,
                            kotlin.random.Random.Default,
                            luckBonus = state.gameLuckRank * 0.08f
                        )
                        next.item.tamoCosmeticId?.let { if (it !in state.owned) state.owned.add(it) }
                        meta.evaluateGameAchievements(
                            state.gameBestSeconds,
                            state.gameBosses,
                            onCoinsGranted = { state.coins += it },
                            onTamoCosmeticGranted = { if (it !in state.owned) state.owned.add(it) }
                        )
                        state.touchFolkloreMeta()
                        activeReveal = next
                    }
                } else null,
                onClose = { activeReveal = null }
            )
        }
    }
}

// ------------------------------------------------------------------- World & Portrait HUD

private class WorldDrawScratch {
    val enemies = ArrayList<Enemy>(192)
    val yComparator = Comparator<Enemy> { a, b -> a.y.compareTo(b.y) }
    val orbitX = FloatArray(16)
    val orbitY = FloatArray(16)
    val sibatPath = Path()
}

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
    var sprinting by remember { mutableStateOf(false) }
    var facingLeft by remember { mutableStateOf(false) }
    var stickOrigin by remember { mutableStateOf<Offset?>(null) }
    var stickPos by remember { mutableStateOf(Offset.Zero) }
    var activeToast by remember(engine) { mutableStateOf<String?>(null) }
    var toastTimer by remember(engine) { mutableFloatStateOf(0f) }

    val pausedNow by rememberUpdatedState(paused)
    val measurer = rememberTextMeasurer()
    val popupStyle = TextStyle(fontFamily = LocalTamoType.current.mono, fontWeight = FontWeight.Bold, fontSize = if (state.gameHighReadability) 12.5.sp else 11.sp)
    val haptics = LocalHapticFeedback.current
    val drawScratch = remember { WorldDrawScratch() }
    val density = LocalDensity.current.density
    val navBottomPx = with(LocalDensity.current) { WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx() }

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
                val moveMag = hypot(engine.moveInX, engine.moveInY)
                val isMoving = moveMag > 0.05f || engine.dashTimer > 0f
                val isSprint = moveMag >= 0.55f || engine.dashTimer > 0f
                if (isMoving != moving) moving = isMoving
                if (isSprint != sprinting) sprinting = isSprint
                if (abs(engine.faceX) > 0.12f) {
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

    val shakeEnabled = state.gameScreenShake && !state.reducedMotion
    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                engine.viewHalfW = (sz.width / density) * 0.5f
                engine.viewHalfH = (sz.height / density) * 0.5f
                engine.hudTopInset = 112f
            }
    ) {
        Canvas(Modifier.fillMaxSize().pointerInput(engine, state.gameTouchSensitivity, state.gameControlLayout, navBottomPx) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (pausedNow || engine.state != RunState.Playing) return@awaitEachGesture
                val sens = state.gameTouchSensitivity.coerceIn(0.6f, 1.6f)
                val ringR = 52.dp.toPx()
                val maxThrowR = (52.dp.toPx() / sens).coerceIn(30.dp.toPx(), 92.dp.toPx())
                val deadPx = 10.dp.toPx()
                val anchoredOrigin = Offset(82.dp.toPx(), size.height - navBottomPx - 122.dp.toPx())
                if (state.gameControlLayout == 1 && (down.position.x > size.width * 0.58f || down.position.y < size.height * 0.42f)) {
                    return@awaitEachGesture
                }
                var origin = if (state.gameControlLayout == 1) anchoredOrigin else down.position
                stickOrigin = origin
                stickPos = origin
                while (true) {
                    val ev = awaitPointerEvent()
                    if (pausedNow || engine.state != RunState.Playing) break
                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!c.pressed) break
                    var dx = c.position.x - origin.x
                    var dy = c.position.y - origin.y
                    val l = hypot(dx, dy)
                    if (l > maxThrowR && state.gameControlLayout == 0) {
                        val k = (l - maxThrowR) / l
                        origin = Offset(origin.x + dx * k, origin.y + dy * k)
                        dx = c.position.x - origin.x
                        dy = c.position.y - origin.y
                    }
                    val len = hypot(dx, dy)
                    if (len > deadPx) {
                        val nx = dx / len
                        val ny = dy / len
                        val mag = ((len - deadPx) / (maxThrowR - deadPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        engine.moveInX = nx * mag
                        engine.moveInY = ny * mag
                        stickPos = Offset(origin.x + nx * (mag * ringR), origin.y + ny * (mag * ringR))
                    } else {
                        engine.moveInX = 0f
                        engine.moveInY = 0f
                        stickPos = origin
                    }
                    stickOrigin = origin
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
                scratch = drawScratch,
                density = density,
                measurer = measurer,
                popupStyle = popupStyle,
                shakeEnabled = shakeEnabled,
                vfxQuality = if (state.gamePerformanceMode) 0 else state.gameVfxQuality,
                graphicsQuality = if (state.gamePerformanceMode) 0 else state.gameGraphicsQuality,
                showThreatIndicators = state.gameDamageIndicators,
                dangerAccent = palette.dangerFill
            )
            // Render virtual joystick (anchored guide or active drag)
            val activeOrigin = stickOrigin ?: if (state.gameControlLayout == 1) Offset(82.dp.toPx(), size.height - navBottomPx - 122.dp.toPx()) else null
            activeOrigin?.let { o ->
                val ringR = 52.dp.toPx()
                val px = 3.dp.toPx()
                drawPixelRing(o.x, o.y, ringR, palette.ivoryText.copy(alpha = if (stickOrigin != null) 0.36f else 0.16f), pxSize = px, stepDeg = 10)
                if (stickOrigin != null) {
                    val kx = (stickPos.x / px).roundToInt() * px
                    val ky = (stickPos.y / px).roundToInt() * px
                    val knobPx = 11.dp.toPx()
                    drawRect(Color.Black.copy(alpha = 0.65f), Offset(kx - knobPx / 2f - px, ky - knobPx / 2f - px), Size(knobPx + px * 2f, knobPx + px * 2f))
                    drawRect(palette.ivoryText.copy(alpha = 0.92f), Offset(kx - knobPx / 2f, ky - knobPx / 2f), Size(knobPx, knobPx))
                }
            }
        }

        val heroMotion = when {
            !moving || engine.state != RunState.Playing || paused -> CharacterMotion.Idle
            sprinting -> CharacterMotion.Run
            else -> CharacterMotion.Walk
        }
        val dirSign = if (facingLeft) -1f else 1f
        val heroLookX = if (moving && abs(engine.faceX) > 0.12f) {
            val clamped = engine.faceX.coerceIn(-1f, 1f)
            if (abs(clamped) < 0.78f) dirSign * 0.78f else clamped
        } else if (moving && abs(engine.faceY) > 0.85f) {
            dirSign * 0.55f
        } else {
            dirSign * 0.72f
        }
        // Anchor hero boot soles directly onto the ground shadow plane (e.py + 6.8f) at crisp 1.18x visibility scale.
        val heroBoxSizeDp = 68f
        val heroScale = 1.18f
        val heroDensity = LocalDensity.current.density.coerceAtLeast(1f)
        val heroBoxPx = heroBoxSizeDp * heroDensity
        val heroPixelScale = minOf(heroBoxPx / 80f, heroBoxPx / 112f).toInt().coerceAtLeast(1)
        val heroSoleFromCenterDp = (54.0f * heroPixelScale * heroScale) / heroDensity
        val heroBoxOffsetYDp = (7.2f - heroSoleFromCenterDp).dp
        Box(
            Modifier
                .align(Alignment.Center)
                .offset(y = heroBoxOffsetYDp)
                .width(heroBoxSizeDp.dp)
                .graphicsLayer {
                    @Suppress("UNUSED_EXPRESSION") frame
                    val (sx, sy) = if (shakeEnabled) engine.shakeOffset(engine.time, maxPx = 11f) else (0f to 0f)
                    val floatOff = if (!state.reducedMotion && engine.config.specialAnim == SpecialAnimId.DiwataFloat && moving) {
                        sin(engine.time * 8f) * 2.5f
                    } else 0f
                    scaleX = heroScale
                    scaleY = heroScale
                    translationX = sx * density
                    translationY = (sy + floatOff) * density
                    alpha = if (engine.iFrames > 0f && ((engine.time * 18f).toInt() and 1) == 0) 0.42f else 1f
                }
        ) {
            Avatar(
                state.appearance,
                heroBoxSizeDp.dp,
                motion = heroMotion,
                idle = !state.reducedMotion && engine.state == RunState.Playing && !paused,
                lookX = heroLookX,
                lookY = engine.faceY,
            )
        }

        // Foreground canopy occlusion pass: upper leaves/roofs of tall props south of hero overlap cleanly
        val fgGraphics = if (state.gamePerformanceMode) 0 else state.gameGraphicsQuality
        if (fgGraphics >= 1) {
            Canvas(Modifier.fillMaxSize()) {
                @Suppress("UNUSED_EXPRESSION") frame
                drawForegroundCanopies(engine, atlas, density, shakeEnabled)
            }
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

        @Suppress("UNUSED_EXPRESSION") hud
        val enteringBoss = engine.currentBossType?.takeIf {
            engine.bossAlive && engine.currentBossPhase == 0 && !paused && engine.state == RunState.Playing
        }
        if (enteringBoss != null) {
            atlas.enemies[enteringBoss]?.let { sprite ->
                BossEntranceCinematic(enteringBoss, sprite.a, state.reducedMotion)
            }
        }

        // LOWER THUMB ZONE: Bottom-Left Active Abilities Dock + Bottom-Right Radial Cooldown Skill Orb
        @Suppress("UNUSED_EXPRESSION") hud
        val wList = engine.weapons.entries.toList()
        val pList = engine.passives.entries.toList()
        val equippedSkills = engine.hero.activeSkills.take(4)
        val skillButtonSize = if (equippedSkills.size == 1) when (state.gameButtonSize) {
            0 -> 54.dp
            2 -> 74.dp
            else -> 64.dp
        } else 50.dp
        val skillDockReserve = skillButtonSize * equippedSkills.size + 6.dp * (equippedSkills.size - 1).coerceAtLeast(0) + 26.dp
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .safeDrawingPadding()
                .padding(start = 12.dp, bottom = 14.dp, end = skillDockReserve)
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

        Row(
            Modifier.align(Alignment.BottomEnd).safeDrawingPadding().padding(end = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            equippedSkills.forEachIndexed { index, skill ->
                val cd = engine.activeCooldownFor(skill)
                val maxCd = (skill.cooldownSec * engine.cooldownMul).coerceAtLeast(1f)
                val ready = cd <= 0.05f
                val cdFrac = if (ready) 1f else (1f - (cd / maxCd).coerceIn(0f, 1f))
                val skillAccent = skillElementColor(skill)
                Box(
                    Modifier
                        .size(skillButtonSize)
                        .clip(CircleShape)
                        .background(if (ready) palette.stonePanel else Color.Black.copy(alpha = 0.84f))
                        .clickable(enabled = ready && !paused && engine.state == RunState.Playing) {
                            engine.triggerActiveSkill(skill)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(palette.engravedBorder, style = stroke)
                        if (ready) drawCircle(
                            brush = Brush.radialGradient(listOf(skillAccent.copy(alpha = 0.28f), Color.Transparent)),
                            radius = size.minDimension * 0.48f
                        )
                        drawArc(
                            color = if (ready) skillAccent else Color.White.copy(alpha = 0.85f),
                            startAngle = -90f,
                            sweepAngle = 360f * cdFrac,
                            useCenter = false,
                            style = stroke
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        FolkloreSkillGraphic(skill = skill, size = if (skillButtonSize > 60.dp) 28.dp else 20.dp)
                        Text(
                            if (ready) "${index + 1}" else "${cd.roundToInt()}s",
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (ready) Color.White else palette.slateAsh
                        )
                    }
                }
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
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF141418))
                    .border(1.dp, palette.engravedBright, CircleShape)
            ) {
                if (xpFrac > 0f) {
                    Box(
                        Modifier
                            .fillMaxWidth(xpFrac)
                            .fillMaxHeight()
                            .background(if (xpFrac > 0.88f) GoldC else Color.White)
                    )
                }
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
                            "LV ${engine.level.toString().padStart(2, '0')} · ${engine.xp}/${engine.xpTarget}",
                            fontFamily = mono,
                            fontSize = if (palette.highReadability) 10.sp else 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.ivoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp)
                        )
                        Text(
                            "${engine.hp.toInt()}/${engine.maxHp.toInt()}" + if (engine.shieldHp > 0f) "+${engine.shieldHp.toInt()}" else "",
                            fontFamily = mono,
                            fontSize = if (palette.highReadability) 10.5.sp else 9.5.sp,
                            color = if (hpFrac < 0.28f) palette.dangerFill else palette.slateAsh,
                            maxLines = 1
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
                val mini = engine.enemies.firstOrNull { it.elite && !it.dead && !it.type.boss }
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
    revision: Long = engine.revision,
    onSync: () -> Unit
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val firstChoice = remember { FocusRequester() }
    val visibleChoices = remember(engine.choices, revision) { engine.choices.take(3) }
    var confirmingIndex by remember(engine.choices, revision) { mutableIntStateOf(-1) }

    LaunchedEffect(visibleChoices) { runCatching { firstChoice.requestFocus() } }
    LaunchedEffect(confirmingIndex, revision) {
        if (confirmingIndex >= 0) {
            val targetRevision = revision
            if (!reducedMotion) delay(160L)
            val chosen = confirmingIndex
            confirmingIndex = -1
            if (engine.revision == targetRevision && engine.state == RunState.LevelUp) {
                engine.choose(chosen)
                onSync()
            }
        }
    }

    Dim {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(palette.dawnCrimson))
                Text("LEVEL ${engine.level.toString().padStart(2, '0')} // NEXT ${engine.xpTarget} XP", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.slateAsh, letterSpacing = 1.sp)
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
                u.kind == 7 -> "SURGE"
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
                if (engine.reroll()) {
                    confirmingIndex = -1
                    onSync()
                }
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
    reducedMotion: Boolean = false,
    screenShake: Boolean = true,
    revision: Long = engine.revision,
    onSync: () -> Unit
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val tier = engine.chestTier
    val rewards = engine.chestRewards
    val hasEvo = rewards.any { it.kind == 6 }
    val slotCount = rewards.size.coerceIn(1, 5)
    val effectiveRarity = when {
        hasEvo || slotCount >= 5 -> Rarity.Legendary
        slotCount >= 3 && tier.ordinal < Rarity.Epic.ordinal -> Rarity.Epic
        else -> tier
    }
    val tierColor = if (hasEvo) GoldC else when (effectiveRarity) {
        Rarity.Common -> Color.White
        else -> rarityColor(effectiveRarity)
    }

    val reelEntries = remember {
        WeaponId.entries.map { Triple(it, null as PassiveId?, false) } +
            PassiveId.entries.map { Triple(null as WeaponId?, it, false) } +
            WeaponId.entries.take(5).map { Triple(it, null as PassiveId?, true) }
    }

    val hasFakeout = !reducedMotion && (hasEvo || effectiveRarity.ordinal >= Rarity.Rare.ordinal)
    var phase by remember(rewards, revision) { mutableIntStateOf(if (reducedMotion) 2 else 0) } // 0 = slam/surge, 1 = multi-slot spin, 2 = jackpot climax
    var fakeoutUpgraded by remember(rewards, revision) { mutableStateOf(!hasFakeout) }
    var lockedCount by remember(rewards, revision) { mutableIntStateOf(if (reducedMotion) rewards.size else 0) }
    var revealedCards by remember(rewards, revision) { mutableIntStateOf(if (reducedMotion) rewards.size else 0) }
    var reelTick by remember(rewards, revision) { mutableIntStateOf(0) }
    var displayedCoins by remember(rewards, revision) { mutableIntStateOf(if (reducedMotion) engine.chestBonusCoins else 0) }
    var skipRequested by remember(rewards, revision) { mutableStateOf(false) }

    var trauma by remember(rewards, revision) { mutableFloatStateOf(0f) }
    var impactFlash by remember(rewards, revision) { mutableFloatStateOf(0f) }
    var chestBounce by remember(rewards, revision) { mutableFloatStateOf(1f) }
    var burstSec by remember(rewards, revision) { mutableFloatStateOf(0f) }

    val haptics = LocalHapticFeedback.current
    val actionFocus = remember { FocusRequester() }

    LaunchedEffect(phase, revealedCards) {
        if (phase == 2 && revealedCards >= rewards.size) runCatching { actionFocus.requestFocus() }
    }

    // Real-time shake decay, flash decay, and coin fountain clock. Keep the
    // per-frame clock alive through the reveal, then release it once visuals settle.
    LaunchedEffect(rewards, revision, phase) {
        var prevNs = 0L
        var sawEffect = false
        var idleFrames = 0
        while (idleFrames < 30) {
            withFrameNanos { ns ->
                if (prevNs != 0L) {
                    val dt = ((ns - prevNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    if (trauma > 0f) trauma = (trauma - dt * 2.6f).coerceAtLeast(0f)
                    if (impactFlash > 0f) impactFlash = (impactFlash - dt * 3.8f).coerceAtLeast(0f)
                    chestBounce += (1f - chestBounce) * min(1f, dt * 14f)
                    if (phase == 2 && burstSec < 2.8f) burstSec += dt
                }
                prevNs = ns
                val effectActive = trauma > 0.01f || impactFlash > 0.01f ||
                    abs(chestBounce - 1f) > 0.01f || (phase == 2 && burstSec < 2.8f)
                if (effectActive) {
                    sawEffect = true
                    idleFrames = 0
                } else if (sawEffect) {
                    idleFrames++
                }
            }
        }
    }

    fun triggerClimaxAudioAndBurst() {
        impactFlash = if (reducedMotion) 0f else if (effectiveRarity.ordinal >= Rarity.Epic.ordinal) 1.0f else 0.55f
        trauma = if (!screenShake || reducedMotion) 0f else when {
            hasEvo || effectiveRarity == Rarity.Legendary -> 0.95f
            effectiveRarity == Rarity.Epic -> 0.72f
            else -> 0.42f
        }
        chestBounce = 1.32f
        audio.play(
            when {
                hasEvo || effectiveRarity == Rarity.Legendary -> SoundCue.RevealLegendary
                effectiveRarity == Rarity.Epic -> SoundCue.RevealEpic
                effectiveRarity == Rarity.Rare -> SoundCue.RevealRare
                effectiveRarity == Rarity.Uncommon -> SoundCue.RevealUncommon
                else -> SoundCue.ChestOpen
            }
        )
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    // Main 3-Act Choreographed Gambling Sequence
    LaunchedEffect(rewards, revision, skipRequested) {
        if (reducedMotion || skipRequested) {
            fakeoutUpgraded = true
            phase = 2
            lockedCount = rewards.size
            revealedCards = rewards.size
            displayedCoins = engine.chestBonusCoins
            if (!skipRequested) {
                triggerClimaxAudioAndBurst()
            } else {
                triggerClimaxAudioAndBurst()
            }
            return@LaunchedEffect
        }

        // ACT 0: Chest Slam & Megabonk Tier Upgrade Tease
        phase = 0
        chestBounce = 1.38f
        trauma = if (screenShake) 0.48f else 0f
        audio.play(SoundCue.ChestShake)
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        delay(220L)

        if (hasFakeout) {
            audio.play(SoundCue.ChestShake)
            trauma = if (screenShake) 0.62f else 0f
            delay(200L)
            fakeoutUpgraded = true
            impactFlash = 0.75f
            chestBounce = 1.30f
            trauma = if (screenShake) 0.85f else 0f
            audio.play(SoundCue.ChestEscalate)
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(260L)
        } else {
            fakeoutUpgraded = true
            delay(130L)
        }

        // ACT 1: Multi-Reel Slot Roulette Locking Left-to-Right
        phase = 1
        val stepsPerLock = when (slotCount) {
            5 -> 6
            3 -> 7
            else -> 11
        }
        val totalSpinSteps = slotCount * stepsPerLock
        for (step in 1..totalSpinSteps) {
            if (skipRequested) return@LaunchedEffect
            reelTick++
            displayedCoins = (engine.chestBonusCoins * step / totalSpinSteps)
            audio.play(SoundCue.ChestTick)

            val prevLocked = lockedCount
            val nowLocked = (step / stepsPerLock).coerceAtMost(slotCount)
            if (nowLocked > prevLocked) {
                lockedCount = nowLocked
                chestBounce = 1.18f
                trauma = if (screenShake) 0.38f else 0f
                impactFlash = 0.25f
                audio.play(SoundCue.ChestCoinTick)
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } else if (hapticsEnabled && step % 3 == 0) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            val progressIntoCurrentSlot = (step % stepsPerLock).toFloat() / stepsPerLock.toFloat()
            val slotSlowdown = if (progressIntoCurrentSlot > 0.65f) 46L else 0L
            delay(36L + slotSlowdown + (step * 1.5f).toLong())
        }

        // ACT 2: Jackpot Climax Explosion
        lockedCount = rewards.size
        displayedCoins = engine.chestBonusCoins
        phase = 2
        triggerClimaxAudioAndBurst()

        for (k in 1..rewards.size) {
            revealedCards = k
            if (k < rewards.size) {
                audio.play(SoundCue.ChestCoinTick)
                delay(125L)
            }
        }
    }

    val shakeIntensity = if (screenShake && !reducedMotion) trauma * trauma * 11f else 0f
    val shakeX = sin(burstSec * 52f + reelTick * 2.1f) * shakeIntensity
    val shakeY = cos(burstSec * 44f + reelTick * 1.7f) * shakeIntensity * 0.7f
    val shownTier = if (!fakeoutUpgraded) Rarity.Uncommon else effectiveRarity
    val shownColor = if (!fakeoutUpgraded) rarityColor(Rarity.Uncommon) else tierColor

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.90f))
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } },
        contentAlignment = Alignment.Center
    ) {
        TreasureJackpotStageCanvas(
            rarity = shownTier,
            accentColor = shownColor,
            burstActive = phase == 2,
            burstProgressSec = burstSec,
            impactFlash = impactFlash,
            reducedMotion = reducedMotion,
            seedKey = rewards.hashCode() xor engine.chestBonusCoins,
            originYFraction = 0.29f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .graphicsLayer {
                    translationX = shakeX * density
                    translationY = shakeY * density
                }
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Gambling Chest Stage Box
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(FolkloreCardShape)
                    .background(palette.stonePanel.copy(alpha = 0.94f))
                    .border(if (phase == 2 && effectiveRarity.ordinal >= Rarity.Epic.ordinal) 2.dp else 1.5.dp, shownColor, FolkloreCardShape)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val wobbleDeg = if (phase < 2 && !reducedMotion) sin((reelTick + burstSec * 12f) * 1.4f) * (if (phase == 0) 7f else 3.5f) else 0f
                val chestBmp = when {
                    phase == 2 -> atlas.chestOpen
                    shownTier == Rarity.Legendary -> atlas.chestLegendary
                    shownTier == Rarity.Epic -> atlas.chestEpic
                    shownTier == Rarity.Rare -> atlas.chestRare
                    shownTier == Rarity.Uncommon -> atlas.chestUncommon
                    else -> atlas.chest
                }

                Box(
                    Modifier
                        .size(86.dp)
                        .graphicsLayer {
                            scaleX = chestBounce
                            scaleY = chestBounce
                            rotationZ = wobbleDeg
                        },
                    contentAlignment = Alignment.Center
                ) {
                    PixelSprite(chestBmp, 72.dp)
                }

                FolkloreRarityBadge(
                    shownTier,
                    when {
                        !fakeoutUpgraded -> "SCANNING RELIC..."
                        hasEvo && phase == 0 -> "POWER SURGE · UPGRADED!!"
                        hasEvo -> "MYTHICAL EVOLUTION RELIC"
                        slotCount >= 5 -> "MEGA PENTAGRAM · 5X"
                        slotCount >= 3 -> "${effectiveRarity.label} JACKPOT · ${slotCount}X"
                        else -> "${effectiveRarity.label} RELIC CHEST"
                    }
                )

                DotValue(
                    when {
                        phase == 0 && !fakeoutUpgraded -> "OPENING..."
                        phase < 2 -> "ROLLING REELS"
                        hasEvo -> "EVOLUTION JACKPOT!"
                        slotCount >= 5 -> "PENTAGRAM JACKPOT!"
                        slotCount >= 3 -> "TRIPLE TREASURE!"
                        else -> "TREASURE FOUND"
                    },
                    fontSize = if (slotCount >= 5 || hasEvo) 22.sp else 23.sp,
                    color = if (phase == 2) shownColor else Color.White
                )

                // Live Rolling Coin Odometer
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(1.dp, GoldC.copy(alpha = if (phase == 2) 0.75f else 0.35f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FolkloreMiscGraphic(kind = 5, size = 16.dp)
                    Text(
                        "+$displayedCoins BARYA · +20 HP",
                        fontFamily = mono,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (phase == 2) GoldC else Color.White
                    )
                }
            }

            if (phase < 2) {
                // ACT 1: Multi-Reel Slot Machine Window Grid (1, 3, or 3+2 for 5x)
                val topRowCount = minOf(3, slotCount)
                val bottomRowCount = (slotCount - 3).coerceAtLeast(0)

                @Composable
                fun SlotReelWindow(slotIdx: Int, windowSize: androidx.compose.ui.unit.Dp) {
                    val isLocked = slotIdx < lockedCount
                    val target = rewards.getOrNull(slotIdx)
                    val spinOffset = (reelTick + slotIdx * 5) % reelEntries.size
                    val (spinW, spinP, spinEvo) = reelEntries[spinOffset]
                    val (nextW, nextP, nextEvo) = reelEntries[(spinOffset + 1) % reelEntries.size]
                    val isTargetEvo = target?.kind == 6
                    val slotAccent = when {
                        isLocked && isTargetEvo -> GoldC
                        isLocked -> tierColor
                        else -> palette.engravedBright
                    }

                    Box(
                        Modifier
                            .size(width = windowSize, height = windowSize + 8.dp)
                            .clip(FolkloreCardShape)
                            .background(Color.Black)
                            .border(if (isLocked) 2.dp else 1.2.dp, slotAccent, FolkloreCardShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLocked && target != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                when {
                                    target.weapon != null -> FolkloreWeaponGraphic(target.weapon, evolved = isTargetEvo, size = 40.dp)
                                    target.passive != null -> FolklorePassiveGraphic(target.passive, size = 36.dp)
                                    else -> FolkloreMiscGraphic(kind = target.kind, size = 34.dp)
                                }
                                Text(
                                    if (isTargetEvo) "EVOLVED" else "LOCKED",
                                    fontFamily = mono,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = slotAccent,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        } else {
                            // Vertical spinning reel glimpse + center laser markers
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(Modifier.graphicsLayer { alpha = 0.30f }) {
                                    when {
                                        nextW != null -> FolkloreWeaponGraphic(nextW, evolved = nextEvo, size = 20.dp)
                                        nextP != null -> FolklorePassiveGraphic(nextP, size = 18.dp)
                                    }
                                }
                                when {
                                    spinW != null -> FolkloreWeaponGraphic(spinW, evolved = spinEvo, size = 38.dp)
                                    spinP != null -> FolklorePassiveGraphic(spinP, size = 34.dp)
                                }
                            }
                            Box(
                                Modifier
                                    .align(Alignment.CenterStart)
                                    .width(5.dp)
                                    .height(2.dp)
                                    .background(palette.dawnCrimson)
                            )
                            Box(
                                Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(5.dp)
                                    .height(2.dp)
                                    .background(palette.dawnCrimson)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                        val cellW = if (slotCount >= 5) 84.dp else 94.dp
                        for (i in 0 until topRowCount) {
                            SlotReelWindow(i, cellW)
                        }
                    }
                    if (bottomRowCount > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                            for (i in 3 until slotCount) {
                                SlotReelWindow(i, 84.dp)
                            }
                        }
                    }
                }

                FolkloreActionButton("SLAM OPEN >> SKIP ROLL", palette, modifier = Modifier.fillMaxWidth()) {
                    audio.play(SoundCue.ButtonClick)
                    skipRequested = true
                }
            } else {
                // ACT 2: Staggered Jackpot Reward Cards + Collect CTA
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rewards.take(revealedCards).forEach { u ->
                        val isEvo = u.kind == 6
                        val uCol = if (isEvo) GoldC else tierColor
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(FolklorePillShape)
                                .background(palette.stonePanel.copy(alpha = 0.96f))
                                .border(if (isEvo) 1.5.dp else 1.dp, uCol.copy(alpha = 0.85f), FolklorePillShape)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(46.dp)
                                    .clip(FolklorePillShape)
                                    .background(Color.Black)
                                    .border(1.dp, uCol.copy(alpha = 0.7f), FolklorePillShape),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    u.weapon != null -> FolkloreWeaponGraphic(weapon = u.weapon, evolved = isEvo, size = 32.dp)
                                    u.passive != null -> FolklorePassiveGraphic(passive = u.passive, size = 30.dp)
                                    else -> FolkloreMiscGraphic(kind = u.kind, size = 28.dp)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        u.title,
                                        fontFamily = head,
                                        color = if (isEvo) GoldC else Color.White,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        Modifier
                                            .clip(CircleShape)
                                            .background(Color.Black)
                                            .border(1.dp, uCol.copy(alpha = 0.65f), CircleShape)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            when {
                                                isEvo -> "EVOLVED"
                                                u.kind == 5 -> "JACKPOT"
                                                else -> "UPGRADE"
                                            },
                                            fontFamily = mono,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = uCol
                                        )
                                    }
                                }
                                Text(u.detail, fontSize = 12.sp, lineHeight = 16.sp, color = palette.slateAsh)
                            }
                        }
                    }
                }

                if (revealedCards >= rewards.size) {
                    FolklorePrimaryPlayButton(
                        label = "COLLECT TREASURE",
                        subtitle = "+$displayedCoins BARYA · RESUME HUNT",
                        palette = palette,
                        showPlayIcon = false,
                        modifier = Modifier.focusRequester(actionFocus),
                        onClick = {
                            audio.play(SoundCue.ButtonClick)
                            engine.dismissChest()
                            onSync()
                        }
                    )
                }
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
    revision: Long = engine.revision,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION") revision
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
                    IntroStat("NEXT", "${engine.xp}/${engine.xpTarget}")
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
                        else "Leaving now ends the active survival run. Bestiary & kill progress are saved.",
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
    revision: Long = engine.revision,
    onOpenRewards: () -> Unit,
    onMainMenu: () -> Unit,
    onRetry: () -> Unit,
    onShare: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION") revision
    val win = engine.won
    val resultEntrance = cinematicProgress("result-$win", state.reducedMotion || win, 650)
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val claimFocus = remember { FocusRequester() }
    var victoryBurstSec by remember(win) { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { runCatching { claimFocus.requestFocus() } }
    LaunchedEffect(win) {
        if (!win || state.reducedMotion) return@LaunchedEffect
        var prevNs = 0L
        while (victoryBurstSec < 2.6f) {
            withFrameNanos { ns ->
                if (prevNs != 0L) {
                    victoryBurstSec += ((ns - prevNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                }
                prevNs = ns
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f))
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } },
        contentAlignment = Alignment.Center
    ) {
        if (!win) DefeatCinematicBackdrop(state.reducedMotion, palette.dawnCrimson)
        if (win) {
            val (vRarity, vAccent) = when (engine.config.victoryEffect) {
                VictoryEffectId.DawnRays -> Rarity.Uncommon to GoldC
                VictoryEffectId.DiwaHalo -> Rarity.Rare to Color(0xFF4AF2D8)
                VictoryEffectId.SarimanokPlume -> Rarity.Epic to Color(0xFF4FB3FF)
                VictoryEffectId.ApolakiCrown -> Rarity.Epic to GoldC
                VictoryEffectId.BathalaAscension -> Rarity.Legendary to GoldC
            }
            TreasureJackpotStageCanvas(
                rarity = vRarity,
                accentColor = vAccent,
                burstActive = true,
                burstProgressSec = victoryBurstSec,
                impactFlash = 0f,
                reducedMotion = state.reducedMotion,
                seedKey = engine.config.victoryEffect,
                originYFraction = 0.20f,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .graphicsLayer {
                    alpha = if (win) 1f else resultEntrance
                    translationY = if (win) 0f else (1f - resultEntrance) * 24.dp.toPx()
                }
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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

            if (!win) {
                Text(
                    "THE RUN HAS ENDED",
                    fontFamily = mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = palette.dawnCrimson
                )
            }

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
}

// ----------------------------------------------------------------- World Rendering

private fun DrawScope.drawWorld(
    e: FolkloreEngine,
    atlas: FolkloreAtlas,
    scratch: WorldDrawScratch,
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

            for (i in 0 until e.decals.size) {
                val d = e.decals[i]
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

            for (i in 0 until e.groundHazards.size) {
                val gh = e.groundHazards[i]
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

            for (i in 0 until e.flasks.size) {
                val fl = e.flasks[i]
                val p = fl.progress.coerceIn(0f, 1f)
                val fx = fl.startX + (fl.targetX - fl.startX) * p
                val fy = fl.startY + (fl.targetY - fl.startY) * p
                val arcLift = sin(p * PI.toFloat()) * 40f
                val tCol = if (fl.evolved) GoldC else Color(0xFF4AF2D8)
                drawPixelRing(fl.targetX, fl.targetY, fl.radius * (0.35f + 0.55f * p), tCol.copy(alpha = 0.42f * p), pxSize = 2.5f, stepDeg = 20)
                if (vfxQuality >= 1) {
                    for (tr in 1..3) {
                        val tp = (p - tr * 0.08f).coerceAtLeast(0f)
                        val txP = ((fl.startX + (fl.targetX - fl.startX) * tp) / 2f).roundToInt() * 2f
                        val tyP = ((fl.startY + (fl.targetY - fl.startY) * tp - sin(tp * PI.toFloat()) * 40f) / 2f).roundToInt() * 2f
                        val sz = (4.5f - tr * 0.8f).coerceAtLeast(2f)
                        drawRect(tCol.copy(alpha = 0.65f * (1f - tr * 0.25f)), Offset(txP - sz * 0.5f, tyP - sz * 0.5f), Size(sz, sz))
                    }
                }
                drawPixel(atlas.shadowSmall, fx, fy + 1f, 1f)
                rotate(p * 420f, Offset(fx, fy - arcLift)) {
                    drawPixel(atlas.tubig, fx, fy - arcLift, 1.35f)
                }
            }

            for (i in 0 until e.pools.size) {
                val pool = e.pools[i]
                if (abs(pool.x - e.px) > w / 2f + pool.radius || abs(pool.y - e.py) > h / 2f + pool.radius) continue
                val fade = (pool.life / pool.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                val c = when {
                    pool.kind == 1 -> Color(0xFFFF7A33)
                    pool.kind == 2 -> Color(0xFF34D399)
                    pool.evolved -> GoldC
                    else -> Color(0xFF4AF2D8)
                }
                val pulseR = pool.radius * (0.94f + 0.06f * sin(e.time * 6f))
                val moteColor = if (pool.kind == 2) Color(0xFFC06EFF) else Color(0xFFFFF4B8)
                // Pixel-dithered ground pool fill (no smooth anti-aliased circle)
                val step = 10f
                val rSq = (pulseR * 0.88f) * (pulseR * 0.88f)
                var dy = -pulseR + 4f
                while (dy <= pulseR - 4f) {
                    var dx = -pulseR + 4f
                    while (dx <= pulseR - 4f) {
                        if (dx * dx + dy * dy <= rSq && (((dx.toInt() + dy.toInt()) and 1) == 0)) {
                            val pxQ = ((pool.x + dx) / 3f).roundToInt() * 3f
                            val pyQ = ((pool.y + dy) / 3f).roundToInt() * 3f
                            drawRect(c.copy(alpha = 0.24f * fade), Offset(pxQ, pyQ), Size(3f, 3f))
                        }
                        dx += step
                    }
                    dy += step
                }
                drawPixelRing(pool.x, pool.y, pulseR, c.copy(alpha = 0.72f * fade), pxSize = 3f, stepDeg = 12, phaseOffset = e.time * 0.4f)
                val waveFrac = (e.time * 1.3f) % 1f
                drawPixelRing(pool.x, pool.y, pulseR * waveFrac, moteColor.copy(alpha = (1f - waveFrac) * 0.50f * fade), pxSize = 2.5f, stepDeg = 20)
                drawPixelRing(pool.x, pool.y, pool.radius * 0.56f, c.copy(alpha = 0.48f * fade), pxSize = 2.5f, stepDeg = 30, phaseOffset = e.time * 1.8f)
                if (vfxQuality >= 1) {
                    for (m in 0..4) {
                        val ma = e.time * 2.2f + m * 1.25f
                        val mr = pool.radius * (0.28f + ((m * 0.17f + e.time * 0.4f) % 0.48f))
                        val mAlpha = (0.45f + 0.55f * sin(e.time * 6f + m)).coerceIn(0f, 1f) * fade
                        val mx = ((pool.x + cos(ma) * mr) / 2.5f).roundToInt() * 2.5f
                        val my = ((pool.y + sin(ma) * mr) / 2.5f).roundToInt() * 2.5f
                        drawRect(moteColor.copy(alpha = mAlpha), Offset(mx, my), Size(3f, 3f))
                    }
                }
            }

            for (i in 0 until e.bossStrikes.size) {
                val bs = e.bossStrikes[i]
                val p = (1f - bs.timer / bs.maxTimer.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                val ringC = if (bs.hurtsEnemies) RareBlue else dangerAccent
                // Crisp pixel-stepped danger sigil + crosshairs + filling radial ring
                val step = 12f
                val rSq = (bs.radius * 0.85f) * (bs.radius * 0.85f)
                var dy = -bs.radius + 6f
                while (dy <= bs.radius - 6f) {
                    var dx = -bs.radius + 6f
                    while (dx <= bs.radius - 6f) {
                        if (dx * dx + dy * dy <= rSq && (((dx.toInt() xor dy.toInt()) and 3) == 0)) {
                            drawRect(ringC.copy(alpha = 0.18f), Offset(bs.x + dx, bs.y + dy), Size(3f, 3f))
                        }
                        dx += step
                    }
                    dy += step
                }
                drawPixelRing(bs.x, bs.y, bs.radius, ringC.copy(alpha = 0.90f), pxSize = 3.5f, stepDeg = 12)
                drawPixelRing(bs.x, bs.y, bs.radius * p, GoldC.copy(alpha = 0.92f), pxSize = 3f, stepDeg = 16, phaseOffset = e.time * 2f)
                drawRect(ringC.copy(alpha = 0.75f), Offset(bs.x - 9f, bs.y - 1.5f), Size(18f, 3f))
                drawRect(ringC.copy(alpha = 0.75f), Offset(bs.x - 1.5f, bs.y - 9f), Size(3f, 18f))
            }

            for (i in 0 until e.bossBeams.size) {
                val bb = e.bossBeams[i]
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
                for (st in 0..steps) {
                    val frac = st / steps.coerceAtLeast(1).toFloat()
                    val bx = ((bb.x1 + dx * frac) / 3f).roundToInt() * 3f
                    val by = ((bb.y1 + dy * frac) / 3f).roundToInt() * 3f
                    drawRect(col, Offset(bx - pxSz / 2f, by - pxSz / 2f), Size(pxSz, pxSz))
                    if (isFiring && st % 2 == 0) {
                        val coreSz = (pxSz * 0.48f).coerceAtLeast(2.5f)
                        drawRect(Color.White, Offset(bx - coreSz / 2f, by - coreSz / 2f), Size(coreSz, coreSz))
                    }
                }
            }

            val ar = e.auraRadius()
            if (ar > 0f) {
                val bawangEvo = e.isEvolved(WeaponId.Bawang)
                val wardColor = if (bawangEvo) GoldC else Color(0xFF8BE8A2)
                val runeAccent = if (bawangEvo) Color(0xFF46C95E) else Color(0xFFC06EFF)
                // Pixel-stepped rotating protective Babaylan ward ring
                val waveU = (e.time * 1.15f) % 1f
                drawPixelRing(e.px, e.py + 4f, ar * (0.38f + 0.62f * waveU), wardColor.copy(alpha = 0.34f * (1f - waveU)), pxSize = 2.5f, stepDeg = 18)
                drawPixelRing(e.px, e.py + 4f, ar, wardColor.copy(alpha = 0.66f), pxSize = 3f, stepDeg = 10, phaseOffset = e.time * 0.45f)
                drawPixelRing(e.px, e.py + 4f, ar * 0.78f, runeAccent.copy(alpha = 0.36f), pxSize = 2.5f, stepDeg = 20, phaseOffset = -e.time * 0.9f)
                val dots = if (vfxQuality == 0) 8 else 14
                for (i in 0 until dots) {
                    val a = e.time * 1.1f + i * (2f * PI.toFloat() / dots)
                    val ax = ((e.px + cos(a) * ar) / 2f).roundToInt() * 2f
                    val ay = ((e.py + 4f + sin(a) * ar) / 2f).roundToInt() * 2f
                    val sz = if (i % 3 == 0) 4.5f else 2.5f
                    drawRect(runeAccent.copy(alpha = 0.88f), Offset(ax - sz * 0.5f, ay - sz * 0.5f), Size(sz, sz))
                }
            }

            for (i in 0 until e.props.size) {
                val pr = e.props[i]
                if (pr.dead || abs(pr.x - e.px) > w / 2f + 24f || abs(pr.y - e.py) > h / 2f + 24f) continue
                drawPixel(atlas.shadowSmall, pr.x, pr.y + 7f, 1.7f)
                drawPixel(atlas.banga, pr.x, pr.y, 1.8f)
            }

            for (i in 0 until e.pickups.size) {
                val p = e.pickups[i]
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

            // Equipped Player Aura & Special Animation cues
            val auraCfg = e.config.aura
            if (auraCfg != GameAuraId.None && vfxQuality >= 1) {
                val auraCol = Color(auraCfg.colorHex)
                drawPixelRing(e.px, e.py + 8f, 26f + sin(e.time * 4f) * 2.5f, auraCol.copy(alpha = 0.48f), pxSize = 3f, stepDeg = 15, phaseOffset = e.time * 1.4f)
            }
            when (e.config.specialAnim) {
                SpecialAnimId.ShadowStep -> if (e.dashTimer > 0f || e.specialAnimPulse > 0f) {
                    for (ghost in 1..3) {
                        val gx = ((e.px - e.faceX * (ghost * 14f)) / 2f).roundToInt() * 2f
                        val gy = ((e.py - e.faceY * (ghost * 14f) - 8f) / 2f).roundToInt() * 2f
                        val gSz = 14f - ghost * 2.5f
                        drawRect(EpicPurple.copy(alpha = 0.42f - ghost * 0.10f), Offset(gx - gSz * 0.5f, gy - gSz * 0.5f), Size(gSz, gSz))
                    }
                }
                SpecialAnimId.DiwataFloat -> if (hypot(e.moveInX, e.moveInY) > 0.05f) {
                    drawPixelRing(e.px - e.faceX * 10f, e.py + 10f, 11f, Color(0xFF4AF2D8).copy(alpha = 0.48f), pxSize = 2.5f, stepDeg = 45, phaseOffset = e.time * 3f)
                }
                SpecialAnimId.SolarEntrance, SpecialAnimId.CelestialHerald -> if (e.specialAnimPulse > 0f) {
                    val pulseAlpha = (e.specialAnimPulse / 0.7f).coerceIn(0f, 1f)
                    val pulseR = 24f + (1f - pulseAlpha) * 44f
                    drawPixelRing(e.px, e.py - 4f, pulseR, GoldC.copy(alpha = 0.78f * pulseAlpha), pxSize = 3f, stepDeg = 18, phaseOffset = e.time * 4f)
                }
                SpecialAnimId.Standard -> {}
            }
            if (e.shieldHp > 0f) {
                drawPixelRing(e.px, e.py - 8f, 25f, RareBlue.copy(alpha = 0.85f), pxSize = 3f, stepDeg = 15, phaseOffset = -e.time * 2f)
            }
            // Grounded contact shadow planted directly underneath hero boot soles (e.py + 6.8f ground plane)
            drawPixel(atlas.shadowMed, e.px, e.py + 6.8f, 2.0f)
            if (e.hurtFlash > 0f) drawPixelRing(e.px, e.py - 8f, 21f, dangerAccent.copy(alpha = (e.hurtFlash * 1.8f).coerceIn(0f, 1f)), pxSize = 3f, stepDeg = 15)

            scratch.enemies.clear()
            scratch.enemies.addAll(e.enemies)
            scratch.enemies.sortWith(scratch.yComparator)
            val frozen = e.freezeTimer > 0f
            for (i in 0 until scratch.enemies.size) {
                val en = scratch.enemies[i]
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
            for (i in 0 until e.projectiles.size) {
                val p = e.projectiles[i]
                if (abs(p.x - e.px) > w / 2f + 24f || abs(p.y - e.py) > h / 2f + 24f) continue
                val spd = hypot(p.vx, p.vy).coerceAtLeast(1f)
                val tx = -p.vx / spd
                val ty = -p.vy / spd
                when (p.kind) {
                    0 -> {
                        // Crisp 3-step pixel comet motes behind faceted salt crystal (no lollipop sticks)
                        val saltCore = if (p.evolved) GoldC else Color(0xFF8BE2FF)
                        for (st in 1..3) {
                            val dist = st * (if (p.evolved) 6.5f else 5f)
                            val mx = ((p.x + tx * dist) / 2f).roundToInt() * 2f
                            val my = ((p.y + ty * dist) / 2f).roundToInt() * 2f
                            val sz = (5f - st).coerceAtLeast(2f)
                            val col = if (st == 1) Color.White else if (st == 2) saltCore else skinTrail
                            drawRect(col.copy(alpha = 0.86f - st * 0.22f), Offset(mx - sz * 0.5f, my - sz * 0.5f), Size(sz, sz))
                        }
                        if (p.evolved) {
                            drawPixelRing(p.x, p.y, 10.5f, GoldC.copy(alpha = 0.65f), pxSize = 2f, stepDeg = 90, phaseOffset = e.time * 6f)
                        }
                        rotate(e.time * 360f + p.x * 2f, Offset(p.x, p.y)) {
                            drawPixel(atlas.salt, p.x, p.y, if (p.evolved) 1.25f else 1.05f)
                        }
                    }
                    2 -> {
                        val windCol = if (p.evolved) GoldC else skinTrail
                        for (st in 1..4) {
                            val dist = st * 5.5f
                            val sz = (4.5f - st * 0.7f).coerceAtLeast(2f)
                            drawRect(windCol.copy(alpha = 0.80f - st * 0.16f), Offset(p.x + tx * dist - sz * 0.5f, p.y + ty * dist - sz * 0.5f), Size(sz, sz))
                        }
                        drawPixelRing(p.x, p.y, 12f, windCol.copy(alpha = 0.62f), pxSize = 2f, stepDeg = 60, phaseOffset = e.time * 10f)
                        val spinDeg = e.time * 1080f + atan2(p.vy, p.vx) * 180f / PI.toFloat()
                        rotate(spinDeg, Offset(p.x, p.y)) {
                            drawPixel(atlas.balisong, p.x, p.y, if (p.evolved) 1.25f else 1.1f)
                        }
                    }
                    3 -> {
                        drawPixelRing(p.x, p.y, 10f, GoldC.copy(alpha = 0.65f), pxSize = 2f, stepDeg = 60, phaseOffset = e.time * 4f)
                        drawPixel(atlas.bossOrb, p.x, p.y, 1.9f)
                    }
                    4 -> {
                        val spCol = if (p.evolved) GoldC else Color(0xFF4AF2D8)
                        val pxPerpX = -ty; val pxPerpY = tx
                        for (wStep in 1..4) {
                            val wave = sin(e.time * 16f + wStep * 1.1f + p.x * 0.1f) * 3.5f
                            val wx = ((p.x + tx * (wStep * 4.5f) + pxPerpX * wave) / 2f).roundToInt() * 2f
                            val wy = ((p.y + ty * (wStep * 4.5f) + pxPerpY * wave) / 2f).roundToInt() * 2f
                            val sz = (5f - wStep * 0.7f).coerceAtLeast(2f)
                            drawRect(spCol.copy(alpha = 0.82f - wStep * 0.16f), Offset(wx - sz * 0.5f, wy - sz * 0.5f), Size(sz, sz))
                        }
                        drawPixelRing(p.x, p.y, 9.5f, spCol.copy(alpha = 0.75f), pxSize = 2f, stepDeg = 60, phaseOffset = e.time * 3f)
                        drawPixel(atlas.anitoSpirit, p.x, p.y, if (p.evolved) 1.18f else 1.0f)
                    }
                    5 -> {
                        val outerFire = if (p.evolved) GoldC else Color(0xFFD71920)
                        val midFire = Color(0xFFFF7828)
                        for (st in 1..4) {
                            val dist = st * 4.8f
                            val jx = sin(e.time * 24f + st * 2f) * 2f
                            val fx = ((p.x + tx * dist + jx) / 2f).roundToInt() * 2f
                            val fy = ((p.y + ty * dist) / 2f).roundToInt() * 2f
                            val sz = (5.5f - st * 0.8f).coerceAtLeast(2f)
                            val col = when (st) {
                                1 -> Color(0xFFFFF3A8)
                                2 -> midFire
                                else -> outerFire
                            }
                            drawRect(col.copy(alpha = 0.90f - st * 0.16f), Offset(fx - sz * 0.5f, fy - sz * 0.5f), Size(sz, sz))
                        }
                        drawPixel(atlas.ancestralFlame, p.x, p.y, if (p.evolved) 1.25f else 1.05f)
                    }
                    6 -> {
                        val venCol = if (p.evolved) Color(0xFFC06EFF) else UncommonGreen
                        for (st in 1..3) {
                            val dist = st * 5.5f
                            val sz = (3.5f - st * 0.5f).coerceAtLeast(2f)
                            drawRect((if (st == 1) Color(0xFF9AFF80) else venCol).copy(alpha = 0.85f - st * 0.2f), Offset(p.x + tx * dist - sz * 0.5f, p.y + ty * dist - sz * 0.5f), Size(sz, sz))
                        }
                        val dartDeg = atan2(p.vy, p.vx) * 180f / PI.toFloat() + 45f
                        rotate(dartDeg, Offset(p.x, p.y)) {
                            drawPixel(atlas.sumpit, p.x, p.y, if (p.evolved) 1.25f else 1.05f)
                        }
                    }
                    7 -> {
                        for (st in 1..5) {
                            val dist = st * 4.8f
                            val sz = if (st <= 2) 4f else 2.5f
                            drawRect((if (st <= 2) Color.White else Color(0xFFFFCF4A)).copy(alpha = 0.92f - st * 0.14f), Offset(p.x + tx * dist - sz * 0.5f, p.y + ty * dist - sz * 0.5f), Size(sz, sz))
                        }
                        val deg = atan2(p.vy, p.vx) * 180f / PI.toFloat() + 45f
                        rotate(deg, Offset(p.x, p.y)) { drawPixel(atlas.sibat, p.x, p.y, 1.25f) }
                    }
                    8 -> {
                        for (st in 1..4) {
                            val dist = st * 5.5f
                            val sz = (4.2f - st * 0.55f).coerceAtLeast(2f)
                            val trail = if (p.evolved) GoldC else Color(0xFF9AFF80)
                            drawRect(trail.copy(alpha = 0.82f - st * 0.14f), Offset(p.x + tx * dist - sz * 0.5f, p.y + ty * dist - sz * 0.5f), Size(sz, sz))
                        }
                        val arrowDeg = atan2(p.vy, p.vx) * 180f / PI.toFloat() + 45f
                        rotate(arrowDeg, Offset(p.x, p.y)) { drawPixel(atlas.panaArrow, p.x, p.y, if (p.evolved) 1.2f else 1.0f) }
                    }
                    else -> {
                        drawPixelRing(p.x, p.y, 8f, Color(0xFFB54DFF).copy(alpha = 0.55f), pxSize = 2f, stepDeg = 90, phaseOffset = e.time * 4f)
                        drawPixel(atlas.spiritBolt, p.x, p.y, 1.3f)
                    }
                }
            }

            val orbCount = e.fillOrbitAmulets(scratch.orbitX, scratch.orbitY)
            if (orbCount > 0) {
                val antingEvo = e.isEvolved(WeaponId.Anting)
                val rOrb = e.orbitRadius()
                val orbCol = if (antingEvo) Color(0xFF4AF2D8) else GoldC
                drawPixelRing(e.px, e.py, rOrb, GoldC.copy(alpha = 0.28f), pxSize = 2.5f, stepDeg = 18, phaseOffset = e.time * 2.2f)
                for (i in 0 until orbCount) {
                    val ax = scratch.orbitX[i]
                    val ay = scratch.orbitY[i]
                    val aCur = atan2(ay - e.py, ax - e.px)
                    for (tr in 1..3) {
                        val trailA = aCur - tr * 0.10f
                        val ox = ((e.px + cos(trailA) * rOrb) / 2f).roundToInt() * 2f
                        val oy = ((e.py + sin(trailA) * rOrb) / 2f).roundToInt() * 2f
                        val sz = (4.5f - tr * 0.8f).coerceAtLeast(2f)
                        drawRect(orbCol.copy(alpha = 0.72f - tr * 0.18f), Offset(ox - sz * 0.5f, oy - sz * 0.5f), Size(sz, sz))
                    }
                    if (antingEvo) {
                        drawPixelRing(ax, ay, 12.5f, GoldC.copy(alpha = 0.72f), pxSize = 2f, stepDeg = 60, phaseOffset = e.time * 4f)
                    }
                    drawPixel(atlas.anting, ax, ay, if (antingEvo) 1.32f else 1.18f)
                }
            }

            if (vfxQuality >= 1) {
                val step = if (vfxQuality == 1) 2 else 1
                var i = 0
                while (i < e.fx.size) {
                    drawFx(e.fx[i], e.config.weaponSkin, e.config.deathEffect, scratch.sibatPath)
                    i += step
                }
            }

            for (i in 0 until e.popups.size) {
                val pop = e.popups[i]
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
            for (i in 0 until e.pickups.size) {
                val p = e.pickups[i]
                if (p.kind == 3) drawEdgeMarker(p.x - e.px, p.y - e.py, w, h, rarityColor(p.tier))
            }
            for (i in 0 until e.enemies.size) {
                val en = e.enemies[i]
                if (en.type.boss) drawEdgeMarker(en.x - e.px, en.y - e.py, w, h, dangerAccent)
                else if (en.elite && !en.dead) drawEdgeMarker(en.x - e.px, en.y - e.py, w, h, GoldC)
            }
        }
    }

    val edgeCol = when {
        e.freezeTimer > 0f -> Color(0xFF4FB3FF).copy(alpha = 0.22f)
        e.activeEvent == WorldEventType.BloodMoon || (e.bossPhase2 && e.bossAlive) -> dangerAccent.copy(alpha = 0.22f + 0.08f * sin(e.time * 4f))
        e.activeEvent == WorldEventType.BaleteMist -> Color(0xFF1A2826).copy(alpha = 0.44f)
        else -> Color.Black.copy(alpha = 0.22f)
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
    val mx = (w / 2f + cos(a) * (w / 2f - 22f)).coerceIn(18f, w - 18f)
    val my = (h / 2f + sin(a) * (h / 2f - 32f)).coerceIn(118f, h - 28f)
    val ux = cos(a); val uy = sin(a)
    val pxp = -uy; val pyp = ux
    // Crisp quantized directional chevron beacon
    val tipX = mx + ux * 7f; val tipY = my + uy * 7f
    val lX = mx - ux * 5f + pxp * 6f; val lY = my - uy * 5f + pyp * 6f
    val rX = mx - ux * 5f - pxp * 6f; val rY = my - uy * 5f - pyp * 6f
    for (st in 0..4) {
        val f = st / 4f
        val x1 = lX + (tipX - lX) * f; val y1 = lY + (tipY - lY) * f
        val x2 = rX + (tipX - rX) * f; val y2 = rY + (tipY - rY) * f
        drawRect(Color.Black.copy(alpha = 0.9f), Offset(x1 - 3f, y1 - 3f), Size(6f, 6f))
        drawRect(Color.Black.copy(alpha = 0.9f), Offset(x2 - 3f, y2 - 3f), Size(6f, 6f))
    }
    for (st in 0..4) {
        val f = st / 4f
        val x1 = lX + (tipX - lX) * f; val y1 = lY + (tipY - lY) * f
        val x2 = rX + (tipX - rX) * f; val y2 = rY + (tipY - rY) * f
        drawRect(color, Offset(x1 - 1.8f, y1 - 1.8f), Size(3.6f, 3.6f))
        drawRect(color, Offset(x2 - 1.8f, y2 - 1.8f), Size(3.6f, 3.6f))
    }
    drawRect(Color.White, Offset(mx - 1.8f, my - 1.8f), Size(3.6f, 3.6f))
}

private fun tileKindAndProp(ix: Int, iy: Int, realm: RealmTheme): Triple<Int, Int, Pair<Float, Float>> {
    // Non-periodic hash: 80% calm open terrain tiles (0..3), 20% sparse micro-accents (4..7)
    val h = ((ix * 73856093) xor (iy * 19349663) xor ((ix + 3 * iy) * 83492791)) and 0x7FFFFFFF
    val zx = floor(ix / 3.0).toInt()
    val zy = floor(iy / 3.0).toInt()
    val zHash = ((zx * 73856093) xor (zy * 19349663) xor 0x51A7) and 0x7FFFFFFF
    val bucket = h % 20
    val tileIdx = if (bucket < 16) (h ushr 4) and 3 else 4 + ((h ushr 4) and 3)
    val propHash = ((ix * 83492791) xor (iy * 297121507) xor ((ix * 7 + iy * 13) * 19349663)) and 0x7FFFFFFF
    val propU = propHash and 0xFF
    val jx = (((propHash ushr 8) and 31) - 16).toFloat()
    val jy = (((propHash ushr 13) and 31) - 16).toFloat()
    val effectiveU = if ((ix in -1..1 && iy in -1..1) || ((zHash % 5) == 0 && propU in 0..7)) 255 else propU
    return Triple(tileIdx, effectiveU, jx to jy)
}

private fun DrawScope.drawForegroundCanopies(e: FolkloreEngine, atlas: FolkloreAtlas, density: Float, shakeEnabled: Boolean) {
    val w = size.width / density
    val h = size.height / density
    val (sx, sy) = if (!shakeEnabled) (0f to 0f) else e.shakeOffset(e.time, maxPx = 11f)
    val tile = 64f
    val x0 = floor((e.px - w / 2f - tile) / tile).toInt()
    val x1 = ceil((e.px + w / 2f + tile) / tile).toInt()
    val y0 = floor((e.py - h / 2f - tile) / tile).toInt()
    val y1 = ceil((e.py + h / 2f + tile) / tile).toInt()
    val realm = e.currentRealm
    val swayB = ((e.time * 1.8f).toInt() and 1) == 1

    scale(density, density, Offset.Zero) {
        translate(w / 2f - e.px + sx, h / 2f - e.py + sy) {
            for (iy in y0..y1) for (ix in x0..x1) {
                val (_, u, jitter) = tileKindAndProp(ix, iy, realm)
                val cx = ix * tile + 32f + jitter.first
                val cy = iy * tile + 32f + jitter.second
                // Only upper canopy crowns slightly below hero's feet (so hero walks cleanly behind trees/huts)
                if (cy <= e.py + 8f || cy > e.py + 96f || abs(cx - e.px) > 105f) continue
                val bmp: ImageBitmap
                val sc: Float
                val pyOff: Float
                when (realm) {
                    RealmTheme.AncientBarangay -> when {
                        u < 4 -> { bmp = atlas.bahayKubo; sc = 2.2f; pyOff = -8f }
                        u in 4..8 -> { bmp = if (swayB) atlas.bambooB else atlas.bamboo; sc = 2.0f; pyOff = -4f }
                        else -> continue
                    }
                    RealmTheme.EnchantedForest, RealmTheme.MistMountain -> when {
                        u < 5 -> { bmp = if (swayB) atlas.bambooB else atlas.bamboo; sc = 2.0f; pyOff = -4f }
                        u in 6..7 -> { bmp = atlas.balete; sc = 2.3f; pyOff = -10f }
                        else -> continue
                    }
                    else -> continue
                }
                val nearHero = hypot(cx - e.px, cy - e.py) < 46f
                val alpha = if (nearHero) 0.45f else 0.96f
                val crownH = (bmp.height * 0.56f).roundToInt().coerceAtLeast(1)
                val dw = (bmp.width * sc).roundToInt().coerceAtLeast(1)
                val dh = (crownH * sc).roundToInt().coerceAtLeast(1)
                val fullH = (bmp.height * sc).roundToInt().coerceAtLeast(1)
                val ox = (cx - dw / 2f).roundToInt()
                val oy = (cy + pyOff - fullH / 2f).roundToInt()
                drawImage(
                    bmp,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(bmp.width, crownH),
                    dstOffset = IntOffset(ox, oy),
                    dstSize = IntSize(dw, dh),
                    alpha = alpha,
                    filterQuality = FilterQuality.None
                )
            }
        }
    }
}

private fun DrawScope.drawGroundAndProps(e: FolkloreEngine, atlas: FolkloreAtlas, w: Float, h: Float, realm: RealmTheme, graphicsQuality: Int) {
    val tile = 64f
    val x0 = floor((e.px - w / 2f - tile) / tile).toInt()
    val x1 = ceil((e.px + w / 2f + tile) / tile).toInt()
    val y0 = floor((e.py - h / 2f - tile) / tile).toInt()
    val y1 = ceil((e.py + h / 2f + tile) / tile).toInt()
    val tiles = atlas.realmGroundTiles[realm] ?: atlas.groundTiles
    val count = tiles.size

    // Pass 1: Clustered 32x32 realm tiles rendered cleanly at 64dp (2.0 dp/texel)
    for (iy in y0..y1) for (ix in x0..x1) {
        val (tileIdx, _, _) = tileKindAndProp(ix, iy, realm)
        val bmp = tiles[tileIdx % count]
        drawImage(
            bmp,
            dstOffset = IntOffset((ix * tile).roundToInt(), (iy * tile).roundToInt()),
            dstSize = IntSize(tile.toInt() + 1, tile.toInt() + 1),
            filterQuality = FilterQuality.None
        )
    }

    if (graphicsQuality == 0) return

    // Pass 2: Ground-first stepped pixel torchlight, lava glow & spirit rune pools before props
    val flicker = 0.85f + 0.15f * sin(e.time * 11f)
    for (iy in y0..y1) for (ix in x0..x1) {
        val (_, u, jitter) = tileKindAndProp(ix, iy, realm)
        val cx = ix * tile + 32f + jitter.first
        val cy = iy * tile + 32f + jitter.second
        val isTorch = u in 14..15 && realm != RealmTheme.MoonlitMangrove
        val isVent = u < 4 && realm == RealmTheme.VolcanicWasteland
        val isIdol = u < 4 && realm == RealmTheme.TempleRuins
        if (isTorch || isVent) {
            val glowC = if (isVent) Color(0xFFFF5E24) else Color(0xFFFFA834)
            val rad = (if (isVent) 46f else 42f) * flicker
            val step = 8f
            var dy = -rad
            while (dy <= rad) {
                var dx = -rad
                while (dx <= rad) {
                    val d2 = dx * dx + dy * dy
                    if (d2 <= rad * rad && (((dx.toInt() xor dy.toInt()) and 1) == 0)) {
                        val falloff = 1f - sqrt(d2) / rad
                        val qx = ((cx + dx) / 4f).roundToInt() * 4f
                        val qy = ((cy + 6f + dy) / 4f).roundToInt() * 4f
                        drawRect(glowC.copy(alpha = 0.17f * falloff), Offset(qx, qy), Size(4f, 4f))
                    }
                    dx += step
                }
                dy += step
            }
        } else if (isIdol) {
            drawPixelRing(cx, cy + 8f, 26f, Color(0xFF4AF2D8).copy(alpha = 0.16f), pxSize = 3f, stepDeg = 20)
        }
    }

    // Pass 3: Human-scale scattered props with sub-tile jitter & grounded contact shadows
    val frameB = ((e.time * 5f).toInt() and 1) == 1
    val swayB = ((e.time * 1.8f).toInt() and 1) == 1
    for (iy in y0..y1) for (ix in x0..x1) {
        val (_, u, jitter) = tileKindAndProp(ix, iy, realm)
        val cx = ix * tile + 32f + jitter.first
        val cy = iy * tile + 32f + jitter.second
        when (realm) {
            RealmTheme.AncientBarangay -> when {
                u < 4 -> { drawPixel(atlas.shadowLarge, cx, cy + 19f, 2.3f); drawPixel(atlas.bahayKubo, cx, cy - 8f, 2.2f) }
                u in 4..8 -> { drawPixel(atlas.shadowLarge, cx, cy + 25f, 1.5f); drawPixel(if (swayB) atlas.bambooB else atlas.bamboo, cx, cy - 4f, 2.0f) }
                u in 10..12 -> { drawPixel(atlas.shadowMed, cx, cy + 9f, 1.5f); drawPixel(atlas.stone, cx, cy + 2f, 1.8f) }
                u in 14..15 -> { drawPixel(atlas.shadowSmall, cx, cy + 15f, 1.5f); drawPixel(if (frameB) atlas.torchB else atlas.torchA, cx, cy, 1.9f) }
            }
            RealmTheme.TempleRuins -> when {
                u < 4 -> { drawPixel(atlas.shadowLarge, cx, cy + 17f, 1.7f); drawPixel(atlas.anitoIdol, cx, cy - 2f, 2.0f) }
                u in 8..13 -> { drawPixel(atlas.shadowMed, cx, cy + 9f, 1.6f); drawPixel(atlas.stone, cx, cy + 2f, 1.8f) }
                u in 14..15 -> { drawPixel(atlas.shadowSmall, cx, cy + 15f, 1.5f); drawPixel(if (frameB) atlas.torchB else atlas.torchA, cx, cy, 1.9f) }
            }
            RealmTheme.MoonlitMangrove -> when {
                u < 6 -> { drawPixel(atlas.shadowLarge, cx, cy + 13f, 1.7f); drawPixel(atlas.mangroveRoot, cx, cy, 2.1f) }
                u in 9..12 -> { drawPixel(atlas.shadowMed, cx, cy + 8f, 1.4f); drawPixel(atlas.stone, cx, cy + 2f, 1.65f) }
            }
            RealmTheme.VolcanicWasteland -> when {
                u < 4 -> drawPixel(atlas.volcanicVent, cx, cy + 4f, 2.1f)
                u in 8..13 -> { drawPixel(atlas.shadowMed, cx, cy + 9f, 1.6f); drawPixel(atlas.stone, cx, cy + 2f, 1.85f) }
                u in 14..15 -> { drawPixel(atlas.shadowSmall, cx, cy + 15f, 1.5f); drawPixel(if (frameB) atlas.torchB else atlas.torchA, cx, cy, 1.9f) }
            }
            RealmTheme.CursedTerraces -> when {
                u < 5 -> drawPixel(atlas.riceTerraceRidge, cx, cy + 6f, 2.2f)
                u in 8..12 -> { drawPixel(atlas.shadowMed, cx, cy + 9f, 1.5f); drawPixel(atlas.stone, cx, cy + 2f, 1.75f) }
                u in 14..15 -> { drawPixel(atlas.shadowSmall, cx, cy + 15f, 1.5f); drawPixel(if (frameB) atlas.torchB else atlas.torchA, cx, cy, 1.9f) }
            }
            else -> when {
                u < 5 -> { drawPixel(atlas.shadowLarge, cx, cy + 25f, 1.5f); drawPixel(if (swayB) atlas.bambooB else atlas.bamboo, cx, cy - 4f, 2.0f) }
                u in 6..7 -> { drawPixel(atlas.shadowLarge, cx, cy + 26f, 2.1f); drawPixel(atlas.balete, cx, cy - 10f, 2.3f) }
                u in 9..12 -> { drawPixel(atlas.shadowMed, cx, cy + 9f, 1.5f); drawPixel(atlas.stone, cx, cy + 2f, 1.8f) }
                u in 14..15 -> {
                    drawPixel(atlas.shadowSmall, cx, cy + 15f, 1.5f)
                    drawPixel(if (frameB) atlas.torchB else atlas.torchA, cx, cy, 1.9f)
                }
            }
        }
    }
}

private fun DrawScope.drawEnemySprite(en: Enemy, atlas: FolkloreAtlas, time: Float, frozen: Boolean, bossPhase2: Boolean) {
    val sp = atlas.spriteFor(en.type, en.skin, en.elite)
    val baseScale = when (en.type) {
        EnemyType.Tiyanak, EnemyType.Duwende -> 1.45f
        EnemyType.Nuno, EnemyType.MangkukulamFamiliar -> 1.50f
        EnemyType.Aswang, EnemyType.Manananggal, EnemyType.Engkanto, EnemyType.Balbal, EnemyType.Berbalang -> 1.60f
        EnemyType.Bungisngis, EnemyType.Tikbalang, EnemyType.Batibat -> 1.75f
        EnemyType.Kapre, EnemyType.Sigbin -> 1.90f
        EnemyType.Sarangay, EnemyType.Berberoka -> 2.05f
        EnemyType.Bakunawa -> 2.30f
        EnemyType.MariaMakiling, EnemyType.SarimanokGuardian, EnemyType.ApolakiTrial, EnemyType.AncientAswang -> 2.40f
    }
    val pixelScale = baseScale * (if (en.elite && !en.type.boss) 1.30f else 1f)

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
                val a = en.phase * 1.35f - i * 0.62f
                val bx = en.x - dir * i * 11.5f + cos(a) * 5f
                val by = en.y + sin(a) * 10f + i * 1.8f
                val sc = (2.15f - i * 0.14f).coerceAtLeast(1.1f)
                if (i == 8) drawPixel(atlas.bakunawaTail, bx, by, sc, flipX = en.facingLeft)
                else drawPixel(atlas.bakunawaBody, bx, by, sc)
            }
        }
    }

    val isFlyer = en.type in setOf(EnemyType.Manananggal, EnemyType.Engkanto, EnemyType.MangkukulamFamiliar, EnemyType.Berbalang, EnemyType.SarimanokGuardian)
    val hop = if (!frozen && (en.type == EnemyType.Tiyanak || en.type == EnemyType.Duwende)) abs(sin(en.phase * 2.4f)) * 2.2f else 0f
    val spriteHalfH = sp.a.height * pixelScale * 0.5f
    val shadowY = if (isFlyer) en.y + spriteHalfH + 3.5f else en.y + spriteHalfH - 1.5f
    val shadowScale = ((sp.a.width * pixelScale) / 13f).coerceIn(1.25f, 3.2f)
    drawPixel(if (en.radius >= 20f) atlas.shadowLarge else atlas.shadowMed, en.x, shadowY, shadowScale)

    val useB = if (frozen) false else (((time * 6f + en.phase) % 2f) >= 1f)
    val bmp = when {
        en.flash > 0f -> if (useB) sp.flashB else sp.flashA
        useB -> sp.b
        else -> sp.a
    }
    val bob = when {
        frozen -> 0f
        isFlyer -> sin(en.phase * 2.2f) * 3.5f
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
    } else {
        if (en.burnTimer > 0f) {
            val fOff = ((time * 9f + en.phase) % 1f) * 8f
            drawRect(Color(0xFFFFF3A8), Offset(en.x - 4f, en.y - en.radius - 3f - fOff), Size(3f, 3f))
            drawRect(Color(0xFFFF6E38), Offset(en.x + 3f, en.y - en.radius * 0.5f - fOff * 0.8f), Size(3f, 3f))
        }
        if (en.poisonTimer > 0f) {
            val pOff = ((time * 7f + en.phase * 1.3f) % 1f) * 7f
            drawRect(Color(0xFF9AFF80).copy(alpha = 0.88f), Offset(en.x - 6f, en.y - en.radius * 0.6f - pOff), Size(3.5f, 3.5f))
            drawRect(Color(0xFF34D399).copy(alpha = 0.85f), Offset(en.x + 3f, en.y - en.radius * 0.4f - pOff * 0.7f), Size(3f, 3f))
        }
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

private fun DrawScope.drawFx(f: Fx, weaponSkin: WeaponSkinId, deathEffect: DeathEffectId, sibatPath: Path) {
    val t = 1f - f.life / f.maxLife
    val skinCol = if (f.colorHint != 0L) Color(f.colorHint) else Color(weaponSkin.trailHex)
    when (f.kind) {
        0 -> {
            // Sweeping Itak/Bolo pixel-stepped razor crescent wave + blade tip sparks
            val angBase = atan2(f.y2, f.x2)
            val a = (1f - t).coerceIn(0f, 1f)
            val r = f.size * (0.84f + 0.18f * t)
            val pxOuter = if (f.evolved) 7f else 5.5f
            for (stepDeg in -60..60 step 6) {
                val rad = angBase + stepDeg * (PI.toFloat() / 180f)
                val taper = 1f - (abs(stepDeg) / 72f)
                val ox = ((f.x + cos(rad) * r) / 2f).roundToInt() * 2f
                val oy = ((f.y + sin(rad) * r) / 2f).roundToInt() * 2f
                val sz = (pxOuter * taper * (0.5f + 0.5f * a)).coerceAtLeast(2f)
                drawRect(skinCol.copy(alpha = 0.86f * a), Offset(ox - sz * 0.5f, oy - sz * 0.5f), Size(sz, sz))
                if (abs(stepDeg) <= 44) {
                    val ix = ((f.x + cos(rad) * (r * 1.04f)) / 2f).roundToInt() * 2f
                    val iy = ((f.y + sin(rad) * (r * 1.04f)) / 2f).roundToInt() * 2f
                    drawRect(Color.White.copy(alpha = 0.95f * a), Offset(ix - 2f, iy - 2f), Size(4f, 4f))
                }
                if (f.evolved && abs(stepDeg) <= 48) {
                    val ex = ((f.x + cos(rad) * (r * 0.82f)) / 2f).roundToInt() * 2f
                    val ey = ((f.y + sin(rad) * (r * 0.82f)) / 2f).roundToInt() * 2f
                    drawRect(Color(0xFFD71920).copy(alpha = 0.78f * a), Offset(ex - 2f, ey - 2f), Size(4f, 4f))
                }
            }
            for (sp in -1..1) {
                val spAng = angBase + sp * 0.56f
                val dist = r * (0.98f + t * 0.30f)
                val sx = ((f.x + cos(spAng) * dist) / 2f).roundToInt() * 2f
                val sy = ((f.y + sin(spAng) * dist) / 2f).roundToInt() * 2f
                drawRect(Color.White.copy(alpha = a), Offset(sx - 2f, sy - 2f), Size(4f, 4f))
            }
        }
        1 -> {
            // Quantized multi-branched Kidlat thunderbolt + pixel shockwave ring
            val alpha = (1f - t).coerceIn(0f, 1f)
            var px = f.x; var py = f.y
            val seed = (f.x * 31f + f.y * 17f).toInt()
            val outerBolt = if (f.evolved) GoldC else Color(0xFF4FB3FF)
            val innerBolt = if (f.evolved) Color(0xFF4FB3FF) else GoldC
            for (i in 1..6) {
                val nx = ((f.x + (f.x2 - f.x) * i / 6f + (((seed * i) % 18) - 9f) * (if (i == 6) 0f else 1f)) / 2f).roundToInt() * 2f
                val ny = ((f.y + (f.y2 - f.y) * i / 6f) / 2f).roundToInt() * 2f
                for (st in 0..4) {
                    val u = st / 4f
                    val bx = ((px + (nx - px) * u) / 2f).roundToInt() * 2f
                    val by = ((py + (ny - py) * u) / 2f).roundToInt() * 2f
                    val oSz = (if (f.evolved) 7f else 5.5f) * alpha + 1.5f
                    val iSz = 3.5f * alpha + 1f
                    drawRect(outerBolt.copy(alpha = 0.65f * alpha), Offset(bx - oSz * 0.5f, by - oSz * 0.5f), Size(oSz, oSz))
                    drawRect(innerBolt.copy(alpha = 0.88f * alpha), Offset(bx - iSz * 0.5f, by - iSz * 0.5f), Size(iSz, iSz))
                    drawRect(Color.White.copy(alpha = alpha), Offset(bx - 1f, by - 1f), Size(2f, 2f))
                }
                if (i == 2 || i == 4) {
                    val fDir = if (i == 2) -1f else 1f
                    val fx2 = nx + fDir * (14f + (seed and 7))
                    val fy2 = ny + 18f
                    for (st in 1..3) {
                        val u = st / 3f
                        val bx = ((nx + (fx2 - nx) * u) / 2f).roundToInt() * 2f
                        val by = ((ny + (fy2 - ny) * u) / 2f).roundToInt() * 2f
                        drawRect(outerBolt.copy(alpha = 0.72f * alpha), Offset(bx - 1.5f, by - 1.5f), Size(3f, 3f))
                    }
                }
                px = nx; py = ny
            }
            drawPixelRing(f.x2, f.y2, 10f + t * (if (f.evolved) 30f else 22f), outerBolt.copy(alpha = 0.78f * alpha), pxSize = 3f, stepDeg = 20)
            if (f.evolved) drawPixelRing(f.x2, f.y2, 5f + t * 18f, Color.White.copy(alpha = 0.65f * alpha), pxSize = 2f, stepDeg = 30)
        }
        2 -> drawPixelRing(f.x, f.y, f.size * (0.4f + t), skinCol.copy(alpha = 0.82f * (1f - t)), pxSize = 2.5f, stepDeg = 18)
        3 -> {
            // Weapon-colored elemental crystal/impact pixel burst
            val alpha = (1f - t).coerceIn(0f, 1f)
            val dist = f.size * (0.35f + t * 1.1f)
            val col = if (f.colorHint != 0L) Color(f.colorHint) else GoldC
            drawPixelRing(f.x, f.y, dist * 0.55f, col.copy(alpha = 0.52f * alpha), pxSize = 2f, stepDeg = 45)
            for (k in 0..5) {
                val a = k * 1.047f + t * 0.9f
                val sx = ((f.x + cos(a) * dist) / 2f).roundToInt() * 2f
                val sy = ((f.y + sin(a) * dist) / 2f).roundToInt() * 2f
                val sz = (if (f.evolved) 4.4f else 3.2f) * (1f - t * 0.5f)
                drawRect(if (k % 2 == 0) Color.White.copy(alpha = alpha) else col.copy(alpha = alpha), Offset(sx - sz * 0.5f, sy - sz * 0.5f), Size(sz, sz))
            }
        }
        4 -> drawPixelRing(f.x, f.y, f.size * t, GoldC.copy(alpha = 0.78f * (1f - t)), pxSize = 2.5f, stepDeg = 20)
        5 -> {
            val alpha = (1f - t).coerceIn(0f, 1f)
            drawPixelRing(f.x, f.y, f.size * (0.2f + t), Color(0xFF4AF2D8).copy(alpha = 0.90f * alpha), pxSize = 3f, stepDeg = 14)
        }
        6 -> {
            val alpha = (1f - t).coerceIn(0f, 1f)
            drawPixelRing(f.x, f.y, f.size * (0.5f + t * 0.7f), CrimsonC.copy(alpha = 0.88f * alpha), pxSize = 3f, stepDeg = 12)
            drawPixelRing(f.x, f.y, f.size * (0.3f + t), GoldC.copy(alpha = 0.92f * alpha), pxSize = 2.5f, stepDeg = 18)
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
            val elemCol = if (f.colorHint != 0L) Color(f.colorHint) else GoldC
            for (k in -1..2) {
                val a = baseAng + k * 0.42f
                val dist = f.size * (0.3f + t * 1.4f)
                val sz = (if (f.evolved) 4.2f else 3.5f) * (1f - t * 0.6f)
                drawRect(
                    if (k == 0) elemCol.copy(alpha = alpha) else Color.White.copy(alpha = alpha),
                    Offset(f.x + cos(a) * dist - sz / 2f, f.y + sin(a) * dist - sz / 2f),
                    Size(sz, sz)
                )
            }
        }
        9 -> {
            // Sibat war-pike lunge: pixel-quantized spear shaft, barbed spearhead, crimson tassel & pixel sonic ring
            val a = (1f - t).coerceIn(0f, 1f)
            val dx = f.x2 - f.x
            val dy = f.y2 - f.y
            val len = hypot(dx, dy).coerceAtLeast(1f)
            val ux = dx / len; val uy = dy / len
            val pxp = -uy; val pyp = ux
            val pikeCol = if (f.evolved) GoldC else Color(0xFFFFA94D)
            val steps = (len / 4f).toInt().coerceIn(4, 24)
            for (st in 0..steps) {
                val frac = st / steps.toFloat()
                val sx = ((f.x + dx * frac) / 2f).roundToInt() * 2f
                val sy = ((f.y + dy * frac) / 2f).roundToInt() * 2f
                val oSz = (if (f.evolved) 6f else 4.5f) * a + 1.5f
                drawRect(pikeCol.copy(alpha = 0.72f * a), Offset(sx - oSz * 0.5f, sy - oSz * 0.5f), Size(oSz, oSz))
                drawRect(Color.White.copy(alpha = a), Offset(sx - 1.2f, sy - 1.2f), Size(2.4f, 2.4f))
            }
            sibatPath.reset()
            sibatPath.apply {
                moveTo(f.x2 + ux * 10f, f.y2 + uy * 10f)
                lineTo(f.x2 - ux * 10f + pxp * 6.5f, f.y2 - uy * 10f + pyp * 6.5f)
                lineTo(f.x2 - ux * 6f, f.y2 - uy * 6f)
                lineTo(f.x2 - ux * 10f - pxp * 6.5f, f.y2 - uy * 10f - pyp * 6.5f)
                close()
            }
            drawPath(sibatPath, Color.White.copy(alpha = a))
            drawPath(sibatPath, pikeCol.copy(alpha = 0.85f * a), style = Stroke(1.8f))
            // Fluttering crimson warrior tassel pixels & pixel sonic ring
            for (ts in 1..3) {
                val tx = f.x2 - ux * (11f + ts * 3f) + pxp * (ts * 2.3f)
                val ty = f.y2 - uy * (11f + ts * 3f) + pyp * (ts * 2.3f)
                drawRect(Color(0xFFD71920).copy(alpha = 0.92f * a), Offset(tx - 1.5f, ty - 1.5f), Size(3f, 3f))
            }
            drawPixelRing(f.x + ux * (len * 0.65f), f.y + uy * (len * 0.65f), 8f + t * 14f, pikeCol.copy(alpha = 0.65f * a), pxSize = 2.5f, stepDeg = 30)
        }
        10 -> drawPixelRing(f.x, f.y, f.size * (0.5f + t * 0.7f), EpicPurple.copy(alpha = 1f - t), pxSize = 3f, stepDeg = 20)
        11 -> {
            val c = if (f.colorHint != 0L) Color(f.colorHint) else GoldC
            val alpha = (1f - t).coerceIn(0f, 1f)
            val rad = f.size * (0.25f + t * 0.9f)
            drawPixelRing(f.x, f.y, rad, c.copy(alpha = alpha), pxSize = 3.5f, stepDeg = 12)
            drawPixelRing(f.x, f.y, rad * 0.7f, Color.White.copy(alpha = 0.80f * alpha), pxSize = 2.5f, stepDeg = 18)
        }
        12 -> {
            // Soft pixelated sprint dust puff drifting rearward from hero boots
            val alpha = ((1f - t) * 0.52f).coerceIn(0f, 1f)
            val drift = t * f.size * 1.4f
            val sz = (3.6f * (1f - t * 0.55f)).coerceAtLeast(1.5f)
            val dx = ((f.x + f.x2 * drift) / 2f).roundToInt() * 2f
            val dy = ((f.y + f.y2 * drift - t * 4f) / 2f).roundToInt() * 2f
            drawRect(Color(0xFFD8D6D0).copy(alpha = alpha), Offset(dx - sz * 0.5f, dy - sz * 0.5f), Size(sz, sz))
            val dx2 = ((f.x + f.x2 * drift * 0.55f + 2f) / 2f).roundToInt() * 2f
            drawRect(Color(0xFFA0A4A0).copy(alpha = alpha * 0.75f), Offset(dx2 - 1f, dy + 1f), Size(2.2f, 2.2f))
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
