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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Text
import com.metromini.wear.model.ColorPaletteId
import com.metromini.wear.model.MetronomeConfig
import com.metromini.wear.model.MetronomePreset
import com.metromini.wear.model.ThemeAppearance
import com.metromini.wear.ui.components.CompactToggle
import com.metromini.wear.ui.components.LiveClockHeader
import com.metromini.wear.ui.components.PrimaryActionPill
import com.metromini.wear.ui.components.SelectablePill
import com.metromini.wear.ui.components.WatchCard
import com.metromini.wear.ui.theme.LocalMetroColors
import com.metromini.wear.ui.theme.paletteSwatchColor

// ---------------------------------------------------------------------------
// Screen 6 — Presets & Wrist Setlist (with On-Watch Add / Edit / Rename / Pin)
// ---------------------------------------------------------------------------
@Composable
fun PresetsScreen(
    config: MetronomeConfig,
    presets: List<MetronomePreset>,
    onApplyPreset: (MetronomePreset) -> Unit,
    onSaveNewPreset: (String) -> Unit,
    onRenamePreset: (String, String) -> Unit,
    onUpdatePresetWithCurrent: (String, String) -> Unit,
    onPinPresetToTop: (String) -> Unit,
    onMergeStarterPresets: () -> Unit,
    onDeletePreset: (String) -> Unit
) {
    val c = LocalMetroColors.current
    val scroll = rememberScrollState()

    // Inline editor state: null = list view, "" = creating new preset, preset.id = editing existing
    var editingPresetId by remember { mutableStateOf<String?>(null) }
    var draftName by remember { mutableStateOf("") }

    if (editingPresetId != null) {
        val existing = presets.firstOrNull { it.id == editingPresetId }
        val isNew = existing == null
        val editorScroll = rememberScrollState()

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(c.bg)
                .verticalScroll(editorScroll)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp)
        ) {
            LiveClockHeader(subtitle = if (isNew) "NEW PRESET" else "EDIT PRESET")

            // Voice / Keyboard Name Input Field
            WatchCard(accentBorder = true) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "NAME (TAP TO TYPE OR SPEAK)",
                        color = c.textSecondary,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    BasicTextField(
                        value = draftName,
                        onValueChange = { if (it.length <= 28) draftName = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = c.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        cursorBrush = SolidColor(c.accent),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.surfaceAlt)
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                if (draftName.isEmpty()) {
                                    Text(
                                        text = "Song or drill name…",
                                        color = c.textMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                inner()
                            }
                        }
                    )
                    Text(
                        text = if (existing == null) {
                            "Saves: ${config.bpm} BPM · ${config.signature.display} · ${config.subdivision.badge} · ${config.outputMode.label}"
                        } else {
                            "Stored: ${existing.bpm} BPM · ${existing.signature.display} · ${existing.outputMode.label}"
                        },
                        color = c.textSecondary,
                        fontSize = 9.sp
                    )
                }
            }

            // 1-Tap Quick-Name Suggestions (zero typing needed!)
            val quickNames = listOf("Warmup", "Gig Song", "Groove", "Ballad", "Solo Drill", "Cadence")
            quickNames.chunked(3).forEach { rowNames ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowNames.forEach { suggestion ->
                        SelectablePill(
                            label = suggestion,
                            selected = draftName.equals(suggestion, ignoreCase = true),
                            onClick = { draftName = suggestion },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Primary Save CTA
            PrimaryActionPill(
                label = if (existing == null) "SAVE PRESET" else "SAVE NAME",
                onClick = {
                    val finalName = draftName.trim().ifBlank { "${config.bpm} BPM (${config.signature.display})" }
                    if (existing == null) {
                        onSaveNewPreset(finalName)
                    } else {
                        onRenamePreset(existing.id, finalName)
                    }
                    editingPresetId = null
                }
            )

            if (existing != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SelectablePill(
                        label = "Pin to Tile",
                        selected = presets.firstOrNull()?.id == existing.id,
                        onClick = {
                            onPinPresetToTop(existing.id)
                            editingPresetId = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SelectablePill(
                        label = "Use ${config.bpm} BPM",
                        selected = false,
                        onClick = {
                            onUpdatePresetWithCurrent(existing.id, draftName)
                            editingPresetId = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                PrimaryActionPill(
                    label = "DELETE PRESET",
                    isDestructive = true,
                    compact = true,
                    onClick = {
                        onDeletePreset(existing.id)
                        editingPresetId = null
                    }
                )
            }

            SelectablePill(
                label = "Cancel",
                selected = false,
                onClick = { editingPresetId = null }
            )
        }
        return
    }

    val existingNames = presets.map { it.name.lowercase() }.toSet()
    val hasMissingStarters = MetronomePreset.DEFAULTS.any { it.name.lowercase() !in existingNames }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(scroll)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp)
    ) {
        LiveClockHeader(subtitle = "SETLIST PRESETS")

        PrimaryActionPill(
            label = "+ SAVE CURRENT (${config.bpm})",
            onClick = {
                draftName = ""
                editingPresetId = ""
            }
        )

        presets.forEachIndexed { idx, preset ->
            WatchCard(
                accentBorder = idx < 2, // Top 2 presets appear on the Wear OS Quick-Launch Tile
                onClick = { onApplyPreset(preset) }
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.name,
                            color = c.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${preset.bpm} BPM · ${preset.signature.display} · ${preset.subdivision.badge} · ${preset.outputMode.label}",
                            color = c.textSecondary,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(1.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(c.surfaceAlt)
                            .border(1.dp, c.border, CircleShape)
                            .clickable {
                                draftName = preset.name
                                editingPresetId = preset.id
                            }
                    ) {
                        Text("✎", color = c.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (hasMissingStarters) {
            SelectablePill(
                label = "+ Add Starter Presets",
                selected = true,
                softStyle = true,
                onClick = onMergeStarterPresets
            )
        }

        Text(
            text = "Top 2 presets appear on Tile · Tap ✎ to edit",
            color = c.textMuted,
            fontSize = 8.5.sp
        )
    }
}

// ---------------------------------------------------------------------------
// Screen 7 — Practice Tools & 5-Theme Appearance Settings
// ---------------------------------------------------------------------------
@Composable
fun PracticeSettingsScreen(
    config: MetronomeConfig,
    onSetAppearance: (ThemeAppearance) -> Unit,
    onSetPalette: (ColorPaletteId) -> Unit,
    onSetGapTrainer: (Boolean, Int, Int) -> Unit,
    onSetRampTrainer: (Boolean, Int, Int) -> Unit,
    onSetCountIn: (Int) -> Unit,
    onSetEdgeFlash: (Boolean) -> Unit,
    onSetOffsetMs: (Int) -> Unit,
    onSetStayActiveWhenPaused: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetAutoStop: (Int) -> Unit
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
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp)
    ) {
        LiveClockHeader(subtitle = "PRACTICE & SETTINGS")

        // Appearance: Dark / Light / System + 5 Approved Clean Palettes
        WatchCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ThemeAppearance.entries.forEach { mode ->
                        SelectablePill(
                            label = mode.label,
                            selected = config.appearance == mode,
                            onClick = { onSetAppearance(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "PALETTE · ${config.palette.label}",
                        color = c.textSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ColorPaletteId.entries.forEach { pal ->
                            val selected = config.palette == pal
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 22.dp else 19.dp)
                                    .clip(CircleShape)
                                    .background(paletteSwatchColor(pal, c.isDark))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) c.text else c.border,
                                        shape = CircleShape
                                    )
                                    .clickable { onSetPalette(pal) }
                            )
                        }
                    }
                }
            }
        }

        // Mute-Bar Gap Trainer (Play N / Mute M)
        WatchCard(accentBorder = config.gapTrainerEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mute-Bar Gap Trainer", color = c.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Play ${config.gapPlayBars} · Mute ${config.gapMuteBars} bars",
                            color = if (config.gapTrainerEnabled) c.accent else c.textSecondary,
                            fontSize = 9.5.sp
                        )
                    }
                    CompactToggle(
                        checked = config.gapTrainerEnabled,
                        onToggle = { onSetGapTrainer(!config.gapTrainerEnabled, config.gapPlayBars, config.gapMuteBars) }
                    )
                }
                if (config.gapTrainerEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(3 to 1, 2 to 2, 1 to 1, 4 to 2).forEach { (p, m) ->
                            SelectablePill(
                                label = "${p}p/${m}m",
                                selected = config.gapPlayBars == p && config.gapMuteBars == m,
                                onClick = { onSetGapTrainer(true, p, m) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Auto-Tempo Ramp Trainer
        WatchCard(accentBorder = config.rampEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tempo Ramp Trainer", color = c.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "+${config.rampStepBpm} BPM / ${config.rampEveryBars} bars",
                            color = if (config.rampEnabled) c.accent else c.textSecondary,
                            fontSize = 9.5.sp
                        )
                    }
                    CompactToggle(
                        checked = config.rampEnabled,
                        onToggle = { onSetRampTrainer(!config.rampEnabled, config.rampStepBpm, config.rampEveryBars) }
                    )
                }
                if (config.rampEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(1 to 4, 2 to 4, 5 to 8).forEach { (step, bars) ->
                            SelectablePill(
                                label = "+$step/${bars}b",
                                selected = config.rampStepBpm == step && config.rampEveryBars == bars,
                                onClick = { onSetRampTrainer(true, step, bars) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Count-In & Edge Flash
        WatchCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Count-In", color = c.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0 to "Off", 1 to "1B", 2 to "2B").forEach { (bars, lbl) ->
                            SelectablePill(lbl, config.countInBars == bars, onClick = { onSetCountIn(bars) })
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Beat 1 Edge Flash", color = c.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    CompactToggle(checked = config.edgeFlashEnabled, onToggle = { onSetEdgeFlash(!config.edgeFlashEnabled) })
                }
            }
        }

        // Haptic-Audio Sync Offset
        WatchCard {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("Sync Offset", color = c.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("${if (config.audioHapticOffsetMs >= 0) "+" else ""}${config.audioHapticOffsetMs} ms", color = c.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SelectablePill("−4", false, onClick = { onSetOffsetMs(config.audioHapticOffsetMs - 4) })
                    SelectablePill("0", config.audioHapticOffsetMs == 0, onClick = { onSetOffsetMs(0) })
                    SelectablePill("+4", false, onClick = { onSetOffsetMs(config.audioHapticOffsetMs + 4) })
                }
            }
        }

        // Stay Active When Paused, Keep Screen On & Screen-Off Auto-Stop
        WatchCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Stay Active (Paused)", color = c.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("Don't return to watch face", color = c.textSecondary, fontSize = 9.sp)
                    }
                    CompactToggle(
                        checked = config.stayActiveWhenPaused,
                        onToggle = { onSetStayActiveWhenPaused(!config.stayActiveWhenPaused) }
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Keep Screen On", color = c.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    CompactToggle(checked = config.keepScreenOn, onToggle = { onSetKeepScreenOn(!config.keepScreenOn) })
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Auto-Stop", color = c.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        listOf(15 to "15m", 30 to "30m", 60 to "60m", 0 to "Off").forEach { (m, lbl) ->
                            SelectablePill(lbl, config.autoStopMinutes == m, onClick = { onSetAutoStop(m) })
                        }
                    }
                }
            }
        }
    }
}
