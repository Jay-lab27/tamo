package com.example.tamo.game

import kotlin.math.max
import kotlin.random.Random

/**
 * Enemy appearance skins, multi-category loot catalog, transparent rarity probabilities,
 * duplicate -> Cosmetic Fragment conversion, Fragment Forge, and Game Achievements.
 */

object FolkloreCatalog {

    val enemySkins: List<EnemySkinDef> = buildList {
        fun addSkin(
            id: String,
            enemy: EnemyType,
            title: String,
            rarity: Rarity,
            lore: String,
            unlockHint: String,
            tint: Long,
            accent: Long,
            style: Int,
            particles: Boolean,
            killTarget: Int = 0
        ) {
            add(EnemySkinDef(id, enemy, title, rarity, lore, unlockHint, tint, accent, style, particles, killTarget))
        }

        // Prompt's named progression chains + full roster skins
        addSkin("tiyanak_cursed", EnemyType.Tiyanak, "Cursed Tiyanak", Rarity.Rare,
            "Twisted in balete shadow, its eyes burn violet through the mist.",
            "Slay 60 Tiyanaks or roll Rare+ Chest.", 0xFF8C5CE6, 0xFFE056FD, 1, true, killTarget = 60)
        addSkin("tiyanak_golden", EnemyType.Tiyanak, "Golden Tiyanak", Rarity.Legendary,
            "Crowned with gilded twin horns from ancient sunken gold.",
            "Slay 250 Tiyanaks, Craft, or Legendary Drop.", 0xFFFFD859, 0xFFFFF4B8, 2, true, killTarget = 250)

        addSkin("duwende_jade", EnemyType.Duwende, "Emerald Duwende", Rarity.Uncommon,
            "Moss-cloaked mound guardians glowing with soft jade lanterns.",
            "Slay 50 Duwendes or Uncommon+ Drop.", 0xFF47D18C, 0xFF9EFFCC, 1, false, killTarget = 50)
        addSkin("duwende_gilded", EnemyType.Duwende, "Gilded Duwende", Rarity.Epic,
            "Royal mound elders adorned in ceremonial brass crowns.",
            "Slay 180 Duwendes or Epic+ Drop.", 0xFFFFC145, 0xFFFFEFA6, 2, true, killTarget = 180)

        addSkin("nuno_shadow", EnemyType.Nuno, "Shadow Nuno", Rarity.Rare,
            "Born from midnight anthills, raising jagged obsidian earth spikes.",
            "Slay 40 Nuno sa Punso or Rare+ Drop.", 0xFF7B68EE, 0xFFC06EFF, 1, true, killTarget = 40)
        addSkin("nuno_crystal", EnemyType.Nuno, "Mutya Nuno", Rarity.Epic,
            "Ancient spirit crystallized in glowing subterranean jade.",
            "Slay 120 Nuno sa Punso or Epic+ Drop.", 0xFF4AF2D8, 0xFFDFFDF8, 2, true, killTarget = 120)

        addSkin("familiar_crimson", EnemyType.MangkukulamFamiliar, "Blood-Thread Familiar", Rarity.Uncommon,
            "Stitched with scarlet hex twine that crackles with dark embers.",
            "Slay 45 Familiars or Uncommon+ Drop.", 0xFFE64A5F, 0xFFFF9AA8, 1, false, killTarget = 45)
        addSkin("familiar_astral", EnemyType.MangkukulamFamiliar, "Astral Familiar", Rarity.Rare,
            "Woven from star-silk and violet coven flames.",
            "Slay 120 Familiars or Rare+ Drop.", 0xFFB87BFF, 0xFF7CE8FF, 2, true, killTarget = 120)

        addSkin("bungisngis_iron", EnemyType.Bungisngis, "Iron-Tusk Bungisngis", Rarity.Uncommon,
            "Scarred war-giant wearing hammered barangay bronze.",
            "Slay 30 Bungisngis or Uncommon+ Drop.", 0xFFD99B66, 0xFFFFD89E, 1, false, killTarget = 30)
        addSkin("bungisngis_volcanic", EnemyType.Bungisngis, "Magma Bungisngis", Rarity.Epic,
            "Volcanic titan erupting embers with every thunderous laugh.",
            "Slay 90 Bungisngis or Epic+ Drop.", 0xFFFF6E38, 0xFFFFCF4A, 2, true, killTarget = 90)

        addSkin("tikbalang_shadow", EnemyType.Tikbalang, "Shadow Tikbalang", Rarity.Rare,
            "Midnight stallion clad in creeping void mist and silver mane.",
            "Slay 35 Tikbalangs or Rare+ Drop.", 0xFF6B7BFF, 0xFFB7C4FF, 1, true, killTarget = 35)
        addSkin("tikbalang_ancient", EnemyType.Tikbalang, "Ancient Tikbalang", Rarity.Legendary,
            "Primordial golden-horned patriarch crowned in sacred solar fire.",
            "Slay 100 Tikbalangs, Craft, or Legendary Drop.", 0xFFFFCF4A, 0xFFFF8844, 2, true, killTarget = 100)

        addSkin("kapre_burning", EnemyType.Kapre, "Burning Kapre", Rarity.Epic,
            "Tree colossus wreathed in roaring volcanic cinders and sparks.",
            "Slay 25 Kapres or Epic+ Drop.", 0xFFFF7A33, 0xFFFFE169, 1, true, killTarget = 25)
        addSkin("kapre_guardian", EnemyType.Kapre, "Forest Guardian Kapre", Rarity.Legendary,
            "Moss-armored ancient protector bearing glowing emerald spirit leaves.",
            "Slay 75 Kapres, Craft, or Legendary Drop.", 0xFF4BE09B, 0xFFFFF3B0, 2, true, killTarget = 75)

        addSkin("mana_bloodmoon", EnemyType.Manananggal, "Blood Moon Manananggal", Rarity.Epic,
            "Crimson-winged terror empowered by lunar eclipse bloodlines.",
            "Slay 40 Manananggals or Epic+ Drop.", 0xFFFF385C, 0xFFFFB3C1, 1, true, killTarget = 40)
        addSkin("mana_celestial", EnemyType.Manananggal, "Celestial Manananggal", Rarity.Legendary,
            "Transformed winged phantom glowing with astral white-gold radiance.",
            "Slay 120 Manananggals, Craft, or Legendary Drop.", 0xFF9DF7FF, 0xFFFFCF4A, 2, true, killTarget = 120)

        addSkin("sigbin_ember", EnemyType.Sigbin, "Ember-Horn Sigbin", Rarity.Rare,
            "Ashen shadow-hound with molten horns leaving scorch prints.",
            "Slay 25 Sigbins or Rare+ Drop.", 0xFFFF7A45, 0xFFFFCF4A, 1, true, killTarget = 25)
        addSkin("sigbin_eclipse", EnemyType.Sigbin, "Eclipse Sigbin", Rarity.Epic,
            "Spectral royal hound cloaked in dark violet starlight.",
            "Slay 70 Sigbins or Epic+ Drop.", 0xFFC06EFF, 0xFF4AF2D8, 2, true, killTarget = 70)

        addSkin("batibat_mist", EnemyType.Batibat, "Hollow-Mist Batibat", Rarity.Uncommon,
            "Drifts in pale blue nightmare fog that chills the forest air.",
            "Slay 25 Batibats or Uncommon+ Drop.", 0xFF6CC4FF, 0xFFD9F3FF, 1, false, killTarget = 25)
        addSkin("batibat_abyss", EnemyType.Batibat, "Abyssal Batibat", Rarity.Rare,
            "Dream-eater glowing with hypnotic amethyst eyes.",
            "Slay 65 Batibats or Rare+ Drop.", 0xFFB56EFF, 0xFFFF6E9C, 2, true, killTarget = 65)

        addSkin("aswang_ancient", EnemyType.Aswang, "Ancient Aswang", Rarity.Epic,
            "Eldest bloodline hunter cloaked in silver fangs and tattered crimson.",
            "Slay 30 Aswangs or Epic+ Drop.", 0xFFFF4F6D, 0xFFFFD6A5, 1, true, killTarget = 30)
        addSkin("aswang_legendary", EnemyType.Aswang, "Legendary Aswang", Rarity.Legendary,
            "Sovereign apex predator gleaming with gilded eclipse regalia.",
            "Slay 90 Aswangs, Craft, or Legendary Drop.", 0xFFFFD24A, 0xFFFF4568, 2, true, killTarget = 90)

        addSkin("balbal_plague", EnemyType.Balbal, "Ashen Balbal", Rarity.Rare,
            "Graveyard prowler cloaked in eerie turquoise funerary mist.",
            "Slay 25 Balbals or Rare+ Drop.", 0xFF56E3C4, 0xFFD2FFF3, 1, true, killTarget = 25)
        addSkin("balbal_blood", EnemyType.Balbal, "Scarlet Balbal", Rarity.Epic,
            "Frenzied bone-clad stalker burning with crimson hunger.",
            "Slay 60 Balbals or Epic+ Drop.", 0xFFFF384C, 0xFFFFD5B8, 2, true, killTarget = 60)

        addSkin("berbalang_void", EnemyType.Berbalang, "Astral Berbalang", Rarity.Rare,
            "Half-phased shadow projection crackling with cyan teleport runes.",
            "Slay 20 Berbalangs or Rare+ Drop.", 0xFF4AF2D8, 0xFFA855F7, 1, true, killTarget = 20)
        addSkin("berbalang_celestial", EnemyType.Berbalang, "Solar-Scar Berbalang", Rarity.Epic,
            "Ancient vampire mystic adorned with broken golden sun-rings.",
            "Slay 50 Berbalangs or Epic+ Drop.", 0xFFFFCF4A, 0xFFFF6E38, 2, true, killTarget = 50)

        addSkin("engkanto_twilight", EnemyType.Engkanto, "Twilight Engkanto", Rarity.Uncommon,
            "Dusk-court spirit draped in sapphire silk and silver filigree.",
            "Slay 30 Engkantos or Uncommon+ Drop.", 0xFF6BA8FF, 0xFFE6F0FF, 1, false, killTarget = 30)
        addSkin("sarangay_obsidian", EnemyType.Sarangay, "Obsidian Sarangay", Rarity.Rare,
            "Volcanic horned guardian forged from basalt and molten brass.",
            "Slay 10 Sarangays or Rare+ Drop.", 0xFFFF7A45, 0xFFFFCF4A, 1, true, killTarget = 10)
        addSkin("berberoka_abyss", EnemyType.Berberoka, "Abyssal Berberoka", Rarity.Rare,
            "Deep-trench swamp colossus glowing with bioluminescent fins.",
            "Slay 10 Berberokas or Rare+ Drop.", 0xFF4AF2D8, 0xFF9EFFCC, 1, true, killTarget = 10)

        // Boss Alternate Appearances
        addSkin("bakunawa_eclipse", EnemyType.Bakunawa, "Blood Eclipse Bakunawa", Rarity.Epic,
            "Draconic scales stained crimson by the devoured seventh moon.",
            "Defeat Bakunawa 3 times or Epic+ Drop.", 0xFFFF385C, 0xFFFFCF4A, 1, true, killTarget = 3)
        addSkin("bakunawa_celestial", EnemyType.Bakunawa, "Celestial Bakunawa", Rarity.Legendary,
            "Starlight-forged sky dragon gleaming with pure Bathala gold.",
            "Defeat Bakunawa 8 times, Craft, or Legendary Drop.", 0xFFFFE066, 0xFF4AF2D8, 2, true, killTarget = 8)

        addSkin("makiling_autumn", EnemyType.MariaMakiling, "Amber Blossom Makiling", Rarity.Epic,
            "Crowned in autumn mountain gold and drifting firefly petals.",
            "Defeat Maria Makiling 3 times or Epic+ Drop.", 0xFFFFB84D, 0xFFFFE8A3, 1, true, killTarget = 3)
        addSkin("sarimanok_solar", EnemyType.SarimanokGuardian, "Solar-Crown Sarimanok", Rarity.Legendary,
            "Radiant golden phoenix form shedding blazing prism feathers.",
            "Defeat Sarimanok Guardian 5 times or Legendary Drop.", 0xFFFFCF4A, 0xFF4AF2D8, 2, true, killTarget = 5)
        addSkin("apolaki_inferno", EnemyType.ApolakiTrial, "Blue-Star Apolaki", Rarity.Legendary,
            "Blazing white-blue solar avatar of ultimate martial mastery.",
            "Defeat Apolaki's Trial 5 times or Legendary Drop.", 0xFF7BE8FF, 0xFFFFF4B8, 2, true, killTarget = 5)
        addSkin("ancient_aswang_crimson", EnemyType.AncientAswang, "Primordial Eclipse Aswang", Rarity.Legendary,
            "Crowned in jagged golden bone and shadow eclipse wings.",
            "Defeat The Ancient Aswang 5 times or Legendary Drop.", 0xFFFFD24A, 0xFFD71921, 2, true, killTarget = 5)
    }

    val skinsById: Map<String, EnemySkinDef> = enemySkins.associateBy { it.id }

    fun skinsFor(type: EnemyType): List<EnemySkinDef> = enemySkins.filter { it.enemy == type }

    val rewardCatalog: List<RewardItemDef> = buildList {
        // 1. All Enemy Skins
        for (skin in enemySkins) {
            add(
                RewardItemDef(
                    id = "skin:${skin.id}",
                    title = skin.title,
                    category = RewardCategory.EnemySkin,
                    rarity = skin.rarity,
                    description = "${skin.enemy.title} variant · ${skin.lore}",
                    enemySkinId = skin.id
                )
            )
        }

        // 2. Weapon Skins
        WeaponSkinId.entries.filter { it != WeaponSkinId.Default }.forEach { ws ->
            add(
                RewardItemDef(
                    id = "wskin:${ws.name}",
                    title = "${ws.title} Armory",
                    category = RewardCategory.WeaponSkin,
                    rarity = ws.rarity,
                    description = ws.blurb,
                    weaponSkin = ws
                )
            )
        }

        // 3. Death Effects
        DeathEffectId.entries.filter { it != DeathEffectId.SoulBurst }.forEach { de ->
            add(
                RewardItemDef(
                    id = "dfx:${de.name}",
                    title = "${de.title} FX",
                    category = RewardCategory.DeathEffect,
                    rarity = de.rarity,
                    description = de.blurb,
                    deathEffect = de
                )
            )
        }

        // 4. Victory Effects
        VictoryEffectId.entries.filter { it != VictoryEffectId.DawnRays }.forEach { ve ->
            add(
                RewardItemDef(
                    id = "vfx:${ve.name}",
                    title = "${ve.title} Victory",
                    category = RewardCategory.VictoryEffect,
                    rarity = ve.rarity,
                    description = ve.blurb,
                    victoryEffect = ve
                )
            )
        }

        // 5. Player Auras
        GameAuraId.entries.filter { it != GameAuraId.None }.forEach { au ->
            add(
                RewardItemDef(
                    id = "aura:${au.name}",
                    title = au.title,
                    category = RewardCategory.PlayerAura,
                    rarity = au.rarity,
                    description = au.blurb,
                    aura = au
                )
            )
        }

        // 6. Special Animations
        SpecialAnimId.entries.filter { it != SpecialAnimId.Standard }.forEach { sa ->
            add(
                RewardItemDef(
                    id = "anim:${sa.name}",
                    title = sa.title,
                    category = RewardCategory.SpecialAnimation,
                    rarity = sa.rarity,
                    description = sa.blurb,
                    specialAnim = sa
                )
            )
        }

        // 7. Profile Badges
        listOf(
            Triple("badge:night_watcher", "Night Watcher", Rarity.Common) to "Survived the early forest ambush.",
            Triple("badge:barangay_shield", "Barangay Shield", Rarity.Uncommon) to "Defender of the ancient settlements.",
            Triple("badge:diwata_crest", "Diwata Crest", Rarity.Rare) to "Blessed mark of mountain spirits.",
            Triple("badge:sarimanok_seal", "Sarimanok Seal", Rarity.Epic) to "Iridescent crest of the sky sovereign.",
            Triple("badge:bathala_eclipse", "Bathala Eclipse", Rarity.Legendary) to "Golden celestial sigil of endless mastery."
        ).forEach { (meta, desc) ->
            add(
                RewardItemDef(
                    id = meta.first,
                    title = meta.second,
                    category = RewardCategory.Badge,
                    rarity = meta.third,
                    description = desc,
                    badgeTitle = meta.second
                )
            )
        }

        // 8. Hero Titles
        listOf(
            Triple("title:forest_walker", "Forest Walker", Rarity.Common) to "Title: Forest Walker",
            Triple("title:salt_warden", "Salt Warden", Rarity.Common) to "Title: Salt Warden",
            Triple("title:agimat_bearer", "Agimat Bearer", Rarity.Uncommon) to "Title: Agimat Bearer",
            Triple("title:moon_breaker", "Moon Breaker", Rarity.Rare) to "Title: Moon Breaker",
            Triple("title:babaylan_chosen", "Babaylan's Chosen", Rarity.Epic) to "Title: Babaylan's Chosen",
            Triple("title:myth_slayer", "Myth Slayer", Rarity.Epic) to "Title: Myth Slayer",
            Triple("title:dawn_sovereign", "Dawn Sovereign", Rarity.Legendary) to "Title: Dawn Sovereign"
        ).forEach { (meta, desc) ->
            add(
                RewardItemDef(
                    id = meta.first,
                    title = meta.second,
                    category = RewardCategory.Title,
                    rarity = meta.third,
                    description = desc,
                    playerTitle = meta.second
                )
            )
        }

        // 9. Character Cosmetics (synced directly with TAMO Companion Wardrobe!)
        listOf(
            Triple("tamo:Signal headband", "Signal Headband (TAMO)", Rarity.Common) to "Companion Wardrobe piece: Signal headband.",
            Triple("tamo:Ronin's sheathed blade", "Ronin's Blade (TAMO)", Rarity.Rare) to "Companion Wardrobe back piece: Ronin's sheathed blade.",
            Triple("tamo:Dawn feather wings", "Dawn Feather Wings (TAMO)", Rarity.Epic) to "Companion Wardrobe back piece: Dawn feather wings.",
            Triple("tamo:Dawnrelic Sovereign", "Dawnrelic Sovereign (TAMO)", Rarity.Legendary) to "Companion Wardrobe armor set: Dawnrelic Sovereign."
        ).forEach { (meta, desc) ->
            val cosmeticId = meta.first.removePrefix("tamo:")
            add(
                RewardItemDef(
                    id = meta.first,
                    title = meta.second,
                    category = RewardCategory.HeroCosmetic,
                    rarity = meta.third,
                    description = desc,
                    tamoCosmeticId = cosmeticId
                )
            )
        }
    }

    val rewardsById: Map<String, RewardItemDef> = rewardCatalog.associateBy { it.id }

    fun rewardsByRarity(rarity: Rarity): List<RewardItemDef> = rewardCatalog.filter { it.rarity == rarity }
}

// ------------------------------------------------------------------ Loot & Pity Engine

data class LootReveal(
    val item: RewardItemDef,
    val rarity: Rarity,
    val isDuplicate: Boolean,
    val fragmentsGranted: Int,
    val pityTriggered: Boolean
)

object FolkloreLootEngine {
    // Exact target rates out of 1000:
    // Common: 65.0% (650), Uncommon: 23.0% (230), Rare: 9.0% (90), Epic: 2.5% (25), Legendary: 0.5% (5)
    const val WEIGHT_COMMON = 650
    const val WEIGHT_UNCOMMON = 230
    const val WEIGHT_RARE = 90
    const val WEIGHT_EPIC = 25
    const val WEIGHT_LEGENDARY = 5
    const val TOTAL_WEIGHT = 1000

    /**
     * Gentle pity protection:
     * - Normal rolls use exact 65% / 23% / 9% / 2.5% / 0.5% weights.
     * - At 30 consecutive non-Epic+ chests, guarantees at least Epic (resets Epic+ streak).
     * - Does NOT inflate Legendary rate — Legendary remains 0.5% (except dedicated achievement unlocks or 600-fragment craft!).
     */
    fun rollRarity(rng: Random, dryEpicChests: Int, luckBonus: Float = 0f): Pair<Rarity, Boolean> {
        if (dryEpicChests >= 30) {
            // 95% Epic, 5% Legendary on rare 30-chest pity safety net
            val isLeg = rng.nextInt(1000) < 5
            return (if (isLeg) Rarity.Legendary else Rarity.Epic) to true
        }
        // Optional subtle mode bonus (e.g. Blood Moon slightly shifts Common->Uncommon/Rare, never inflating Legendary excessively)
        val roll = rng.nextInt(TOTAL_WEIGHT)
        val extraShift = (luckBonus * 40f).toInt().coerceIn(0, 60)
        val cCut = WEIGHT_COMMON - extraShift
        val uCut = cCut + WEIGHT_UNCOMMON + (extraShift / 2)
        val rCut = uCut + WEIGHT_RARE + (extraShift - extraShift / 2)
        val eCut = rCut + WEIGHT_EPIC
        val r = when {
            roll < cCut -> Rarity.Common
            roll < uCut -> Rarity.Uncommon
            roll < rCut -> Rarity.Rare
            roll < eCut -> Rarity.Epic
            else -> Rarity.Legendary
        }
        return r to false
    }

    fun openRewardChest(
        meta: FolkloreMetaState,
        rng: Random = Random.Default,
        luckBonus: Float = 0f,
        minRarity: Rarity? = null
    ): LootReveal {
        var (rolledRarity, pity) = rollRarity(rng, meta.dryEpicPityCount, luckBonus)
        if (minRarity != null && rolledRarity.ordinal < minRarity.ordinal) {
            rolledRarity = minRarity
        }
        if (rolledRarity == Rarity.Epic || rolledRarity == Rarity.Legendary) {
            meta.dryEpicPityCount = 0
        } else {
            meta.dryEpicPityCount++
        }
        meta.chestsOpened++

        val pool = FolkloreCatalog.rewardsByRarity(rolledRarity)
        val unowned = pool.filter { it.id !in meta.unlockedRewards }
        // Slightly prefer unowned within the rolled rarity tier, still allowing duplicates once tier completes
        val picked = if (unowned.isNotEmpty() && rng.nextFloat() < 0.85f) {
            unowned[rng.nextInt(unowned.size)]
        } else {
            pool[rng.nextInt(pool.size)]
        }

        val duplicate = picked.id in meta.unlockedRewards
        val frags = if (duplicate) picked.rarity.fragmentValue else 0
        if (duplicate) {
            meta.cosmeticFragments += frags
        } else {
            grantReward(meta, picked)
        }
        return LootReveal(picked, rolledRarity, duplicate, frags, pity)
    }

    fun grantReward(meta: FolkloreMetaState, item: RewardItemDef): Boolean {
        val added = meta.unlockedRewards.add(item.id)
        item.enemySkinId?.let { meta.unlockedEnemySkins.add(it) }
        return added
    }

    fun craftReward(meta: FolkloreMetaState, itemId: String): Boolean {
        val item = FolkloreCatalog.rewardsById[itemId] ?: return false
        if (item.id in meta.unlockedRewards) return false
        val cost = item.rarity.craftCost
        if (meta.cosmeticFragments < cost) return false
        meta.cosmeticFragments -= cost
        grantReward(meta, item)
        return true
    }
}

// ------------------------------------------------------------------ Game Achievements

enum class GameAchievementCategory(val label: String) {
    Survival("Survival"),
    Combat("Combat"),
    Bosses("Bosses"),
    Collection("Collection"),
    Challenge("Challenges"),
    Exploration("Exploration")
}

data class GameAchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val category: GameAchievementCategory,
    val rarity: Rarity,
    val target: Int,
    val rewardFragments: Int,
    val rewardCoins: Int,
    val rewardItemId: String? = null
)

val GameAchievementCatalog: List<GameAchievementDef> = listOf(
    // Survival Achievements
    GameAchievementDef("surv_first_blood", "First Blood", "Defeat your very first mythical creature.", GameAchievementCategory.Survival, Rarity.Common, 1, 15, 25, "title:forest_walker"),
    GameAchievementDef("surv_5m", "Survivor", "Survive for 5 minutes in a single hunt.", GameAchievementCategory.Survival, Rarity.Uncommon, 300, 30, 60, "badge:barangay_shield"),
    GameAchievementDef("surv_15m", "Unbreakable", "Survive for 15 minutes in Endless or Blood Moon.", GameAchievementCategory.Survival, Rarity.Rare, 900, 60, 120, "aura:DiwaMist"),
    GameAchievementDef("surv_30m", "Myth Slayer", "Survive for 30 minutes against escalating nightmares.", GameAchievementCategory.Survival, Rarity.Epic, 1800, 140, 220, "title:myth_slayer"),
    GameAchievementDef("surv_60m", "Endless Legend", "Survive a full 60 minutes in Endless Survival.", GameAchievementCategory.Survival, Rarity.Legendary, 3600, 320, 450, "title:dawn_sovereign"),

    // Combat Achievements
    GameAchievementDef("comb_hunter", "Monster Hunter", "Defeat 100 creatures across all runs.", GameAchievementCategory.Combat, Rarity.Common, 100, 20, 40, "title:salt_warden"),
    GameAchievementDef("comb_exterminator", "Exterminator", "Defeat 1,000 creatures across all runs.", GameAchievementCategory.Combat, Rarity.Rare, 1000, 75, 150, "dfx:CrimsonShatter"),

    // Boss Achievements
    GameAchievementDef("comb_boss_slayer", "Boss Slayer", "Defeat your first Major Mythical Boss.", GameAchievementCategory.Bosses, Rarity.Uncommon, 1, 45, 90, "title:moon_breaker"),
    GameAchievementDef("comb_executioner", "Mythical Executioner", "Defeat 10 Major Bosses across all runs.", GameAchievementCategory.Bosses, Rarity.Epic, 10, 160, 260, "wskin:ObsidianHex"),
    GameAchievementDef("comb_untouchable", "Untouchable", "Defeat a Major Boss without taking damage during its battle.", GameAchievementCategory.Bosses, Rarity.Legendary, 1, 250, 350, "aura:ApolakiCorona"),
    GameAchievementDef("chal_pantheon", "Pantheon Conqueror", "Defeat all 5 distinct Major Bosses.", GameAchievementCategory.Bosses, Rarity.Legendary, 5, 300, 500, "skin:bakunawa_celestial"),

    // Collection Achievements
    GameAchievementDef("coll_explorer", "Folklore Explorer", "Discover 10 distinct mythical creatures in the Bestiary.", GameAchievementCategory.Collection, Rarity.Common, 10, 25, 50, "badge:diwata_crest"),
    GameAchievementDef("coll_master", "Bestiary Master", "Discover every creature and boss in the Mythical Bestiary.", GameAchievementCategory.Collection, Rarity.Rare, EnemyType.entries.size, 100, 200, "vfx:SarimanokPlume"),
    GameAchievementDef("coll_rare", "Rare Collector", "Unlock 10 Rare or higher enemy appearances or rewards.", GameAchievementCategory.Collection, Rarity.Rare, 10, 90, 160, "aura:AgimatHalo"),
    GameAchievementDef("coll_legendary", "Legendary Hunter", "Obtain your first Legendary appearance or relic.", GameAchievementCategory.Collection, Rarity.Legendary, 1, 180, 300, "vfx:BathalaAscension"),
    GameAchievementDef("coll_complete", "Complete Collection", "Unlock all available enemy appearances in the Bestiary.", GameAchievementCategory.Collection, Rarity.Legendary, FolkloreCatalog.enemySkins.size, 500, 600, "badge:bathala_eclipse"),

    // Challenge Achievements
    GameAchievementDef("chal_no_hit_3m", "Ghost Step", "Survive 3 continuous minutes without taking any damage.", GameAchievementCategory.Challenge, Rarity.Rare, 180, 80, 140, "anim:ShadowStep"),
    GameAchievementDef("chal_limited_weapons", "Purist Blade", "Defeat a Major Boss while carrying 2 or fewer weapons.", GameAchievementCategory.Challenge, Rarity.Epic, 1, 140, 200, "wskin:CrimsonEclipse"),
    GameAchievementDef("chal_elites_25", "Elite Crusher", "Defeat 25 Elite mythological variants.", GameAchievementCategory.Challenge, Rarity.Rare, 25, 85, 150, "badge:sarimanok_seal"),
    GameAchievementDef("chal_blood_moon", "Blood Moon Survivor", "Survive a Blood Moon event or reach 5 minutes in Blood Moon mode.", GameAchievementCategory.Challenge, Rarity.Epic, 1, 120, 180, "skin:mana_bloodmoon"),

    // Exploration Achievements
    GameAchievementDef("expl_first_realm", "Realm Walker", "Venture into your first haunted Philippine realm.", GameAchievementCategory.Exploration, Rarity.Common, 1, 20, 40),
    GameAchievementDef("expl_three_realms", "Pilgrim of Myth", "Hunt across 3 distinct Philippine mythical realms.", GameAchievementCategory.Exploration, Rarity.Uncommon, 3, 55, 100, "dfx:BambooAsh"),
    GameAchievementDef("expl_all_realms", "World Wanderer", "Confront the night across all 7 mythical realms.", GameAchievementCategory.Exploration, Rarity.Epic, RealmTheme.entries.size, 150, 250, "vfx:ApolakiCrown")
)

// ------------------------------------------------------------------ Persistent Game Meta State

class FolkloreMetaState {
    var totalKills: Int = 0
    var totalSurvivalSeconds: Int = 0
    var elitesDefeated: Int = 0
    var longestNoHitStreakSec: Int = 0
    var noHitBossKills: Int = 0
    var limitedWeaponBossKills: Int = 0
    var survivedBloodMoonEvent: Boolean = false

    var cosmeticFragments: Int = 0
    var chestsOpened: Int = 0
    var dryEpicPityCount: Int = 0
    var pendingChests: Int = 0

    var selectedMode: GameMode = GameMode.Endless
    var selectedRealm: RealmTheme = RealmTheme.EnchantedForest
    var selectedArchetype: HeroArchetype = HeroArchetype.Mandirigma
    var selectedActiveSkill: ActiveSkillId = ActiveSkillId.ApolakiDash
    var unlockedSkillSlots: Int = 1
    val unlockedActiveSkills = HashSet<ActiveSkillId>().apply { add(ActiveSkillId.ApolakiDash) }
    val equippedActiveSkills = ArrayList<ActiveSkillId>().apply { add(ActiveSkillId.ApolakiDash) }
    var selectedHuntIndex: Int = 0

    var equippedWeaponSkin: WeaponSkinId = WeaponSkinId.Default
    var equippedDeathEffect: DeathEffectId = DeathEffectId.SoulBurst
    var equippedVictoryEffect: VictoryEffectId = VictoryEffectId.DawnRays
    var equippedAura: GameAuraId = GameAuraId.None
    var equippedSpecialAnim: SpecialAnimId = SpecialAnimId.Standard
    var equippedTitle: String = ""
    var equippedBadge: String = ""

    var dailyChallengeCompletedDay: String = ""
    var dailyChallengeBestSec: Int = 0

    val discoveredEnemies = HashSet<EnemyType>()
    val enemyKills = HashMap<EnemyType, Int>()
    val bossDefeats = HashMap<EnemyType, Int>()
    val modeBestSeconds = HashMap<GameMode, Int>()
    val visitedRealms = HashSet<RealmTheme>()
    val unlockedEnemySkins = HashSet<String>()
    val equippedEnemySkins = HashMap<EnemyType, String>()
    val unlockedRewards = HashSet<String>()
    val unlockedGameAchievements = HashSet<String>()

    fun equipActiveSkill(skill: ActiveSkillId): Boolean {
        if (skill !in unlockedActiveSkills || skill in equippedActiveSkills || equippedActiveSkills.size >= unlockedSkillSlots) return false
        equippedActiveSkills += skill
        selectedActiveSkill = equippedActiveSkills.first()
        return true
    }

    fun removeActiveSkill(skill: ActiveSkillId): Boolean {
        if (equippedActiveSkills.size <= 1 || skill !in equippedActiveSkills) return false
        equippedActiveSkills.remove(skill)
        selectedActiveSkill = equippedActiveSkills.first()
        return true
    }

    fun setPrimaryActiveSkill(skill: ActiveSkillId): Boolean {
        if (skill !in unlockedActiveSkills) return false
        equippedActiveSkills.remove(skill)
        if (equippedActiveSkills.size >= unlockedSkillSlots) equippedActiveSkills.removeAt(0)
        equippedActiveSkills.add(0, skill)
        selectedActiveSkill = skill
        return true
    }

    fun recordEnemyKill(type: EnemyType, elite: Boolean) {
        discoveredEnemies += type
        totalKills++
        enemyKills[type] = (enemyKills[type] ?: 0) + 1
        if (elite && !type.boss) elitesDefeated++
        if (type.boss) bossDefeats[type] = (bossDefeats[type] ?: 0) + 1
    }

    fun checkKillSkinUnlocks(): List<EnemySkinDef> {
        val unlockedNow = ArrayList<EnemySkinDef>()
        for (skin in FolkloreCatalog.enemySkins) {
            if (skin.id in unlockedEnemySkins) continue
            val kills = if (skin.enemy.boss) (bossDefeats[skin.enemy] ?: 0) else (enemyKills[skin.enemy] ?: 0)
            if (skin.killTarget > 0 && kills >= skin.killTarget) {
                unlockedEnemySkins += skin.id
                unlockedRewards += "skin:${skin.id}"
                unlockedNow += skin
            }
        }
        return unlockedNow
    }

    fun gameAchievementProgress(def: GameAchievementDef, bestSeconds: Int, totalBosses: Int): Pair<Int, Int> {
        val cur = when (def.id) {
            "surv_first_blood" -> totalKills
            "surv_5m", "surv_15m", "surv_30m", "surv_60m" -> bestSeconds
            "comb_hunter", "comb_exterminator" -> totalKills
            "comb_boss_slayer", "comb_executioner" -> totalBosses
            "comb_untouchable" -> noHitBossKills
            "coll_explorer", "coll_master" -> discoveredEnemies.size
            "coll_rare" -> unlockedRewards.count { id ->
                val r = FolkloreCatalog.rewardsById[id]?.rarity
                r == Rarity.Rare || r == Rarity.Epic || r == Rarity.Legendary
            }
            "coll_legendary" -> unlockedRewards.count { id ->
                FolkloreCatalog.rewardsById[id]?.rarity == Rarity.Legendary
            }
            "coll_complete" -> unlockedEnemySkins.size
            "chal_no_hit_3m" -> longestNoHitStreakSec
            "chal_limited_weapons" -> limitedWeaponBossKills
            "chal_elites_25" -> elitesDefeated
            "chal_blood_moon" -> if (survivedBloodMoonEvent) 1 else 0
            "chal_pantheon" -> EnemyType.majorBosses.count { (bossDefeats[it] ?: 0) > 0 }
            "expl_first_realm", "expl_three_realms", "expl_all_realms" -> visitedRealms.size
            else -> 0
        }
        return cur.coerceAtMost(def.target) to max(1, def.target)
    }

    fun evaluateGameAchievements(
        bestSeconds: Int,
        totalBosses: Int,
        onCoinsGranted: (Int) -> Unit = {},
        onTamoCosmeticGranted: (String) -> Unit = {}
    ): List<GameAchievementDef> {
        val newlyUnlocked = ArrayList<GameAchievementDef>()
        // Run two passes so collection achievements (e.g. coll_rare / coll_legendary) trigger if an earlier reward granted one
        repeat(2) {
            for (def in GameAchievementCatalog) {
                if (def.id in unlockedGameAchievements) continue
                val (cur, tgt) = gameAchievementProgress(def, bestSeconds, totalBosses)
                if (cur >= tgt) {
                    unlockedGameAchievements += def.id
                    cosmeticFragments += def.rewardFragments
                    if (def.rewardCoins > 0) onCoinsGranted(def.rewardCoins)
                    def.rewardItemId?.let { rid ->
                        FolkloreCatalog.rewardsById[rid]?.let { item ->
                            FolkloreLootEngine.grantReward(this, item)
                            item.tamoCosmeticId?.let { onTamoCosmeticGranted(it) }
                        }
                    }
                    newlyUnlocked += def
                }
            }
        }
        return newlyUnlocked
    }

    fun activeSkinFor(type: EnemyType): EnemySkinDef? {
        val id = equippedEnemySkins[type] ?: return null
        return if (id in unlockedEnemySkins) FolkloreCatalog.skinsById[id] else null
    }

    fun copyFrom(o: FolkloreMetaState) {
        totalKills = o.totalKills
        totalSurvivalSeconds = o.totalSurvivalSeconds
        elitesDefeated = o.elitesDefeated
        longestNoHitStreakSec = o.longestNoHitStreakSec
        noHitBossKills = o.noHitBossKills
        limitedWeaponBossKills = o.limitedWeaponBossKills
        survivedBloodMoonEvent = o.survivedBloodMoonEvent
        cosmeticFragments = o.cosmeticFragments
        chestsOpened = o.chestsOpened
        dryEpicPityCount = o.dryEpicPityCount
        pendingChests = o.pendingChests
        selectedMode = o.selectedMode
        selectedRealm = o.selectedRealm
        selectedArchetype = o.selectedArchetype
        selectedActiveSkill = o.selectedActiveSkill
        unlockedSkillSlots = o.unlockedSkillSlots.coerceIn(1, 4)
        unlockedActiveSkills.clear(); unlockedActiveSkills.addAll(o.unlockedActiveSkills)
        equippedActiveSkills.clear(); equippedActiveSkills.addAll(o.equippedActiveSkills)
        if (equippedActiveSkills.isEmpty()) equippedActiveSkills += selectedActiveSkill
        selectedHuntIndex = o.selectedHuntIndex
        equippedWeaponSkin = o.equippedWeaponSkin
        equippedDeathEffect = o.equippedDeathEffect
        equippedVictoryEffect = o.equippedVictoryEffect
        equippedAura = o.equippedAura
        equippedSpecialAnim = o.equippedSpecialAnim
        equippedTitle = o.equippedTitle
        equippedBadge = o.equippedBadge
        dailyChallengeCompletedDay = o.dailyChallengeCompletedDay
        dailyChallengeBestSec = o.dailyChallengeBestSec
        discoveredEnemies.clear(); discoveredEnemies.addAll(o.discoveredEnemies)
        enemyKills.clear(); enemyKills.putAll(o.enemyKills)
        bossDefeats.clear(); bossDefeats.putAll(o.bossDefeats)
        modeBestSeconds.clear(); modeBestSeconds.putAll(o.modeBestSeconds)
        visitedRealms.clear(); visitedRealms.addAll(o.visitedRealms)
        unlockedEnemySkins.clear(); unlockedEnemySkins.addAll(o.unlockedEnemySkins)
        equippedEnemySkins.clear(); equippedEnemySkins.putAll(o.equippedEnemySkins)
        unlockedRewards.clear(); unlockedRewards.addAll(o.unlockedRewards)
        unlockedGameAchievements.clear(); unlockedGameAchievements.addAll(o.unlockedGameAchievements)
    }

    fun toStorageRows(): List<List<String>> = buildList {
        add(listOf(
            "folkloreMetaV2",
            totalKills.toString(),
            elitesDefeated.toString(),
            longestNoHitStreakSec.toString(),
            noHitBossKills.toString(),
            limitedWeaponBossKills.toString(),
            survivedBloodMoonEvent.toString(),
            cosmeticFragments.toString(),
            chestsOpened.toString(),
            dryEpicPityCount.toString(),
            pendingChests.toString(),
            selectedMode.name,
            selectedRealm.name,
            selectedArchetype.name,
            selectedHuntIndex.toString(),
            equippedWeaponSkin.name,
            equippedDeathEffect.name,
            equippedVictoryEffect.name,
            equippedAura.name,
            equippedSpecialAnim.name,
            equippedTitle,
            equippedBadge,
            dailyChallengeCompletedDay,
            dailyChallengeBestSec.toString(),
            selectedActiveSkill.name
        ))
        add(listOf("folkloreSkillSlots", unlockedSkillSlots.coerceIn(1, 4).toString()))
        if (unlockedActiveSkills.isNotEmpty()) add(listOf("folkloreOwnedSkills") + unlockedActiveSkills.map { it.name })
        if (equippedActiveSkills.isNotEmpty()) add(listOf("folkloreEquippedSkills") + equippedActiveSkills.take(unlockedSkillSlots.coerceIn(1, 4)).map { it.name })
        if (discoveredEnemies.isNotEmpty()) add(listOf("folkloreDiscovered") + discoveredEnemies.map { it.name })
        enemyKills.forEach { (k, v) -> add(listOf("folkloreKill", k.name, v.toString())) }
        bossDefeats.forEach { (k, v) -> add(listOf("folkloreBossKill", k.name, v.toString())) }
        if (unlockedEnemySkins.isNotEmpty()) add(listOf("folkloreSkins") + unlockedEnemySkins)
        equippedEnemySkins.forEach { (k, v) -> add(listOf("folkloreEquipSkin", k.name, v)) }
        if (unlockedRewards.isNotEmpty()) add(listOf("folkloreRewards") + unlockedRewards)
        if (unlockedGameAchievements.isNotEmpty()) add(listOf("folkloreAch") + unlockedGameAchievements)
        add(listOf("folkloreCareer", totalSurvivalSeconds.toString()))
        modeBestSeconds.forEach { (m, sec) -> if (sec > 0) add(listOf("folkloreModeBest", m.name, sec.toString())) }
        if (visitedRealms.isNotEmpty()) add(listOf("folkloreRealms") + visitedRealms.map { it.name })
    }

    fun applyStorageRow(r: List<String>) {
        when (r.firstOrNull()) {
            "folkloreMetaV2" -> {
                totalKills = (r.getOrNull(1)?.toIntOrNull() ?: 0).coerceAtLeast(0)
                elitesDefeated = (r.getOrNull(2)?.toIntOrNull() ?: 0).coerceAtLeast(0)
                longestNoHitStreakSec = (r.getOrNull(3)?.toIntOrNull() ?: 0).coerceAtLeast(0)
                noHitBossKills = (r.getOrNull(4)?.toIntOrNull() ?: 0).coerceAtLeast(0)
                limitedWeaponBossKills = (r.getOrNull(5)?.toIntOrNull() ?: 0).coerceAtLeast(0)
                survivedBloodMoonEvent = r.getOrNull(6)?.toBooleanStrictOrNull() ?: false
                cosmeticFragments = (r.getOrNull(7)?.toIntOrNull() ?: 0).coerceAtLeast(0)
                chestsOpened = (r.getOrNull(8)?.toIntOrNull() ?: 0).coerceAtLeast(0)
                dryEpicPityCount = (r.getOrNull(9)?.toIntOrNull() ?: 0).coerceAtLeast(0)
                pendingChests = (r.getOrNull(10)?.toIntOrNull() ?: 0).coerceAtLeast(0)
                selectedMode = r.getOrNull(11)?.let { n -> GameMode.entries.firstOrNull { it.name == n } } ?: GameMode.Endless
                selectedRealm = r.getOrNull(12)?.let { n -> RealmTheme.entries.firstOrNull { it.name == n } } ?: RealmTheme.EnchantedForest
                selectedArchetype = r.getOrNull(13)?.let { n -> HeroArchetype.entries.firstOrNull { it.name == n } } ?: HeroArchetype.Mandirigma
                selectedHuntIndex = (r.getOrNull(14)?.toIntOrNull() ?: 0).coerceIn(0, HuntContracts.lastIndex)
                equippedWeaponSkin = r.getOrNull(15)?.let { n -> WeaponSkinId.entries.firstOrNull { it.name == n } } ?: WeaponSkinId.Default
                equippedDeathEffect = r.getOrNull(16)?.let { n -> DeathEffectId.entries.firstOrNull { it.name == n } } ?: DeathEffectId.SoulBurst
                equippedVictoryEffect = r.getOrNull(17)?.let { n -> VictoryEffectId.entries.firstOrNull { it.name == n } } ?: VictoryEffectId.DawnRays
                equippedAura = r.getOrNull(18)?.let { n -> GameAuraId.entries.firstOrNull { it.name == n } } ?: GameAuraId.None
                equippedSpecialAnim = r.getOrNull(19)?.let { n -> SpecialAnimId.entries.firstOrNull { it.name == n } } ?: SpecialAnimId.Standard
                equippedTitle = r.getOrNull(20).orEmpty()
                equippedBadge = r.getOrNull(21).orEmpty()
                dailyChallengeCompletedDay = r.getOrNull(22).orEmpty()
                dailyChallengeBestSec = (r.getOrNull(23)?.toIntOrNull() ?: 0).coerceAtLeast(0)
                selectedActiveSkill = r.getOrNull(24)?.let { n -> ActiveSkillId.entries.firstOrNull { it.name == n } } ?: selectedArchetype.defaultActive
                // Existing V2 saves allowed every skill; preserve the one they had selected.
                unlockedActiveSkills += selectedActiveSkill
                equippedActiveSkills.clear()
                equippedActiveSkills += selectedActiveSkill
            }
            "folkloreSkillSlots" -> unlockedSkillSlots = (r.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 4)
            "folkloreOwnedSkills" -> {
                unlockedActiveSkills.clear()
                r.drop(1).mapNotNull { n -> ActiveSkillId.entries.firstOrNull { it.name == n } }.forEach { unlockedActiveSkills += it }
                if (unlockedActiveSkills.isEmpty()) unlockedActiveSkills += selectedActiveSkill
            }
            "folkloreEquippedSkills" -> {
                equippedActiveSkills.clear()
                r.drop(1).mapNotNull { n -> ActiveSkillId.entries.firstOrNull { it.name == n } }
                    .filter { it in unlockedActiveSkills }.distinct().take(unlockedSkillSlots).forEach { equippedActiveSkills += it }
                if (equippedActiveSkills.isEmpty()) equippedActiveSkills += (unlockedActiveSkills.firstOrNull() ?: selectedActiveSkill)
                selectedActiveSkill = equippedActiveSkills.first()
            }
            "folkloreDiscovered" -> r.drop(1).mapNotNull { n -> EnemyType.entries.firstOrNull { it.name == n } }.forEach { discoveredEnemies += it }
            "folkloreKill" -> {
                val e = r.getOrNull(1)?.let { n -> EnemyType.entries.firstOrNull { it.name == n } }
                val c = r.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                if (e != null && c > 0) enemyKills[e] = c
            }
            "folkloreBossKill" -> {
                val e = r.getOrNull(1)?.let { n -> EnemyType.entries.firstOrNull { it.name == n } }
                val c = r.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                if (e != null && c > 0) bossDefeats[e] = c
            }
            "folkloreSkins" -> r.drop(1).filter { it in FolkloreCatalog.skinsById }.forEach { unlockedEnemySkins += it }
            "folkloreEquipSkin" -> {
                val e = r.getOrNull(1)?.let { n -> EnemyType.entries.firstOrNull { it.name == n } }
                val sId = r.getOrNull(2).orEmpty()
                if (e != null && sId in FolkloreCatalog.skinsById) equippedEnemySkins[e] = sId
            }
            "folkloreRewards" -> r.drop(1).filter { it in FolkloreCatalog.rewardsById }.forEach { unlockedRewards += it }
            "folkloreAch" -> r.drop(1).filter { id -> GameAchievementCatalog.any { it.id == id } }.forEach { unlockedGameAchievements += it }
            "folkloreCareer" -> totalSurvivalSeconds = (r.getOrNull(1)?.toIntOrNull() ?: 0).coerceAtLeast(0)
            "folkloreModeBest" -> {
                val m = r.getOrNull(1)?.let { n -> GameMode.entries.firstOrNull { it.name == n } }
                val sec = r.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                if (m != null && sec > 0) modeBestSeconds[m] = sec
            }
            "folkloreRealms" -> r.drop(1).mapNotNull { n -> RealmTheme.entries.firstOrNull { it.name == n } }.forEach { visitedRealms += it }
        }
    }
}
