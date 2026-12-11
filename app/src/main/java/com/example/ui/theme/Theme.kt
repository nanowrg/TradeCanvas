package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

val LocalDegenColors = staticCompositionLocalOf {
    DegenPalette.fromConfig(
        isDarkMode = true,
        accentHex = 0xFFCCFF00L,
        bgHex = 0xFF131722L,
        surfaceHex = 0xFF1E222DL,
        gridHex = 0xFF1B202EL,
        bullHex = 0xFF00E676L,
        bearHex = 0xFFFF3B69L
    )
}

@Composable
fun DegenViewTheme(
    isDarkMode: Boolean = true,
    accentHex: Long = 0xFFCCFF00L,
    chartBgHex: Long = 0xFF131722L,
    chartSurfaceHex: Long = 0xFF1E222DL,
    gridHex: Long = 0xFF1B202EL,
    bullHex: Long = 0xFF00E676L,
    bearHex: Long = 0xFFFF3B69L,
    textPrimaryHex: Long = 0L,
    fontFamilyId: String = AppFontOption.DEFAULT.id,
    iconPackId: String = IconPackStyle.MATERIAL_EXPRESSIVE.id,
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
                secondary = InfoBlue,
                onSecondary = palette.textPrimary,
                secondaryContainer = palette.cardElevated,
                onSecondaryContainer = palette.textPrimary,
                tertiary = palette.bull,
                onTertiary = palette.onAccent,
                background = palette.bgVoid,
                onBackground = palette.textPrimary,
                surface = palette.surface,
                onSurface = palette.textPrimary,
                surfaceVariant = palette.card,
                onSurfaceVariant = palette.textSecondary,
                outline = palette.border,
                outlineVariant = palette.border,
                error = palette.bear,
                onError = palette.textPrimary
            )
        } else {
            lightColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                primaryContainer = palette.accentDim,
                onPrimaryContainer = palette.accent,
                secondary = InfoBlue,
                onSecondary = palette.surface,
                secondaryContainer = palette.cardElevated,
                onSecondaryContainer = palette.textPrimary,
                tertiary = palette.bull,
                onTertiary = palette.onAccent,
                background = palette.bgVoid,
                onBackground = palette.textPrimary,
                surface = palette.surface,
                onSurface = palette.textPrimary,
                surfaceVariant = palette.card,
                onSurfaceVariant = palette.textSecondary,
                outline = palette.border,
                outlineVariant = palette.border,
                error = palette.bear,
                onError = palette.surface
            )
        }
    }

    CompositionLocalProvider(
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
