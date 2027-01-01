package com.metromini.wear

import com.metromini.wear.engine.HapticPulsePlan
import com.metromini.wear.engine.HapticPulsePlanner
import com.metromini.wear.engine.MetronomeProgression
import com.metromini.wear.model.BeatAccent
import com.metromini.wear.model.MainBeatStyle
import com.metromini.wear.model.MetronomeConfig
import com.metromini.wear.model.OutputMode
import com.metromini.wear.model.SubdivisionType
import com.metromini.wear.model.TimeSignature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetronomeEngineTest {

    @Test
    fun longerMainBeat_firesLongerPulseThanNormalBeat() {
        val cfg = MetronomeConfig(
            bpm = 120,
            signature = TimeSignature(4, 4),
            outputMode = OutputMode.SILENT,
            vibrateStrength = 80,
            longerMainBeatEnabled = true,
            mainBeatStyle = MainBeatStyle.LONGER,
            mainBeatDurationMs = 95
        )
        val mainPlan = HapticPulsePlanner.plan(cfg, BeatAccent.ACCENT, isSubdivision = false, stepIntervalMs = 500.0)
        val normalPlan = HapticPulsePlanner.plan(cfg, BeatAccent.NORMAL, isSubdivision = false, stepIntervalMs = 500.0)

        assertTrue(mainPlan is HapticPulsePlan.OneShot)
        assertTrue(normalPlan is HapticPulsePlan.OneShot)
        mainPlan as HapticPulsePlan.OneShot
        normalPlan as HapticPulsePlan.OneShot

        assertEquals(95L, mainPlan.durationMs)
        assertEquals(35L, normalPlan.durationMs)
        assertTrue("Main beat should be stronger/longer than normal beat", mainPlan.amplitude > normalPlan.amplitude)
    }

    @Test
    fun flatOneFourSignature_automaticallyDisablesLongerMainBeat() {
        val cfg = MetronomeConfig(
            bpm = 160,
            signature = TimeSignature(1, 4),
            longerMainBeatEnabled = true,
            mainBeatStyle = MainBeatStyle.LONGER
        )
        assertFalse(cfg.isMainBeatEmphasisActive)
        val plan = HapticPulsePlanner.plan(cfg, BeatAccent.ACCENT, isSubdivision = false, stepIntervalMs = 375.0)
        assertTrue(plan is HapticPulsePlan.OneShot)
        assertEquals(35L, (plan as HapticPulsePlan.OneShot).durationMs)
    }

    @Test
    fun highBpmClampsLongPulseSoPulsesNeverSmear() {
        val cfg = MetronomeConfig(
            bpm = 280,
            mainBeatStyle = MainBeatStyle.LONGER,
            mainBeatDurationMs = 120
        )
        // At 280 BPM, beat interval is ~214ms; 42% cap is ~90ms
        val plan = HapticPulsePlanner.plan(cfg, BeatAccent.ACCENT, isSubdivision = false, stepIntervalMs = 214.0)
        assertTrue(plan is HapticPulsePlan.OneShot)
        assertTrue((plan as HapticPulsePlan.OneShot).durationMs <= 90L)
    }

    @Test
    fun doubleTapMainBeat_producesDistinctTwoHitWaveform() {
        val cfg = MetronomeConfig(
            bpm = 100,
            mainBeatStyle = MainBeatStyle.DOUBLE_TAP,
            vibrateStrength = 80
        )
        val plan = HapticPulsePlanner.plan(cfg, BeatAccent.ACCENT, isSubdivision = false, stepIntervalMs = 600.0)
        assertTrue(plan is HapticPulsePlan.DoubleTap)
        plan as HapticPulsePlan.DoubleTap
        assertEquals(28L, plan.firstMs)
        assertEquals(32L, plan.gapMs)
        assertEquals(28L, plan.secondMs)
    }

    @Test
    fun subdivisionTap_isShorterAndSofterThanRegularBeat() {
        val cfg = MetronomeConfig(vibrateStrength = 80)
        val normal = HapticPulsePlanner.plan(cfg, BeatAccent.NORMAL, isSubdivision = false, stepIntervalMs = 250.0) as HapticPulsePlan.OneShot
        val sub = HapticPulsePlanner.plan(cfg, BeatAccent.NORMAL, isSubdivision = true, stepIntervalMs = 250.0) as HapticPulsePlan.OneShot
        assertEquals(18L, sub.durationMs)
        assertTrue(sub.amplitude < normal.amplitude)
    }

    @Test
    fun beepOnlyAndMutedBeat_returnSilentHaptics() {
        val beepCfg = MetronomeConfig(outputMode = OutputMode.BEEP)
        assertEquals(HapticPulsePlan.Silent, HapticPulsePlanner.plan(beepCfg, BeatAccent.ACCENT, false, 500.0))

        val silentCfg = MetronomeConfig(outputMode = OutputMode.SILENT)
        assertEquals(HapticPulsePlan.Silent, HapticPulsePlanner.plan(silentCfg, BeatAccent.MUTE, false, 500.0))
    }

    @Test
    fun compoundSixEightSignature_defaultsToLongOneAndMediumFour() {
        val sixEight = TimeSignature(6, 8)
        assertTrue(sixEight.isCompound)
        val accents = sixEight.defaultAccents()
        assertEquals(
            listOf(BeatAccent.ACCENT, BeatAccent.SOFT, BeatAccent.SOFT, BeatAccent.NORMAL, BeatAccent.SOFT, BeatAccent.SOFT),
            accents
        )
    }

    @Test
    fun gapTrainer_mutesEveryFourthBarForPlay3Mute1() {
        val cfg = MetronomeConfig(gapTrainerEnabled = true, gapPlayBars = 3, gapMuteBars = 1)
        assertFalse(MetronomeProgression.isGapMutedBar(cfg, barNumber = 1, inCountIn = false))
        assertFalse(MetronomeProgression.isGapMutedBar(cfg, barNumber = 3, inCountIn = false))
        assertTrue(MetronomeProgression.isGapMutedBar(cfg, barNumber = 4, inCountIn = false))
        assertFalse(MetronomeProgression.isGapMutedBar(cfg, barNumber = 5, inCountIn = false))
        assertTrue(MetronomeProgression.isGapMutedBar(cfg, barNumber = 8, inCountIn = false))
    }

    @Test
    fun rampTrainer_incrementsBpmAndClampsAtTarget() {
        val cfg = MetronomeConfig(bpm = 100, rampEnabled = true, rampStepBpm = 5, rampEveryBars = 2, rampTargetBpm = 110)
        assertEquals(100, MetronomeProgression.effectiveBpmForBar(cfg, barNumber = 1, inCountIn = false))
        assertEquals(100, MetronomeProgression.effectiveBpmForBar(cfg, barNumber = 2, inCountIn = false))
        assertEquals(105, MetronomeProgression.effectiveBpmForBar(cfg, barNumber = 3, inCountIn = false))
        assertEquals(110, MetronomeProgression.effectiveBpmForBar(cfg, barNumber = 5, inCountIn = false))
        assertEquals(110, MetronomeProgression.effectiveBpmForBar(cfg, barNumber = 12, inCountIn = false))
    }

    @Test
    fun swingEighthIntervals_splitBeatBySwingRatio() {
        val fractions = SubdivisionType.EIGHTH.stepFractions(swingPercent = 66)
        val intervals = MetronomeProgression.computeBeatStepIntervalsMs(bpm = 120, fractions = fractions)
        assertEquals(2, intervals.size)
        assertEquals(330.0, intervals[0], 0.5)
        assertEquals(170.0, intervals[1], 0.5)
    }
}
