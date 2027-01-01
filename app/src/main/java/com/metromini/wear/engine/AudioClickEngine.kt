package com.metromini.wear.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.audiofx.LoudnessEnhancer
import com.metromini.wear.model.BeatAccent
import com.metromini.wear.model.SoundPack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Zero-allocation low-latency PCM click synthesizer tuned for smartwatch micro-speakers.
 * Uses presence harmonics, gentle tanh loudness shaping, and Android's LoudnessEnhancer (+10 dB)
 * so clicks cut cleanly through acoustic instruments even on small watch speakers.
 */
class AudioClickEngine {
    companion object {
        private const val SAMPLE_RATE = 44100
        private const val DURATION_MS = 52
        private const val NUM_SAMPLES = (SAMPLE_RATE * DURATION_MS) / 1000
    }

    private enum class ClickTier { ACCENT, NORMAL, SOFT, SUB }

    private val pcmCache: Map<Pair<SoundPack, ClickTier>, ShortArray> = buildMap {
        for (pack in SoundPack.entries) {
            for (tier in ClickTier.entries) {
                put(pack to tier, synthesizeClick(pack, tier))
            }
        }
    }

    private var track: AudioTrack? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    @Synchronized
    fun prepare() {
        val existing = track
        if (existing != null && existing.state == AudioTrack.STATE_INITIALIZED) {
            if (existing.playState != AudioTrack.PLAYSTATE_PLAYING) {
                runCatching { existing.play() }
            }
            return
        }
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(NUM_SAMPLES * 4)

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val built = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()

        // Attach +10 dB LoudnessEnhancer for punchy smartwatch micro-speaker projection
        runCatching {
            loudnessEnhancer?.release()
            loudnessEnhancer = LoudnessEnhancer(built.audioSessionId).apply {
                setTargetGain(1000) // +10 dB clean loudness boost
                enabled = true
            }
        }

        built.play()
        track = built
    }

    fun playClick(pack: SoundPack, accent: BeatAccent, isSubdivision: Boolean, volume: Float) {
        if (accent == BeatAccent.MUTE) return
        val t = track ?: run {
            prepare()
            track
        } ?: return

        val tier = when {
            isSubdivision -> ClickTier.SUB
            accent == BeatAccent.ACCENT -> ClickTier.ACCENT
            accent == BeatAccent.NORMAL -> ClickTier.NORMAL
            else -> ClickTier.SOFT
        }
        val samples = pcmCache[pack to tier] ?: return
        t.setVolume(volume.coerceIn(0.15f, 1.0f))
        t.write(samples, 0, samples.size, AudioTrack.WRITE_NON_BLOCKING)
    }

    /**
     * Reliable blocking speaker preview used when tapping a sound pack or volume bar.
     * Fires Beat 1 (Accent) + Beat 2 (Normal) so you immediately hear both pitches.
     */
    fun playPreviewPair(pack: SoundPack, volume: Float) {
        prepare()
        val t = track ?: return
        t.setVolume(volume.coerceIn(0.15f, 1.0f))

        val accentSamples = pcmCache[pack to ClickTier.ACCENT] ?: return
        val normalSamples = pcmCache[pack to ClickTier.NORMAL] ?: return
        val silenceSamples = ShortArray((SAMPLE_RATE * 200) / 1000)

        runCatching {
            t.write(accentSamples, 0, accentSamples.size, AudioTrack.WRITE_BLOCKING)
            t.write(silenceSamples, 0, silenceSamples.size, AudioTrack.WRITE_BLOCKING)
            t.write(normalSamples, 0, normalSamples.size, AudioTrack.WRITE_BLOCKING)
        }
    }

    @Synchronized
    fun release() {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        track?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        track = null
    }

    private fun synthesizeClick(pack: SoundPack, tier: ClickTier): ShortArray {
        val out = ShortArray(NUM_SAMPLES)
        val rng = Random(pack.ordinal * 100 + tier.ordinal)

        // Tuned into the 1.2kHz–3.5kHz watch speaker sweet spot for maximum clarity & volume
        val baseFreq = when (pack) {
            SoundPack.DIGITAL_BEEP -> when (tier) {
                ClickTier.ACCENT -> 1760.0
                ClickTier.NORMAL -> 1175.0
                ClickTier.SOFT -> 880.0
                ClickTier.SUB -> 740.0
            }
            SoundPack.WOODBLOCK -> when (tier) {
                ClickTier.ACCENT -> 1240.0
                ClickTier.NORMAL -> 920.0
                ClickTier.SOFT -> 700.0
                ClickTier.SUB -> 600.0
            }
            SoundPack.RIMSHOT -> when (tier) {
                ClickTier.ACCENT -> 2100.0
                ClickTier.NORMAL -> 1480.0
                ClickTier.SOFT -> 1100.0
                ClickTier.SUB -> 900.0
            }
            SoundPack.SOFT_TICK -> when (tier) {
                ClickTier.ACCENT -> 1040.0
                ClickTier.NORMAL -> 760.0
                ClickTier.SOFT -> 580.0
                ClickTier.SUB -> 480.0
            }
            SoundPack.MECHANICAL -> when (tier) {
                ClickTier.ACCENT -> 2400.0
                ClickTier.NORMAL -> 1720.0
                ClickTier.SOFT -> 1300.0
                ClickTier.SUB -> 1050.0
            }
            SoundPack.COWBELL -> when (tier) {
                ClickTier.ACCENT -> 1050.0
                ClickTier.NORMAL -> 780.0
                ClickTier.SOFT -> 640.0
                ClickTier.SUB -> 540.0
            }
            SoundPack.HI_HAT -> when (tier) {
                ClickTier.ACCENT -> 5800.0
                ClickTier.NORMAL -> 4400.0
                ClickTier.SOFT -> 3500.0
                ClickTier.SUB -> 2900.0
            }
            SoundPack.MARIMBA -> when (tier) {
                ClickTier.ACCENT -> 1318.5 // E6
                ClickTier.NORMAL -> 987.8  // B5
                ClickTier.SOFT -> 659.25   // E5
                ClickTier.SUB -> 784.0     // G5
            }
        }

        val tierAmp = when (tier) {
            ClickTier.ACCENT -> 1.0
            ClickTier.NORMAL -> 0.80
            ClickTier.SOFT -> 0.52
            ClickTier.SUB -> 0.44
        }

        val decayRate = when (pack) {
            SoundPack.DIGITAL_BEEP -> 48.0
            SoundPack.WOODBLOCK -> 85.0
            SoundPack.RIMSHOT -> 125.0
            SoundPack.SOFT_TICK -> 72.0
            SoundPack.MECHANICAL -> 145.0
            SoundPack.COWBELL -> 44.0
            SoundPack.HI_HAT -> 115.0
            SoundPack.MARIMBA -> 42.0
        }

        var prevNoise = 0.0
        for (i in 0 until NUM_SAMPLES) {
            val tSec = i.toDouble() / SAMPLE_RATE
            val attack = (tSec / 0.001).coerceAtMost(1.0)
            val env = attack * exp(-decayRate * tSec)
            val phase = 2.0 * PI * baseFreq * tSec

            val rawWave = when (pack) {
                // Slight 2nd harmonic adds loud watch-speaker cut without harshness
                SoundPack.DIGITAL_BEEP -> 0.78 * sin(phase) + 0.28 * sin(phase * 2.0)
                SoundPack.WOODBLOCK -> 0.72 * sin(phase) + 0.35 * sin(phase * 2.71)
                SoundPack.RIMSHOT -> {
                    val sharp = if (sin(phase) >= 0) 0.75 else -0.75
                    0.60 * sharp + 0.45 * sin(phase * 1.93)
                }
                SoundPack.SOFT_TICK -> sin(phase) + 0.15 * sin(phase * 2.0)
                SoundPack.MECHANICAL -> {
                    val click = sin(phase) * exp(-130.0 * tSec)
                    val body = sin(2.0 * PI * 520.0 * tSec) * exp(-75.0 * tSec)
                    val transientNoise = (rng.nextDouble() * 2.0 - 1.0) * exp(-320.0 * tSec)
                    0.65 * click + 0.35 * body + 0.40 * transientNoise
                }
                SoundPack.COWBELL -> {
                    val sq1 = if (sin(phase) >= 0) 1.0 else -1.0
                    val sq2 = if (sin(phase * 1.48) >= 0) 1.0 else -1.0
                    0.55 * sq1 + 0.50 * sq2
                }
                SoundPack.HI_HAT -> {
                    val white = rng.nextDouble() * 2.0 - 1.0
                    val hp = white - 0.82 * prevNoise
                    prevNoise = white
                    0.82 * hp + 0.30 * sin(phase)
                }
                SoundPack.MARIMBA -> {
                    val overtone = sin(phase * 3.98) * exp(-110.0 * tSec)
                    0.85 * sin(phase) + 0.30 * overtone
                }
            }

            // Soft-clip saturation boosts RMS loudness significantly without harsh digital clipping
            val shaped = tanh(rawWave * 2.1)
            val sample = (shaped * env * tierAmp * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }
}
