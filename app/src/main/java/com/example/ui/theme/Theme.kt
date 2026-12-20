package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

val LocalBaseSystemFontScale = staticCompositionLocalOf { 1.0f }
val LocalChartFontScale = staticCompositionLocalOf { 1.0f }

val LocalDegenColors = staticCompositionLocalOf {
    DegenPalette.fromConfig(
        isDarkMode = true,
        accentHex = 0xFFF4F4F6L,
        bgHex = 0xFF0A0A0CL,
        surfaceHex = 0xFF131317L,
        gridHex = 0xFF1D1D24L,
        bullHex = 0xFFF4F4F6L,
        bearHex = 0xFF7D818EL
    )
}

@Composable
fun DegenViewTheme(
    isDarkMode: Boolean = true,
    accentHex: Long = 0xFFF4F4F6L,
    chartBgHex: Long = 0xFF0A0A0CL,
    chartSurfaceHex: Long = 0xFF131317L,
    gridHex: Long = 0xFF1D1D24L,
    bullHex: Long = 0xFFF4F4F6L,
    bearHex: Long = 0xFF7D818EL,
    textPrimaryHex: Long = 0L,
    fontFamilyId: String = AppFontOption.DEFAULT.id,
    iconPackId: String = IconPackStyle.MATERIAL_EXPRESSIVE.id,
    appFontScale: Float = 1.0f,
    chartFontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val palette = remember(
        isDarkMode,
        accentHex,
        chartBgHex,
        chartSurfaceHex,
        gridHex,
        bullHex,
        bearHex,
        textPrimaryHex
    ) {
        DegenPalette.fromConfig(
            isDarkMode = isDarkMode,
            accentHex = accentHex,
            bgHex = chartBgHex,
            surfaceHex = chartSurfaceHex,
            gridHex = gridHex,
            bullHex = bullHex,
            bearHex = bearHex,
            textPrimaryHex = textPrimaryHex
        )
    }

    val typography = remember(fontFamilyId) {
        typographyFor(fontFamilyId)
    }

    val iconPack = remember(iconPackId) {
        AppIconPack.fromStyle(IconPackStyle.fromId(iconPackId))
    }

    val colorScheme = remember(palette) {
        if (palette.isDark) {
            darkColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                primaryContainer = palette.accentDim,
                onPrimaryContainer = palette.accent,
                secondary = palette.info,
                onSecondary = palette.onInfo,
                secondaryContainer = palette.cardElevated,
                onSecondaryContainer = palette.textPrimary,
                tertiary = palette.bull,
                onTertiary = palette.onBull,
                background = palette.bgVoid,
                onBackground = palette.textPrimary,
                surface = palette.surface,
                onSurface = palette.textPrimary,
                surfaceVariant = palette.card,
                onSurfaceVariant = palette.textSecondary,
                outline = palette.border,
                outlineVariant = palette.border,
                error = palette.bear,
                onError = palette.onBear
            )
        } else {
            lightColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                primaryContainer = palette.accentDim,
                onPrimaryContainer = palette.accent,
                secondary = palette.info,
                onSecondary = palette.onInfo,
                secondaryContainer = palette.cardElevated,
                onSecondaryContainer = palette.textPrimary,
                tertiary = palette.bull,
                onTertiary = palette.onBull,
                background = palette.bgVoid,
                onBackground = palette.textPrimary,
                surface = palette.surface,
                onSurface = palette.textPrimary,
                surfaceVariant = palette.card,
                onSurfaceVariant = palette.textSecondary,
                outline = palette.border,
                outlineVariant = palette.border,
                error = palette.bear,
                onError = palette.onBear
            )
        }
    }

    val baseDensity = LocalDensity.current
    val safeAppScale = appFontScale.coerceIn(0.85f, 1.45f)
    val safeChartScale = chartFontScale.coerceIn(0.85f, 1.55f)
    val scaledDensity = remember(baseDensity, safeAppScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * safeAppScale
        )
    }

    CompositionLocalProvider(
        LocalBaseSystemFontScale provides baseDensity.fontScale,
        LocalChartFontScale provides safeChartScale,
        LocalDensity provides scaledDensity,
        LocalDegenColors provides palette,
        LocalIconPack provides iconPack
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
