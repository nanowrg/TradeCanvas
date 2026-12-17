package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

val NordVoid = Color(0xFF131722)
val NordSurface = Color(0xFF1E222D)
val NordCard = Color(0xFF252A38)
val NordCardElevated = Color(0xFF2D3344)
val NordBorder = Color(0xFF333A4D)

val NeonLime = Color(0xFFCCFF00)
val NeonLimeDim = Color(0x33CCFF00)

val BullGreen = Color(0xFF00E676)
val BullGreenMuted = Color(0xFF26A69A)
val BearRed = Color(0xFFFF3B69)
val BearRedMuted = Color(0xFFEF5350)

val InfoBlue = Color(0xFF2962FF)
val WarnOrange = Color(0xFFFF9800)
val TimeoutYellow = Color(0xFFFACC15)

val TextPrimary = Color(0xFFE8ECF4)
val TextSecondary = Color(0xFF9BA4B8)
val TextMuted = Color(0xFF6B7488)

enum class ThemePresetCategory {
    LINUX_DEV,
    TRADING,
    MINIMAL
}

data class ThemePresetSpec(
    val id: String,
    val labelEs: String,
    val labelEn: String,
    val isDark: Boolean,
    val accentHex: Long,
    val bgHex: Long,
    val surfaceHex: Long,
    val gridHex: Long,
    val bullHex: Long = 0xFF00E676L,
    val bearHex: Long = 0xFFFF3B69L,
    val category: ThemePresetCategory = ThemePresetCategory.TRADING
)

object DegenThemePresets {
    val presets: List<ThemePresetSpec> = listOf(
        // Primary Monochrome & Linux/Dev Classics
        ThemePresetSpec("MONOCHROME", "Monocromático", "Monochrome", true, 0xFFF4F4F6L, 0xFF0A0A0CL, 0xFF131317L, 0xFF1D1D24L, 0xFFF4F4F6L, 0xFF7D818EL, ThemePresetCategory.MINIMAL),
        ThemePresetSpec("DRACULA", "Dracula", "Dracula", true, 0xFFBD93F9L, 0xFF282A36L, 0xFF44475AL, 0xFF343746L, 0xFF50FA7BL, 0xFFFF5555L, ThemePresetCategory.LINUX_DEV),
        ThemePresetSpec("CATPPUCCIN_MOCHA", "Catppuccin Mocha", "Catppuccin Mocha", true, 0xFFCBA6F7L, 0xFF1E1E2EL, 0xFF313244L, 0xFF2A2B3CL, 0xFFA6E3A1L, 0xFFF38BA8L, ThemePresetCategory.LINUX_DEV),
        ThemePresetSpec("TOKYO_NIGHT", "Tokyo Night", "Tokyo Night", true, 0xFF7AA2F7L, 0xFF1A1B26L, 0xFF24283BL, 0xFF292E42L, 0xFF9ECE6AL, 0xFFF7768EL, ThemePresetCategory.LINUX_DEV),
        ThemePresetSpec("GRUVBOX_DARK", "Gruvbox Dark", "Gruvbox Dark", true, 0xFFFABD2FL, 0xFF282828L, 0xFF3C3836L, 0xFF32302FL, 0xFFB8BB26L, 0xFFFB4934L, ThemePresetCategory.LINUX_DEV),
        ThemePresetSpec("ONE_DARK_PRO", "One Dark Pro", "One Dark Pro", true, 0xFF61AFEFL, 0xFF282C34L, 0xFF323842L, 0xFF2F343FL, 0xFF98C379L, 0xFFE06C75L, ThemePresetCategory.LINUX_DEV),
        ThemePresetSpec("NORD_POLAR", "Nord Polar", "Nord Polar", true, 0xFF88C0D0L, 0xFF2E3440L, 0xFF3B4252L, 0xFF363D4CL, 0xFFA3BE8CL, 0xFFBF616AL, ThemePresetCategory.LINUX_DEV),
        ThemePresetSpec("ROSE_PINE", "Rosé Pine", "Rosé Pine", true, 0xFFEBBCBAL, 0xFF191724L, 0xFF26233AL, 0xFF211E32L, 0xFF9CCFD8L, 0xFFEB6F92L, ThemePresetCategory.LINUX_DEV),
        ThemePresetSpec("SOLARIZED_DARK", "Solarized Dark", "Solarized Dark", true, 0xFF268BD2L, 0xFF002B36L, 0xFF073642L, 0xFF0B3F4CL, 0xFF859900L, 0xFFDC322FL, ThemePresetCategory.LINUX_DEV),
        ThemePresetSpec("SOLARIZED_LIGHT", "Solarized Light", "Solarized Light", false, 0xFF268BD2L, 0xFFFDF6E3L, 0xFFEEE8D5L, 0xFFE3DCBAL, 0xFF859900L, 0xFFDC322FL, ThemePresetCategory.LINUX_DEV),
        ThemePresetSpec("KANAGAWA", "Kanagawa", "Kanagawa", true, 0xFF7E9CD8L, 0xFF1F1F28L, 0xFF2A2A37L, 0xFF262634L, 0xFF98BB6CL, 0xFFE46876L, ThemePresetCategory.LINUX_DEV),
        // Minimal, E-Ink, OLED & Terminal Variants
        ThemePresetSpec("MONOCHROME_LIGHT", "Mono Claro (E-Ink)", "Mono Light (E-Ink)", false, 0xFF18181BL, 0xFFF4F4F6L, 0xFFFFFFFFL, 0xFFE2E2E8L, 0xFF18181BL, 0xFF71717AL, ThemePresetCategory.MINIMAL),
        ThemePresetSpec("SEPIA_INK", "Sepia Papel", "Sepia Ink", false, 0xFF8B5E34L, 0xFFF4ECD8L, 0xFFFBF6EAL, 0xFFE3D7BCL, 0xFF2F6F4EL, 0xFFB23A48L, ThemePresetCategory.MINIMAL),
        ThemePresetSpec("HIGH_CONTRAST_OLED", "Contraste OLED", "OLED Contrast", true, 0xFFFFFFFFL, 0xFF000000L, 0xFF101012L, 0xFF242429L, 0xFF00FF88L, 0xFFFF3355L, ThemePresetCategory.MINIMAL),
        ThemePresetSpec("BLOOMBERG_TERM", "Terminal Bloomberg", "Bloomberg Term", true, 0xFFFF9F00L, 0xFF000000L, 0xFF121214L, 0xFF1D1D22L, 0xFF00D09CL, 0xFFFF4B4BL, ThemePresetCategory.TRADING),
        // Core Trading & Existing Presets
        ThemePresetSpec("NORD_NEON", "Nord Neon", "Nord Neon", true, 0xFFCCFF00L, 0xFF131722L, 0xFF1E222DL, 0xFF1B202EL, 0xFF00E676L, 0xFFFF3B69L, ThemePresetCategory.TRADING),
        ThemePresetSpec("TRADINGVIEW_PRO", "TV Clásico", "TV Classic", true, 0xFF2962FFL, 0xFF131722L, 0xFF1E222DL, 0xFF1C212EL, 0xFF089981L, 0xFFF23645L, ThemePresetCategory.TRADING),
        ThemePresetSpec("AMOLED_LIME", "AMOLED Negro", "AMOLED Black", true, 0xFF00E676L, 0xFF05070BL, 0xFF10131BL, 0xFF161B26L, 0xFF00E676L, 0xFFFF4D6DL, ThemePresetCategory.MINIMAL),
        ThemePresetSpec("OCEAN_SLATE", "Océano Pro", "Ocean Slate", true, 0xFF38BDF8L, 0xFF0F172AL, 0xFF1E293BL, 0xFF1E293BL, 0xFF22D3EEL, 0xFFFB7185L, ThemePresetCategory.TRADING),
        ThemePresetSpec("CYBER_VIOLET", "Cyber Violet", "Cyber Violet", true, 0xFFA855F7L, 0xFF141122L, 0xFF1F1B33L, 0xFF262040L, 0xFF34D399L, 0xFFF43F5EL, ThemePresetCategory.TRADING),
        ThemePresetSpec("MIDNIGHT_GOLD", "Oro Nocturno", "Midnight Gold", true, 0xFFFACC15L, 0xFF0B0E14L, 0xFF151A24L, 0xFF1E2533L, 0xFF10B981L, 0xFFEF4444L, ThemePresetCategory.TRADING),
        ThemePresetSpec("MATRIX_TERMINAL", "Terminal Matrix", "Matrix Term", true, 0xFF22C55EL, 0xFF060C08L, 0xFF0E1712L, 0xFF16241BL, 0xFF4ADE80L, 0xFFF97316L, ThemePresetCategory.LINUX_DEV),
        ThemePresetSpec("AMBER_DESK", "Mesa Ámbar", "Amber Desk", true, 0xFFFF9800L, 0xFF16120EL, 0xFF211B16L, 0xFF2B231CL, 0xFF26A69AL, 0xFFEF5350L, ThemePresetCategory.TRADING),
        ThemePresetSpec("EMERALD_DARK", "Esmeralda", "Emerald Dark", true, 0xFF10B981L, 0xFF071312L, 0xFF0F211FL, 0xFF172F2CL, 0xFF34D399L, 0xFFFB7185L, ThemePresetCategory.TRADING),
        ThemePresetSpec("CRIMSON_DARK", "Carmesí Desk", "Crimson Desk", true, 0xFFFF3B69L, 0xFF150D12L, 0xFF21161DL, 0xFF2B1C26L, 0xFF2DD4BFL, 0xFFFF3B69L, ThemePresetCategory.TRADING),
        ThemePresetSpec("DAYLIGHT", "Claro Pro", "Daylight Pro", false, 0xFF2962FFL, 0xFFF4F6FAL, 0xFFFFFFFFL, 0xFFE2E8F0L, 0xFF089981L, 0xFFF23645L, ThemePresetCategory.MINIMAL),
        ThemePresetSpec("PAPER_LIGHT", "Papel Suave", "Soft Paper", false, 0xFF059669L, 0xFFF8FAFCL, 0xFFFFFFFFL, 0xFFE5E7EBL, 0xFF10B981L, 0xFFE11D48L, ThemePresetCategory.MINIMAL)
    )

    val accentSwatches: List<Long> = listOf(
        0xFFF4F4F6L,
        0xFF18181BL,
        0xFFCCFF00L,
        0xFF2962FFL,
        0xFF00E676L,
        0xFF38BDF8L,
        0xFFFF9800L,
        0xFFFACC15L,
        0xFFA855F7L,
        0xFFFF3B69L
    )

    val bullCandleSwatches: List<Long> = listOf(
        0xFFF4F4F6L,
        0xFF00E676L,
        0xFF089981L,
        0xFF26A69AL,
        0xFF10B981L,
        0xFFCCFF00L,
        0xFF38BDF8L,
        0xFF2962FFL,
        0xFFFACC15L,
        0xFFFFFFFFL
    )

    val bearCandleSwatches: List<Long> = listOf(
        0xFF7D818EL,
        0xFFFF3B69L,
        0xFFF23645L,
        0xFFEF5350L,
        0xFFE11D48L,
        0xFFFF9800L,
        0xFFA855F7L,
        0xFF2962FFL,
        0xFFEC4899L,
        0xFF64748BL
    )

    val chartBgDarkSwatches: List<Long> = listOf(
        0xFF0A0A0CL,
        0xFF131722L,
        0xFF05070BL,
        0xFF0D1117L,
        0xFF0F172AL,
        0xFF141122L,
        0xFF0B0E14L,
        0xFF060C08L,
        0xFF16120EL,
        0xFF071312L
    )

    val chartBgLightSwatches: List<Long> = listOf(
        0xFFF4F6FAL,
        0xFFFFFFFFL,
        0xFFF1F5F9L,
        0xFFFAF8F5L,
        0xFFECFDF5L
    )
}

private fun Color.hslSaturation(): Float {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(toArgb(), hsl)
    return hsl[1]
}

private fun Color.shiftHsl(
    lightnessDelta: Float,
    maxSat: Float = 0.55f
): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(toArgb(), hsl)
    hsl[1] = hsl[1].coerceAtMost(maxSat)
    hsl[2] = (hsl[2] + lightnessDelta).coerceIn(0.02f, 0.98f)
    return Color(ColorUtils.HSLToColor(hsl))
}

fun deriveSurfaceHexFromBg(bgHex: Long): Long {
    val bg = Color(bgHex)
    val isDark = bg.luminance() < 0.45f
    val derived = if (isDark) {
        bg.shiftHsl(+0.048f, maxSat = 0.52f)
    } else {
        lerp(bg, Color.White, 0.72f)
    }
    return derived.toArgb().toLong() and 0xFFFFFFFFL
}

fun deriveGridHexFromBg(bgHex: Long): Long {
    val bg = Color(bgHex)
    val isDark = bg.luminance() < 0.45f
    val derived = if (isDark) {
        bg.shiftHsl(+0.068f, maxSat = 0.46f)
    } else {
        bg.shiftHsl(-0.075f, maxSat = 0.36f)
    }
    return derived.toArgb().toLong() and 0xFFFFFFFFL
}

data class DegenPalette(
    val isDark: Boolean,
    val isMonochrome: Boolean = false,
    val bgVoid: Color,
    val surface: Color,
    val card: Color,
    val cardElevated: Color,
    val border: Color,
    val accent: Color,
    val accentDim: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val gridLine: Color,
    val bull: Color,
    val bear: Color,
    val info: Color = InfoBlue,
    val onInfo: Color = Color.White,
    val warning: Color = WarnOrange,
    val onWarning: Color = Color(0xFF0D1117),
    val onBull: Color = Color(0xFF0D1117),
    val onBear: Color = Color.White
) {
    companion object {
        fun fromConfig(
            isDarkMode: Boolean,
            accentHex: Long,
            bgHex: Long,
            surfaceHex: Long,
            gridHex: Long,
            bullHex: Long,
            bearHex: Long,
            textPrimaryHex: Long = 0L
        ): DegenPalette {
            val bg = Color(bgHex)
            val lum = bg.luminance()
            val effectiveDark = if (lum > 0.52f) false else if (lum < 0.35f) true else isDarkMode
            val accent = Color(accentHex)
            val bull = Color(bullHex)
            val bear = Color(bearHex)

            val isMonochrome =
                bg.hslSaturation() <= 0.16f &&
                    accent.hslSaturation() <= 0.16f &&
                    bull.hslSaturation() <= 0.16f &&
                    bear.hslSaturation() <= 0.16f

            val onAccent = if (accent.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
            val onBull = if (bull.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
            val onBear = if (bear.luminance() > 0.45f) Color(0xFF0D1117) else Color.White

            // Synchronized global UI tinting derived directly from active chart background hue & luminance
            val derivedSurface = Color(deriveSurfaceHexFromBg(bgHex))
            val providedSurface = Color(surfaceHex)
            val surface = if (surfaceHex == 0L) {
                derivedSurface
            } else {
                lerp(providedSurface, derivedSurface, 0.45f)
            }

            val maxUiSat = if (isMonochrome) 0.12f else 0.48f
            val card = if (effectiveDark) {
                lerp(bg.shiftHsl(+0.088f, maxSat = maxUiSat), surface.shiftHsl(+0.042f, maxSat = maxUiSat), 0.5f)
            } else {
                bg.shiftHsl(-0.050f, maxSat = if (isMonochrome) 0.10f else 0.32f)
            }

            val cardElevated = if (effectiveDark) {
                card.shiftHsl(+0.046f, maxSat = if (isMonochrome) 0.12f else 0.44f)
            } else {
                bg.shiftHsl(-0.095f, maxSat = if (isMonochrome) 0.10f else 0.30f)
            }

            val border = if (effectiveDark) {
                card.shiftHsl(+0.095f, maxSat = if (isMonochrome) 0.14f else 0.38f)
            } else {
                bg.shiftHsl(-0.160f, maxSat = if (isMonochrome) 0.12f else 0.28f)
            }

            val baseTextPrimary = if (textPrimaryHex != 0L) {
                Color(textPrimaryHex)
            } else if (isMonochrome) {
                if (effectiveDark) Color(0xFFF4F4F6L) else Color(0xFF111116L)
            } else if (effectiveDark) {
                lerp(Color(0xFFEAF0FA), bg.shiftHsl(+0.78f, maxSat = 0.18f), 0.35f)
            } else {
                lerp(Color(0xFF0F172A), bg.shiftHsl(-0.78f, maxSat = 0.25f), 0.22f)
            }

            val textSecondary = if (textPrimaryHex != 0L) {
                lerp(baseTextPrimary, bg, 0.34f)
            } else if (isMonochrome) {
                if (effectiveDark) Color(0xFFB4B6C2L) else Color(0xFF474954L)
            } else if (effectiveDark) {
                lerp(baseTextPrimary, bg.shiftHsl(+0.42f, maxSat = 0.22f), 0.52f)
            } else {
                lerp(baseTextPrimary, bg.shiftHsl(-0.36f, maxSat = 0.22f), 0.42f)
            }

            val textMuted = if (textPrimaryHex != 0L) {
                lerp(baseTextPrimary, bg, 0.56f)
            } else if (isMonochrome) {
                if (effectiveDark) Color(0xFF7D818EL) else Color(0xFF747684L)
            } else if (effectiveDark) {
                lerp(textSecondary, bg, 0.42f)
            } else {
                lerp(textSecondary, bg, 0.34f)
            }

            val resolvedGrid = if (gridHex == 0L) Color(deriveGridHexFromBg(bgHex)) else Color(gridHex)
            val infoColor = if (isMonochrome) {
                if (effectiveDark) Color(0xFFD4D4D8L) else Color(0xFF3F3F46L)
            } else {
                InfoBlue
            }
            val warningColor = if (isMonochrome) {
                if (effectiveDark) Color(0xFFE4E4E7L) else Color(0xFF27272AL)
            } else {
                WarnOrange
            }

            return DegenPalette(
                isDark = effectiveDark,
                isMonochrome = isMonochrome,
                bgVoid = bg,
                surface = surface,
                card = card,
                cardElevated = cardElevated,
                border = border,
                accent = accent,
                accentDim = accent.copy(alpha = if (effectiveDark) 0.16f else 0.14f),
                onAccent = onAccent,
                textPrimary = baseTextPrimary,
                textSecondary = textSecondary,
                textMuted = textMuted,
                gridLine = resolvedGrid,
                bull = bull,
                bear = bear,
                info = infoColor,
                onInfo = if (infoColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                warning = warningColor,
                onWarning = if (warningColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                onBull = onBull,
                onBear = onBear
            )
        }
    }
}
