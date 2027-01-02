package com.example.tamo.game

import androidx.compose.ui.graphics.Color

/**
 * Data-driven core definitions for Bukang-Liwayway: Infinite Mythical Survival.
 * Pure data models shared across engine, rendering, 3D bestiary, audio, and UI.
 */

enum class Rarity(
    val label: String,
    val dropChancePct: Float,
    val colorHex: Long,
    val fragmentValue: Int,
    val craftCost: Int
) {
    Common("COMMON", 65.0f, 0xFF9E9EA6, 5, 25),
    Uncommon("UNCOMMON", 23.0f, 0xFF34D399, 12, 55),
    Rare("RARE", 9.0f, 0xFF4FB3FF, 30, 120),
    Epic("EPIC", 2.5f, 0xFFC06EFF, 75, 260),
    Legendary("LEGENDARY", 0.5f, 0xFFFFCF4A, 200, 600);

    val color: Color get() = Color(colorHex)
}

enum class GameMode(
    val title: String,
    val subtitle: String,
    val badge: String,
    val hpMul: Float,
    val speedMul: Float,
    val spawnMul: Float,
    val rewardMul: Float,
    val luckBonus: Float
) {
    Endless(
        title = "Endless Survival",
        subtitle = "No final level. Escalating threats, random events & bosses every 5 minutes.",
        badge = "ENDLESS",
        hpMul = 1.0f,
        speedMul = 1.0f,
        spawnMul = 1.0f,
        rewardMul = 1.0f,
        luckBonus = 0f
    ),
    BossRush(
        title = "Boss Rush",
        subtitle = "Confront all 5 Mythical Bosses in succession with brief shrine recovery.",
        badge = "5 BOSSES",
        hpMul = 1.05f,
        speedMul = 1.04f,
        spawnMul = 0.55f,
        rewardMul = 1.35f,
        luckBonus = 0.15f
    ),
    MythicalHunt(
        title = "Mythical Hunt",
        subtitle = "Track down cursed elites and target creature contracts across haunted lands.",
        badge = "CONTRACTS",
        hpMul = 1.15f,
        speedMul = 1.05f,
        spawnMul = 1.10f,
        rewardMul = 1.25f,
        luckBonus = 0.12f
    ),
    DailyChallenge(
        title = "Daily Challenge",
        subtitle = "Rotating deterministic daily seed with fixed mutators and bonus chest rewards.",
        badge = "DAILY",
        hpMul = 1.20f,
        speedMul = 1.10f,
        spawnMul = 1.15f,
        rewardMul = 1.50f,
        luckBonus = 0.20f
    ),
    BloodMoon(
        title = "Blood Moon",
        subtitle = "Perpetual eclipse. Swifter, fiercer monsters with enriched drop tables.",
        badge = "CURSED",
        hpMul = 1.35f,
        speedMul = 1.18f,
        spawnMul = 1.30f,
        rewardMul = 1.75f,
        luckBonus = 0.35f
    )
}

enum class WeatherType {
    Fireflies, Mist, MonsoonRain, VolcanicEmbers, FloatingSpores, BloodMotes, Sunbeams
}

enum class RealmTheme(
    val title: String,
    val tagalog: String,
    val subtitle: String,
    val bgHex: Long,
    val tintHex: Long,
    val accentHex: Long,
    val groundPalette: List<Long>,
    val weather: WeatherType,
    val defaultBoss: EnemyType
) {
    EnchantedForest(
        title = "Enchanted Philippine Forest",
        tagalog = "Kagubatan ng Engkanto",
        subtitle = "Ancient balete roots, bamboo groves, and lantern-lit clearings.",
        bgHex = 0xFF091210,
        tintHex = 0xFF14281E,
        accentHex = 0xFF4AF2D8,
        groundPalette = listOf(0xFF13221F, 0xFF1B332A, 0xFF254736, 0xFF396646, 0xFF241D1A, 0xFF382C24, 0xFF1A2B36, 0xFF315261),
        weather = WeatherType.Fireflies,
        defaultBoss = EnemyType.Bakunawa
    ),
    AncientBarangay(
        title = "Abandoned Ancient Barangay",
        tagalog = "Sinaunang Barangay",
        subtitle = "Weathered nipa stilts, bamboo palisades, and ember-lit courtyards.",
        bgHex = 0xFF14100D,
        tintHex = 0xFF281C14,
        accentHex = 0xFFFFCF4A,
        groundPalette = listOf(0xFF1E1613, 0xFF2A201A, 0xFF3B2D23, 0xFF523E2F, 0xFF1A261E, 0xFF2D402C, 0xFF2C2A31, 0xFF484452),
        weather = WeatherType.Mist,
        defaultBoss = EnemyType.AncientAswang
    ),
    MistMountain(
        title = "Mist-Covered Mountain",
        tagalog = "Bundok Makiling",
        subtitle = "Mossy high-altitude ridges cloaked in swirling spirit fog.",
        bgHex = 0xFF0B1319,
        tintHex = 0xFF152530,
        accentHex = 0xFF7BE8B4,
        groundPalette = listOf(0xFF131F29, 0xFF1A2D38, 0xFF243E46, 0xFF365C5F, 0xFF1C2D26, 0xFF2E4A3C, 0xFF253042, 0xFF425670),
        weather = WeatherType.Mist,
        defaultBoss = EnemyType.MariaMakiling
    ),
    CursedTerraces(
        title = "Cursed Rice Terraces",
        tagalog = "Hagdang-Hagdang Palayan",
        subtitle = "Flooded stone embankments reflecting the eerie night sky.",
        bgHex = 0xFF0A1416,
        tintHex = 0xFF14262A,
        accentHex = 0xFF6CD6FF,
        groundPalette = listOf(0xFF112126, 0xFF183038, 0xFF21424A, 0xFF33636B, 0xFF1A2C21, 0xFF2C4D34, 0xFF203B52, 0xFF4D8499),
        weather = WeatherType.MonsoonRain,
        defaultBoss = EnemyType.Bakunawa
    ),
    TempleRuins(
        title = "Forgotten Temple Ruins",
        tagalog = "Guhong Dambana",
        subtitle = "Carved adobe monoliths and sacred anito braziers.",
        bgHex = 0xFF131117,
        tintHex = 0xFF231D2B,
        accentHex = 0xFFFFB84D,
        groundPalette = listOf(0xFF1A1722, 0xFF252130, 0xFF332D42, 0xFF4A425C, 0xFF1D2B24, 0xFF334D3A, 0xFF332924, 0xFF594738),
        weather = WeatherType.Sunbeams,
        defaultBoss = EnemyType.ApolakiTrial
    ),
    MoonlitMangrove(
        title = "Moonlit Mangrove Forest",
        tagalog = "Bakawan sa Gabi",
        subtitle = "Tangled tidal roots and bioluminescent marsh mist.",
        bgHex = 0xFF071314,
        tintHex = 0xFF0E2326,
        accentHex = 0xFF56F2D6,
        groundPalette = listOf(0xFF0E1D22, 0xFF142A30, 0xFF1D3B40, 0xFF2E5C61, 0xFF211A18, 0xFF382C25, 0xFF17353D, 0xFF3B7A80),
        weather = WeatherType.FloatingSpores,
        defaultBoss = EnemyType.SarimanokGuardian
    ),
    VolcanicWasteland(
        title = "Volcanic Mythical Wasteland",
        tagalog = "Lupaing Bulkan",
        subtitle = "Basalt fissures glowing with molten wrath beneath ember skies.",
        bgHex = 0xFF180A09,
        tintHex = 0xFF2B100D,
        accentHex = 0xFFFF6E38,
        groundPalette = listOf(0xFF1F1214, 0xFF2B191B, 0xFF3C2221, 0xFF54312B, 0xFF271F26, 0xFF3E323D, 0xFF8C2F1B, 0xFFFF8238),
        weather = WeatherType.VolcanicEmbers,
        defaultBoss = EnemyType.ApolakiTrial
    )
}

enum class HeroArchetype(
    val title: String,
    val role: String,
    val lore: String,
    val defaultWeapon: WeaponId,
    val defaultActive: ActiveSkillId,
    val bonusMightPct: Int,
    val bonusSpeedPct: Int,
    val bonusHp: Int,
    val bonusAreaPct: Int,
    val bonusCooldownPct: Int,
    val bonusLuckPct: Int
) {
    Mandirigma(
        title = "Mandirigma",
        role = "Blade Vanguard",
        lore = "Frontline warrior trained in rapid steel strikes and fierce counter-charges.",
        defaultWeapon = WeaponId.Bolo,
        defaultActive = ActiveSkillId.ApolakiDash,
        bonusMightPct = 10,
        bonusSpeedPct = 6,
        bonusHp = 20,
        bonusAreaPct = 8,
        bonusCooldownPct = 4,
        bonusLuckPct = 0
    ),
    Babaylan(
        title = "Babaylan",
        role = "Spirit Channeler",
        lore = "Mystic healer who summons ancestral anito spirits and sacred ward circles.",
        defaultWeapon = WeaponId.AnitoSpirit,
        defaultActive = ActiveSkillId.DiwataBlessing,
        bonusMightPct = 6,
        bonusSpeedPct = 0,
        bonusHp = 15,
        bonusAreaPct = 16,
        bonusCooldownPct = 10,
        bonusLuckPct = 8
    ),
    AgimatKeeper(
        title = "Agimat Keeper",
        role = "Relic Guardian",
        lore = "Bearer of royal talismans that orbit ceaselessly and turn away darkness.",
        defaultWeapon = WeaponId.Anting,
        defaultActive = ActiveSkillId.AgimatShield,
        bonusMightPct = 4,
        bonusSpeedPct = 4,
        bonusHp = 35,
        bonusAreaPct = 12,
        bonusCooldownPct = 6,
        bonusLuckPct = 12
    ),
    KidlatScout(
        title = "Kidlat Scout",
        role = "Storm Striker",
        lore = "Swift hunter calling sky-bolts and throwing whistling blades on the wind.",
        defaultWeapon = WeaponId.Balisong,
        defaultActive = ActiveSkillId.BakunawaWrath,
        bonusMightPct = 8,
        bonusSpeedPct = 14,
        bonusHp = 0,
        bonusAreaPct = 6,
        bonusCooldownPct = 8,
        bonusLuckPct = 6
    ),
    ApolakiFlame(
        title = "Anak ng Araw",
        role = "Solar Pyromancer",
        lore = "Wields ancestral hearthfire and sacred salt against cursed beasts.",
        defaultWeapon = WeaponId.AncestralFlame,
        defaultActive = ActiveSkillId.AnitoSurge,
        bonusMightPct = 12,
        bonusSpeedPct = 4,
        bonusHp = 10,
        bonusAreaPct = 12,
        bonusCooldownPct = 5,
        bonusLuckPct = 5
    )
}

enum class PassiveId(val title: String, val blurb: String, val maxLevel: Int = 5) {
    Lakas("Lakas", "+15% damage per level"),
    Bilis("Bilis", "+10% move speed per level"),
    Buhay("Buhay", "+20 max HP & regen per level"),
    Kamay("Mabilis na Kamay", "-8% cooldowns per level"),
    Mata("Mata ng Diwata", "+20% area & duration per level"),
    Kambal("Kambal-Diwa", "+1 extra projectile per level", maxLevel = 2),
    Batobalani("Batobalani", "+35% pickup magnet range per level"),
    Kalasag("Kalasag", "-6% incoming damage & +10 armor HP per level"),
    Sigla("Sigla ng Tapang", "+8% crit chance & +20% crit power per level"),
    Aral("Karunungan", "+12% XP & +10% luck per level")
}

enum class WeaponId(
    val title: String,
    val evolvedTitle: String,
    val blurb: String,
    val evolveBlurb: String,
    val partner: PassiveId,
    val strength: String,
    val weakness: String
) {
    Asin("Asin", "Banal na Asin", "Hurls salt at the nearest creature.", "Holy salt: pierces & fires rapid bursts.", PassiveId.Lakas, "Quick homing shots", "Low impact per hit"),
    Anting("Anting-Anting", "Agimat ng Hari", "Amulets orbit and burn foes.", "More amulets, permanent wide orbit.", PassiveId.Mata, "Reliable close defense", "Cannot reach distant foes"),
    Bolo("Itak", "Itak ng Lakan", "Slashes in the direction you face.", "Twin blood-moon slashes, wide reach.", PassiveId.Kamay, "Strong front arc", "Needs good facing"),
    Bawang("Bawang", "Bawang ng Babaylan", "Garlic ward repels & damages foes.", "Huge blessed ward that steals life.", PassiveId.Buhay, "Excellent crowd control", "Short range, slow boss damage"),
    Kidlat("Kidlat", "Kidlat ni Bathala", "Lightning strikes random foes.", "Chain storm bolts with wide shock.", PassiveId.Bilis, "Huge burst and splash", "Slow, less predictable strikes"),
    Balisong("Balisong", "Balisong ng Kidlat", "Fires piercing blades where you face.", "Endless high-speed blade stream.", PassiveId.Kambal, "Fast piercing stream", "Narrow line of fire"),
    Tubig("Banal na Tubig", "Bukal ng Buhay", "Tosses flasks into burning puddles.", "Huge sacred pools that scorch.", PassiveId.Batobalani, "Controls space with pools", "Slow setup and travel"),
    AnitoSpirit("Anito Spirit", "Bathala's Legion", "Summons spirits that home in on nearby monsters.", "Twin golden spirit guardians pierce crowds.", PassiveId.Aral, "Tracks nearby targets", "Low burst against one foe"),
    AncestralFlame("Ancestral Flame", "Apolaki's Inferno", "Launches fire-bolts that ignite lingering embers.", "Solar fireballs erupt into scorching rings.", PassiveId.Sigla, "Burn spreads over time", "Needs time to reach full damage"),
    Sumpit("Kawayan Sumpit", "Sumpit ng Kamandag", "Fires toxic darts that weaken & slow enemies.", "Volley of venom darts explodes in toxic mist.", PassiveId.Kalasag, "Poison and slow pressure", "Small darts have little splash"),
    Sibat("Sibat", "Sibat ni Lapu-Lapu", "Pierces lines of foes with long-reach spear thrusts.", "Radiant war-spears launch forward with shockwaves.", PassiveId.Lakas, "Long, piercing thrust", "Directional and deliberate"),
    Kampilan("Kampilan", "Kampilan ng Mandirigma", "A heavy kampilan cleaves a broad arc in front of you.", "A golden war-cleave sweeps through a wider arc.", PassiveId.Kamay, "Massive close-range cleave", "Slow recovery; enemies can flank you"),
    Pana("Busog at Pana", "Pana ng Lawin", "Fires a focused arrow straight ahead with long reach.", "A hawk-feather volley pierces a line of foes.", PassiveId.Mata, "Long range and high single-hit damage", "Narrow aim; weak against surrounding crowds"),
    Latigo("Latigo", "Latigo ng Bagyo", "Snaps a long lash through foes ahead, slowing their approach.", "A storm-lash whips a wider arc and holds foes back longer.", PassiveId.Kamay, "Fast, wide control and a strong slow", "Light damage against bosses"),
    Kalasag("Kalasag", "Kalasag ni Lapu-Lapu", "Bashes nearby foes and periodically guards against a hit.", "A broad spirit guard blocks more damage and blasts nearby foes.", PassiveId.Kalasag, "Adds defense and close-range knockback", "Short reach; guard has a recovery window")
}

enum class ActiveSkillId(
    val title: String,
    val cooldownSec: Float,
    val costCoins: Int,
    val blurb: String
) {
    AgimatShield("Agimat Barrier", 16f, 260, "Grants a 35 HP spirit shield for 6s and blasts enemies when broken."),
    BakunawaWrath("Bakunawa's Wrath", 18f, 420, "Unleashes a massive crimson-gold shockwave dealing heavy AoE damage."),
    DiwataBlessing("Diwata Blessing", 20f, 340, "Restores 35% max HP, purifies curses, and boosts regen briefly."),
    AnitoSurge("Anito Surge", 17f, 300, "Summons 8 homing ancestral spirits to hunt enemies around you."),
    ApolakiDash("Solar Dash", 10f, 220, "Bursts forward invulnerably, leaving a scorching trail of solar fire.")
}

data class SynergyDef(
    val id: String,
    val title: String,
    val weaponA: WeaponId,
    val weaponB: WeaponId,
    val effectBlurb: String
)

val WeaponSynergies = listOf(
    SynergyDef("syn_albularyo", "Albularyo Rite", WeaponId.Bawang, WeaponId.Tubig, "+25% AoE & sacred pools heal 2 HP/s"),
    SynergyDef("syn_tempest", "Tempest Steel", WeaponId.Kidlat, WeaponId.Balisong, "Balisong crits trigger mini lightning sparks"),
    SynergyDef("syn_hearth", "Sacred Hearth", WeaponId.AncestralFlame, WeaponId.Asin, "+25% burn damage & salt bursts ignite foes"),
    SynergyDef("syn_pantheon", "Anito Guardians", WeaponId.AnitoSpirit, WeaponId.Anting, "+2 extra spirit bolts per volley"),
    SynergyDef("syn_vanguard", "Lakan Vanguard", WeaponId.Bolo, WeaponId.Sibat, "+25% melee knockback & crit chance"),
    SynergyDef("syn_hunter", "Shadow Bane", WeaponId.Sumpit, WeaponId.Asin, "Poisoned enemies take +20% bonus damage"),
    SynergyDef("syn_hawk", "Hawk's Mark", WeaponId.Pana, WeaponId.Sumpit, "Pana arrows pierce one extra foe and hit poisoned targets harder"),
    SynergyDef("syn_babaylan", "Babaylan's Guard", WeaponId.Kampilan, WeaponId.Bawang, "Kampilan cleaves gain +25% knockback"),
    SynergyDef("syn_lapu", "Lapu-Lapu Formation", WeaponId.Kalasag, WeaponId.Sibat, "Kalasag guards block more; Sibat thrusts shove farther")
)

enum class EnemyCategory(val label: String) {
    Common("Common"),
    Uncommon("Uncommon"),
    Rare("Rare"),
    Boss("Major Boss")
}

enum class EnemyType(
    val title: String,
    val lore: String,
    val habitat: String,
    val category: EnemyCategory,
    val hp: Float,
    val speed: Float,
    val damage: Float,
    val radius: Float,
    val xp: Int,
    val unlockSec: Float,
    val weight: Int,
    val ranged: Boolean = false,
    val boss: Boolean = false,
    val eliteTitle: String = ""
) {
    // Common Philippine Mythology Roster
    Tiyanak(
        "Tiyanak",
        "Shapeshifting forest imp whose infant cries lure travelers into frantic ambush.",
        "Enchanted Forest & Mangrove",
        EnemyCategory.Common, 10f, 68f, 5f, 7f, 1, 0f, 12,
        eliteTitle = "Feral Tiyanak"
    ),
    Duwende(
        "Duwende",
        "Mischievous mound spirits emerging in coordinated packs to overwhelm intruders.",
        "Ancient Barangay & Terraces",
        EnemyCategory.Common, 8f, 52f, 4f, 6.5f, 1, 0f, 11,
        eliteTitle = "Elder Duwende"
    ),
    Nuno(
        "Nuno sa Punso",
        "Ancient anthill spirit that erupts jagged earthen spikes beneath careless feet.",
        "Terraces & Forest Mounds",
        EnemyCategory.Common, 19f, 32f, 6f, 9f, 2, 25f, 8,
        eliteTitle = "Shadow Nuno"
    ),
    MangkukulamFamiliar(
        "Mangkukulam's Familiar",
        "Hex-bound familiar conjured from dark thread and ember to hurl curse bolts.",
        "Abandoned Barangay & Ruins",
        EnemyCategory.Common, 16f, 36f, 6f, 8.5f, 2, 45f, 7, ranged = true,
        eliteTitle = "Hexed Familiar"
    ),
    Bungisngis(
        "Bungisngis",
        "One-eyed laughing giant whose boisterous roar precedes a relentless bull charge.",
        "Forest Clearings & Wasteland",
        EnemyCategory.Common, 34f, 42f, 10f, 12.5f, 3, 75f, 6,
        eliteTitle = "Frenzied Bungisngis"
    ),

    // Uncommon Philippine Mythology Roster
    Tikbalang(
        "Tikbalang",
        "Towering horse-headed trickster charging along moonlit trails with thunderous hooves.",
        "Mist Mountain & Forest",
        EnemyCategory.Uncommon, 58f, 72f, 12f, 13f, 4, 110f, 5,
        eliteTitle = "Corrupted Tikbalang"
    ),
    Kapre(
        "Kapre",
        "Massive balete-tree giant shrouded in glowing tabako smoke and heavy earth slams.",
        "Ancient Balete Groves",
        EnemyCategory.Uncommon, 155f, 28f, 17f, 19f, 7, 150f, 4,
        eliteTitle = "Ancient Kapre"
    ),
    Manananggal(
        "Manananggal",
        "Winged severed torso soaring overhead to swoop and spit venomous blood.",
        "Moonlit Skies & Mangrove",
        EnemyCategory.Uncommon, 34f, 54f, 9f, 10.5f, 3, 95f, 6, ranged = true,
        eliteTitle = "Blood Moon Manananggal"
    ),
    Sigbin(
        "Sigbin",
        "Unusual horn-crowned shadow beast moving in erratic reverse zig-zags before lunging.",
        "Ruins & Night Trails",
        EnemyCategory.Uncommon, 64f, 66f, 11f, 13f, 5, 135f, 4,
        eliteTitle = "Alpha Sigbin"
    ),
    Batibat(
        "Batibat",
        "Nightmare-weaving tree demon projecting suffocating sleep miasma fields.",
        "Forest & Abandoned Barangay",
        EnemyCategory.Uncommon, 85f, 33f, 12f, 14.5f, 6, 175f, 3,
        eliteTitle = "Nightmare Batibat"
    ),

    // Rare Philippine Mythology Roster
    Aswang(
        "Aswang",
        "Cunning shapeshifter flickering sideways to deceive hunters before striking.",
        "All Haunted Realms",
        EnemyCategory.Rare, 74f, 62f, 13f, 11f, 6, 195f, 4,
        eliteTitle = "Cursed Aswang"
    ),
    Balbal(
        "Balbal",
        "Relentless undead prowler entering blood-frenzy lunges as battle intensifies.",
        "Ruins & Ancient Barangay",
        EnemyCategory.Rare, 95f, 64f, 14f, 12f, 7, 225f, 3,
        eliteTitle = "Ravenous Balbal"
    ),
    Berbalang(
        "Berbalang",
        "Astral vampire-ghoul that teleports onto flanking sigils to ambush prey.",
        "Mist Mountain & Temple Ruins",
        EnemyCategory.Rare, 88f, 48f, 15f, 11.5f, 8, 250f, 3,
        eliteTitle = "Phantom Berbalang"
    ),

    // Legacy / Regional Mythical Threats (preserved for compatibility & variety)
    Engkanto(
        "Engkanto",
        "Radiant forest noble wielding arcane jade bolts from enchanted clearings.",
        "Enchanted Forest",
        EnemyCategory.Uncommon, 38f, 36f, 8f, 10f, 3, 140f, 3, ranged = true,
        eliteTitle = "Arch-Engkanto"
    ),
    Sarangay(
        "Sarangay",
        "Bull-headed titan guardian defending sacred relics with devastating horn charges.",
        "Temple Ruins",
        EnemyCategory.Rare, 220f, 54f, 16f, 20f, 15, Float.MAX_VALUE, 0,
        eliteTitle = "Sarangay Titan"
    ),
    Berberoka(
        "Berberoka",
        "Ancient swamp giant of cursed waters who crushes prey with titanic strength.",
        "Moonlit Mangrove",
        EnemyCategory.Rare, 310f, 40f, 18f, 22f, 20, Float.MAX_VALUE, 0,
        eliteTitle = "Berberoka Leviathan"
    ),

    // 5 Major Bosses
    Bakunawa(
        "Bakunawa",
        "Enormous sea serpent dragon rising from the abyss to devour the seventh moon.",
        "Moonlit Skies & Abyssal Waters",
        EnemyCategory.Boss, 2600f, 36f, 26f, 42f, 70, Float.MAX_VALUE, 0, boss = true,
        eliteTitle = "Moon-Eater"
    ),
    MariaMakiling(
        "Maria Makiling",
        "Sovereign mountain guardian summoning living thorn snares, spirit wisps, and blossom gales.",
        "Bundok Makiling Summit",
        EnemyCategory.Boss, 3100f, 34f, 24f, 38f, 85, Float.MAX_VALUE, 0, boss = true,
        eliteTitle = "Mountain Guardian"
    ),
    SarimanokGuardian(
        "Sarimanok Guardian",
        "Mythical iridescent sky-bird carving flaming dive lanes and radiant feather tempests.",
        "Celestial Mangrove & Peaks",
        EnemyCategory.Boss, 3400f, 46f, 27f, 40f, 95, Float.MAX_VALUE, 0, boss = true,
        eliteTitle = "Sky Sovereign"
    ),
    ApolakiTrial(
        "Apolaki's Trial",
        "Solar war god avatar unleashing rotating sunbeams, fiery spear thrusts, and solar flares.",
        "Temple Ruins & Volcanic Wastes",
        EnemyCategory.Boss, 3900f, 40f, 30f, 40f, 110, Float.MAX_VALUE, 0, boss = true,
        eliteTitle = "Solar Warlord"
    ),
    AncientAswang(
        "The Ancient Aswang",
        "Primordial shapeshifter cycling through feral beast, winged terror, and shadow phantom phases.",
        "Blood Eclipse Shroud",
        EnemyCategory.Boss, 4300f, 44f, 31f, 42f, 130, Float.MAX_VALUE, 0, boss = true,
        eliteTitle = "Eclipse Horror"
    );

    companion object {
        val majorBosses: List<EnemyType> = entries.filter { it.boss }
        val nonBossCreatures: List<EnemyType> = entries.filter { !it.boss }
        val showcaseElites: List<EnemyType> = listOf(Tikbalang, Kapre, Manananggal, Aswang, Nuno)
    }
}

enum class WorldEventType(
    val title: String,
    val banner: String,
    val durationSec: Float
) {
    BloodMoon("Blood Moon", "EVENT · BLOOD MOON RISES (+LOOT LUCK, FIERCER FOES)", 28f),
    BaleteMist("Balete Fog", "EVENT · BALETE MIST DESCENDS (AMBUSHERS NEAR)", 24f),
    MonsoonStorm("Bagyo Storm", "EVENT · MONSOON LIGHTNING STRIKES THE FIELD", 22f),
    VolcanicAsh("Bulkan Ashfall", "EVENT · VOLCANIC FISSURES ERUPT", 22f),
    SpiritTide("Spirit Tide", "EVENT · ENCIRCLING HORDE CONVERGES!", 18f),
    DiwataBreeze("Diwata Blessing", "EVENT · DIWATA BREEZE HEALS & RICHES BLOOM", 20f)
}

enum class WeaponSkinId(
    val title: String,
    val rarity: Rarity,
    val blurb: String,
    val tintHex: Long,
    val trailHex: Long
) {
    Default("Forged Steel", Rarity.Common, "Traditional blessed iron and wood.", 0xFFFFFFFF, 0xFFEAF4FF),
    JadeSalt("Jade Spirit", Rarity.Uncommon, "Emerald diwa-infused edges and cyan arcs.", 0xFF4AF2D8, 0xFF4AF2D8),
    CrimsonEclipse("Blood Moon", Rarity.Rare, "Crimson eclipse steel leaving dark-red sparks.", 0xFFFF4B5C, 0xFFD71921),
    ObsidianHex("Shadow Obsidian", Rarity.Epic, "Violet cursed obsidian gleaming in mist.", 0xFFC06EFF, 0xFFA855F7),
    BathalaGold("Bathala Sovereign", Rarity.Legendary, "Radiant solar-gold relics with heavenly trails.", 0xFFFFCF4A, 0xFFFFF3B0)
}

enum class DeathEffectId(val title: String, val rarity: Rarity, val blurb: String) {
    SoulBurst("Spirit Puff", Rarity.Common, "Standard violet-crimson soul dispersion."),
    BambooAsh("Emerald Mist", Rarity.Uncommon, "Cool forest embers swirling upward."),
    CrimsonShatter("Crimson Shatter", Rarity.Rare, "Sharp blood-moon shard bursts on kill."),
    GoldenPetals("Diwata Petals", Rarity.Epic, "Drifting golden-pink blossom petals on defeat."),
    EclipseSupernova("Eclipse Nova", Rarity.Legendary, "Radiant dual-ring celestial starburst.")
}

enum class VictoryEffectId(val title: String, val rarity: Rarity, val blurb: String) {
    DawnRays("Morning Dawn", Rarity.Common, "Golden sunrise rays breaking the night."),
    DiwaHalo("Diwa Halo", Rarity.Uncommon, "Cyan spirit rings crowning victory."),
    SarimanokPlume("Sarimanok Plume", Rarity.Rare, "Iridescent rainbow sparks celebrate triumph."),
    ApolakiCrown("Apolaki Crown", Rarity.Epic, "Solar flares radiating from the hero."),
    BathalaAscension("Bathala Ascension", Rarity.Legendary, "Full golden eclipse sigils & starbursts.")
}

enum class GameAuraId(val title: String, val rarity: Rarity, val blurb: String, val colorHex: Long) {
    None("No Aura", Rarity.Common, "Clean silhouette.", 0x00000000),
    DiwaMist("Diwa Mist", Rarity.Uncommon, "Soft turquoise spirit motes circling feet.", 0xFF4AF2D8),
    AgimatHalo("Agimat Rune", Rarity.Rare, "Rotating ancient protective talisman ring.", 0xFF4FB3FF),
    BakunawaEmber("Dragon Ember", Rarity.Epic, "Rising crimson & violet dragon embers.", 0xFFC06EFF),
    ApolakiCorona("Solar Corona", Rarity.Legendary, "Blazing golden sun-ring pulsing with light.", 0xFFFFCF4A)
}

enum class SpecialAnimId(val title: String, val rarity: Rarity, val blurb: String) {
    Standard("Swift Ready", Rarity.Common, "Crisp arrival and chest opening."),
    ShadowStep("Shadow Step", Rarity.Uncommon, "Leaves trailing shadow afterimages when dashing."),
    DiwataFloat("Diwata Levitation", Rarity.Rare, "Subtle glowing footsteps and soft float pulse."),
    SolarEntrance("Solar Ignition", Rarity.Epic, "Dramatic golden burst on run start & level-up."),
    CelestialHerald("Celestial Herald", Rarity.Legendary, "Golden lightning & eclipse rings on every major event.")
}

enum class RewardCategory(val label: String) {
    EnemySkin("Enemy Appearance"),
    HeroCosmetic("Companion Cosmetic"),
    WeaponSkin("Weapon Skin"),
    DeathEffect("Death Effect"),
    VictoryEffect("Victory Effect"),
    PlayerAura("Player Aura"),
    Badge("Profile Badge"),
    Title("Hero Title"),
    SpecialAnimation("Special Animation")
}

data class EnemySkinDef(
    val id: String,
    val enemy: EnemyType,
    val title: String,
    val rarity: Rarity,
    val lore: String,
    val unlockHint: String,
    val primaryTintHex: Long,
    val accentHex: Long,
    val hornOrWingStyle: Int = 0, // 0 base, 1 cursed/shadow, 2 golden/celestial
    val hasParticles: Boolean = false,
    val killTarget: Int = 0
)

data class RewardItemDef(
    val id: String,
    val title: String,
    val category: RewardCategory,
    val rarity: Rarity,
    val description: String,
    val enemySkinId: String? = null,
    val weaponSkin: WeaponSkinId? = null,
    val deathEffect: DeathEffectId? = null,
    val victoryEffect: VictoryEffectId? = null,
    val aura: GameAuraId? = null,
    val specialAnim: SpecialAnimId? = null,
    val badgeTitle: String? = null,
    val playerTitle: String? = null,
    val tamoCosmeticId: String? = null
)

data class HuntContract(
    val id: String,
    val title: String,
    val targetEnemy: EnemyType,
    val targetKills: Int,
    val targetElites: Int,
    val bossTarget: EnemyType,
    val rewardFragments: Int,
    val rewardCoins: Int
)

val HuntContracts: List<HuntContract> = listOf(
    HuntContract("hunt_tiyanak", "Lullaby of Woods", EnemyType.Tiyanak, 45, 2, EnemyType.MariaMakiling, 40, 120),
    HuntContract("hunt_tikbalang", "Phantom Stampede", EnemyType.Tikbalang, 30, 3, EnemyType.ApolakiTrial, 55, 160),
    HuntContract("hunt_mana", "Severed Moon", EnemyType.Manananggal, 35, 3, EnemyType.SarimanokGuardian, 65, 180),
    HuntContract("hunt_aswang", "Eclipse Bloodline", EnemyType.Aswang, 25, 3, EnemyType.AncientAswang, 80, 220),
    HuntContract("hunt_nuno", "Awakened Mounds", EnemyType.Nuno, 40, 3, EnemyType.Bakunawa, 75, 200)
)
