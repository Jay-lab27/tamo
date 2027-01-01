package com.example.tamo.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.AudioToolbox.AudioServicesPlaySystemSound

private class IosFolkloreAudio : FolkloreAudioController {
    private var enabled = true
    private var sfxVol = 0.85f
    override fun play(cue: SoundCue) {
        if (!enabled || sfxVol <= 0.01f) return
        val id: UInt = when (cue) {
            SoundCue.LevelUp, SoundCue.ChestOpen, SoundCue.ChestEscalate, SoundCue.Revive, SoundCue.StartRun,
            SoundCue.RevealEpic, SoundCue.RevealLegendary, SoundCue.AchievementUnlock -> 1025u
            SoundCue.BossRoar, SoundCue.Hurt, SoundCue.Warning -> 1053u
            SoundCue.GemPickup, SoundCue.CoinPickup, SoundCue.ChestTick, SoundCue.ChestShake, SoundCue.ChestCoinTick,
            SoundCue.ButtonClick, SoundCue.RevealCommon, SoundCue.RevealUncommon, SoundCue.RevealRare -> 1104u
            else -> return
        }
        AudioServicesPlaySystemSound(id)
    }

    override fun updateMix(
        soundEnabled: Boolean,
        paused: Boolean,
        intensity: Float,
        bossActive: Boolean,
        bossPhase2: Boolean,
        musicVolume: Float,
        sfxVolume: Float,
        masterVolume: Float,
        voiceVolume: Float
    ) {
        enabled = soundEnabled
        sfxVol = sfxVolume * masterVolume
    }

    override fun dispose() {}
}

@Composable
internal actual fun rememberFolkloreAudio(): FolkloreAudioController = remember { IosFolkloreAudio() }
