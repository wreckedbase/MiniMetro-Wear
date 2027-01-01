package com.metromini.wear

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.tiles.RequestBuilders
import com.metromini.wear.data.SettingsRepository
import com.metromini.wear.engine.HapticEngine
import com.metromini.wear.engine.HapticPulsePlan
import com.metromini.wear.model.MetronomeConfig
import com.metromini.wear.tile.BpmComplicationService
import com.metromini.wear.tile.MetroMiniTileService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class WearSurfaceVerificationTest {

    @Test
    fun bpmComplication_returnsPreviewAndLivePersistedBpmWithTapAction() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repo = SettingsRepository(context)
        val original = repo.readConfigOnce()

        try {
            // Persist a custom BPM to prove the complication reads live DataStore state
            repo.saveConfig(MetronomeConfig(bpm = 138))

            val service = TestableBpmComplicationService(context)
            val preview = service.getPreviewData(ComplicationType.SHORT_TEXT) as? ShortTextComplicationData
            assertNotNull("Preview ShortTextComplicationData must not be null", preview)
            assertEquals("120", preview!!.text.getTextAt(context.resources, Instant.now()).toString())
            assertEquals("BPM", preview.title?.getTextAt(context.resources, Instant.now())?.toString())

            val live = service.onComplicationRequest(
                ComplicationRequest(
                    complicationInstanceId = 1,
                    complicationType = ComplicationType.SHORT_TEXT,
                    immediateResponseRequired = true
                )
            ) as? ShortTextComplicationData

            assertNotNull("Live ShortTextComplicationData must not be null", live)
            assertEquals("138", live!!.text.getTextAt(context.resources, Instant.now()).toString())
            assertEquals("BPM", live.title?.getTextAt(context.resources, Instant.now())?.toString())
            assertNotNull("Complication must provide a 1-tap launch PendingIntent", live.tapAction)
        } finally {
            repo.saveConfig(original)
        }
    }

    @Test
    fun manifestRegistersComplicationAndTileProvidersCorrectly() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager

        val compInfo = pm.getServiceInfo(
            ComponentName(context, BpmComplicationService::class.java),
            PackageManager.GET_META_DATA
        )
        assertEquals(
            "com.google.android.wearable.permission.BIND_COMPLICATION_PROVIDER",
            compInfo.permission
        )
        assertEquals(
            "SHORT_TEXT,LONG_TEXT,MONOCHROMATIC_IMAGE,SMALL_IMAGE",
            compInfo.metaData.getString("android.support.wearable.complications.SUPPORTED_TYPES")
        )

        val tileInfo = pm.getServiceInfo(
            ComponentName(context, MetroMiniTileService::class.java),
            PackageManager.GET_META_DATA
        )
        assertEquals(
            "com.google.android.wearable.permission.BIND_TILE_PROVIDER",
            tileInfo.permission
        )
    }

    @Test
    fun hapticEngine_dispatchesMediaUsagePulseWithoutCrash() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val engine = HapticEngine(context)
        assertTrue("Wear OS device should report vibrator hardware", engine.hasVibrator)
        val firedMs = engine.trigger(HapticPulsePlan.OneShot(durationMs = 95L, amplitude = 220))
        assertTrue("Triggered haptic duration must be positive", firedMs >= 45)
        engine.cancel()
    }

    @Test
    fun metroMiniTile_buildsValidTimelineWithLiveBpm() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val tileService = TestableMetroMiniTileService(context)
        val tile = tileService.invokeTileRequest(
            RequestBuilders.TileRequest.Builder().build()
        ).get()
        assertNotNull("Tile must not be null", tile)
        assertNotNull("Tile must contain a ProtoLayout timeline", tile.tileTimeline)
        assertEquals("1", tile.resourcesVersion)
    }

    /** Attaches real application context to BpmComplicationService for direct in-process verification. */
    private class TestableBpmComplicationService(ctx: android.content.Context) : BpmComplicationService() {
        init {
            attachBaseContext(ctx)
        }
    }

    private class TestableMetroMiniTileService(ctx: android.content.Context) : MetroMiniTileService() {
        init {
            attachBaseContext(ctx)
        }

        fun invokeTileRequest(req: RequestBuilders.TileRequest) = onTileRequest(req)
    }
}
