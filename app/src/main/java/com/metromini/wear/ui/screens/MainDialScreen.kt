package com.metromini.wear.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Text
import com.metromini.wear.model.BeatAccent
import com.metromini.wear.model.MainBeatStyle
import com.metromini.wear.model.MetronomeConfig
import com.metromini.wear.model.MetronomePlaybackState
import com.metromini.wear.model.OutputMode
import com.metromini.wear.model.SubdivisionType
import com.metromini.wear.model.tempoMarking
import com.metromini.wear.ui.components.CircularBeatArc
import com.metromini.wear.ui.components.HoldRepeatCircleButton
import com.metromini.wear.ui.components.LiveClockHeader
import com.metromini.wear.ui.components.PrimaryActionPill
import com.metromini.wear.ui.components.rotaryStepInput
import com.metromini.wear.ui.theme.LocalMetroColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainDialScreen(
    config: MetronomeConfig,
    playback: MetronomePlaybackState,
    onAdjustBpm: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onSetStageLocked: (Boolean) -> Unit,
    onOpenBpmPicker: () -> Unit,
    onOpenHaptics: () -> Unit,
    onOpenTimeSig: () -> Unit,
    onOpenSubdivisions: () -> Unit,
    onOpenTapTempo: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = LocalMetroColors.current
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val compact = screenHeight <= 200
    val ultraCompact = screenHeight <= 185
    var edgeFlash by remember { mutableStateOf(false) }

    // Trigger clean perimeter edge flash on Beat 1 (downbeat) when enabled
    LaunchedEffect(playback.tickCounter) {
        if (
            playback.isPlaying &&
            config.edgeFlashEnabled &&
            !playback.isMutedGapBar &&
            playback.currentSubIndex == 0 &&
            playback.lastPulseAccent == BeatAccent.ACCENT
        ) {
            edgeFlash = true
            delay(110L)
            edgeFlash = false
        }
    }

    val isDownbeatActive = playback.isPlaying &&
        playback.currentBeatIndex == 0 &&
        !config.signature.isFlatUnaccented &&
        !playback.isMutedGapBar

    val displayBpm = if (playback.isPlaying) playback.effectiveBpm else config.bpm
    val modeShort = when (config.outputMode) {
        OutputMode.SILENT -> "VIB ${config.vibrateStrength}%"
        OutputMode.BOTH -> "BOTH ${config.vibrateStrength}%"
        OutputMode.BEEP -> "BEEP ${(config.audioVolume * 100).toInt()}%"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .rotaryStepInput(
                enabled = !playback.stageLocked,
                focusTrigger = Pair(playback.isPlaying, playback.stageLocked)
            ) { delta ->
                onAdjustBpm(delta)
            }
    ) {
        CircularBeatArc(
            accents = config.effectiveAccents,
            activeBeatIndex = if (playback.isPlaying) playback.currentBeatIndex else -1,
            edgeFlashActive = edgeFlash
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (compact) 10.dp else 14.dp,
                    end = if (compact) 10.dp else 14.dp,
                    top = if (ultraCompact) 6.dp else if (compact) 9.dp else 12.dp,
                    bottom = if (ultraCompact) 6.dp else if (compact) 10.dp else 14.dp
                )
        ) {
            // Top Clock + Quick Functional Pills (or Active Beat Status + Stage Lock)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                LiveClockHeader()
                Spacer(Modifier.height(4.dp))

                if (!playback.isPlaying) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Output/Haptics Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(c.accentSoft)
                                .clickable(onClick = onOpenHaptics)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(c.accent)
                            )
                            Text(
                                text = modeShort,
                                color = if (c.accent == c.text) c.text else c.accent,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        // Time Signature Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(c.surface)
                                .border(1.dp, c.border, RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenTimeSig)
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = config.signature.display,
                                color = c.text,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        // Larger, clearer Subdivision Pill (shows symbol + multiplier e.g. "♩ 1×", "♫ 2×")
                        val subActive = config.subdivision != SubdivisionType.QUARTER
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (subActive) c.accentSoft else c.surface)
                                .border(
                                    1.dp,
                                    if (subActive) c.accent else c.border,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable(onClick = onOpenSubdivisions)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = config.subdivision.badge,
                                color = if (subActive && c.accent != c.text) c.accent else c.text,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    val statusLabel = when {
                        playback.stageLocked -> "LOCKED · HOLD TO UNLOCK"
                        playback.inCountIn -> "COUNT-IN · BEAT ${playback.currentBeatIndex + 1}"
                        playback.isMutedGapBar -> "GAP BAR ${playback.currentBar} · MUTE"
                        else -> "BEAT ${playback.currentBeatIndex + 1}/${config.signature.numerator} · BAR ${playback.currentBar}"
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (playback.isMutedGapBar) c.surface else c.accentSoft)
                                .border(
                                    1.dp,
                                    if (playback.isMutedGapBar) c.border else Color.Transparent,
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = statusLabel,
                                color = if (playback.isMutedGapBar) c.textSecondary else if (c.accent == c.text) c.text else c.accent,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // Stage Lock button (crisp vector padlock; tap to lock, long-press to unlock)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (playback.stageLocked) c.accent else c.surface)
                                .border(1.dp, if (playback.stageLocked) c.accent else c.border, CircleShape)
                                .semantics { contentDescription = if (playback.stageLocked) "Locked, hold to unlock" else "Lock screen" }
                                .combinedClickable(
                                    onClick = { if (!playback.stageLocked) onSetStageLocked(true) },
                                    onLongClick = { onSetStageLocked(!playback.stageLocked) }
                                )
                        ) {
                            val iconTint = if (playback.stageLocked) c.accentText else c.textSecondary
                            Canvas(modifier = Modifier.size(11.dp)) {
                                val sw = 1.4.dp.toPx()
                                // Lock body
                                drawRoundRect(
                                    color = iconTint,
                                    topLeft = Offset(1.dp.toPx(), 5.dp.toPx()),
                                    size = Size(9.dp.toPx(), 5.5.dp.toPx()),
                                    cornerRadius = CornerRadius(1.5.dp.toPx()),
                                    style = Stroke(width = sw)
                                )
                                // Shackle (closed when locked, raised slightly when unlocked)
                                drawArc(
                                    color = iconTint,
                                    startAngle = 180f,
                                    sweepAngle = if (playback.stageLocked) 180f else 145f,
                                    useCenter = false,
                                    topLeft = Offset(2.8.dp.toPx(), 1.dp.toPx()),
                                    size = Size(5.4.dp.toPx(), 6.dp.toPx()),
                                    style = Stroke(width = sw)
                                )
                            }
                        }
                    }
                }
            }

            // Center Universal BPM Control Row (Tap -/+, Hold +-5, Drag vertically on BPM, Tap BPM for Picker)
            var dragAccumulator by remember { mutableFloatStateOf(0f) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                HoldRepeatCircleButton(
                    symbol = "−",
                    contentDesc = "Decrease BPM",
                    size = if (compact) 32.dp else 38.dp,
                    enabled = !playback.stageLocked,
                    onTap = { onAdjustBpm(-1) },
                    onHoldRepeat = { onAdjustBpm(-5) }
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !playback.stageLocked, onClick = onOpenBpmPicker)
                        .pointerInput(playback.stageLocked) {
                            if (playback.stageLocked) return@pointerInput
                            detectVerticalDragGestures(
                                onDragEnd = { dragAccumulator = 0f },
                                onDragCancel = { dragAccumulator = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    dragAccumulator -= dragAmount
                                    val pxPerBpm = 10f
                                    while (dragAccumulator >= pxPerBpm) {
                                        onAdjustBpm(1)
                                        dragAccumulator -= pxPerBpm
                                    }
                                    while (dragAccumulator <= -pxPerBpm) {
                                        onAdjustBpm(-1)
                                        dragAccumulator += pxPerBpm
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = displayBpm.toString(),
                        color = if (isDownbeatActive) c.accent else c.text,
                        fontSize = if (ultraCompact) 32.sp else if (compact) 38.sp else 46.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.5).sp,
                        maxLines = 1
                    )
                    Text(
                        text = if (playback.isPlaying) {
                            modeShort
                        } else {
                            "BPM · ${tempoMarking(displayBpm)}"
                        },
                        color = c.textSecondary,
                        fontSize = if (compact) 8.5.sp else 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        maxLines = 1
                    )
                }

                HoldRepeatCircleButton(
                    symbol = "+",
                    contentDesc = "Increase BPM",
                    size = if (compact) 32.dp else 38.dp,
                    enabled = !playback.stageLocked,
                    onTap = { onAdjustBpm(1) },
                    onHoldRepeat = { onAdjustBpm(5) }
                )
            }

            // Understated Beat Dots + Longer Main Beat Indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val visibleDots = config.effectiveAccents.take(6)
                visibleDots.forEachIndexed { idx, acc ->
                    val active = playback.isPlaying && playback.currentBeatIndex == idx && !playback.isMutedGapBar
                    val isMain = acc == BeatAccent.ACCENT && config.isMainBeatEmphasisActive
                    val dotWidth = if (isMain) 12.dp else 5.dp
                    val dotColor = when {
                        acc == BeatAccent.MUTE -> c.border
                        active && isMain -> c.accent
                        active -> c.text
                        isMain -> c.accent.copy(alpha = 0.75f)
                        else -> c.beatRegular.copy(alpha = 0.35f)
                    }
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(dotColor)
                    )
                }
                val mainDesc = when {
                    !config.outputMode.hapticEnabled -> "Audio Only"
                    !config.isMainBeatEmphasisActive -> "Even Beats"
                    config.mainBeatStyle == MainBeatStyle.LONGER -> "Long 1 · ${config.mainBeatDurationMs}ms"
                    config.mainBeatStyle == MainBeatStyle.DOUBLE_TAP -> "2× Tap · Beat 1"
                    else -> "Strong Beat 1"
                }
                Text(
                    text = mainDesc,
                    color = c.textSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            // Primary Start / Stop CTA + Bottom Dock
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PrimaryActionPill(
                    label = if (playback.isPlaying) "■ STOP" else "▶ START",
                    isDestructive = playback.isPlaying,
                    compact = compact,
                    onClick = {
                        if (!playback.stageLocked) onTogglePlay()
                    }
                )
                Spacer(Modifier.height(if (ultraCompact) 3.dp else if (compact) 4.dp else 6.dp))

                if (!playback.isPlaying) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockCircleChip(
                            label = "TAP",
                            onClick = onOpenTapTempo,
                            modifier = Modifier.padding(bottom = if (ultraCompact) 0.dp else 6.dp)
                        )
                        DockCircleChip(
                            label = "LIST",
                            onClick = onOpenPresets,
                            modifier = Modifier.padding(top = if (ultraCompact) 0.dp else 4.dp)
                        )
                        DockCircleChip(
                            label = "⚙",
                            onClick = onOpenSettings,
                            modifier = Modifier.padding(bottom = if (ultraCompact) 0.dp else 6.dp)
                        )
                    }
                } else {
                    Text(
                        text = if (playback.stageLocked) "HOLD LOCK TO UNLOCK" else "TAP OR DRAG BPM",
                        color = c.textMuted,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DockCircleChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalMetroColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(24.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp)
    ) {
        Text(
            text = label,
            color = c.textSecondary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
