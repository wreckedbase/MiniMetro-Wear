package com.metromini.wear

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.InputDevice
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.compose.foundation.BasicSwipeToDismissBox
import androidx.wear.compose.foundation.rememberSwipeToDismissBoxState
import androidx.wear.compose.material.Text
import com.metromini.wear.engine.MetronomeController
import com.metromini.wear.model.MetronomeConfig
import com.metromini.wear.model.MetronomePlaybackState
import com.metromini.wear.ui.screens.HapticsOutputScreen
import com.metromini.wear.ui.screens.MainDialScreen
import com.metromini.wear.ui.screens.PracticeSettingsScreen
import com.metromini.wear.ui.screens.PresetsScreen
import com.metromini.wear.ui.screens.SubdivisionsScreen
import com.metromini.wear.ui.screens.TapTempoScreen
import com.metromini.wear.ui.screens.TimeSignatureScreen
import com.metromini.wear.ui.screens.TouchBpmPickerScreen
import com.metromini.wear.ui.theme.MetroMiniTheme

enum class MetroScreen {
    MAIN,
    BPM_PICKER,
    HAPTICS,
    TIME_SIG,
    SUBDIVISIONS,
    TAP_TEMPO,
    PRESETS,
    SETTINGS
}

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_AUTO_START = "extra_auto_start"
        const val EXTRA_PRESET_ID = "extra_preset_id"
    }

    private var isAmbient by mutableStateOf(false)
    private var activeScreen by mutableStateOf(MetroScreen.MAIN)
    private var rotaryAccumulator = 0f

    /**
     * Hardware-level Galaxy Watch Classic rotating bezel / digital crown handler.
     * Intercepts SOURCE_ROTARY_ENCODER directly at Activity level so Compose focus changes
     * (tapping START/STOP, returning from sub-screens, Wear OS 6 updates) NEVER break bezel BPM control!
     */
    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (ev.action == MotionEvent.ACTION_SCROLL &&
            ev.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)
        ) {
            val controller = (application as MetroMiniApp).controller
            val playback = controller.playback.value
            val screen = activeScreen

            if (screen == MetroScreen.MAIN || screen == MetroScreen.BPM_PICKER) {
                if (playback.stageLocked) return true
                // Clockwise bezel click emits AXIS_SCROLL = -1.0 on Wear OS -> negate for +1 BPM
                val delta = -ev.getAxisValue(MotionEvent.AXIS_SCROLL)
                rotaryAccumulator += delta
                val threshold = 0.5f
                var stepped = 0
                while (rotaryAccumulator >= threshold) {
                    stepped += 1
                    rotaryAccumulator -= 1f
                }
                while (rotaryAccumulator <= -threshold) {
                    stepped -= 1
                    rotaryAccumulator += 1f
                }
                if (stepped != 0) {
                    controller.adjustBpm(stepped, withDetent = true)
                }
                return true
            }
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    /**
     * Wear OS Ambient Mode observer: keeps MetroMini alive in ultra-low-power OLED
     * ambient mode when the watch sleeps instead of timing out back to the watch face.
     */
    private val ambientObserver = AmbientLifecycleObserver(
        this,
        object : AmbientLifecycleObserver.AmbientLifecycleCallback {
            override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
                isAmbient = true
            }

            override fun onExitAmbient() {
                isAmbient = false
            }

            override fun onUpdateAmbient() {
                // Static minimal OLED clock/BPM display needs no frequent redraws
            }
        }
    )

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Ongoing notification works when granted; haptics work either way */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(ambientObserver)

        val controller = (application as MetroMiniApp).controller
        requestNotificationPermissionIfNeeded()
        handleLaunchIntent(intent, controller)

        setContent {
            MetroMiniRoot(
                controller = controller,
                isAmbient = isAmbient,
                currentScreen = activeScreen,
                onNavigate = { next ->
                    rotaryAccumulator = 0f
                    activeScreen = next
                },
                onKeepScreenOnChanged = { keepOn ->
                    if (keepOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        val controller = (application as MetroMiniApp).controller
        controller.ensureStandbyIfEnabled()
    }

    override fun onDestroy() {
        if (isFinishing) {
            // User explicitly closed the app -> clean up standby notification
            val controller = (application as MetroMiniApp).controller
            controller.stopStandbyService()
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val controller = (application as MetroMiniApp).controller
        handleLaunchIntent(intent, controller)
    }

    private fun handleLaunchIntent(intent: Intent?, controller: MetronomeController) {
        if (intent == null) return
        val presetId = intent.getStringExtra(EXTRA_PRESET_ID)
        if (!presetId.isNullOrBlank()) {
            controller.presets.value.firstOrNull { it.id == presetId }?.let { preset ->
                controller.applyPreset(preset, autoStart = true)
            }
            return
        }
        if (intent.getBooleanExtra(EXTRA_AUTO_START, false)) {
            controller.start()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun AmbientOverlayScreen(
    config: MetronomeConfig,
    playback: MetronomePlaybackState
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Text(
            text = "METROMINI",
            color = Color(0xFF71717A),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
        Text(
            text = "${if (playback.isPlaying) playback.effectiveBpm else config.bpm}",
            color = Color(0xFFE4E4E7),
            fontSize = 46.sp,
            fontWeight = FontWeight.Light
        )
        Text(
            text = if (playback.isPlaying) "BPM · PLAYING" else "BPM · PAUSED",
            color = Color(0xFFA1A1AA),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Text(
            text = "${config.signature.display} · ${config.outputMode.label}",
            color = Color(0xFF71717A),
            fontSize = 10.sp
        )
    }
}

@Composable
private fun MetroMiniRoot(
    controller: MetronomeController,
    isAmbient: Boolean,
    currentScreen: MetroScreen,
    onNavigate: (MetroScreen) -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit
) {
    val config by controller.config.collectAsState()
    val playback by controller.playback.collectAsState()
    val presets by controller.presets.collectAsState()

    val shouldKeepScreenOn = config.keepScreenOn && playback.isPlaying
    DisposableEffect(shouldKeepScreenOn) {
        onKeepScreenOnChanged(shouldKeepScreenOn)
        onDispose { onKeepScreenOnChanged(false) }
    }

    BackHandler(enabled = currentScreen != MetroScreen.MAIN) {
        onNavigate(MetroScreen.MAIN)
    }

    if (isAmbient && (playback.isPlaying || config.stayActiveWhenPaused)) {
        AmbientOverlayScreen(config = config, playback = playback)
        return
    }

    MetroMiniTheme(
        appearance = config.appearance,
        palette = config.palette
    ) {
        if (currentScreen == MetroScreen.MAIN) {
            MainDialScreen(
                config = config,
                playback = playback,
                onAdjustBpm = { delta -> controller.adjustBpm(delta, withDetent = true) },
                onTogglePlay = { controller.togglePlay() },
                onSetStageLocked = { controller.setStageLocked(it) },
                onOpenBpmPicker = { onNavigate(MetroScreen.BPM_PICKER) },
                onOpenHaptics = { onNavigate(MetroScreen.HAPTICS) },
                onOpenTimeSig = { onNavigate(MetroScreen.TIME_SIG) },
                onOpenSubdivisions = { onNavigate(MetroScreen.SUBDIVISIONS) },
                onOpenTapTempo = { onNavigate(MetroScreen.TAP_TEMPO) },
                onOpenPresets = { onNavigate(MetroScreen.PRESETS) },
                onOpenSettings = { onNavigate(MetroScreen.SETTINGS) }
            )
        } else {
            val swipeState = rememberSwipeToDismissBoxState()
            BasicSwipeToDismissBox(
                state = swipeState,
                onDismissed = { onNavigate(MetroScreen.MAIN) }
            ) { isBackground ->
                if (!isBackground) {
                    when (currentScreen) {
                        MetroScreen.BPM_PICKER -> TouchBpmPickerScreen(
                            currentBpm = config.bpm,
                            onSetBpm = { controller.setBpm(it, withDetent = true) },
                            onDone = { onNavigate(MetroScreen.MAIN) }
                        )

                        MetroScreen.HAPTICS -> HapticsOutputScreen(
                            config = config,
                            onSetOutputMode = { controller.setOutputMode(it) },
                            onSetStrength = { s, preview -> controller.setVibrateStrength(s, preview) },
                            onTestPulse = { controller.playTestPulsePair() },
                            onSetLongerMainBeat = { controller.setLongerMainBeatEnabled(it) },
                            onSetMainBeatStyle = { controller.setMainBeatStyle(it) },
                            onSetMainBeatDuration = { controller.setMainBeatDurationMs(it) },
                            onSetAudioVolume = { vol -> controller.setAudioVolume(vol, previewClick = true) },
                            onTestAudio = { controller.playAudioPreview() },
                            onSetSoundPack = { controller.setSoundPack(it, previewClick = true) }
                        )

                        MetroScreen.TIME_SIG -> TimeSignatureScreen(
                            config = config,
                            onSelectSignature = { controller.setTimeSignature(it) },
                            onCycleBeatAccent = { controller.cycleBeatAccent(it) },
                            onDone = { onNavigate(MetroScreen.MAIN) }
                        )

                        MetroScreen.SUBDIVISIONS -> SubdivisionsScreen(
                            config = config,
                            onSelectSubdivision = { controller.setSubdivision(it) },
                            onSelectSwing = { controller.setSwingPercent(it) },
                            onDone = { onNavigate(MetroScreen.MAIN) }
                        )

                        MetroScreen.TAP_TEMPO -> TapTempoScreen(
                            initialBpm = config.bpm,
                            onTapPulse = { controller.hapticEngine.playDetent() },
                            onApplyBpm = { bpm ->
                                controller.setBpm(bpm)
                                onNavigate(MetroScreen.MAIN)
                            }
                        )

                        MetroScreen.PRESETS -> PresetsScreen(
                            config = config,
                            presets = presets,
                            onApplyPreset = { preset ->
                                controller.applyPreset(preset, autoStart = false)
                                onNavigate(MetroScreen.MAIN)
                            },
                            onSaveNewPreset = { name -> controller.saveCurrentAsPreset(name) },
                            onRenamePreset = { id, name -> controller.renamePreset(id, name) },
                            onUpdatePresetWithCurrent = { id, name -> controller.updatePresetWithCurrent(id, name) },
                            onPinPresetToTop = { id -> controller.pinPresetToTop(id) },
                            onMergeStarterPresets = { controller.mergeStarterPresets() },
                            onDeletePreset = { controller.deletePreset(it) }
                        )

                        MetroScreen.SETTINGS -> PracticeSettingsScreen(
                            config = config,
                            onSetAppearance = { controller.setAppearance(it) },
                            onSetPalette = { controller.setPalette(it) },
                            onSetGapTrainer = { en, p, m -> controller.setGapTrainer(en, p, m) },
                            onSetRampTrainer = { en, s, b -> controller.setRampTrainer(en, s, b) },
                            onSetCountIn = { controller.setCountInBars(it) },
                            onSetEdgeFlash = { controller.setEdgeFlashEnabled(it) },
                            onSetOffsetMs = { controller.setAudioHapticOffsetMs(it) },
                            onSetStayActiveWhenPaused = { controller.setStayActiveWhenPaused(it) },
                            onSetKeepScreenOn = { controller.setKeepScreenOn(it) },
                            onSetAutoStop = { controller.setAutoStopMinutes(it) }
                        )

                        MetroScreen.MAIN -> Unit
                    }
                }
            }
        }
    }
}
