package com.example.tamo.game

import kotlin.math.*
import kotlin.random.Random

/**
 * "Bukang-Liwayway: Infinite Mythical Survival" pure-Kotlin simulation engine.
 * Zero Compose dependencies for deterministic unit testing and KMP parity.
 */

class Enemy(
    var type: EnemyType = EnemyType.Tiyanak,
    var x: Float = 0f,
    var y: Float = 0f,
    hpMul: Float = 1f,
    var elite: Boolean = false,
    var skin: EnemySkinDef? = null
) {
    var hp = type.hp * hpMul * (if (elite) 5.5f else 1f)
    var maxHp = hp
    var radius = type.radius * (if (elite) 1.38f else 1f)
    var flash = 0f
    var hitSquash = 0f
    var orbitCd = 0f
    var auraCd = 0f
    var poolCd = 0f
    var mistCd = 0f
    var burnTimer = 0f
    var burnDps = 0f
    var burnSource: WeaponId = WeaponId.AncestralFlame
    var poisonTimer = 0f
    var poisonDps = 0f
    var slowTimer = 0f
    var shootCd = 2f
    var actionCd = 3.2f
    var chargeTelegraph = 0f
    var chargeActive = 0f
    var chargeVx = 0f
    var chargeVy = 0f
    var teleportTelegraph = 0f
    var teleportX = 0f
    var teleportY = 0f
    var teleportSettle = 0f
    var phase = 0f
    var facingLeft = false
    var dead = false
    var knockX = 0f
    var knockY = 0f
    var bossPhase = 1 // 0 = Intro, 1 = P1, 2 = P2, 3 = P3
    var bossIntroTimer = 0f
    var packAngle = 0f

    fun reset(type: EnemyType, x: Float, y: Float, hpMul: Float, elite: Boolean, skin: EnemySkinDef?, rng: Random) {
        this.type = type
        this.x = x
        this.y = y
        this.elite = elite
        this.skin = skin
        val eMul = if (elite && !type.boss) 5.5f else 1f
        this.hp = type.hp * hpMul * eMul
        this.maxHp = this.hp
        this.radius = type.radius * (if (elite && !type.boss) 1.38f else 1f)
        this.flash = 0f
        this.hitSquash = 0f
        this.orbitCd = 0f
        this.auraCd = 0f
        this.poolCd = 0f
        this.mistCd = 0f
        this.burnTimer = 0f
        this.burnDps = 0f
        this.burnSource = WeaponId.AncestralFlame
        this.poisonTimer = 0f
        this.poisonDps = 0f
        this.slowTimer = 0f
        this.shootCd = 1.6f + rng.nextFloat() * 1.8f
        this.actionCd = if (type.boss) 1.6f else 2.6f + rng.nextFloat() * 1.6f
        this.chargeTelegraph = 0f
        this.chargeActive = 0f
        this.chargeVx = 0f
        this.chargeVy = 0f
        this.teleportTelegraph = 0f
        this.teleportX = x
        this.teleportY = y
        this.teleportSettle = 0f
        this.phase = rng.nextFloat() * 6.283f
        this.facingLeft = false
        this.dead = false
        this.knockX = 0f
        this.knockY = 0f
        this.bossPhase = if (type.boss) 0 else 1
        this.bossIntroTimer = if (type.boss) 1.2f else 0f
        this.packAngle = rng.nextFloat() * 6.283f
    }
}

/** Incoming damage rises through a run, while boss phase and Boss Rush order add readable tiers. */
internal fun progressiveIncomingDamageScale(timeSeconds: Float, modeHpMultiplier: Float): Float =
    (0.65f + timeSeconds.coerceAtLeast(0f) / 60f * 0.12f) * modeHpMultiplier

internal fun bossAttackDamageMultiplier(phase: Int, bossRushRank: Int = 0): Float {
    val phaseScale = when (phase) {
        2 -> 1.20f
        3 -> 1.32f
        else -> 1.08f
    }
    return phaseScale * (1f + 0.04f * bossRushRank.coerceIn(0, 4))
}

/** Telegraphed danger circle before a boss/kapre/storm strike erupts. */
class BossStrike(
    var x: Float = 0f,
    var y: Float = 0f,
    var radius: Float = 40f,
    var damage: Float = 15f,
    var timer: Float = 1f,
    var maxTimer: Float = 1f,
    var hurtsEnemies: Boolean = false,
    var bossOwned: Boolean = false
)

/** Telegraphed beam or dive lane before firing. */
class BossBeam(
    var x1: Float = 0f,
    var y1: Float = 0f,
    var x2: Float = 0f,
    var y2: Float = 0f,
    var width: Float = 22f,
    var damage: Float = 24f,
    var timer: Float = 1.1f,
    var maxTimer: Float = 1.1f,
    var activeTimer: Float = 0.25f,
    var kind: Int = 0, // 0 = solar sunbeam, 1 = sarimanok dive lane
    var bossOwned: Boolean = false
)

/** Persistent enemy ground hazard: kind 0 = Nuno earth spike, 1 = Batibat nightmare miasma, 2 = Makiling thorn snare, 3 = Volcanic fissure */
class GroundHazard(
    var kind: Int = 0,
    var x: Float = 0f,
    var y: Float = 0f,
    var radius: Float = 32f,
    var damage: Float = 6f,
    var telegraph: Float = 0.8f,
    var life: Float = 4.0f,
    var maxLife: Float = 4.0f,
    var tickCd: Float = 0f
)

/** Breakable world clay jar (Banga). */
class WorldProp(var x: Float, var y: Float, var dead: Boolean = false)

/** Thrown sacred water flask arcing through the air before shattering into a pool. */
class WaterFlask(
    val startX: Float, val startY: Float, val targetX: Float, val targetY: Float,
    val radius: Float, val damage: Float, val poolDur: Float, val evolved: Boolean,
    var progress: Float = 0f
)

/** Lingering sacred water / solar ember zone on the ground: kind 0 = Tubig, 1 = Ancestral Flame ember */
class WaterPool(
    var x: Float, var y: Float, val radius: Float, val damage: Float,
    var life: Float, val maxLife: Float, val evolved: Boolean, val kind: Int = 0
)

/** Lingering ground scorch/crack/ash decal. kind: 0 = scorch, 1 = boss crack, 2 = ash ring */
class Decal(val kind: Int, val x: Float, val y: Float, val radius: Float, var life: Float, val maxLife: Float)

class DamagePopup(
    var x: Float = 0f, var y: Float = 0f, var value: Int = 0, var critical: Boolean = false,
    var vx: Float = 0f, var vy: Float = -36f, var life: Float = 0.58f, var isHeal: Boolean = false
)

/**
 * Projectiles:
 * kind:
 *  0 = salt
 *  1 = enemy hex/spirit bolt
 *  2 = balisong
 *  3 = boss blood-moon / solar orb
 *  4 = anito spirit homing bolt
 *  5 = ancestral flame bolt
 *  6 = sumpit poison dart
 *  7 = sibat piercing spear
 */
class Projectile(
    var x: Float = 0f, var y: Float = 0f, var vx: Float = 0f, var vy: Float = 0f,
    var damage: Float = 0f, var life: Float = 1f, var pierce: Int = 1, var kind: Int = 0,
    var source: WeaponId? = null, var homing: Boolean = false, var evolved: Boolean = false
) {
    val hit = HashSet<Enemy>()
    fun reset(
        x: Float, y: Float, vx: Float, vy: Float, damage: Float, life: Float,
        pierce: Int, kind: Int, source: WeaponId?, homing: Boolean = false, evolved: Boolean = false
    ) {
        this.x = x; this.y = y; this.vx = vx; this.vy = vy
        this.damage = damage; this.life = life; this.pierce = pierce; this.kind = kind
        this.source = source; this.homing = homing; this.evolved = evolved
        this.hit.clear()
    }
}

/** kind: 0 = diwa XP, 1 = coin, 2 = suman heal, 3 = chest, 4 = magnet, 5 = rosary purify, 6 = freeze clock, 7 = cosmetic fragment */
class Pickup(var x: Float = 0f, var y: Float = 0f, var kind: Int = 0, var value: Int = 1, var tier: Rarity = Rarity.Common) {
    var pulled = false
    var pullDelay = 0.10f
    fun reset(x: Float, y: Float, kind: Int, value: Int, tier: Rarity = Rarity.Common) {
        this.x = x; this.y = y; this.kind = kind; this.value = value; this.tier = tier
        this.pulled = false; this.pullDelay = 0.10f
    }
}

/**
 * Visual effects:
 * kind:
 *  0 = slash arc
 *  1 = lightning bolt
 *  2 = shock ring
 *  3 = hit spark
 *  4 = rosary flash
 *  5 = revival burst
 *  6 = boss slam
 *  7 = enemy death puff
 *  8 = directional impact spark
 *  9 = sibat spear thrust line
 * 10 = berbalang teleport puff
 * 11 = active skill nova
 */
class Fx(
    var kind: Int = 0, var x: Float = 0f, var y: Float = 0f,
    var x2: Float = 0f, var y2: Float = 0f, var maxLife: Float = 0.25f,
    var size: Float = 16f, var colorHint: Long = 0L, var evolved: Boolean = false
) {
    var life = maxLife
    fun reset(kind: Int, x: Float, y: Float, x2: Float, y2: Float, maxLife: Float, size: Float, colorHint: Long = 0L, evolved: Boolean = false) {
        this.kind = kind; this.x = x; this.y = y; this.x2 = x2; this.y2 = y2
        this.maxLife = maxLife; this.life = maxLife; this.size = size; this.colorHint = colorHint; this.evolved = evolved
    }
}

class Upgrade(
    val id: String,
    val title: String,
    val detail: String,
    val weapon: WeaponId?,
    val passive: PassiveId?,
    val kind: Int, // 0 new weapon, 1 weapon level, 2 new passive, 3 passive level, 4 heal, 5 coins, 6 evolve
    val levelsGain: Int = 1,
    val rarity: Rarity = Rarity.Common,
    val bonusCoins: Int = 0,
    val bonusHeal: Float = 0f
)

class HeroStats(
    val appLevel: Int,
    val strength: Int,
    val agility: Int,
    val speed: Int,
    val health: Int,
    val startWeapon: WeaponId = WeaponId.Asin,
    val bonusMightPct: Int = 0,
    val bonusSpeedPct: Int = 0,
    val bonusHp: Int = 0,
    val bonusMagnetPct: Int = 0,
    val bonusLuckPct: Int = 0,
    val revivals: Int = 0,
    val archetype: HeroArchetype = HeroArchetype.Mandirigma,
    val activeSkill: ActiveSkillId = archetype.defaultActive,
    val activeSkills: List<ActiveSkillId> = listOf(activeSkill)
)

enum class RunState { Playing, LevelUp, Chest, Won, Lost }

data class RunConfig(
    val mode: GameMode = GameMode.Endless,
    val realm: RealmTheme = RealmTheme.EnchantedForest,
    val contract: HuntContract = HuntContracts.first(),
    val equippedEnemySkins: Map<EnemyType, EnemySkinDef> = emptyMap(),
    val weaponSkin: WeaponSkinId = WeaponSkinId.Default,
    val deathEffect: DeathEffectId = DeathEffectId.SoulBurst,
    val victoryEffect: VictoryEffectId = VictoryEffectId.DawnRays,
    val aura: GameAuraId = GameAuraId.None,
    val specialAnim: SpecialAnimId = SpecialAnimId.Standard,
    val dayKey: String = ""
)

class FolkloreEngine(
    val hero: HeroStats,
    seed: Int = Random.nextInt(),
    val config: RunConfig = RunConfig()
) {
    companion object {
        const val WIN_SECONDS = 480f // Dawn milestone marker in Endless; BossRush/Daily/Hunt use mode goals
        const val BOSS_SECONDS = 300f
        const val MAX_ENEMIES = 160
        const val MAX_WEAPONS = 6
        const val MAX_PASSIVES = 6
        const val MAX_LEVEL = 5
        const val SPAWN_RADIUS = 330f
        const val MINIBOSS_SIGBIN_LEVEL = 4
        const val MINIBOSS_SARANGAY_LEVEL = 7
        const val MINIBOSS_BERBEROKA_LEVEL = 10
        const val MINIBOSS_TWIN_LEVEL = 13
        const val FIXED_DT = 1f / 60f
        const val MAX_SUBSTEPS = 4
        private const val GRID_BUCKETS = 256
        private const val CELL_SIZE = 44f

        /**
         * Progressive XP required to advance from [level] to `[level] + 1`:
         * - Lv 1–5 (Opening): brisk early build setup without instant spam (12 -> 53 XP).
         * - Lv 6–12 (Mid): steady quadratic climb (65 -> 151 XP).
         * - Lv 13–24 (Late): steeper multi-hundred ramp (170 -> 683 XP).
         * - Lv 25+ (Endless): steep apex escalation (763 -> 5,400+ XP) so high levels feel earned.
         */
        fun xpRequiredForLevel(level: Int): Int {
            val safe = level.coerceAtLeast(1)
            val k = safe - 1
            val base = 12 + k * 9
            val midQuad = (k * k) / 3
            val lateRamp = if (safe > 12) (safe - 12) * (safe - 12) * 2 else 0
            val apexRamp = if (safe > 24) (safe - 24) * (safe - 24) * 5 else 0
            return base + midQuad + lateRamp + apexRamp
        }
    }

    private val rng = Random(seed)
    private val spawnRng = Random(seed xor 0x51A7BEEF.toInt())
    private val lootRng = Random(seed xor 0x9E3779B9.toInt())
    private val dayHash = config.dayKey.hashCode() and 0x7FFFFFFF

    // Object Pools to avoid GC pressure during 30+ minute runs
    private val enemyPool = ArrayDeque<Enemy>(64)
    private val projPool = ArrayDeque<Projectile>(96)
    private val pickupPool = ArrayDeque<Pickup>(128)
    private val fxPool = ArrayDeque<Fx>(96)
    private val popupPool = ArrayDeque<DamagePopup>(32)

    // Reusable spatial-hash & nearest-target scratch buffers (zero per-frame heap allocation)
    private val cellHeads = IntArray(GRID_BUCKETS)
    private var nextInCell = IntArray(256)
    private val nearestScratch = ArrayList<Enemy>(48)
    private val nearestDistScratch = ArrayList<Float>(48)
    private val queuedChests = ArrayDeque<Pair<Int, Rarity>>()

    var state = RunState.Playing; private set
    var revision = 0L; private set
    var time = 0f; private set
    var px = 0f; private set
    var py = 0f; private set
    var faceX = 1f; private set
    var faceY = 0f; private set
    var moveInX = 0f
    var moveInY = 0f
    var assistEnabled = true
    var showDamageNumbers = true
    var floatingPopupsEnabled = true
    var viewHalfW = 210f
    var viewHalfH = 400f
    var hudTopInset = 110f

    val dailyMutatorIndex: Int = if (config.mode == GameMode.DailyChallenge) (dayHash ushr 4) % 4 else -1
    val dailyMutatorTitle: String = when (dailyMutatorIndex) {
        0 -> "BLOOD ECLIPSE (+20% XP, SWIFTER FOES)"
        1 -> "MONSOON LIGHTNING (STORM STRIKES)"
        2 -> "DIWATA WINDS (HEALING BREEZES)"
        3 -> "SPIRIT TIDE (+DENSE WAVES, +25% LUCK)"
        else -> ""
    }

    var currentRealm: RealmTheme = if (config.mode == GameMode.DailyChallenge) {
        RealmTheme.entries[dayHash % RealmTheme.entries.size]
    } else config.realm; private set
    var stageIndex: Int = 1; private set
    var activeEvent: WorldEventType? = if (config.mode == GameMode.BloodMoon) WorldEventType.BloodMoon else null; private set
    var eventTimer: Float = if (config.mode == GameMode.BloodMoon) Float.MAX_VALUE else 0f; private set
    private var nextEventClock: Float = 52f
    private var stormStrikeClock: Float = 1.6f
    private var breezeClock: Float = 2.5f
    private var mistAmbushClock: Float = 1.5f
    private var simAccumulator: Float = 0f

    val baseMaxHp = 100f + (hero.health - 5) * 12f + hero.appLevel * 2f + hero.bonusHp + hero.archetype.bonusHp
    var hp = baseMaxHp; private set
    val maxHp get() = baseMaxHp + 20f * passiveLevel(PassiveId.Buhay) + 10f * passiveLevel(PassiveId.Kalasag)
    var shieldHp = 0f; private set
    var shieldTimer = 0f; private set
    var dashTimer = 0f; private set
    private val activeCooldowns = HashMap<ActiveSkillId, Float>()
    val activeCooldown get() = activeCooldownFor(hero.activeSkill)
    private var dashEmberCd = 0f
    private var footstepDustCd = 0f
    private var blessingRegenTimer = 0f
    private var endlessSurgeStacks = 0

    private val baseSpeed = (88f + (hero.speed - 5) * 5f) * (1f + (hero.bonusSpeedPct + hero.archetype.bonusSpeedPct) / 100f)
    val moveSpeed: Float
        get() {
            var sp = baseSpeed * (1f + 0.10f * passiveLevel(PassiveId.Bilis) + 0.02f * endlessSurgeStacks)
            if (dashTimer > 0f) sp *= 2.45f
            else if (inBatibatMiasma) sp *= 0.68f
            return sp
        }
    private val baseMight = (1f + (hero.strength - 5) * 0.06f + hero.appLevel * 0.01f) * (1f + (hero.bonusMightPct + hero.archetype.bonusMightPct) / 100f)
    val might get() = baseMight * (1f + 0.15f * passiveLevel(PassiveId.Lakas) + 0.04f * endlessSurgeStacks)
    private val baseCd = 1f - min(0.32f, (hero.agility - 5) * 0.02f + hero.archetype.bonusCooldownPct / 100f)
    val cooldownMul get() = max(0.32f, baseCd - 0.08f * passiveLevel(PassiveId.Kamay))
    val areaMul get() = (1f + 0.20f * passiveLevel(PassiveId.Mata) + hero.archetype.bonusAreaPct / 100f) *
        (if (hasSynergy("syn_albularyo")) 1.25f else 1f)
    val durationMul get() = 1f + 0.20f * passiveLevel(PassiveId.Mata)
    val extraCount get() = passiveLevel(PassiveId.Kambal)
    val luckFactor: Float
        get() {
            val eventBonus = if (activeEvent == WorldEventType.BloodMoon || config.mode == GameMode.BloodMoon) 0.35f else 0f
            val dailyLuck = if (dailyMutatorIndex == 3) 0.25f else 0f
            return 1f + (hero.bonusLuckPct + hero.archetype.bonusLuckPct) / 100f + 0.10f * passiveLevel(PassiveId.Aral) + config.mode.luckBonus + eventBonus + dailyLuck
        }
    val xpGainMul: Float
        get() {
            val bm = if (activeEvent == WorldEventType.BloodMoon || config.mode == GameMode.BloodMoon) 1.35f else 1f
            val dailyXp = if (dailyMutatorIndex == 0) 1.20f else 1f
            return (1f + 0.12f * passiveLevel(PassiveId.Aral)) * bm * dailyXp
        }
    val critChance: Float
        get() = (0.06f + 0.08f * passiveLevel(PassiveId.Sigla) + (if (hasSynergy("syn_vanguard")) 0.15f else 0f)).coerceAtMost(0.75f)
    val critMultiplier: Float
        get() = 1.65f + 0.20f * passiveLevel(PassiveId.Sigla)
    val damageReduction: Float
        get() = (0.06f * passiveLevel(PassiveId.Kalasag)).coerceAtMost(0.42f)
    val pickupRadius get() = (50f + (hero.agility - 5) * 3f) * (1f + hero.bonusMagnetPct / 100f) * (1f + 0.35f * passiveLevel(PassiveId.Batobalani)) * (if (assistEnabled) 1.18f else 1f)

    var level = 1; private set
    var xp = 0; private set
    var totalXpEarned = 0; private set
    val xpTarget get() = xpRequiredForLevel(level)
    var kills = 0; private set
    var elitesSlain = 0; private set
    var bossesSlainCount = 0; private set
    var coinsEarned = 0; private set
    var fragmentsEarned = 0; private set
    var earnedLootChests = 0; private set
    var revivalsLeft = hero.revivals; private set
    var rerollsLeft = 2 + (if (hero.bonusLuckPct >= 30) 1 else 0); private set
    var combo = 0; private set
    var bestCombo = 0; private set
    var comboTimer = 0f; private set
    var iFrames = 0f; private set
    var hurtFlash = 0f; private set
    var freezeTimer = 0f; private set
    var trauma = 0f; private set
    var hitStopTimer = 0f; private set
    var screenFlash = 0f; private set
    var screenFlashKind = 0; private set // 0 lightning, 1 purify, 2 hurt, 3 revive, 4 solar/active
    var bannerText = ""; private set
    var bannerTimer = 0f; private set

    // Boss & Challenge telemetry
    var bossSpawned = false; private set
    var bossAlive = false; private set
    var bossPhase2 = false; private set
    var bossHp = 0f; private set
    var bossMax = 1f; private set
    var bossSlain = false; private set
    var currentBossType: EnemyType? = null; private set
    var currentBossPhase: Int = 1; private set
    private var bossNoHitFlag = true
    var noHitBossKills = 0; private set
    var limitedWeaponBossKills = 0; private set
    var noHitStreakSec = 0f; private set
    var bestNoHitStreakSec = 0f; private set
    var survivedBloodMoon = false; private set
    var inBatibatMiasma = false; private set
    var specialAnimPulse = 0f; private set
    var specialAnimKind = 0; private set // 0 none, 1 solar/start, 2 dash trail, 3 celestial herald
    var huntContractProgress = 0; private set
    var huntElitesProgress = 0; private set
    var huntBossDone = false; private set
    private var huntElitesSpawned = 0
    private var initialWaveSpawned = false
    private var lastLightningFlashAt = -10f
    private var lastPropPlayerX = 0f
    private var lastPropPlayerY = 0f

    // Boss Rush & Endless Rotation
    private var bossRushIndex = 0
    private var bossRushPauseTimer = 0f
    private var nextEndlessBossSec = BOSS_SECONDS
    private var endlessBossIndex = 0

    val weapons = LinkedHashMap<WeaponId, Int>()
    val passives = LinkedHashMap<PassiveId, Int>()
    val evolvedWeapons = HashSet<WeaponId>()
    val weaponDamage = LinkedHashMap<WeaponId, Float>()
    val seenEnemies = HashSet<EnemyType>()
    val sessionKillsByType = HashMap<EnemyType, Int>()
    val sessionBossesByType = HashMap<EnemyType, Int>()
    val newlyDiscoveredThisRun = ArrayList<EnemyType>()
    val activeToastQueue = ArrayDeque<String>()

    private val weaponTimer = HashMap<WeaponId, Float>()
    private var kalasagGuardCooldown = 0f
    private var slashSide = 1f
    private var orbitAngle = 0f

    val enemies = ArrayList<Enemy>()
    val bossStrikes = ArrayList<BossStrike>()
    val bossBeams = ArrayList<BossBeam>()
    val groundHazards = ArrayList<GroundHazard>()
    val props = ArrayList<WorldProp>()
    val flasks = ArrayList<WaterFlask>()
    val pools = ArrayList<WaterPool>()
    val projectiles = ArrayList<Projectile>()
    val pickups = ArrayList<Pickup>()
    val fx = ArrayList<Fx>()
    val decals = ArrayList<Decal>()
    val popups = ArrayList<DamagePopup>()
    val pendingCues = ArrayList<SoundCue>()

    var choices: List<Upgrade> = emptyList(); private set
    var chestRewards: List<Upgrade> = emptyList(); private set
    var chestTier = Rarity.Common; private set
    var chestBonusCoins = 0; private set

    private var spawnAcc = 0f
    private var swarmClock = 42f
    private var nextEliteSec = 45f
    private var eliteStage = 0
    private var propClock = 9f
    private var pendingLevelUps = 0
    private var auraRegen = 0f
    private val announcedMinutes = HashSet<Int>()

    fun nextMiniBossLevel(): Int? = when (eliteStage) {
        0 -> MINIBOSS_SIGBIN_LEVEL
        1 -> MINIBOSS_SARANGAY_LEVEL
        2 -> MINIBOSS_BERBEROKA_LEVEL
        3 -> MINIBOSS_TWIN_LEVEL
        else -> null
    }

    init {
        weapons[hero.startWeapon] = 1
        weaponDamage[hero.startWeapon] = 0f
        if (config.mode == GameMode.Endless || config.mode == GameMode.BloodMoon) {
            seenEnemies += EnemyType.Tiyanak
            seenEnemies += EnemyType.Duwende
        }
        val openMsg = when (config.mode) {
            GameMode.Endless -> "ENDLESS SURVIVAL · ${currentRealm.title.uppercase()}"
            GameMode.BossRush -> "BOSS RUSH · 5 MYTHICAL SOVEREIGNS"
            GameMode.MythicalHunt -> "CONTRACT · ${config.contract.title.uppercase()}"
            GameMode.DailyChallenge -> "DAILY · ${dailyMutatorTitle}"
            GameMode.BloodMoon -> "BLOOD MOON · ECLIPSE RISES"
        }
        showBanner(openMsg)
        if (config.mode == GameMode.BossRush) {
            bossRushPauseTimer = 2.5f
        }
        if (config.specialAnim == SpecialAnimId.SolarEntrance || config.specialAnim == SpecialAnimId.CelestialHerald) {
            specialAnimPulse = 0.7f
            specialAnimKind = if (config.specialAnim == SpecialAnimId.CelestialHerald) 3 else 1
            spawnFx(11, px, py, 0f, 0f, 0.45f, 75f, colorHint = 0xFFFFCF4AL, evolved = true)
        }
    }

    fun passiveLevel(id: PassiveId) = passives[id] ?: 0
    fun weaponLevel(id: WeaponId) = weapons[id] ?: 0
    fun isEvolved(id: WeaponId) = id in evolvedWeapons
    fun canEvolve(id: WeaponId) = !isEvolved(id) && weaponLevel(id) >= MAX_LEVEL && passiveLevel(id.partner) > 0
    fun hasSynergy(id: String): Boolean {
        val syn = WeaponSynergies.firstOrNull { it.id == id } ?: return false
        return syn.weaponA in weapons && syn.weaponB in weapons
    }
    fun activeSynergies(): List<SynergyDef> = WeaponSynergies.filter { it.weaponA in weapons && it.weaponB in weapons }

    fun orbitAmuletCount(): Int {
        val lvl = weaponLevel(WeaponId.Anting)
        return if (lvl == 0) 0 else amuletCount(lvl)
    }

    fun fillOrbitAmulets(outX: FloatArray, outY: FloatArray): Int {
        val lvl = weaponLevel(WeaponId.Anting)
        if (lvl == 0) return 0
        val n = amuletCount(lvl).coerceAtMost(min(outX.size, outY.size))
        val r = orbitRadius()
        val step = 2f * PI.toFloat() / amuletCount(lvl)
        for (i in 0 until n) {
            val a = orbitAngle + i * step
            outX[i] = px + cos(a) * r
            outY[i] = py + sin(a) * r
        }
        return n
    }

    fun orbitAmulets(): List<Pair<Float, Float>> {
        val lvl = weaponLevel(WeaponId.Anting)
        if (lvl == 0) return emptyList()
        val n = amuletCount(lvl)
        val r = orbitRadius()
        return List(n) { i ->
            val a = orbitAngle + i * (2f * PI.toFloat() / n)
            Pair(px + cos(a) * r, py + sin(a) * r)
        }
    }

    private fun amuletCount(lvl: Int) = 2 + lvl / 2 + extraCount + (if (isEvolved(WeaponId.Anting)) 2 else 0)
    fun orbitRadius() = (52f + (if (isEvolved(WeaponId.Anting)) 16f else 0f)) * areaMul
    fun auraRadius(): Float {
        val lvl = weaponLevel(WeaponId.Bawang)
        if (lvl == 0) return 0f
        return (42f + 7f * lvl + (if (isEvolved(WeaponId.Bawang)) 24f else 0f)) * areaMul
    }
    fun slashReach() = (54f + 8f * weaponLevel(WeaponId.Bolo) + (if (isEvolved(WeaponId.Bolo)) 22f else 0f)) * areaMul

    private fun showBanner(text: String) {
        bannerText = text
        bannerTimer = 3.2f
    }

    private fun pushToast(text: String) {
        if (activeToastQueue.size < 6) activeToastQueue.addLast(text)
    }

    private fun cue(c: SoundCue) {
        if (pendingCues.size < 24) pendingCues += c
    }

    fun addTrauma(amount: Float) {
        trauma = min(1f, trauma + max(0f, amount))
    }

    private fun hitStop(duration: Float) {
        hitStopTimer = max(hitStopTimer, duration)
    }

    private fun triggerFlash(kind: Int, strength: Float) {
        screenFlash = max(screenFlash, strength)
        screenFlashKind = kind
    }

    fun shakeOffset(t: Float, maxPx: Float = 11f): Pair<Float, Float> {
        if (trauma <= 0.005f) return 0f to 0f
        val shake = trauma * trauma * maxPx
        val ox = (0.6f * sin(t * 21f) + 0.4f * sin(t * 43f)) * shake
        val oy = (0.6f * sin(t * 25f + 1.3f) + 0.4f * sin(t * 39f + 2.6f)) * shake
        return ox to oy
    }

    fun activeCooldownFor(skill: ActiveSkillId) = activeCooldowns[skill] ?: 0f

    fun triggerActiveSkill(skill: ActiveSkillId = hero.activeSkill): Boolean {
        if (state != RunState.Playing || skill !in hero.activeSkills || activeCooldownFor(skill) > 0f) return false
        activeCooldowns[skill] = skill.cooldownSec * cooldownMul
        cue(SoundCue.Purify)
        when (skill) {
            ActiveSkillId.AgimatShield -> {
                shieldHp = 35f + maxHp * 0.15f
                shieldTimer = 7f
                spawnFx(11, px, py, 0f, 0f, 0.45f, 60f, 0xFF4FB3FF)
                showBanner("AGIMAT BARRIER ACTIVE!")
            }
            ActiveSkillId.BakunawaWrath -> {
                addTrauma(0.75f)
                hitStop(0.06f)
                triggerFlash(4, 0.25f)
                cue(SoundCue.BossRoar)
                val r = 145f * areaMul
                val dmg = (55f + level * 6f) * might
                spawnFx(11, px, py, 0f, 0f, 0.45f, r, 0xFFFFCF4A)
                for (e in enemies) if (!e.dead && dist2(e.x - px, e.y - py) < r * r) {
                    damage(e, dmg, 95f, null, forceCrit = true)
                }
                for (pr in props) if (!pr.dead && dist2(pr.x - px, pr.y - py) < r * r) breakProp(pr)
                showBanner("BAKUNAWA'S WRATH!")
            }
            ActiveSkillId.DiwataBlessing -> {
                val healAmt = maxHp * 0.35f
                hp = min(maxHp, hp + healAmt)
                blessingRegenTimer = 6f
                spawnPopup(px, py - 24f, healAmt.roundToInt(), critical = false, isHeal = true)
                spawnFx(5, px, py, 0f, 0f, 0.5f, 90f, 0xFF34D399)
                showBanner("DIWATA BLESSING · +${healAmt.roundToInt()} HP")
            }
            ActiveSkillId.AnitoSurge -> {
                val count = 8 + extraCount * 2
                val dmg = (24f + level * 3.5f) * might
                repeat(count) { i ->
                    val a = i * (2f * PI.toFloat() / count)
                    spawnProj(px, py, cos(a) * 190f, sin(a) * 190f, dmg, 2.6f * durationMul, 2, 4, WeaponId.AnitoSpirit, homing = true)
                }
                spawnFx(11, px, py, 0f, 0f, 0.35f, 70f, 0xFF4AF2D8)
                showBanner("ANITO SURGE SUMMONED!")
            }
            ActiveSkillId.ApolakiDash -> {
                dashTimer = 0.55f
                iFrames = max(iFrames, 0.65f)
                dashEmberCd = 0f
                spawnFx(11, px, py, faceX, faceY, 0.35f, 45f, 0xFFFF8833)
                if (config.specialAnim == SpecialAnimId.ShadowStep || config.specialAnim == SpecialAnimId.CelestialHerald) {
                    specialAnimPulse = 0.60f
                    specialAnimKind = if (config.specialAnim == SpecialAnimId.CelestialHerald) 3 else 2
                }
            }
        }
        return true
    }

    fun update(dtRaw: Float) {
        if (state != RunState.Playing) {
            simAccumulator = 0f
            return
        }
        val realDt = dtRaw.coerceIn(0f, 0.05f)
        if (realDt <= 0f) return

        trauma = max(0f, trauma - 1.55f * realDt)
        screenFlash = max(0f, screenFlash - 4.5f * realDt)
        hurtFlash = max(0f, hurtFlash - realDt)
        bannerTimer = max(0f, bannerTimer - realDt)
        specialAnimPulse = max(0f, specialAnimPulse - realDt)

        var simDt = realDt
        if (hitStopTimer > 0f) {
            if (hitStopTimer >= simDt) {
                hitStopTimer -= simDt
                return
            }
            simDt -= hitStopTimer
            hitStopTimer = 0f
        }

        simAccumulator = min(simAccumulator + simDt, FIXED_DT * MAX_SUBSTEPS)
        var steps = 0
        while (simAccumulator >= FIXED_DT && steps < MAX_SUBSTEPS && state == RunState.Playing) {
            simAccumulator -= FIXED_DT
            stepSimulation(FIXED_DT)
            steps++
        }
        if (state != RunState.Playing) simAccumulator = 0f
    }

    private fun stepSimulation(dt: Float) {
        time += dt
        noHitStreakSec += dt
        if (noHitStreakSec > bestNoHitStreakSec) bestNoHitStreakSec = noHitStreakSec

        for (skill in hero.activeSkills) {
            val cd = activeCooldowns[skill] ?: continue
            activeCooldowns[skill] = max(0f, cd - dt)
        }
        if (shieldTimer > 0f) {
            shieldTimer -= dt
            if (shieldTimer <= 0f) shieldHp = 0f
        }
        if (dashTimer > 0f) {
            dashTimer -= dt
            dashEmberCd -= dt
            if (dashEmberCd <= 0f) {
                dashEmberCd = 0.09f
                pools += WaterPool(px, py, 28f * areaMul, 12f * might, 2.2f * durationMul, 2.2f * durationMul, evolved = true, kind = 1)
            }
        }
        if (blessingRegenTimer > 0f) {
            blessingRegenTimer -= dt
            hp = min(maxHp, hp + 4.5f * dt)
        }

        movePlayer(dt)
        updateEventsAndStages(dt)
        spawnEnemies(dt)
        spawnProps(dt)
        updateWeapons(dt)
        updateFlasks(dt)
        updatePools(dt)
        updateGroundHazards(dt)
        updateBossStrikes(dt)
        updateBossBeams(dt)
        updateProjectiles(dt)
        updateEnemies(dt)
        updatePickups(dt)

        iFrames = max(0f, iFrames - dt)
        freezeTimer = max(0f, freezeTimer - dt)
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 0
        }

        val regen = 0.45f * passiveLevel(PassiveId.Buhay)
        if (regen > 0f) hp = min(maxHp, hp + regen * dt)

        // Recycle expired pooled entities
        for (i in fx.indices.reversed()) {
            val f = fx[i]
            f.life -= dt
            if (f.life <= 0f) {
                fx.removeAt(i)
                if (fxPool.size < 180) fxPool.addLast(f)
            }
        }
        decals.removeAll { it.life -= dt; it.life <= 0f }
        for (i in popups.indices.reversed()) {
            val pop = popups[i]
            pop.x += pop.vx * dt
            pop.y += pop.vy * dt
            pop.vy *= exp(-3.2f * dt)
            pop.life -= dt
            if (pop.life <= 0f) {
                popups.removeAt(i)
                if (popupPool.size < 48) popupPool.addLast(pop)
            }
        }

        updateActiveBossState()
        checkModeCompletion()

        if (hp <= 0f) {
            if (revivalsLeft > 0) {
                revivalsLeft--
                hp = maxHp * 0.60f
                iFrames = 2.4f
                addTrauma(0.9f)
                hitStop(0.10f)
                triggerFlash(3, 0.35f)
                cue(SoundCue.Revive)
                spawnFx(5, px, py, 0f, 0f, 0.65f, 130f)
                showBanner("MULING BUHAY · SECOND WIND!")
                for (e in enemies) if (!e.type.boss && dist2(e.x - px, e.y - py) < 150f * 150f) damage(e, 55f * might, 140f, null)
            } else {
                hp = 0f
                state = RunState.Lost
                revision++
                return
            }
        }
        if (state == RunState.Playing && pendingLevelUps > 0) openLevelUp()
    }

    private fun movePlayer(dt: Float) {
        if (footstepDustCd > 0f) footstepDustCd -= dt
        val len = hypot(moveInX, moveInY)
        if (len > 0.05f) {
            val nx = moveInX / len
            val ny = moveInY / len
            val m = if (dashTimer > 0f) 1f else min(1f, len)
            px += nx * moveSpeed * m * dt
            py += ny * moveSpeed * m * dt
            faceX = nx
            faceY = ny
            if (len > 0.12f && footstepDustCd <= 0f) {
                footstepDustCd = if (dashTimer > 0f) 0.07f else if (len >= 0.55f) 0.13f else 0.22f
                val size = if (len >= 0.55f || dashTimer > 0f) 6.2f else 4.2f
                spawnFx(12, px - nx * 4.5f, py + 7.2f, -nx, -ny, 0.25f, size)
            }
        } else if (dashTimer > 0f) {
            px += faceX * moveSpeed * dt
            py += faceY * moveSpeed * dt
        }
    }

    // ---------------------------------------------------------------- stages, events & mode spawning

    private fun updateEventsAndStages(dt: Float) {
        // Endless stage escalation every 120 seconds (2 minutes)
        val newStage = 1 + (time / 120f).toInt()
        if (newStage > stageIndex) {
            stageIndex = newStage
            if (config.mode == GameMode.Endless) {
                val allRealms = RealmTheme.entries
                val nextRealm = allRealms[(config.realm.ordinal + (stageIndex - 1)) % allRealms.size]
                if (nextRealm != currentRealm) {
                    currentRealm = nextRealm
                    showBanner("STAGE $stageIndex · ${currentRealm.title.uppercase()}")
                } else {
                    showBanner("STAGE $stageIndex · NIGHT DEEPENS")
                }
            }
        }

        // Minute milestone announcements
        val minute = (time / 60f).toInt()
        if (minute !in announcedMinutes && minute >= 1) {
            announcedMinutes += minute
            if (config.mode == GameMode.Endless) {
                when (minute) {
                    1 -> showBanner("01:00 · MANANANGGAL & MANGKUKULAM")
                    2 -> showBanner("02:00 · TIKBALANG & SIGBIN PACKS")
                    3 -> showBanner("03:00 · ASWANG & BATIBAT STALK")
                    4 -> showBanner("04:00 · BALBAL & BERBALANG AMBUSH")
                    8 -> {
                        earnedLootChests++
                        pushToast("DAWN MILESTONE · +1 MYTHICAL CHEST!")
                        showBanner("08:00 · DAWN SURVIVED · ENDLESS CONTINUES!")
                    }
                    15 -> {
                        earnedLootChests += 2
                        pushToast("15:00 UNBREAKABLE · +2 MYTHICAL CHESTS!")
                    }
                    30 -> {
                        earnedLootChests += 3
                        pushToast("30:00 MYTH SLAYER · +3 MYTHICAL CHESTS!")
                    }
                }
            }
        }

        // Environmental events
        if (config.mode == GameMode.BloodMoon && time >= 300f) {
            survivedBloodMoon = true
        }
        if (config.mode != GameMode.BloodMoon && config.mode != GameMode.BossRush) {
            if (activeEvent != null) {
                eventTimer -= dt
                if (eventTimer <= 0f) {
                    if (activeEvent == WorldEventType.BloodMoon) survivedBloodMoon = true
                    activeEvent = null
                    showBanner("THE NIGHT SETTLES...")
                }
            } else {
                nextEventClock -= dt
                if (nextEventClock <= 0f && !bossAlive) {
                    nextEventClock = 62f + spawnRng.nextFloat() * 20f
                    val ev = WorldEventType.entries[spawnRng.nextInt(WorldEventType.entries.size)]
                    activeEvent = ev
                    eventTimer = ev.durationSec
                    mistAmbushClock = 1.2f
                    showBanner(ev.banner)
                    cue(SoundCue.Warning)
                    if (ev == WorldEventType.SpiritTide) {
                        val ringCount = min(24, 10 + stageIndex * 3)
                        val hpMul = difficultyHpMul()
                        val mob = if (time > 180f) EnemyType.Manananggal else EnemyType.Tiyanak
                        val rx = max(230f, viewHalfW + 24f)
                        val ry = max(310f, viewHalfH + 24f)
                        for (i in 0 until ringCount) {
                            val a = i * (2f * PI.toFloat() / ringCount)
                            spawnEnemy(mob, px + cos(a) * rx, py + sin(a) * ry, hpMul, false)
                        }
                    }
                }
            }
        }

        // Active event world effects (and DailyChallenge mutators)
        when (activeEvent) {
            WorldEventType.MonsoonStorm -> {
                stormStrikeClock -= dt
                if (stormStrikeClock <= 0f) {
                    stormStrikeClock = 2.0f
                    val a = spawnRng.nextFloat() * 6.283f
                    val d = 40f + spawnRng.nextFloat() * 110f
                    bossStrikes += BossStrike(px + cos(a) * d, py + sin(a) * d, 38f, 16f, 1.05f, 1.05f, hurtsEnemies = true)
                }
            }
            WorldEventType.BaleteMist -> {
                mistAmbushClock -= dt
                if (mistAmbushClock <= 0f && enemies.size < MAX_ENEMIES) {
                    mistAmbushClock = 4.5f
                    val hpMul = difficultyHpMul()
                    val ambusher = if (time >= 160f) EnemyType.Aswang else EnemyType.Tiyanak
                    val count = if (time >= 160f) 2 else 3
                    repeat(count) {
                        val (sx, sy) = randomSpawnPos(pad = 16f)
                        spawnEnemy(ambusher, sx, sy, hpMul, false)
                    }
                }
            }
            WorldEventType.VolcanicAsh -> {
                stormStrikeClock -= dt
                if (stormStrikeClock <= 0f) {
                    stormStrikeClock = 2.3f
                    val a = spawnRng.nextFloat() * 6.283f
                    val d = 35f + spawnRng.nextFloat() * 105f
                    groundHazards += GroundHazard(3, px + cos(a) * d, py + sin(a) * d, 32f, 8f, 0.9f, 4.0f, 4.0f)
                }
            }
            WorldEventType.DiwataBreeze -> {
                breezeClock -= dt
                if (breezeClock <= 0f) {
                    breezeClock = 2.8f
                    hp = min(maxHp, hp + 3f)
                    val a = spawnRng.nextFloat() * 6.283f
                    spawnPickup(px + cos(a) * 90f, py + sin(a) * 90f, 0, 3)
                }
            }
            else -> {
                if (config.mode == GameMode.DailyChallenge) {
                    if (dailyMutatorIndex == 1) {
                        stormStrikeClock -= dt
                        if (stormStrikeClock <= 0f) {
                            stormStrikeClock = 3.2f
                            val a = spawnRng.nextFloat() * 6.283f
                            val d = 45f + spawnRng.nextFloat() * 105f
                            bossStrikes += BossStrike(px + cos(a) * d, py + sin(a) * d, 38f, 16f, 1.05f, 1.05f, hurtsEnemies = true)
                        }
                    } else if (dailyMutatorIndex == 2) {
                        breezeClock -= dt
                        if (breezeClock <= 0f) {
                            breezeClock = 4.2f
                            hp = min(maxHp, hp + 3f)
                            val a = spawnRng.nextFloat() * 6.283f
                            spawnPickup(px + cos(a) * 85f, py + sin(a) * 85f, 0, 2)
                        }
                    }
                }
            }
        }
    }

    private fun randomSpawnPos(isBoss: Boolean = false, pad: Float = 26f): Pair<Float, Float> {
        val hw = max(220f, viewHalfW + pad)
        val hh = max(310f, viewHalfH + pad)
        if (isBoss) {
            val side = spawnRng.nextInt(3)
            return when (side) {
                0 -> (px - hw) to (py + (spawnRng.nextFloat() - 0.15f) * (hh * 0.65f))
                1 -> (px + hw) to (py + (spawnRng.nextFloat() - 0.15f) * (hh * 0.65f))
                else -> (px + (spawnRng.nextFloat() * 2f - 1f) * (hw * 0.7f)) to (py + hh)
            }
        }
        return when (spawnRng.nextInt(4)) {
            0 -> (px - hw) to (py + (spawnRng.nextFloat() * 2f - 1f) * hh)
            1 -> (px + hw) to (py + (spawnRng.nextFloat() * 2f - 1f) * hh)
            2 -> (px + (spawnRng.nextFloat() * 2f - 1f) * hw) to (py - hh - hudTopInset * 0.35f)
            else -> (px + (spawnRng.nextFloat() * 2f - 1f) * hw) to (py + hh)
        }
    }

    private fun difficultyHpMul(): Float {
        val minutes = time / 60f
        // Endless exponential + linear hybrid scaling so 15/30/60m scales meaningfully
        val linear = 1f + minutes * 0.45f
        val stageBoost = if (minutes > 10f) (minutes - 10f) * 0.28f else 0f
        return (linear + stageBoost) * config.mode.hpMul
    }

    private fun bossAttackMultiplier(e: Enemy): Float {
        val rushRank = if (config.mode == GameMode.BossRush) (bossRushIndex - 1).coerceAtLeast(0) else 0
        return bossAttackDamageMultiplier(e.bossPhase, rushRank)
    }

    private fun spawnProps(dt: Float) {
        propClock -= dt
        val movedDist = hypot(px - lastPropPlayerX, py - lastPropPlayerY)
        if (propClock <= 0f || (movedDist > 220f && propClock <= 4.5f)) {
            propClock = 7.0f
            lastPropPlayerX = px
            lastPropPlayerY = py
            props.removeAll { it.dead || dist2(it.x - px, it.y - py) > 700f * 700f }
            if (props.size < 16) {
                val a = spawnRng.nextFloat() * 6.283f
                val dist = 170f + spawnRng.nextFloat() * 140f
                props += WorldProp(px + cos(a) * dist, py + sin(a) * dist)
            }
        }
    }

    private fun spawnEnemies(dt: Float) {
        val hpMul = difficultyHpMul()

        // Boss Rush mode orchestration
        if (config.mode == GameMode.BossRush) {
            if (!initialWaveSpawned && time >= 0.3f) {
                initialWaveSpawned = true
                spawnPickup(px + 34f, py + 12f, 0, 6)
                spawnPickup(px - 34f, py - 12f, 0, 6)
            }
            if (!bossAlive && bossRushIndex < EnemyType.majorBosses.size) {
                bossRushPauseTimer -= dt
                if (bossRushPauseTimer <= 0f) {
                    val bScale = hpMul * (0.65f + bossRushIndex * 0.20f)
                    val bType = EnemyType.majorBosses[bossRushIndex++]
                    spawnMajorBoss(bType, bScale)
                }
            }
            // Brisker support adds dropping 3 XP gems for Boss Rush progression
            val cap = 14
            spawnAcc += 0.85f * dt
            while (spawnAcc >= 1f) {
                spawnAcc -= 1f
                if (enemies.size < cap) {
                    val (sx, sy) = randomSpawnPos()
                    spawnEnemy(EnemyType.Duwende, sx, sy, hpMul * 0.75f, false)
                }
            }
            return
        }

        if (!initialWaveSpawned && time >= 0.4f) {
            initialWaveSpawned = true
            repeat(3) { i ->
                val a = i * 2.094f + 0.4f
                spawnEnemy(EnemyType.Tiyanak, px + cos(a) * 185f, py + sin(a) * 185f, hpMul, false)
            }
        }

        // Standard / Endless / Mythical Hunt / Daily / Blood Moon spawning
        val bmEventMul = if (activeEvent == WorldEventType.BloodMoon && config.mode != GameMode.BloodMoon) 1.25f else 1f
        val dailyWaveMul = if (dailyMutatorIndex == 3) 1.20f else 1f
        val rate = (0.54f + time / 26f) * config.mode.spawnMul * bmEventMul * dailyWaveMul
        spawnAcc += rate * dt
        val cap = min(MAX_ENEMIES, 18 + (time / 2.4f).toInt())
        while (spawnAcc >= 1f) {
            spawnAcc -= 1f
            if (enemies.size < cap) {
                val chosen = pickType()
                val (sx, sy) = randomSpawnPos()
                if (chosen == EnemyType.Duwende) {
                    // Duwende attack in packs of 3 with slight scatter
                    for (k in -1..1) {
                        spawnEnemy(EnemyType.Duwende, sx + k * 16f, sy + abs(k) * 12f, hpMul, false)
                    }
                } else {
                    spawnEnemy(chosen, sx, sy, hpMul, false)
                }
            }
        }

        // Coordinated horde wave every 38s
        swarmClock -= dt
        if (swarmClock <= 0f) {
            swarmClock = 38f
            val swarmPool = listOf(EnemyType.Tiyanak, EnemyType.Duwende, EnemyType.Manananggal, EnemyType.Balbal)
                .filter { time >= it.unlockSec }
            val t = swarmPool[spawnRng.nextInt(swarmPool.size)]
            val n = min(28, 8 + (time / 16f).toInt())
            val rx = max(230f, viewHalfW + 24f)
            val ry = max(310f, viewHalfH + 24f)
            for (i in 0 until n) {
                if (enemies.size >= MAX_ENEMIES + 24) break
                val a = i * (2f * PI.toFloat() / n)
                spawnEnemy(t, px + cos(a) * rx, py + sin(a) * ry, hpMul, false)
            }
        }

        // Elite Mini-Bosses
        val hasLivingMiniBoss = enemies.any { it.elite && !it.dead && !it.type.boss }
        if (config.mode == GameMode.MythicalHunt) {
            val neededElites = config.contract.targetElites
            if (huntElitesSpawned < neededElites && !hasLivingMiniBoss && !bossAlive) {
                val killThreshold = ((huntElitesSpawned + 1) * config.contract.targetKills) / (neededElites + 1)
                val timeFallback = 20f + huntElitesSpawned * 35f
                if (huntContractProgress >= killThreshold || time >= timeFallback) {
                    val (sx, sy) = randomSpawnPos()
                    val et = if (huntElitesSpawned == neededElites - 1) config.contract.targetEnemy
                    else EnemyType.showcaseElites[huntElitesSpawned % EnemyType.showcaseElites.size]
                    spawnEnemy(et, sx, sy, hpMul, elite = true)
                    huntElitesSpawned++
                    showBanner("CONTRACT ELITE · ${et.eliteTitle.ifBlank { et.title }.uppercase()}!")
                    cue(SoundCue.BossRoar)
                    addTrauma(0.45f)
                }
            }
        } else {
            val eliteTrigger = when (eliteStage) {
                0 -> level >= MINIBOSS_SIGBIN_LEVEL && time >= 45f
                1 -> level >= MINIBOSS_SARANGAY_LEVEL && time >= max(100f, nextEliteSec)
                2 -> level >= MINIBOSS_BERBEROKA_LEVEL && time >= max(165f, nextEliteSec)
                3 -> level >= MINIBOSS_TWIN_LEVEL && time >= max(225f, nextEliteSec)
                else -> time >= nextEliteSec
            }
            if (eliteTrigger && !hasLivingMiniBoss && !bossAlive && abs(time - nextEndlessBossSec) > 15f) {
                val (sx, sy) = randomSpawnPos()
                when (eliteStage) {
                    0 -> {
                        spawnEnemy(EnemyType.Sigbin, sx, sy, hpMul, elite = true)
                        showBanner("LV $level · ALPHA SIGBIN APPEARS!")
                        nextEliteSec = time + 45f; eliteStage = 1
                    }
                    1 -> {
                        spawnEnemy(EnemyType.Sarangay, sx, sy, hpMul, elite = true)
                        showBanner("LV $level · SARANGAY TITAN APPEARS!")
                        nextEliteSec = time + 50f; eliteStage = 2
                    }
                    2 -> {
                        spawnEnemy(EnemyType.Berberoka, sx, sy, hpMul, elite = true)
                        showBanner("LV $level · BERBEROKA GIANT APPEARS!")
                        nextEliteSec = time + 55f; eliteStage = 3
                    }
                    3 -> {
                        spawnEnemy(EnemyType.Sarangay, sx, sy, hpMul, elite = true)
                        spawnEnemy(EnemyType.Sigbin, px - (sx - px), py - (sy - py), hpMul, elite = true)
                        showBanner("LV $level · TWIN GUARDIANS!")
                        nextEliteSec = time + 60f; eliteStage = 4
                    }
                    else -> {
                        val showcase = EnemyType.showcaseElites
                        val et = showcase[(eliteStage - 4) % showcase.size]
                        spawnEnemy(et, sx, sy, hpMul, elite = true)
                        showBanner("ELITE · ${et.eliteTitle.uppercase()}!")
                        nextEliteSec = time + max(32f, 55f - stageIndex * 2f)
                        eliteStage++
                    }
                }
                cue(SoundCue.BossRoar)
                addTrauma(0.45f)
            }
        }

        // Major Bosses: in Endless/BloodMoon every 300s (5m) endlessly; in Daily at 210s; in Hunt once contract targets are slain
        val bossDue = when (config.mode) {
            GameMode.DailyChallenge -> !bossSpawned && time >= 210f
            GameMode.MythicalHunt -> !bossSpawned && huntContractProgress >= config.contract.targetKills && huntElitesProgress >= config.contract.targetElites
            else -> !bossAlive && time >= nextEndlessBossSec
        }
        if (bossDue) {
            val bossType = when (config.mode) {
                GameMode.DailyChallenge -> EnemyType.majorBosses[dayHash % EnemyType.majorBosses.size]
                GameMode.MythicalHunt -> config.contract.bossTarget
                else -> EnemyType.majorBosses[endlessBossIndex % EnemyType.majorBosses.size]
            }
            val scaleMul = 1f + (time / 60f) * 0.16f + (endlessBossIndex * 0.35f)
            spawnMajorBoss(bossType, scaleMul)
            endlessBossIndex++
            nextEndlessBossSec = time + BOSS_SECONDS
        }
    }

    private fun spawnMajorBoss(type: EnemyType, hpMul: Float) {
        bossSpawned = true
        bossAlive = true
        bossPhase2 = false
        bossNoHitFlag = true
        currentBossType = type
        currentBossPhase = 0
        addTrauma(0.85f)
        hitStop(0.06f)
        cue(SoundCue.BossRoar)
        val (bx, by) = randomSpawnPos(isBoss = true, pad = 28f)
        val b = spawnEnemy(type, bx, by, hpMul, elite = false)
        bossMax = b.maxHp
        bossHp = b.hp
        showBanner("BOSS APPROACHING · ${type.title.uppercase()}!")
    }

    private fun pickType(): EnemyType {
        if (config.mode == GameMode.MythicalHunt && spawnRng.nextFloat() < 0.34f) {
            return config.contract.targetEnemy
        }
        val pool = EnemyType.nonBossCreatures.filter { time >= it.unlockSec && it.weight > 0 }
        val total = pool.sumOf { it.weight }
        var roll = spawnRng.nextInt(max(1, total))
        for (t in pool) {
            roll -= t.weight
            if (roll < 0) return t
        }
        return pool.first()
    }

    private fun spawnEnemy(t: EnemyType, x: Float, y: Float, hpMul: Float, elite: Boolean): Enemy {
        if (seenEnemies.add(t)) {
            newlyDiscoveredThisRun += t
            pushToast("DISCOVERED · ${t.title.uppercase()}!")
        }
        val skin = config.equippedEnemySkins[t]
        val e = if (enemyPool.isNotEmpty()) enemyPool.removeFirst() else Enemy()
        e.reset(t, x, y, hpMul, elite, skin, spawnRng)
        enemies += e
        return e
    }

    private fun updateActiveBossState() {
        if (!bossAlive) return
        val b = enemies.firstOrNull { it.type.boss && !it.dead }
        if (b != null) {
            bossHp = b.hp
            currentBossPhase = b.bossPhase
            if (b.bossPhase == 1 && b.hp < b.maxHp * 0.55f) {
                b.bossPhase = 2
                bossPhase2 = true
                currentBossPhase = 2
                addTrauma(0.85f)
                hitStop(0.08f)
                triggerFlash(1, 0.28f)
                cue(SoundCue.BossRoar)
                showBanner("PHASE II · ${b.type.title.uppercase()} ENRAGED!")
                repeat(5) {
                    val (sx, sy) = randomSpawnPos(pad = 10f)
                    spawnEnemy(if (it % 2 == 0) EnemyType.Manananggal else EnemyType.Tiyanak, sx, sy, 1.4f, false)
                }
            } else if (b.bossPhase == 2 && b.type == EnemyType.AncientAswang && b.hp < b.maxHp * 0.28f) {
                b.bossPhase = 3
                currentBossPhase = 3
                addTrauma(0.95f)
                hitStop(0.09f)
                triggerFlash(2, 0.32f)
                cue(SoundCue.BossRoar)
                showBanner("FINAL FORM · ECLIPSE HORROR AWAKENS!")
            }
        } else {
            bossAlive = false
            bossSlain = true
            bossPhase2 = false
            bossSlainsBookkeeping()
        }
    }

    private fun bossSlainsBookkeeping() {
        bossesSlainCount++
        val bType = currentBossType
        if (bType != null) {
            sessionBossesByType[bType] = (sessionBossesByType[bType] ?: 0) + 1
            if (config.mode == GameMode.MythicalHunt && bType == config.contract.bossTarget) {
                huntBossDone = true
            }
        }
        if (bossNoHitFlag) {
            noHitBossKills++
            pushToast("UNTOUCHABLE · NO-HIT BOSS CLEAR!")
        }
        if (weapons.size <= 2) {
            limitedWeaponBossKills++
            pushToast("PURIST BLADE · BOSS CLEARED!")
        }
        earnedLootChests++
        fragmentsEarned += 20
        bossRushPauseTimer = 6.0f
        if (config.mode != GameMode.BossRush && config.mode != GameMode.DailyChallenge && config.mode != GameMode.MythicalHunt) {
            nextEndlessBossSec = max(nextEndlessBossSec, time + 90f)
        }
        if (config.specialAnim == SpecialAnimId.CelestialHerald) {
            specialAnimPulse = 0.7f
            specialAnimKind = 3
            spawnFx(1, px, py - 140f, px, py, 0.35f, 40f, colorHint = 0xFFFFCF4AL, evolved = true)
        }
        if (config.mode == GameMode.BossRush && bossRushIndex < EnemyType.majorBosses.size) {
            // Spawn shrine recovery pickups & rich XP between Boss Rush stages
            spawnPickup(px + 28f, py, 2, 50)
            spawnPickup(px - 28f, py, 4, 1)
            repeat(10) {
                val a = spawnRng.nextFloat() * 6.283f
                val d = 24f + spawnRng.nextFloat() * 44f
                spawnPickup(px + cos(a) * d, py + sin(a) * d, 0, 8)
            }
            showBanner("SHRINE RECOVERY · NEXT BOSS INCOMING!")
        }
    }

    private fun checkModeCompletion() {
        when (config.mode) {
            GameMode.BossRush -> {
                if (bossRushIndex >= EnemyType.majorBosses.size && !bossAlive && enemies.none { it.type.boss && !it.dead }) {
                    state = RunState.Won
                    revision++
                }
            }
            GameMode.MythicalHunt -> {
                if (huntBossDone && !bossAlive) {
                    state = RunState.Won
                    revision++
                }
            }
            GameMode.DailyChallenge -> {
                if (bossSlain && !bossAlive) {
                    state = RunState.Won
                    revision++
                }
            }
            else -> {
                // Endless & BloodMoon have NO fixed finish time!
            }
        }
    }

    // ----------------------------------------------------------------- weapons & skills

    private fun cd(base: Float) = max(0.18f, base * cooldownMul)

    private fun updateWeapons(dt: Float) {
        orbitAngle += (2.4f + 0.14f * weaponLevel(WeaponId.Anting)) * dt
        kalasagGuardCooldown = max(0f, kalasagGuardCooldown - dt)
        for ((id, lvl) in weapons.toList()) {
            when (id) {
                WeaponId.Anting -> orbitDamage(lvl, dt)
                WeaponId.Bawang -> auraDamage(lvl, dt)
                else -> {
                    val t = (weaponTimer[id] ?: 0f) - dt
                    if (t <= 0f) {
                        weaponTimer[id] = when (id) {
                            WeaponId.Asin -> { fireSalt(lvl); cd(0.95f - 0.05f * lvl) }
                            WeaponId.Bolo -> { slash(lvl); cd(1.50f - 0.08f * lvl) }
                            WeaponId.Kidlat -> { lightning(lvl); cd(2.35f - 0.10f * lvl) }
                            WeaponId.Balisong -> { fireBalisong(lvl); cd(if (isEvolved(id)) 0.28f else 0.72f - 0.05f * lvl) }
                            WeaponId.Tubig -> { tossWater(lvl); cd(3.1f - 0.18f * lvl) }
                            WeaponId.AnitoSpirit -> { fireAnito(lvl); cd(1.45f - 0.08f * lvl) }
                            WeaponId.AncestralFlame -> { fireFlame(lvl); cd(1.55f - 0.09f * lvl) }
                            WeaponId.Sumpit -> { fireSumpit(lvl); cd(1.15f - 0.06f * lvl) }
                            WeaponId.Sibat -> { thrustSibat(lvl); cd(1.35f - 0.07f * lvl) }
                            WeaponId.Kampilan -> { sweepKampilan(lvl); cd(2.45f - 0.15f * lvl) }
                            WeaponId.Pana -> { firePana(lvl); cd(1.90f - 0.12f * lvl) }
                            WeaponId.Latigo -> { lashLatigo(lvl); cd(1.08f - 0.06f * lvl) }
                            WeaponId.Kalasag -> { shieldBash(lvl); cd(2.65f - 0.12f * lvl) }
                        }
                    } else weaponTimer[id] = t
                }
            }
        }
    }

    private fun nearest(count: Int, maxDist: Float = 380f): List<Enemy> {
        nearestScratch.clear()
        nearestDistScratch.clear()
        val maxD2 = maxDist * maxDist
        val limit = count.coerceAtLeast(1)
        for (i in 0 until enemies.size) {
            val e = enemies[i]
            if (e.dead) continue
            val d2 = dist2(e.x - px, e.y - py)
            if (d2 >= maxD2) continue
            var pos = nearestScratch.size
            if (pos < limit || d2 < nearestDistScratch[limit - 1]) {
                while (pos > 0 && d2 < nearestDistScratch[pos - 1]) pos--
                if (pos < limit) {
                    if (nearestScratch.size < limit) {
                        nearestScratch.add(e)
                        nearestDistScratch.add(d2)
                    }
                    for (k in (nearestScratch.size - 1) downTo (pos + 1)) {
                        nearestScratch[k] = nearestScratch[k - 1]
                        nearestDistScratch[k] = nearestDistScratch[k - 1]
                    }
                    nearestScratch[pos] = e
                    nearestDistScratch[pos] = d2
                }
            }
        }
        return nearestScratch
    }

    private fun nearestEnemyExcluding(x: Float, y: Float, maxDist: Float, excluded: HashSet<Enemy>): Enemy? {
        val maxD2 = maxDist * maxDist
        var best: Enemy? = null
        var bestD2 = maxD2
        for (i in 0 until enemies.size) {
            val e = enemies[i]
            if (e.dead || e in excluded) continue
            val d2 = dist2(e.x - x, e.y - y)
            if (d2 < bestD2) {
                bestD2 = d2
                best = e
            }
        }
        return best
    }

    private fun fireSalt(lvl: Int) {
        cue(SoundCue.Salt)
        val evo = isEvolved(WeaponId.Asin)
        val shots = 1 + (lvl + 1) / 2 + extraCount + (if (evo) 2 else 0)
        val targets = nearest(shots)
        val dmg = (8.5f + 3.2f * lvl) * might * (if (evo) 1.85f else 1f)
        val pierce = 1 + lvl / 3 + (if (evo) 4 else 0)
        for (i in 0 until shots) {
            val tgt = targets.getOrNull(i)
            var dx: Float; var dy: Float
            if (tgt != null) { dx = tgt.x - px; dy = tgt.y - py } else {
                val a = rng.nextFloat() * 6.28f; dx = cos(a); dy = sin(a)
            }
            val l = max(0.001f, hypot(dx, dy)); dx /= l; dy /= l
            val spread = if (tgt == null || targets.size < shots) (i - (shots - 1) / 2f) * 0.18f else 0f
            val c = cos(spread); val s = sin(spread)
            spawnProj(px, py, (dx * c - dy * s) * 270f, (dx * s + dy * c) * 270f, dmg, 1.5f * durationMul, pierce, 0, WeaponId.Asin, evolved = evo)
        }
    }

    private fun fireBalisong(lvl: Int) {
        cue(SoundCue.Balisong)
        val evo = isEvolved(WeaponId.Balisong)
        val blades = 1 + lvl / 2 + extraCount + (if (evo) 1 else 0)
        val dmg = (7.5f + 2.6f * lvl) * might * (if (evo) 1.45f else 1f)
        val pierce = 1 + (if (evo) 3 else lvl / 4)
        val perpX = -faceY; val perpY = faceX
        for (i in 0 until blades) {
            val off = (i - (blades - 1) / 2f) * 8f
            spawnProj(px + perpX * off, py + perpY * off, faceX * 360f, faceY * 360f, dmg, 1.1f * durationMul, pierce, 2, WeaponId.Balisong, evolved = evo)
        }
    }

    private fun fireAnito(lvl: Int) {
        cue(SoundCue.Salt)
        val evo = isEvolved(WeaponId.AnitoSpirit)
        val count = 1 + lvl / 2 + extraCount + (if (evo) 2 else 0) + (if (hasSynergy("syn_pantheon")) 2 else 0)
        val dmg = (9f + 3.5f * lvl) * might * (if (evo) 1.75f else 1f)
        val pierce = 1 + (if (evo) 3 else 0)
        for (i in 0 until count) {
            val a = orbitAngle * 0.7f + i * (2f * PI.toFloat() / count)
            spawnProj(px, py, cos(a) * 185f, sin(a) * 185f, dmg, 2.2f * durationMul, pierce, 4, WeaponId.AnitoSpirit, homing = true, evolved = evo)
        }
    }

    private fun fireFlame(lvl: Int) {
        cue(SoundCue.Salt)
        val evo = isEvolved(WeaponId.AncestralFlame)
        val count = 1 + (lvl - 1) / 2 + extraCount + (if (evo) 1 else 0)
        val targets = nearest(count)
        val dmg = (11f + 3.8f * lvl) * might * (if (evo) 1.75f else 1f) * (if (hasSynergy("syn_hearth")) 1.25f else 1f)
        for (i in 0 until count) {
            val tgt = targets.getOrNull(i)
            val a = if (tgt != null) atan2(tgt.y - py, tgt.x - px) else rng.nextFloat() * 6.283f
            spawnProj(px, py, cos(a) * 230f, sin(a) * 230f, dmg, 1.4f * durationMul, if (evo) 3 else 1, 5, WeaponId.AncestralFlame, evolved = evo)
        }
    }

    private fun fireSumpit(lvl: Int) {
        cue(SoundCue.Balisong)
        val evo = isEvolved(WeaponId.Sumpit)
        val count = 1 + lvl / 2 + extraCount + (if (evo) 2 else 0)
        val targets = nearest(count, 320f)
        val dmg = (6f + 2.2f * lvl) * might * (if (evo) 1.6f else 1f)
        for (i in 0 until count) {
            val tgt = targets.getOrNull(i)
            val a = if (tgt != null) atan2(tgt.y - py, tgt.x - px) else atan2(faceY, faceX) + (i - count / 2f) * 0.25f
            spawnProj(px, py, cos(a) * 300f, sin(a) * 300f, dmg, 1.2f * durationMul, 1 + (if (evo) 2 else 0), 6, WeaponId.Sumpit, evolved = evo)
        }
    }

    private fun thrustSibat(lvl: Int) {
        cue(SoundCue.Slash)
        val evo = isEvolved(WeaponId.Sibat)
        val reach = (82f + 12f * lvl + (if (evo) 32f else 0f)) * areaMul
        val dmg = (15f + 4.5f * lvl) * might * (if (evo) 1.75f else 1f)
        val spears = (if (evo || lvl >= 4) 2 else 1) + extraCount
        val kb = if (hasSynergy("syn_vanguard") || hasSynergy("syn_lapu")) 85f else 55f
        val baseAng = atan2(faceY, faceX)
        for (sIdx in 0 until spears) {
            val ang = when (sIdx) {
                0 -> baseAng
                1 -> baseAng + PI.toFloat()
                else -> {
                    val fanSign = if ((sIdx and 1) == 0) 1f else -1f
                    baseAng + fanSign * (0.55f * (sIdx / 2))
                }
            }
            val dx = cos(ang); val dy = sin(ang)
            val ex = px + dx * reach; val ey = py + dy * reach
            spawnFx(9, px, py, ex, ey, 0.22f, reach, colorHint = 0xFFFFA94DL, evolved = evo)
            for (e in enemies) {
                if (e.dead) continue
                val dLine = pointToSegmentDist(e.x, e.y, px, py, ex, ey)
                if (dLine <= e.radius + 14f) damage(e, dmg, kb, WeaponId.Sibat)
            }
            for (pr in props) {
                if (!pr.dead && pointToSegmentDist(pr.x, pr.y, px, py, ex, ey) <= 20f) breakProp(pr)
            }
            if (evo) {
                spawnProj(px, py, dx * 340f, dy * 340f, dmg * 0.7f, 0.9f * durationMul, 5, 7, WeaponId.Sibat, evolved = true)
            }
        }
    }

    private fun sweepKampilan(lvl: Int) {
        cue(SoundCue.Slash)
        val evo = isEvolved(WeaponId.Kampilan)
        val reach = (104f + 16f * lvl + (if (evo) 34f else 0f)) * areaMul
        val dmg = (25f + 7.5f * lvl) * might * (if (evo) 1.85f else 1f)
        val coneHalf = if (evo) 1.32f else 0.98f
        val baseAng = atan2(faceY, faceX)
        spawnFx(0, px, py, faceX, faceY, 0.34f, reach, colorHint = if (evo) 0xFFFFCF4AL else 0xFFB87814L, evolved = evo)
        for (e in enemies) {
            if (e.dead) continue
            val dx = e.x - px; val dy = e.y - py
            if (hypot(dx, dy) > reach + e.radius) continue
            var diff = atan2(dy, dx) - baseAng
            while (diff > PI) diff -= (2 * PI).toFloat()
            while (diff < -PI) diff += (2 * PI).toFloat()
            if (abs(diff) < coneHalf) damage(e, dmg, (if (evo) 108f else 82f) * (if (hasSynergy("syn_babaylan")) 1.25f else 1f), WeaponId.Kampilan)
        }
        for (pr in props) {
            if (pr.dead) continue
            val dx = pr.x - px; val dy = pr.y - py
            if (hypot(dx, dy) > reach + 12f) continue
            var diff = atan2(dy, dx) - baseAng
            while (diff > PI) diff -= (2 * PI).toFloat()
            while (diff < -PI) diff += (2 * PI).toFloat()
            if (abs(diff) < coneHalf) breakProp(pr)
        }
    }

    private fun firePana(lvl: Int) {
        cue(SoundCue.Balisong)
        val evo = isEvolved(WeaponId.Pana)
        val arrows = 1 + lvl / 3 + extraCount + (if (evo) 1 else 0)
        val dmg = (17f + 6.5f * lvl) * might * (if (evo) 1.75f else 1f)
        val spacing = if (arrows > 1) 7f else 0f
        val perpX = -faceY; val perpY = faceX
        for (i in 0 until arrows) {
            val offset = (i - (arrows - 1) / 2f) * spacing
            spawnProj(
                px + perpX * offset,
                py + perpY * offset,
                faceX * 455f,
                faceY * 455f,
                dmg,
                1.18f * durationMul,
                (if (evo) 4 else 1) + (if (hasSynergy("syn_hawk")) 1 else 0),
                8,
                WeaponId.Pana,
                evolved = evo
            )
        }
    }

    private fun lashLatigo(lvl: Int) {
        cue(SoundCue.Slash)
        val evo = isEvolved(WeaponId.Latigo)
        val reach = (118f + 11f * lvl + (if (evo) 28f else 0f)) * areaMul
        val halfArc = if (evo) 1.38f else 1.04f
        val dmg = (8f + 3f * lvl) * might * (if (evo) 1.65f else 1f)
        val ang = atan2(faceY, faceX)
        spawnFx(0, px, py, faceX, faceY, 0.28f, reach, colorHint = if (evo) 0xFFFFCF4AL else 0xFFFF8A72L, evolved = evo)
        for (e in enemies) {
            if (e.dead) continue
            val dx = e.x - px; val dy = e.y - py
            if (hypot(dx, dy) > reach + e.radius) continue
            var diff = atan2(dy, dx) - ang
            while (diff > PI) diff -= (2 * PI).toFloat()
            while (diff < -PI) diff += (2 * PI).toFloat()
            if (abs(diff) <= halfArc) {
                damage(e, dmg, 42f, WeaponId.Latigo)
                e.slowTimer = max(e.slowTimer, if (evo) 1.8f else 1.1f)
            }
        }
    }

    private fun shieldBash(lvl: Int) {
        cue(SoundCue.Hit)
        val evo = isEvolved(WeaponId.Kalasag)
        val radius = (62f + 7f * lvl + (if (evo) 24f else 0f)) * areaMul
        val dmg = (9f + 3.5f * lvl) * might * (if (evo) 1.7f else 1f)
        spawnFx(2, px, py, 0f, 0f, 0.24f, radius, colorHint = if (evo) 0xFFFFCF4AL else 0xFF4FB3FFL, evolved = evo)
        for (e in enemies) {
            if (!e.dead && dist2(e.x - px, e.y - py) < (radius + e.radius).pow(2)) {
                damage(e, dmg, if (evo) 95f else 68f, WeaponId.Kalasag)
            }
        }
    }

    private fun tossWater(lvl: Int) {
        val evo = isEvolved(WeaponId.Tubig)
        val count = 1 + lvl / 2 + extraCount + (if (evo) 1 else 0)
        val radius = (32f + 4f * lvl + (if (evo) 18f else 0f)) * areaMul
        val dmg = (4.8f + 1.8f * lvl) * might * (if (evo) 1.7f else 1f)
        val dur = (2.6f + 0.2f * lvl) * durationMul
        val targets = nearest(count, 240f)
        for (i in 0 until count) {
            val tgt = if (targets.isNotEmpty()) targets[i % targets.size] else null
            val tx: Float
            val ty: Float
            if (tgt != null) {
                tx = tgt.x + (rng.nextFloat() - 0.5f) * 26f
                ty = tgt.y + (rng.nextFloat() - 0.5f) * 26f
            } else {
                val a = rng.nextFloat() * 6.283f
                val d = 55f + rng.nextFloat() * 95f
                tx = px + cos(a) * d
                ty = py + sin(a) * d
            }
            flasks += WaterFlask(px, py, tx, ty, radius, dmg, dur, evo)
        }
    }

    private fun updateFlasks(dt: Float) {
        val it = flasks.iterator()
        while (it.hasNext()) {
            val f = it.next()
            f.progress += dt / 0.36f
            if (f.progress >= 1f) {
                pools += WaterPool(f.targetX, f.targetY, f.radius, f.damage, f.poolDur, f.poolDur, f.evolved, kind = 0)
                spawnFx(2, f.targetX, f.targetY, 0f, 0f, 0.22f, f.radius * 0.7f)
                cue(SoundCue.WaterSplash)
                it.remove()
            }
        }
    }

    private fun updatePools(dt: Float) {
        val albularyoHeal = hasSynergy("syn_albularyo")
        val it = pools.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) { it.remove(); continue }
            if (albularyoHeal && p.kind == 0 && dist2(px - p.x, py - p.y) < p.radius * p.radius) {
                hp = min(maxHp, hp + 2.0f * dt)
            }
            for (e in enemies) {
                if (e.dead) continue
                if (p.kind == 2) {
                    if (e.mistCd <= 0f && dist2(e.x - p.x, e.y - p.y) < (p.radius + e.radius).pow(2)) {
                        e.mistCd = 0.45f
                        damage(e, p.damage, 2f, WeaponId.Sumpit)
                        e.poisonTimer = max(e.poisonTimer, 2.5f * durationMul)
                        e.poisonDps = max(e.poisonDps, p.damage * 0.45f)
                    }
                } else {
                    if (e.poolCd <= 0f && dist2(e.x - p.x, e.y - p.y) < (p.radius + e.radius).pow(2)) {
                        e.poolCd = 0.45f
                        damage(e, p.damage, 4f, if (p.kind == 1) WeaponId.AncestralFlame else WeaponId.Tubig)
                    }
                }
            }
            for (pr in props) if (!pr.dead && dist2(pr.x - p.x, pr.y - p.y) < (p.radius + 10f).pow(2)) breakProp(pr)
        }
    }

    private fun updateGroundHazards(dt: Float) {
        inBatibatMiasma = false
        val it = groundHazards.iterator()
        while (it.hasNext()) {
            val h = it.next()
            if (h.telegraph > 0f) {
                h.telegraph -= dt
                continue
            }
            h.life -= dt
            if (h.life <= 0f) { it.remove(); continue }
            h.tickCd -= dt
            if (dist2(px - h.x, py - h.y) < h.radius * h.radius) {
                if (h.kind == 1 || h.kind == 2) inBatibatMiasma = true
                if (h.tickCd <= 0f && iFrames <= 0f) {
                    h.tickCd = 0.75f
                    hurt(h.damage, heavyImpact = h.kind == 1 || h.kind == 2)
                }
            }
        }
    }

    private fun updateBossStrikes(dt: Float) {
        val it = bossStrikes.iterator()
        while (it.hasNext()) {
            val bs = it.next()
            bs.timer -= dt
            if (bs.timer <= 0f) {
                spawnFx(6, bs.x, bs.y, 0f, 0f, 0.35f, bs.radius, colorHint = if (bs.hurtsEnemies) 0xFF4FB3FFL else 0L)
                decals += Decal(1, bs.x, bs.y, bs.radius * 0.85f, 3.8f, 3.8f)
                addTrauma(0.45f)
                cue(SoundCue.Lightning)
                if (bs.hurtsEnemies) {
                    for (e in enemies) if (!e.dead && dist2(e.x - bs.x, e.y - bs.y) < (bs.radius + e.radius).pow(2)) {
                        damage(e, 34f * might, 30f, null)
                    }
                } else if (dist2(px - bs.x, py - bs.y) < bs.radius * bs.radius && iFrames <= 0f) {
                    hurt(bs.damage, heavyImpact = bs.bossOwned)
                }
                it.remove()
            }
        }
    }

    private fun updateBossBeams(dt: Float) {
        val it = bossBeams.iterator()
        while (it.hasNext()) {
            val bb = it.next()
            if (bb.timer > 0f) {
                bb.timer -= dt
                if (bb.timer <= 0f) {
                    cue(SoundCue.Lightning)
                    addTrauma(0.45f)
                }
            } else {
                bb.activeTimer -= dt
                if (iFrames <= 0f && pointToSegmentDist(px, py, bb.x1, bb.y1, bb.x2, bb.y2) <= bb.width * 0.55f + 7f) {
                    hurt(bb.damage, heavyImpact = bb.bossOwned)
                }
                if (bb.activeTimer <= 0f) it.remove()
            }
        }
    }

    private fun slash(lvl: Int) {
        cue(SoundCue.Slash)
        val evo = isEvolved(WeaponId.Bolo)
        val reach = slashReach()
        val dmg = (13.5f + 4.2f * lvl) * might * (if (evo) 1.75f else 1f)
        val coneHalf = if (extraCount >= 2) 1.35f else 1.1f
        val sideCount = when {
            extraCount >= 2 -> 4
            evo || lvl >= 4 || extraCount > 0 -> 2
            else -> 1
        }
        val baseSide = slashSide
        slashSide = -slashSide
        val kb = if (hasSynergy("syn_vanguard")) 88f else 60f
        val baseAng = atan2(faceY, faceX)
        for (sIdx in 0 until sideCount) {
            val ang = when (sideCount) {
                1 -> if (baseSide >= 0f) baseAng else baseAng + PI.toFloat()
                2 -> if (sIdx == 0) baseAng else baseAng + PI.toFloat()
                else -> baseAng + sIdx * (PI.toFloat() * 0.5f)
            }
            val dirX = cos(ang); val dirY = sin(ang)
            spawnFx(0, px, py, dirX, dirY, 0.24f, reach, colorHint = if (evo) 0xFFFFCF4AL else 0xFFE03C3CL, evolved = evo)
            for (e in enemies) {
                if (e.dead) continue
                val dx = e.x - px; val dy = e.y - py
                val d = hypot(dx, dy)
                if (d > reach + e.radius) continue
                var diff = atan2(dy, dx) - ang
                while (diff > PI) diff -= (2 * PI).toFloat()
                while (diff < -PI) diff += (2 * PI).toFloat()
                if (abs(diff) < coneHalf) damage(e, dmg, kb, WeaponId.Bolo)
            }
            for (pr in props) {
                if (pr.dead) continue
                val dx = pr.x - px; val dy = pr.y - py
                if (dx * dx + dy * dy > (reach + 12f).pow(2)) continue
                var diff = atan2(dy, dx) - ang
                while (diff > PI) diff -= (2 * PI).toFloat()
                while (diff < -PI) diff += (2 * PI).toFloat()
                if (abs(diff) < coneHalf) breakProp(pr)
            }
        }
    }

    private fun lightning(lvl: Int) {
        val evo = isEvolved(WeaponId.Kidlat)
        val strikes = 1 + lvl / 2 + extraCount + (if (evo) 3 else 0)
        val dmg = (22f + 6f * lvl) * might * (if (evo) 1.6f else 1f)
        val pool = nearest(40, 340f)
        if (pool.isEmpty()) return
        val splash = (30f + (if (evo) 18f else 0f)) * areaMul
        addTrauma(0.30f)
        if (time - lastLightningFlashAt >= 0.50f) {
            lastLightningFlashAt = time
            triggerFlash(0, 0.14f)
        }
        cue(SoundCue.Lightning)
        val startIdx = rng.nextInt(pool.size)
        for (i in 0 until strikes) {
            val t = pool[(startIdx + i) % pool.size]
            spawnFx(1, t.x, t.y - 160f, t.x, t.y, 0.26f, splash, colorHint = if (evo) 0xFFFFCF4AL else 0xFF4FB3FFL, evolved = evo)
            spawnFx(2, t.x, t.y, 0f, 0f, 0.30f, splash, colorHint = if (evo) 0xFFFFCF4AL else 0xFF4FB3FFL, evolved = evo)
            decals += Decal(0, t.x, t.y, splash * 0.45f, 3.0f, 3.0f)
            for (e in enemies) if (dist2(e.x - t.x, e.y - t.y) < (splash + e.radius).pow(2)) damage(e, dmg, 20f, WeaponId.Kidlat)
            for (pr in props) if (!pr.dead && dist2(pr.x - t.x, pr.y - t.y) < (splash + 12f).pow(2)) breakProp(pr)
        }
    }

    private fun orbitDamage(lvl: Int, dt: Float) {
        val evo = isEvolved(WeaponId.Anting)
        val dmg = (6.5f + 2.5f * lvl) * might * (if (evo) 1.8f else 1f)
        val n = amuletCount(lvl)
        val r = orbitRadius()
        val stepA = 2f * PI.toFloat() / n
        for (e in enemies) {
            if (e.dead) continue
            e.orbitCd -= dt
            if (e.orbitCd > 0f) continue
            val hitR2 = (e.radius + 9f).pow(2)
            for (i in 0 until n) {
                val a = orbitAngle + i * stepA
                val ax = px + cos(a) * r
                val ay = py + sin(a) * r
                if (dist2(e.x - ax, e.y - ay) < hitR2) {
                    damage(e, dmg, 45f, WeaponId.Anting); cue(SoundCue.AntingPulse); e.orbitCd = 0.4f; break
                }
            }
        }
        for (pr in props) {
            if (pr.dead) continue
            for (i in 0 until n) {
                val a = orbitAngle + i * stepA
                val ax = px + cos(a) * r
                val ay = py + sin(a) * r
                if (dist2(pr.x - ax, pr.y - ay) < 20f * 20f) { breakProp(pr); break }
            }
        }
    }

    private fun auraDamage(lvl: Int, dt: Float) {
        val r = auraRadius()
        val evo = isEvolved(WeaponId.Bawang)
        val dmg = (3.8f + 1.6f * lvl) * might * (if (evo) 1.65f else 1f)
        var enemyInside = false
        for (e in enemies) {
            if (e.dead) continue
            e.auraCd -= dt
            val hitR = r + e.radius
            val inRange = dist2(e.x - px, e.y - py) < hitR * hitR
            if (inRange) enemyInside = true
            if (e.auraCd <= 0f && inRange) {
                damage(e, dmg, 14f, WeaponId.Bawang)
                e.auraCd = 0.5f
            }
        }
        for (pr in props) if (!pr.dead && dist2(pr.x - px, pr.y - py) < (r + 10f).pow(2)) breakProp(pr)
        if (evo) {
            if (enemyInside) {
                auraRegen += dt
                if (auraRegen >= 0.65f) {
                    auraRegen -= 0.65f
                    if (hp < maxHp) {
                        hp = min(maxHp, hp + 1f)
                        spawnPopup(px, py - 20f, 1, critical = false, isHeal = true)
                    }
                }
            } else {
                auraRegen = min(auraRegen, 0.5f)
            }
        }
    }

    private fun damage(e: Enemy, baseAmount: Float, knock: Float, source: WeaponId?, forceCrit: Boolean = false) {
        if (e.dead) return
        if (e.type.boss && e.bossPhase == 0) return // Invulnerable during 1.2s intro entrance
        var amount = baseAmount
        if (e.poisonTimer > 0f && hasSynergy("syn_hunter")) amount *= 1.20f
        if (source == WeaponId.Pana && e.poisonTimer > 0f && hasSynergy("syn_hawk")) amount *= 1.25f
        if (source == WeaponId.Latigo) amount *= 0.78f
        val isCrit = forceCrit || rng.nextFloat() < critChance
        if (isCrit) amount *= critMultiplier

        e.hp -= amount
        e.flash = 0.12f
        e.hitSquash = 0.24f
        if (source != null) weaponDamage[source] = (weaponDamage[source] ?: 0f) + amount

        // Status effects from weapons & synergies
        if (source == WeaponId.AncestralFlame || (source == WeaponId.Asin && hasSynergy("syn_hearth"))) {
            val burnMul = if (hasSynergy("syn_hearth")) 1.25f else 1f
            e.burnTimer = 2.5f * durationMul
            e.burnDps = max(e.burnDps, baseAmount * 0.35f * burnMul)
            e.burnSource = source
        }
        if (source == WeaponId.Sumpit) {
            e.poisonTimer = 3.5f * durationMul
            e.poisonDps = max(e.poisonDps, baseAmount * 0.45f)
        }
        if (source == WeaponId.Balisong && isCrit && hasSynergy("syn_tempest")) {
            val sparkBonus = baseAmount * 0.4f
            spawnFx(1, e.x, e.y - 70f, e.x, e.y, 0.18f, 18f)
            e.hp -= sparkBonus
            weaponDamage[WeaponId.Kidlat] = (weaponDamage[WeaponId.Kidlat] ?: 0f) + sparkBonus
        }

        val dx = e.x - px; val dy = e.y - py; val l = max(0.001f, hypot(dx, dy))
        val nx = dx / l; val ny = dy / l
        spawnPopup(
            e.x + (rng.nextFloat() - 0.5f) * 8f,
            e.y - e.radius,
            amount.roundToInt().coerceAtLeast(1),
            critical = isCrit || amount >= 25f
        )
        val elemHint = when (source) {
            WeaponId.Asin -> 0xFF8BE2FFL
            WeaponId.Anting -> 0xFFFFCF4AL
            WeaponId.Bolo -> 0xFFE03C3CL
            WeaponId.Bawang -> 0xFFC06EFFL
            WeaponId.Kidlat -> 0xFF4FB3FFL
            WeaponId.Balisong -> 0xFFDDE7F0L
            WeaponId.Tubig -> 0xFF4AF2D8L
            WeaponId.AnitoSpirit -> 0xFF6CF7DEL
            WeaponId.AncestralFlame -> 0xFFFF6E38L
            WeaponId.Sumpit -> 0xFF34D399L
            WeaponId.Sibat -> 0xFFFFA94DL
            WeaponId.Kampilan -> 0xFFB87814L
            WeaponId.Pana -> 0xFF9AFF80L
            WeaponId.Latigo -> 0xFFFF8A72L
            WeaponId.Kalasag -> 0xFF4FB3FFL
            null -> 0xFFFFFFFFL
        }
        spawnFx(8, e.x, e.y, nx, ny, 0.19f, if (isCrit) 14f else 10f, colorHint = elemHint, evolved = isCrit)
        cue(SoundCue.Hit)
        if (!e.type.boss && freezeTimer <= 0f) {
            val kScale = if (e.elite) 0.25f else 1f
            e.knockX += nx * knock * kScale; e.knockY += ny * knock * kScale
        }
        if (e.hp <= 0f) kill(e)
    }

    private fun breakProp(pr: WorldProp) {
        if (pr.dead) return
        pr.dead = true
        spawnFx(3, pr.x, pr.y, 0f, 0f, 0.25f, 14f)
        val luckBoost = (luckFactor - 1f) * 0.10f
        val roll = rng.nextFloat()
        val kind = when {
            roll < 0.35f - luckBoost -> 1 // coin
            roll < 0.58f -> 2 // suman
            roll < 0.72f -> 7 // cosmetic fragment
            roll < 0.84f -> 4 // magnet
            roll < 0.93f -> 6 // freeze
            else -> 5 // sinag rosary
        }
        val value = when (kind) {
            1 -> 6
            2 -> 32
            7 -> 4 + rng.nextInt(5)
            else -> 1
        }
        spawnPickup(pr.x, pr.y, kind, value)
    }

    private fun kill(e: Enemy) {
        if (e.dead) return
        e.dead = true
        kills++
        sessionKillsByType[e.type] = (sessionKillsByType[e.type] ?: 0) + 1
        if (e.elite && !e.type.boss) elitesSlain++
        if (config.mode == GameMode.MythicalHunt) {
            if (e.type == config.contract.targetEnemy) huntContractProgress++
            if (e.elite && !e.type.boss) huntElitesProgress++
        }

        combo++
        comboTimer = 2.6f
        if (combo > bestCombo) bestCombo = combo
        if (combo in setOf(25, 50, 100, 200, 400)) {
            val bonus = combo / 5
            coinsEarned += bonus
            showBanner("$combo KILL STREAK! +${bonus}c")
        }

        spawnFx(7, e.x, e.y, 0f, 0f, 0.34f, e.radius * 1.45f)
        cue(SoundCue.Kill)
        val gem = if (config.mode == GameMode.BossRush && e.type == EnemyType.Duwende) max(3, e.type.xp) else e.type.xp
        if (e.type.boss || e.elite) {
            val tier = if (e.type.boss) Rarity.Legendary else rollChestTier()
            val count = when (tier) {
                Rarity.Legendary -> 5
                Rarity.Epic, Rarity.Rare -> 3
                else -> 1
            }
            if (e.type.boss) {
                addTrauma(0.95f)
                hitStop(0.11f)
                triggerFlash(1, 0.34f)
            } else {
                addTrauma(0.5f)
                hitStop(0.05f)
                earnedLootChests++
            }
            decals += Decal(2, e.x, e.y, e.radius * 1.2f, 3.5f, 3.5f)
            spawnPickup(e.x, e.y, 3, count, tier)
            val dropGem = if (e.type.boss) max(20, (gem * 0.6f).roundToInt()) else gem
            repeat(if (e.type.boss) 10 else 3) { spawnPickup(e.x + rng.nextFloat() * 36 - 18, e.y + rng.nextFloat() * 36 - 18, 0, dropGem) }
            if (e.type.boss) repeat(10) { spawnPickup(e.x + rng.nextFloat() * 44 - 22, e.y + rng.nextFloat() * 44 - 22, 1, 6) }
            return
        }
        spawnPickup(e.x, e.y, 0, gem)
        val roll = rng.nextFloat()
        if (roll < (0.045f + (if (e.type.xp >= 4) 0.10f else 0f)) * luckFactor) spawnPickup(e.x + 6f, e.y, 1, 1 + e.type.xp / 3)
        else if (roll > 0.990f) spawnPickup(e.x - 6f, e.y, 2, 25)
    }

    private fun rollChestTier(): Rarity {
        val (r, _) = FolkloreLootEngine.rollRarity(rng, 0, (luckFactor - 1f).coerceAtLeast(0f))
        return r
    }

    // ----------------------------------------------------------- world updates

    private fun updateProjectiles(dt: Float) {
        val it = projectiles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            if (p.homing && p.kind == 4) {
                val tgt = nearestEnemyExcluding(p.x, p.y, 240f, p.hit)
                if (tgt != null) {
                    val dx = tgt.x - p.x; val dy = tgt.y - p.y
                    val d = max(0.001f, hypot(dx, dy))
                    val sp = hypot(p.vx, p.vy).coerceAtLeast(160f)
                    val blend = 6f * dt
                    p.vx = p.vx * (1f - blend) + (dx / d * sp) * blend
                    p.vy = p.vy * (1f - blend) + (dy / d * sp) * blend
                }
            }
            p.x += p.vx * dt; p.y += p.vy * dt; p.life -= dt
            if (p.life <= 0f) {
                if (p.kind == 5 && isEvolved(WeaponId.AncestralFlame)) {
                    val burnMult = if (hasSynergy("syn_hearth")) 1.25f else 1f
                    pools += WaterPool(p.x, p.y, 28f * areaMul, p.damage * 0.4f * burnMult, 1.8f * durationMul, 1.8f * durationMul, true, kind = 1)
                }
                it.remove()
                if (projPool.size < 160) projPool.addLast(p)
                continue
            }
            if (p.kind == 1 || p.kind == 3) {
                val hitR = if (p.kind == 3) 14f else 12f
                if (dist2(p.x - px, p.y - py) < hitR * hitR && iFrames <= 0f) {
                    hurt(p.damage, heavyImpact = p.kind == 3)
                    it.remove()
                    if (projPool.size < 160) projPool.addLast(p)
                }
                continue
            }
            for (pr in props) if (!pr.dead && dist2(pr.x - p.x, pr.y - p.y) < 16f * 16f) { breakProp(pr); break }
            var used = false
            for (e in enemies) {
                if (e.dead || e in p.hit) continue
                if (dist2(e.x - p.x, e.y - p.y) < (e.radius + 5f).pow(2)) {
                    p.hit += e
                    damage(e, p.damage, 26f, p.source)
                    val fxColor = when (p.source) {
                        WeaponId.Asin -> if (p.evolved) 0xFFFFCF4AL else 0xFF8BE2FFL
                        WeaponId.Balisong -> if (p.evolved) 0xFFFFCF4AL else 0xFFEAF2FAL
                        WeaponId.AnitoSpirit -> 0xFF6CF7DEL
                        WeaponId.AncestralFlame -> 0xFFFF6E38L
                        WeaponId.Sumpit -> 0xFF34D399L
                        WeaponId.Sibat -> 0xFFFFA94DL
                        WeaponId.Kampilan -> 0xFFFFB94DL
                        WeaponId.Pana -> 0xFF9AFF80L
                        WeaponId.Latigo -> 0xFFFF8A72L
                        WeaponId.Kalasag -> 0xFF4FB3FFL
                        else -> 0L
                    }
                    spawnFx(3, p.x, p.y, 0f, 0f, 0.18f, if (p.evolved) 11f else 8f, colorHint = fxColor, evolved = p.evolved)
                    if (p.kind == 5) {
                        val burnMult = if (hasSynergy("syn_hearth")) 1.25f else 1f
                        pools += WaterPool(p.x, p.y, 24f * areaMul, p.damage * 0.32f * burnMult, 1.6f * durationMul, 1.6f * durationMul, isEvolved(WeaponId.AncestralFlame), kind = 1)
                    } else if (p.kind == 6 && p.evolved) {
                        val mistR = 28f * areaMul
                        spawnFx(2, p.x, p.y, 0f, 0f, 0.28f, mistR * 0.8f, colorHint = 0xFF34D399L, evolved = true)
                        pools += WaterPool(p.x, p.y, mistR, p.damage * 0.42f, 2.2f * durationMul, 2.2f * durationMul, evolved = true, kind = 2)
                    }
                    p.pierce--
                    if (p.pierce <= 0) { used = true; break }
                }
            }
            if (used) {
                it.remove()
                if (projPool.size < 160) projPool.addLast(p)
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        val hpScaleDamage = progressiveIncomingDamageScale(time, config.mode.hpMul)
        var contact: Enemy? = null
        val frozen = freezeTimer > 0f
        val n = enemies.size
        val dailyFast = config.mode == GameMode.DailyChallenge && dailyMutatorIndex == 0
        val eventSpdMul = if ((activeEvent == WorldEventType.BloodMoon && config.mode != GameMode.BloodMoon) || dailyFast) 1.18f else 1f

        // Rebuild zero-allocation spatial hash over live enemies
        if (nextInCell.size < n) nextInCell = IntArray(max(n * 2, 256))
        cellHeads.fill(-1)
        for (idx in 0 until n) {
            val e = enemies[idx]
            if (e.dead) { nextInCell[idx] = -1; continue }
            val gx = floor(e.x / CELL_SIZE).toInt()
            val gy = floor(e.y / CELL_SIZE).toInt()
            val bucket = ((gx * 73856093) xor (gy * 19349663)) and (GRID_BUCKETS - 1)
            nextInCell[idx] = cellHeads[bucket]
            cellHeads[bucket] = idx
        }

        val knockDecay = exp(-9.5f * dt)
        val wrapDist = max(SPAWN_RADIUS * 2f, hypot(viewHalfW, viewHalfH) * 1.65f)
        val spawnRx = max(230f, viewHalfW + 26f)
        val spawnRy = max(310f, viewHalfH + 26f)

        for (idx in 0 until n) {
            val e = enemies[idx]
            if (e.dead) continue
            e.flash = max(0f, e.flash - dt)
            e.hitSquash = max(0f, e.hitSquash - 2.4f * dt)
            e.poolCd = max(0f, e.poolCd - dt)
            e.mistCd = max(0f, e.mistCd - dt)

            // DoT effects (burn / poison) with proper weapon damage attribution
            if (e.burnTimer > 0f) {
                e.burnTimer -= dt
                val burnDmg = min(e.hp.coerceAtLeast(0f), e.burnDps * dt)
                e.hp -= e.burnDps * dt
                if (burnDmg > 0f) weaponDamage[e.burnSource] = (weaponDamage[e.burnSource] ?: 0f) + burnDmg
                if (e.hp <= 0f) { kill(e); continue }
            }
            if (e.poisonTimer > 0f) {
                e.poisonTimer -= dt
                val poisonDmg = min(e.hp.coerceAtLeast(0f), e.poisonDps * dt)
                e.hp -= e.poisonDps * dt
                if (poisonDmg > 0f) weaponDamage[WeaponId.Sumpit] = (weaponDamage[WeaponId.Sumpit] ?: 0f) + poisonDmg
                if (e.hp <= 0f) { kill(e); continue }
            }
            e.slowTimer = max(0f, e.slowTimer - dt)

            if (!frozen) {
                if (e.type.boss && e.bossPhase == 0) {
                    e.bossIntroTimer -= dt
                    if (e.bossIntroTimer <= 0f) e.bossPhase = 1
                    continue
                }

                e.phase += dt * 3f
                var dx = px - e.x; var dy = py - e.y
                if (abs(dx) > 2f) e.facingLeft = dx < 0f
                val d = max(0.001f, hypot(dx, dy))
                dx /= d; dy /= d
                var sp = e.type.speed * (if (e.elite) 1.12f else 1f) * config.mode.speedMul * eventSpdMul
                if (e.poisonTimer > 0f) sp *= 0.78f
                if (e.slowTimer > 0f) sp *= 0.70f

                // Teleport ambush (Berbalang & AncientAswang Phase 3)
                if (e.teleportTelegraph > 0f) {
                    e.teleportTelegraph -= dt
                    if (e.teleportTelegraph <= 0f) {
                        spawnFx(10, e.x, e.y, 0f, 0f, 0.25f, e.radius * 1.4f)
                        e.x = e.teleportX
                        e.y = e.teleportY
                        e.teleportSettle = 0.35f
                        spawnFx(10, e.x, e.y, 0f, 0f, 0.28f, e.radius * 1.5f)
                    }
                    continue
                }
                if (e.teleportSettle > 0f) {
                    e.teleportSettle -= dt
                    continue
                }

                // Telegraphed Charging (Bungisngis, Tikbalang, Sigbin, Sarangay, Bosses)
                if (e.chargeActive > 0f) {
                    e.chargeActive -= dt
                    e.x += e.chargeVx * dt
                    e.y += e.chargeVy * dt
                    val dHero = hypot(px - e.x, py - e.y)
                    if (dHero < e.radius + 9f && (contact == null || e.type.damage > contact.type.damage)) contact = e
                    continue
                }
                if (e.chargeTelegraph > 0f) {
                    e.chargeTelegraph -= dt
                    if (e.chargeTelegraph <= 0f) {
                        val cSpeed = if (e.type.boss) 215f else 200f
                        e.chargeActive = if (e.type.boss) 0.62f else 0.50f
                        e.chargeVx = e.chargeVx * cSpeed
                        e.chargeVy = e.chargeVy * cSpeed
                        if (e.type.boss) { addTrauma(0.45f); cue(SoundCue.BossRoar) }
                    }
                    continue
                }

                // Major Boss State Machine Patterns
                if (e.type.boss) {
                    updateBossBehavior(e, dx, dy, d, dt, hpScaleDamage * bossAttackMultiplier(e))
                    sp *= (1f + 0.18f * (e.bossPhase - 1))
                } else {
                    val mod = updateCreatureBehavior(e, dx, dy, sp, d, dt, hpScaleDamage)
                    dx = mod.first; dy = mod.second; sp = mod.third
                }

                var sepX = 0f; var sepY = 0f
                val gx = floor(e.x / CELL_SIZE).toInt()
                val gy = floor(e.y / CELL_SIZE).toInt()
                val selfMass = if (e.type.boss) 0.15f else if (e.elite) 0.45f else 1f
                for (oy in -1..1) for (ox in -1..1) {
                    val bucket = (((gx + ox) * 73856093) xor ((gy + oy) * 19349663)) and (GRID_BUCKETS - 1)
                    var j = cellHeads[bucket]
                    while (j != -1) {
                        if (j != idx) {
                            val o = enemies[j]
                            if (!o.dead) {
                                val sx = e.x - o.x; val sy = e.y - o.y
                                val minD = e.radius + o.radius
                                val sd2 = sx * sx + sy * sy
                                if (sd2 < minD * minD) {
                                    if (sd2 <= 0.01f) {
                                        val a = (idx - j) * 2.3999632f + e.packAngle
                                        sepX += cos(a) * 95f * selfMass
                                        sepY += sin(a) * 95f * selfMass
                                    } else {
                                        val sd = sqrt(sd2)
                                        val push = (minD - sd) / minD
                                        val otherScale = if (o.type.boss) 1.6f else 1f
                                        sepX += (sx / sd) * push * 115f * selfMass * otherScale
                                        sepY += (sy / sd) * push * 115f * selfMass * otherScale
                                    }
                                }
                            }
                        }
                        j = nextInCell[j]
                    }
                }
                e.x += (dx * sp + sepX + e.knockX * 6f) * dt
                e.y += (dy * sp + sepY + e.knockY * 6f) * dt
                e.knockX *= knockDecay; e.knockY *= knockDecay
                if (d > wrapDist && !e.type.boss && !e.elite) {
                    val a = atan2(faceY, faceX) + (spawnRng.nextFloat() - 0.5f) * 2.2f
                    e.x = px + cos(a) * spawnRx; e.y = py + sin(a) * spawnRy
                }
            }
            val dToHero = hypot(px - e.x, py - e.y)
            if (dToHero < e.radius + 9f && (contact == null || e.type.damage > contact.type.damage)) contact = e
        }

        for (i in enemies.indices.reversed()) {
            val e = enemies[i]
            if (e.dead) {
                enemies.removeAt(i)
                if (enemyPool.size < 96) enemyPool.addLast(e)
            }
        }
        props.removeAll { it.dead }
        if (contact != null && iFrames <= 0f) {
            val impactScale = when {
                contact.type.boss -> bossAttackMultiplier(contact)
                contact.elite -> 1.10f
                else -> 1f
            }
            hurt(contact.type.damage * hpScaleDamage * impactScale, heavyImpact = contact.type.boss || contact.elite)
        }
    }

    /** Unique per-creature movement and attack patterns. Returns modified (dx, dy, speed). */
    private fun updateCreatureBehavior(e: Enemy, dxIn: Float, dyIn: Float, spIn: Float, d: Float, dt: Float, hpScaleDamage: Float): Triple<Float, Float, Float> {
        var dx = dxIn; var dy = dyIn
        var sp = spIn
        val attackDamageScale = hpScaleDamage * if (e.elite) 1.10f else 1f

        when (e.type) {
            EnemyType.Tiyanak -> {
                // Fast erratic darting jitter
                val j = sin(e.phase * 2.6f) * 0.45f
                val ndx = dx - dy * j; val ndy = dy + dx * j
                val nl = max(0.001f, hypot(ndx, ndy)); dx = ndx / nl; dy = ndy / nl
                if (d < 110f) sp *= 1.25f
            }
            EnemyType.Duwende -> {
                // Coordinated pack flanking offset
                if (d > 48f) {
                    val flank = sin(e.packAngle) * 0.45f
                    val ndx = dx - dy * flank; val ndy = dy + dx * flank
                    val nl = max(0.001f, hypot(ndx, ndy)); dx = ndx / nl; dy = ndy / nl
                }
            }
            EnemyType.Nuno -> {
                // Earth hazard spawner
                e.actionCd -= dt
                if (e.actionCd <= 0f && d < 220f) {
                    e.actionCd = if (e.elite) 3.4f else 4.8f
                    val spikes = if (e.elite) 3 else 1
                    repeat(spikes) { k ->
                        val offX = if (k == 0) 0f else (rng.nextFloat() - 0.5f) * 75f
                        val offY = if (k == 0) 0f else (rng.nextFloat() - 0.5f) * 75f
                        groundHazards += GroundHazard(0, px + offX, py + offY, 26f, e.type.damage * attackDamageScale, 0.85f, 3.2f, 3.2f)
                    }
                }
            }
            EnemyType.Bungisngis -> {
                e.actionCd -= dt
                if (e.actionCd <= 0f && d < 180f) {
                    e.actionCd = 4.6f
                    e.chargeTelegraph = 0.65f
                    e.chargeVx = dx; e.chargeVy = dy
                    cue(SoundCue.Warning)
                }
            }
            EnemyType.Tikbalang -> {
                sp *= 1f + 0.40f * max(0f, sin(e.phase * 0.5f))
                if (e.elite) {
                    e.actionCd -= dt
                    if (e.actionCd <= 0f && d < 220f) {
                        e.actionCd = 3.9f
                        e.chargeTelegraph = 0.7f
                        e.chargeVx = dx; e.chargeVy = dy
                        cue(SoundCue.Warning)
                    }
                }
            }
            EnemyType.Kapre -> {
                e.actionCd -= dt
                if (e.actionCd <= 0f && d < 150f) {
                    e.actionCd = if (e.elite) 3.8f else 5.2f
                    val slamR = if (e.elite) 68f else 48f
                    bossStrikes += BossStrike(e.x, e.y, slamR, e.type.damage * attackDamageScale, 0.95f, 0.95f)
                    if (e.elite && enemies.size < MAX_ENEMIES) {
                        spawnEnemy(EnemyType.Nuno, e.x + 28f, e.y, difficultyHpMul(), false)
                    }
                }
            }
            EnemyType.Manananggal -> {
                val w = sin(e.phase) * 0.7f
                val ndx = dx - dy * w; val ndy = dy + dx * w
                val nl = max(0.001f, hypot(ndx, ndy)); dx = ndx / nl; dy = ndy / nl
                e.shootCd -= dt
                if (e.shootCd <= 0f && d in 80f..250f) {
                    e.shootCd = if (e.elite) 2.1f else 3.1f
                    val shots = if (e.elite) 3 else 1
                    val baseA = atan2(py - e.y, px - e.x)
                    for (s in 0 until shots) {
                        val a = baseA + (s - (shots - 1) / 2f) * 0.25f
                    spawnProj(e.x, e.y, cos(a) * 105f, sin(a) * 105f, e.type.damage * attackDamageScale, 3.6f, 1, 1, null)
                    }
                }
            }
            EnemyType.Sigbin -> {
                // Erratic zig-zag scuttle; elite charges aim straight at player before zig-zag
                val rawDx = dx; val rawDy = dy
                val zig = sin(e.phase * 1.9f) * 0.85f
                val ndx = dx - dy * zig; val ndy = dy + dx * zig
                val nl = max(0.001f, hypot(ndx, ndy)); dx = ndx / nl; dy = ndy / nl
                if (e.elite) {
                    e.actionCd -= dt
                    if (e.actionCd <= 0f && d < 210f) {
                        e.actionCd = 4.0f; e.chargeTelegraph = 0.65f; e.chargeVx = rawDx; e.chargeVy = rawDy; cue(SoundCue.Warning)
                    }
                }
            }
            EnemyType.Batibat -> {
                e.actionCd -= dt
                if (e.actionCd <= 0f && d < 185f) {
                    e.actionCd = 5.4f
                    groundHazards += GroundHazard(1, e.x, e.y, 44f, 6f * attackDamageScale, 0.7f, 4.5f, 4.5f)
                }
            }
            EnemyType.Aswang -> {
                // Deceptive lateral shapeshift dash every ~2.5s
                val weave = if ((e.phase % 4f) > 3.2f) 1.6f else 0.35f
                val side = if (((e.phase / 4f).toInt() and 1) == 0) 1f else -1f
                val ndx = dx - dy * weave * side; val ndy = dy + dx * weave * side
                val nl = max(0.001f, hypot(ndx, ndy)); dx = ndx / nl; dy = ndy / nl
                if ((e.phase % 4f) > 3.2f) sp *= 1.45f
                if (e.elite) {
                    e.shootCd -= dt
                    if (e.shootCd <= 0f && d < 220f) {
                        e.shootCd = 2.8f
                        spawnProj(e.x, e.y, dx * 125f, dy * 125f, e.type.damage * attackDamageScale, 3.2f, 1, 3, null)
                    }
                }
            }
            EnemyType.Balbal -> {
                // Blood frenzy below 65% HP
                if (e.hp < e.maxHp * 0.65f) sp *= 1.42f
            }
            EnemyType.Berbalang -> {
                // Astral teleportation ambush with distinct purple portal telegraph (not a damaging strike ring)
                e.actionCd -= dt
                if (e.actionCd <= 0f && d in 90f..260f) {
                    e.actionCd = 5.5f
                    val a = atan2(py - e.y, px - e.x) + (rng.nextFloat() - 0.5f) * 1.4f
                    e.teleportX = px + cos(a) * 85f
                    e.teleportY = py + sin(a) * 85f
                    e.teleportTelegraph = 0.75f
                    spawnFx(10, e.teleportX, e.teleportY, 0f, 0f, 0.75f, e.radius * 1.7f, colorHint = 0xFFC06EFFL)
                }
            }
            EnemyType.Sarangay -> {
                if (e.elite) {
                    e.actionCd -= dt
                    if (e.actionCd <= 0f && d < 220f) {
                        e.actionCd = 4.2f; e.chargeTelegraph = 0.7f; e.chargeVx = dx; e.chargeVy = dy; cue(SoundCue.Warning)
                    }
                }
            }
            else -> {}
        }

        if (e.type.ranged && e.type != EnemyType.Manananggal) {
            if (d < 145f) { dx = -dx * 0.6f; dy = -dy * 0.6f } else if (d < 190f) { dx = 0f; dy = 0f }
            e.shootCd -= dt
            if (e.shootCd <= 0f && d < 260f) {
                e.shootCd = 2.6f
                spawnProj(e.x, e.y, (px - e.x) / d * 98f, (py - e.y) / d * 98f, e.type.damage * attackDamageScale, 4f, 1, 1, null)
            }
        }
        return Triple(dx, dy, sp)
    }

    /** Multi-phase telegraphed attacks for all 5 Major Bosses. */
    private fun updateBossBehavior(e: Enemy, dx: Float, dy: Float, d: Float, dt: Float, hpScaleDamage: Float) {
        e.actionCd -= dt
        if (e.actionCd > 0f) return
        val p2 = e.bossPhase >= 2
        val baseAng = atan2(dy, dx)

        when (e.type) {
            EnemyType.Bakunawa -> {
                e.actionCd = if (p2) 2.4f else 3.5f
                val orbs = if (p2) 10 else 6
                for (k in 0 until orbs) {
                    val a = baseAng + k * (2f * PI.toFloat() / orbs)
                    spawnProj(e.x, e.y, cos(a) * 122f, sin(a) * 122f, 16f * hpScaleDamage, 4f, 1, 3, null)
                }
                val strikes = if (p2) 3 else 1
                repeat(strikes) {
                    bossStrikes += BossStrike(px + (rng.nextFloat() - 0.5f) * 70f, py + (rng.nextFloat() - 0.5f) * 70f, 44f, 22f * hpScaleDamage, 1.15f, 1.15f, bossOwned = true)
                }
                if (p2 && rng.nextFloat() < 0.45f) {
                    e.chargeTelegraph = 0.75f; e.chargeVx = dx; e.chargeVy = dy; cue(SoundCue.Warning)
                }
            }
            EnemyType.MariaMakiling -> {
                e.actionCd = if (p2) 2.7f else 3.6f
                // Nature thorn hazards + petal-gale fan + forest wisp summons
                val ringCount = if (p2) 3 else 2
                repeat(ringCount) {
                    groundHazards += GroundHazard(2, px + (rng.nextFloat() - 0.5f) * 95f, py + (rng.nextFloat() - 0.5f) * 95f, 34f, 12f * hpScaleDamage, 0.9f, 4.5f, 4.5f)
                }
                val petals = if (p2) 7 else 5
                for (k in 0 until petals) {
                    val a = baseAng + (k - (petals - 1) / 2f) * 0.24f
                    spawnProj(e.x, e.y, cos(a) * 115f, sin(a) * 115f, 14f * hpScaleDamage, 4f, 1, 1, null)
                }
                if (enemies.size < MAX_ENEMIES - 4 && rng.nextFloat() < 0.55f) {
                    val sa = rng.nextFloat() * 6.283f
                    spawnEnemy(EnemyType.Engkanto, e.x + cos(sa) * 42f, e.y + sin(sa) * 42f, difficultyHpMul() * 0.7f, false)
                }
            }
            EnemyType.SarimanokGuardian -> {
                e.actionCd = if (p2) 2.3f else 3.3f
                // Telegraphed aerial dive lane + iridescent feather barrage
                val laneLen = 280f
                val bx2 = e.x + cos(baseAng) * laneLen
                val by2 = e.y + sin(baseAng) * laneLen
                bossBeams += BossBeam(e.x, e.y, bx2, by2, 30f, 22f * hpScaleDamage, 1.05f, 1.05f, 0.28f, kind = 1, bossOwned = true)
                val feathers = if (p2) 12 else 8
                for (k in 0 until feathers) {
                    val a = baseAng + k * (2f * PI.toFloat() / feathers)
                    spawnProj(e.x, e.y, cos(a) * 135f, sin(a) * 135f, 15f * hpScaleDamage, 3.8f, 1, 3, null)
                }
                if (p2) {
                    e.chargeTelegraph = 0.70f; e.chargeVx = dx; e.chargeVy = dy; cue(SoundCue.Warning)
                }
            }
            EnemyType.ApolakiTrial -> {
                e.actionCd = if (p2) 2.4f else 3.4f
                // Cross-sunbeam lasers (telegraphed) + Solar Flare outer ring
                val rays = if (p2) 4 else 2
                for (r in 0 until rays) {
                    val ang = baseAng + r * (PI.toFloat() / rays)
                    val len = 300f
                    bossBeams += BossBeam(
                        e.x - cos(ang) * len, e.y - sin(ang) * len,
                        e.x + cos(ang) * len, e.y + sin(ang) * len,
                        22f, 24f * hpScaleDamage, 1.15f, 1.15f, 0.30f, kind = 0, bossOwned = true
                    )
                }
                bossStrikes += BossStrike(px, py, 48f, 24f * hpScaleDamage, 1.1f, 1.1f, bossOwned = true)
                if (d < 220f && rng.nextFloat() < 0.5f) {
                    e.chargeTelegraph = 0.70f; e.chargeVx = dx; e.chargeVy = dy; cue(SoundCue.Warning)
                }
            }
            EnemyType.AncientAswang -> {
                when (e.bossPhase) {
                    1 -> {
                        e.actionCd = 3.0f
                        e.chargeTelegraph = 0.65f; e.chargeVx = dx; e.chargeVy = dy; cue(SoundCue.Warning)
                        for (k in -2..2) {
                            val a = baseAng + k * 0.25f
                            spawnProj(e.x, e.y, cos(a) * 120f, sin(a) * 120f, 15f * hpScaleDamage, 3.6f, 1, 3, null)
                        }
                    }
                    2 -> {
                        e.actionCd = 2.6f
                        if (enemies.size < MAX_ENEMIES - 3) {
                            spawnEnemy(EnemyType.Aswang, e.x + 40f, e.y, difficultyHpMul() * 0.85f, false)
                        }
                        repeat(2) {
                            bossStrikes += BossStrike(px + (rng.nextFloat() - 0.5f) * 80f, py + (rng.nextFloat() - 0.5f) * 80f, 44f, 22f * hpScaleDamage, 1.05f, 1.05f, bossOwned = true)
                        }
                    }
                    else -> {
                        // Phase 3: Eclipse Horror astral teleport + radial blood nova
                        e.actionCd = 2.1f
                        val ta = rng.nextFloat() * 6.283f
                        e.teleportX = px + cos(ta) * 110f
                        e.teleportY = py + sin(ta) * 110f
                        e.teleportTelegraph = 0.75f
                        bossStrikes += BossStrike(e.teleportX, e.teleportY, 38f, 18f * hpScaleDamage, 0.8f, 0.8f, bossOwned = true)
                        for (k in 0 until 10) {
                            val a = k * (2f * PI.toFloat() / 10f)
                            spawnProj(e.x, e.y, cos(a) * 135f, sin(a) * 135f, 16f * hpScaleDamage, 3.5f, 1, 3, null)
                        }
                    }
                }
            }
            else -> {}
        }
    }

    private fun hurt(rawAmount: Float, heavyImpact: Boolean = false) {
        if (dashTimer > 0f) return
        var incoming = rawAmount
        val guardLevel = weaponLevel(WeaponId.Kalasag)
        if (guardLevel > 0 && kalasagGuardCooldown <= 0f) {
            val evolved = isEvolved(WeaponId.Kalasag)
            val formationBonus = if (hasSynergy("syn_lapu")) 0.08f else 0f
            val block = (0.12f + guardLevel * 0.035f + formationBonus + (if (evolved) 0.07f else 0f)).coerceAtMost(0.55f)
            incoming *= 1f - block
            kalasagGuardCooldown = max(2.6f, 5.2f - 0.42f * guardLevel) * (if (formationBonus > 0f) 0.82f else 1f) * (if (evolved) 0.80f else 1f)
            spawnFx(2, px, py, 0f, 0f, 0.20f, 56f + 4f * guardLevel, colorHint = 0xFF4FB3FFL, evolved = evolved)
            cue(SoundCue.AntingPulse)
        }
        val reduced = incoming * (1f - damageReduction)
        if (shieldHp > 0f) {
            val absorbed = min(shieldHp, reduced)
            shieldHp -= absorbed
            val leftover = reduced - absorbed
            if (shieldHp <= 0f) {
                spawnFx(2, px, py, 0f, 0f, 0.32f, 95f, 0xFF4FB3FF)
                for (e in enemies) if (!e.dead && dist2(e.x - px, e.y - py) < 95f * 95f) damage(e, 28f * might, 80f, null)
            }
            if (leftover <= 0.1f) {
                iFrames = 0.4f
                return
            }
            hp -= leftover
        } else {
            hp -= reduced
        }
        noHitStreakSec = 0f
        if (bossAlive) bossNoHitFlag = false
        iFrames = 0.7f
        hurtFlash = if (heavyImpact) 0.34f else 0.25f
        addTrauma(if (heavyImpact) 0.76f else 0.55f)
        hitStop(0.045f)
        triggerFlash(2, if (heavyImpact) 0.30f else 0.22f)
        cue(SoundCue.Hurt)
    }

    private fun updatePickups(dt: Float) {
        val r2 = pickupRadius * pickupRadius
        var magnetTriggered = false
        var rosaryTriggered = false
        val pullSpeedBase = max(340f, moveSpeed * 2.25f)

        for (i in pickups.indices.reversed()) {
            val g = pickups[i]
            val d2 = dist2(g.x - px, g.y - py)
            if (!g.pulled && g.kind != 3 && d2 < r2) g.pulled = true
            if (g.pulled) {
                val d = max(0.001f, sqrt(d2))
                if (g.pullDelay > 0f) {
                    g.pullDelay -= dt
                    g.x -= (px - g.x) / d * 65f * dt
                    g.y -= (py - g.y) / d * 65f * dt
                } else {
                    val sp = pullSpeedBase + 170f * (1f - min(1f, d / 120f))
                    g.x += (px - g.x) / d * sp * dt; g.y += (py - g.y) / d * sp * dt
                }
            }
            val collectR = if (g.kind == 3) 20f else 11f
            if (d2 < collectR * collectR) {
                when (g.kind) {
                    0 -> { gainXp(max(1, (g.value * xpGainMul).roundToInt())); cue(SoundCue.GemPickup) }
                    1 -> { coinsEarned += g.value; cue(SoundCue.CoinPickup) }
                    2 -> { hp = min(maxHp, hp + g.value); cue(SoundCue.Heal) }
                    3 -> queuedChests.addLast(g.value to g.tier)
                    4 -> magnetTriggered = true
                    5 -> rosaryTriggered = true
                    6 -> { freezeTimer = 7f; cue(SoundCue.Freeze); showBanner("ORASAN · ENEMIES FROZEN") }
                    7 -> { fragmentsEarned += g.value; cue(SoundCue.GemPickup); pushToast("+${g.value} COSMETIC FRAGMENTS") }
                }
                pickups.removeAt(i)
                if (pickupPool.size < 256) pickupPool.addLast(g)
            }
        }
        if (magnetTriggered) {
            for (p in pickups) if (p.kind in setOf(0, 1, 7)) { p.pulled = true; p.pullDelay = 0.08f }
            cue(SoundCue.Purify)
            showBanner("BATOBALANI · MAGNET")
        }
        if (rosaryTriggered) {
            addTrauma(0.7f)
            triggerFlash(1, 0.30f)
            cue(SoundCue.Purify)
            spawnFx(4, px, py, 0f, 0f, 0.45f, 360f)
            for (e in enemies) if (!e.type.boss && !e.dead && dist2(e.x - px, e.y - py) < 320f * 320f) kill(e)
            showBanner("SINAG · NIGHT PURIFIED")
        }
        if (queuedChests.isNotEmpty() && state == RunState.Playing) {
            val (cCount, cTier) = queuedChests.removeFirst()
            openChest(cCount, cTier)
        }
        condenseExcessPickups()
        if (projectiles.size > 320) projectiles.subList(0, projectiles.size - 320).clear()
        if (fx.size > 180) fx.subList(0, fx.size - 180).clear()
        if (decals.size > 24) decals.subList(0, decals.size - 24).clear()
        if (pools.size > 36) pools.subList(0, pools.size - 36).clear()
        if (flasks.size > 30) flasks.subList(0, flasks.size - 30).clear()
        if (bossStrikes.size > 14) bossStrikes.subList(0, bossStrikes.size - 14).clear()
        if (bossBeams.size > 10) bossBeams.subList(0, bossBeams.size - 10).clear()
        if (groundHazards.size > 18) groundHazards.subList(0, groundHazards.size - 18).clear()
    }

    /** Condenses oldest XP gems / coins when pickups exceed 450 without ever deleting Chests or powerups. */
    private fun condenseExcessPickups() {
        if (pickups.size <= 450) return
        var targetGem: Pickup? = null
        var targetCoin: Pickup? = null
        for (i in pickups.indices) {
            val p = pickups[i]
            if (p.kind == 0 && targetGem == null) targetGem = p
            else if (p.kind == 1 && targetCoin == null) targetCoin = p
            if (targetGem != null && targetCoin != null) break
        }
        var idx = 0
        while (pickups.size > 420 && idx < pickups.size) {
            val p = pickups[idx]
            if (p.kind == 0 && targetGem != null && p !== targetGem) {
                targetGem.value += p.value
                pickups.removeAt(idx)
                if (pickupPool.size < 256) pickupPool.addLast(p)
                continue
            }
            idx++
        }
        idx = 0
        while (pickups.size > 450 && idx < pickups.size) {
            val p = pickups[idx]
            if (p.kind == 1 && targetCoin != null && p !== targetCoin) {
                targetCoin.value += p.value
                pickups.removeAt(idx)
                if (pickupPool.size < 256) pickupPool.addLast(p)
                continue
            }
            idx++
        }
    }

    private fun gainXp(v: Int) {
        if (v <= 0) return
        xp += v
        totalXpEarned += v
        while (xp >= xpTarget) { xp -= xpTarget; level++; pendingLevelUps++ }
    }

    // ---------------------------------------------------------------- level up, reroll & chests

    private fun rollUpgradeRarity(): Rarity {
        val (r, _) = FolkloreLootEngine.rollRarity(lootRng, 0, (luckFactor - 1f).coerceAtLeast(0f))
        return r
    }

    private fun openLevelUp() {
        pendingLevelUps--
        buildLevelChoices()
        cue(SoundCue.LevelUp)
        if (config.specialAnim == SpecialAnimId.SolarEntrance || config.specialAnim == SpecialAnimId.CelestialHerald) {
            specialAnimPulse = 0.6f
            specialAnimKind = if (config.specialAnim == SpecialAnimId.CelestialHerald) 3 else 1
            spawnFx(11, px, py, 0f, 0f, 0.35f, 65f, colorHint = 0xFFFFCF4AL, evolved = true)
        }
        state = RunState.LevelUp
        revision++
    }

    fun reroll(): Boolean {
        if (state != RunState.LevelUp || rerollsLeft <= 0) return false
        rerollsLeft--
        val prevIds = choices.map { it.id }.toSet()
        buildLevelChoices(avoidIds = prevIds)
        revision++
        return true
    }

    private fun buildLevelChoices(avoidIds: Set<String> = emptySet()) {
        val opts = ArrayList<Upgrade>()
        for ((w, l) in weapons) if (l < MAX_LEVEL) {
            val rar = rollUpgradeRarity()
            val gain = if (rar == Rarity.Legendary && l + 2 <= MAX_LEVEL) 2 else 1
            val targetLvl = min(MAX_LEVEL, l + gain)
            val bonusCoins = if (rar == Rarity.Epic) 15 else if (rar == Rarity.Legendary) 25 else 0
            val bonusHeal = if (rar == Rarity.Rare || rar == Rarity.Epic) 15f else 0f
            val baseNote = when {
                targetLvl == MAX_LEVEL && passiveLevel(w.partner) > 0 -> "Lv5! Open a Chest to EVOLVE → ${w.evolvedTitle}."
                targetLvl == MAX_LEVEL -> "Max level. Pair with ${w.partner.title} + Chest to evolve."
                else -> "Stronger ${w.title}."
            }
            val extra = buildList {
                if (gain > 1) add("+$gain Levels!")
                if (bonusHeal > 0f) add("+${bonusHeal.toInt()} HP")
                if (bonusCoins > 0) add("+${bonusCoins}c")
            }.joinToString(" · ")
            opts += Upgrade(
                "w$w",
                "${w.title} Lv$targetLvl",
                if (extra.isNotEmpty()) "$extra · $baseNote" else baseNote,
                w, null, 1, gain, rar, bonusCoins, bonusHeal
            )
        }
        if (weapons.size < MAX_WEAPONS) for (w in WeaponId.entries) if (w !in weapons) {
            val synMatch = WeaponSynergies.firstOrNull { (it.weaponA == w && it.weaponB in weapons) || (it.weaponB == w && it.weaponA in weapons) }
            val rar = if (synMatch != null) Rarity.Rare else if (lootRng.nextFloat() < 0.28f * luckFactor) Rarity.Uncommon else Rarity.Common
            val note = if (synMatch != null) "${w.blurb} [Synergy: ${synMatch.title}]" else w.blurb
            opts += Upgrade("nw$w", "New: ${w.title}", note, w, null, 0, 1, rar)
        }
        for ((p, l) in passives) if (l < p.maxLevel) {
            val rar = rollUpgradeRarity()
            val gain = if (rar == Rarity.Legendary && l + 2 <= p.maxLevel) 2 else 1
            val targetLvl = min(p.maxLevel, l + gain)
            val bonusCoins = if (rar == Rarity.Epic) 15 else if (rar == Rarity.Legendary) 25 else 0
            val bonusHeal = if (rar == Rarity.Rare || rar == Rarity.Epic) 15f else 0f
            val extra = buildList {
                if (gain > 1) add("+$gain Levels!")
                if (bonusHeal > 0f) add("+${bonusHeal.toInt()} HP")
                if (bonusCoins > 0) add("+${bonusCoins}c")
            }.joinToString(" · ")
            opts += Upgrade(
                "p$p",
                "${p.title} Lv$targetLvl",
                if (extra.isNotEmpty()) "$extra · ${p.blurb}" else p.blurb,
                null, p, 3, gain, rar, bonusCoins, bonusHeal
            )
        }
        if (passives.size < MAX_PASSIVES) for (p in PassiveId.entries) if (p !in passives) {
            val partner = WeaponId.entries.firstOrNull { it.partner == p }
            val rar = if (partner != null && partner in weapons) Rarity.Rare else Rarity.Common
            val hint = if (partner != null) "${p.blurb} (Evolves ${partner.title})" else p.blurb
            opts += Upgrade("np$p", "New: ${p.title}", hint, null, p, 2, 1, rar)
        }
        opts.shuffle(lootRng)
        val picked = if (avoidIds.isNotEmpty() && opts.size > 3) {
            val fresh = opts.filter { it.id !in avoidIds }
            val rem = opts.filter { it.id in avoidIds }
            (fresh + rem).take(3).toMutableList()
        } else {
            opts.take(3).toMutableList()
        }
        if (picked.isEmpty()) {
            picked += Upgrade("heal", "Suman", "Restore 45 HP.", null, null, 4, 1, Rarity.Uncommon)
            picked += Upgrade("coin", "Barya Jackpot", "+50 coins.", null, null, 5, 1, Rarity.Rare)
            picked += Upgrade("surge", "Diwa Surge", "+4% Might, +2% Speed & +15 HP.", null, null, 7, 1, Rarity.Epic, bonusHeal = 15f)
        }
        choices = picked
    }

    private fun openChest(count: Int, tier: Rarity) {
        val granted = ArrayList<Upgrade>()
        repeat(count) {
            val evo = weapons.keys.firstOrNull { canEvolve(it) }
            if (evo != null) {
                evolvedWeapons += evo
                granted += Upgrade("evo$evo", "EVOLVED: ${evo.evolvedTitle}", evo.evolveBlurb, evo, null, 6, 1, Rarity.Legendary)
            } else {
                val pool = ArrayList<Upgrade>()
                for ((w, l) in weapons) if (l < MAX_LEVEL) pool += Upgrade("w$w", "${w.title} Lv${l + 1}", w.blurb, w, null, 1, 1, tier)
                for ((p, l) in passives) if (l < p.maxLevel) pool += Upgrade("p$p", "${p.title} Lv${l + 1}", p.blurb, null, p, 3, 1, tier)
                if (pool.isNotEmpty()) {
                    val u = pool[lootRng.nextInt(pool.size)]
                    applyUpgrade(u)
                    granted += u
                } else {
                    granted += Upgrade("coin", "Barya Chest", "+30 coins", null, null, 5, 1, tier)
                    coinsEarned += 30
                }
            }
        }
        chestTier = if (granted.any { it.kind == 6 } && tier == Rarity.Common) Rarity.Rare else tier
        chestBonusCoins = when (chestTier) {
            Rarity.Legendary -> 85
            Rarity.Epic -> 55
            Rarity.Rare -> 38
            Rarity.Uncommon -> 26
            else -> 18
        } + lootRng.nextInt(18)
        coinsEarned += chestBonusCoins
        hp = min(maxHp, hp + 20f)
        chestRewards = granted
        cue(SoundCue.ChestShake)
        state = RunState.Chest
        revision++
    }

    fun dismissChest() {
        if (state != RunState.Chest) return
        chestRewards = emptyList()
        state = RunState.Playing
        if (queuedChests.isNotEmpty()) {
            val (nextCount, nextTier) = queuedChests.removeFirst()
            openChest(nextCount, nextTier)
        } else if (pendingLevelUps > 0) {
            openLevelUp()
        }
        revision++
    }

    fun choose(index: Int) {
        if (state != RunState.LevelUp) return
        val u = choices.getOrNull(index) ?: return
        applyUpgrade(u)
        choices = emptyList()
        state = RunState.Playing
        if (queuedChests.isNotEmpty()) {
            val (nextCount, nextTier) = queuedChests.removeFirst()
            openChest(nextCount, nextTier)
        } else if (pendingLevelUps > 0) {
            openLevelUp()
        }
        revision++
    }

    private fun applyUpgrade(u: Upgrade) {
        when (u.kind) {
            0 -> { weapons[u.weapon!!] = 1; weaponTimer[u.weapon] = 0f; if (u.weapon !in weaponDamage) weaponDamage[u.weapon] = 0f }
            1 -> weapons[u.weapon!!] = min(MAX_LEVEL, weaponLevel(u.weapon) + u.levelsGain)
            2 -> passives[u.passive!!] = 1
            3 -> passives[u.passive!!] = min(u.passive.maxLevel, passiveLevel(u.passive) + u.levelsGain)
            4 -> hp = min(maxHp, hp + 45f)
            5 -> coinsEarned += 50
            6 -> evolvedWeapons += u.weapon!!
            7 -> endlessSurgeStacks++
        }
        if (u.bonusCoins > 0) coinsEarned += u.bonusCoins
        if (u.bonusHeal > 0f) hp = min(maxHp, hp + u.bonusHeal)
        if ((u.kind == 2 || u.kind == 3) && u.passive == PassiveId.Buhay) hp = min(maxHp, hp + 20f * u.levelsGain)
        if ((u.kind == 2 || u.kind == 3) && u.passive == PassiveId.Kalasag) hp = min(maxHp, hp + 10f * u.levelsGain)
    }

    fun abandon() {
        if (state == RunState.Playing || state == RunState.LevelUp || state == RunState.Chest) {
            state = RunState.Lost
            revision++
        }
    }

    val won get() = state == RunState.Won

    fun rewardXp(): Int = min(220, kills / 5 + (time / 5.5f).toInt() + (if (won) 50 else 0) + bossesSlainCount * 20)
    fun rewardCoins(): Int = min(
        900,
        ((coinsEarned + (if (won) 110 else 0) + bossesSlainCount * 65 + kills / 18) * config.mode.rewardMul).roundToInt()
    )

    // Pool Helpers
    private fun spawnProj(
        x: Float, y: Float, vx: Float, vy: Float, damage: Float, life: Float,
        pierce: Int, kind: Int, source: WeaponId?, homing: Boolean = false, evolved: Boolean = false
    ) {
        val p = if (projPool.isNotEmpty()) projPool.removeFirst() else Projectile()
        p.reset(x, y, vx, vy, damage, life, pierce, kind, source, homing, evolved)
        projectiles += p
    }

    private fun spawnPickup(x: Float, y: Float, kind: Int, value: Int, tier: Rarity = Rarity.Common) {
        val p = if (pickupPool.isNotEmpty()) pickupPool.removeFirst() else Pickup()
        p.reset(x, y, kind, value, tier)
        pickups += p
    }

    private fun spawnFx(
        kind: Int, x: Float, y: Float, x2: Float, y2: Float,
        maxLife: Float, size: Float, colorHint: Long = 0L, evolved: Boolean = false
    ) {
        val f = if (fxPool.isNotEmpty()) fxPool.removeFirst() else Fx()
        f.reset(kind, x, y, x2, y2, maxLife, size, colorHint, evolved)
        fx += f
    }

    private fun spawnPopup(x: Float, y: Float, value: Int, critical: Boolean, isHeal: Boolean = false) {
        if (!showDamageNumbers || popups.size >= 38) return
        val pop = if (popupPool.isNotEmpty()) popupPool.removeFirst() else DamagePopup()
        pop.x = x; pop.y = y; pop.value = value; pop.critical = critical
        pop.vx = if (floatingPopupsEnabled) (rng.nextFloat() - 0.5f) * 26f else 0f
        pop.vy = if (!floatingPopupsEnabled) 0f else if (critical) -46f else -34f
        pop.life = if (floatingPopupsEnabled) 0.58f else 0.42f
        pop.isHeal = isHeal
        popups += pop
    }

    private fun pointToSegmentDist(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1; val dy = y2 - y1
        val l2 = dx * dx + dy * dy
        if (l2 < 1e-4f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / l2).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }

    private fun dist2(dx: Float, dy: Float) = dx * dx + dy * dy
}
