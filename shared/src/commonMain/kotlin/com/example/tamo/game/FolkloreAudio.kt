package com.example.tamo.game

import androidx.compose.runtime.Composable
import kotlin.math.*
import kotlin.random.Random

enum class SoundCue {
    Salt, Slash, Lightning, WaterSplash, Balisong, AntingPulse,
    Hit, Kill, GemPickup, CoinPickup, Heal, Hurt,
    LevelUp, ChestTick, ChestShake, ChestEscalate, ChestCoinTick, ChestOpen, BossRoar, Warning,
    Purify, Freeze, Revive, StartRun, ButtonClick,
    RevealCommon, RevealUncommon, RevealRare, RevealEpic, RevealLegendary,
    AchievementUnlock
}

/**
 * Pure-Kotlin 44.1 kHz procedural synthesizer & bus mixer for Bukang-Liwayway.
 * Implements `Master <- Music <- MusicDuck, SFX`, squared slider-to-gain mapping,
 * 3-layer Philippine-folklore adaptive music (kulintang bronze gongs, agung bass,
 * dabakan drum & bamboo percussion) with hysteresis, musical pentatonic SFX variation,
 * and soft master limiting (<= -1 dBTP true peak ceiling).
 */
class FolkloreAudioMixer(val sampleRate: Int = 44100) {
    companion object {
        const val MAX_VOICES = 16
        const val BASE_BPM = 116f
        private val GEM_PENTATONIC = floatArrayOf(
            587.33f, 698.46f, 783.99f, 880.00f, 1046.50f, 1174.66f, 1396.91f, 1567.98f
        )
        private val CHEST_TICK_SCALE = floatArrayOf(
            523.25f, 587.33f, 659.25f, 739.99f, 880.00f, 987.77f, 1174.66f, 1318.51f, 1479.98f, 1760.00f, 1975.53f
        )
        // 32-step (4-bar, 8 eighth notes/bar) composed D-minor kulintang melody (-1f = breathe rest)
        private val EXPLORE_MELODY = floatArrayOf(
            587.33f, -1f, 698.46f, 659.25f, 587.33f, -1f, 523.25f, 440.00f,
            392.00f, -1f, 440.00f, 523.25f, 587.33f, -1f, -1f, 440.00f,
            698.46f, -1f, 783.99f, 698.46f, 659.25f, 587.33f, 523.25f, -1f,
            440.00f, -1f, 523.25f, 440.00f, 392.00f, -1f, 329.63f, -1f
        )
        // Driving battle counter-melody adding urgent pickup notes on combat & bosses
        private val COMBAT_COUNTER = floatArrayOf(
            293.66f, 440.00f, 349.23f, 440.00f, 293.66f, 440.00f, 392.00f, 440.00f,
            233.08f, 349.23f, 293.66f, 349.23f, 261.63f, 392.00f, 329.63f, 392.00f,
            293.66f, 440.00f, 349.23f, 523.25f, 440.00f, 392.00f, 349.23f, 329.63f,
            220.00f, 329.63f, 293.66f, 349.23f, 329.63f, 293.63f, 261.63f, 220.00f
        )
        // A separate, more memorable upper-register phrase for the combat layer.
        // Keeping it distinct from the counter-line avoids the old doubled-note sound.
        private val COMBAT_MELODY = floatArrayOf(
            880.00f, -1f, 783.99f, 698.46f, 880.00f, 1046.50f, 880.00f, -1f,
            783.99f, 698.46f, 659.25f, -1f, 783.99f, 880.00f, 698.46f, -1f,
            880.00f, 1046.50f, 1174.66f, 1046.50f, 880.00f, -1f, 783.99f, 698.46f,
            659.25f, 698.46f, 783.99f, -1f, 880.00f, 783.99f, 698.46f, -1f
        )
        // D Phrygian boss theme with haunting flat-2nd (Eb) tension
        private val BOSS_MELODY = floatArrayOf(
            587.33f, 622.25f, 587.33f, 440.00f, 466.16f, -1f, 587.33f, 622.25f,
            698.46f, 622.25f, 587.33f, 466.16f, 440.00f, -1f, 622.25f, 587.33f,
            783.99f, 740.00f, 698.46f, 622.25f, 587.33f, 466.16f, 440.00f, 466.16f,
            587.33f, 440.00f, 466.16f, 440.00f, 392.00f, 311.13f, 293.66f, -1f
        )
        // D2 -> Bb1 -> C2 -> A1 minor progression
        private val BASS_ROOTS = floatArrayOf(73.42f, 58.27f, 65.41f, 55.00f)
        private val BOSS_ROOTS = floatArrayOf(73.42f, 77.78f, 58.27f, 55.00f)
    }

    private enum class SynthMode {
        Gong,     // Tuned bronze bell/kulintang (fundamental + 1.98x + 2.96x shimmer)
        Drum,     // Tuned membrane impact + body sweep (no square harshness)
        Marimba,  // Soft woody/bamboo transient
        Noise,    // Seeded pseudo-random noise burst
        ArpGong,  // Multi-note harmonic fanfare
        Shine     // Crystalline swept shimmer
    }

    private class Voice {
        var active = false
        var cue = SoundCue.Hit
        var mode = SynthMode.Marimba
        var age = 0f
        var duration = 0.1f
        var freq0 = 440f
        var freq1 = 440f
        var amp = 0.2f
        var phase = 0f
        var phase2 = 0f
        var phase3 = 0f
        var noiseLp = 0f
        var lpCut = 0.25f
        var rngState = 1337
    }

    private val voices = Array(MAX_VOICES) { Voice() }
    private val lastCueTime = HashMap<SoundCue, Float>()
    private val rng = Random(9182)

    var masterSlider = 1.0f
    var sfxSlider = 0.85f
    var musicSlider = 0.75f
    var voiceSlider = 0.90f
    var muted = false
    var paused = false

    // Adaptive music state
    var rawIntensity = 0f
    var smoothedIntensity = 0f
        private set
    var musicLayer = 0 // 0 = explore/intro, 1 = combat, 2 = boss
        private set
    var bossActive = false
    var bossPhase2 = false

    private var clockSec = 0f
    private var musicTime = 0f
    private var duckLevel = 1f
    private var duckHold = 0f
    private var layerBlend = 0f

    // Persistent kulintang envelope across rest notes so bells ring naturally across bars
    private var lastMelodyFreq = 587.33f
    private var leadRingAge = 10f
    private var prevStep = -1

    // Gem pickup & roulette tick ascending streaks
    private var gemStreak = 0
    private var gemResetAt = 0f
    private var chestTickStreak = 0
    private var chestTickResetAt = 0f

    // Music oscillator phases & wind filter
    private var pLead = 0f
    private var pLeadOver = 0f
    private var pLeadOver2 = 0f
    private var pCounter = 0f
    private var pBass = 0f
    private var pPad1 = 0f
    private var pPad2 = 0f
    private var pKick = 0f
    private var musicNoise = 2463534242
    private var hatLp = 0f

    fun sliderToGain(slider: Float): Float {
        val c = slider.coerceIn(0f, 1f)
        return c * c // squared perceptual slider curve per audio-design
    }

    fun trigger(cue: SoundCue) {
        if (muted || sfxSlider <= 0.001f) return
        val minGap = when (cue) {
            SoundCue.Hit -> 0.055f
            SoundCue.Kill -> 0.065f
            SoundCue.AntingPulse -> 0.14f
            SoundCue.GemPickup -> 0.040f
            SoundCue.CoinPickup -> 0.050f
            SoundCue.Salt, SoundCue.Balisong -> 0.075f
            SoundCue.WaterSplash -> 0.11f
            SoundCue.Slash -> 0.09f
            SoundCue.Lightning -> 0.08f
            SoundCue.ButtonClick -> 0.035f
            SoundCue.ChestTick -> 0.022f
            SoundCue.ChestCoinTick -> 0.024f
            else -> 0.02f
        }
        val prev = lastCueTime[cue] ?: -10f
        if (clockSec - prev < minGap) return
        lastCueTime[cue] = clockSec

        // Duck music smoothly under priority stingers without pumping
        if (cue in setOf(
                SoundCue.LevelUp, SoundCue.ChestOpen, SoundCue.ChestEscalate, SoundCue.BossRoar, SoundCue.Revive,
                SoundCue.StartRun, SoundCue.Purify, SoundCue.RevealEpic, SoundCue.RevealLegendary, SoundCue.AchievementUnlock
            )
        ) {
            duckHold = if (cue == SoundCue.BossRoar || cue == SoundCue.StartRun || cue == SoundCue.RevealLegendary || cue == SoundCue.ChestOpen) 1.15f else 0.55f
        }

        val v = voices.firstOrNull { !it.active } ?: voices.maxByOrNull { it.age / it.duration } ?: return
        val pitchJitter = 1f + (rng.nextFloat() * 2f - 1f) * 0.05f
        val volJitter = 1f + (rng.nextFloat() * 2f - 1f) * 0.12f

        v.active = true
        v.cue = cue
        v.age = 0f
        v.phase = 0f
        v.phase2 = 0f
        v.phase3 = 0f
        v.noiseLp = 0f
        v.lpCut = 0.28f
        // Give each noise-based hit its own grain so repeated impacts do not phase-lock.
        v.rngState = rng.nextInt()

        when (cue) {
            SoundCue.ButtonClick -> {
                v.mode = SynthMode.Marimba; v.duration = 0.045f; v.freq0 = 780f * pitchJitter; v.freq1 = 520f; v.amp = 0.16f
            }
            SoundCue.StartRun -> {
                v.mode = SynthMode.Gong; v.duration = 0.95f; v.freq0 = 146.83f; v.freq1 = 145.5f; v.amp = 0.42f
            }
            SoundCue.Salt -> {
                v.mode = SynthMode.Shine; v.duration = 0.085f; v.freq0 = 1174f * pitchJitter; v.freq1 = 1760f * pitchJitter; v.amp = 0.14f * volJitter
            }
            SoundCue.Balisong -> {
                v.mode = SynthMode.Noise; v.duration = 0.075f; v.freq0 = 1650f * pitchJitter; v.freq1 = 780f * pitchJitter; v.lpCut = 0.45f; v.amp = 0.15f * volJitter
            }
            SoundCue.AntingPulse -> {
                v.mode = SynthMode.Gong; v.duration = 0.14f; v.freq0 = 659.25f * pitchJitter; v.freq1 = 587.33f; v.amp = 0.10f * volJitter
            }
            SoundCue.Slash -> {
                v.mode = SynthMode.Noise; v.duration = 0.14f; v.freq0 = 620f * pitchJitter; v.freq1 = 190f; v.lpCut = 0.24f; v.amp = 0.24f * volJitter
            }
            SoundCue.Lightning -> {
                v.mode = SynthMode.Noise; v.duration = 0.34f; v.freq0 = 240f * pitchJitter; v.freq1 = 44f; v.lpCut = 0.20f; v.amp = 0.38f
            }
            SoundCue.WaterSplash -> {
                v.mode = SynthMode.Noise; v.duration = 0.22f; v.freq0 = 1120f * pitchJitter; v.freq1 = 460f; v.lpCut = 0.34f; v.amp = 0.20f * volJitter
            }
            SoundCue.Hit -> {
                v.mode = SynthMode.Drum; v.duration = 0.065f; v.freq0 = 185f * pitchJitter; v.freq1 = 68f; v.amp = 0.19f * volJitter
            }
            SoundCue.Kill -> {
                v.mode = SynthMode.Drum; v.duration = 0.11f; v.freq0 = 280f * pitchJitter; v.freq1 = 92f; v.amp = 0.22f * volJitter
            }
            SoundCue.GemPickup -> {
                if (clockSec < gemResetAt) gemStreak = (gemStreak + 1).coerceAtMost(GEM_PENTATONIC.lastIndex) else gemStreak = 0
                gemResetAt = clockSec + 0.55f
                val note = GEM_PENTATONIC[gemStreak]
                v.mode = SynthMode.Gong; v.duration = 0.14f; v.freq0 = note; v.freq1 = note; v.amp = 0.18f
            }
            SoundCue.CoinPickup -> {
                v.mode = SynthMode.ArpGong; v.duration = 0.18f; v.freq0 = 1318.51f * pitchJitter; v.freq1 = 1975.53f * pitchJitter; v.amp = 0.21f
            }
            SoundCue.Heal -> {
                v.mode = SynthMode.ArpGong; v.duration = 0.34f; v.freq0 = 587.33f; v.freq1 = 1174.66f; v.amp = 0.26f
            }
            SoundCue.Hurt -> {
                v.mode = SynthMode.Drum; v.duration = 0.24f; v.freq0 = 130f; v.freq1 = 40f; v.amp = 0.38f
            }
            SoundCue.LevelUp -> {
                v.mode = SynthMode.ArpGong; v.duration = 0.56f; v.freq0 = 587.33f; v.freq1 = 1174.66f; v.amp = 0.34f
            }
            SoundCue.ChestTick -> {
                if (clockSec < chestTickResetAt) {
                    chestTickStreak = (chestTickStreak + 1).coerceAtMost(CHEST_TICK_SCALE.lastIndex)
                } else {
                    chestTickStreak = 0
                }
                chestTickResetAt = clockSec + 0.42f
                val note = CHEST_TICK_SCALE[chestTickStreak] * pitchJitter
                v.mode = SynthMode.Marimba; v.duration = 0.042f; v.freq0 = note; v.freq1 = note * 1.12f; v.amp = 0.21f
            }
            SoundCue.ChestShake -> {
                v.mode = SynthMode.Drum; v.duration = 0.11f; v.freq0 = 168f * pitchJitter; v.freq1 = 60f; v.lpCut = 0.22f; v.amp = 0.28f * volJitter
            }
            SoundCue.ChestEscalate -> {
                v.mode = SynthMode.Shine; v.duration = 0.44f; v.freq0 = 440.00f; v.freq1 = 1567.98f; v.amp = 0.34f
            }
            SoundCue.ChestCoinTick -> {
                v.mode = SynthMode.Marimba; v.duration = 0.030f; v.freq0 = 1760f * pitchJitter; v.freq1 = 2349.32f * pitchJitter; v.amp = 0.15f * volJitter
            }
            SoundCue.ChestOpen -> {
                chestTickStreak = 0
                v.mode = SynthMode.ArpGong; v.duration = 0.90f; v.freq0 = 587.33f; v.freq1 = 1760.0f; v.amp = 0.42f
            }
            SoundCue.BossRoar -> {
                v.mode = SynthMode.Drum; v.duration = 0.80f; v.freq0 = 104f; v.freq1 = 36f; v.lpCut = 0.14f; v.amp = 0.45f
            }
            SoundCue.Warning -> {
                v.mode = SynthMode.Gong; v.duration = 0.40f; v.freq0 = 220f; v.freq1 = 233.08f; v.amp = 0.30f
            }
            SoundCue.Purify -> {
                v.mode = SynthMode.ArpGong; v.duration = 0.62f; v.freq0 = 587.33f; v.freq1 = 1760.0f; v.amp = 0.34f
            }
            SoundCue.Freeze -> {
                v.mode = SynthMode.Shine; v.duration = 0.38f; v.freq0 = 1396.91f; v.freq1 = 698.46f; v.amp = 0.25f
            }
            SoundCue.Revive -> {
                v.mode = SynthMode.ArpGong; v.duration = 0.65f; v.freq0 = 440.0f; v.freq1 = 1174.66f; v.amp = 0.36f
            }
            SoundCue.RevealCommon -> {
                v.mode = SynthMode.Marimba; v.duration = 0.16f; v.freq0 = 587.33f; v.freq1 = 698.46f; v.amp = 0.22f
            }
            SoundCue.RevealUncommon -> {
                v.mode = SynthMode.Gong; v.duration = 0.32f; v.freq0 = 659.25f; v.freq1 = 880.00f; v.amp = 0.26f
            }
            SoundCue.RevealRare -> {
                v.mode = SynthMode.ArpGong; v.duration = 0.48f; v.freq0 = 587.33f; v.freq1 = 1174.66f; v.amp = 0.31f
            }
            SoundCue.RevealEpic -> {
                v.mode = SynthMode.ArpGong; v.duration = 0.72f; v.freq0 = 440.00f; v.freq1 = 1396.91f; v.amp = 0.38f
            }
            SoundCue.RevealLegendary -> {
                chestTickStreak = 0
                v.mode = SynthMode.ArpGong; v.duration = 1.48f; v.freq0 = 440.00f; v.freq1 = 2093.00f; v.amp = 0.46f
            }
            SoundCue.AchievementUnlock -> {
                v.mode = SynthMode.ArpGong; v.duration = 0.60f; v.freq0 = 698.46f; v.freq1 = 1396.91f; v.amp = 0.32f
            }
        }
    }

    fun render(out: ShortArray, count: Int = out.size) {
        if (muted) {
            for (i in 0 until count) out[i] = 0
            return
        }
        val dt = 1f / sampleRate
        val masterBus = sliderToGain(masterSlider)
        val sfxBus = sliderToGain(sfxSlider)
        val voiceBus = sliderToGain(voiceSlider)
        val rawMusicBus = sliderToGain(musicSlider)
        val musicBus = if (paused) rawMusicBus * 0.28f else rawMusicBus

        // Intensity smoothing & hysteresis (only switches layers on real crossings)
        val bufSec = count * dt
        smoothedIntensity += (rawIntensity.coerceIn(0f, 1f) - smoothedIntensity) * (1f - exp(-2.5f * bufSec))
        musicLayer = when {
            bossActive -> 2
            musicLayer == 2 -> 1
            musicLayer == 0 && smoothedIntensity > 0.56f -> 1
            musicLayer == 1 && smoothedIntensity < 0.34f -> 0
            else -> musicLayer
        }

        val bpm = when {
            musicLayer == 2 && bossPhase2 -> 136f
            musicLayer == 2 -> 128f
            musicLayer == 1 -> 122f
            else -> BASE_BPM
        }
        val stepSec = 60f / bpm / 2f // eighth-note grid
        val twoPi = 2f * PI.toFloat()
        val layerTarget = if (musicLayer >= 1) 1f else 0f

        for (i in 0 until count) {
            clockSec += dt
            // Fade added combat percussion and counter-line in smoothly across a beat or two.
            layerBlend += (layerTarget - layerBlend) * min(1f, dt * 2.8f)

            // Smooth MusicDuck (~10ms attack, ~380ms release)
            if (duckHold > 0f) {
                duckHold -= dt
                duckLevel += (0.35f - duckLevel) * min(1f, dt * 80f)
            } else {
                duckLevel += (1.0f - duckLevel) * min(1f, dt * 3.0f)
            }

            // 1. Philippine folklore adaptive music ensemble
            var mSample = 0f
            if (musicBus > 0.001f) {
                musicTime += dt
                val totalSteps = (musicTime / stepSec).toInt()
                val step = totalSteps % 32
                val stepPos = (musicTime % stepSec) / stepSec
                val bar = step / 8

                if (totalSteps != prevStep) {
                    prevStep = totalSteps
                    val candidate = when (musicLayer) {
                        2 -> BOSS_MELODY[step]
                        1 -> COMBAT_MELODY[step]
                        else -> EXPLORE_MELODY[step]
                    }
                    if (candidate > 0f) {
                        lastMelodyFreq = candidate
                        leadRingAge = 0f
                    }
                } else {
                    leadRingAge += dt
                }

                // Warm nocturnal fifth pad drone (always glues layers cleanly)
                val roots = if (musicLayer == 2) BOSS_ROOTS else BASS_ROOTS
                val padFreq = roots[bar] * 2f
                // Open fifths move with the four-bar progression; boss bar two adds a tense tritone.
                val padFifth = if (musicLayer == 2 && bar == 1) padFreq * 1.4142f else padFreq * 1.5f
                pPad1 = (pPad1 + padFreq * dt) % 1f
                pPad2 = (pPad2 + padFifth * dt) % 1f
                val padSwell = 0.75f + 0.25f * sin(musicTime * 0.65f)
                mSample += (sin(pPad1 * twoPi) + 0.75f * sin(pPad2 * twoPi)) * 0.09f * padSwell

                // Agung deep tuned bass (quiet sustain in Explore, driving octave pulse in Combat/Boss)
                val bFreq = roots[bar] * (if (musicLayer >= 1 && (step and 7) in setOf(2, 6)) 2f else 1f)
                pBass = (pBass + bFreq * dt) % 1f
                val bassGate = if (musicLayer == 0) {
                    if ((step and 3) == 0) 1f else 0.45f
                } else 1f
                val bassEnv = (1f - stepPos * 0.55f) * bassGate
                val bassWarm = sin(pBass * twoPi) + 0.26f * sin(pBass * 2f * twoPi)
                mSample += bassWarm * bassEnv * (0.14f + 0.07f * layerBlend)

                // Kulintang bronze chime lead (smooth metallic sine-partials + ring across rests)
                pLead = (pLead + lastMelodyFreq * dt) % 1f
                pLeadOver = (pLeadOver + lastMelodyFreq * 1.98f * dt) % 1f
                pLeadOver2 = (pLeadOver2 + lastMelodyFreq * 2.96f * dt) % 1f
                val ringEnv = exp(-leadRingAge * 4.4f) * (1f - exp(-leadRingAge * 140f))
                val kulintang = sin(pLead * twoPi) + 0.30f * sin(pLeadOver * twoPi) * exp(-leadRingAge * 6f) + 0.10f * sin(pLeadOver2 * twoPi) * exp(-leadRingAge * 9f)
                mSample += kulintang * ringEnv * (if (musicLayer == 2) 0.22f else 0.20f)

                // Bamboo marimba / rondalla counter-pulse in Combat & Boss
                if (layerBlend > 0.002f) {
                    val cFreq = COMBAT_COUNTER[step]
                    pCounter = (pCounter + cFreq * dt) % 1f
                    val cEnv = exp(-stepPos * 7.5f) * (1f - exp(-stepPos * 40f))
                    val marimba = sin(pCounter * twoPi) + 0.16f * sin(pCounter * 4f * twoPi) * exp(-stepPos * 12f)
                    mSample += marimba * cEnv * (if (musicLayer == 2) 0.13f else 0.10f) * layerBlend

                    // Dabakan drum & soft high-passed bamboo rim percussion
                    musicNoise = musicNoise xor (musicNoise shl 13)
                    musicNoise = musicNoise xor (musicNoise ushr 17)
                    musicNoise = musicNoise xor (musicNoise shl 5)
                    val white = ((musicNoise and 0xFFFF) / 32768f) - 1f
                    hatLp += (white - hatLp) * 0.18f
                    val crispHat = white - hatLp

                    val isKick = (step and 7) == 0 || (step and 7) == 3 || (musicLayer == 2 && (step and 7) == 6)
                    if (isKick && stepPos < 0.34f) {
                        val uK = stepPos / 0.34f
                        val kFreq = 120f - 78f * uK
                        pKick = (pKick + kFreq * dt) % 1f
                        mSample += sin(pKick * twoPi) * (1f - uK) * (if (musicLayer == 2) 0.26f else 0.20f) * layerBlend
                    } else if ((step and 1) == 1 && stepPos < 0.09f) {
                        mSample += crispHat * (1f - stepPos / 0.09f) * (if (musicLayer == 2) 0.11f else 0.07f) * layerBlend
                    }
                }
            }

            // 2. Expressive SFX voices
            var sSample = 0f
            for (v in voices) {
                if (!v.active) continue
                v.age += dt
                val u = v.age / v.duration
                if (u >= 1f) { v.active = false; continue }

                val f = when (v.cue) {
                    SoundCue.LevelUp -> when {
                        u < 0.22f -> 587.33f
                        u < 0.44f -> 698.46f
                        u < 0.66f -> 880.00f
                        else -> 1174.66f
                    }
                    SoundCue.ChestOpen -> when {
                        u < 0.16f -> 587.33f
                        u < 0.32f -> 739.99f
                        u < 0.48f -> 880.00f
                        u < 0.64f -> 1174.66f
                        u < 0.80f -> 1479.98f
                        else -> 1760.00f
                    }
                    SoundCue.RevealEpic -> when {
                        u < 0.18f -> 587.33f
                        u < 0.36f -> 739.99f
                        u < 0.54f -> 880.00f
                        u < 0.72f -> 1174.66f
                        else -> 1479.98f
                    }
                    SoundCue.RevealLegendary -> when {
                        u < 0.12f -> 440.00f
                        u < 0.24f -> 587.33f
                        u < 0.36f -> 659.25f
                        u < 0.48f -> 880.00f
                        u < 0.60f -> 1174.66f
                        u < 0.73f -> 1479.98f
                        u < 0.86f -> 1760.00f
                        else -> 2093.00f
                    }
                    SoundCue.RevealRare, SoundCue.AchievementUnlock -> when {
                        u < 0.30f -> 587.33f
                        u < 0.60f -> 880.00f
                        else -> 1318.51f
                    }
                    SoundCue.Heal -> when {
                        u < 0.33f -> 587.33f
                        u < 0.66f -> 698.46f
                        else -> 880.00f
                    }
                    SoundCue.Purify -> when {
                        u < 0.28f -> 587.33f
                        u < 0.56f -> 880.00f
                        else -> 1174.66f
                    }
                    SoundCue.Revive -> when {
                        u < 0.30f -> 440.00f
                        u < 0.60f -> 587.33f
                        else -> 1174.66f
                    }
                    SoundCue.CoinPickup -> if (u < 0.36f) v.freq0 else v.freq1
                    SoundCue.Warning -> if ((u * 4f).toInt() % 2 == 0) v.freq0 else v.freq1
                    else -> v.freq0 + (v.freq1 - v.freq0) * u
                }

                v.phase = (v.phase + f * dt) % 1f
                v.phase2 = (v.phase2 + f * 1.98f * dt) % 1f
                v.phase3 = (v.phase3 + f * 2.96f * dt) % 1f
                val env = (1f - u).pow(1.4f) * (1f - exp(-u * 55f))

                val raw = when (v.mode) {
                    SynthMode.Gong -> sin(v.phase * twoPi) + 0.34f * sin(v.phase2 * twoPi) * (1f - u * 0.4f) + 0.14f * sin(v.phase3 * twoPi) * (1f - u * 0.7f)
                    SynthMode.ArpGong -> {
                        val stepU = when (v.cue) {
                            SoundCue.LevelUp, SoundCue.Heal, SoundCue.Purify, SoundCue.Revive -> (u * 3.5f) % 1f
                            SoundCue.ChestOpen -> (u * 6f) % 1f
                            SoundCue.RevealLegendary -> (u * 8f) % 1f
                            else -> u
                        }
                        val noteDecay = exp(-stepU * 3.1f)
                        (sin(v.phase * twoPi) +
                            0.34f * sin(v.phase2 * twoPi) * noteDecay +
                            0.18f * sin(v.phase3 * twoPi) * noteDecay) * (0.55f + 0.45f * noteDecay)
                    }
                    SynthMode.Drum -> {
                        v.rngState = v.rngState * 1664525 + 1013904223
                        val white = ((v.rngState ushr 16) and 0xFFFF) / 32768f - 1f
                        v.noiseLp += (white - v.noiseLp) * v.lpCut
                        val punch = sin(v.phase * twoPi) + 0.25f * sin(v.phase2 * twoPi) * (1f - u)
                        punch * 0.85f + v.noiseLp * 0.35f * (1f - u)
                    }
                    SynthMode.Marimba -> sin(v.phase * twoPi) + 0.18f * sin(v.phase3 * twoPi) * (1f - u)
                    SynthMode.Shine -> sin(v.phase * twoPi) + 0.45f * sin(v.phase2 * twoPi) + 0.25f * sin(v.phase3 * twoPi)
                    SynthMode.Noise -> {
                        v.rngState = v.rngState * 1664525 + 1013904223
                        val white = ((v.rngState ushr 16) and 0xFFFF) / 32768f - 1f
                        v.noiseLp += (white - v.noiseLp) * v.lpCut
                        val tonal = sin(v.phase * twoPi) * 0.35f
                        v.noiseLp * 0.85f + tonal
                    }
                }
                val cueGain = when (v.cue) {
                    SoundCue.BossRoar, SoundCue.LevelUp, SoundCue.AchievementUnlock,
                    SoundCue.ChestOpen, SoundCue.ChestEscalate,
                    SoundCue.RevealRare, SoundCue.RevealEpic, SoundCue.RevealLegendary, SoundCue.Warning -> voiceBus
                    else -> sfxBus
                }
                sSample += raw * env * v.amp * cueGain
            }

            // Master mix scaled to mobile handheld target (~ -18 LUFS) with true-peak ceiling <= -1 dBTP (0.891)
            val mixed = (mSample * musicBus * duckLevel + sSample) * masterBus
            val soft = (mixed / (1f + abs(mixed) * 0.45f)) * 0.89f
            out[i] = (soft.coerceIn(-0.89f, 0.89f) * 32767f).toInt().toShort()
        }
    }
}

internal interface FolkloreAudioController {
    fun play(cue: SoundCue)
    fun updateMix(
        soundEnabled: Boolean,
        paused: Boolean,
        intensity: Float,
        bossActive: Boolean,
        bossPhase2: Boolean,
        musicVolume: Float = 0.75f,
        sfxVolume: Float = 0.85f,
        masterVolume: Float = 1.0f,
        voiceVolume: Float = 0.90f
    )
    fun dispose()
}

@Composable
internal expect fun rememberFolkloreAudio(): FolkloreAudioController
