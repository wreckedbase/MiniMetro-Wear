package com.metromini.wear.model

import kotlinx.serialization.Serializable

@Serializable
enum class OutputMode(val label: String) {
    SILENT("SILENT"),
    BOTH("BOTH"),
    BEEP("BEEP");

    val hapticEnabled: Boolean get() = this == SILENT || this == BOTH
    val audioEnabled: Boolean get() = this == BEEP || this == BOTH
}

@Serializable
enum class MainBeatStyle(val label: String) {
    LONGER("Longer"),
    DOUBLE_TAP("Double-Tap"),
    STRONGER("Stronger"),
    OFF("Off")
}

@Serializable
enum class BeatAccent {
    MUTE,
    SOFT,
    NORMAL,
    ACCENT;

    fun nextCycle(): BeatAccent = when (this) {
        ACCENT -> NORMAL
        NORMAL -> SOFT
        SOFT -> MUTE
        MUTE -> ACCENT
    }
}

@Serializable
enum class SubdivisionType(val label: String, val symbol: String, val badge: String) {
    QUARTER("Quarter (1)", "♩", "♩ 1×"),
    EIGHTH("Eighth (2)", "♫", "♫ 2×"),
    TRIPLET("Triplets (3)", "3", "3×"),
    SIXTEENTH("Sixteenth (4)", "♬", "♬ 4×"),
    DOTTED_EIGHTH("Dotted 8th", "♪.♬", "♪. D"),
    OFFBEAT("Offbeat", "– ♪", "– ♪");

    /**
     * Returns relative onset fractions within a single beat [0.0, 1.0) paired with
     * whether that onset is the main beat (index 0) or a subdivision tap.
     */
    fun stepFractions(swingPercent: Int = 50): List<Pair<Double, Boolean>> {
        val swing = swingPercent.coerceIn(50, 75) / 100.0
        return when (this) {
            QUARTER -> listOf(0.0 to false)
            EIGHTH -> listOf(0.0 to false, swing to true)
            TRIPLET -> listOf(0.0 to false, 1.0 / 3.0 to true, 2.0 / 3.0 to true)
            SIXTEENTH -> listOf(0.0 to false, 0.25 to true, 0.5 to true, 0.75 to true)
            DOTTED_EIGHTH -> listOf(0.0 to false, 0.75 to true)
            OFFBEAT -> listOf(swing to true)
        }
    }
}

@Serializable
enum class SoundPack(val label: String) {
    DIGITAL_BEEP("Digital Beep"),
    WOODBLOCK("Woodblock"),
    RIMSHOT("Rimshot"),
    SOFT_TICK("Soft Tick"),
    MECHANICAL("Mechanical"),
    COWBELL("Cowbell"),
    HI_HAT("Hi-Hat"),
    MARIMBA("Marimba")
}

@Serializable
enum class ThemeAppearance(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("Auto")
}

@Serializable
enum class ColorPaletteId(val label: String) {
    COBALT("Monochrome Cobalt"),
    SWISS_RED("Studio Swiss"),
    BRASS("Horology Brass"),
    SAGE("Botanical Sage"),
    INK_CHALK("Ink & Chalk")
}

@Serializable
data class TimeSignature(
    val numerator: Int = 4,
    val denominator: Int = 4
) {
    val display: String get() = "$numerator/$denominator"
    val isFlatUnaccented: Boolean get() = numerator <= 1
    val isCompound: Boolean get() = denominator == 8 && numerator >= 6 && numerator % 3 == 0

    fun defaultAccents(): List<BeatAccent> {
        if (numerator <= 1) return listOf(BeatAccent.NORMAL)
        return List(numerator.coerceIn(1, 16)) { index ->
            when {
                index == 0 -> BeatAccent.ACCENT
                isCompound && index % 3 == 0 -> BeatAccent.NORMAL
                isCompound -> BeatAccent.SOFT
                else -> BeatAccent.NORMAL
            }
        }
    }

    companion object {
        val PRESETS = listOf(
            TimeSignature(2, 4),
            TimeSignature(3, 4),
            TimeSignature(4, 4),
            TimeSignature(5, 4),
            TimeSignature(6, 8),
            TimeSignature(7, 8),
            TimeSignature(9, 8),
            TimeSignature(12, 8),
            TimeSignature(1, 4)
        )
    }
}

@Serializable
data class MetronomePreset(
    val id: String,
    val name: String,
    val bpm: Int,
    val signature: TimeSignature,
    val subdivision: SubdivisionType = SubdivisionType.QUARTER,
    val outputMode: OutputMode = OutputMode.SILENT,
    val vibrateStrength: Int = 80,
    val longerMainBeat: Boolean = true
) {
    companion object {
        val DEFAULTS = listOf(
            MetronomePreset("p1", "Autumn Leaves", 126, TimeSignature(4, 4), SubdivisionType.QUARTER, OutputMode.SILENT, 80, true),
            MetronomePreset("p2", "Take Five", 172, TimeSignature(5, 4), SubdivisionType.QUARTER, OutputMode.SILENT, 90, true),
            MetronomePreset("p3", "Blue Danube Waltz", 114, TimeSignature(3, 4), SubdivisionType.QUARTER, OutputMode.SILENT, 80, true),
            MetronomePreset("p4", "Slow Blues", 68, TimeSignature(12, 8), SubdivisionType.QUARTER, OutputMode.SILENT, 75, true),
            MetronomePreset("p5", "Acoustic Warmup", 88, TimeSignature(6, 8), SubdivisionType.EIGHTH, OutputMode.BOTH, 75, true),
            MetronomePreset("p6", "Funk Groove", 105, TimeSignature(4, 4), SubdivisionType.SIXTEENTH, OutputMode.SILENT, 80, true),
            MetronomePreset("p7", "Balkan 7/8", 136, TimeSignature(7, 8), SubdivisionType.QUARTER, OutputMode.SILENT, 85, true),
            MetronomePreset("p8", "Run Cadence", 175, TimeSignature(1, 4), SubdivisionType.QUARTER, OutputMode.SILENT, 90, false)
        )
    }
}

@Serializable
data class MetronomeConfig(
    val bpm: Int = 120,
    val signature: TimeSignature = TimeSignature(4, 4),
    val beatAccents: List<BeatAccent> = TimeSignature(4, 4).defaultAccents(),
    val subdivision: SubdivisionType = SubdivisionType.QUARTER,
    val swingPercent: Int = 50,
    val outputMode: OutputMode = OutputMode.SILENT,
    val vibrateStrength: Int = 80,             // 10..100%
    val longerMainBeatEnabled: Boolean = true,
    val mainBeatStyle: MainBeatStyle = MainBeatStyle.LONGER,
    val mainBeatDurationMs: Int = 95,          // 60..150ms
    val soundPack: SoundPack = SoundPack.DIGITAL_BEEP,
    val audioVolume: Float = 0.85f,            // 0.1..1.0
    val audioHapticOffsetMs: Int = 0,          // -80..+80ms
    val edgeFlashEnabled: Boolean = true,
    val countInBars: Int = 0,                  // 0, 1, 2
    val gapTrainerEnabled: Boolean = false,
    val gapPlayBars: Int = 3,
    val gapMuteBars: Int = 1,
    val rampEnabled: Boolean = false,
    val rampStepBpm: Int = 2,
    val rampEveryBars: Int = 4,
    val rampTargetBpm: Int = 160,
    val autoStopMinutes: Int = 60,             // 0 = Off, 15, 30, 60
    val keepScreenOn: Boolean = false,
    val stayActiveWhenPaused: Boolean = true,  // Keeps Ambient/Standby session open while paused
    val appearance: ThemeAppearance = ThemeAppearance.DARK,
    val palette: ColorPaletteId = ColorPaletteId.COBALT
) {
    val effectiveAccents: List<BeatAccent>
        get() = if (beatAccents.size == signature.numerator) beatAccents else signature.defaultAccents()

    val isMainBeatEmphasisActive: Boolean
        get() = longerMainBeatEnabled && !signature.isFlatUnaccented && mainBeatStyle != MainBeatStyle.OFF
}

data class MetronomePlaybackState(
    val isPlaying: Boolean = false,
    val currentBeatIndex: Int = -1,
    val currentSubIndex: Int = 0,
    val currentBar: Int = 1,
    val inCountIn: Boolean = false,
    val isMutedGapBar: Boolean = false,
    val effectiveBpm: Int = 120,
    val lastPulseDurationMs: Int = 0,
    val lastPulseAccent: BeatAccent = BeatAccent.NORMAL,
    val tickCounter: Long = 0L,
    val stageLocked: Boolean = false
)

fun tempoMarking(bpm: Int): String = when {
    bpm < 60 -> "LARGO"
    bpm < 76 -> "ADAGIO"
    bpm < 108 -> "ANDANTE"
    bpm < 120 -> "MODERATO"
    bpm < 156 -> "ALLEGRO"
    bpm < 176 -> "VIVACE"
    else -> "PRESTO"
}

fun strengthLabel(strength: Int): String = when {
    strength <= 20 -> "WHISPER"
    strength <= 40 -> "SOFT"
    strength <= 60 -> "MEDIUM"
    strength <= 85 -> "STRONG"
    else -> "MAX"
}
