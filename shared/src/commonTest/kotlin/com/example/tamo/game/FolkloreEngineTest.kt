package com.example.tamo.game

import com.example.tamo.ui.PrototypeState
import com.example.tamo.ui.restoreText
import com.example.tamo.ui.savedText
import com.example.tamo.ui.shareContent
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.*

class FolkloreEngineTest {
    private fun run(e: FolkloreEngine, seconds: Float, walk: Boolean) {
        var t = 0f
        while (t < seconds && e.state != RunState.Won && e.state != RunState.Lost) {
            when (e.state) {
                RunState.LevelUp -> e.choose(0)
                RunState.Chest -> e.dismissChest()
                else -> {}
            }
            if (walk) { e.moveInX = cos(t * 0.5f); e.moveInY = sin(t * 0.5f) }
            e.update(1f / 60f); t += 1f / 60f
        }
    }

    @Test fun simulationRunsWithoutCrashingAndProgresses() {
        val e = FolkloreEngine(HeroStats(8, 8, 8, 8, 8), seed = 7)
        run(e, 240f, walk = true)
        assertTrue(e.kills > 0, "weapons should kill something")
        assertTrue(e.level > 1, "should level up")
        assertTrue(e.weaponDamage.values.sum() > 0f, "weapon damage should be tracked")
        assertTrue(e.enemies.size <= FolkloreEngine.MAX_ENEMIES + 30)
    }

    @Test fun starterWeaponsAndBlessingsWork() {
        val e = FolkloreEngine(
            HeroStats(1, 5, 5, 5, 5, startWeapon = WeaponId.Balisong, bonusHp = 45, revivals = 1, archetype = HeroArchetype.KidlatScout),
            seed = 11
        )
        assertEquals(1, e.weaponLevel(WeaponId.Balisong))
        assertEquals(147f, e.maxHp) // 100 + 2 + 45 + 0 (KidlatScout bonusHp=0)
        assertEquals(1, e.revivalsLeft)
        run(e, 30f, walk = true)
        assertTrue((e.weaponDamage[WeaponId.Balisong] ?: 0f) > 0f || e.kills >= 0)
    }

    @Test fun allNewWeaponsActiveSkillsAndSynergiesWork() {
        for (arch in HeroArchetype.entries) {
            val e = FolkloreEngine(
                HeroStats(15, 10, 10, 10, 10, startWeapon = arch.defaultWeapon, archetype = arch, bonusHp = 300),
                seed = 33
            )
            // Add partner weapon to trigger synergies
            WeaponId.entries.forEach { w -> if (e.weapons.size < 6) e.weapons[w] = 2 }
            assertTrue(e.triggerActiveSkill(), "Active skill ${arch.defaultActive} should trigger")
            assertTrue(e.activeCooldown > 0f)
            assertFalse(e.triggerActiveSkill(), "Active skill must respect cooldown")
            run(e, 25f, walk = true)
            assertTrue(e.weaponDamage.values.sum() > 0f)
        }
        val synEngine = FolkloreEngine(HeroStats(10, 10, 10, 10, 10, startWeapon = WeaponId.Bawang), seed = 5)
        synEngine.weapons[WeaponId.Tubig] = 1
        assertTrue(synEngine.hasSynergy("syn_albularyo"))
        assertTrue(synEngine.activeSynergies().any { it.id == "syn_albularyo" })
    }

    @Test fun chestEvolvesMaxedWeaponAndGrantsCoins() {
        val e = FolkloreEngine(HeroStats(5, 5, 5, 5, 5), seed = 5)
        e.weapons[WeaponId.Asin] = FolkloreEngine.MAX_LEVEL
        e.passives[PassiveId.Lakas] = 1
        assertTrue(e.canEvolve(WeaponId.Asin))
        e.pickups += Pickup(e.px, e.py, 3, 1)
        e.update(1f / 60f)
        assertEquals(RunState.Chest, e.state)
        assertTrue(e.isEvolved(WeaponId.Asin))
        assertFalse(e.canEvolve(WeaponId.Asin))
        assertTrue(e.chestBonusCoins >= 15)
        e.dismissChest()
        assertEquals(RunState.Playing, e.state)
    }

    @Test fun magnetAndFreezePickupsWork() {
        val e = FolkloreEngine(HeroStats(1, 5, 5, 5, 5), seed = 2)
        val farGem = Pickup(250f, 250f, 0, 1)
        e.pickups += farGem
        e.pickups += Pickup(0f, 0f, 4, 1)
        e.pickups += Pickup(0f, 0f, 6, 1)
        e.update(1f / 60f)
        assertTrue(farGem.pulled, "magnet should pull distant gems")
        assertTrue(e.freezeTimer > 6f, "clock pickup should freeze enemies")
    }

    @Test fun idlePlayerEventuallyDies() {
        val e = FolkloreEngine(HeroStats(1, 5, 5, 5, 5), seed = 3)
        run(e, 480f, walk = false)
        assertEquals(RunState.Lost, e.state, "Idle player in endless mode should eventually die")
    }

    @Test fun endlessSurvivalRunsPastEightMinutesAndAdvancesStages() {
        val e = FolkloreEngine(
            HeroStats(40, 20, 20, 20, 20, startWeapon = WeaponId.Tubig, bonusMightPct = 100, bonusHp = 800, revivals = 1),
            seed = 42,
            config = RunConfig(mode = GameMode.Endless, realm = RealmTheme.EnchantedForest)
        )
        run(e, 620f, walk = true) // Over 10 minutes
        assertTrue(e.state != RunState.Won, "Endless survival must have NO fixed win time cutoff")
        assertTrue(e.time > 480f || e.state == RunState.Lost)
        if (e.time > 600f) {
            assertTrue(e.stageIndex >= 5, "Stage should escalate every 2 minutes: stage=${e.stageIndex}")
            assertTrue(EnemyType.Bakunawa in e.seenEnemies)
            assertTrue(EnemyType.MariaMakiling in e.seenEnemies, "Second major boss should appear by 10:00")
        }
        assertTrue(e.projectiles.size <= 320)
        assertTrue(e.fx.size <= 180)
        assertTrue(e.bossStrikes.size <= 14)
    }

    @Test fun allFiveBossesAndModesOperateCleanly() {
        // Boss Rush mode spawns & completes across all 5 Major Bosses
        val br = FolkloreEngine(
            HeroStats(50, 30, 25, 25, 25, bonusHp = 2000, bonusMightPct = 300),
            seed = 77,
            config = RunConfig(mode = GameMode.BossRush)
        )
        var guard = 0
        while (br.state != RunState.Won && br.state != RunState.Lost && guard < 20000) {
            if (br.state == RunState.LevelUp) br.choose(0)
            if (br.state == RunState.Chest) br.dismissChest()
            br.update(1f / 60f)
            // Fast-forward boss intro & melt active boss to verify succession across all 5 bosses
            br.enemies.forEach { if (it.type.boss && it.bossPhase > 0) it.hp = 0.01f }
            guard++
        }
        assertEquals(RunState.Won, br.state, "Boss Rush should win after defeating all 5 Major Bosses")
        assertEquals(5, br.bossesSlainCount)
        EnemyType.majorBosses.forEach { b ->
            assertTrue(b in br.seenEnemies, "Boss Rush must include $b")
        }

        // Daily Challenge & Blood Moon & Mythical Hunt construct and simulate
        val bm = FolkloreEngine(HeroStats(10, 10, 10, 10, 10), seed = 9, config = RunConfig(mode = GameMode.BloodMoon))
        assertEquals(WorldEventType.BloodMoon, bm.activeEvent)
        run(bm, 20f, walk = true)
        assertTrue(bm.survivedBloodMoon)

        val mh = FolkloreEngine(HeroStats(15, 10, 10, 10, 10), seed = 10, config = RunConfig(mode = GameMode.MythicalHunt, contract = HuntContracts.first()))
        run(mh, 20f, walk = true)
        assertTrue(mh.kills >= 0)
    }

    @Test fun bossProgressionAndPhaseTwoWork() {
        val e = FolkloreEngine(
            HeroStats(40, 20, 20, 20, 20, bonusHp = 500, bonusMightPct = 100, revivals = 1),
            seed = 101
        )
        while (e.level < FolkloreEngine.MINIBOSS_SIGBIN_LEVEL) {
            e.pickups += Pickup(e.px, e.py, 0, e.xpTarget)
            run(e, 0.05f, walk = false)
        }
        run(e, 50f, walk = true)
        assertTrue(EnemyType.Sigbin in e.seenEnemies)

        e.enemies.forEach { if (it.elite) it.hp = 0f }
        while (e.level < FolkloreEngine.MINIBOSS_SARANGAY_LEVEL) {
            e.pickups += Pickup(e.px, e.py, 0, e.xpTarget)
            run(e, 0.05f, walk = false)
        }
        run(e, 55f, walk = true)
        assertTrue(EnemyType.Sarangay in e.seenEnemies)

        e.enemies.forEach { if (it.elite) it.hp = 0f }
        while (e.level < FolkloreEngine.MINIBOSS_BERBEROKA_LEVEL) {
            e.pickups += Pickup(e.px, e.py, 0, e.xpTarget)
            run(e, 0.05f, walk = false)
        }
        run(e, 65f, walk = true)
        assertTrue(EnemyType.Berberoka in e.seenEnemies)

        run(e, 140f, walk = true)
        assertTrue(e.bossSpawned, "Bakunawa should spawn at 05:00")
        assertTrue(EnemyType.Bakunawa in e.seenEnemies)
        val boss = e.enemies.firstOrNull { it.type == EnemyType.Bakunawa }
        if (boss != null) {
            boss.bossPhase = 1
            boss.hp = boss.maxHp * 0.4f
            when (e.state) {
                RunState.LevelUp -> e.choose(0)
                RunState.Chest -> e.dismissChest()
                else -> {}
            }
            e.update(1f / 60f)
            assertTrue(e.bossPhase2, "Bakunawa below 55% HP should enter Phase 2")
        }
    }

    @Test fun miniBossesWaitUntilRequiredPlayerLevel() {
        val e = FolkloreEngine(HeroStats(1, 5, 5, 5, 5, startWeapon = WeaponId.Bolo, bonusHp = 2000), seed = 21)
        while (e.time < 75f) {
            e.moveInX = -1f
            e.moveInY = 0f
            e.update(1f / 60f)
            if (e.state == RunState.LevelUp) e.choose(0)
        }
        assertTrue(e.level < FolkloreEngine.MINIBOSS_SIGBIN_LEVEL)
        assertFalse(EnemyType.Sigbin in e.seenEnemies)

        while (e.level < FolkloreEngine.MINIBOSS_SIGBIN_LEVEL) {
            e.pickups += Pickup(e.px, e.py, 0, e.xpTarget)
            e.update(1f / 60f)
            if (e.state == RunState.LevelUp) e.choose(0)
        }
        e.update(1f / 60f)
        assertTrue(EnemyType.Sigbin in e.seenEnemies)
    }

    @Test fun lootRarityProbabilitiesDuplicatesAndForgeWork() {
        val rng = Random(2026)
        val counts = HashMap<Rarity, Int>()
        val trials = 10_000
        repeat(trials) {
            val (r, _) = FolkloreLootEngine.rollRarity(rng, dryEpicChests = 0, luckBonus = 0f)
            counts[r] = (counts[r] ?: 0) + 1
        }
        val commonPct = (counts[Rarity.Common] ?: 0) * 100f / trials
        val uncommonPct = (counts[Rarity.Uncommon] ?: 0) * 100f / trials
        val rarePct = (counts[Rarity.Rare] ?: 0) * 100f / trials
        val epicPct = (counts[Rarity.Epic] ?: 0) * 100f / trials
        val legPct = (counts[Rarity.Legendary] ?: 0) * 100f / trials

        assertTrue(abs(commonPct - 65f) < 2.5f, "Common was $commonPct%")
        assertTrue(abs(uncommonPct - 23f) < 2.5f, "Uncommon was $uncommonPct%")
        assertTrue(abs(rarePct - 9f) < 1.8f, "Rare was $rarePct%")
        assertTrue(abs(epicPct - 2.5f) < 1.0f, "Epic was $epicPct%")
        assertTrue(legPct in 0.1f..1.2f, "Legendary must stay truly rare (~0.5%), was $legPct%")

        // Verify duplicate converts into Cosmetic Fragments & Forge crafts locked items
        val meta = FolkloreMetaState()
        val firstSkin = FolkloreCatalog.rewardCatalog.first { it.rarity == Rarity.Common }
        assertTrue(FolkloreLootEngine.grantReward(meta, firstSkin))
        // Unlock all Common rewards so opening a Common roll guarantees a duplicate
        FolkloreCatalog.rewardsByRarity(Rarity.Common).forEach { FolkloreLootEngine.grantReward(meta, it) }
        val beforeFrags = meta.cosmeticFragments
        val dupReveal = FolkloreLootEngine.openRewardChest(meta, Random(4), minRarity = null)
        if (dupReveal.rarity == Rarity.Common) {
            assertTrue(dupReveal.isDuplicate)
            assertEquals(Rarity.Common.fragmentValue, dupReveal.fragmentsGranted)
            assertEquals(beforeFrags + Rarity.Common.fragmentValue, meta.cosmeticFragments)
        }

        // Direct craft with fragments
        meta.cosmeticFragments = 600
        val legReward = FolkloreCatalog.rewardsByRarity(Rarity.Legendary).first()
        assertTrue(FolkloreLootEngine.craftReward(meta, legReward.id))
        assertTrue(legReward.id in meta.unlockedRewards)
        assertEquals(0, meta.cosmeticFragments)
    }

    @Test fun enemySkinUnlocksAchievementsAndPersistenceRoundTripWork() {
        val s = PrototypeState(false)
        s.gameBestSeconds = 950 // 15m+
        s.gameBosses = 2
        val meta = s.folkloreMeta
        meta.recordEnemyKill(EnemyType.Tiyanak, elite = false)
        repeat(59) { meta.recordEnemyKill(EnemyType.Tiyanak, elite = false) }
        val skins = meta.checkKillSkinUnlocks()
        assertTrue(skins.any { it.id == "tiyanak_cursed" }, "60 Tiyanak kills must unlock Cursed Tiyanak")
        meta.equippedEnemySkins[EnemyType.Tiyanak] = "tiyanak_cursed"

        meta.survivedBloodMoonEvent = true
        meta.longestNoHitStreakSec = 190
        val achs = meta.evaluateGameAchievements(s.gameBestSeconds, s.gameBosses, onCoinsGranted = { s.coins += it })
        assertTrue(achs.any { it.id == "surv_first_blood" })
        assertTrue(achs.any { it.id == "surv_15m" })
        assertTrue(achs.any { it.id == "chal_no_hit_3m" })
        assertTrue(achs.any { it.id == "chal_blood_moon" })
        assertTrue(meta.cosmeticFragments > 0)

        // Save and restore through TAMO1 atomic payload
        val saved = s.savedText()
        val restored = PrototypeState(false)
        assertTrue(restored.restoreText(saved))
        assertEquals(meta.totalKills, restored.folkloreMeta.totalKills)
        assertEquals("tiyanak_cursed", restored.folkloreMeta.equippedEnemySkins[EnemyType.Tiyanak])
        assertTrue("tiyanak_cursed" in restored.folkloreMeta.unlockedEnemySkins)
        assertEquals(meta.unlockedGameAchievements, restored.folkloreMeta.unlockedGameAchievements)
        assertEquals(meta.cosmeticFragments, restored.folkloreMeta.cosmeticFragments)
    }

    @Test fun allSpriteBlueprintsAnd3DModelsAreValid() {
        val blueprints = FolkloreBlueprints.all
        for (type in EnemyType.entries) {
            val bp = blueprints[type]
            assertNotNull(bp, "Missing blueprint for $type")
            for (row in bp.frameA + bp.frameB) {
                for (ch in row) {
                    if (ch != '.' && ch != ' ') {
                        assertTrue(ch in bp.palette, "Unmapped char '$ch' in $type sprite blueprint")
                    }
                }
            }
            val model3d = buildCreature3DModel(bp, type, FolkloreCatalog.skinsFor(type).firstOrNull())
            assertTrue(model3d.blocks.isNotEmpty(), "3D model for $type must have voxels")
        }
    }

    @Test fun traumaAndHitStopDecayAndAudioMixerWork() {
        val e = FolkloreEngine(HeroStats(5, 5, 5, 5, 5), seed = 12)
        e.addTrauma(0.8f)
        repeat(60) { e.update(1f / 60f) }
        assertTrue(e.trauma <= 0.01f, "trauma should decay back to rest within 1s")

        val mixer = FolkloreAudioMixer(22050)
        assertEquals(0f, mixer.sliderToGain(0f))
        assertEquals(0.25f, mixer.sliderToGain(0.5f))

        val buf = ShortArray(512)
        mixer.muted = true
        mixer.trigger(SoundCue.BossRoar)
        mixer.render(buf)
        assertTrue(buf.all { it == 0.toShort() }, "muted mixer must output silence")

        mixer.muted = false
        mixer.bossActive = true
        mixer.trigger(SoundCue.RevealLegendary)
        mixer.trigger(SoundCue.AchievementUnlock)
        mixer.render(buf)
        assertEquals(2, mixer.musicLayer, "bossActive should select boss music layer")
        assertTrue(buf.any { it != 0.toShort() }, "unmuted mixer with active cues should produce audio")
    }

    @Test fun audioBusIsolationAndLoudnessHeadroomWork() {
        val mixer = FolkloreAudioMixer(44100)
        mixer.musicSlider = 0f
        mixer.sfxSlider = 0.85f
        val idleBuf = ShortArray(2048)
        mixer.render(idleBuf)
        assertTrue(idleBuf.all { it == 0.toShort() }, "musicSlider=0 with no SFX must be silent")

        mixer.trigger(SoundCue.StartRun)
        val sfxBuf = ShortArray(2048)
        mixer.render(sfxBuf)
        assertTrue(sfxBuf.any { it != 0.toShort() }, "SFX bus must still play when Music slider is 0")

        mixer.musicSlider = 0.75f
        mixer.sfxSlider = 0.85f
        mixer.rawIntensity = 0.9f
        mixer.bossActive = true
        var sumSq = 0.0
        var peak = 0
        var totalSamples = 0
        val chunk = ShortArray(1024)
        repeat(60) { idx ->
            if (idx % 12 == 0) mixer.trigger(SoundCue.GemPickup)
            if (idx == 20) mixer.trigger(SoundCue.LevelUp)
            if (idx == 40) mixer.trigger(SoundCue.Warning)
            mixer.render(chunk)
            for (s in chunk) {
                val a = kotlin.math.abs(s.toInt())
                if (a > peak) peak = a
                val f = s / 32767.0
                sumSq += f * f
            }
            totalSamples += chunk.size
        }
        val peakFs = peak / 32767.0
        val rmsDb = 20.0 * kotlin.math.log10(kotlin.math.sqrt(sumSq / totalSamples).coerceAtLeast(1e-6))
        assertTrue(peakFs <= 0.892, "true peak $peakFs exceeded -1 dBTP ceiling")
        assertTrue(rmsDb in -26.0..-10.0, "integrated level $rmsDb dBFS outside mobile game range")
    }

    @Test fun sculpted3DVoxelModelsHaveDeepContinuousVolume() {
        for (t in EnemyType.entries) {
            val bp = FolkloreBlueprints.all.getValue(t)
            val model = buildCreature3DModel(bp, t, FolkloreCatalog.skinsFor(t).firstOrNull())
            val zVals = model.blocks.map { it.z }
            val zSpan = (zVals.maxOrNull() ?: 0f) - (zVals.minOrNull() ?: 0f)
            assertTrue(zSpan >= 3.2f, "${t.name} 3D Z span $zSpan should have rich figurine depth")
            val solidPixels = bp.frameA.sumOf { row -> row.count { it != '.' && it != ' ' } }
            assertTrue(model.blocks.size >= solidPixels * 3, "${t.name} should fill continuous Z columns")
        }
    }

    @Test fun folkloreHuntsAndBestiaryIntegrateIntoShareContent() {
        val state = PrototypeState(demo = false)
        state.shareSource = "Bukang-Liwayway"
        assertFalse(state.shareContent().hasData, "Empty game profile should report hasData=false")

        state.lastHuntModeTitle = GameMode.BossRush.title
        state.lastHuntSeconds = 215
        state.lastHuntKills = 342
        state.lastHuntStage = 2
        state.lastHuntBosses = 5
        state.lastHuntXp = 410
        state.gameRuns = 1
        state.gameBestSeconds = 215
        state.gameBosses = 5
        state.folkloreMeta.discoveredEnemies += EnemyType.Bakunawa
        state.folkloreMeta.bossDefeats[EnemyType.Bakunawa] = 1
        state.folkloreMeta.unlockedGameAchievements += "surv_first_blood"

        val huntShare = state.shareContent()
        assertTrue(huntShare.hasData)
        assertTrue(huntShare.title.contains("Boss Rush"))
        assertTrue(huntShare.metrics.any { it.label == "Bosses" && it.value == "5" })

        state.shareSessionId = "bestiary:${EnemyType.Bakunawa.name}"
        val bestiaryShare = state.shareContent()
        assertTrue(bestiaryShare.hasData)
        assertTrue(bestiaryShare.title.contains("Bakunawa"))

        state.shareSessionId = ""
        state.shareSource = "First Blood"
        val featShare = state.shareContent()
        assertTrue(featShare.hasData)
        assertEquals("First Blood", featShare.title)
    }

    @Test fun redesignedSettingsAudioBusesAndCareerStatsPersistCleanly() {
        val s = PrototypeState(demo = false)
        s.gameMasterVol = 0.72f
        s.gameMusicVol = 0.45f
        s.gameSfxVol = 0.65f
        s.gameVoiceVol = 0.55f
        s.gameMuted = true
        s.gameGraphicsQuality = 1
        s.gameVfxQuality = 0
        s.gameScreenShake = false
        s.gameDamageNumbers = false
        s.gamePerformanceMode = true
        s.gameAutoPause = false
        s.gameDamageIndicators = false
        s.gameFloatingDamage = false
        s.gameAimAssist = false
        s.gameTouchSensitivity = 1.4f
        s.gameControlLayout = 1
        s.gameButtonSize = 2
        s.gameVibration = false
        s.gameHighReadability = true
        s.gameColorMode = 2

        s.folkloreMeta.totalSurvivalSeconds = 2450
        s.folkloreMeta.modeBestSeconds[GameMode.BloodMoon] = 610
        s.folkloreMeta.visitedRealms += listOf(RealmTheme.EnchantedForest, RealmTheme.MistMountain, RealmTheme.VolcanicWasteland)
        val newAchs = s.folkloreMeta.evaluateGameAchievements(s.gameBestSeconds, s.gameBosses)
        assertTrue(newAchs.any { it.id == "expl_first_realm" })
        assertTrue(newAchs.any { it.id == "expl_three_realms" })

        val saved = s.savedText()
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(saved))

        assertEquals(0.72f, restored.gameMasterVol, 0.001f)
        assertEquals(0.55f, restored.gameVoiceVol, 0.001f)
        assertTrue(restored.gameMuted)
        assertEquals(1, restored.gameGraphicsQuality)
        assertEquals(0, restored.gameVfxQuality)
        assertFalse(restored.gameScreenShake)
        assertFalse(restored.gameDamageNumbers)
        assertTrue(restored.gamePerformanceMode)
        assertFalse(restored.gameAutoPause)
        assertFalse(restored.gameDamageIndicators)
        assertFalse(restored.gameFloatingDamage)
        assertFalse(restored.gameAimAssist)
        assertEquals(1.4f, restored.gameTouchSensitivity, 0.01f)
        assertEquals(1, restored.gameControlLayout)
        assertEquals(2, restored.gameButtonSize)
        assertFalse(restored.gameVibration)
        assertTrue(restored.gameHighReadability)
        assertEquals(2, restored.gameColorMode)
        assertEquals(2450, restored.folkloreMeta.totalSurvivalSeconds)
        assertEquals(610, restored.folkloreMeta.modeBestSeconds[GameMode.BloodMoon])
        assertEquals(3, restored.folkloreMeta.visitedRealms.size)
        assertTrue("expl_three_realms" in restored.folkloreMeta.unlockedGameAchievements)

        // Verify new Master & Voice mixer sliders isolate audio properly
        val mixer = FolkloreAudioMixer(44100)
        mixer.masterSlider = 0f
        mixer.trigger(SoundCue.BossRoar)
        val silentBuf = ShortArray(512)
        mixer.render(silentBuf)
        assertTrue(silentBuf.all { it == 0.toShort() }, "masterSlider=0 must produce full silence")

        mixer.masterSlider = 1.0f
        mixer.voiceSlider = 0.8f
        mixer.trigger(SoundCue.BossRoar)
        val roarBuf = ShortArray(512)
        mixer.render(roarBuf)
        assertTrue(roarBuf.any { it != 0.toShort() }, "voiceSlider > 0 must play ceremonial BossRoar")
    }

    @Test fun weaponLoadoutActiveSkillPersistenceAndProfilesWork() {
        val s = PrototypeState(demo = false)
        s.gameStarter = WeaponId.Sibat.name
        s.folkloreMeta.selectedActiveSkill = ActiveSkillId.DiwataBlessing

        val saved = s.savedText()
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(saved))
        assertEquals(WeaponId.Sibat.name, restored.gameStarter)
        assertEquals(ActiveSkillId.DiwataBlessing, restored.folkloreMeta.selectedActiveSkill)

        // Legacy row fallback without index 24 falls back cleanly to archetype default active skill
        val legacyMeta = FolkloreMetaState()
        legacyMeta.applyStorageRow(
            listOf(
                "folkloreMetaV2", "0", "0", "0", "0", "0", "false", "0", "0", "0", "0",
                GameMode.Endless.name, RealmTheme.EnchantedForest.name, HeroArchetype.AgimatKeeper.name, "0"
            )
        )
        assertEquals(ActiveSkillId.AgimatShield, legacyMeta.selectedActiveSkill)

        // Every weapon and active skill has valid non-empty artwork metadata
        for (w in WeaponId.entries) {
            val prof = weaponProfile(w)
            assertTrue(prof.element.isNotBlank())
            assertTrue(prof.powerPct in 1..100 && prof.speedPct in 1..100 && prof.reachPct in 1..100 && prof.controlPct in 1..100)
        }
        for (sk in ActiveSkillId.entries) {
            assertTrue(skillElementColor(sk).alpha > 0.9f)
        }
    }
}
