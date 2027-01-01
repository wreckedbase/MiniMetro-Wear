package com.metromini.wear.engine

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.core.content.ContextCompat
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.metromini.wear.data.SettingsRepository
import com.metromini.wear.model.BeatAccent
import com.metromini.wear.model.ColorPaletteId
import com.metromini.wear.model.MainBeatStyle
import com.metromini.wear.model.MetronomeConfig
import com.metromini.wear.model.MetronomePlaybackState
import com.metromini.wear.model.MetronomePreset
import com.metromini.wear.model.OutputMode
import com.metromini.wear.model.SoundPack
import com.metromini.wear.model.SubdivisionType
import com.metromini.wear.model.ThemeAppearance
import com.metromini.wear.model.TimeSignature
import com.metromini.wear.tile.BpmComplicationService
import com.metromini.wear.tile.MetroMiniTileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

class MetronomeController(private val appContext: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val repository = SettingsRepository(appContext)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val hapticEngine = HapticEngine(appContext)
    private val audioEngine = AudioClickEngine()
    private val offsetScheduler = Executors.newSingleThreadScheduledExecutor()

    private val configAtomic = AtomicReference(MetronomeConfig())
    private val _config = MutableStateFlow(MetronomeConfig())
    val config: StateFlow<MetronomeConfig> = _config.asStateFlow()

    private val _playback = MutableStateFlow(MetronomePlaybackState())
    val playback: StateFlow<MetronomePlaybackState> = _playback.asStateFlow()

    private val _presets = MutableStateFlow(MetronomePreset.DEFAULTS)
    val presets: StateFlow<List<MetronomePreset>> = _presets.asStateFlow()

    private val clock = MetronomeClock(
        configRef = configAtomic,
        onTick = { event -> dispatchTick(event) },
        onAutoStopped = { stop() }
    )

    init {
        scope.launch {
            val savedConfig = repository.readConfigOnce()
            val savedPresets = repository.readPresetsOnce()
            configAtomic.set(savedConfig)
            _config.value = savedConfig
            _presets.value = savedPresets
            _playback.update { it.copy(effectiveBpm = savedConfig.bpm) }
        }
    }

    fun start() {
        if (_playback.value.isPlaying) return
        val cfg = configAtomic.get()
        if (cfg.outputMode.audioEnabled) {
            audioEngine.prepare()
        }
        _playback.update {
            it.copy(
                isPlaying = true,
                currentBeatIndex = 0,
                currentBar = 1,
                inCountIn = cfg.countInBars > 0,
                isMutedGapBar = false,
                effectiveBpm = cfg.bpm,
                stageLocked = false
            )
        }
        startForegroundService()
        clock.start()
    }

    fun stop(allowStandby: Boolean = true) {
        clock.stop()
        hapticEngine.cancel()
        audioEngine.release()
        _playback.update {
            it.copy(
                isPlaying = false,
                currentBeatIndex = -1,
                inCountIn = false,
                isMutedGapBar = false,
                effectiveBpm = configAtomic.get().bpm,
                stageLocked = false
            )
        }
        if (allowStandby && configAtomic.get().stayActiveWhenPaused) {
            enterStandbyService()
        } else {
            stopForegroundService()
        }
    }

    fun ensureStandbyIfEnabled() {
        if (!_playback.value.isPlaying && configAtomic.get().stayActiveWhenPaused) {
            enterStandbyService()
        }
    }

    fun stopStandbyService() {
        if (!_playback.value.isPlaying) {
            stopForegroundService()
        }
    }

    fun togglePlay() {
        if (_playback.value.isPlaying) stop() else start()
    }

    fun setStageLocked(locked: Boolean) {
        _playback.update { it.copy(stageLocked = locked) }
    }

    fun setBpm(newBpm: Int, withDetent: Boolean = false) {
        val clamped = newBpm.coerceIn(20, 300)
        if (clamped == _config.value.bpm) return
        if (withDetent && !_playback.value.isPlaying) {
            hapticEngine.playDetent()
        }
        updateConfig { it.copy(bpm = clamped) }
        // Reflect BPM change immediately in UI even while actively playing
        _playback.update { it.copy(effectiveBpm = clamped) }
    }

    fun adjustBpm(delta: Int, withDetent: Boolean = false) {
        setBpm(_config.value.bpm + delta, withDetent)
    }

    fun setOutputMode(mode: OutputMode) {
        updateConfig { it.copy(outputMode = mode) }
        if (_playback.value.isPlaying && mode.audioEnabled) {
            audioEngine.prepare()
        }
    }

    fun setVibrateStrength(strength: Int, previewPulse: Boolean = false) {
        val clamped = strength.coerceIn(10, 100)
        updateConfig { it.copy(vibrateStrength = clamped) }
        if (previewPulse && !_playback.value.isPlaying) {
            val plan = HapticPulsePlanner.plan(
                config = configAtomic.get().copy(outputMode = OutputMode.SILENT),
                accent = BeatAccent.NORMAL,
                isSubdivision = false,
                stepIntervalMs = 500.0
            )
            hapticEngine.trigger(plan)
        }
    }

    fun setLongerMainBeatEnabled(enabled: Boolean) {
        updateConfig { it.copy(longerMainBeatEnabled = enabled) }
    }

    fun setMainBeatStyle(style: MainBeatStyle) {
        updateConfig {
            it.copy(
                mainBeatStyle = style,
                longerMainBeatEnabled = style != MainBeatStyle.OFF
            )
        }
    }

    fun setMainBeatDurationMs(ms: Int) {
        updateConfig { it.copy(mainBeatDurationMs = ms.coerceIn(55, 160)) }
    }

    fun setSoundPack(pack: SoundPack, previewClick: Boolean = true) {
        updateConfig { it.copy(soundPack = pack) }
        if (previewClick) {
            playAudioPreview(pack, configAtomic.get().audioVolume)
        }
    }

    fun setAudioVolume(volume: Float, previewClick: Boolean = true) {
        val clamped = volume.coerceIn(0.1f, 1.0f)
        updateConfig { it.copy(audioVolume = clamped) }
        // Also raise/lower the watch's hardware STREAM_MUSIC speaker volume so 100% is true max volume!
        audioManager?.let { am ->
            runCatching {
                val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val targetVol = (clamped * maxVol).toInt().coerceIn(1, maxVol)
                am.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
            }
        }
        if (previewClick) {
            playAudioPreview(configAtomic.get().soundPack, 1.0f)
        }
    }

    fun playAudioPreview(
        pack: SoundPack = configAtomic.get().soundPack,
        volume: Float = configAtomic.get().audioVolume
    ) {
        scope.launch(Dispatchers.IO) {
            audioEngine.playPreviewPair(pack, volume)
        }
    }

    fun setTimeSignature(signature: TimeSignature) {
        updateConfig {
            it.copy(
                signature = signature,
                beatAccents = signature.defaultAccents()
            )
        }
    }

    fun cycleBeatAccent(beatIndex: Int) {
        updateConfig { cfg ->
            val list = cfg.effectiveAccents.toMutableList()
            if (beatIndex in list.indices) {
                list[beatIndex] = list[beatIndex].nextCycle()
            }
            cfg.copy(beatAccents = list)
        }
    }

    fun setSubdivision(sub: SubdivisionType) {
        updateConfig { it.copy(subdivision = sub) }
    }

    fun setSwingPercent(percent: Int) {
        updateConfig { it.copy(swingPercent = percent.coerceIn(50, 75)) }
    }

    fun setAppearance(appearance: ThemeAppearance) {
        updateConfig { it.copy(appearance = appearance) }
    }

    fun setPalette(palette: ColorPaletteId) {
        updateConfig { it.copy(palette = palette) }
    }

    fun setCountInBars(bars: Int) {
        updateConfig { it.copy(countInBars = bars.coerceIn(0, 2)) }
    }

    fun setEdgeFlashEnabled(enabled: Boolean) {
        updateConfig { it.copy(edgeFlashEnabled = enabled) }
    }

    fun setGapTrainer(enabled: Boolean, playBars: Int = _config.value.gapPlayBars, muteBars: Int = _config.value.gapMuteBars) {
        updateConfig {
            it.copy(
                gapTrainerEnabled = enabled,
                gapPlayBars = playBars.coerceIn(1, 8),
                gapMuteBars = muteBars.coerceIn(1, 4)
            )
        }
    }

    fun setRampTrainer(enabled: Boolean, stepBpm: Int = _config.value.rampStepBpm, everyBars: Int = _config.value.rampEveryBars) {
        updateConfig {
            it.copy(
                rampEnabled = enabled,
                rampStepBpm = stepBpm.coerceIn(1, 10),
                rampEveryBars = everyBars.coerceIn(1, 16)
            )
        }
    }

    fun setAudioHapticOffsetMs(offsetMs: Int) {
        updateConfig { it.copy(audioHapticOffsetMs = offsetMs.coerceIn(-80, 80)) }
    }

    fun setAutoStopMinutes(minutes: Int) {
        updateConfig { it.copy(autoStopMinutes = minutes) }
    }

    fun setKeepScreenOn(keep: Boolean) {
        updateConfig { it.copy(keepScreenOn = keep) }
    }

    fun setStayActiveWhenPaused(stay: Boolean) {
        updateConfig { it.copy(stayActiveWhenPaused = stay) }
        if (stay && !_playback.value.isPlaying) {
            enterStandbyService()
        } else if (!stay && !_playback.value.isPlaying) {
            stopForegroundService()
        }
    }

    /** Fires a Beat 1 (Main) + Beat 2 (Normal) preview so users feel the difference immediately. */
    fun playTestPulsePair() {
        val cfg = configAtomic.get().copy(outputMode = OutputMode.SILENT)
        val stepMs = 60_000.0 / cfg.bpm.coerceIn(20, 300)
        val mainPlan = HapticPulsePlanner.plan(cfg, BeatAccent.ACCENT, false, stepMs)
        val regPlan = HapticPulsePlanner.plan(cfg, BeatAccent.NORMAL, false, stepMs)
        scope.launch {
            hapticEngine.trigger(mainPlan)
            delay(460L)
            hapticEngine.trigger(regPlan)
        }
    }

    fun applyPreset(preset: MetronomePreset, autoStart: Boolean = false) {
        updateConfig { cfg ->
            cfg.copy(
                bpm = preset.bpm.coerceIn(20, 300),
                signature = preset.signature,
                beatAccents = preset.signature.defaultAccents(),
                subdivision = preset.subdivision,
                outputMode = preset.outputMode,
                vibrateStrength = preset.vibrateStrength,
                longerMainBeatEnabled = preset.longerMainBeat
            )
        }
        if (autoStart) start()
    }

    fun saveCurrentAsPreset(customName: String? = null) {
        val cfg = configAtomic.get()
        val label = customName?.trim()?.takeIf { it.isNotBlank() }
            ?: "Preset ${_presets.value.size + 1} (${cfg.bpm} BPM)"
        val newPreset = MetronomePreset(
            id = UUID.randomUUID().toString(),
            name = label,
            bpm = cfg.bpm,
            signature = cfg.signature,
            subdivision = cfg.subdivision,
            outputMode = cfg.outputMode,
            vibrateStrength = cfg.vibrateStrength,
            longerMainBeat = cfg.longerMainBeatEnabled
        )
        val updated = listOf(newPreset) + _presets.value
        _presets.value = updated
        scope.launch {
            repository.savePresets(updated)
            requestWearSurfaceUpdates()
        }
    }

    fun renamePreset(id: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        val updated = _presets.value.map { if (it.id == id) it.copy(name = trimmed) else it }
        _presets.value = updated
        scope.launch {
            repository.savePresets(updated)
            requestWearSurfaceUpdates()
        }
    }

    fun updatePresetWithCurrent(id: String, newName: String? = null) {
        val cfg = configAtomic.get()
        val updated = _presets.value.map { p ->
            if (p.id == id) {
                p.copy(
                    name = newName?.trim()?.takeIf { it.isNotBlank() } ?: p.name,
                    bpm = cfg.bpm,
                    signature = cfg.signature,
                    subdivision = cfg.subdivision,
                    outputMode = cfg.outputMode,
                    vibrateStrength = cfg.vibrateStrength,
                    longerMainBeat = cfg.longerMainBeatEnabled
                )
            } else p
        }
        _presets.value = updated
        scope.launch {
            repository.savePresets(updated)
            requestWearSurfaceUpdates()
        }
    }

    /** Moves a preset to the top of the list (which also pins it onto the Wear OS Tile). */
    fun pinPresetToTop(id: String) {
        val target = _presets.value.firstOrNull { it.id == id } ?: return
        val updated = listOf(target) + _presets.value.filterNot { it.id == id }
        _presets.value = updated
        scope.launch {
            repository.savePresets(updated)
            requestWearSurfaceUpdates()
        }
    }

    /** Merges any missing curated starter presets without overwriting user's existing presets. */
    fun mergeStarterPresets() {
        val existingNames = _presets.value.map { it.name.lowercase() }.toSet()
        val missing = MetronomePreset.DEFAULTS.filterNot { it.name.lowercase() in existingNames }
        if (missing.isEmpty()) return
        val updated = _presets.value + missing
        _presets.value = updated
        scope.launch {
            repository.savePresets(updated)
            requestWearSurfaceUpdates()
        }
    }

    fun deletePreset(id: String) {
        val updated = _presets.value.filterNot { it.id == id }
        _presets.value = updated
        scope.launch {
            repository.savePresets(updated)
            requestWearSurfaceUpdates()
        }
    }

    private fun dispatchTick(event: TickEvent) {
        val cfg = configAtomic.get()
        val pulsePlan = HapticPulsePlanner.plan(cfg, event.accent, event.isSubdivision, event.stepIntervalMs)
        val offset = cfg.audioHapticOffsetMs

        var firedHapticMs = 0
        val fireHaptic = {
            if (cfg.outputMode.hapticEnabled && event.accent != BeatAccent.MUTE) {
                firedHapticMs = hapticEngine.trigger(pulsePlan)
            }
        }
        val fireAudio = {
            if (cfg.outputMode.audioEnabled && event.accent != BeatAccent.MUTE) {
                // Hardware STREAM_MUSIC controls speaker volume; keep PCM track at full headroom for max clarity
                audioEngine.playClick(cfg.soundPack, event.accent, event.isSubdivision, 1.0f)
            }
        }

        if (offset == 0 || !cfg.outputMode.audioEnabled || !cfg.outputMode.hapticEnabled) {
            fireHaptic()
            fireAudio()
        } else if (offset > 0) {
            // Delay audio slightly to match LRA spin-up
            fireHaptic()
            offsetScheduler.schedule(fireAudio, offset.toLong(), TimeUnit.MILLISECONDS)
        } else {
            // Delay haptic slightly
            fireAudio()
            offsetScheduler.schedule(fireHaptic, abs(offset).toLong(), TimeUnit.MILLISECONDS)
        }

        _playback.update {
            it.copy(
                currentBeatIndex = event.beatIndex,
                currentSubIndex = event.subIndex,
                currentBar = event.barNumber,
                inCountIn = event.inCountIn,
                isMutedGapBar = event.isMutedGapBar,
                effectiveBpm = event.effectiveBpm,
                lastPulseDurationMs = if (firedHapticMs > 0) firedHapticMs else it.lastPulseDurationMs,
                lastPulseAccent = event.accent,
                tickCounter = event.tickNumber
            )
        }
    }

    private fun updateConfig(transform: (MetronomeConfig) -> MetronomeConfig) {
        val updated = transform(configAtomic.get())
        configAtomic.set(updated)
        _config.value = updated
        if (!_playback.value.isPlaying) {
            _playback.update { it.copy(effectiveBpm = updated.bpm) }
        }
        scope.launch {
            repository.saveConfig(updated)
            requestWearSurfaceUpdates()
        }
    }

    private fun startForegroundService() {
        runCatching {
            val intent = Intent(appContext, MetronomeService::class.java).apply {
                action = MetronomeService.ACTION_START
            }
            ContextCompat.startForegroundService(appContext, intent)
        }
    }

    private fun enterStandbyService() {
        runCatching {
            val intent = Intent(appContext, MetronomeService::class.java).apply {
                action = MetronomeService.ACTION_STANDBY
            }
            ContextCompat.startForegroundService(appContext, intent)
        }
    }

    private fun stopForegroundService() {
        runCatching {
            val intent = Intent(appContext, MetronomeService::class.java).apply {
                action = MetronomeService.ACTION_STOP
            }
            appContext.startService(intent)
        }
    }

    private fun requestWearSurfaceUpdates() {
        runCatching {
            TileService.getUpdater(appContext).requestUpdate(MetroMiniTileService::class.java)
        }
        runCatching {
            ComplicationDataSourceUpdateRequester.create(
                appContext,
                ComponentName(appContext, BpmComplicationService::class.java)
            ).requestUpdateAll()
        }
    }
}
