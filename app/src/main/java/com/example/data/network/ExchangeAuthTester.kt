package com.example.data.network

import com.example.data.local.CustomProviderEntity
import com.example.data.security.LocalCredentialCrypto
import com.example.model.ExchangeId
import com.example.model.Timeframe
import com.example.util.CompatBase64
import com.example.util.CompatTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder

data class AuthTestResult(
    val success: Boolean,
    val statusCode: String,
    val message: String,
    val accountSummary: String = "",
    val errorHint: String = ""
)

/**
 * Verifies user-supplied exchange/broker API credentials against real private account/auth endpoints
 * or runs a live sample candle probe for keyless/custom providers. Never includes raw secret keys in output.
 */
object ExchangeAuthTester {

    suspend fun testConnection(
        providerId: String,
        creds: Map<String, String>,
        isDemo: Boolean,
        customSpec: CustomProviderEntity? = null,
        probeSymbol: String? = null
    ): AuthTestResult = withContext(Dispatchers.IO) {
        if (customSpec != null) {
            return@withContext testCustomProvider(customSpec, creds, probeSymbol)
        }
        runCatching {
            when (providerId) {
                ExchangeId.BITGET_FUTURES.id -> testBitget(creds, isDemo)
                ExchangeId.BITUNIX_FUTURES.id -> testBitunix(creds)
                ExchangeId.BYBIT_LINEAR.id -> testBybit(creds, isDemo)
                ExchangeId.BINANCE_SPOT.id -> testBinance(creds, isDemo)
                ExchangeId.OKX_SWAP.id -> testOkx(creds, isDemo)
                ExchangeId.COINBASE.id -> testCoinbase(creds)
                ExchangeId.ALPACA.id -> testAlpaca(creds, isDemo)
                "SIMPLEFX" -> testSimpleFx(creds)
                "OANDA_V20" -> testOanda(creds, isDemo)
                "KRAKEN" -> testKraken(creds)
                "KUCOIN" -> testKuCoin(creds)
                "MEXC" -> testMexc(creds)
                "GATE_IO" -> testGateIo(creds)
                "BINGX" -> testBingX(creds)
                "TWELVE_DATA" -> testTwelveData(creds)
                "FINNHUB" -> testFinnhub(creds)
                "ALPHA_VANTAGE" -> testAlphaVantage(creds)
                ExchangeId.INDICES.id -> AuthTestResult(
                    true,
                    "OK",
                    "Fuente pública lista (sin credenciales)",
                    "Yahoo Finance: Oro (GC=F), US30 (^DJI), SPX500 (^GSPC), NAS100 (^NDX)"
                )
                else -> AuthTestResult(false, "ERROR", "Proveedor desconocido: $providerId")
            }
        }.getOrElse { ex ->
            val label = ProviderCatalog.shortNameFor(providerId)
            val classified = ApiErrorClassifier.fromThrowable(label, ex)
            AuthTestResult(
                success = false,
                statusCode = "ERROR",
                message = classified.message,
                accountSummary = classified.title,
                errorHint = classified.hint
            )
        }
    }

    private fun failHttp(
        providerName: String,
        httpCode: Int,
        rawBody: String = "",
        retryAfterSec: Int? = null
    ): AuthTestResult {
        val classified = ApiErrorClassifier.fromHttp(providerName, httpCode, rawBody, retryAfterSec)
        return AuthTestResult(
            success = false,
            statusCode = "ERROR",
            message = classified.message,
            accountSummary = classified.title,
            errorHint = classified.hint
        )
    }

    private fun testBitget(creds: Map<String, String>, isDemo: Boolean): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        val pass = creds["passphrase"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank() || pass.isBlank()) {
            return AuthTestResult(false, "ERROR", "Bitget requiere API Key, Secret Key y Passphrase")
        }
        val ts = System.currentTimeMillis().toString()
        val requestPath = "/api/v2/mix/account/accounts?productType=USDT-FUTURES"
        val sign = CryptoSigner.hmacSha256Base64(secret, "${ts}GET$requestPath")
        val reqBuilder = Request.Builder()
            .url("https://api.bitget.com$requestPath")
            .header("ACCESS-KEY", key)
            .header("ACCESS-SIGN", sign)
            .header("ACCESS-TIMESTAMP", ts)
            .header("ACCESS-PASSPHRASE", pass)
            .header("Content-Type", "application/json")
            .header("locale", "en-US")
            .get()
        if (isDemo) reqBuilder.header("paptrading", "1")
        NetworkClient.httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("Bitget", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            val root = JSONObject(raw)
            val code = root.optString("code")
            if (code != "00000") {
                return AuthTestResult(false, "ERROR", "Bitget ($code): ${root.optString("msg", code)}")
            }
            val count = root.optJSONArray("data")?.length() ?: 0
            val envTag = if (isDemo) "Demo" else "Live"
            return AuthTestResult(true, "OK", "Bitget $envTag verificado (${resp.code})", "$count cuentas/activos activos")
        }
    }

    private fun testBitunix(creds: Map<String, String>): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank()) {
            return AuthTestResult(false, "ERROR", "Bitunix requiere API Key y Secret Key")
        }
        val nonce = LocalCredentialCrypto.randomNonceHex(16)
        val ts = System.currentTimeMillis().toString()
        val queryParams = mapOf("marginCoin" to "USDT")
        val sign = CryptoSigner.bitunixDoubleSha256Sign(nonce, ts, key, secret, queryParams, "")
        val req = Request.Builder()
            .url("https://fapi.bitunix.com/api/v1/futures/account?marginCoin=USDT")
            .header("api-key", key)
            .header("nonce", nonce)
            .header("timestamp", ts)
            .header("sign", sign)
            .header("Content-Type", "application/json")
            .get()
            .build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("Bitunix", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            val root = JSONObject(raw)
            if (root.optInt("code", -1) != 0) {
                return AuthTestResult(false, "ERROR", "Bitunix (${resp.code}): ${root.optString("msg")}")
            }
            val data = root.optJSONObject("data")
            val avail = data?.optString("available", data.optString("marginCoin", "USDT")).orEmpty()
            return AuthTestResult(true, "OK", "Bitunix Futures conectado (SHA-256)", "USDT Disponible: $avail")
        }
    }

    private fun testBybit(creds: Map<String, String>, isDemo: Boolean): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank()) {
            return AuthTestResult(true, "OK", "Bybit v5 feed público activo (sin API Key)", "Perpetuos USDT listos")
        }
        val host = if (isDemo) "api-testnet.bybit.com" else "api.bybit.com"
        val ts = System.currentTimeMillis().toString()
        val recv = "5000"
        val qs = "accountType=UNIFIED"
        val sign = CryptoSigner.hmacSha256Hex(secret, "$ts$key$recv$qs")
        val req = Request.Builder()
            .url("https://$host/v5/account/wallet-balance?$qs")
            .header("X-BAPI-API-KEY", key)
            .header("X-BAPI-TIMESTAMP", ts)
            .header("X-BAPI-RECV-WINDOW", recv)
            .header("X-BAPI-SIGN", sign)
            .get()
            .build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("Bybit", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            val root = JSONObject(raw)
            if (root.optInt("retCode", -1) != 0) {
                return AuthTestResult(false, "ERROR", "Bybit: ${root.optString("retMsg")}")
            }
            val env = if (isDemo) "Testnet" else "Live"
            return AuthTestResult(true, "OK", "Bybit $env verificado", "Unified Account OK")
        }
    }

    private fun testBinance(creds: Map<String, String>, isDemo: Boolean): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank()) {
            return AuthTestResult(true, "OK", "Binance Spot feed público activo (sin API Key)", "Klines + WebSocket listos")
        }
        val host = if (isDemo) "testnet.binance.vision" else "api.binance.com"
        val ts = System.currentTimeMillis().toString()
        val qs = "timestamp=$ts"
        val sig = CryptoSigner.hmacSha256Hex(secret, qs)
        val req = Request.Builder()
            .url("https://$host/api/v3/account?$qs&signature=$sig")
            .header("X-MBX-APIKEY", key)
            .get()
            .build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("Binance Spot", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            return AuthTestResult(true, "OK", "Binance Spot conectado", "Balances OK")
        }
    }

    private fun testOkx(creds: Map<String, String>, isDemo: Boolean): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        val pass = creds["passphrase"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank() || pass.isBlank()) {
            return AuthTestResult(false, "ERROR", "OKX requiere API Key, Secret y Passphrase")
        }
        val iso = CompatTime.formatIsoUtc(System.currentTimeMillis())
        val path = "/api/v5/account/balance"
        val sign = CryptoSigner.hmacSha256Base64(secret, "${iso}GET$path")
        val reqBuilder = Request.Builder()
            .url("https://www.okx.com$path")
            .header("OK-ACCESS-KEY", key)
            .header("OK-ACCESS-SIGN", sign)
            .header("OK-ACCESS-TIMESTAMP", iso)
            .header("OK-ACCESS-PASSPHRASE", pass)
            .get()
        if (isDemo) reqBuilder.header("x-simulated-trading", "1")
        NetworkClient.httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("OKX", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            val root = JSONObject(raw)
            if (root.optString("code") != "0") {
                return AuthTestResult(false, "ERROR", "OKX: ${root.optString("msg")}")
            }
            return AuthTestResult(true, "OK", "OKX v5 conectado", if (isDemo) "Demo Trading OK" else "Live Account OK")
        }
    }

    private fun testSimpleFx(creds: Map<String, String>): AuthTestResult {
        val clientId = creds["clientId"].orEmpty().trim()
        val clientSecret = creds["clientSecret"].orEmpty().trim()
        if (clientId.isBlank() || clientSecret.isBlank()) {
            val req = Request.Builder()
                .url("https://candles-core.simplefx.com/api/v3/candles?symbol=BTCUSD&cPeriod=300&timeFrom=${(System.currentTimeMillis() / 1000L) - 3600L}&timeTo=${System.currentTimeMillis() / 1000L}")
                .get().build()
            NetworkClient.httpClient.newCall(req).execute().use { resp ->
                return if (resp.isSuccessful) {
                    AuthTestResult(true, "OK", "Feed público SimpleFX activo (sin claves de cuenta)", "Public Candles + WS")
                } else {
                    failHttp("SimpleFX", resp.code, resp.body?.string().orEmpty(), resp.header("Retry-After")?.toIntOrNull())
                }
            }
        }
        val body = JSONObject().put("clientId", clientId).put("clientSecret", clientSecret)
            .toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val authReq = Request.Builder().url("https://rest.simplefx.com/api/v3/auth/key").post(body).build()
        val token = NetworkClient.httpClient.newCall(authReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("SimpleFX Auth", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            val root = JSONObject(raw)
            root.optJSONObject("data")?.optString("token") ?: root.optString("token")
        }
        if (token.isBlank()) return AuthTestResult(false, "ERROR", "SimpleFX no devolvió Bearer token")

        val acctReq = Request.Builder()
            .url("https://rest.simplefx.com/api/v3/accounts")
            .header("Authorization", "Bearer $token")
            .get().build()
        NetworkClient.httpClient.newCall(acctReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("SimpleFX Accounts", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            val root = JSONObject(raw)
            val count = root.optJSONArray("data")?.length() ?: 0
            return AuthTestResult(true, "OK", "SimpleFX API v3 autenticado", "$count cuentas conectadas")
        }
    }

    private fun testOanda(creds: Map<String, String>, isDemo: Boolean): AuthTestResult {
        val token = creds["apiKey"].orEmpty().trim()
        if (token.isBlank()) return AuthTestResult(false, "ERROR", "OANDA requiere Personal Access Token")
        val host = if (isDemo) "api-fxpractice.oanda.com" else "api-fxtrade.oanda.com"
        val req = Request.Builder()
            .url("https://$host/v3/accounts")
            .header("Authorization", "Bearer $token")
            .get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("OANDA", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            val count = runCatching { JSONObject(raw).optJSONArray("accounts")?.length() ?: 0 }.getOrDefault(0)
            return AuthTestResult(true, "OK", "OANDA v20 conectado", "$count cuentas (${if (isDemo) "Practice" else "Live"})")
        }
    }

    private fun testKraken(creds: Map<String, String>): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank()) {
            return AuthTestResult(true, "OK", "Kraken feed público activo", "OHLC + WS v2 listos")
        }
        val path = "/0/private/Balance"
        val nonce = System.currentTimeMillis().toString()
        val postData = "nonce=$nonce"
        val sha256 = java.security.MessageDigest.getInstance("SHA-256")
            .digest((nonce + postData).toByteArray(Charsets.UTF_8))
        val message = path.toByteArray(Charsets.UTF_8) + sha256
        val secretBytes = runCatching { CompatBase64.decode(secret) }.getOrElse {
            return AuthTestResult(false, "ERROR", "Kraken Secret debe ser Base64 válido")
        }
        val sig = CryptoSigner.hmacSha512Base64(secretBytes, message)
        val req = Request.Builder()
            .url("https://api.kraken.com$path")
            .header("API-Key", key)
            .header("API-Sign", sig)
            .post(postData.toRequestBody("application/x-www-form-urlencoded".toMediaType()))
            .build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("Kraken", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            val root = JSONObject(raw)
            val errs = root.optJSONArray("error")
            if (errs != null && errs.length() > 0) {
                return AuthTestResult(false, "ERROR", "Kraken: ${errs.optString(0)}")
            }
            return AuthTestResult(true, "OK", "Kraken privado verificado", "Balance API OK")
        }
    }

    private fun testKuCoin(creds: Map<String, String>): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        val pass = creds["passphrase"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank() || pass.isBlank()) {
            return AuthTestResult(true, "OK", "KuCoin velas públicas activas", "Spot API lista")
        }
        val ts = System.currentTimeMillis().toString()
        val endpoint = "/api/v1/accounts"
        val sig = CryptoSigner.hmacSha256Base64(secret, "${ts}GET$endpoint")
        val passSign = CryptoSigner.hmacSha256Base64(secret, pass)
        val req = Request.Builder()
            .url("https://api.kucoin.com$endpoint")
            .header("KC-API-KEY", key)
            .header("KC-API-SIGN", sig)
            .header("KC-API-TIMESTAMP", ts)
            .header("KC-API-PASSPHRASE", passSign)
            .header("KC-API-KEY-VERSION", "2")
            .get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("KuCoin", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            val root = JSONObject(raw)
            if (root.optString("code") != "200000") {
                return AuthTestResult(false, "ERROR", "KuCoin: ${root.optString("msg")}")
            }
            return AuthTestResult(true, "OK", "KuCoin v2 conectado", "Cuentas verificadas")
        }
    }

    private fun testMexc(creds: Map<String, String>): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank()) {
            return AuthTestResult(true, "OK", "MEXC velas públicas activas", "Spot API lista")
        }
        val ts = System.currentTimeMillis().toString()
        val qs = "timestamp=$ts"
        val sig = CryptoSigner.hmacSha256Hex(secret, qs)
        val req = Request.Builder()
            .url("https://api.mexc.com/api/v3/account?$qs&signature=$sig")
            .header("X-MEXC-APIKEY", key)
            .get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) return failHttp("MEXC", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            return AuthTestResult(true, "OK", "MEXC API conectado", "Cuenta Spot OK")
        }
    }

    private fun testGateIo(creds: Map<String, String>): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank()) {
            return AuthTestResult(true, "OK", "Gate.io velas públicas activas", "Spot v4 API lista")
        }
        val ts = (System.currentTimeMillis() / 1000L).toString()
        val path = "/api/v4/spot/accounts"
        val bodyHash = CryptoSigner.sha512Hex("")
        val payload = "GET\n$path\n\n$bodyHash\n$ts"
        val sign = CryptoSigner.hmacSha512Hex(secret, payload)
        val req = Request.Builder()
            .url("https://api.gateio.ws$path")
            .header("KEY", key)
            .header("SIGN", sign)
            .header("Timestamp", ts)
            .get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) return failHttp("Gate.io", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            return AuthTestResult(true, "OK", "Gate.io v4 conectado", "Cuentas Spot OK")
        }
    }

    private fun testBingX(creds: Map<String, String>): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank()) {
            return AuthTestResult(true, "OK", "BingX velas públicas activas", "Swap v2 API lista")
        }
        val ts = System.currentTimeMillis().toString()
        val qs = "timestamp=$ts"
        val sig = CryptoSigner.hmacSha256Hex(secret, qs)
        val req = Request.Builder()
            .url("https://open-api.bingx.com/openApi/swap/v2/user/balance?$qs&signature=$sig")
            .header("X-BX-APIKEY", key)
            .get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) return failHttp("BingX", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            val root = JSONObject(raw)
            if (root.optInt("code", -1) != 0) {
                return AuthTestResult(false, "ERROR", "BingX: ${root.optString("msg")}")
            }
            return AuthTestResult(true, "OK", "BingX Swap conectado", "Balance API OK")
        }
    }

    private fun testTwelveData(creds: Map<String, String>): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        if (key.isBlank()) return AuthTestResult(false, "ERROR", "Ingresa tu API Key gratuita de Twelve Data")
        val req = Request.Builder()
            .url("https://api.twelvedata.com/time_series?symbol=BTC/USD&interval=5min&outputsize=5&apikey=${URLEncoder.encode(key, "UTF-8")}")
            .get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) return failHttp("Twelve Data", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            val root = JSONObject(raw)
            if (root.optString("status") == "error") {
                val code = root.optInt("code", 401)
                return failHttp("Twelve Data", if (code == 401 || code == 429) code else 400, raw)
            }
            val bars = root.optJSONArray("values")?.length() ?: 0
            return AuthTestResult(true, "OK", "Twelve Data verificado", "$bars velas BTC/USD recibidas")
        }
    }

    private fun testFinnhub(creds: Map<String, String>): AuthTestResult {
        val token = creds["apiKey"].orEmpty().trim()
        if (token.isBlank()) return AuthTestResult(false, "ERROR", "Ingresa tu Token gratuito de Finnhub")
        val req = Request.Builder()
            .url("https://finnhub.io/api/v1/quote?symbol=AAPL")
            .header("X-Finnhub-Token", token)
            .get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) return failHttp("Finnhub", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            val price = JSONObject(raw).optDouble("c", Double.NaN)
            return AuthTestResult(true, "OK", "Finnhub Token verificado", "AAPL Ref: $price")
        }
    }

    private fun testAlphaVantage(creds: Map<String, String>): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        if (key.isBlank()) return AuthTestResult(false, "ERROR", "Ingresa tu API Key gratuita de Alpha Vantage")
        val req = Request.Builder()
            .url("https://www.alphavantage.co/query?function=GLOBAL_QUOTE&symbol=SPY&apikey=${URLEncoder.encode(key, "UTF-8")}")
            .get().build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) return failHttp("Alpha Vantage", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            val root = JSONObject(raw)
            val note = root.optString("Note").ifBlank { root.optString("Information") }.ifBlank { root.optString("Error Message") }
            if (note.isNotBlank()) {
                val inferredCode = if (note.contains("rate limit", ignoreCase = true) || note.contains("frequency", ignoreCase = true)) 429 else 401
                return failHttp("Alpha Vantage", inferredCode, raw)
            }
            val price = root.optJSONObject("Global Quote")?.optString("05. price").orEmpty()
            return AuthTestResult(true, "OK", "Alpha Vantage verificado", "SPY Ref: $price")
        }
    }

    private fun testCoinbase(creds: Map<String, String>): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        val pass = creds["passphrase"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank() || pass.isBlank()) {
            val req = Request.Builder()
                .url("https://api.exchange.coinbase.com/products/BTC-USD/ticker")
                .header("Accept", "application/json")
                .header("User-Agent", "TradeCanvas-Android/1.0")
                .get()
                .build()
            NetworkClient.httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return failHttp("Coinbase", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
                }
                val price = JSONObject(raw).optString("price", "")
                return AuthTestResult(true, "OK", "Coinbase Exchange feed público activo", "BTC-USD Ref: $price")
            }
        }
        val ts = (System.currentTimeMillis() / 1000L).toString()
        val requestPath = "/accounts"
        val secretBytes = runCatching { CompatBase64.decode(secret) }.getOrElse {
            return AuthTestResult(false, "ERROR", "Coinbase Secret debe ser Base64 válido")
        }
        val mac = javax.crypto.Mac.getInstance("HmacSHA256")
        mac.init(javax.crypto.spec.SecretKeySpec(secretBytes, "HmacSHA256"))
        val sign = CompatBase64.encodeToString(
            mac.doFinal("${ts}GET$requestPath".toByteArray(Charsets.UTF_8))
        )
        val req = Request.Builder()
            .url("https://api.exchange.coinbase.com$requestPath")
            .header("CB-ACCESS-KEY", key)
            .header("CB-ACCESS-SIGN", sign)
            .header("CB-ACCESS-TIMESTAMP", ts)
            .header("CB-ACCESS-PASSPHRASE", pass)
            .header("User-Agent", "TradeCanvas-Android/1.0")
            .get()
            .build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("Coinbase", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            return AuthTestResult(true, "OK", "Coinbase Exchange autenticado", "Cuentas verificadas")
        }
    }

    private fun testAlpaca(creds: Map<String, String>, isDemo: Boolean): AuthTestResult {
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank()) {
            return AuthTestResult(false, "ERROR", "Alpaca requiere APCA-API-KEY-ID y APCA-API-SECRET-KEY")
        }
        val host = if (isDemo) "paper-api.alpaca.markets" else "api.alpaca.markets"
        val req = Request.Builder()
            .url("https://$host/v2/account")
            .header("APCA-API-KEY-ID", key)
            .header("APCA-API-SECRET-KEY", secret)
            .header("Accept", "application/json")
            .get()
            .build()
        NetworkClient.httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return failHttp("Alpaca", resp.code, raw, resp.header("Retry-After")?.toIntOrNull())
            }
            val obj = JSONObject(raw)
            val status = obj.optString("status", "ACTIVE")
            val equity = obj.optString("equity", "")
            val currency = obj.optString("currency", "USD")
            val envLabel = if (isDemo) "Paper" else "Live"
            return AuthTestResult(
                true,
                "OK",
                "Alpaca $envLabel conectado",
                "$status • Equity: $equity $currency".trim()
            )
        }
    }

    private suspend fun testCustomProvider(
        spec: CustomProviderEntity,
        creds: Map<String, String>,
        probeSymbol: String? = null
    ): AuthTestResult {
        val effectiveSymbol = probeSymbol?.trim()?.takeIf { it.isNotBlank() }
            ?: creds["__probeSymbol"]?.trim()?.takeIf { it.isNotBlank() }
            ?: CustomProviderPresetCatalog.probeSymbolFor(spec)
        val cleanCreds = creds.filterKeys { it != "__probeSymbol" }
        val providerLabel = spec.shortName.ifBlank { spec.name }.ifBlank { "Custom API" }

        return runCatching {
            val adapter = DynamicRestExchangeAdapter(spec) { cleanCreds }
            val bars = adapter.fetchCandlesPage(effectiveSymbol, Timeframe.M5, limit = 20, endTimeMs = null)
            if (bars.isEmpty()) {
                val classified = ClassifiedApiError(
                    category = ApiErrorCategory.INCOMPATIBLE_FORMAT,
                    httpCode = null,
                    title = "Formato de respuesta incompatible",
                    message = "Formato de respuesta incompatible ($providerLabel): 0 velas para $effectiveSymbol",
                    hint = "Revisa 'Ruta array JSON' y el mapeo de campos T / O / H / L / C / V."
                )
                AuthTestResult(
                    success = false,
                    statusCode = "ERROR",
                    message = classified.message,
                    accountSummary = classified.title,
                    errorHint = classified.hint
                )
            } else {
                AuthTestResult(
                    success = true,
                    statusCode = "OK",
                    message = "$providerLabel verificado ($effectiveSymbol)",
                    accountSummary = "${bars.size} velas • Último: ${bars.last().close}"
                )
            }
        }.getOrElse { ex ->
            val classified = ApiErrorClassifier.fromThrowable(providerLabel, ex)
            AuthTestResult(
                success = false,
                statusCode = "ERROR",
                message = classified.message,
                accountSummary = classified.title,
                errorHint = classified.hint
            )
        }
    }
}
