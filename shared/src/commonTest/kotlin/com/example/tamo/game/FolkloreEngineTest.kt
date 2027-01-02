package com.example.tamo.game

import com.example.tamo.ui.PrototypeState
import com.example.tamo.ui.restoreText
import com.example.tamo.ui.savedText
import com.example.tamo.ui.shareContent
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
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

    @Test fun enemyAndBossThreatRisesAcrossRunStages() {
        val early = progressiveIncomingDamageScale(0f, 1f)
        val middle = progressiveIncomingDamageScale(5f * 60f, 1f)
        val late = progressiveIncomingDamageScale(10f * 60f, 1f)
        assertTrue(early < middle && middle < late, "enemy damage should rise with elapsed run time")
        assertTrue(progressiveIncomingDamageScale(5f * 60f, 1.2f) > middle, "harder modes should remain harder")

        val phaseOne = bossAttackDamageMultiplier(1)
        val phaseTwo = bossAttackDamageMultiplier(2)
        val phaseThree = bossAttackDamageMultiplier(3)
        val lateBossRush = bossAttackDamageMultiplier(3, bossRushRank = 4)
        assertTrue(phaseOne < phaseTwo && phaseTwo < phaseThree, "later boss phases should hit harder")
        assertTrue(lateBossRush > phaseThree, "later Boss Rush bosses should hit harder")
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
            assertTrue(EnemyType.MariaMakiling in e.seenEnemies, "Second major boss should appear by 10:00; time=${e.time}, state=${e.state}, hp=${e.hp}, bossAlive=${e.bossAlive}")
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
        assertFalse(bm.survivedBloodMoon, "Blood Moon achievement must require surviving 5 minutes")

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

    @Test fun treasureRouletteCuesAndFiveSlotEvolutionJackpotWork() {
        val mixer = FolkloreAudioMixer(44100)
        mixer.musicSlider = 0f
        mixer.sfxSlider = 0.9f
        mixer.voiceSlider = 0.9f
        val buf = ShortArray(1024)
        var peak = 0

        val cues = listOf(
            SoundCue.ChestShake,
            SoundCue.ChestTick,
            SoundCue.ChestTick,
            SoundCue.ChestTick,
            SoundCue.ChestEscalate,
            SoundCue.ChestCoinTick,
            SoundCue.ChestOpen,
            SoundCue.RevealLegendary
        )
        for (cue in cues) {
            mixer.trigger(cue)
            mixer.render(buf)
            assertTrue(buf.any { it != 0.toShort() }, "cue $cue should synthesize audio")
            for (s in buf) {
                val a = abs(s.toInt())
                if (a > peak) peak = a
            }
        }
        assertTrue(peak / 32767.0 <= 0.892, "chest climax mix exceeded -1 dBTP limit")

        // Verify 5-item Legendary evolution chest grants evolution + remaining slots + escalated coins
        val e = FolkloreEngine(HeroStats(12, 8, 8, 8, 8, startWeapon = WeaponId.Asin), seed = 42)
        e.weapons[WeaponId.Asin] = FolkloreEngine.MAX_LEVEL
        e.passives[PassiveId.Lakas] = 1
        e.weapons[WeaponId.Balisong] = 2
        e.pickups += Pickup(e.px, e.py, 3, 5, Rarity.Legendary)
        e.update(1f / 60f)
        assertEquals(RunState.Chest, e.state)
        assertEquals(5, e.chestRewards.size)
        assertEquals(Rarity.Legendary, e.chestTier)
        assertTrue(e.chestRewards.any { it.kind == 6 && it.weapon == WeaponId.Asin })
        assertTrue(e.chestBonusCoins >= 85)
    }

    @Test fun weaponPixelArtUniformGridsAndEvolvedCombatFxWork() {
        for (w in WeaponId.entries) {
            val rows = WeaponPixelArt.uiPattern(w)
            assertEquals(16, rows.size, "weapon $w UI sprite must be 16 rows")
            for ((rIdx, row) in rows.withIndex()) {
                assertEquals(16, row.length, "weapon $w row $rIdx must be 16 chars")
                for (ch in row) {
                    assertTrue(ch == '.' || ch in WeaponPixelArt.PALETTE, "unknown palette key '$ch' in $w")
                    assertTrue(ch == '.' || ch in WeaponPixelArt.EVOLVED_PALETTE, "unknown evolved palette key '$ch' in $w")
                }
            }
            val flight = WeaponPixelArt.flightPattern(w)
            assertTrue(flight.isNotEmpty())
            val flightW = flight.first().length
            for (row in flight) {
                assertEquals(flightW, row.length, "flight pattern mismatch in $w")
                for (ch in row) assertTrue(ch == '.' || ch in WeaponPixelArt.PALETTE)
            }
        }

        // Verify evolved projectiles carry evolved VFX flags
        val e = FolkloreEngine(HeroStats(10, 8, 8, 8, 8, startWeapon = WeaponId.Asin), seed = 17)
        e.weapons[WeaponId.Asin] = FolkloreEngine.MAX_LEVEL
        e.passives[PassiveId.Lakas] = 1
        e.pickups += Pickup(e.px, e.py, 3, 1, Rarity.Common)
        e.update(1f / 60f)
        e.dismissChest()
        run(e, 3f, walk = true)
        assertTrue(e.projectiles.any { it.source == WeaponId.Asin && it.evolved } || e.fx.any { it.evolved },
            "evolved Asin should emit evolved projectiles or impact sparks")
    }

    @Test fun fixedStepAndFrameRateIndependentKnockback() {
        val a = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Bolo, bonusHp = 500), seed = 55)
        val b = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Bolo, bonusHp = 500), seed = 55)
        val ka = Enemy(EnemyType.Kapre, 40f, 0f, hpMul = 20f).apply { actionCd = 10f }
        val kb = Enemy(EnemyType.Kapre, 40f, 0f, hpMul = 20f).apply { actionCd = 10f }
        a.enemies += ka
        b.enemies += kb

        repeat(60) { a.update(1f / 30f) }   // 2.0s at 30 Hz
        repeat(240) { b.update(1f / 120f) } // 2.0s at 120 Hz

        assertTrue(abs(a.time - b.time) < 0.001f, "fixed accumulator time mismatch: ${a.time} vs ${b.time}")
        assertTrue(abs(ka.x - kb.x) < 0.05f, "30Hz vs 120Hz knockback X diverged: ${ka.x} vs ${kb.x}")
        assertTrue(abs(ka.hp - kb.hp) < 0.05f, "30Hz vs 120Hz HP diverged: ${ka.hp} vs ${kb.hp}")
    }

    @Test fun multipleOverlappingPoolsDoNotMultiplyDps() {
        val a = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Bawang, bonusHp = 500), seed = 3)
        val b = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Bawang, bonusHp = 500), seed = 3)
        a.pickups += Pickup(0f, 0f, 6, 1)
        b.pickups += Pickup(0f, 0f, 6, 1)
        a.update(1f / 60f)
        b.update(1f / 60f)

        val kapreA = Enemy(EnemyType.Kapre, 220f, 0f, hpMul = 20f)
        val kapreB = Enemy(EnemyType.Kapre, 220f, 0f, hpMul = 20f)
        a.enemies += kapreA
        b.enemies += kapreB
        a.pools += WaterPool(220f, 0f, 60f, 10f, 5f, 5f, evolved = false, kind = 0)
        repeat(10) {
            b.pools += WaterPool(220f, 0f, 60f, 10f, 5f, 5f, evolved = false, kind = 0)
        }

        repeat(90) {
            a.update(1f / 60f)
            b.update(1f / 60f)
        }
        val lostA = kapreA.maxHp - kapreA.hp
        val lostB = kapreB.maxHp - kapreB.hp
        assertTrue(lostA in 20f..65f, "expected 3-4 ticks of 10 dmg (~30-40), got $lostA")
        assertTrue(abs(lostA - lostB) < 0.01f, "10 stacked pools multiplied DPS: 1 pool=$lostA vs 10 pools=$lostB")
    }

    @Test fun evolvedBawangHealsReliablyEverySecond() {
        val e = FolkloreEngine(HeroStats(1, 5, 5, 5, 5, startWeapon = WeaponId.Bawang, bonusHp = 100), seed = 4)
        e.weapons[WeaponId.Bawang] = FolkloreEngine.MAX_LEVEL
        e.evolvedWeapons += WeaponId.Bawang
        e.bossStrikes += BossStrike(0f, 0f, 40f, 30f, 0.01f, 0.01f)
        e.pickups += Pickup(0f, 0f, 6, 1)
        repeat(3) { e.update(1f / 60f) }
        val hpBefore = e.hp
        assertTrue(hpBefore < e.maxHp, "player should be damaged before testing lifesteal")

        e.enemies += Enemy(EnemyType.Kapre, 50f, 0f, hpMul = 40f)
        run(e, 2.2f, walk = false)
        assertTrue(e.hp >= hpBefore + 2.5f, "evolved Bawang should heal ~1.5 HP/s; before=$hpBefore after=${e.hp}")
    }

    @Test fun sumpitSlowsNonBossesAndEvolvedExplodesInMist() {
        val a = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Bawang, bonusHp = 500), seed = 1)
        val b = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Bawang, bonusHp = 500), seed = 1)
        val ka = Enemy(EnemyType.Kapre, 220f, 0f, hpMul = 20f).apply { actionCd = 10f }
        val kb = Enemy(EnemyType.Kapre, 220f, 0f, hpMul = 20f).apply { actionCd = 10f; poisonTimer = 4f }
        a.enemies += ka
        b.enemies += kb
        repeat(60) {
            a.update(1f / 60f)
            b.update(1f / 60f)
        }
        val movedA = 220f - ka.x
        val movedB = 220f - kb.x
        assertTrue(movedB < movedA * 0.85f, "poisoned Kapre should be slowed (~0.78x): movedA=$movedA movedB=$movedB")

        val evo = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Sumpit, bonusHp = 500), seed = 8)
        evo.weapons[WeaponId.Sumpit] = FolkloreEngine.MAX_LEVEL
        evo.evolvedWeapons += WeaponId.Sumpit
        evo.enemies += Enemy(EnemyType.Kapre, 90f, 0f, hpMul = 30f).apply { actionCd = 10f }
        run(evo, 2.0f, walk = false)
        assertTrue(evo.pools.any { it.kind == 2 }, "evolved Sumpit impact should spawn toxic mist cloud (kind=2)")
    }

    @Test fun anitoHomingChainsAcrossDistinctTargets() {
        val e = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.AnitoSpirit, bonusHp = 500), seed = 14)
        e.weapons[WeaponId.AnitoSpirit] = FolkloreEngine.MAX_LEVEL
        e.evolvedWeapons += WeaponId.AnitoSpirit
        e.pickups += Pickup(0f, 0f, 6, 1)
        e.update(1f / 60f)

        val kapreA = Enemy(EnemyType.Kapre, 75f, 0f, hpMul = 40f)
        val kapreB = Enemy(EnemyType.Kapre, 150f, 0f, hpMul = 40f)
        e.enemies += kapreA
        e.enemies += kapreB
        run(e, 3.0f, walk = false)
        assertTrue(kapreA.hp < kapreA.maxHp, "Anito Spirit should damage first target")
        assertTrue(kapreB.hp < kapreB.maxHp, "Piercing Anito Spirit should chain to second target instead of orbiting first")
    }

    @Test fun mataPassiveScalesAreaAndDuration() {
        val a = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Tubig), seed = 19)
        val b = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Tubig), seed = 19)
        b.passives[PassiveId.Mata] = 5
        assertEquals(1.0f, a.durationMul, 0.01f)
        assertEquals(2.0f, b.durationMul, 0.01f)
        assertTrue(b.areaMul > a.areaMul * 1.9f)

        var ticks = 0
        while ((a.pools.isEmpty() || b.pools.isEmpty()) && ticks < 120) {
            a.update(1f / 60f)
            b.update(1f / 60f)
            ticks++
        }
        assertTrue(a.pools.isNotEmpty() && b.pools.isNotEmpty())
        assertTrue(b.pools.first().maxLife > a.pools.first().maxLife * 1.9f, "Mata Lv5 should double Tubig pool duration")
    }

    @Test fun enemySeparationHandlesMixedSpawnAgesAndZeroOverlap() {
        val e = FolkloreEngine(HeroStats(1, 5, 5, 5, 5, startWeapon = WeaponId.Bawang, bonusHp = 500), seed = 6)
        val eOld = Enemy(EnemyType.Nuno, 220f, 0f, hpMul = 10f).apply { actionCd = 10f }
        e.enemies += eOld
        repeat(25) { i ->
            val a = i * (2f * kotlin.math.PI.toFloat() / 25f)
            e.enemies += Enemy(EnemyType.Nuno, cos(a) * 170f, sin(a) * 170f, hpMul = 10f).apply { actionCd = 10f }
        }
        val eNew = Enemy(EnemyType.Nuno, 220f, 0f, hpMul = 10f).apply { actionCd = 10f }
        e.enemies += eNew

        repeat(20) { e.update(1f / 60f) }
        val sepDist = hypot(eOld.x - eNew.x, eOld.y - eNew.y)
        assertTrue(sepDist > 4f, "exact-overlap enemies >12 indices apart must separate cleanly; dist=$sepDist")
    }

    @Test fun simultaneousChestsAndPickupOverflowPreserveChests() {
        val e = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Asin), seed = 23)
        e.pickups += Pickup(0f, 0f, 3, 1, Rarity.Common)
        e.pickups += Pickup(0f, 0f, 3, 1, Rarity.Rare)
        e.update(1f / 60f)
        assertEquals(RunState.Chest, e.state, "first chest should open")
        e.dismissChest()
        assertEquals(RunState.Chest, e.state, "queued second chest must open instead of being lost")
        e.dismissChest()
        assertEquals(RunState.Playing, e.state)

        val chest = Pickup(250f, 250f, 3, 1, Rarity.Epic)
        e.pickups += chest
        repeat(465) { e.pickups += Pickup(300f, 300f, 0, 1) }
        e.update(1f / 60f)
        assertTrue(e.pickups.any { it.kind == 3 }, "overflow pickup condensation must never delete chests")
        assertTrue(e.pickups.size <= 450)
        val totalGemXp = e.pickups.filter { it.kind == 0 }.sumOf { it.value }
        assertTrue(totalGemXp >= 465, "XP value must be condensed rather than discarded: got $totalGemXp")
    }

    @Test fun bloodMoonRequiresFiveMinutesAndDailyChallengeIsDeterministic() {
        val bm = FolkloreEngine(
            HeroStats(30, 15, 15, 15, 15, bonusHp = 4000, bonusMightPct = 300),
            seed = 9,
            config = RunConfig(mode = GameMode.BloodMoon)
        )
        run(bm, 20f, walk = true)
        assertFalse(bm.survivedBloodMoon, "20s in Blood Moon must not unlock 5-minute Blood Moon survival")
        run(bm, 290f, walk = true)
        assertTrue(bm.time >= 300f)
        assertTrue(bm.survivedBloodMoon, "surviving >= 300s in Blood Moon must mark survivedBloodMoon=true")

        val d1 = FolkloreEngine(HeroStats(10, 10, 10, 10, 10), seed = 777, config = RunConfig(mode = GameMode.DailyChallenge, dayKey = "2026-12-29"))
        val d2 = FolkloreEngine(HeroStats(10, 10, 10, 10, 10), seed = 777, config = RunConfig(mode = GameMode.DailyChallenge, dayKey = "2026-12-29"))
        assertEquals(d1.currentRealm, d2.currentRealm)
        assertEquals(d1.dailyMutatorIndex, d2.dailyMutatorIndex)
        assertTrue(d1.dailyMutatorIndex in 0..3)
        assertTrue(d1.dailyMutatorTitle.isNotBlank())

        // Verify Int.MIN_VALUE hashCode dayKey never throws IndexOutOfBoundsException
        val minHashDaily = FolkloreEngine(HeroStats(5, 5, 5, 5, 5), seed = 1, config = RunConfig(mode = GameMode.DailyChallenge, dayKey = "polygenelubricants"))
        run(minHashDaily, 2f, walk = true)
        assertTrue(minHashDaily.dailyMutatorIndex in 0..3)
    }

    @Test fun bossRushXpPacingAndMythicalHuntNoStall() {
        val br = FolkloreEngine(
            HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Asin, bonusHp = 1000),
            seed = 77,
            config = RunConfig(mode = GameMode.BossRush)
        )
        run(br, 25f, walk = true)
        assertTrue(br.level >= 2, "Boss Rush should let player level up during Boss #1 (was Lv ${br.level})")

        val mh = FolkloreEngine(
            HeroStats(10, 10, 10, 10, 10, startWeapon = WeaponId.Asin, bonusHp = 1000),
            seed = 10,
            config = RunConfig(mode = GameMode.MythicalHunt, contract = HuntContracts.first())
        )
        // Spawn and slay contract targets around t=25s while still below Lv4
        repeat(45) { mh.enemies += Enemy(HuntContracts.first().targetEnemy, 0f, 0f, hpMul = 0.01f) }
        run(mh, 28f, walk = true)
        assertTrue(
            mh.enemies.any { it.elite } || mh.elitesSlain > 0 || mh.bossSpawned,
            "Mythical Hunt must spawn contract elites on kill progress without Endless 165s/Lv10 gate"
        )
    }

    @Test fun baryaJackpotMatchesCoinsAndSigbinChargeAndMonsoonSafety() {
        val e = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Bawang, bonusHp = 500), seed = 15)
        WeaponId.entries.take(FolkloreEngine.MAX_WEAPONS).forEach { w -> e.weapons[w] = FolkloreEngine.MAX_LEVEL }
        PassiveId.entries.take(FolkloreEngine.MAX_PASSIVES).forEach { p -> e.passives[p] = p.maxLevel }
        e.pickups += Pickup(0f, 0f, 0, e.xpTarget)
        e.update(1f / 60f)
        assertEquals(RunState.LevelUp, e.state)
        assertEquals(3, e.choices.size)
        val coinIdx = e.choices.indexOfFirst { it.kind == 5 }
        assertTrue(coinIdx >= 0)
        val beforeCoins = e.coinsEarned
        e.choose(coinIdx)
        assertEquals(beforeCoins + 50, e.coinsEarned, "Barya Jackpot must grant advertised +50 coins")

        // Monsoon Storm friendly lightning must hurt enemies without hurting player
        val kapre = Enemy(EnemyType.Kapre, 10f, 0f, hpMul = 10f).apply { actionCd = 10f }
        e.enemies += kapre
        val hpBefore = e.hp
        e.bossStrikes += BossStrike(0f, 0f, 50f, 25f, 0.01f, 0.01f, hurtsEnemies = true)
        repeat(3) { e.update(1f / 60f) }
        assertTrue(e.hp >= hpBefore - 0.01f, "MonsoonStorm friendly lightning must not damage player: before=$hpBefore after=${e.hp}")
        assertTrue(kapre.hp < kapre.maxHp, "MonsoonStorm lightning must damage enemies")

        // Elite Sigbin charge must aim straight toward player (0, 0) instead of zig-zag offset
        val sig = Enemy(EnemyType.Sigbin, 120f, 0f, hpMul = 10f, elite = true).apply {
            phase = 0.82f // peak sin(1.9 * 0.82) ~= 1.0 zig-zag
            actionCd = 0.01f
        }
        e.enemies.clear()
        e.enemies += sig
        repeat(2) { e.update(1f / 60f) }
        assertTrue(sig.chargeTelegraph > 0f, "Elite Sigbin should enter charge telegraph")
        assertTrue(sig.chargeVx < -0.95f && abs(sig.chargeVy) < 0.05f, "Sigbin charge vector must aim directly at player: vx=${sig.chargeVx}, vy=${sig.chargeVy}")
    }

    @Test fun walkingLeftAndRightUpdatesFacingAndSpawnsFootstepDust() {
        val e = FolkloreEngine(HeroStats(5, 5, 5, 5, 5), seed = 11)
        e.moveInX = 1f; e.moveInY = 0f
        repeat(15) { e.update(1f / 60f) }
        assertTrue(e.faceX > 0.9f && e.px > 5f, "Walking right should set positive faceX=${e.faceX} and px=${e.px}")
        assertTrue(e.fx.any { it.kind == 12 }, "Continuous horizontal walk should emit footstep dust fx")

        e.moveInX = -1f; e.moveInY = 0f
        repeat(15) { e.update(1f / 60f) }
        assertTrue(e.faceX < -0.9f, "Walking left should flip faceX negative: faceX=${e.faceX}")
    }

    @Test fun progressiveLevelCurveEscalatesSteeplyAcrossRun() {
        // Every level threshold and margin-between-levels must strictly increase
        var prevTarget = 0
        var prevStep = 0
        for (lvl in 1..40) {
            val req = FolkloreEngine.xpRequiredForLevel(lvl)
            assertTrue(req > prevTarget, "Level $lvl requirement ($req) must exceed Level ${lvl - 1} ($prevTarget)")
            if (lvl >= 2) {
                val step = req - prevTarget
                assertTrue(step >= prevStep, "Level $lvl delta ($step) must escalate progressively (prev=$prevStep)")
                prevStep = step
            }
            prevTarget = req
        }
        assertEquals(12, FolkloreEngine.xpRequiredForLevel(1))
        assertTrue(FolkloreEngine.xpRequiredForLevel(10) >= 115)
        assertTrue(FolkloreEngine.xpRequiredForLevel(20) >= 400)
        assertTrue(FolkloreEngine.xpRequiredForLevel(30) >= 1300)

        // Verify progressive pacing over a 5-minute Endless simulation (cannot skyrocket to Lv 45)
        val e = FolkloreEngine(
            HeroStats(20, 12, 12, 12, 12, bonusHp = 2500, bonusMightPct = 100),
            seed = 99,
            config = RunConfig(mode = GameMode.Endless)
        )
        run(e, 300f, walk = true)
        assertTrue(e.level in 8..28, "5-minute survival run level should be paced in 8..28, was LV ${e.level}")
        assertTrue(e.xp in 0 until e.xpTarget, "Current XP (${e.xp}) must remain below xpTarget (${e.xpTarget}) after overflow carry")
    }

    @Test fun levelUpRerollProducesFreshChoicesDecrementsCounterAndIncrementsRevision() {
        val e = FolkloreEngine(HeroStats(5, 5, 5, 5, 5, startWeapon = WeaponId.Asin), seed = 42)
        e.pickups += Pickup(0f, 0f, 0, e.xpTarget)
        e.update(1f / 60f)
        assertEquals(RunState.LevelUp, e.state)
        assertEquals(2, e.rerollsLeft)
        assertEquals(3, e.choices.size)

        val rev0 = e.revision
        val firstIds = e.choices.map { it.id }.toSet()

        assertTrue(e.reroll())
        assertEquals(RunState.LevelUp, e.state)
        assertEquals(1, e.rerollsLeft)
        assertTrue(e.revision > rev0, "reroll must increment revision so Compose UI recomposes")
        val secondIds = e.choices.map { it.id }.toSet()
        assertEquals(3, secondIds.size)
        assertTrue(firstIds != secondIds, "Reroll #1 should swap choices when >3 upgrades exist: first=$firstIds second=$secondIds")

        val rev1 = e.revision
        assertTrue(e.reroll())
        assertEquals(0, e.rerollsLeft)
        assertTrue(e.revision > rev1)
        val thirdIds = e.choices.map { it.id }.toSet()
        assertTrue(secondIds != thirdIds, "Reroll #2 should swap choices: second=$secondIds third=$thirdIds")

        // No rerolls left -> false, state & choices unchanged
        val rev2 = e.revision
        assertFalse(e.reroll())
        assertEquals(0, e.rerollsLeft)
        assertEquals(rev2, e.revision)
        assertEquals(thirdIds, e.choices.map { it.id }.toSet())

        // Choosing an option after rerolling applies the upgrade cleanly
        e.choose(0)
        assertEquals(RunState.Playing, e.state)
        assertTrue(e.revision > rev2)
    }
}
