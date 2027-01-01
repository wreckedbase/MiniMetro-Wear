package com.metromini.wear.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Text
import com.metromini.wear.model.BeatAccent
import com.metromini.wear.ui.theme.LocalMetroColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Captures physical rotating bezel / digital crown events with delta accumulation
 * tuned for Samsung Galaxy Watch Classic tactile detents.
 * Automatically re-requests focus whenever focusTrigger changes (e.g. Start/Stop).
 */
fun Modifier.rotaryStepInput(
    enabled: Boolean = true,
    focusTrigger: Any = Unit,
    thresholdPx: Float = 22f,
    onStep: (Int) -> Unit
): Modifier = composed {
    val focusRequester = remember { FocusRequester() }
    var accumulated by remember { mutableFloatStateOf(0f) }
    val currentOnStep by rememberUpdatedState(onStep)
    val currentEnabled by rememberUpdatedState(enabled)

    LaunchedEffect(focusTrigger) {
        runCatching { focusRequester.requestFocus() }
    }

    this
        .focusRequester(focusRequester)
        .focusable()
        .onRotaryScrollEvent { event ->
            if (!currentEnabled) return@onRotaryScrollEvent true
            accumulated += event.verticalScrollPixels
            while (accumulated >= thresholdPx) {
                currentOnStep(1)
                accumulated -= thresholdPx
            }
            while (accumulated <= -thresholdPx) {
                currentOnStep(-1)
                accumulated += thresholdPx
            }
            true
        }
}

/**
 * Segmented circular top beat arc matching our audited watch mockups.
 * Zero glow halos; crisp geometric strokes with Beat 1 in palette accent.
 */
@Composable
fun CircularBeatArc(
    accents: List<BeatAccent>,
    activeBeatIndex: Int,
    edgeFlashActive: Boolean,
    modifier: Modifier = Modifier
) {
    val c = LocalMetroColors.current
    Canvas(modifier = modifier.fillMaxSize()) {
        val inset = 5.dp.toPx()
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)

        if (edgeFlashActive) {
            drawArc(
                color = c.accent.copy(alpha = 0.85f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
                style = Stroke(width = 3.dp.toPx())
            )
        }

        val count = accents.size.coerceAtLeast(1)
        val totalSpan = 216f
        val startBase = -198f // -108 deg from 12 o'clock (-90 - 108)
        val gap = if (count <= 6) 6f else 3.5f
        val segSpan = ((totalSpan - gap * (count - 1)) / count).coerceAtLeast(6f)

        accents.forEachIndexed { idx, level ->
            val startAngle = startBase + idx * (segSpan + gap)
            val isActive = idx == activeBeatIndex
            val isAccent = level == BeatAccent.ACCENT
            val color = when {
                level == BeatAccent.MUTE -> c.border
                isAccent -> c.accent
                else -> c.beatRegular
            }
            val alpha = when {
                level == BeatAccent.MUTE -> 0.35f
                isActive -> 1f
                isAccent -> 0.88f
                else -> 0.32f
            }
            val strokePx = when {
                isActive && isAccent -> 5.5.dp.toPx()
                isAccent -> 4.2.dp.toPx()
                isActive -> 4.dp.toPx()
                else -> 2.6.dp.toPx()
            }
            drawArc(
                color = color.copy(alpha = alpha),
                startAngle = startAngle,
                sweepAngle = segSpan,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Large touch-friendly circular +/- button: single tap fires +-1, press-and-hold repeats +-5.
 */
@Composable
fun HoldRepeatCircleButton(
    symbol: String,
    contentDesc: String,
    size: Dp = 38.dp,
    enabled: Boolean = true,
    onTap: () -> Unit,
    onHoldRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalMetroColors.current
    val scope = rememberCoroutineScope()
    val currentTap by rememberUpdatedState(onTap)
    val currentHold by rememberUpdatedState(onHoldRepeat)
    val currentEnabled by rememberUpdatedState(enabled)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(c.surface)
            .border(1.dp, c.border, CircleShape)
            .semantics { contentDescription = contentDesc }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (!currentEnabled) {
                        waitForUpOrCancellation()
                        return@awaitEachGesture
                    }
                    var held = false
                    val holdJob = scope.launch {
                        delay(360L)
                        held = true
                        while (true) {
                            currentHold()
                            delay(145L)
                        }
                    }
                    waitForUpOrCancellation()
                    holdJob.cancel()
                    if (!held) currentTap()
                }
            }
    ) {
        Text(
            text = symbol,
            color = if (enabled) c.text else c.textMuted,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun LiveClockHeader(
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val c = LocalMetroColors.current
    var timeText by remember { mutableStateOf(currentClockString()) }
    LaunchedEffect(Unit) {
        while (true) {
            timeText = currentClockString()
            delay(15_000L)
        }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = timeText,
            color = c.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = c.accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun currentClockString(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

@Composable
fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    softStyle: Boolean = false
) {
    val c = LocalMetroColors.current
    val bg = when {
        selected && softStyle -> c.accentSoft
        selected -> c.accent
        else -> c.surface
    }
    val textColor = when {
        selected && softStyle -> if (c.accent == c.text) c.text else c.accent
        selected -> c.accentText
        else -> c.textSecondary
    }
    val borderColor = if (selected) Color.Transparent else c.border

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CompactToggle(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalMetroColors.current
    Box(
        modifier = modifier
            .width(38.dp)
            .height(21.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (checked) c.accent else c.surfaceAlt)
            .border(1.dp, if (checked) Color.Transparent else c.border, RoundedCornerShape(999.dp))
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(horizontal = 3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(15.dp)
                .clip(CircleShape)
                .background(if (checked) c.accentText else c.textSecondary)
        )
    }
}

@Composable
fun WatchCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val c = LocalMetroColors.current
    val base = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(c.surface)
        .border(
            width = if (accentBorder) 1.5.dp else 1.dp,
            color = if (accentBorder) c.accent else c.border,
            shape = RoundedCornerShape(16.dp)
        )
    val clickableMod = if (onClick != null) base.clickable(onClick = onClick) else base
    Box(modifier = clickableMod.padding(horizontal = 12.dp, vertical = 9.dp)) {
        content()
    }
}

@Composable
fun PrimaryActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
    compact: Boolean = false
) {
    val c = LocalMetroColors.current
    val bg = if (isDestructive) c.stop else c.ctaBg
    val fg = if (isDestructive) Color.White else c.ctaText
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                horizontal = if (compact) 16.dp else 22.dp,
                vertical = if (compact) 6.dp else 10.dp
            )
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = if (compact) 11.5.sp else 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            maxLines = 1
        )
    }
}
