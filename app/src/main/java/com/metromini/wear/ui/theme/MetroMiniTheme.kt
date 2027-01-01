package com.metromini.wear.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme
import com.metromini.wear.model.ColorPaletteId
import com.metromini.wear.model.ThemeAppearance

@Immutable
data class MetroColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val text: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentText: Color,
    val beatRegular: Color,
    val ctaBg: Color,
    val ctaText: Color,
    val stop: Color
)

val LocalMetroColors = staticCompositionLocalOf { paletteColors(ColorPaletteId.COBALT, isDark = true) }

fun paletteSwatchColor(id: ColorPaletteId, isDark: Boolean): Color = when (id) {
    ColorPaletteId.COBALT -> Color(0xFF3B82F6)
    ColorPaletteId.SWISS_RED -> Color(0xFFEF4444)
    ColorPaletteId.BRASS -> Color(0xFFD4AF5A)
    ColorPaletteId.SAGE -> Color(0xFF52B788)
    ColorPaletteId.INK_CHALK -> if (isDark) Color(0xFFFFFFFF) else Color(0xFF0A0A0A)
}

fun paletteColors(palette: ColorPaletteId, isDark: Boolean): MetroColors = when (palette) {
    ColorPaletteId.COBALT -> if (isDark) {
        MetroColors(
            isDark = true,
            bg = Color(0xFF000000),
            surface = Color(0xFF161618),
            surfaceAlt = Color(0xFF222226),
            border = Color(0xFF2C2C30),
            text = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFA1A1AA),
            textMuted = Color(0xFF71717A),
            accent = Color(0xFF3B82F6),
            accentSoft = Color(0xFF10213D),
            accentText = Color(0xFFFFFFFF),
            beatRegular = Color(0xFFD4D4D8),
            ctaBg = Color(0xFF3B82F6),
            ctaText = Color(0xFFFFFFFF),
            stop = Color(0xFFEF4444)
        )
    } else {
        MetroColors(
            isDark = false,
            bg = Color(0xFFFFFFFF),
            surface = Color(0xFFF3F4F6),
            surfaceAlt = Color(0xFFE5E7EB),
            border = Color(0xFFD1D5DB),
            text = Color(0xFF0A0A0A),
            textSecondary = Color(0xFF52525B),
            textMuted = Color(0xFF71717A),
            accent = Color(0xFF2563EB),
            accentSoft = Color(0xFFDBEAFE),
            accentText = Color(0xFFFFFFFF),
            beatRegular = Color(0xFF3F3F46),
            ctaBg = Color(0xFF2563EB),
            ctaText = Color(0xFFFFFFFF),
            stop = Color(0xFFDC2626)
        )
    }

    ColorPaletteId.SWISS_RED -> if (isDark) {
        MetroColors(
            isDark = true,
            bg = Color(0xFF000000),
            surface = Color(0xFF171717),
            surfaceAlt = Color(0xFF242424),
            border = Color(0xFF303030),
            text = Color(0xFFFAFAFA),
            textSecondary = Color(0xFFA3A3A3),
            textMuted = Color(0xFF737373),
            accent = Color(0xFFEF4444),
            accentSoft = Color(0xFF341212),
            accentText = Color(0xFFFFFFFF),
            beatRegular = Color(0xFFD4D4D4),
            ctaBg = Color(0xFFFFFFFF),
            ctaText = Color(0xFF0A0A0A),
            stop = Color(0xFFEF4444)
        )
    } else {
        MetroColors(
            isDark = false,
            bg = Color(0xFFF7F6F3),
            surface = Color(0xFFFFFFFF),
            surfaceAlt = Color(0xFFECEAE4),
            border = Color(0xFFD6D3CB),
            text = Color(0xFF121212),
            textSecondary = Color(0xFF57534E),
            textMuted = Color(0xFF78716C),
            accent = Color(0xFFD92D20),
            accentSoft = Color(0xFFFEE4E2),
            accentText = Color(0xFFFFFFFF),
            beatRegular = Color(0xFF44403C),
            ctaBg = Color(0xFF121212),
            ctaText = Color(0xFFFFFFFF),
            stop = Color(0xFFD92D20)
        )
    }

    ColorPaletteId.BRASS -> if (isDark) {
        MetroColors(
            isDark = true,
            bg = Color(0xFF000000),
            surface = Color(0xFF181715),
            surfaceAlt = Color(0xFF24221E),
            border = Color(0xFF33302A),
            text = Color(0xFFF7F4EE),
            textSecondary = Color(0xFFABA496),
            textMuted = Color(0xFF787165),
            accent = Color(0xFFD4AF5A),
            accentSoft = Color(0xFF2E2614),
            accentText = Color(0xFF0E0D0A),
            beatRegular = Color(0xFFC9C2B4),
            ctaBg = Color(0xFFD4AF5A),
            ctaText = Color(0xFF0E0D0A),
            stop = Color(0xFFD9534F)
        )
    } else {
        MetroColors(
            isDark = false,
            bg = Color(0xFFFAF8F4),
            surface = Color(0xFFFFFFFF),
            surfaceAlt = Color(0xFFF0ECE3),
            border = Color(0xFFDBD4C6),
            text = Color(0xFF171512),
            textSecondary = Color(0xFF5C564B),
            textMuted = Color(0xFF827A6C),
            accent = Color(0xFF9E7622),
            accentSoft = Color(0xFFF4ECD8),
            accentText = Color(0xFFFFFFFF),
            beatRegular = Color(0xFF4A453B),
            ctaBg = Color(0xFF171512),
            ctaText = Color(0xFFFAF8F4),
            stop = Color(0xFFB91C1C)
        )
    }

    ColorPaletteId.SAGE -> if (isDark) {
        MetroColors(
            isDark = true,
            bg = Color(0xFF000000),
            surface = Color(0xFF151816),
            surfaceAlt = Color(0xFF202522),
            border = Color(0xFF2C332F),
            text = Color(0xFFF5F7F5),
            textSecondary = Color(0xFF9CA6A0),
            textMuted = Color(0xFF6D7771),
            accent = Color(0xFF52B788),
            accentSoft = Color(0xFF122B20),
            accentText = Color(0xFF08120D),
            beatRegular = Color(0xFFC9D1CC),
            ctaBg = Color(0xFF52B788),
            ctaText = Color(0xFF08120D),
            stop = Color(0xFFE05252)
        )
    } else {
        MetroColors(
            isDark = false,
            bg = Color(0xFFF7F8F7),
            surface = Color(0xFFFFFFFF),
            surfaceAlt = Color(0xFFEAEEEB),
            border = Color(0xFFCFD6D1),
            text = Color(0xFF111613),
            textSecondary = Color(0xFF4E5952),
            textMuted = Color(0xFF717D75),
            accent = Color(0xFF2D6A4F),
            accentSoft = Color(0xFFDCF0E6),
            accentText = Color(0xFFFFFFFF),
            beatRegular = Color(0xFF3B463F),
            ctaBg = Color(0xFF2D6A4F),
            ctaText = Color(0xFFFFFFFF),
            stop = Color(0xFFC81E1E)
        )
    }

    ColorPaletteId.INK_CHALK -> if (isDark) {
        MetroColors(
            isDark = true,
            bg = Color(0xFF000000),
            surface = Color(0xFF161616),
            surfaceAlt = Color(0xFF242424),
            border = Color(0xFF333333),
            text = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFA3A3A3),
            textMuted = Color(0xFF6E6E6E),
            accent = Color(0xFFFFFFFF),
            accentSoft = Color(0xFF242424),
            accentText = Color(0xFF000000),
            beatRegular = Color(0xFF8A8A8A),
            ctaBg = Color(0xFFFFFFFF),
            ctaText = Color(0xFF000000),
            stop = Color(0xFFEF4444)
        )
    } else {
        MetroColors(
            isDark = false,
            bg = Color(0xFFFFFFFF),
            surface = Color(0xFFF4F4F4),
            surfaceAlt = Color(0xFFE6E6E6),
            border = Color(0xFFD4D4D4),
            text = Color(0xFF000000),
            textSecondary = Color(0xFF525252),
            textMuted = Color(0xFF7A7A7A),
            accent = Color(0xFF000000),
            accentSoft = Color(0xFFE6E6E6),
            accentText = Color(0xFFFFFFFF),
            beatRegular = Color(0xFF737373),
            ctaBg = Color(0xFF000000),
            ctaText = Color(0xFFFFFFFF),
            stop = Color(0xFFDC2626)
        )
    }
}

@Composable
fun MetroMiniTheme(
    appearance: ThemeAppearance,
    palette: ColorPaletteId,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (appearance) {
        ThemeAppearance.DARK -> true
        ThemeAppearance.LIGHT -> false
        ThemeAppearance.SYSTEM -> systemDark
    }
    val metro = paletteColors(palette, useDark)
    val wearColors = Colors(
        primary = metro.accent,
        primaryVariant = metro.accent,
        secondary = metro.beatRegular,
        secondaryVariant = metro.beatRegular,
        background = metro.bg,
        surface = metro.surface,
        error = metro.stop,
        onPrimary = metro.accentText,
        onSecondary = metro.bg,
        onBackground = metro.text,
        onSurface = metro.text,
        onSurfaceVariant = metro.textSecondary,
        onError = Color.White
    )

    CompositionLocalProvider(LocalMetroColors provides metro) {
        MaterialTheme(colors = wearColors, content = content)
    }
}
