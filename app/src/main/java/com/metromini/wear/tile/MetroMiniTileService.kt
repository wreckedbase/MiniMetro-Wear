package com.metromini.wear.tile

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import com.metromini.wear.MainActivity
import com.metromini.wear.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.guava.future

/**
 * Screen 8 — Wear OS Quick-Launch Tile.
 * Displays last BPM/Signature/Silent session with 1-tap start, plus top 2 setlist presets.
 */
open class MetroMiniTileService : TileService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> =
        serviceScope.future {
            val repo = SettingsRepository(applicationContext)
            val cfg = repo.readConfigOnce()
            val presets = repo.readPresetsOnce().take(2)

            val launchStartAction = ActionBuilders.LaunchAction.Builder()
                .setAndroidActivity(
                    ActionBuilders.AndroidActivity.Builder()
                        .setPackageName(packageName)
                        .setClassName(MainActivity::class.java.name)
                        .addKeyToExtraMapping(
                            MainActivity.EXTRA_AUTO_START,
                            ActionBuilders.booleanExtra(true)
                        )
                        .build()
                )
                .build()

            val launchOpenAction = ActionBuilders.LaunchAction.Builder()
                .setAndroidActivity(
                    ActionBuilders.AndroidActivity.Builder()
                        .setPackageName(packageName)
                        .setClassName(MainActivity::class.java.name)
                        .build()
                )
                .build()

            val header = LayoutElementBuilders.Text.Builder()
                .setText("METROMINI")
                .setFontStyle(
                    LayoutElementBuilders.FontStyle.Builder()
                        .setSize(androidx.wear.protolayout.DimensionBuilders.sp(11f))
                        .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                        .setColor(argb(0xFF3B82F6.toInt()))
                        .build()
                )
                .build()

            val heroCard = LayoutElementBuilders.Column.Builder()
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .setModifiers(
                    ModifiersBuilders.Modifiers.Builder()
                        .setBackground(
                            ModifiersBuilders.Background.Builder()
                                .setColor(argb(0xFF161618.toInt()))
                                .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(18f)).build())
                                .build()
                        )
                        .setPadding(
                            ModifiersBuilders.Padding.Builder()
                                .setStart(dp(18f)).setEnd(dp(18f))
                                .setTop(dp(10f)).setBottom(dp(10f))
                                .build()
                        )
                        .setClickable(
                            ModifiersBuilders.Clickable.Builder()
                                .setId("start_last")
                                .setOnClick(launchStartAction)
                                .build()
                        )
                        .build()
                )
                .addContent(
                    LayoutElementBuilders.Text.Builder()
                        .setText("${cfg.bpm} BPM")
                        .setFontStyle(
                            LayoutElementBuilders.FontStyle.Builder()
                                .setSize(androidx.wear.protolayout.DimensionBuilders.sp(28f))
                                .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                .setColor(argb(0xFFFFFFFF.toInt()))
                                .build()
                        )
                        .build()
                )
                .addContent(
                    LayoutElementBuilders.Text.Builder()
                        .setText("${cfg.signature.display} · ${cfg.outputMode.label} · TAP TO START")
                        .setFontStyle(
                            LayoutElementBuilders.FontStyle.Builder()
                                .setSize(androidx.wear.protolayout.DimensionBuilders.sp(10f))
                                .setColor(argb(0xFFA1A1AA.toInt()))
                                .build()
                        )
                        .build()
                )
                .build()

            val presetRowBuilder = LayoutElementBuilders.Row.Builder()
                .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)

            presets.forEachIndexed { idx, preset ->
                if (idx > 0) {
                    presetRowBuilder.addContent(LayoutElementBuilders.Spacer.Builder().setWidth(dp(6f)).build())
                }
                val presetAction = ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(
                        ActionBuilders.AndroidActivity.Builder()
                            .setPackageName(packageName)
                            .setClassName(MainActivity::class.java.name)
                            .addKeyToExtraMapping(
                                MainActivity.EXTRA_PRESET_ID,
                                ActionBuilders.stringExtra(preset.id)
                            )
                            .build()
                    )
                    .build()

                presetRowBuilder.addContent(
                    LayoutElementBuilders.Column.Builder()
                        .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                        .setModifiers(
                            ModifiersBuilders.Modifiers.Builder()
                                .setBackground(
                                    ModifiersBuilders.Background.Builder()
                                        .setColor(argb(0xFF161618.toInt()))
                                        .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(14f)).build())
                                        .build()
                                )
                                .setPadding(
                                    ModifiersBuilders.Padding.Builder()
                                        .setStart(dp(10f)).setEnd(dp(10f))
                                        .setTop(dp(6f)).setBottom(dp(6f))
                                        .build()
                                )
                                .setClickable(
                                    ModifiersBuilders.Clickable.Builder()
                                        .setId("preset_${preset.id}")
                                        .setOnClick(presetAction)
                                        .build()
                                )
                                .build()
                        )
                        .addContent(
                            LayoutElementBuilders.Text.Builder()
                                .setText(preset.name.take(11))
                                .setFontStyle(
                                    LayoutElementBuilders.FontStyle.Builder()
                                        .setSize(androidx.wear.protolayout.DimensionBuilders.sp(9.5f))
                                        .setColor(argb(0xFFA1A1AA.toInt()))
                                        .build()
                                )
                                .build()
                        )
                        .addContent(
                            LayoutElementBuilders.Text.Builder()
                                .setText("${preset.bpm}")
                                .setFontStyle(
                                    LayoutElementBuilders.FontStyle.Builder()
                                        .setSize(androidx.wear.protolayout.DimensionBuilders.sp(15f))
                                        .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                        .setColor(argb(0xFFFFFFFF.toInt()))
                                        .build()
                                )
                                .build()
                        )
                        .build()
                )
            }

            val openBtn = LayoutElementBuilders.Text.Builder()
                .setText("OPEN APP")
                .setFontStyle(
                    LayoutElementBuilders.FontStyle.Builder()
                        .setSize(androidx.wear.protolayout.DimensionBuilders.sp(10.5f))
                        .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                        .setColor(argb(0xFFFFFFFF.toInt()))
                        .build()
                )
                .setModifiers(
                    ModifiersBuilders.Modifiers.Builder()
                        .setBackground(
                            ModifiersBuilders.Background.Builder()
                                .setColor(argb(0xFF3B82F6.toInt()))
                                .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(99f)).build())
                                .build()
                        )
                        .setPadding(
                            ModifiersBuilders.Padding.Builder()
                                .setStart(dp(14f)).setEnd(dp(14f))
                                .setTop(dp(5f)).setBottom(dp(5f))
                                .build()
                        )
                        .setClickable(
                            ModifiersBuilders.Clickable.Builder()
                                .setId("open_app")
                                .setOnClick(launchOpenAction)
                                .build()
                        )
                        .build()
                )
                .build()

            val root = LayoutElementBuilders.Box.Builder()
                .setWidth(expand())
                .setHeight(expand())
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
                .setModifiers(
                    ModifiersBuilders.Modifiers.Builder()
                        .setBackground(
                            ModifiersBuilders.Background.Builder()
                                .setColor(argb(0xFF000000.toInt()))
                                .build()
                        )
                        .build()
                )
                .addContent(
                    LayoutElementBuilders.Column.Builder()
                        .setWidth(wrap())
                        .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                        .addContent(header)
                        .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(6f)).build())
                        .addContent(heroCard)
                        .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(6f)).build())
                        .addContent(presetRowBuilder.build())
                        .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(8f)).build())
                        .addContent(openBtn)
                        .build()
                )
                .build()

            TileBuilders.Tile.Builder()
                .setResourcesVersion("1")
                .setTileTimeline(
                    TimelineBuilders.Timeline.fromLayoutElement(root)
                )
                .build()
        }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ListenableFuture<ResourceBuilders.Resources> = serviceScope.future {
        ResourceBuilders.Resources.Builder().setVersion("1").build()
    }
}
