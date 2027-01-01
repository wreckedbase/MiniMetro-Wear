package com.metromini.wear.engine

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.metromini.wear.model.BeatAccent
import com.metromini.wear.model.MainBeatStyle
import com.metromini.wear.model.MetronomeConfig
import kotlin.math.roundToInt

/**
 * Pure, testable plan describing the exact vibration waveform/one-shot parameters
 * for any single metronome beat or subdivision.
 */
sealed class HapticPulsePlan {
    data object Silent : HapticPulsePlan()

    data class OneShot(
        val durationMs: Long,
        val amplitude: Int // 1..255
    ) : HapticPulsePlan()

    data class DoubleTap(
        val firstMs: Long,
        val gapMs: Long,
        val secondMs: Long,
        val amplitude: Int // 1..255
    ) : HapticPulsePlan()
}

object HapticPulsePlanner {
    private const val REGULAR_DURATION_MS = 35
    private const val SOFT_DURATION_MS = 22
    private const val SUBDIVISION_DURATION_MS = 18
    private const val DOUBLE_PULSE_MS = 28
    private const val DOUBLE_GAP_MS = 32

    /**
     * Computes the exact haptic pulse, applying:
     * - User vibrate strength (10..100% -> amplitude 1..255)
     * - Time-signature-aware optional longer/double/stronger main beat
     * - Automatic high-BPM safety clamping (<= 42% of step interval) so pulses never blur together
     */
    fun plan(
        config: MetronomeConfig,
        accent: BeatAccent,
        isSubdivision: Boolean,
        stepIntervalMs: Double
    ): HapticPulsePlan {
        if (!config.outputMode.hapticEnabled || accent == BeatAccent.MUTE) {
            return HapticPulsePlan.Silent
        }

        val baseAmp = ((config.vibrateStrength.coerceIn(10, 100) / 100.0) * 255.0)
            .roundToInt()
            .coerceIn(1, 255)

        val safeMaxDurationMs = (stepIntervalMs * 0.42).roundToInt().coerceAtLeast(14)

        if (isSubdivision) {
            val subDur = SUBDIVISION_DURATION_MS.coerceAtMost(safeMaxDurationMs).toLong()
            val subAmp = (baseAmp * 0.55).roundToInt().coerceIn(1, 255)
            return HapticPulsePlan.OneShot(subDur, subAmp)
        }

        val useMainEmphasis = (accent == BeatAccent.ACCENT) && config.isMainBeatEmphasisActive

        if (useMainEmphasis) {
            return when (config.mainBeatStyle) {
                MainBeatStyle.LONGER -> {
                    val targetDur = config.mainBeatDurationMs.coerceIn(55, 160)
                    val clampedDur = targetDur.coerceAtMost(safeMaxDurationMs).toLong()
                    val boostedAmp = (baseAmp * 1.15).roundToInt().coerceIn(1, 255)
                    HapticPulsePlan.OneShot(clampedDur, boostedAmp)
                }

                MainBeatStyle.DOUBLE_TAP -> {
                    val totalDouble = DOUBLE_PULSE_MS * 2 + DOUBLE_GAP_MS
                    val boostedAmp = (baseAmp * 1.10).roundToInt().coerceIn(1, 255)
                    if (totalDouble <= safeMaxDurationMs) {
                        HapticPulsePlan.DoubleTap(
                            firstMs = DOUBLE_PULSE_MS.toLong(),
                            gapMs = DOUBLE_GAP_MS.toLong(),
                            secondMs = DOUBLE_PULSE_MS.toLong(),
                            amplitude = boostedAmp
                        )
                    } else {
                        // At extreme BPMs where two pulses wouldn't fit, fall back to crisp strong hit
                        HapticPulsePlan.OneShot(safeMaxDurationMs.toLong(), boostedAmp)
                    }
                }

                MainBeatStyle.STRONGER -> {
                    val dur = REGULAR_DURATION_MS.coerceAtMost(safeMaxDurationMs).toLong()
                    val boostedAmp = (baseAmp * 1.35).roundToInt().coerceIn(1, 255)
                    HapticPulsePlan.OneShot(dur, boostedAmp)
                }

                MainBeatStyle.OFF -> {
                    val dur = REGULAR_DURATION_MS.coerceAtMost(safeMaxDurationMs).toLong()
                    HapticPulsePlan.OneShot(dur, baseAmp)
                }
            }
        }

        return when (accent) {
            BeatAccent.ACCENT, BeatAccent.NORMAL -> {
                val dur = REGULAR_DURATION_MS.coerceAtMost(safeMaxDurationMs).toLong()
                HapticPulsePlan.OneShot(dur, baseAmp)
            }
            BeatAccent.SOFT -> {
                val dur = SOFT_DURATION_MS.coerceAtMost(safeMaxDurationMs).toLong()
                val softAmp = (baseAmp * 0.55).roundToInt().coerceIn(1, 255)
                HapticPulsePlan.OneShot(dur, softAmp)
            }
            BeatAccent.MUTE -> HapticPulsePlan.Silent
        }
    }
}

class HapticEngine(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val mediaVibrationAttributes: VibrationAttributes? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_MEDIA)
                .build()
        } else {
            null
        }

    @Suppress("DEPRECATION")
    private val legacyAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    val hasVibrator: Boolean get() = vibrator?.hasVibrator() == true
    val hasAmplitudeControl: Boolean get() = vibrator?.hasAmplitudeControl() == true

    private fun vibrateWithMediaUsage(v: Vibrator, effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && mediaVibrationAttributes != null) {
            v.vibrate(effect, mediaVibrationAttributes)
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(effect, legacyAudioAttributes)
        }
    }

    fun trigger(plan: HapticPulsePlan): Int {
        val v = vibrator ?: return 0
        if (!v.hasVibrator()) return 0

        return when (plan) {
            HapticPulsePlan.Silent -> 0
            is HapticPulsePlan.OneShot -> {
                v.cancel()
                val amp = if (v.hasAmplitudeControl()) plan.amplitude else VibrationEffect.DEFAULT_AMPLITUDE
                // On devices without amplitude control, modulate duration slightly as graceful fallback
                val dur = if (v.hasAmplitudeControl()) {
                    plan.durationMs
                } else {
                    (plan.durationMs * (0.5 + 0.5 * (plan.amplitude / 255.0))).roundToInt().toLong().coerceAtLeast(12L)
                }
                vibrateWithMediaUsage(v, VibrationEffect.createOneShot(dur, amp))
                dur.toInt()
            }

            is HapticPulsePlan.DoubleTap -> {
                v.cancel()
                val amp = if (v.hasAmplitudeControl()) plan.amplitude else VibrationEffect.DEFAULT_AMPLITUDE
                val timings = longArrayOf(0L, plan.firstMs, plan.gapMs, plan.secondMs)
                val amplitudes = intArrayOf(0, amp, 0, amp)
                vibrateWithMediaUsage(v, VibrationEffect.createWaveform(timings, amplitudes, -1))
                (plan.firstMs + plan.gapMs + plan.secondMs).toInt()
            }
        }
    }

    /** Crisp mechanical detent click for rotating bezel or touch wheel ticks. */
    fun playDetent() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val amp = if (v.hasAmplitudeControl()) 75 else VibrationEffect.DEFAULT_AMPLITUDE
        v.vibrate(VibrationEffect.createOneShot(12L, amp))
    }

    fun cancel() {
        vibrator?.cancel()
    }
}
