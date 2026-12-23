package com.example.engine.pine

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

object PineTechnicalLib {

    fun sma(series: DoubleArray, length: Int): DoubleArray {
        val n = series.size
        val out = DoubleArray(n) { Double.NaN }
        if (length <= 0 || n == 0) return out
        var sum = 0.0
        var validCount = 0
        for (i in 0 until n) {
            val v = series[i]
            if (!v.isNaN()) {
                sum += v
                validCount++
            }
            if (i >= length) {
                val old = series[i - length]
                if (!old.isNaN()) {
                    sum -= old
                    validCount--
                }
            }
            if (i >= length - 1 && validCount == length) {
                out[i] = sum / length
            }
        }
        return out
    }

    fun ema(series: DoubleArray, length: Int): DoubleArray {
        val n = series.size
        val out = DoubleArray(n) { Double.NaN }
        if (length <= 0 || n == 0) return out
        val alpha = 2.0 / (length + 1.0)
        var sum = 0.0
        var count = 0
        var prevEma = Double.NaN
        for (i in 0 until n) {
            val v = series[i]
            if (v.isNaN()) continue
            if (prevEma.isNaN()) {
                sum += v
                count++
                if (count == length) {
                    prevEma = sum / length
                    out[i] = prevEma
                }
            } else {
                prevEma = alpha * v + (1.0 - alpha) * prevEma
                out[i] = prevEma
            }
        }
        return out
    }

    fun rma(series: DoubleArray, length: Int): DoubleArray {
        val n = series.size
        val out = DoubleArray(n) { Double.NaN }
        if (length <= 0 || n == 0) return out
        val alpha = 1.0 / length.toDouble()
        var sum = 0.0
        var count = 0
        var prev = Double.NaN
        for (i in 0 until n) {
            val v = series[i]
            if (v.isNaN()) continue
            if (prev.isNaN()) {
                sum += v
                count++
                if (count == length) {
                    prev = sum / length
                    out[i] = prev
                }
            } else {
                prev = alpha * v + (1.0 - alpha) * prev
                out[i] = prev
            }
        }
        return out
    }

    fun wma(series: DoubleArray, length: Int): DoubleArray {
        val n = series.size
        val out = DoubleArray(n) { Double.NaN }
        if (length <= 0 || n == 0) return out
        val denom = length * (length + 1) / 2.0
        for (i in (length - 1) until n) {
            var num = 0.0
            var valid = true
            for (k in 0 until length) {
                val v = series[i - k]
                if (v.isNaN()) {
                    valid = false
                    break
                }
                num += v * (length - k)
            }
            if (valid) out[i] = num / denom
        }
        return out
    }

    fun hma(series: DoubleArray, length: Int): DoubleArray {
        val len = length.coerceAtLeast(2)
        val half = wma(series, (len / 2).coerceAtLeast(1))
        val full = wma(series, len)
        for (i in series.indices) {
            val h = half[i]
            val f = full[i]
            half[i] = if (h.isNaN() || f.isNaN()) Double.NaN else 2.0 * h - f
        }
        return wma(half, sqrt(len.toDouble()).roundToInt().coerceAtLeast(1))
    }

    private fun computeRsiValue(g: Double, l: Double): Double = when {
        l == 0.0 -> 100.0
        g == 0.0 -> 0.0
        else -> {
            val rs = g / l
            100.0 - (100.0 / (1.0 + rs))
        }
    }

    fun rsi(close: DoubleArray, length: Int): DoubleArray {
        val n = close.size
        val out = DoubleArray(n)
        out.fill(Double.NaN)
        if (length <= 0 || n <= length) return out

        val alpha = 1.0 / length.toDouble()
        val oneMinusAlpha = 1.0 - alpha
        var gainSum = 0.0
        var lossSum = 0.0
        var count = 0
        var avgGain = Double.NaN
        var avgLoss = Double.NaN

        for (i in 1 until n) {
            val diff = close[i] - close[i - 1]
            if (diff.isNaN()) continue
            val g = if (diff > 0.0) diff else 0.0
            val l = if (diff < 0.0) -diff else 0.0
            if (avgGain.isNaN()) {
                gainSum += g
                lossSum += l
                count++
                if (count == length) {
                    avgGain = gainSum / length
                    avgLoss = lossSum / length
                    out[i] = computeRsiValue(avgGain, avgLoss)
                }
            } else {
                avgGain = alpha * g + oneMinusAlpha * avgGain
                avgLoss = alpha * l + oneMinusAlpha * avgLoss
                out[i] = computeRsiValue(avgGain, avgLoss)
            }
        }
        return out
    }

    fun atr(high: DoubleArray, low: DoubleArray, close: DoubleArray, length: Int): DoubleArray {
        val n = close.size
        val out = DoubleArray(n)
        out.fill(Double.NaN)
        if (length <= 0 || n == 0) return out

        val alpha = 1.0 / length.toDouble()
        val oneMinusAlpha = 1.0 - alpha
        var sum = 0.0
        var count = 0
        var prev = Double.NaN
        for (i in 0 until n) {
            val tr = if (i == 0) {
                high[i] - low[i]
            } else {
                val hl = high[i] - low[i]
                val hc = abs(high[i] - close[i - 1])
                val lc = abs(low[i] - close[i - 1])
                max(hl, max(hc, lc))
            }
            if (tr.isNaN()) continue
            if (prev.isNaN()) {
                sum += tr
                count++
                if (count == length) {
                    prev = sum / length
                    out[i] = prev
                }
            } else {
                prev = alpha * tr + oneMinusAlpha * prev
                out[i] = prev
            }
        }
        return out
    }

    fun macd(
        series: DoubleArray,
        fastLen: Int = 12,
        slowLen: Int = 26,
        signalLen: Int = 9
    ): Triple<DoubleArray, DoubleArray, DoubleArray> {
        val n = series.size
        val macdLine = ema(series, fastLen)
        val slow = ema(series, slowLen)
        for (i in 0 until n) {
            val f = macdLine[i]
            val s = slow[i]
            macdLine[i] = if (f.isNaN() || s.isNaN()) Double.NaN else f - s
        }
        val signalLine = ema(macdLine, signalLen)
        val hist = DoubleArray(n)
        for (i in 0 until n) {
            val m = macdLine[i]
            val sig = signalLine[i]
            hist[i] = if (m.isNaN() || sig.isNaN()) Double.NaN else m - sig
        }
        return Triple(macdLine, signalLine, hist)
    }

    fun bollingerBands(
        series: DoubleArray,
        length: Int = 20,
        mult: Double = 2.0
    ): Triple<DoubleArray, DoubleArray, DoubleArray> {
        val n = series.size
        val basis = sma(series, length)
        val dev = stdev(series, length)
        val upper = DoubleArray(n)
        val lower = DoubleArray(n)
        for (i in 0 until n) {
            val b = basis[i]
            val d = dev[i]
            if (b.isNaN() || d.isNaN()) {
                upper[i] = Double.NaN
                lower[i] = Double.NaN
            } else {
                val offset = mult * d
                upper[i] = b + offset
                lower[i] = b - offset
            }
        }
        return Triple(basis, upper, lower)
    }

    fun keltnerChannels(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        length: Int = 20,
        mult: Double = 1.5
    ): Triple<DoubleArray, DoubleArray, DoubleArray> {
        val n = close.size
        val basis = ema(close, length)
        val range = atr(high, low, close, length)
        val upper = DoubleArray(n) { i ->
            if (basis[i].isNaN() || range[i].isNaN()) Double.NaN else basis[i] + mult * range[i]
        }
        val lower = DoubleArray(n) { i ->
            if (basis[i].isNaN() || range[i].isNaN()) Double.NaN else basis[i] - mult * range[i]
        }
        return Triple(basis, upper, lower)
    }

    fun donchianChannels(
        high: DoubleArray,
        low: DoubleArray,
        length: Int = 20
    ): Triple<DoubleArray, DoubleArray, DoubleArray> {
        val n = high.size
        val upper = highest(high, length)
        val lower = lowest(low, length)
        val mid = DoubleArray(n) { i ->
            if (upper[i].isNaN() || lower[i].isNaN()) Double.NaN else (upper[i] + lower[i]) / 2.0
        }
        return Triple(mid, upper, lower)
    }

    fun supertrend(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        factor: Double = 3.0,
        atrPeriod: Int = 10
    ): Pair<DoubleArray, DoubleArray> {
        val n = close.size
        val st = DoubleArray(n) { Double.NaN }
        val dir = DoubleArray(n) { 1.0 }
        if (n == 0) return st to dir
        val atrVals = atr(high, low, close, atrPeriod)
        var upperBand = Double.NaN
        var lowerBand = Double.NaN
        var prevDir = 1.0
        for (i in 0 until n) {
            val a = atrVals[i]
            if (a.isNaN()) continue
            val hl2 = (high[i] + low[i]) / 2.0
            val basicUpper = hl2 + factor * a
            val basicLower = hl2 - factor * a
            upperBand = if (upperBand.isNaN() || basicUpper < upperBand || (i > 0 && close[i - 1] > upperBand)) {
                basicUpper
            } else upperBand
            lowerBand = if (lowerBand.isNaN() || basicLower > lowerBand || (i > 0 && close[i - 1] < lowerBand)) {
                basicLower
            } else lowerBand

            val nextDir = when {
                prevDir == 1.0 && close[i] > upperBand -> -1.0
                prevDir == -1.0 && close[i] < lowerBand -> 1.0
                else -> prevDir
            }
            prevDir = nextDir
            dir[i] = nextDir
            st[i] = if (nextDir < 0.0) lowerBand else upperBand
        }
        return st to dir
    }

    fun psar(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        start: Double = 0.02,
        inc: Double = 0.02,
        maxStep: Double = 0.2
    ): DoubleArray {
        val n = close.size
        val out = DoubleArray(n) { Double.NaN }
        if (n < 2) return out
        var isUp = close[1] >= close[0]
        var sar = if (isUp) low[0] else high[0]
        var ep = if (isUp) high[1] else low[1]
        var af = start
        out[0] = sar
        for (i in 1 until n) {
            sar += af * (ep - sar)
            if (isUp) {
                sar = min(sar, low[i - 1])
                if (i >= 2) sar = min(sar, low[i - 2])
                if (low[i] < sar) {
                    isUp = false
                    sar = ep
                    ep = low[i]
                    af = start
                } else if (high[i] > ep) {
                    ep = high[i]
                    af = min(maxStep, af + inc)
                }
            } else {
                sar = max(sar, high[i - 1])
                if (i >= 2) sar = max(sar, high[i - 2])
                if (high[i] > sar) {
                    isUp = true
                    sar = ep
                    ep = high[i]
                    af = start
                } else if (low[i] < ep) {
                    ep = low[i]
                    af = min(maxStep, af + inc)
                }
            }
            out[i] = sar
        }
        return out
    }

    fun stoch(
        close: DoubleArray,
        high: DoubleArray,
        low: DoubleArray,
        kLength: Int = 14,
        kSmooth: Int = 3,
        dSmooth: Int = 3
    ): Pair<DoubleArray, DoubleArray> {
        val n = close.size
        val hh = highest(high, kLength)
        val ll = lowest(low, kLength)
        val rawK = DoubleArray(n) { i ->
            if (hh[i].isNaN() || ll[i].isNaN()) Double.NaN
            else {
                val span = hh[i] - ll[i]
                if (span <= 1e-12) 50.0 else ((close[i] - ll[i]) / span) * 100.0
            }
        }
        val k = sma(rawK, kSmooth.coerceAtLeast(1))
        val d = sma(k, dSmooth.coerceAtLeast(1))
        return k to d
    }

    fun cci(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        length: Int = 20
    ): DoubleArray {
        val n = close.size
        val tp = DoubleArray(n) { i -> (high[i] + low[i] + close[i]) / 3.0 }
        val ma = sma(tp, length)
        val out = DoubleArray(n) { Double.NaN }
        for (i in (length - 1) until n) {
            val m = ma[i]
            if (m.isNaN()) continue
            var madSum = 0.0
            for (k in (i - length + 1)..i) {
                madSum += abs(tp[k] - m)
            }
            val mad = madSum / length
            out[i] = if (mad <= 1e-12) 0.0 else (tp[i] - m) / (0.015 * mad)
        }
        return out
    }

    fun dmi(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        diLen: Int = 14,
        adxSmooth: Int = 14
    ): Triple<DoubleArray, DoubleArray, DoubleArray> {
        val n = close.size
        val tr = DoubleArray(n) { Double.NaN }
        val plusDm = DoubleArray(n) { 0.0 }
        val minusDm = DoubleArray(n) { 0.0 }
        for (i in 0 until n) {
            if (i == 0) {
                tr[i] = high[i] - low[i]
            } else {
                tr[i] = max(high[i] - low[i], max(abs(high[i] - close[i - 1]), abs(low[i] - close[i - 1])))
                val up = high[i] - high[i - 1]
                val down = low[i - 1] - low[i]
                plusDm[i] = if (up > down && up > 0.0) up else 0.0
                minusDm[i] = if (down > up && down > 0.0) down else 0.0
            }
        }
        val sTr = rma(tr, diLen)
        val sPlus = rma(plusDm, diLen)
        val sMinus = rma(minusDm, diLen)
        val plusDi = DoubleArray(n) { i ->
            if (sTr[i].isNaN() || sTr[i] <= 1e-12 || sPlus[i].isNaN()) Double.NaN else 100.0 * sPlus[i] / sTr[i]
        }
        val minusDi = DoubleArray(n) { i ->
            if (sTr[i].isNaN() || sTr[i] <= 1e-12 || sMinus[i].isNaN()) Double.NaN else 100.0 * sMinus[i] / sTr[i]
        }
        val dx = DoubleArray(n) { i ->
            if (plusDi[i].isNaN() || minusDi[i].isNaN()) Double.NaN
            else {
                val sum = plusDi[i] + minusDi[i]
                if (sum <= 1e-12) 0.0 else 100.0 * abs(plusDi[i] - minusDi[i]) / sum
            }
        }
        val adx = rma(dx, adxSmooth)
        return Triple(plusDi, minusDi, adx)
    }

    fun obv(close: DoubleArray, volume: DoubleArray): DoubleArray {
        val n = close.size
        val out = DoubleArray(n) { Double.NaN }
        if (n == 0) return out
        var acc = 0.0
        out[0] = 0.0
        for (i in 1 until n) {
            val v = if (volume[i].isNaN()) 0.0 else volume[i]
            if (close[i] > close[i - 1]) acc += v
            else if (close[i] < close[i - 1]) acc -= v
            out[i] = acc
        }
        return out
    }

    fun mfi(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        volume: DoubleArray,
        length: Int = 14
    ): DoubleArray {
        val n = close.size
        val out = DoubleArray(n) { Double.NaN }
        if (n <= length) return out
        val tp = DoubleArray(n) { i -> (high[i] + low[i] + close[i]) / 3.0 }
        val pos = DoubleArray(n)
        val neg = DoubleArray(n)
        for (i in 1 until n) {
            val mf = tp[i] * (if (volume[i].isNaN()) 0.0 else volume[i])
            if (tp[i] > tp[i - 1]) pos[i] = mf
            else if (tp[i] < tp[i - 1]) neg[i] = mf
        }
        var pSum = 0.0
        var nSum = 0.0
        var ticks = 0
        for (i in 1 until n) {
            pSum += pos[i]
            nSum += neg[i]
            if (i > length) {
                pSum -= pos[i - length]
                nSum -= neg[i - length]
            }
            if (i >= length) {
                if ((++ticks and 2047) == 0) {
                    pSum = 0.0
                    nSum = 0.0
                    for (k in (i - length + 1)..i) {
                        pSum += pos[k]
                        nSum += neg[k]
                    }
                }
                out[i] = if (nSum <= 1e-12) 100.0 else 100.0 - (100.0 / (1.0 + pSum / nSum))
            }
        }
        return out
    }

    fun willr(high: DoubleArray, low: DoubleArray, close: DoubleArray, length: Int = 14): DoubleArray {
        val n = close.size
        val hh = highest(high, length)
        val ll = lowest(low, length)
        return DoubleArray(n) { i ->
            if (hh[i].isNaN() || ll[i].isNaN()) Double.NaN
            else {
                val span = hh[i] - ll[i]
                if (span <= 1e-12) -50.0 else -100.0 * (hh[i] - close[i]) / span
            }
        }
    }

    fun roc(series: DoubleArray, length: Int = 9): DoubleArray {
        val n = series.size
        val out = DoubleArray(n) { Double.NaN }
        val step = length.coerceAtLeast(1)
        for (i in step until n) {
            val prev = series[i - step]
            if (!series[i].isNaN() && !prev.isNaN() && abs(prev) > 1e-12) {
                out[i] = ((series[i] - prev) / prev) * 100.0
            }
        }
        return out
    }

    fun ichimoku(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        convLen: Int = 9,
        baseLen: Int = 26,
        spanBLen: Int = 52,
        displacement: Int = 26
    ): List<DoubleArray> {
        val n = close.size
        val hConv = highest(high, convLen)
        val lConv = lowest(low, convLen)
        val tenkan = DoubleArray(n) { i ->
            if (hConv[i].isNaN() || lConv[i].isNaN()) Double.NaN else (hConv[i] + lConv[i]) / 2.0
        }
        val hBase = highest(high, baseLen)
        val lBase = lowest(low, baseLen)
        val kijun = DoubleArray(n) { i ->
            if (hBase[i].isNaN() || lBase[i].isNaN()) Double.NaN else (hBase[i] + lBase[i]) / 2.0
        }
        val hSpan = highest(high, spanBLen)
        val lSpan = lowest(low, spanBLen)
        val rawSpanA = DoubleArray(n) { i ->
            if (tenkan[i].isNaN() || kijun[i].isNaN()) Double.NaN else (tenkan[i] + kijun[i]) / 2.0
        }
        val rawSpanB = DoubleArray(n) { i ->
            if (hSpan[i].isNaN() || lSpan[i].isNaN()) Double.NaN else (hSpan[i] + lSpan[i]) / 2.0
        }
        val senkouA = DoubleArray(n) { i ->
            val srcIdx = i - (displacement - 1).coerceAtLeast(0)
            if (srcIdx in 0 until n) rawSpanA[srcIdx] else Double.NaN
        }
        val senkouB = DoubleArray(n) { i ->
            val srcIdx = i - (displacement - 1).coerceAtLeast(0)
            if (srcIdx in 0 until n) rawSpanB[srcIdx] else Double.NaN
        }
        val chikou = DoubleArray(n) { i ->
            val fwd = i + (displacement - 1).coerceAtLeast(0)
            if (fwd in 0 until n) close[fwd] else Double.NaN
        }
        return listOf(tenkan, kijun, senkouA, senkouB, chikou)
    }

    fun dailyPivotPoints(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        timeMs: LongArray
    ): List<DoubleArray> {
        val n = close.size
        val pp = DoubleArray(n) { Double.NaN }
        val r1 = DoubleArray(n) { Double.NaN }
        val s1 = DoubleArray(n) { Double.NaN }
        val r2 = DoubleArray(n) { Double.NaN }
        val s2 = DoubleArray(n) { Double.NaN }
        if (n == 0) return listOf(pp, r1, s1, r2, s2)
        val dayMs = 86_400_000L
        var curDay = timeMs[0] / dayMs
        var dayH = high[0]
        var dayL = low[0]
        var dayC = close[0]
        var curP = Double.NaN
        var curR1 = Double.NaN
        var curS1 = Double.NaN
        var curR2 = Double.NaN
        var curS2 = Double.NaN
        for (i in 0 until n) {
            val d = timeMs[i] / dayMs
            if (d != curDay) {
                curP = (dayH + dayL + dayC) / 3.0
                curR1 = 2.0 * curP - dayL
                curS1 = 2.0 * curP - dayH
                curR2 = curP + (dayH - dayL)
                curS2 = curP - (dayH - dayL)
                curDay = d
                dayH = high[i]
                dayL = low[i]
                dayC = close[i]
            } else {
                dayH = max(dayH, high[i])
                dayL = min(dayL, low[i])
                dayC = close[i]
            }
            pp[i] = curP
            r1[i] = curR1
            s1[i] = curS1
            r2[i] = curR2
            s2[i] = curS2
        }
        return listOf(pp, r1, s1, r2, s2)
    }

    fun pivotLow(source: DoubleArray, lbL: Int, lbR: Int): DoubleArray {
        val n = source.size
        val out = DoubleArray(n) { Double.NaN }
        if (lbL < 1 || lbR < 1 || lbL + lbR >= n) return out

        val nanPrefix = IntArray(n + 1)
        for (idx in 0 until n) {
            nanPrefix[idx + 1] = nanPrefix[idx] + if (source[idx].isNaN()) 1 else 0
        }

        // Monotonic increasing deques storing indices of candidate minima for left and right windows
        val leftDq = IntArray(n)
        var lHead = 0
        var lTail = 0
        val rightDq = IntArray(n)
        var rHead = 0
        var rTail = 0

        // Seed right window (p + 1 .. i) for initial i = lbL + lbR, p = lbL
        val initP = lbL
        val initI = lbL + lbR
        for (k in 0 until initP) {
            val v = source[k]
            if (v.isNaN()) continue
            while (lTail > lHead && source[leftDq[lTail - 1]] >= v) lTail--
            leftDq[lTail++] = k
        }
        for (k in (initP + 1)..initI) {
            val v = source[k]
            if (v.isNaN()) continue
            while (rTail > rHead && source[rightDq[rTail - 1]] >= v) rTail--
            rightDq[rTail++] = k
        }

        for (i in initI until n) {
            val p = i - lbR
            val winStart = p - lbL

            // Advance left window by adding p - 1 (already added for initI)
            if (i > initI) {
                val addLeftIdx = p - 1
                val lv = source[addLeftIdx]
                if (!lv.isNaN()) {
                    while (lTail > lHead && source[leftDq[lTail - 1]] >= lv) lTail--
                    leftDq[lTail++] = addLeftIdx
                }
                val rv = source[i]
                if (!rv.isNaN()) {
                    while (rTail > rHead && source[rightDq[rTail - 1]] >= rv) rTail--
                    rightDq[rTail++] = i
                }
            }

            while (lHead < lTail && leftDq[lHead] < winStart) lHead++
            while (rHead < rTail && rightDq[rHead] <= p) rHead++

            val center = source[p]
            if (!center.isNaN() && nanPrefix[i + 1] - nanPrefix[winStart] == 0) {
                val leftOk = lHead < lTail && source[leftDq[lHead]] >= center
                val rightOk = rHead < rTail && source[rightDq[rHead]] > center
                if (leftOk && rightOk) {
                    out[i] = center
                }
            }
        }
        return out
    }

    fun pivotHigh(source: DoubleArray, lbL: Int, lbR: Int): DoubleArray {
        val n = source.size
        val out = DoubleArray(n) { Double.NaN }
        if (lbL < 1 || lbR < 1 || lbL + lbR >= n) return out

        val nanPrefix = IntArray(n + 1)
        for (idx in 0 until n) {
            nanPrefix[idx + 1] = nanPrefix[idx] + if (source[idx].isNaN()) 1 else 0
        }

        // Monotonic decreasing deques storing indices of candidate maxima for left and right windows
        val leftDq = IntArray(n)
        var lHead = 0
        var lTail = 0
        val rightDq = IntArray(n)
        var rHead = 0
        var rTail = 0

        val initP = lbL
        val initI = lbL + lbR
        for (k in 0 until initP) {
            val v = source[k]
            if (v.isNaN()) continue
            while (lTail > lHead && source[leftDq[lTail - 1]] <= v) lTail--
            leftDq[lTail++] = k
        }
        for (k in (initP + 1)..initI) {
            val v = source[k]
            if (v.isNaN()) continue
            while (rTail > rHead && source[rightDq[rTail - 1]] <= v) rTail--
            rightDq[rTail++] = k
        }

        for (i in initI until n) {
            val p = i - lbR
            val winStart = p - lbL

            if (i > initI) {
                val addLeftIdx = p - 1
                val lv = source[addLeftIdx]
                if (!lv.isNaN()) {
                    while (lTail > lHead && source[leftDq[lTail - 1]] <= lv) lTail--
                    leftDq[lTail++] = addLeftIdx
                }
                val rv = source[i]
                if (!rv.isNaN()) {
                    while (rTail > rHead && source[rightDq[rTail - 1]] <= rv) rTail--
                    rightDq[rTail++] = i
                }
            }

            while (lHead < lTail && leftDq[lHead] < winStart) lHead++
            while (rHead < rTail && rightDq[rHead] <= p) rHead++

            val center = source[p]
            if (!center.isNaN() && nanPrefix[i + 1] - nanPrefix[winStart] == 0) {
                val leftOk = lHead < lTail && source[leftDq[lHead]] <= center
                val rightOk = rHead < rTail && source[rightDq[rHead]] < center
                if (leftOk && rightOk) {
                    out[i] = center
                }
            }
        }
        return out
    }

    fun crossover(a: DoubleArray, b: DoubleArray, i: Int): Boolean {
        if (i <= 0 || i >= a.size || i >= b.size) return false
        val a0 = a[i]
        val a1 = a[i - 1]
        val b0 = b[i]
        val b1 = b[i - 1]
        if (a0.isNaN() || a1.isNaN() || b0.isNaN() || b1.isNaN()) return false
        return a0 > b0 && a1 <= b1
    }

    fun crossunder(a: DoubleArray, b: DoubleArray, i: Int): Boolean {
        if (i <= 0 || i >= a.size || i >= b.size) return false
        val a0 = a[i]
        val a1 = a[i - 1]
        val b0 = b[i]
        val b1 = b[i - 1]
        if (a0.isNaN() || a1.isNaN() || b0.isNaN() || b1.isNaN()) return false
        return a0 < b0 && a1 >= b1
    }

    fun highest(source: DoubleArray, length: Int): DoubleArray {
        val n = source.size
        val out = DoubleArray(n)
        out.fill(Double.NaN)
        if (length <= 0 || n < length) return out
        if (length == 1) {
            source.copyInto(out)
            return out
        }
        val deque = IntArray(n)
        var head = 0
        var tail = 0
        var lastNaN = -1
        for (i in 0 until n) {
            val v = source[i]
            if (v.isNaN()) {
                lastNaN = i
                head = 0
                tail = 0
            } else {
                val windowStart = i - length + 1
                while (head < tail && deque[head] < windowStart) head++
                while (head < tail && source[deque[tail - 1]] <= v) tail--
                deque[tail++] = i
                if (i >= length - 1 && lastNaN < windowStart) {
                    out[i] = source[deque[head]]
                }
            }
        }
        return out
    }

    fun lowest(source: DoubleArray, length: Int): DoubleArray {
        val n = source.size
        val out = DoubleArray(n)
        out.fill(Double.NaN)
        if (length <= 0 || n < length) return out
        if (length == 1) {
            source.copyInto(out)
            return out
        }
        val deque = IntArray(n)
        var head = 0
        var tail = 0
        var lastNaN = -1
        for (i in 0 until n) {
            val v = source[i]
            if (v.isNaN()) {
                lastNaN = i
                head = 0
                tail = 0
            } else {
                val windowStart = i - length + 1
                while (head < tail && deque[head] < windowStart) head++
                while (head < tail && source[deque[tail - 1]] >= v) tail--
                deque[tail++] = i
                if (i >= length - 1 && lastNaN < windowStart) {
                    out[i] = source[deque[head]]
                }
            }
        }
        return out
    }

    fun stdev(series: DoubleArray, length: Int): DoubleArray {
        val n = series.size
        val out = DoubleArray(n) { Double.NaN }
        if (length <= 0 || n == 0) return out
        val mean = sma(series, length)
        for (i in (length - 1) until n) {
            val m = mean[i]
            if (m.isNaN()) continue
            var sumSq = 0.0
            var valid = true
            for (k in 0 until length) {
                val v = series[i - k]
                if (v.isNaN()) {
                    valid = false
                    break
                }
                val d = v - m
                sumSq += d * d
            }
            if (valid) out[i] = sqrt(sumSq / length)
        }
        return out
    }

    fun vwap(hlc3: DoubleArray, volume: DoubleArray, timeMs: LongArray): DoubleArray {
        val n = hlc3.size
        val out = DoubleArray(n) { Double.NaN }
        if (n == 0) return out
        var cumPV = 0.0
        var cumV = 0.0
        var lastDay = -1L
        val dayMs = 86_400_000L
        for (i in 0 until n) {
            val day = timeMs[i] / dayMs
            if (day != lastDay) {
                cumPV = 0.0
                cumV = 0.0
                lastDay = day
            }
            val p = hlc3[i]
            val v = if (volume[i].isNaN() || volume[i] <= 0.0) 1.0 else volume[i]
            if (!p.isNaN()) {
                cumPV += p * v
                cumV += v
                out[i] = if (cumV > 0.0) cumPV / cumV else p
            }
        }
        return out
    }

    fun change(series: DoubleArray, length: Int = 1): DoubleArray {
        val n = series.size
        val out = DoubleArray(n) { Double.NaN }
        val step = length.coerceAtLeast(1)
        for (i in step until n) {
            if (!series[i].isNaN() && !series[i - step].isNaN()) {
                out[i] = series[i] - series[i - step]
            }
        }
        return out
    }

    fun mom(series: DoubleArray, length: Int = 10): DoubleArray = change(series, length)

    fun cmf(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        volume: DoubleArray,
        length: Int = 20
    ): DoubleArray {
        val n = close.size
        val out = DoubleArray(n)
        out.fill(Double.NaN)
        val len = length.coerceAtLeast(1)
        if (n < len) return out
        val mfvRing = DoubleArray(len)
        val volRing = DoubleArray(len)
        var sumMfv = 0.0
        var sumVol = 0.0
        var ringIdx = 0
        for (i in 0 until n) {
            val range = high[i] - low[i]
            val mfm = if (range > 1e-12) ((close[i] - low[i]) - (high[i] - close[i])) / range else 0.0
            val v = if (volume[i].isNaN() || volume[i] < 0.0) 0.0 else volume[i]
            val mfv = mfm * v
            if (i >= len) {
                sumMfv -= mfvRing[ringIdx]
                sumVol -= volRing[ringIdx]
            }
            mfvRing[ringIdx] = mfv
            volRing[ringIdx] = v
            ringIdx++
            if (ringIdx == len) ringIdx = 0
            sumMfv += mfv
            sumVol += v
            if (i >= len - 1) {
                out[i] = if (sumVol > 1e-12) (sumMfv / sumVol).coerceIn(-1.0, 1.0) else 0.0
            }
        }
        return out
    }

    fun adl(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        volume: DoubleArray
    ): DoubleArray {
        val n = close.size
        val out = DoubleArray(n)
        out.fill(Double.NaN)
        if (n == 0) return out
        var acc = 0.0
        for (i in 0 until n) {
            val range = high[i] - low[i]
            val mfm = if (range > 1e-12) ((close[i] - low[i]) - (high[i] - close[i])) / range else 0.0
            val v = if (volume[i].isNaN() || volume[i] < 0.0) 0.0 else volume[i]
            acc += mfm * v
            out[i] = acc
        }
        return out
    }

    fun awesomeOscillator(
        high: DoubleArray,
        low: DoubleArray,
        fast: Int = 5,
        slow: Int = 34
    ): DoubleArray {
        val n = high.size
        val hl2 = DoubleArray(n) { i -> (high[i] + low[i]) / 2.0 }
        val smaFast = sma(hl2, fast.coerceAtLeast(1))
        val smaSlow = sma(hl2, slow.coerceAtLeast(2))
        for (i in 0 until n) {
            val f = smaFast[i]
            val s = smaSlow[i]
            smaFast[i] = if (f.isNaN() || s.isNaN()) Double.NaN else f - s
        }
        return smaFast
    }

    fun camarillaPivotPoints(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        timeMs: LongArray
    ): List<DoubleArray> {
        val n = close.size
        val pp = DoubleArray(n) { Double.NaN }
        val r3 = DoubleArray(n) { Double.NaN }
        val r4 = DoubleArray(n) { Double.NaN }
        val s3 = DoubleArray(n) { Double.NaN }
        val s4 = DoubleArray(n) { Double.NaN }
        if (n == 0) return listOf(pp, r3, r4, s3, s4)
        val dayMs = 86_400_000L
        var curDay = timeMs[0] / dayMs
        var dayH = high[0]
        var dayL = low[0]
        var dayC = close[0]
        var curP = Double.NaN
        var curR3 = Double.NaN
        var curR4 = Double.NaN
        var curS3 = Double.NaN
        var curS4 = Double.NaN
        for (i in 0 until n) {
            val d = timeMs[i] / dayMs
            if (d != curDay) {
                val range = dayH - dayL
                curP = (dayH + dayL + dayC) / 3.0
                curR3 = dayC + range * 1.1 / 4.0
                curR4 = dayC + range * 1.1 / 2.0
                curS3 = dayC - range * 1.1 / 4.0
                curS4 = dayC - range * 1.1 / 2.0
                curDay = d
                dayH = high[i]
                dayL = low[i]
                dayC = close[i]
            } else {
                dayH = max(dayH, high[i])
                dayL = min(dayL, low[i])
                dayC = close[i]
            }
            pp[i] = curP
            r3[i] = curR3
            r4[i] = curR4
            s3[i] = curS3
            s4[i] = curS4
        }
        return listOf(pp, r3, r4, s3, s4)
    }

    fun linreg(series: DoubleArray, length: Int): DoubleArray {
        val n = series.size
        val out = DoubleArray(n) { Double.NaN }
        val len = length.coerceAtLeast(2)
        if (n < len) return out
        val sumX = (len - 1) * len / 2.0
        val sumX2 = (len - 1) * len * (2 * len - 1) / 6.0
        val denom = len * sumX2 - sumX * sumX
        for (i in (len - 1) until n) {
            var sumY = 0.0
            var sumXY = 0.0
            var valid = true
            for (k in 0 until len) {
                val y = series[i - (len - 1 - k)]
                if (y.isNaN()) {
                    valid = false
                    break
                }
                sumY += y
                sumXY += k * y
            }
            if (valid && abs(denom) > 1e-12) {
                val slope = (len * sumXY - sumX * sumY) / denom
                val intercept = (sumY - slope * sumX) / len
                out[i] = intercept + slope * (len - 1)
            }
        }
        return out
    }

    fun bollingerSqueeze(
        high: DoubleArray,
        low: DoubleArray,
        close: DoubleArray,
        bbLen: Int = 20,
        bbMult: Double = 2.0,
        kcLen: Int = 20,
        kcMult: Double = 1.5
    ): Pair<DoubleArray, BooleanArray> {
        val n = close.size
        if (n == 0) return DoubleArray(0) to BooleanArray(0)
        val (_, bbUpper, bbLower) = bollingerBands(close, bbLen, bbMult)
        val (_, kcUpper, kcLower) = keltnerChannels(high, low, close, kcLen, kcMult)
        val hh = highest(high, kcLen)
        val ll = lowest(low, kcLen)
        val smaClose = sma(close, kcLen)
        val delta = DoubleArray(n) { i ->
            if (hh[i].isNaN() || ll[i].isNaN() || smaClose[i].isNaN()) {
                Double.NaN
            } else {
                val midline = (((hh[i] + ll[i]) / 2.0) + smaClose[i]) / 2.0
                close[i] - midline
            }
        }
        val momentum = linreg(delta, kcLen)
        val squeezeOn = BooleanArray(n) { i ->
            !bbLower[i].isNaN() && !bbUpper[i].isNaN() &&
                !kcLower[i].isNaN() && !kcUpper[i].isNaN() &&
                bbLower[i] > kcLower[i] && bbUpper[i] < kcUpper[i]
        }
        return momentum to squeezeOn
    }

    fun formatPrice(value: Double, minTick: Double): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        val decimals = when {
            minTick >= 1.0 -> 0
            minTick >= 0.1 -> 1
            minTick >= 0.01 -> 2
            minTick >= 0.001 -> 3
            minTick >= 0.0001 -> 4
            else -> 5
        }
        return "%.${decimals}f".format(java.util.Locale.US, value)
    }
}
