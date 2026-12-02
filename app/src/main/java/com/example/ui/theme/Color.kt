package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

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
    val bearHex: Long = 0xFFFF3B69L
)

object DegenThemePresets {
    val presets: List<ThemePresetSpec> = listOf(
        ThemePresetSpec("NORD_NEON", "Nord Neon", "Nord Neon", true, 0xFFCCFF00L, 0xFF131722L, 0xFF1E222DL, 0xFF1B202EL, 0xFF00E676L, 0xFFFF3B69L),
        ThemePresetSpec("TRADINGVIEW_PRO", "TV Clásico", "TV Classic", true, 0xFF2962FFL, 0xFF131722L, 0xFF1E222DL, 0xFF1C212EL, 0xFF089981L, 0xFFF23645L),
        ThemePresetSpec("AMOLED_LIME", "AMOLED Negro", "AMOLED Black", true, 0xFF00E676L, 0xFF05070BL, 0xFF10131BL, 0xFF161B26L, 0xFF00E676L, 0xFFFF4D6DL),
        ThemePresetSpec("OCEAN_SLATE", "Océano Pro", "Ocean Slate", true, 0xFF38BDF8L, 0xFF0F172AL, 0xFF1E293BL, 0xFF1E293BL, 0xFF22D3EEL, 0xFFFB7185L),
        ThemePresetSpec("CYBER_VIOLET", "Cyber Violet", "Cyber Violet", true, 0xFFA855F7L, 0xFF141122L, 0xFF1F1B33L, 0xFF262040L, 0xFF34D399L, 0xFFF43F5EL),
        ThemePresetSpec("MIDNIGHT_GOLD", "Oro Nocturno", "Midnight Gold", true, 0xFFFACC15L, 0xFF0B0E14L, 0xFF151A24L, 0xFF1E2533L, 0xFF10B981L, 0xFFEF4444L),
        ThemePresetSpec("MATRIX_TERMINAL", "Terminal Matrix", "Matrix Term", true, 0xFF22C55EL, 0xFF060C08L, 0xFF0E1712L, 0xFF16241BL, 0xFF4ADE80L, 0xFFF97316L),
        ThemePresetSpec("AMBER_DESK", "Mesa Ámbar", "Amber Desk", true, 0xFFFF9800L, 0xFF16120EL, 0xFF211B16L, 0xFF2B231CL, 0xFF26A69AL, 0xFFEF5350L),
        ThemePresetSpec("EMERALD_DARK", "Esmeralda", "Emerald Dark", true, 0xFF10B981L, 0xFF071312L, 0xFF0F211FL, 0xFF172F2CL, 0xFF34D399L, 0xFFFB7185L),
        ThemePresetSpec("CRIMSON_DARK", "Carmesí Desk", "Crimson Desk", true, 0xFFFF3B69L, 0xFF150D12L, 0xFF21161DL, 0xFF2B1C26L, 0xFF2DD4BFL, 0xFFFF3B69L),
        ThemePresetSpec("DAYLIGHT", "Claro Pro", "Daylight Pro", false, 0xFF2962FFL, 0xFFF4F6FAL, 0xFFFFFFFFL, 0xFFE2E8F0L, 0xFF089981L, 0xFFF23645L),
        ThemePresetSpec("PAPER_LIGHT", "Papel Suave", "Soft Paper", false, 0xFF059669L, 0xFFF8FAFCL, 0xFFFFFFFFL, 0xFFE5E7EBL, 0xFF10B981L, 0xFFE11D48L)
    )

    val accentSwatches: List<Long> = listOf(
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

data class DegenPalette(
    val isDark: Boolean,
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
    val bear: Color
) {
    companion object {
        fun fromConfig(
            isDarkMode: Boolean,
            accentHex: Long,
            bgHex: Long,
            surfaceHex: Long,
            gridHex: Long,
            bullHex: Long,
            bearHex: Long
        ): DegenPalette {
            val bg = Color(bgHex)
            val effectiveDark = if (bg.luminance() > 0.55f) false else if (bg.luminance() < 0.25f) true else isDarkMode
            val accent = Color(accentHex)
            val onAccent = if (accent.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
            val surface = Color(surfaceHex)
            return if (effectiveDark) {
                DegenPalette(
                    isDark = true,
                    bgVoid = bg,
                    surface = surface,
                    card = Color(0xFF252A38),
                    cardElevated = Color(0xFF2D3344),
                    border = Color(0xFF333A4D),
                    accent = accent,
                    accentDim = accent.copy(alpha = 0.20f),
                    onAccent = onAccent,
                    textPrimary = Color(0xFFE8ECF4),
                    textSecondary = Color(0xFF9BA4B8),
                    textMuted = Color(0xFF6B7488),
                    gridLine = Color(gridHex),
                    bull = Color(bullHex),
                    bear = Color(bearHex)
                )
            } else {
                DegenPalette(
                    isDark = false,
                    bgVoid = bg,
                    surface = surface,
                    card = Color(0xFFE9EEF5),
                    cardElevated = Color(0xFFDCE4EF),
                    border = Color(0xFFCBD5E1),
                    accent = accent,
                    accentDim = accent.copy(alpha = 0.16f),
                    onAccent = onAccent,
                    textPrimary = Color(0xFF0F172A),
                    textSecondary = Color(0xFF475569),
                    textMuted = Color(0xFF64748B),
                    gridLine = Color(gridHex),
                    bull = Color(bullHex),
                    bear = Color(bearHex)
                )
            }
        }
    }
}
