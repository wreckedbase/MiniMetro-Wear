package com.metromini.wear.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Text
import com.metromini.wear.ui.components.LiveClockHeader
import com.metromini.wear.ui.components.PrimaryActionPill
import com.metromini.wear.ui.components.SelectablePill
import com.metromini.wear.ui.components.rotaryStepInput
import com.metromini.wear.ui.theme.LocalMetroColors

/**
 * Screen 1C — Non-Bezel Quick-Jump Touch BPM Picker.
 * Provides -10/-5/+5/+10 stepping, Half/Double-Time (÷2 / ×2), vertical drag wheel,
 * rotary bezel support, and common tempo bookmarks (60–160).
 */
@Composable
fun TouchBpmPickerScreen(
    currentBpm: Int,
    onSetBpm: (Int) -> Unit,
    onDone: () -> Unit
) {
    val c = LocalMetroColors.current
    val compact = LocalConfiguration.current.screenHeightDp <= 200
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .rotaryStepInput { delta -> onSetBpm(currentBpm + delta) }
            .padding(
                horizontal = if (compact) 10.dp else 16.dp,
                vertical = if (compact) 8.dp else 14.dp
            )
    ) {
        LiveClockHeader(subtitle = "SET TEMPO (TOUCH)")

        // Coarse step pills: -10, -5, +5, +10
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(-10 to "−10", -5 to "−5", 5 to "+5", 10 to "+10").forEach { (delta, text) ->
                SelectablePill(
                    label = text,
                    selected = false,
                    onClick = { onSetBpm(currentBpm + delta) }
                )
            }
        }

        // Half-Time (÷2) | Vertical Touch Wheel | Double-Time (×2)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SmallRoundAction("÷2") { onSetBpm((currentBpm / 2).coerceAtLeast(20)) }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surface)
                    .border(1.dp, c.border, RoundedCornerShape(16.dp))
                    .pointerInput(currentBpm) {
                        detectVerticalDragGestures(
                            onDragEnd = { dragAccum = 0f },
                            onVerticalDrag = { _, dy ->
                                dragAccum -= dy
                                val stepPx = 11f
                                while (dragAccum >= stepPx) {
                                    onSetBpm(currentBpm + 1)
                                    dragAccum -= stepPx
                                }
                                while (dragAccum <= -stepPx) {
                                    onSetBpm(currentBpm - 1)
                                    dragAccum += stepPx
                                }
                            }
                        )
                    }
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = (currentBpm - 1).coerceAtLeast(20).toString(),
                    color = c.textMuted,
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 1.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.accentSoft)
                        .padding(vertical = if (compact) 1.dp else 2.dp)
                ) {
                    Text(
                        text = currentBpm.toString(),
                        color = if (c.accent == c.text) c.text else c.accent,
                        fontSize = if (compact) 21.sp else 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = (currentBpm + 1).coerceAtMost(300).toString(),
                    color = c.textMuted,
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            SmallRoundAction("×2") { onSetBpm((currentBpm * 2).coerceAtMost(300)) }
        }

        // Common tempo bookmarks
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(60, 90, 120, 140, 160).forEach { presetBpm ->
                SelectablePill(
                    label = presetBpm.toString(),
                    selected = currentBpm == presetBpm,
                    onClick = { onSetBpm(presetBpm) }
                )
            }
        }

        PrimaryActionPill(
            label = "DONE · $currentBpm",
            compact = compact,
            onClick = onDone
        )
    }
}

@Composable
private fun SmallRoundAction(label: String, onClick: () -> Unit) {
    val c = LocalMetroColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(c.surface)
            .border(1.dp, c.border, CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = c.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
