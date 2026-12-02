package com.example.data.network

import com.example.data.local.CustomProviderEntity
import com.example.data.security.UrlSecurityValidator
import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Generic pluggable REST adapter allowing the user to connect ANY free or broker REST market data API
 * by specifying base URL, endpoint placeholders, auth mode, timeframe mapping, and JSON response field mappings.
 */
class DynamicRestExchangeAdapter(
    private val spec: CustomProviderEntity,
    private val credsProvider: () -> Map<String, String>
) : ExchangeAdapter {

    override val exchangeId: ExchangeId = ExchangeId.INDICES
    override val providerId: String = spec.providerId

    private fun intervalValue(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> spec.tf1m.ifBlank { "1m" }
        Timeframe.M5 -> spec.tf5m.ifBlank { "5m" }
        Timeframe.M15 -> spec.tf15m.ifBlank { "15m" }
        Timeframe.H1 -> spec.tf1h.ifBlank { "1h" }
        Timeframe.H4 -> spec.tf4h.ifBlank { "4h" }
        Timeframe.D1 -> spec.tf1d.ifBlank { "1d" }
    }

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        val baseCheck = UrlSecurityValidator.validateHttpsEndpoint(spec.baseUrl)
        if (!baseCheck.isValid) {
            throw IllegalStateException("Blocked endpoint: ${baseCheck.errorMessage}")
        }
        val creds = credsProvider()
        val apiKey = creds["apiKey"].orEmpty().trim()
        val apiSecret = creds["apiSecret"].orEmpty().trim()
        val endMs = endTimeMs ?: System.currentTimeMillis()
        val startMs = endMs - timeframe.ms * limit.coerceIn(1, 2000)

        val resolvedPath = spec.candlesPath
            .replace("{symbol}", URLEncoder.encode(symbol.trim(), "UTF-8"))
            .replace("{interval}", URLEncoder.encode(intervalValue(timeframe), "UTF-8"))
            .replace("{limit}", limit.coerceIn(1, 2000).toString())
            .replace("{endTime}", endMs.toString())
            .replace("{endTimeSec}", (endMs / 1000L).toString())
            .replace("{startTime}", startMs.toString())
            .replace("{startTimeSec}", (startMs / 1000L).toString())
            .replace("{apiKey}", URLEncoder.encode(apiKey, "UTF-8"))

        val base = spec.baseUrl.trim().trimEnd('/')
        val path = if (resolvedPath.startsWith("/")) resolvedPath else "/$resolvedPath"
        val urlSb = StringBuilder(base).append(path)

        if (spec.authMode == "QUERY_PARAM" && spec.authParamName.isNotBlank() && apiKey.isNotBlank() && !resolvedPath.contains("{apiKey}")) {
            val sep = if (urlSb.contains("?")) "&" else "?"
            urlSb.append(sep)
                .append(URLEncoder.encode(spec.authParamName.trim(), "UTF-8"))
                .append("=")
                .append(URLEncoder.encode(apiKey, "UTF-8"))
        }

        val finalUrl = urlSb.toString()
        val finalCheck = UrlSecurityValidator.validateHttpsEndpoint(finalUrl)
        if (!finalCheck.isValid) {
            throw IllegalStateException("Blocked request URL: ${finalCheck.errorMessage}")
        }

        val reqBuilder = Request.Builder()
            .url(finalUrl)
            .header("Accept", "application/json")
            .get()

        when (spec.authMode) {
            "HEADER" -> if (spec.authParamName.isNotBlank() && apiKey.isNotBlank()) {
                reqBuilder.header(spec.authParamName.trim(), apiKey)
            }
            "BEARER" -> if (apiKey.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer $apiKey")
            }
            "HMAC_SHA256_HEADER" -> if (apiKey.isNotBlank() && apiSecret.isNotBlank()) {
                val ts = System.currentTimeMillis().toString()
                val queryPart = path.substringAfter("?", "")
                val sig = CryptoSigner.hmacSha256Hex(apiSecret, "$ts$queryPart")
                reqBuilder.header(spec.authParamName.ifBlank { "X-API-KEY" }, apiKey)
                reqBuilder.header("X-TIMESTAMP", ts)
                reqBuilder.header("X-SIGNATURE", sig)
            }
        }

        NetworkClient.httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("${spec.shortName} HTTP ${resp.code}")
            }
            val body = resp.body?.string().orEmpty().trim()
            parseCandlesPayload(body, spec, timeframe.ms)
        }
    }

    override fun streamLiveCandle(symbol: String, timeframe: Timeframe): Flow<Candle> =
        throw UnsupportedOperationException("${spec.shortName} uses REST polling")

    companion object {
        fun parseCandlesPayload(
            rawJson: String,
            spec: CustomProviderEntity,
            timeframeMs: Long,
            nowMs: Long = System.currentTimeMillis()
        ): List<Candle> {
            val trimmed = rawJson.trim()
            if (trimmed.isBlank()) return emptyList()
            val arr: JSONArray = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val root = JSONObject(trimmed)
                val path = spec.dataArrayPath.trim()
                if (path.isBlank()) {
                    // Try common wrapper keys automatically
                    root.optJSONArray("data")
                        ?: root.optJSONArray("candles")
                        ?: root.optJSONArray("values")
                        ?: root.optJSONArray("results")
                        ?: throw IllegalStateException("JSON array not found; set dataArrayPath")
                } else {
                    resolveJsonArrayPath(root, path)
                        ?: throw IllegalStateException("JSON path '$path' did not resolve to an array")
                }
            }

            val out = ArrayList<Candle>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.opt(i) ?: continue
                when (item) {
                    is JSONObject -> {
                        val rawTs = item.opt(spec.timestampField)?.toString().orEmpty()
                        val tsMs = normalizeTimestamp(rawTs, spec.timestampUnit) ?: continue
                        val o = item.opt(spec.openField)?.toString()?.toDoubleOrNull() ?: continue
                        val h = item.opt(spec.highField)?.toString()?.toDoubleOrNull() ?: continue
                        val l = item.opt(spec.lowField)?.toString()?.toDoubleOrNull() ?: continue
                        val c = item.opt(spec.closeField)?.toString()?.toDoubleOrNull() ?: continue
                        val v = item.opt(spec.volumeField)?.toString()?.toDoubleOrNull() ?: 0.0
                        out.add(Candle(tsMs, o, h, l, c, v, isConfirmed = tsMs + timeframeMs <= nowMs))
                    }
                    is JSONArray -> {
                        val tIdx = spec.timestampField.toIntOrNull() ?: 0
                        val oIdx = spec.openField.toIntOrNull() ?: 1
                        val hIdx = spec.highField.toIntOrNull() ?: 2
                        val lIdx = spec.lowField.toIntOrNull() ?: 3
                        val cIdx = spec.closeField.toIntOrNull() ?: 4
                        val vIdx = spec.volumeField.toIntOrNull() ?: 5
                        val maxIdx = maxOf(tIdx, oIdx, hIdx, lIdx, cIdx)
                        if (item.length() <= maxIdx) continue
                        val rawTs = item.opt(tIdx)?.toString().orEmpty()
                        val tsMs = normalizeTimestamp(rawTs, spec.timestampUnit) ?: continue
                        val o = item.opt(oIdx)?.toString()?.toDoubleOrNull() ?: continue
                        val h = item.opt(hIdx)?.toString()?.toDoubleOrNull() ?: continue
                        val l = item.opt(lIdx)?.toString()?.toDoubleOrNull() ?: continue
                        val c = item.opt(cIdx)?.toString()?.toDoubleOrNull() ?: continue
                        val v = if (vIdx in 0 until item.length()) item.opt(vIdx)?.toString()?.toDoubleOrNull() ?: 0.0 else 0.0
                        out.add(Candle(tsMs, o, h, l, c, v, isConfirmed = tsMs + timeframeMs <= nowMs))
                    }
                }
            }
            out.sortBy { it.openTimeMs }
            return out
        }

        private fun resolveJsonArrayPath(root: JSONObject, dotPath: String): JSONArray? {
            val parts = dotPath.split(".").filter { it.isNotBlank() }
            var current: Any? = root
            for (part in parts) {
                current = when (current) {
                    is JSONObject -> current.opt(part)
                    is JSONArray -> part.toIntOrNull()?.let { idx -> current.opt(idx) }
                    else -> null
                } ?: return null
            }
            return current as? JSONArray
        }

        private fun normalizeTimestamp(raw: String, unit: String): Long? {
            val cleaned = raw.trim()
            if (cleaned.isBlank()) return null
            cleaned.toLongOrNull()?.let { num ->
                return when (unit.uppercase()) {
                    "SEC" -> num * 1000L
                    "MS" -> num
                    else -> if (num in 1L..9_999_999_999L) num * 1000L else num
                }
            }
            return parseIsoOrEpochMs(cleaned)
        }
    }
}
