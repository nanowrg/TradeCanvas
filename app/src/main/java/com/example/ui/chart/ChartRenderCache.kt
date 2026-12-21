package com.example.ui.chart

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.model.Timeframe
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Bounded per-Canvas draw cache for TextLayoutResult and formatted timestamps.
 * Eliminates Skia paragraph layout thrashing and SimpleDateFormat/Date allocations
 * during 60/120fps chart pan, pinch-zoom, fling, and live price updates.
 */
class ChartRenderCache(
    private val maxTextEntries: Int = 220,
    private val maxTimeEntries: Int = 512
) {
    private data class TextKey(
        val text: String,
        val colorValue: ULong,
        val fontSizeSp: Float,
        val bold: Boolean
    )

    private data class StyleKey(
        val baseIdentity: Int,
        val colorValue: ULong,
        val fontSizeSp: Float,
        val bold: Boolean
    )

    private data class GradientKey(
        val topColorValue: ULong,
        val bottomColorValue: ULong,
        val startYBits: Int,
        val endYBits: Int
    )

    private val gradientCache = object : LinkedHashMap<GradientKey, Brush>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<GradientKey, Brush>?): Boolean {
            return size > 24
        }
    }

    private val textLayoutCache = object : LinkedHashMap<TextKey, TextLayoutResult>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<TextKey, TextLayoutResult>?): Boolean {
            return size > maxTextEntries
        }
    }

    private val styleCache = HashMap<StyleKey, TextStyle>(32)

    private val dateCache1d = object : LinkedHashMap<Long, String>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, String>?): Boolean {
            return size > maxTimeEntries
        }
    }
    private val dateCacheHours = object : LinkedHashMap<Long, String>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, String>?): Boolean {
            return size > maxTimeEntries
        }
    }
    private val dateCacheIntraday = object : LinkedHashMap<Long, String>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, String>?): Boolean {
            return size > maxTimeEntries
        }
    }

    private val reusableDate = Date()

    fun measure(
        textMeasurer: TextMeasurer,
        text: String,
        baseStyle: TextStyle,
        colorOverride: Color = baseStyle.color,
        fontSizeSpOverride: Float = baseStyle.fontSize.value,
        boldOverride: Boolean = (baseStyle.fontWeight == FontWeight.Bold)
    ): TextLayoutResult {
        val key = TextKey(
            text = text,
            colorValue = colorOverride.value,
            fontSizeSp = fontSizeSpOverride,
            bold = boldOverride
        )
        textLayoutCache[key]?.let { return it }

        val resolvedStyle = resolveStyle(baseStyle, colorOverride, fontSizeSpOverride, boldOverride)
        val layout = textMeasurer.measure(text, resolvedStyle)
        textLayoutCache[key] = layout
        return layout
    }

    private fun resolveStyle(
        baseStyle: TextStyle,
        colorOverride: Color,
        fontSizeSpOverride: Float,
        boldOverride: Boolean
    ): TextStyle {
        val baseId = System.identityHashCode(baseStyle)
        val sKey = StyleKey(baseId, colorOverride.value, fontSizeSpOverride, boldOverride)
        styleCache[sKey]?.let { return it }

        val needsCopy = colorOverride != baseStyle.color ||
            fontSizeSpOverride != baseStyle.fontSize.value ||
            boldOverride != (baseStyle.fontWeight == FontWeight.Bold)

        val style = if (!needsCopy) {
            baseStyle
        } else {
            baseStyle.copy(
                color = colorOverride,
                fontSize = fontSizeSpOverride.sp,
                fontWeight = if (boldOverride) FontWeight.Bold else (baseStyle.fontWeight ?: FontWeight.Normal)
            )
        }
        if (styleCache.size > 64) {
            styleCache.clear()
        }
        styleCache[sKey] = style
        return style
    }

    fun formatTimestamp(
        openTimeMs: Long,
        timeframe: Timeframe,
        sdf1d: SimpleDateFormat,
        sdfHours: SimpleDateFormat,
        sdfIntraday: SimpleDateFormat
    ): String = formatTimestamp(openTimeMs, timeframe.ms, sdf1d, sdfHours, sdfIntraday)

    fun formatTimestamp(
        openTimeMs: Long,
        timeframeMs: Long,
        sdf1d: SimpleDateFormat,
        sdfHours: SimpleDateFormat,
        sdfIntraday: SimpleDateFormat
    ): String {
        val (map, fmt) = when {
            timeframeMs >= Timeframe.D1.ms -> dateCache1d to sdf1d
            timeframeMs >= Timeframe.H1.ms -> dateCacheHours to sdfHours
            else -> dateCacheIntraday to sdfIntraday
        }
        map[openTimeMs]?.let { return it }
        reusableDate.time = openTimeMs
        val formatted = fmt.format(reusableDate)
        map[openTimeMs] = formatted
        return formatted
    }

    fun verticalGradient(
        topColor: Color,
        bottomColor: Color,
        startY: Float,
        endY: Float
    ): Brush {
        val key = GradientKey(
            topColorValue = topColor.value,
            bottomColorValue = bottomColor.value,
            startYBits = startY.toRawBits(),
            endYBits = endY.toRawBits()
        )
        gradientCache[key]?.let { return it }
        return Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = startY,
            endY = endY
        ).also { gradientCache[key] = it }
    }

    fun clear() {
        gradientCache.clear()
        textLayoutCache.clear()
        styleCache.clear()
        dateCache1d.clear()
        dateCacheHours.clear()
        dateCacheIntraday.clear()
    }
}
