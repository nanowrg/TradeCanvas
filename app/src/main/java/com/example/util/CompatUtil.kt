package com.example.util

import java.util.TimeZone

/**
 * Pure-Kotlin RFC 4648 Base64 codec that works uniformly across Android API 24+ and JVM unit tests
 * without requiring java.util.Base64 (API 26+) or android.util.Base64 mocks.
 */
object CompatBase64 {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private val DECODE_TABLE = IntArray(256) { -1 }.apply {
        for (i in ALPHABET.indices) {
            this[ALPHABET[i].code] = i
        }
        this['='.code] = -2
    }

    fun encodeToString(input: ByteArray): String {
        if (input.isEmpty()) return ""
        val out = StringBuilder(((input.size + 2) / 3) * 4)
        var i = 0
        while (i < input.size) {
            val b0 = input[i].toInt() and 0xFF
            val hasB1 = i + 1 < input.size
            val hasB2 = i + 2 < input.size
            val b1 = if (hasB1) input[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) input[i + 2].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2

            out.append(ALPHABET[(triple ushr 18) and 0x3F])
            out.append(ALPHABET[(triple ushr 12) and 0x3F])
            out.append(if (hasB1) ALPHABET[(triple ushr 6) and 0x3F] else '=')
            out.append(if (hasB2) ALPHABET[triple and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    fun decode(encoded: String): ByteArray {
        if (encoded.isEmpty()) return ByteArray(0)
        val len = encoded.length
        if (len % 4 == 1) {
            throw IllegalArgumentException("Invalid Base64 length")
        }
        val out = ByteArray((len * 3) / 4 + 3)
        var outIdx = 0
        var accum = 0
        var bits = 0
        var seenPadding = false

        for (i in 0 until len) {
            val ch = encoded[i]
            val code = ch.code
            if (code >= 256) throw IllegalArgumentException("Illegal Base64 character: $ch")
            val v = DECODE_TABLE[code]
            if (v == -1) {
                throw IllegalArgumentException("Illegal Base64 character: $ch")
            }
            if (v == -2) {
                seenPadding = true
                if (i < len - 2) {
                    throw IllegalArgumentException("Invalid Base64 padding position")
                }
                continue
            }
            if (seenPadding) {
                throw IllegalArgumentException("Data found after Base64 padding")
            }
            accum = (accum shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out[outIdx++] = ((accum ushr bits) and 0xFF).toByte()
            }
        }
        if (seenPadding && len % 4 != 0) {
            throw IllegalArgumentException("Unaligned padded Base64 string")
        }
        return out.copyOf(outIdx)
    }
}

/**
 * Pure-Kotlin UTC / ISO-8601 date-time helpers safe on Android API 24+ (without java.time desugaring).
 */
object CompatTime {

    fun floorDiv(a: Long, b: Long): Long {
        var r = a / b
        if ((a xor b) < 0 && r * b != a) r--
        return r
    }

    fun floorMod(a: Long, b: Long): Long = a - floorDiv(a, b) * b

    fun formatIsoUtc(epochMs: Long): String {
        val totalSec = floorDiv(epochMs, 1000L)
        val millis = floorMod(epochMs, 1000L).toInt()
        val days = floorDiv(totalSec, 86_400L)
        val secOfDay = floorMod(totalSec, 86_400L).toInt()
        val (year, month, day) = civilFromDays(days)
        val hour = secOfDay / 3600
        val minute = (secOfDay % 3600) / 60
        val second = secOfDay % 60

        return buildString(24) {
            appendYear(this, year)
            append('-')
            append2(this, month)
            append('-')
            append2(this, day)
            append('T')
            append2(this, hour)
            append(':')
            append2(this, minute)
            append(':')
            append2(this, second)
            if (millis != 0) {
                append('.')
                append((millis / 100) % 10)
                append((millis / 10) % 10)
                append(millis % 10)
            }
            append('Z')
        }
    }

    fun parseIsoToEpochMs(raw: String): Long? {
        val t = raw.trim()
        if (t.length < 10) return null
        val year = parseDigits(t, 0, 4) ?: return null
        if (t[4] != '-') return null
        val month = parseDigits(t, 5, 2) ?: return null
        if (t[7] != '-') return null
        val day = parseDigits(t, 8, 2) ?: return null
        if (month !in 1..12 || day !in 1..31) return null

        val days = daysFromCivil(year.toLong(), month.toLong(), day.toLong())
        if (t.length == 10) {
            return days * 86_400_000L
        }

        val sep = t[10]
        if (sep != 'T' && sep != 't' && sep != ' ') return null
        if (t.length < 16) return null
        val hour = parseDigits(t, 11, 2) ?: return null
        if (t[13] != ':') return null
        val minute = parseDigits(t, 14, 2) ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null

        var pos = 16
        var second = 0
        if (pos < t.length && t[pos] == ':') {
            pos++
            if (pos + 2 > t.length) return null
            second = parseDigits(t, pos, 2) ?: return null
            if (second !in 0..59) return null
            pos += 2
        }

        var millis = 0
        if (pos < t.length && t[pos] == '.') {
            pos++
            val fracStart = pos
            var mult = 100
            while (pos < t.length && t[pos] in '0'..'9') {
                if (mult >= 1) {
                    millis += (t[pos] - '0') * mult
                    mult /= 10
                }
                pos++
            }
            if (pos == fracStart) return null
        }

        var offsetSec = 0L
        if (pos < t.length) {
            when (val tzChar = t[pos]) {
                'Z', 'z' -> {
                    if (pos + 1 != t.length) return null
                }
                '+', '-' -> {
                    val sign = if (tzChar == '-') -1L else 1L
                    pos++
                    val tzH = parseDigits(t, pos, 2) ?: return null
                    pos += 2
                    var tzM = 0
                    if (pos < t.length) {
                        if (t[pos] == ':') pos++
                        if (pos + 2 > t.length) return null
                        tzM = parseDigits(t, pos, 2) ?: return null
                        pos += 2
                    }
                    if (pos != t.length || tzH > 18 || tzM > 59) return null
                    offsetSec = sign * (tzH * 3600L + tzM * 60L)
                }
                else -> return null
            }
        }

        val totalSec = days * 86_400L + hour * 3600L + minute * 60L + second - offsetSec
        return totalSec * 1000L + millis
    }

    fun resolveTimeZone(tz: String): TimeZone {
        val cleaned = tz.trim()
        if (cleaned.isEmpty()) return TimeZone.getTimeZone("UTC")
        if (cleaned.equals("UTC", ignoreCase = true)) return TimeZone.getTimeZone("UTC")
        if (cleaned.startsWith("UTC", ignoreCase = true)) {
            val rest = cleaned.substring(3).trim()
            if (rest.isEmpty()) return TimeZone.getTimeZone("UTC")
            val normalized = if (rest.startsWith("+") || rest.startsWith("-")) rest else "+$rest"
            val gmtSpec = if (normalized.contains(":")) "GMT$normalized" else "GMT$normalized:00"
            return TimeZone.getTimeZone(gmtSpec)
        }
        val zone = TimeZone.getTimeZone(cleaned)
        return if (zone.id == "GMT" && !cleaned.equals("GMT", ignoreCase = true)) {
            TimeZone.getTimeZone("UTC")
        } else {
            zone
        }
    }

    fun formatUtcOffsetLabel(
        timeZone: TimeZone = TimeZone.getDefault(),
        epochMs: Long = System.currentTimeMillis()
    ): String {
        val offsetMs = timeZone.getOffset(epochMs)
        if (offsetMs == 0) return "UTC"
        val sign = if (offsetMs >= 0) "+" else "-"
        val totalMin = kotlin.math.abs(offsetMs) / 60_000
        val hours = totalMin / 60
        val minutes = totalMin % 60
        return if (minutes == 0) {
            "UTC$sign$hours"
        } else {
            val minStr = if (minutes < 10) "0$minutes" else "$minutes"
            "UTC$sign$hours:$minStr"
        }
    }

    fun formatDeviceTimeZoneDisplay(
        timeZone: TimeZone = TimeZone.getDefault(),
        epochMs: Long = System.currentTimeMillis()
    ): String {
        val offset = formatUtcOffsetLabel(timeZone, epochMs)
        val zoneId = timeZone.id.orEmpty().trim()
        return if (zoneId.isEmpty() || zoneId.equals(offset, ignoreCase = true) || zoneId.equals("UTC", ignoreCase = true)) {
            offset
        } else {
            "$offset · ${zoneId.replace('_', ' ')}"
        }
    }

    private fun parseDigits(s: String, start: Int, count: Int): Int? {
        if (start + count > s.length) return null
        var acc = 0
        for (i in start until start + count) {
            val c = s[i]
            if (c !in '0'..'9') return null
            acc = acc * 10 + (c - '0')
        }
        return acc
    }

    private fun daysFromCivil(y: Long, m: Long, d: Long): Long {
        val yAdj = y - if (m <= 2) 1 else 0
        val era = if (yAdj >= 0) yAdj / 400 else (yAdj - 399) / 400
        val yoe = yAdj - era * 400
        val doy = (153 * (m + if (m > 2) -3 else 9) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146_097 + doe - 719_468
    }

    private fun civilFromDays(z: Long): Triple<Int, Int, Int> {
        val zAdj = z + 719_468
        val era = if (zAdj >= 0) zAdj / 146_097 else (zAdj - 146_096) / 146_097
        val doe = zAdj - era * 146_097
        val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = mp + if (mp < 10) 3 else -9
        val year = y + if (m <= 2) 1 else 0
        return Triple(year.toInt(), m.toInt(), d.toInt())
    }

    private fun appendYear(sb: StringBuilder, year: Int) {
        if (year < 0) {
            sb.append('-')
        }
        val absY = kotlin.math.abs(year)
        if (absY < 1000) sb.append('0')
        if (absY < 100) sb.append('0')
        if (absY < 10) sb.append('0')
        sb.append(absY)
    }

    private fun append2(sb: StringBuilder, value: Int) {
        if (value < 10) sb.append('0')
        sb.append(value)
    }
}
