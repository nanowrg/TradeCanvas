package com.example

import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistGroupEntity
import com.example.data.local.WatchlistGroupItemEntity
import com.example.data.network.MarketDataRepository
import com.example.model.Candle
import com.example.model.Timeframe
import com.example.model.allKnownTimeframeSpecs
import com.example.model.parseCustomTimeframe
import com.example.model.resolveTimeframeSpec
import com.example.ui.components.buildWatchlistCarouselGroups
import com.example.ui.components.buildWatchlistCarouselItems
import com.example.ui.components.computeCarouselStepIndex
import com.example.ui.components.computeCenteredCarouselStepIndex
import com.example.ui.components.computeEdgeAwareStepPx
import com.example.util.CompatTime
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalOverhaulVerificationTest {

    @Test
    fun parseCustomTimeframe_validatesNormalizesAndRejectsInvalidValues() {
        val m7 = parseCustomTimeframe("7m")
        assertNotNull(m7)
        assertEquals("7m", m7!!.code)
        assertEquals(7, m7.minutes)
        assertEquals(7L * 60_000L, m7.ms)
        assertTrue(m7.isCustom)

        val h3 = parseCustomTimeframe(" 3H ")
        assertNotNull(h3)
        assertEquals("3h", h3!!.code)
        assertEquals("3h", h3.label)
        assertEquals(180, h3.minutes)
        assertTrue(h3.isCustom)

        val d2 = parseCustomTimeframe("2d")
        assertNotNull(d2)
        assertEquals("2d", d2!!.code)
        assertEquals("2D", d2.label)
        assertEquals(2880, d2.minutes)
        assertTrue(d2.isCustom)

        // Built-in timeframe resolves to non-custom spec
        val builtIn15m = parseCustomTimeframe("15m")
        assertNotNull(builtIn15m)
        assertFalse(builtIn15m!!.isCustom)

        assertNull(parseCustomTimeframe(""))
        assertNull(parseCustomTimeframe("0m"))
        assertNull(parseCustomTimeframe("9999m"))
        assertNull(parseCustomTimeframe("10y"))
        assertNull(parseCustomTimeframe("abc"))
    }

    @Test
    fun allKnownTimeframeSpecs_mergesAndSortsBuiltInAndCustomTimeframes() {
        val specs = allKnownTimeframeSpecs(listOf("7m", "15m", "3h", "7m", "bad"))
        val codes = specs.map { it.code }
        assertTrue(codes.contains("7m"))
        assertTrue(codes.contains("3h"))
        assertEquals(1, codes.count { it == "7m" })
        assertEquals(1, codes.count { it == "15m" })
        assertEquals(specs.map { it.minutes }.sorted(), specs.map { it.minutes })
        assertEquals("7m", resolveTimeframeSpec("7m").code)
        assertEquals(Timeframe.M5.code, resolveTimeframeSpec("invalid").code)
    }

    @Test
    fun resampleCandles_aggregatesOhlcvForCustomInterval() {
        val baseMs = 60_000L
        val targetMs = 3L * 60_000L
        val t0 = 1_700_000_040_000L - (1_700_000_040_000L % targetMs)
        val input = listOf(
            Candle(t0, 100.0, 105.0, 99.0, 103.0, 10.0, true),
            Candle(t0 + baseMs, 103.0, 109.0, 101.0, 104.0, 20.0, true),
            Candle(t0 + 2 * baseMs, 104.0, 106.0, 97.0, 98.0, 15.0, true)
        )

        val out = MarketDataRepository.resampleCandles(
            baseCandles = input,
            targetMs = targetMs,
            baseMs = baseMs,
            nowMs = t0 + targetMs + 1_000L
        )
        assertEquals(1, out.size)
        val bar = out.first()
        assertEquals(t0, bar.openTimeMs)
        assertEquals(100.0, bar.open, 1e-6)
        assertEquals(109.0, bar.high, 1e-6)
        assertEquals(97.0, bar.low, 1e-6)
        assertEquals(98.0, bar.close, 1e-6)
        assertEquals(45.0, bar.volume, 1e-6)
        assertTrue(bar.isConfirmed)
    }

    @Test
    fun buildWatchlistCarouselItems_returnsOnlyActiveGroupInCategoryOrder() {
        val groups = listOf(
            WatchlistGroupEntity("favs", "Favoritos", 0xFF00E676L, 0, 1L),
            WatchlistGroupEntity("other", "Otros", 0xFF2962FFL, 1, 2L)
        )
        val watchlist = listOf(
            WatchlistEntity("BITGET_FUTURES", "BTCUSDT", "BTC/USDT", "BTC", "CRYPTO", "UTC", 0.1, true, 0),
            WatchlistEntity("INDICES", "^GSPC", "SPX500", "SPX", "INDEX", "America/New_York", 0.25, false, 1),
            WatchlistEntity("BITGET_FUTURES", "ETHUSDT", "ETH/USDT", "ETH", "CRYPTO", "UTC", 0.01, false, 2),
            WatchlistEntity("BINANCE_SPOT", "BNBUSDT", "BNB/USDT", "BNB", "CRYPTO", "UTC", 0.01, true, 3),
            WatchlistEntity("BYBIT_LINEAR", "SOLUSDT", "SOL/USDT", "SOL", "CRYPTO", "UTC", 0.01, true, 4)
        )
        val items = listOf(
            // Active group: categories interleaved by sortOrder — helper must group by category appearance order
            WatchlistGroupItemEntity("favs", "BITGET_FUTURES", "BTCUSDT", 0, sectionName = "BITGET FUT"),
            WatchlistGroupItemEntity("favs", "INDICES", "^GSPC", 1, sectionName = "INDICES"),
            WatchlistGroupItemEntity("favs", "BITGET_FUTURES", "ETHUSDT", 2, sectionName = "BITGET FUT"),
            WatchlistGroupItemEntity("favs", "BINANCE_SPOT", "HYPEUSDT", 3, sectionName = "SPOT"),
            // Other group item must NOT leak in
            WatchlistGroupItemEntity("other", "BYBIT_LINEAR", "SOLUSDT", 0, sectionName = "BYBIT")
        )

        val result = buildWatchlistCarouselItems(watchlist, groups, items, "favs")
        assertEquals(
            listOf("BTCUSDT", "ETHUSDT", "^GSPC", "HYPEUSDT"),
            result.map { it.symbol }
        )
        // Missing metadata falls back cleanly
        assertEquals("HYPE/USDT", result.last().displayName)
        // Outside favorites (BNBUSDT, SOLUSDT) must NOT appear
        assertFalse(result.any { it.symbol == "BNBUSDT" || it.symbol == "SOLUSDT" })

        // Empty active group returns empty list (no fallback leakage from global favorites)
        val emptyResult = buildWatchlistCarouselItems(watchlist, groups + WatchlistGroupEntity("empty", "Vacia", 0L, 2, 3L), items, "empty")
        assertTrue(emptyResult.isEmpty())
    }

    @Test
    fun alignBucketStartMs_alignsWeeklyCandlesToMondayUtc() {
        val dayMs = 86_400_000L
        val weekMs = 7L * dayMs
        // 1970-01-05T00:00:00Z was the first Monday after epoch (day 4).
        val firstMondayMs = 4L * dayMs
        val wednesdayMs = firstMondayMs + 2L * dayMs + 12L * 3_600_000L
        assertEquals(firstMondayMs, MarketDataRepository.alignBucketStartMs(wednesdayMs, weekMs))
        assertEquals(firstMondayMs, MarketDataRepository.alignBucketStartMs(firstMondayMs, weekMs))
        assertEquals(firstMondayMs - weekMs, MarketDataRepository.alignBucketStartMs(firstMondayMs - 1L, weekMs))
    }

    @Test
    fun resampleCandles_15mTo30mDeduplicatesAndFiltersInvalidBars() {
        val m15 = Timeframe.M15.ms
        val m30 = Timeframe.M30.ms
        val t0 = 1_700_000_000_000L - (1_700_000_000_000L % m30)
        val input = listOf(
            Candle(t0, 100.0, 108.0, 99.0, 105.0, 10.0, true),
            // Duplicate openTimeMs should replace, NOT double-count volume
            Candle(t0, 100.0, 110.0, 98.0, 106.0, 12.0, true),
            // Invalid NaN / non-positive bar must be dropped
            Candle(t0 + m15, Double.NaN, 120.0, 90.0, 115.0, 50.0, true),
            Candle(t0 + m15, -5.0, 120.0, 90.0, 115.0, 50.0, true),
            Candle(t0 + m15, 106.0, 112.0, 104.0, 111.0, 8.0, true)
        )
        val out = MarketDataRepository.resampleCandles(input, m30, m15, nowMs = t0 + m30 + 1000L)
        assertEquals(1, out.size)
        val bar = out.first()
        assertEquals(t0, bar.openTimeMs)
        assertEquals(100.0, bar.open, 1e-6)
        assertEquals(112.0, bar.high, 1e-6)
        assertEquals(98.0, bar.low, 1e-6)
        assertEquals(111.0, bar.close, 1e-6)
        assertEquals(20.0, bar.volume, 1e-6)
        assertTrue(bar.isConfirmed)
    }

    @Test
    fun isSeriesConsistentWithTimeframe_detectsPoisonedCachesAndHealsOnMerge() {
        val m15 = Timeframe.M15.ms
        val m30 = Timeframe.M30.ms
        val h1 = Timeframe.H1.ms
        val t0 = 1_700_000_000_000L - (1_700_000_000_000L % h1)

        val bars15m = (0 until 10).map { i ->
            Candle(t0 + i * m15, 100.0, 101.0, 99.0, 100.5, 5.0, true)
        }
        val bars30m = (0 until 10).map { i ->
            Candle(t0 + (i + 5) * m30, 100.0, 102.0, 98.0, 101.0, 9.0, true)
        }
        val bars1h = (0 until 10).map { i ->
            Candle(t0 + i * h1, 100.0, 103.0, 97.0, 102.0, 15.0, true)
        }

        assertFalse(MarketDataRepository.isSeriesConsistentWithTimeframe(bars15m, m30))
        assertFalse(MarketDataRepository.isSeriesConsistentWithTimeframe(bars1h, m30))
        assertTrue(MarketDataRepository.isSeriesConsistentWithTimeframe(bars30m, m30))

        // Merging poisoned 15m cache with fresh 30m must drop the poisoned cache completely
        val healed = MarketDataRepository.mergeWithValidOlderCache(bars15m, bars30m, m30)
        assertEquals(bars30m.map { it.openTimeMs }, healed.map { it.openTimeMs })

        // Merging valid older 30m bars with newer 30m bars preserves strictly older bars
        val older30m = (0 until 5).map { i ->
            Candle(t0 + i * m30, 99.0, 100.0, 98.0, 99.5, 4.0, true)
        }
        val combined = MarketDataRepository.mergeWithValidOlderCache(older30m, bars30m, m30)
        assertEquals(15, combined.size)
    }

    @Test
    fun formatTimeZoneLabels_formatsOffsetsAndReadableDisplay() {
        val sampleWinterMs = 1_736_942_400_000L // 2025-01-15T12:00:00Z (no DST)

        val utc = TimeZone.getTimeZone("UTC")
        assertEquals("UTC", CompatTime.formatUtcOffsetLabel(utc, sampleWinterMs))
        assertEquals("UTC", CompatTime.formatDeviceTimeZoneDisplay(utc, sampleWinterMs))

        val la = TimeZone.getTimeZone("America/Los_Angeles")
        assertEquals("UTC-8", CompatTime.formatUtcOffsetLabel(la, sampleWinterMs))
        assertEquals(
            "UTC-8 · America/Los Angeles",
            CompatTime.formatDeviceTimeZoneDisplay(la, sampleWinterMs)
        )

        val madrid = TimeZone.getTimeZone("Europe/Madrid")
        assertEquals("UTC+1", CompatTime.formatUtcOffsetLabel(madrid, sampleWinterMs))
        assertEquals(
            "UTC+1 · Europe/Madrid",
            CompatTime.formatDeviceTimeZoneDisplay(madrid, sampleWinterMs)
        )

        val india = TimeZone.getTimeZone("Asia/Kolkata")
        assertEquals("UTC+5:30", CompatTime.formatUtcOffsetLabel(india, sampleWinterMs))
        assertEquals(
            "UTC+5:30 · Asia/Kolkata",
            CompatTime.formatDeviceTimeZoneDisplay(india, sampleWinterMs)
        )
    }

    @Test
    fun buildWatchlistCarouselGroups_sortsGroupsCountsItemsAndBuildsPreviews() {
        val groups = listOf(
            WatchlistGroupEntity("g2", "Indices", 0xFF2962FFL, 2, 2L),
            WatchlistGroupEntity("g1", "Cripto", 0xFF00E676L, 0, 1L),
            WatchlistGroupEntity("g3", "Vacia", 0xFFFF9800L, 1, 3L)
        )
        val watchlist = listOf(
            WatchlistEntity("BITGET_FUTURES", "BTCUSDT", "BTC/USDT", "BTC", "CRYPTO", "UTC", 0.1, true, 0),
            WatchlistEntity("BITGET_FUTURES", "ETHUSDT", "ETH/USDT", "ETH", "CRYPTO", "UTC", 0.01, true, 1),
            WatchlistEntity("INDICES", "^GSPC", "SPX500", "SPX", "INDEX", "America/New_York", 0.25, false, 2)
        )
        val items = listOf(
            WatchlistGroupItemEntity("g1", "BITGET_FUTURES", "ETHUSDT", 1, sectionName = "FUT"),
            WatchlistGroupItemEntity("g1", "BITGET_FUTURES", "BTCUSDT", 0, sectionName = "FUT"),
            WatchlistGroupItemEntity("g2", "INDICES", "^GSPC", 0, sectionName = "IDX")
        )

        val previews = buildWatchlistCarouselGroups(watchlist, groups, items)
        assertEquals(listOf("g1", "g3", "g2"), previews.map { it.group.id })
        assertEquals(2, previews[0].itemCount)
        assertEquals("BTC · ETH", previews[0].previewSymbols)
        assertEquals(0, previews[1].itemCount)
        assertEquals("", previews[1].previewSymbols)
        assertEquals(1, previews[2].itemCount)
        assertEquals("SPX500", previews[2].previewSymbols)
    }

    @Test
    fun computeCarouselStepIndex_advancesSmoothlyWithHysteresisAndClamping() {
        val step = 28f
        // Small jitter doesn't accidentally jump
        assertEquals(1, computeCarouselStepIndex(startIdx = 1, currentIdx = 1, deltaPx = 12f, stepPx = step, lastIndex = 4))
        // Short deliberate nudge (> 0.62 * step) advances to next item
        assertEquals(2, computeCarouselStepIndex(startIdx = 1, currentIdx = 1, deltaPx = 18f, stepPx = step, lastIndex = 4))
        // Slight thumb wobble back toward boundary stays locked on item 2 (no flicker)
        assertEquals(2, computeCarouselStepIndex(startIdx = 1, currentIdx = 2, deltaPx = 14f, stepPx = step, lastIndex = 4))
        // Backward nudge moves left/up symmetrically
        assertEquals(0, computeCarouselStepIndex(startIdx = 1, currentIdx = 1, deltaPx = -18f, stepPx = step, lastIndex = 4))
        // Clamped cleanly to bounds
        assertEquals(4, computeCarouselStepIndex(startIdx = 1, currentIdx = 2, deltaPx = 200f, stepPx = step, lastIndex = 4))
        assertEquals(0, computeCarouselStepIndex(startIdx = 1, currentIdx = 1, deltaPx = -200f, stepPx = step, lastIndex = 4))
    }

    @Test
    fun computeCenteredCarouselStepIndex_reachesLeftmostItemNearScreenEdge() {
        // Simulates thumb landing near the left bezel on US100 (index 3 of 0..5)
        // with only 42px of left drag room vs 300px on the right.
        val leftStep = computeEdgeAwareStepPx(
            baseStepPx = 28f,
            availablePx = 42f,
            stepsRemaining = 3,
            minStepPx = 8f
        )
        assertEquals(14f, leftStep, 0.01f)

        val rightStep = computeEdgeAwareStepPx(
            baseStepPx = 28f,
            availablePx = 300f,
            stepsRemaining = 2,
            minStepPx = 8f
        )
        assertEquals(28f, rightStep, 0.01f)

        // Dragging all the way to the left edge (-42px) reaches index 0 cleanly.
        assertEquals(
            0,
            computeCenteredCarouselStepIndex(
                startIdx = 3,
                currentIdx = 1,
                deltaPx = -42f,
                baseStepPx = 28f,
                lastIndex = 5,
                availableLeftPx = 42f,
                availableRightPx = 300f,
                minStepPx = 8f
            )
        )
        // Dragging right still uses the normal comfortable step (28px -> 1 item).
        assertEquals(
            4,
            computeCenteredCarouselStepIndex(
                startIdx = 3,
                currentIdx = 3,
                deltaPx = 28f,
                baseStepPx = 28f,
                lastIndex = 5,
                availableLeftPx = 42f,
                availableRightPx = 300f,
                minStepPx = 8f
            )
        )
        // Respects minStepPx floor for very long lists so scrubbing never turns erratic.
        val clampedStep = computeEdgeAwareStepPx(
            baseStepPx = 28f,
            availablePx = 40f,
            stepsRemaining = 20,
            minStepPx = 8f
        )
        assertEquals(8f, clampedStep, 0.01f)
    }
}
