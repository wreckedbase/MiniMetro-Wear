package com.metromini.wear.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Text
import com.metromini.wear.model.BeatAccent
import com.metromini.wear.model.MetronomeConfig
import com.metromini.wear.model.SubdivisionType
import com.metromini.wear.model.TimeSignature
import com.metromini.wear.ui.components.LiveClockHeader
import com.metromini.wear.ui.components.PrimaryActionPill
import com.metromini.wear.ui.components.SelectablePill
import com.metromini.wear.ui.components.WatchCard
import com.metromini.wear.ui.theme.LocalMetroColors
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Screen 3 — Time Signature & Tap-to-Cycle Per-Beat Accent Editor
// ---------------------------------------------------------------------------
@Composable
fun TimeSignatureScreen(
    config: MetronomeConfig,
    onSelectSignature: (TimeSignature) -> Unit,
    onCycleBeatAccent: (Int) -> Unit,
    onDone: () -> Unit
) {
    val c = LocalMetroColors.current
    val scroll = rememberScrollState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(scroll)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp)
    ) {
        LiveClockHeader(subtitle = "TIME SIGNATURE")

        // Preset Time Signatures (3 rows of 3)
        TimeSignature.PRESETS.chunked(3).forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowItems.forEach { sig ->
                    val label = if (sig.isFlatUnaccented) "1/4 Flat" else sig.display
                    SelectablePill(
                        label = label,
                        selected = config.signature == sig,
                        onClick = { onSelectSignature(sig) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Interactive Per-Beat Accent Editor
        WatchCard {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "TAP BEATS TO CYCLE (${config.signature.display})",
                    color = c.textSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                val accents = config.effectiveAccents
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    accents.forEachIndexed { idx, acc ->
                        val barHeight = when (acc) {
                            BeatAccent.ACCENT -> 38.dp
                            BeatAccent.NORMAL -> 26.dp
                            BeatAccent.SOFT -> 16.dp
                            BeatAccent.MUTE -> 10.dp
                        }
                        val fill = when (acc) {
                            BeatAccent.ACCENT -> c.accent
                            BeatAccent.NORMAL -> c.beatRegular
                            BeatAccent.SOFT -> c.surfaceAlt
                            BeatAccent.MUTE -> Color.Transparent
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onCycleBeatAccent(idx) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(barHeight)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(fill)
                                    .border(
                                        1.dp,
                                        if (acc == BeatAccent.ACCENT) Color.Transparent else c.border,
                                        RoundedCornerShape(6.dp)
                                    )
                            )
                            Text(
                                text = "${idx + 1}",
                                color = if (acc == BeatAccent.ACCENT) c.accent else c.textSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Text(
                    text = "Long · Med · Light · Mute",
                    color = c.textMuted,
                    fontSize = 9.sp
                )
            }
        }

        // Custom Numerator Stepper (1..16)
        WatchCard {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Custom Beats", color = c.textSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SelectablePill("−", false, onClick = {
                        val n = (config.signature.numerator - 1).coerceAtLeast(1)
                        onSelectSignature(config.signature.copy(numerator = n))
                    })
                    Text("${config.signature.numerator}", color = c.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    SelectablePill("+", false, onClick = {
                        val n = (config.signature.numerator + 1).coerceAtMost(16)
                        onSelectSignature(config.signature.copy(numerator = n))
                    })
                }
            }
        }

        PrimaryActionPill(label = "APPLY · ${config.signature.display}", onClick = onDone)
    }
}

// ---------------------------------------------------------------------------
// Screen 4 — Subdivisions & Swing Ratio Picker
// ---------------------------------------------------------------------------
@Composable
fun SubdivisionsScreen(
    config: MetronomeConfig,
    onSelectSubdivision: (SubdivisionType) -> Unit,
    onSelectSwing: (Int) -> Unit,
    onDone: () -> Unit
) {
    val c = LocalMetroColors.current
    val scroll = rememberScrollState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(scroll)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp)
    ) {
        LiveClockHeader(subtitle = "SUBDIVISIONS & SWING")

        SubdivisionType.entries.chunked(2).forEach { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                pair.forEach { sub ->
                    val selected = config.subdivision == sub
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) c.accentSoft else c.surface)
                            .border(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) c.accent else c.border,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectSubdivision(sub) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = if (sub == SubdivisionType.OFFBEAT) "– ♪" else sub.symbol,
                            color = if (selected) c.accent else c.text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sub.label,
                            color = if (selected) c.accent else c.textSecondary,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Adjustable Swing Ratio %
        WatchCard {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "SWING RATIO (8TH / OFFBEAT)",
                    color = c.textSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(50, 58, 66, 75).forEach { pct ->
                        SelectablePill(
                            label = "$pct%",
                            selected = config.swingPercent == pct,
                            onClick = { onSelectSwing(pct) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Text(
            text = "Subdivisions tap lightly (18ms · 55%)",
            color = c.textMuted,
            fontSize = 9.sp,
            textAlign = TextAlign.Center
        )

        PrimaryActionPill(label = "DONE", onClick = onDone)
    }
}

// ---------------------------------------------------------------------------
// Screen 5 — Full-Face Tap Tempo Screen
// ---------------------------------------------------------------------------
@Composable
fun TapTempoScreen(
    initialBpm: Int,
    onTapPulse: () -> Unit,
    onApplyBpm: (Int) -> Unit
) {
    val c = LocalMetroColors.current
    val tapTimes = remember { mutableStateListOf<Long>() }
    var detectedBpm by remember { mutableIntStateOf(initialBpm) }

    val progress = (tapTimes.size.coerceAtMost(6) / 6f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        // Outer stability lock ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(
                color = c.surfaceAlt,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = 3.5.dp.toPx())
            )
            if (progress > 0f) {
                drawArc(
                    color = c.accent,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            LiveClockHeader(subtitle = "TAP TEMPO")

            // Huge forgiving circular tap target
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(c.accentSoft)
                    .border(1.5.dp, c.accent, CircleShape)
                    .clickable {
                        val now = SystemClock.elapsedRealtime()
                        if (tapTimes.isNotEmpty() && now - tapTimes.last() > 2500L) {
                            tapTimes.clear()
                        }
                        tapTimes.add(now)
                        if (tapTimes.size > 8) tapTimes.removeAt(0)
                        if (tapTimes.size >= 2) {
                            val avgMs = (tapTimes.last() - tapTimes.first()).toDouble() / (tapTimes.size - 1)
                            if (avgMs > 0) {
                                detectedBpm = (60_000.0 / avgMs).roundToInt().coerceIn(20, 300)
                            }
                        }
                        onTapPulse()
                    }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "TAP HERE",
                        color = if (c.accent == c.text) c.text else c.accent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = detectedBpm.toString(),
                        color = c.text,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (tapTimes.size < 2) "KEEP TAPPING" else "${tapTimes.size} TAPS",
                        color = c.textSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectablePill(
                    label = "RESET",
                    selected = false,
                    onClick = {
                        tapTimes.clear()
                        detectedBpm = initialBpm
                    }
                )
                PrimaryActionPill(
                    label = "USE $detectedBpm",
                    onClick = { onApplyBpm(detectedBpm) }
                )
            }
        }
    }
}
