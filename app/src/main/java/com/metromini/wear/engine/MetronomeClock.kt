package com.metromini.wear.engine

import android.os.Process
import android.os.SystemClock
import com.metromini.wear.model.BeatAccent
import com.metromini.wear.model.MetronomeConfig
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToLong

data class TickEvent(
    val beatIndex: Int,
    val subIndex: Int,
    val isSubdivision: Boolean,
    val barNumber: Int,
    val inCountIn: Boolean,
    val isMutedGapBar: Boolean,
    val effectiveBpm: Int,
    val accent: BeatAccent,
    val stepIntervalMs: Double,
    val tickNumber: Long
)

/**
 * Pure bar/gap/ramp progression rules — easy to unit test deterministically.
 */
object MetronomeProgression {
    fun isGapMutedBar(config: MetronomeConfig, barNumber: Int, inCountIn: Boolean): Boolean {
        if (!config.gapTrainerEnabled || inCountIn) return false
        val play = config.gapPlayBars.coerceAtLeast(1)
        val mute = config.gapMuteBars.coerceAtLeast(1)
        val cyclePos = (barNumber - 1) % (play + mute)
        return cyclePos >= play
    }

    fun effectiveBpmForBar(config: MetronomeConfig, barNumber: Int, inCountIn: Boolean): Int {
        if (!config.rampEnabled || inCountIn) return config.bpm
        val every = config.rampEveryBars.coerceAtLeast(1)
        val steps = (barNumber - 1) / every
        val ramped = config.bpm + (steps * config.rampStepBpm)
        return if (config.rampStepBpm >= 0) {
            ramped.coerceAtMost(config.rampTargetBpm.coerceAtLeast(config.bpm)).coerceIn(20, 300)
        } else {
            ramped.coerceAtLeast(config.rampTargetBpm.coerceAtMost(config.bpm)).coerceIn(20, 300)
        }
    }

    /**
     * Returns delta nanoseconds from one step to the next inside a beat.
     */
    fun computeBeatStepIntervalsMs(
        bpm: Int,
        fractions: List<Pair<Double, Boolean>>
    ): List<Double> {
        val beatMs = 60_000.0 / bpm.coerceIn(20, 300)
        if (fractions.isEmpty()) return listOf(beatMs)
        return List(fractions.size) { idx ->
            val currentFrac = fractions[idx].first
            val nextFrac = if (idx + 1 < fractions.size) fractions[idx + 1].first else 1.0 + fractions[0].first
            ((nextFrac - currentFrac) * beatMs).coerceAtLeast(25.0)
        }
    }
}

/**
 * High-precision monotonic clock running on an isolated urgent-audio thread.
 * Anchors every beat to SystemClock.elapsedRealtimeNanos() to guarantee zero drift.
 */
class MetronomeClock(
    private val configRef: AtomicReference<MetronomeConfig>,
    private val onTick: (TickEvent) -> Unit,
    private val onAutoStopped: () -> Unit
) {
    private val running = AtomicBoolean(false)
    private var workerThread: Thread? = null

    fun start() {
        if (!running.compareAndSet(false, true)) return
        workerThread = Thread({ runLoop() }, "MetroMini-Clock").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun stop() {
        running.set(false)
        workerThread?.interrupt()
        workerThread = null
    }

    private fun runLoop() {
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }

        val sessionStartNs = SystemClock.elapsedRealtimeNanos()
        var nextTickNs = sessionStartNs

        val initialConfig = configRef.get()
        var countInRemainingBars = initialConfig.countInBars.coerceIn(0, 2)
        var barNumber = 1
        var beatIndex = 0
        var subIndex = 0
        var tickNumber = 0L

        while (running.get()) {
            val cfg = configRef.get()

            // Battery safety auto-stop
            if (cfg.autoStopMinutes > 0) {
                val elapsedMin = (SystemClock.elapsedRealtimeNanos() - sessionStartNs) / 60_000_000_000.0
                if (elapsedMin >= cfg.autoStopMinutes) {
                    running.set(false)
                    onAutoStopped()
                    break
                }
            }

            val inCountIn = countInRemainingBars > 0
            val effectiveBpm = MetronomeProgression.effectiveBpmForBar(cfg, barNumber, inCountIn)
            val fractions = cfg.subdivision.stepFractions(cfg.swingPercent)
            val intervalsMs = MetronomeProgression.computeBeatStepIntervalsMs(effectiveBpm, fractions)

            val safeBeatIdx = beatIndex % cfg.signature.numerator.coerceAtLeast(1)
            val safeSubIdx = subIndex % fractions.size
            val isSub = fractions[safeSubIdx].second
            val stepMs = intervalsMs[safeSubIdx]

            val accents = cfg.effectiveAccents
            val rawAccent = accents.getOrElse(safeBeatIdx) { BeatAccent.NORMAL }
            val mutedGap = MetronomeProgression.isGapMutedBar(cfg, barNumber, inCountIn)
            val effectiveAccent = if (mutedGap) BeatAccent.MUTE else rawAccent

            // Wait precisely until nextTickNs (coarse sleep + 1.5ms spin finish)
            if (!waitUntil(nextTickNs)) break

            tickNumber++
            onTick(
                TickEvent(
                    beatIndex = safeBeatIdx,
                    subIndex = safeSubIdx,
                    isSubdivision = isSub,
                    barNumber = barNumber,
                    inCountIn = inCountIn,
                    isMutedGapBar = mutedGap,
                    effectiveBpm = effectiveBpm,
                    accent = effectiveAccent,
                    stepIntervalMs = stepMs,
                    tickNumber = tickNumber
                )
            )

            // Advance monotonic deadline with zero cumulative drift
            val stepNs = (stepMs * 1_000_000.0).roundToLong()
            nextTickNs += stepNs
            val nowNs = SystemClock.elapsedRealtimeNanos()
            if (nowNs - nextTickNs > stepNs * 2) {
                nextTickNs = nowNs + stepNs
            }

            // Advance beat & bar cursors
            subIndex++
            if (subIndex >= fractions.size) {
                subIndex = 0
                beatIndex++
                if (beatIndex >= cfg.signature.numerator.coerceAtLeast(1)) {
                    beatIndex = 0
                    if (countInRemainingBars > 0) {
                        countInRemainingBars--
                    } else {
                        barNumber++
                    }
                }
            }
        }
    }

    private fun waitUntil(targetNs: Long): Boolean {
        while (running.get()) {
            val remainingNs = targetNs - SystemClock.elapsedRealtimeNanos()
            if (remainingNs <= 0L) return true
            if (remainingNs > 2_500_000L) {
                val sleepMs = (remainingNs - 1_500_000L) / 1_000_000L
                try {
                    Thread.sleep(sleepMs.coerceAtMost(200L))
                } catch (_: InterruptedException) {
                    return false
                }
            } else {
                // Sub-millisecond precision finish
                Thread.yield()
            }
        }
        return false
    }
}
