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
        ThemePresetSpec(
            id = "MONOCHROME",
            labelEs = "Monocromático Oscuro",
            labelEn = "Monochrome Dark",
            isDark = true,
            accentHex = 0xFFF4F4F6L,
            bgHex = 0xFF0A0A0CL,
            surfaceHex = 0xFF131317L,
            gridHex = 0xFF1D1D24L,
            bullHex = 0xFFF4F4F6L,
            bearHex = 0xFF7D818EL,
            category = ThemePresetCategory.MINIMAL
        ),
        ThemePresetSpec(
            id = "MONOCHROME_LIGHT",
            labelEs = "Monocromático Claro",
            labelEn = "Monochrome Light",
            isDark = false,
            accentHex = 0xFF18181BL,
            bgHex = 0xFFF4F4F6L,
            surfaceHex = 0xFFFFFFFFL,
            gridHex = 0xFFE2E2E8L,
            bullHex = 0xFF18181BL,
            bearHex = 0xFF71717AL,
            category = ThemePresetCategory.MINIMAL
        )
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

data class SavedCustomPalette(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val accentHex: Long,
    val bgHex: Long,
    val surfaceHex: Long,
    val gridHex: Long,
    val bullHex: Long,
    val bearHex: Long,
    val textHex: Long = 0L
)

object SavedCustomPaletteCodec {
    fun decode(json: String): List<SavedCustomPalette> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    add(
                        SavedCustomPalette(
                            id = id,
                            name = name,
                            isDark = obj.optBoolean("isDark", true),
                            accentHex = obj.optLong("accentHex", 0xFFF4F4F6L),
                            bgHex = obj.optLong("bgHex", 0xFF0A0A0CL),
                            surfaceHex = obj.optLong("surfaceHex", 0xFF131317L),
                            gridHex = obj.optLong("gridHex", 0xFF1D1D24L),
                            bullHex = obj.optLong("bullHex", 0xFF00E676L),
                            bearHex = obj.optLong("bearHex", 0xFFFF3B69L),
                            textHex = obj.optLong("textHex", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encode(palettes: List<SavedCustomPalette>): String {
        val arr = org.json.JSONArray()
        palettes.forEach { p ->
            arr.put(
                org.json.JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("isDark", p.isDark)
                    .put("accentHex", p.accentHex)
                    .put("bgHex", p.bgHex)
                    .put("surfaceHex", p.surfaceHex)
                    .put("gridHex", p.gridHex)
                    .put("bullHex", p.bullHex)
                    .put("bearHex", p.bearHex)
                    .put("textHex", p.textHex)
            )
        }
        return arr.toString()
    }
}

