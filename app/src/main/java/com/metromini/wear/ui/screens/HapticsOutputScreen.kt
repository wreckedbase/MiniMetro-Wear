package com.metromini.wear.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Text
import com.metromini.wear.model.MainBeatStyle
import com.metromini.wear.model.MetronomeConfig
import com.metromini.wear.model.OutputMode
import com.metromini.wear.model.SoundPack
import com.metromini.wear.model.strengthLabel
import com.metromini.wear.ui.components.CompactToggle
import com.metromini.wear.ui.components.LiveClockHeader
import com.metromini.wear.ui.components.SelectablePill
import com.metromini.wear.ui.components.WatchCard
import com.metromini.wear.ui.components.rotaryStepInput
import com.metromini.wear.ui.theme.LocalMetroColors
import kotlin.math.roundToInt

/**
 * Screen 2 — Killer Haptic & Sound Output Controls.
 * - Silent / Both / Beep selector
 * - Vibrate Strength (10-100% + live TEST pulse)
 * - Signature-aware Longer Main Beat toggle + Longer / 2x Tap / Stronger
 * - Adjustable Beep Volume (20-100% + live TEST click)
 * - 8 Synthesized Sound Packs with automatic 2-beat preview on tap
 */
@Composable
fun HapticsOutputScreen(
    config: MetronomeConfig,
    onSetOutputMode: (OutputMode) -> Unit,
    onSetStrength: (Int, Boolean) -> Unit,
    onTestPulse: () -> Unit,
    onSetLongerMainBeat: (Boolean) -> Unit,
    onSetMainBeatStyle: (MainBeatStyle) -> Unit,
    onSetMainBeatDuration: (Int) -> Unit,
    onSetAudioVolume: (Float) -> Unit,
    onTestAudio: () -> Unit,
    onSetSoundPack: (SoundPack) -> Unit
) {
    val c = LocalMetroColors.current
    val scroll = rememberScrollState()
    val volPercent = (config.audioVolume * 100f).roundToInt().coerceIn(10, 100)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .rotaryStepInput(focusTrigger = config.outputMode) { delta ->
                if (config.outputMode == OutputMode.BEEP) {
                    onSetAudioVolume((config.audioVolume + delta * 0.1f).coerceIn(0.2f, 1.0f))
                } else {
                    onSetStrength(config.vibrateStrength + delta * 5, true)
                }
            }
            .verticalScroll(scroll)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp)
    ) {
        LiveClockHeader(subtitle = "OUTPUT & HAPTICS")

        // 3-Way Output Mode Picker: SILENT / BOTH / BEEP
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(999.dp))
                .padding(3.dp)
        ) {
            OutputMode.entries.forEach { mode ->
                val selected = config.outputMode == mode
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) c.accent else Color.Transparent)
                        .clickable { onSetOutputMode(mode) }
                        .padding(vertical = 6.dp)
                ) {
                    Text(
                        text = mode.label,
                        color = if (selected) c.accentText else c.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                    )
                }
            }
        }

        // Vibrate Strength Card (5 Tappable Bars + Live TEST Pulse)
        WatchCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "VIBRATE",
                        color = c.textSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${config.vibrateStrength}% · ${strengthLabel(config.vibrateStrength)}",
                        color = if (c.accent == c.text) c.text else c.accent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(20, 40, 60, 80, 100).forEach { lvl ->
                        val active = config.vibrateStrength >= lvl
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) c.accent else c.surfaceAlt)
                                .border(
                                    1.dp,
                                    if (active) Color.Transparent else c.border,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { onSetStrength(lvl, true) }
                        )
                    }
                    Spacer(Modifier.height(1.dp))
                    SelectablePill(
                        label = "TEST",
                        selected = true,
                        softStyle = true,
                        onClick = onTestPulse
                    )
                }
            }
        }

        // Longer Main Beat (Signature-Aware Toggle + Style + Duration)
        WatchCard(accentBorder = config.isMainBeatEmphasisActive) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Longer Main Beat",
                            color = c.text,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val sub = when {
                            config.signature.isFlatUnaccented -> "Auto-off in 1/4 Flat"
                            !config.longerMainBeatEnabled -> "Even beats (${config.signature.display})"
                            config.mainBeatStyle == MainBeatStyle.LONGER -> "${config.signature.display} · Beat 1 = ${config.mainBeatDurationMs}ms"
                            config.mainBeatStyle == MainBeatStyle.DOUBLE_TAP -> "${config.signature.display} · 2× crisp tap"
                            else -> "${config.signature.display} · Boosted amp"
                        }
                        Text(
                            text = sub,
                            color = c.textSecondary,
                            fontSize = 9.5.sp
                        )
                    }
                    CompactToggle(
                        checked = config.longerMainBeatEnabled && !config.signature.isFlatUnaccented,
                        onToggle = { onSetLongerMainBeat(!config.longerMainBeatEnabled) }
                    )
                }

                if (config.longerMainBeatEnabled && !config.signature.isFlatUnaccented) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(
                            MainBeatStyle.LONGER to "Longer",
                            MainBeatStyle.DOUBLE_TAP to "2× Tap",
                            MainBeatStyle.STRONGER to "Stronger"
                        ).forEach { (style, label) ->
                            SelectablePill(
                                label = label,
                                selected = config.mainBeatStyle == style,
                                onClick = { onSetMainBeatStyle(style) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (config.mainBeatStyle == MainBeatStyle.LONGER) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pulse length", color = c.textSecondary, fontSize = 9.5.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(70, 95, 125).forEach { ms ->
                                    SelectablePill(
                                        label = "${ms}ms",
                                        selected = config.mainBeatDurationMs == ms,
                                        onClick = { onSetMainBeatDuration(ms) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Adjustable Beep Volume Card (5 Tappable Bars + Live TEST Click)
        WatchCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "BEEP VOLUME",
                        color = c.textSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$volPercent%",
                        color = if (c.accent == c.text) c.text else c.accent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(20, 40, 60, 80, 100).forEach { lvl ->
                        val active = volPercent >= lvl
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) c.accent else c.surfaceAlt)
                                .border(
                                    1.dp,
                                    if (active) Color.Transparent else c.border,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { onSetAudioVolume(lvl / 100f) }
                        )
                    }
                    Spacer(Modifier.height(1.dp))
                    SelectablePill(
                        label = "TEST",
                        selected = true,
                        softStyle = true,
                        onClick = onTestAudio
                    )
                }
            }
        }

        // 8 Synthesized Sound Packs (Tap to select & hear 2-beat preview)
        WatchCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "BEEP SOUNDS (TAP TO PREVIEW)",
                    color = c.textSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                SoundPack.entries.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { pack ->
                            SelectablePill(
                                label = pack.label,
                                selected = config.soundPack == pack,
                                onClick = { onSetSoundPack(pack) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
