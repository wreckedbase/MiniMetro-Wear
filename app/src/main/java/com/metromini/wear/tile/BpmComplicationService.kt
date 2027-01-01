package com.metromini.wear.tile

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.MonochromaticImageComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.SmallImage
import androidx.wear.watchface.complications.data.SmallImageComplicationData
import androidx.wear.watchface.complications.data.SmallImageType
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.metromini.wear.MainActivity
import com.metromini.wear.R
import com.metromini.wear.data.SettingsRepository

/**
 * Watch Face Complication supporting SHORT_TEXT, LONG_TEXT, MONOCHROMATIC_IMAGE, and SMALL_IMAGE
 * so MetroMini appears across every complication slot on Samsung One UI Watch & Wear OS faces.
 */
open class BpmComplicationService : SuspendingComplicationDataSourceService() {

    private fun buildIcon(): Icon = Icon.createWithResource(applicationContext, R.drawable.ic_metromini_tile)

    private fun buildComplication(
        type: ComplicationType,
        bpm: Int,
        sigDisplay: String,
        modeLabel: String,
        tapIntent: PendingIntent?
    ): ComplicationData? {
        val desc = PlainComplicationText.Builder("MetroMini $bpm BPM").build()
        val monoImg = MonochromaticImage.Builder(buildIcon()).build()

        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder("$bpm").build(),
                contentDescription = desc
            )
                .setTitle(PlainComplicationText.Builder("BPM").build())
                .setMonochromaticImage(monoImg)
                .setTapAction(tapIntent)
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder("$bpm BPM · $sigDisplay").build(),
                contentDescription = desc
            )
                .setTitle(PlainComplicationText.Builder("MetroMini · $modeLabel").build())
                .setMonochromaticImage(monoImg)
                .setTapAction(tapIntent)
                .build()

            ComplicationType.MONOCHROMATIC_IMAGE -> MonochromaticImageComplicationData.Builder(
                monochromaticImage = monoImg,
                contentDescription = desc
            )
                .setTapAction(tapIntent)
                .build()

            ComplicationType.SMALL_IMAGE -> SmallImageComplicationData.Builder(
                smallImage = SmallImage.Builder(buildIcon(), SmallImageType.ICON).build(),
                contentDescription = desc
            )
                .setTapAction(tapIntent)
                .build()

            else -> null
        }
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? =
        buildComplication(type, bpm = 120, sigDisplay = "4/4", modeLabel = "SILENT", tapIntent = null)

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val cfg = SettingsRepository(applicationContext).readConfigOnce()
        val tapIntent = PendingIntent.getActivity(
            applicationContext,
            200,
            Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return buildComplication(
            type = request.complicationType,
            bpm = cfg.bpm,
            sigDisplay = cfg.signature.display,
            modeLabel = cfg.outputMode.label,
            tapIntent = tapIntent
        )
    }
}
