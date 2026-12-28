package com.example.tamo.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private class AndroidFolkloreAudio : FolkloreAudioController {
    private val mixer = FolkloreAudioMixer(44100)
    private val lock = Any()
    @Volatile private var running = true
    @Volatile private var bgPaused = false
    private var track: AudioTrack? = null
    private var thread: Thread? = null

    init {
        startThread()
    }

    private fun startThread() {
        runCatching {
            val sr = mixer.sampleRate
            val minBuf = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
                .coerceAtLeast(4096)
            val at = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sr)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            at.play()
            track = at

            val chunkSize = 1024
            val buf = ShortArray(chunkSize)
            thread = Thread({
                while (running) {
                    val silent: Boolean
                    synchronized(lock) {
                        silent = bgPaused || mixer.muted
                        if (!silent) mixer.render(buf, chunkSize)
                    }
                    if (silent) {
                        try { Thread.sleep(24) } catch (_: InterruptedException) { break }
                    } else {
                        val written = at.write(buf, 0, chunkSize)
                        if (written < 0) break
                    }
                }
            }, "FolkloreAudio").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY + 1
                start()
            }
        }
    }

    fun setLifecyclePaused(pause: Boolean) {
        synchronized(lock) { bgPaused = pause }
        runCatching {
            if (pause) track?.pause() else track?.play()
        }
    }

    override fun play(cue: SoundCue) {
        synchronized(lock) {
            if (!bgPaused) mixer.trigger(cue)
        }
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
        synchronized(lock) {
            mixer.muted = !soundEnabled
            mixer.paused = paused
            mixer.rawIntensity = intensity
            mixer.bossActive = bossActive
            mixer.bossPhase2 = bossPhase2
            mixer.masterSlider = masterVolume.coerceIn(0f, 1f)
            mixer.musicSlider = musicVolume.coerceIn(0f, 1f)
            mixer.sfxSlider = sfxVolume.coerceIn(0f, 1f)
            mixer.voiceSlider = voiceVolume.coerceIn(0f, 1f)
        }
    }

    override fun dispose() {
        running = false
        runCatching { thread?.interrupt() }
        runCatching {
            track?.pause()
            track?.flush()
            track?.release()
        }
        track = null
        thread = null
    }
}

@Composable
internal actual fun rememberFolkloreAudio(): FolkloreAudioController {
    val ctrl = remember { AndroidFolkloreAudio() }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(ctrl, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> ctrl.setLifecyclePaused(true)
                Lifecycle.Event.ON_RESUME -> ctrl.setLifecyclePaused(false)
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            ctrl.dispose()
        }
    }
    return ctrl
}
