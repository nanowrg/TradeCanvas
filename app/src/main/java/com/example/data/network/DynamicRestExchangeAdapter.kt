package com.example.data.network

import com.example.data.local.CustomProviderEntity
import com.example.data.security.UrlSecurityValidator
import com.example.model.Candle
import com.example.model.ExchangeId
import com.example.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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

    private val nativeTimeframes = setOf(
        Timeframe.M1,
        Timeframe.M5,
        Timeframe.M15,
        Timeframe.H1,
        Timeframe.H4,
        Timeframe.D1
    )

    private fun intervalValue(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> spec.tf1m.ifBlank { "1m" }
        Timeframe.M5 -> spec.tf5m.ifBlank { "5m" }
        Timeframe.M15 -> spec.tf15m.ifBlank { "15m" }
        Timeframe.H1 -> spec.tf1h.ifBlank { "1h" }
        Timeframe.H4 -> spec.tf4h.ifBlank { "4h" }
        Timeframe.D1 -> spec.tf1d.ifBlank { "1d" }
        else -> spec.tf1m.ifBlank { "1m" }
    }

    override suspend fun fetchCandlesPage(
        symbol: String,
        timeframe: Timeframe,
        limit: Int,
        endTimeMs: Long?
    ): List<Candle> = withContext(Dispatchers.IO) {
        if (timeframe !in nativeTimeframes) {
            val baseTf = MarketDataRepository.resolveBaseTimeframeFor(timeframe.minutes)
            val ratio = (timeframe.minutes / baseTf.minutes).coerceAtLeast(1)
            val baseBars = fetchCandlesPage(
                symbol = symbol,
                timeframe = baseTf,
                limit = (limit * ratio).coerceIn(limit, 2000),
                endTimeMs = endTimeMs
            )
            return@withContext MarketDataRepository.resampleCandles(baseBars, timeframe.ms, baseTf.ms)
        }
        val baseCheck = UrlSecurityValidator.validateHttpsEndpoint(spec.baseUrl)
        if (!baseCheck.isValid) {
            throw ApiRequestException(
                ClassifiedApiError(
                    category = ApiErrorCategory.SECURITY_BLOCKED,
                    httpCode = null,
                    title = "Endpoint bloqueado por seguridad",
                    message = "Blocked endpoint: ${baseCheck.errorMessage}",
                    hint = "Solo se permiten endpoints públicos HTTPS válidos."
                )
            )
        }
        val creds = credsProvider()
        val apiKey = creds["apiKey"].orEmpty().trim()
        val apiSecret = creds["apiSecret"].orEmpty().trim()
        val endMs = endTimeMs ?: System.currentTimeMillis()
        val startMs = endMs - timeframe.ms * limit.coerceIn(1, 2000)
        val cleanSymbol = symbol.trim()

        val resolvedPath = spec.candlesPath
            .replace("{symbol}", URLEncoder.encode(cleanSymbol, "UTF-8"))
            .replace("{symbolUpper}", URLEncoder.encode(cleanSymbol.uppercase(), "UTF-8"))
            .replace("{symbolLower}", URLEncoder.encode(cleanSymbol.lowercase(), "UTF-8"))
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
            throw ApiRequestException(
                ClassifiedApiError(
                    category = ApiErrorCategory.SECURITY_BLOCKED,
                    httpCode = null,
                    title = "Endpoint bloqueado por seguridad",
                    message = "Blocked request URL: ${finalCheck.errorMessage}",
                    hint = "Verifica la Base URL y la ruta configurada."
                )
            )
        }

        val reqBuilder = Request.Builder()
            .url(finalUrl)
            .header("Accept", "application/json")
            .header("User-Agent", "TradeCanvas-Android/1.0")
            .get()

        if (base.contains("finance.yahoo.com", ignoreCase = true)) {
            reqBuilder
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                .header("Referer", "https://finance.yahoo.com/")
                .header("Origin", "https://finance.yahoo.com")
        }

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

        val providerLabel = spec.shortName.ifBlank { spec.name }.ifBlank { "Custom API" }
        var lastException: Exception? = null
        val maxAttempts = 2
        for (attempt in 0..maxAttempts) {
            try {
                NetworkClient.httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val rawBody = resp.body?.string().orEmpty()
                    if ((resp.code == 429 || resp.code in listOf(502, 503, 504)) && attempt < maxAttempts) {
                        val retrySec = resp.header("Retry-After")?.toLongOrNull()
                        val backoffMs = retrySec?.times(1000L)?.coerceIn(500L, 3000L)
                            ?: ((attempt + 1) * 700L)
                        delay(backoffMs)
                        return@use
                    }
                    if (!resp.isSuccessful) {
                        val retrySec = resp.header("Retry-After")?.toIntOrNull()
                        throw ApiRequestException(
                            ApiErrorClassifier.fromHttp(providerLabel, resp.code, rawBody, retrySec)
                        )
                    }
                    val trimmedBody = rawBody.trim()
                    if (trimmedBody.isEmpty()) {
                        throw ApiRequestException(
                            ClassifiedApiError(
                                category = ApiErrorCategory.INCOMPATIBLE_FORMAT,
                                httpCode = resp.code,
                                title = "Formato de respuesta incompatible",
                                message = "Formato de respuesta incompatible ($providerLabel): Respuesta vacía (HTTP ${resp.code})",
                                hint = "El servidor respondió sin contenido JSON."
                            )
                        )
                    }
                    return@withContext parseCandlesPayload(trimmedBody, spec, timeframe.ms)
                }
            } catch (e: ApiRequestException) {
                lastException = e
                val retryable = e.classified.category == ApiErrorCategory.RATE_LIMIT ||
                    e.classified.category == ApiErrorCategory.SERVER_ERROR
                if (retryable && attempt < maxAttempts) continue
                throw e
            } catch (e: Exception) {
                val classified = ApiErrorClassifier.fromThrowable(providerLabel, e)
                lastException = ApiRequestException(classified, e)
                if (classified.category == ApiErrorCategory.TIMEOUT && attempt < 1) {
                    delay(500L)
                    continue
                }
                throw lastException
            }
        }
        throw (lastException ?: ApiRequestException(
            ApiErrorClassifier.fromThrowable(providerLabel, IllegalStateException("Request failed"))
        ))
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
            val providerLabel = spec.shortName.ifBlank { spec.name }.ifBlank { "Custom API" }

            if (trimmed.startsWith("[")) {
                return parseJsonArrayCandles(JSONArray(trimmed), spec, timeframeMs, nowMs)
            }

            if (!trimmed.startsWith("{")) {
                throw ApiRequestException(
                    ClassifiedApiError(
                        category = ApiErrorCategory.INCOMPATIBLE_FORMAT,
                        httpCode = null,
                        title = "Formato de respuesta incompatible",
                        message = "Formato de respuesta incompatible ($providerLabel): La respuesta no es JSON válido",
                        hint = "Es posible que la URL apunte a HTML o texto plano en vez de una API JSON."
                    )
                )
            }

            val root = JSONObject(trimmed)
            detectProviderJsonError(root, providerLabel)?.let { err ->
                throw ApiRequestException(err)
            }

            val path = spec.dataArrayPath.trim()
            val targetNode: Any = if (path.isBlank()) {
                // Parallel OHLCV array directly on root (e.g., Finnhub {"s":"ok","t":[...],"o":[...],...})
                val rootTs = resolveAnyPath(root, spec.timestampField)
                if (rootTs is JSONArray) {
                    return parseParallelColumnArrays(root, spec, timeframeMs, nowMs)
                }
                root.optJSONArray("data")
                    ?: root.optJSONArray("candles")
                    ?: root.optJSONArray("values")
                    ?: root.optJSONArray("results")
                    ?: root.optJSONObject("result")
                    ?: throw ApiRequestException(
                        ClassifiedApiError(
                            category = ApiErrorCategory.INCOMPATIBLE_FORMAT,
                            httpCode = null,
                            title = "Formato de respuesta incompatible",
                            message = "Formato de respuesta incompatible ($providerLabel): No se encontró array de velas; configura 'Ruta array JSON'",
                            hint = "Especifica la ruta exacta en JSON (ej. data, values, result.list o result.*)."
                        )
                    )
            } else {
                resolveNodePath(root, path)
                    ?: throw ApiRequestException(
                        ClassifiedApiError(
                            category = ApiErrorCategory.INCOMPATIBLE_FORMAT,
                            httpCode = null,
                            title = "Formato de respuesta incompatible",
                            message = "Formato de respuesta incompatible ($providerLabel): La ruta JSON '$path' no existe en la respuesta",
                            hint = "Revisa el campo 'Ruta array JSON' y el símbolo de prueba."
                        )
                    )
            }

            return when (targetNode) {
                is JSONArray -> parseJsonArrayCandles(targetNode, spec, timeframeMs, nowMs)
                is JSONObject -> {
                    val colTs = resolveAnyPath(targetNode, spec.timestampField)
                    if (colTs is JSONArray) {
                        parseParallelColumnArrays(targetNode, spec, timeframeMs, nowMs)
                    } else {
                        parseKeyedTimeSeriesObject(targetNode, spec, timeframeMs, nowMs)
                    }
                }
                else -> throw ApiRequestException(
                    ClassifiedApiError(
                        category = ApiErrorCategory.INCOMPATIBLE_FORMAT,
                        httpCode = null,
                        title = "Formato de respuesta incompatible",
                        message = "Formato de respuesta incompatible ($providerLabel): El nodo '$path' no contiene velas",
                        hint = "Asegúrate de apuntar a un array o mapa OHLCV."
                    )
                )
            }
        }

        private fun detectProviderJsonError(root: JSONObject, providerLabel: String): ClassifiedApiError? {
            if (root.optString("status").equals("error", ignoreCase = true)) {
                val code = root.optInt("code", 0)
                val msg = root.optString("message").ifBlank { "Error de proveedor" }
                return classifySoftErrorMessage(providerLabel, code.takeIf { it > 0 }, msg)
            }
            if (root.has("retCode") && root.optInt("retCode", 0) != 0) {
                val msg = root.optString("retMsg").ifBlank { "Error retCode ${root.optInt("retCode")}" }
                return classifySoftErrorMessage(providerLabel, null, msg)
            }
            val errs = root.optJSONArray("error")
            if (errs != null && errs.length() > 0) {
                return classifySoftErrorMessage(providerLabel, null, errs.optString(0))
            }
            val alphaNote = root.optString("Note")
                .ifBlank { root.optString("Information") }
                .ifBlank { root.optString("Error Message") }
            if (alphaNote.isNotBlank()) {
                return classifySoftErrorMessage(providerLabel, null, alphaNote)
            }
            val chartErr = root.optJSONObject("chart")?.optJSONObject("error")
            if (chartErr != null) {
                val desc = chartErr.optString("description").ifBlank { chartErr.optString("code", "Chart error") }
                return classifySoftErrorMessage(providerLabel, null, desc)
            }
            if (root.optString("s").equals("no_data", ignoreCase = true)) {
                return ClassifiedApiError(
                    category = ApiErrorCategory.NOT_FOUND,
                    httpCode = null,
                    title = "Sin datos para el símbolo",
                    message = "$providerLabel: Sin velas para el símbolo o rango horario (no_data)",
                    hint = "Prueba con otro símbolo de prueba (ej. AAPL, SPY, BTCUSDT) o cambia a temporalidad diaria."
                )
            }
            return null
        }

        private fun classifySoftErrorMessage(
            providerLabel: String,
            code: Int?,
            msg: String
        ): ClassifiedApiError {
            val lower = msg.lowercase()
            return when {
                code == 401 || lower.contains("apikey") && (lower.contains("invalid") || lower.contains("incorrect") || lower.contains("missing")) ||
                    lower.contains("unauthorized") || lower.contains("authentication") ->
                    ClassifiedApiError(
                        category = ApiErrorCategory.INVALID_AUTH,
                        httpCode = 401,
                        title = "Error 401: API Key inválida",
                        message = "Error de autenticación ($providerLabel): $msg",
                        hint = "Revisa tu API Key/Token y el modo de autenticación."
                    )
                code == 429 || lower.contains("rate limit") || lower.contains("credits") || lower.contains("frequency") || lower.contains("calls per") ->
                    ClassifiedApiError(
                        category = ApiErrorCategory.RATE_LIMIT,
                        httpCode = 429,
                        title = "Error 429: Rate Limit excedido",
                        message = "Límite de peticiones ($providerLabel): $msg",
                        hint = "Espera unos segundos o reduce la frecuencia de sondeo."
                    )
                else ->
                    ClassifiedApiError(
                        category = ApiErrorCategory.INCOMPATIBLE_FORMAT,
                        httpCode = code,
                        title = "Error del proveedor ($providerLabel)",
                        message = "$providerLabel: $msg",
                        hint = "Verifica el símbolo, los intervalos y los parámetros del endpoint."
                    )
            }
        }

        private fun parseJsonArrayCandles(
            arr: JSONArray,
            spec: CustomProviderEntity,
            timeframeMs: Long,
            nowMs: Long
        ): List<Candle> {
            val out = ArrayList<Candle>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.opt(i) ?: continue
                when (item) {
                    is JSONObject -> {
                        val rawTs = extractField(item, spec.timestampField)?.toString().orEmpty()
                        val tsMs = normalizeTimestamp(rawTs, spec.timestampUnit) ?: continue
                        val o = extractField(item, spec.openField)?.toString()?.toDoubleOrNull() ?: continue
                        val h = extractField(item, spec.highField)?.toString()?.toDoubleOrNull() ?: continue
                        val l = extractField(item, spec.lowField)?.toString()?.toDoubleOrNull() ?: continue
                        val c = extractField(item, spec.closeField)?.toString()?.toDoubleOrNull() ?: continue
                        val v = extractField(item, spec.volumeField)?.toString()?.toDoubleOrNull() ?: 0.0
                        MarketDataRepository.normalizeCandle(
                            Candle(tsMs, o, h, l, c, v, isConfirmed = tsMs + timeframeMs <= nowMs)
                        )?.let { out.add(it) }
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
                        MarketDataRepository.normalizeCandle(
                            Candle(tsMs, o, h, l, c, v, isConfirmed = tsMs + timeframeMs <= nowMs)
                        )?.let { out.add(it) }
                    }
                }
            }
            out.sortBy { it.openTimeMs }
            return out
        }

        private fun parseKeyedTimeSeriesObject(
            obj: JSONObject,
            spec: CustomProviderEntity,
            timeframeMs: Long,
            nowMs: Long
        ): List<Candle> {
            val out = ArrayList<Candle>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val tsKey = keys.next()
                val item = obj.optJSONObject(tsKey) ?: continue
                val fieldTs = if (spec.timestampField.isNotBlank() && spec.timestampField != "timestamp") {
                    extractField(item, spec.timestampField)?.toString()?.takeIf { it.isNotBlank() && it != "null" }
                } else null
                val tsMs = normalizeTimestamp(fieldTs ?: tsKey, spec.timestampUnit) ?: continue
                val o = extractField(item, spec.openField)?.toString()?.toDoubleOrNull() ?: continue
                val h = extractField(item, spec.highField)?.toString()?.toDoubleOrNull() ?: continue
                val l = extractField(item, spec.lowField)?.toString()?.toDoubleOrNull() ?: continue
                val c = extractField(item, spec.closeField)?.toString()?.toDoubleOrNull() ?: continue
                val v = extractField(item, spec.volumeField)?.toString()?.toDoubleOrNull() ?: 0.0
                MarketDataRepository.normalizeCandle(
                    Candle(tsMs, o, h, l, c, v, isConfirmed = tsMs + timeframeMs <= nowMs)
                )?.let { out.add(it) }
            }
            out.sortBy { it.openTimeMs }
            return out
        }

        private fun parseParallelColumnArrays(
            container: JSONObject,
            spec: CustomProviderEntity,
            timeframeMs: Long,
            nowMs: Long
        ): List<Candle> {
            val tsArr = resolveAnyPath(container, spec.timestampField) as? JSONArray ?: return emptyList()
            val oArr = resolveAnyPath(container, spec.openField) as? JSONArray ?: return emptyList()
            val hArr = resolveAnyPath(container, spec.highField) as? JSONArray ?: return emptyList()
            val lArr = resolveAnyPath(container, spec.lowField) as? JSONArray ?: return emptyList()
            val cArr = resolveAnyPath(container, spec.closeField) as? JSONArray ?: return emptyList()
            val vArr = resolveAnyPath(container, spec.volumeField) as? JSONArray
            val count = minOf(tsArr.length(), oArr.length(), hArr.length(), lArr.length(), cArr.length())
            val out = ArrayList<Candle>(count)
            for (i in 0 until count) {
                val rawTs = tsArr.opt(i)?.toString().orEmpty()
                val tsMs = normalizeTimestamp(rawTs, spec.timestampUnit) ?: continue
                val o = oArr.optDouble(i, Double.NaN).takeIf { !it.isNaN() }
                    ?: oArr.opt(i)?.toString()?.toDoubleOrNull() ?: continue
                val h = hArr.optDouble(i, Double.NaN).takeIf { !it.isNaN() }
                    ?: hArr.opt(i)?.toString()?.toDoubleOrNull() ?: continue
                val l = lArr.optDouble(i, Double.NaN).takeIf { !it.isNaN() }
                    ?: lArr.opt(i)?.toString()?.toDoubleOrNull() ?: continue
                val c = cArr.optDouble(i, Double.NaN).takeIf { !it.isNaN() }
                    ?: cArr.opt(i)?.toString()?.toDoubleOrNull() ?: continue
                val v = vArr?.let { va ->
                    va.optDouble(i, Double.NaN).takeIf { !it.isNaN() }
                        ?: va.opt(i)?.toString()?.toDoubleOrNull()
                } ?: 0.0
                MarketDataRepository.normalizeCandle(
                    Candle(tsMs, o, h, l, c, v, isConfirmed = tsMs + timeframeMs <= nowMs)
                )?.let { out.add(it) }
            }
            out.sortBy { it.openTimeMs }
            return out
        }

        private fun extractField(item: JSONObject, fieldPath: String): Any? {
            val clean = fieldPath.trim()
            if (clean.isBlank()) return null
            if (item.has(clean)) return item.opt(clean)
            if (!clean.contains(".")) return null
            return resolveAnyPath(item, clean)
        }

        private fun resolveAnyPath(root: Any, dotPath: String): Any? {
            val parts = dotPath.split(".").filter { it.isNotBlank() }
            if (parts.isEmpty()) return root
            var current: Any? = root
            for (part in parts) {
                current = when (current) {
                    is JSONObject -> when {
                        part == "*" -> findFirstStructuredChild(current)
                        part.endsWith("*") -> findWildcardPrefixChild(current, part.dropLast(1))
                        current.has(part) -> current.opt(part)
                        else -> null
                    }
                    is JSONArray -> part.toIntOrNull()?.let { idx ->
                        if (idx in 0 until current.length()) current.opt(idx) else null
                    }
                    else -> null
                } ?: return null
            }
            return current
        }

        private fun resolveNodePath(root: JSONObject, dotPath: String): Any? =
            resolveAnyPath(root, dotPath)

        private fun findFirstStructuredChild(obj: JSONObject): Any? {
            val keys = obj.keys()
            var firstFallback: Any? = null
            while (keys.hasNext()) {
                val key = keys.next()
                val child = obj.opt(key)
                if (child is JSONArray) return child
                if (child is JSONObject && firstFallback == null) {
                    firstFallback = child
                }
            }
            return firstFallback
        }

        private fun findWildcardPrefixChild(obj: JSONObject, prefix: String): Any? {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key.startsWith(prefix, ignoreCase = true)) {
                    return obj.opt(key)
                }
            }
            return null
        }

        private fun normalizeTimestamp(raw: String, unit: String): Long? {
            val cleaned = raw.trim()
            if (cleaned.isBlank() || cleaned == "null") return null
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
