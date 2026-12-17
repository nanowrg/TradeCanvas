package com.example.data.network

import com.example.data.local.ApiConnectionDao
import com.example.data.security.LocalCredentialCrypto
import com.example.model.AssetClass
import com.example.model.ExchangeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.pow

data class MarketTickerQuote(
    val providerId: String,
    val symbol: String,
    val lastPrice: Double,
    val change24hPct: Double,
    val priceChange24h: Double? = null,
    val high24h: Double? = null,
    val low24h: Double? = null,
    val volume24hQuote: Double? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class RemoteSymbolEntry(
    val providerId: String,
    val providerShortName: String,
    val symbol: String,
    val displayName: String,
    val baseAsset: String,
    val quoteAsset: String,
    val description: String,
    val assetClass: AssetClass,
    val minTick: Double
) {
    val searchKey: String = buildSearchKey(
        symbol = symbol,
        displayName = displayName,
        baseAsset = baseAsset,
        description = description,
        providerShortName = providerShortName
    )

    companion object {
        fun buildSearchKey(
            symbol: String,
            displayName: String,
            baseAsset: String,
            description: String,
            providerShortName: String
        ): String {
            val cleanBase = baseAsset.uppercase()
                .removeSuffix("USDT")
                .removeSuffix("USDC")
                .removeSuffix("USD")
                .removePrefix("1000")
            val alias = SymbolCatalogService.coinAliasFor(cleanBase)
            return "${symbol.uppercase()}|${displayName.uppercase()}|${baseAsset.uppercase()}|${description.uppercase()}|${providerShortName.uppercase()}|$alias"
        }
    }
}

/**
 * Fetches, normalizes, and caches exchange trading pair catalogs in memory with a 10-minute TTL
 * and curated fallback pairs so typing prefixes ("bt") or full names ("bitcoin") always works instantly.
 */
class SymbolCatalogService(
    private val apiConnectionDao: ApiConnectionDao? = null
) {
    private data class CachedList(
        val fetchedAtMs: Long,
        val items: List<RemoteSymbolEntry>
    )

    private data class CachedTickerMap(
        val fetchedAtMs: Long,
        val quotes: Map<String, MarketTickerQuote>
    )

    private val cache = ConcurrentHashMap<String, CachedList>()
    private val mutexes = ConcurrentHashMap<String, Mutex>()
    private val tickerCache = ConcurrentHashMap<String, CachedTickerMap>()
    private val tickerMutexes = ConcurrentHashMap<String, Mutex>()

    suspend fun getTickersForProviders(
        providerIds: Set<String>,
        forceRefresh: Boolean = false
    ): Map<String, MarketTickerQuote> = withContext(Dispatchers.IO) {
        val supported = providerIds.filter { it in SUPPORTED_TICKER_PROVIDERS }
        if (supported.isEmpty()) return@withContext emptyMap()

        val maps = coroutineScope {
            supported.map { pid ->
                async {
                    runCatching { loadProviderTickers(pid, forceRefresh) }
                        .getOrDefault(emptyMap())
                }
            }.awaitAll()
        }
        val merged = LinkedHashMap<String, MarketTickerQuote>(256)
        for (m in maps) {
            merged.putAll(m)
        }
        merged
    }

    private suspend fun loadProviderTickers(
        providerId: String,
        forceRefresh: Boolean
    ): Map<String, MarketTickerQuote> {
        val now = System.currentTimeMillis()
        val existing = tickerCache[providerId]
        if (!forceRefresh && existing != null && (now - existing.fetchedAtMs) < TICKER_TTL_MS && existing.quotes.isNotEmpty()) {
            return existing.quotes
        }
        val lock = tickerMutexes.getOrPut(providerId) { Mutex() }
        return lock.withLock {
            val recheck = tickerCache[providerId]
            if (!forceRefresh && recheck != null && (System.currentTimeMillis() - recheck.fetchedAtMs) < TICKER_TTL_MS && recheck.quotes.isNotEmpty()) {
                return@withLock recheck.quotes
            }
            val fetched = when (providerId) {
                ExchangeId.BITGET_FUTURES.id -> fetchBitgetFuturesTickers()
                ExchangeId.BINANCE_SPOT.id -> fetchBinanceSpotTickers()
                ExchangeId.BYBIT_LINEAR.id -> fetchBybitLinearTickers()
                ExchangeId.OKX_SWAP.id -> fetchOkxSwapTickers()
                ExchangeId.INDICES.id -> fetchIndicesTickers()
                else -> emptyMap()
            }
            if (fetched.isNotEmpty()) {
                tickerCache[providerId] = CachedTickerMap(System.currentTimeMillis(), fetched)
                fetched
            } else {
                recheck?.quotes ?: emptyMap()
            }
        }
    }

    private fun fetchBitgetFuturesTickers(): Map<String, MarketTickerQuote> {
        val req = Request.Builder()
            .url("https://api.bitget.com/api/v2/mix/market/tickers?productType=USDT-FUTURES")
            .header("Accept", "application/json")
            .get()
            .build()
        return NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyMap()
            parseBitgetFuturesTickersJson(resp.body?.string().orEmpty())
        }
    }

    private fun fetchBinanceSpotTickers(): Map<String, MarketTickerQuote> {
        val hosts = listOf(
            "https://api.binance.com/api/v3/ticker/24hr",
            "https://data-api.binance.vision/api/v3/ticker/24hr"
        )
        for (url in hosts) {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
                .build()
            val parsed = runCatching {
                NetworkClient.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) emptyMap()
                    else parseBinanceTickersJson(resp.body?.string().orEmpty())
                }
            }.getOrDefault(emptyMap())
            if (parsed.isNotEmpty()) return parsed
        }
        return emptyMap()
    }

    private fun fetchBybitLinearTickers(): Map<String, MarketTickerQuote> {
        val hosts = listOf("https://api.bybit.com", "https://api.bytick.com")
        for (host in hosts) {
            val req = Request.Builder()
                .url("$host/v5/market/tickers?category=linear")
                .header("Accept", "application/json")
                .get()
                .build()
            val parsed = runCatching {
                NetworkClient.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) emptyMap()
                    else parseBybitTickersJson(resp.body?.string().orEmpty())
                }
            }.getOrDefault(emptyMap())
            if (parsed.isNotEmpty()) return parsed
        }
        return emptyMap()
    }

    private fun fetchOkxSwapTickers(): Map<String, MarketTickerQuote> {
        val req = Request.Builder()
            .url("https://www.okx.com/api/v5/market/tickers?instType=SWAP")
            .header("Accept", "application/json")
            .get()
            .build()
        return NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyMap()
            parseOkxTickersJson(resp.body?.string().orEmpty())
        }
    }

    private suspend fun fetchIndicesTickers(): Map<String, MarketTickerQuote> = coroutineScope {
        val symbols = listOf(
            "GC=F", "^GSPC", "^NDX", "^DJI", "^GDAXI", "^RUT",
            "EURUSD=X", "GBPUSD=X", "USDJPY=X", "AUDUSD=X", "USDCAD=X", "USDCHF=X"
        )
        val pid = ExchangeId.INDICES.id
        val quotes = symbols.map { sym ->
            async(Dispatchers.IO) {
                val encoded = java.net.URLEncoder.encode(sym, "UTF-8")
                for (host in listOf("query1.finance.yahoo.com", "query2.finance.yahoo.com")) {
                    val req = Request.Builder()
                        .url("https://$host/v8/finance/chart/$encoded?interval=1d&range=5d")
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                        .header("Accept", "application/json")
                        .header("Referer", "https://finance.yahoo.com/")
                        .get()
                        .build()
                    val parsed = runCatching {
                        NetworkClient.httpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) null
                            else IndexAdapter.parseYahooQuoteFromChartJson(pid, sym, resp.body?.string().orEmpty())
                        }
                    }.getOrNull()
                    if (parsed != null) return@async parsed
                }
                null
            }
        }.awaitAll().filterNotNull()
        quotes.associateBy { tickerKey(pid, it.symbol) }
    }

    suspend fun getCatalogForProviders(
        providerIds: Set<String>,
        forceRefresh: Boolean = false
    ): List<RemoteSymbolEntry> = withContext(Dispatchers.IO) {
        val supported = providerIds.filter { it in SUPPORTED_CATALOG_PROVIDERS }
        if (supported.isEmpty()) return@withContext emptyList()

        val lists = coroutineScope {
            supported.map { pid ->
                async {
                    runCatching { loadProviderCatalog(pid, forceRefresh) }
                        .getOrElse { fallbackCatalogFor(pid) }
                }
            }.awaitAll()
        }
        lists.flatten()
    }

    private suspend fun loadProviderCatalog(providerId: String, forceRefresh: Boolean): List<RemoteSymbolEntry> {
        val now = System.currentTimeMillis()
        val existing = cache[providerId]
        if (!forceRefresh && existing != null && (now - existing.fetchedAtMs) < CACHE_TTL_MS && existing.items.isNotEmpty()) {
            return existing.items
        }
        val lock = mutexes.getOrPut(providerId) { Mutex() }
        return lock.withLock {
            val recheck = cache[providerId]
            if (!forceRefresh && recheck != null && (System.currentTimeMillis() - recheck.fetchedAtMs) < CACHE_TTL_MS && recheck.items.isNotEmpty()) {
                return@withLock recheck.items
            }
            val fetched = when (providerId) {
                ExchangeId.BITGET_FUTURES.id -> fetchBitgetFuturesCatalog()
                ExchangeId.BINANCE_SPOT.id -> fetchBinanceSpotCatalog()
                ExchangeId.BYBIT_LINEAR.id -> fetchBybitLinearCatalog()
                ExchangeId.COINBASE.id -> fetchCoinbaseCatalog()
                ExchangeId.ALPACA.id -> fetchAlpacaCatalog()
                ExchangeId.INDICES.id -> fallbackCatalogFor(ExchangeId.INDICES.id)
                "SIMPLEFX" -> fetchSimpleFxCatalog()
                else -> emptyList()
            }
            val fallback = fallbackCatalogFor(providerId)
            val merged = if (fetched.isNotEmpty()) {
                val existingKeys = fetched.mapTo(HashSet(fetched.size)) { it.symbol.uppercase() }
                val extras = fallback.filter { it.symbol.uppercase() !in existingKeys }
                if (extras.isEmpty()) fetched else fetched + extras
            } else {
                fallback
            }
            if (merged.isNotEmpty()) {
                cache[providerId] = CachedList(System.currentTimeMillis(), merged)
                merged
            } else {
                recheck?.items ?: emptyList()
            }
        }
    }

    private fun fetchBitgetFuturesCatalog(): List<RemoteSymbolEntry> {
        val req = Request.Builder()
            .url("https://api.bitget.com/api/v2/mix/market/contracts?productType=USDT-FUTURES")
            .header("Accept", "application/json")
            .get()
            .build()
        return NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            parseBitgetFuturesCatalogJson(resp.body?.string().orEmpty())
        }
    }

    private fun fetchBinanceSpotCatalog(): List<RemoteSymbolEntry> {
        val hosts = listOf(
            "https://api.binance.com/api/v3/exchangeInfo",
            "https://data-api.binance.vision/api/v3/exchangeInfo"
        )
        for (url in hosts) {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
                .build()
            val parsed = runCatching {
                NetworkClient.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) emptyList()
                    else parseBinanceSpotCatalogJson(resp.body?.string().orEmpty())
                }
            }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return parsed
        }
        return emptyList()
    }

    private fun fetchBybitLinearCatalog(): List<RemoteSymbolEntry> {
        val hosts = listOf("https://api.bybit.com", "https://api.bytick.com")
        for (host in hosts) {
            val req = Request.Builder()
                .url("$host/v5/market/instruments-info?category=linear&limit=500")
                .header("Accept", "application/json")
                .get()
                .build()
            val parsed = runCatching {
                NetworkClient.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) emptyList()
                    else parseBybitLinearCatalogJson(resp.body?.string().orEmpty())
                }
            }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return parsed
        }
        return emptyList()
    }

    private fun fetchCoinbaseCatalog(): List<RemoteSymbolEntry> {
        val req = Request.Builder()
            .url("https://api.exchange.coinbase.com/products")
            .header("Accept", "application/json")
            .header("User-Agent", "TradeCanvas-Android/1.0")
            .get()
            .build()
        return NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            parseCoinbaseCatalogJson(resp.body?.string().orEmpty())
        }
    }

    private suspend fun fetchAlpacaCatalog(): List<RemoteSymbolEntry> {
        val conn = apiConnectionDao?.getById(ExchangeId.ALPACA.id) ?: return emptyList()
        val creds = LocalCredentialCrypto.decryptMap(conn.encryptedPayload)
        val key = creds["apiKey"].orEmpty().trim()
        val secret = creds["apiSecret"].orEmpty().trim()
        if (key.isBlank() || secret.isBlank()) return emptyList()
        val host = if (conn.environment.equals("DEMO", ignoreCase = true)) {
            "https://paper-api.alpaca.markets"
        } else {
            "https://api.alpaca.markets"
        }
        val req = Request.Builder()
            .url("$host/v2/assets?status=active&asset_class=us_equity")
            .header("APCA-API-KEY-ID", key)
            .header("APCA-API-SECRET-KEY", secret)
            .header("Accept", "application/json")
            .get()
            .build()
        return NetworkClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            parseAlpacaAssetsCatalogJson(resp.body?.string().orEmpty())
        }
    }

    private fun fetchSimpleFxCatalog(): List<RemoteSymbolEntry> {
        val req = Request.Builder()
            .url("https://rest.simplefx.com/utils/instruments.json")
            .header("Accept", "application/json")
            .get()
            .build()
        return runCatching {
            NetworkClient.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                parseSimpleFxCatalogJson(resp.body?.string().orEmpty())
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val CACHE_TTL_MS = 10 * 60 * 1000L
        private const val TICKER_TTL_MS = 20_000L

        fun tickerKey(providerId: String, symbol: String): String =
            "${providerId.uppercase()}|${symbol.uppercase()}"

        val SUPPORTED_TICKER_PROVIDERS: Set<String> = setOf(
            ExchangeId.BITGET_FUTURES.id,
            ExchangeId.BINANCE_SPOT.id,
            ExchangeId.BYBIT_LINEAR.id,
            ExchangeId.OKX_SWAP.id,
            ExchangeId.INDICES.id
        )

        val SUPPORTED_CATALOG_PROVIDERS: Set<String> = setOf(
            ExchangeId.BITGET_FUTURES.id,
            ExchangeId.BINANCE_SPOT.id,
            ExchangeId.BYBIT_LINEAR.id,
            ExchangeId.COINBASE.id,
            ExchangeId.ALPACA.id,
            ExchangeId.INDICES.id,
            "SIMPLEFX"
        )

        private val COIN_FULL_NAMES: Map<String, String> = mapOf(
            "BTC" to "BITCOIN XBT",
            "XBT" to "BITCOIN BTC",
            "ETH" to "ETHEREUM ETHER",
            "SOL" to "SOLANA",
            "BNB" to "BINANCE COIN BNB",
            "XRP" to "RIPPLE XRP",
            "ADA" to "CARDANO",
            "DOGE" to "DOGECOIN",
            "AVAX" to "AVALANCHE",
            "DOT" to "POLKADOT",
            "LINK" to "CHAINLINK",
            "MATIC" to "POLYGON POL",
            "POL" to "POLYGON MATIC",
            "SUI" to "SUI NETWORK",
            "TON" to "TONCOIN TELEGRAM",
            "TRX" to "TRON",
            "LTC" to "LITECOIN",
            "BCH" to "BITCOIN CASH",
            "NEAR" to "NEAR PROTOCOL",
            "APT" to "APTOS",
            "ARB" to "ARBITRUM",
            "OP" to "OPTIMISM",
            "PEPE" to "PEPE MEME",
            "SHIB" to "SHIBA INU",
            "WIF" to "DOGWIFHAT",
            "BONK" to "BONK INU",
            "UNI" to "UNISWAP",
            "AAVE" to "AAVE DEFI",
            "ATOM" to "COSMOS",
            "FIL" to "FILECOIN",
            "INJ" to "INJECTIVE",
            "TIA" to "CELESTIA",
            "SEI" to "SEI NETWORK",
            "FET" to "FETCH AI ASI",
            "RENDER" to "RENDER RNDR",
            "TAO" to "BITTENSOR",
            "HYPE" to "HYPERLIQUID",
            "XAU" to "GOLD ORO XAUUSD GC=F",
            "GC=F" to "XAUUSD XAU GOLD ORO FUTURES",
            "^GSPC" to "SPX SPX500 US500 SP500 S&P500",
            "^NDX" to "NDX NAS100 US100 NASDAQ100",
            "^DJI" to "US30 DJI DOW JONES WS30",
            "^RUT" to "US2000 RUT RUSSELL2000",
            "^GDAXI" to "DAX DAX40 GER40 DE40",
            "US500" to "SPX SPX500 SP500 S&P500 ^GSPC",
            "US100" to "NDX NDX100 NAS100 NASDAQ100 ^NDX",
            "DE40" to "DAX DAX40 GER40 GERMANY40 ^GDAXI",
            "UK100" to "FTSE FTSE100 ^FTSE",
            "US30" to "DJI DOW JONES WS30 ^DJI",
            "PAXG" to "PAX GOLD ORO XAU",
            "EURUSD=X" to "EURUSD EUR USD EURO FOREX FX",
            "GBPUSD=X" to "GBPUSD GBP USD CABLE POUND FOREX FX",
            "USDJPY=X" to "USDJPY USD JPY YEN FOREX FX",
            "AUDUSD=X" to "AUDUSD AUD USD AUSSIE FOREX FX",
            "USDCAD=X" to "USDCAD USD CAD LOONIE FOREX FX",
            "USDCHF=X" to "USDCHF USD CHF FRANC FOREX FX"
        )

        fun coinAliasFor(baseCoin: String): String =
            COIN_FULL_NAMES[baseCoin.uppercase().trim()].orEmpty()

        fun matchesMarketQuery(
            query: String,
            symbol: String,
            displayName: String,
            description: String,
            providerShortName: String,
            extraSearchKey: String? = null
        ): Boolean {
            val trimmed = query.trim().uppercase()
            if (trimmed.isEmpty()) return true
            val compactQuery = trimmed.replace("/", "").replace("-", "").replace(" ", "")
            val cleanBase = symbol.uppercase()
                .removeSuffix("USDT")
                .removeSuffix("USDC")
                .removeSuffix("USD")
                .removeSuffix("-SWAP")
                .removePrefix("1000")
            val haystack = extraSearchKey ?: buildString {
                append(symbol.uppercase()).append('|')
                append(displayName.uppercase()).append('|')
                append(description.uppercase()).append('|')
                append(providerShortName.uppercase()).append('|')
                append(coinAliasFor(cleanBase))
            }
            if (haystack.contains(trimmed)) return true
            val compactHaystack = haystack.replace("/", "").replace("-", "").replace(" ", "")
            if (compactQuery.isNotEmpty() && compactHaystack.contains(compactQuery)) return true
            val compactSymbol = symbol.uppercase().replace("/", "").replace("-", "")
            if (compactQuery.isNotEmpty() && compactSymbol.contains(compactQuery)) return true
            val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
            return tokens.size > 1 && tokens.all { haystack.contains(it) }
        }

        private data class SeedPair(val base: String, val name: String, val tick: Double)

        private val POPULAR_CRYPTO_PAIRS: List<SeedPair> = listOf(
            SeedPair("BTC", "Bitcoin", 0.1),
            SeedPair("ETH", "Ethereum", 0.01),
            SeedPair("SOL", "Solana", 0.001),
            SeedPair("BNB", "Binance Coin", 0.01),
            SeedPair("XRP", "Ripple", 0.0001),
            SeedPair("DOGE", "Dogecoin", 0.00001),
            SeedPair("ADA", "Cardano", 0.0001),
            SeedPair("AVAX", "Avalanche", 0.001),
            SeedPair("LINK", "Chainlink", 0.001),
            SeedPair("SUI", "Sui", 0.0001),
            SeedPair("TON", "Toncoin", 0.001),
            SeedPair("TRX", "Tron", 0.00001),
            SeedPair("DOT", "Polkadot", 0.001),
            SeedPair("LTC", "Litecoin", 0.01),
            SeedPair("BCH", "Bitcoin Cash", 0.01),
            SeedPair("NEAR", "Near Protocol", 0.001),
            SeedPair("APT", "Aptos", 0.001),
            SeedPair("ARB", "Arbitrum", 0.0001),
            SeedPair("OP", "Optimism", 0.0001),
            SeedPair("PEPE", "Pepe", 0.00000001),
            SeedPair("SHIB", "Shiba Inu", 0.00000001),
            SeedPair("WIF", "Dogwifhat", 0.0001),
            SeedPair("BONK", "Bonk", 0.0000001),
            SeedPair("UNI", "Uniswap", 0.001),
            SeedPair("AAVE", "Aave", 0.01),
            SeedPair("ATOM", "Cosmos", 0.001),
            SeedPair("FIL", "Filecoin", 0.001),
            SeedPair("INJ", "Injective", 0.001),
            SeedPair("TIA", "Celestia", 0.001),
            SeedPair("SEI", "Sei", 0.0001),
            SeedPair("FET", "Fetch.ai", 0.0001),
            SeedPair("RENDER", "Render", 0.001),
            SeedPair("TAO", "Bittensor", 0.1),
            SeedPair("PAXG", "PAX Gold", 0.1)
        )

        fun fallbackCatalogFor(providerId: String): List<RemoteSymbolEntry> = when (providerId) {
            ExchangeId.BITGET_FUTURES.id -> POPULAR_CRYPTO_PAIRS.map { p ->
                val sym = if (p.base == "PEPE" || p.base == "SHIB" || p.base == "BONK") {
                    "${p.base}USDT"
                } else {
                    "${p.base}USDT"
                }
                RemoteSymbolEntry(
                    providerId = ExchangeId.BITGET_FUTURES.id,
                    providerShortName = ExchangeId.BITGET_FUTURES.shortName,
                    symbol = sym,
                    displayName = "${p.base}/USDT",
                    baseAsset = p.base,
                    quoteAsset = "USDT",
                    description = "${p.name} USDT-M Perpetual",
                    assetClass = inferCryptoAssetClass(p.base),
                    minTick = p.tick
                )
            }
            ExchangeId.BINANCE_SPOT.id -> POPULAR_CRYPTO_PAIRS.map { p ->
                RemoteSymbolEntry(
                    providerId = ExchangeId.BINANCE_SPOT.id,
                    providerShortName = ExchangeId.BINANCE_SPOT.shortName,
                    symbol = "${p.base}USDT",
                    displayName = "${p.base}/USDT",
                    baseAsset = p.base,
                    quoteAsset = "USDT",
                    description = "Binance ${p.name} Spot",
                    assetClass = inferCryptoAssetClass(p.base),
                    minTick = p.tick
                )
            }
            ExchangeId.BYBIT_LINEAR.id -> POPULAR_CRYPTO_PAIRS.map { p ->
                RemoteSymbolEntry(
                    providerId = ExchangeId.BYBIT_LINEAR.id,
                    providerShortName = ExchangeId.BYBIT_LINEAR.shortName,
                    symbol = "${p.base}USDT",
                    displayName = "${p.base}/USDT",
                    baseAsset = p.base,
                    quoteAsset = "USDT",
                    description = "Bybit ${p.name} USDT Perpetual",
                    assetClass = inferCryptoAssetClass(p.base),
                    minTick = p.tick
                )
            }
            ExchangeId.COINBASE.id -> listOf("BTC", "ETH", "SOL", "XRP", "DOGE", "ADA", "AVAX", "LINK", "LTC", "SUI").map { base ->
                RemoteSymbolEntry(
                    providerId = ExchangeId.COINBASE.id,
                    providerShortName = ExchangeId.COINBASE.shortName,
                    symbol = "$base-USD",
                    displayName = "$base/USD",
                    baseAsset = base,
                    quoteAsset = "USD",
                    description = "Coinbase ${coinAliasFor(base).ifBlank { base }} Spot",
                    assetClass = AssetClass.CRYPTO,
                    minTick = if (base == "BTC" || base == "ETH") 0.01 else 0.001
                )
            }
            ExchangeId.INDICES.id -> listOf(
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "GC=F", "XAU/USD", "XAU", "USD", "Gold Futures Oro XAUUSD (Yahoo Free)", AssetClass.GOLD, 0.1),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "^GSPC", "SPX", "SPX", "USD", "S&P 500 Index SPX500 US500 (Yahoo Free)", AssetClass.INDEX, 0.25),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "^NDX", "NDX", "NDX", "USD", "Nasdaq 100 Index NAS100 US100 (Yahoo Free)", AssetClass.INDEX, 0.25),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "^DJI", "US30", "DJI", "USD", "Dow Jones 30 Index US30 DOW (Yahoo Free)", AssetClass.INDEX, 1.0),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "^RUT", "US2000", "RUT", "USD", "Russell 2000 Index US2000 (Yahoo Free)", AssetClass.INDEX, 0.1),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "^GDAXI", "DAX40", "DAX", "EUR", "Germany DAX 40 GER40 (Yahoo Free)", AssetClass.INDEX, 0.5),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "^FTSE", "FTSE100", "FTSE", "GBP", "UK FTSE 100 Index (Yahoo Free)", AssetClass.INDEX, 0.5),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "^N225", "JP225", "JP225", "JPY", "Japan Nikkei 225 (Yahoo Free)", AssetClass.INDEX, 1.0),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "^HSI", "HSI", "HSI", "HKD", "Hong Kong Hang Seng (Yahoo Free)", AssetClass.INDEX, 1.0),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "^AXJO", "ASX200", "ASX", "AUD", "Australia ASX 200 (Yahoo Free)", AssetClass.INDEX, 0.5),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "EURUSD=X", "EUR/USD", "EUR", "USD", "Euro / US Dollar Forex (Yahoo Free)", AssetClass.FOREX, 0.0001),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "GBPUSD=X", "GBP/USD", "GBP", "USD", "British Pound / US Dollar Forex (Yahoo Free)", AssetClass.FOREX, 0.0001),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "USDJPY=X", "USD/JPY", "USD", "JPY", "US Dollar / Japanese Yen Forex (Yahoo Free)", AssetClass.FOREX, 0.001),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "AUDUSD=X", "AUD/USD", "AUD", "USD", "Australian Dollar / US Dollar Forex (Yahoo Free)", AssetClass.FOREX, 0.0001),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "USDCAD=X", "USD/CAD", "USD", "CAD", "US Dollar / Canadian Dollar Forex (Yahoo Free)", AssetClass.FOREX, 0.0001),
                RemoteSymbolEntry(ExchangeId.INDICES.id, "Yahoo", "USDCHF=X", "USD/CHF", "USD", "CHF", "US Dollar / Swiss Franc Forex (Yahoo Free)", AssetClass.FOREX, 0.0001)
            )
            "SIMPLEFX" -> listOf(
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "BTCUSD", "BTC/USD", "BTC", "USD", "SimpleFX Bitcoin / USD", AssetClass.CRYPTO, 0.1),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "ETHUSD", "ETH/USD", "ETH", "USD", "SimpleFX Ethereum / USD", AssetClass.CRYPTO, 0.01),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "SOLUSD", "SOL/USD", "SOL", "USD", "SimpleFX Solana / USD", AssetClass.CRYPTO, 0.01),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "XAUUSD", "XAU/USD", "XAU", "USD", "SimpleFX Gold Spot Oro", AssetClass.GOLD, 0.01),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "XAGUSD", "XAG/USD", "XAG", "USD", "SimpleFX Silver Spot Plata", AssetClass.GOLD, 0.001),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "US500", "US500", "US500", "USD", "SimpleFX S&P 500 Index SPX500", AssetClass.INDEX, 0.25),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "US100", "US100", "US100", "USD", "SimpleFX Nasdaq 100 Index NDX100", AssetClass.INDEX, 0.25),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "US30", "US30", "US30", "USD", "SimpleFX Dow Jones 30 Index", AssetClass.INDEX, 1.0),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "DE40", "DE40", "DE40", "EUR", "SimpleFX Germany DAX 40 GER40", AssetClass.INDEX, 0.5),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "UK100", "UK100", "UK100", "GBP", "SimpleFX UK FTSE 100 Index", AssetClass.INDEX, 0.5),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "EURUSD", "EUR/USD", "EUR", "USD", "SimpleFX Euro / US Dollar Forex", AssetClass.FOREX, 0.00001),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "GBPUSD", "GBP/USD", "GBP", "USD", "SimpleFX British Pound / US Dollar Forex", AssetClass.FOREX, 0.00001),
                RemoteSymbolEntry("SIMPLEFX", "SimpleFX", "USDJPY", "USD/JPY", "USD", "JPY", "SimpleFX US Dollar / Japanese Yen Forex", AssetClass.FOREX, 0.001)
            )
            else -> emptyList()
        }

        fun parseBybitLinearCatalogJson(raw: String): List<RemoteSymbolEntry> {
            if (!raw.trimStart().startsWith("{")) return emptyList()
            val arr = JSONObject(raw).optJSONObject("result")?.optJSONArray("list") ?: return emptyList()
            val out = ArrayList<RemoteSymbolEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("status", "Trading") != "Trading") continue
                val sym = obj.optString("symbol").uppercase().trim()
                if (sym.isBlank() || !sym.endsWith("USDT")) continue
                val base = obj.optString("baseCoin", sym.removeSuffix("USDT")).uppercase()
                val quote = obj.optString("quoteCoin", "USDT").uppercase()
                val tick = obj.optJSONObject("priceFilter")?.optString("tickSize")?.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.01
                val fullName = coinAliasFor(base).split(' ').firstOrNull().orEmpty()
                val desc = if (fullName.isNotBlank()) "Bybit $fullName ($base/$quote) Linear" else "Bybit $base/$quote Linear"
                out.add(
                    RemoteSymbolEntry(
                        providerId = ExchangeId.BYBIT_LINEAR.id,
                        providerShortName = ExchangeId.BYBIT_LINEAR.shortName,
                        symbol = sym,
                        displayName = "$base/$quote",
                        baseAsset = base,
                        quoteAsset = quote,
                        description = desc,
                        assetClass = inferCryptoAssetClass(base),
                        minTick = tick
                    )
                )
            }
            return out.sortedBy { it.symbol }
        }

        private fun inferCryptoAssetClass(baseCoin: String): AssetClass =
            when (baseCoin.uppercase()) {
                "XAU", "PAXG", "XAUT" -> AssetClass.GOLD
                else -> AssetClass.CRYPTO
            }

        private fun tickFromDecimals(decimals: Int): Double {
            if (decimals <= 0) return 1.0
            return 10.0.pow(-decimals.coerceIn(1, 8))
        }

        fun parseBitgetFuturesCatalogJson(raw: String): List<RemoteSymbolEntry> {
            if (!raw.trimStart().startsWith("{")) return emptyList()
            val arr = JSONObject(raw).optJSONArray("data") ?: return emptyList()
            val out = ArrayList<RemoteSymbolEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val status = obj.optString("symbolStatus", "normal")
                if (status != "normal" && status.isNotBlank()) continue
                val sym = obj.optString("symbol").uppercase().trim()
                if (sym.isBlank()) continue
                val base = obj.optString("baseCoin", sym.removeSuffix("USDT")).uppercase()
                val quote = obj.optString("quoteCoin", "USDT").uppercase()
                val decimals = obj.optInt("pricePlace", 2)
                val fullName = coinAliasFor(base).split(' ').firstOrNull().orEmpty()
                val desc = if (fullName.isNotBlank()) "$fullName $base/$quote USDT-M Perpetual" else "$base/$quote USDT-M Perpetual"
                out.add(
                    RemoteSymbolEntry(
                        providerId = ExchangeId.BITGET_FUTURES.id,
                        providerShortName = ExchangeId.BITGET_FUTURES.shortName,
                        symbol = sym,
                        displayName = "$base/$quote",
                        baseAsset = base,
                        quoteAsset = quote,
                        description = desc,
                        assetClass = inferCryptoAssetClass(base),
                        minTick = tickFromDecimals(decimals)
                    )
                )
            }
            return out.sortedBy { it.symbol }
        }

        fun parseBinanceSpotCatalogJson(raw: String): List<RemoteSymbolEntry> {
            if (!raw.trimStart().startsWith("{")) return emptyList()
            val arr = JSONObject(raw).optJSONArray("symbols") ?: return emptyList()
            val out = ArrayList<RemoteSymbolEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val status = obj.optString("status")
                if (status != "TRADING") continue
                if (obj.has("isSpotTradingAllowed") && !obj.optBoolean("isSpotTradingAllowed", true)) continue
                val sym = obj.optString("symbol").uppercase().trim()
                if (sym.isBlank()) continue
                val base = obj.optString("baseAsset", sym).uppercase()
                val quote = obj.optString("quoteAsset", "USDT").uppercase()
                if (quote !in setOf("USDT", "USDC", "FDUSD", "BTC", "ETH", "EUR", "USD")) continue
                var tick = tickFromDecimals(obj.optInt("quotePrecision", 2))
                val filters = obj.optJSONArray("filters")
                if (filters != null) {
                    for (f in 0 until filters.length()) {
                        val fObj = filters.optJSONObject(f) ?: continue
                        if (fObj.optString("filterType") == "PRICE_FILTER") {
                            fObj.optString("tickSize").toDoubleOrNull()?.takeIf { it > 0.0 }?.let { tick = it }
                            break
                        }
                    }
                }
                val fullName = coinAliasFor(base).split(' ').firstOrNull().orEmpty()
                val desc = if (fullName.isNotBlank()) "Binance $fullName ($base/$quote) Spot" else "Binance $base/$quote Spot"
                out.add(
                    RemoteSymbolEntry(
                        providerId = ExchangeId.BINANCE_SPOT.id,
                        providerShortName = ExchangeId.BINANCE_SPOT.shortName,
                        symbol = sym,
                        displayName = "$base/$quote",
                        baseAsset = base,
                        quoteAsset = quote,
                        description = desc,
                        assetClass = inferCryptoAssetClass(base),
                        minTick = tick
                    )
                )
            }
            return out.sortedWith(
                compareBy<RemoteSymbolEntry> {
                    when (it.quoteAsset) {
                        "USDT" -> 0
                        "USDC" -> 1
                        else -> 2
                    }
                }.thenBy { it.symbol }
            )
        }

        fun parseCoinbaseCatalogJson(raw: String): List<RemoteSymbolEntry> {
            val trimmed = raw.trimStart()
            if (!trimmed.startsWith("[")) return emptyList()
            val arr = JSONArray(trimmed)
            val out = ArrayList<RemoteSymbolEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val status = obj.optString("status", "online")
                val disabled = obj.optBoolean("trading_disabled", false)
                if (status != "online" || disabled) continue
                val id = obj.optString("id").uppercase().trim()
                if (id.isBlank()) continue
                val base = obj.optString("base_currency", id).uppercase()
                val quote = obj.optString("quote_currency", "USD").uppercase()
                val tick = obj.optString("quote_increment").toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.01
                out.add(
                    RemoteSymbolEntry(
                        providerId = ExchangeId.COINBASE.id,
                        providerShortName = ExchangeId.COINBASE.shortName,
                        symbol = id,
                        displayName = "$base/$quote",
                        baseAsset = base,
                        quoteAsset = quote,
                        description = "Coinbase $base/$quote Spot",
                        assetClass = inferCryptoAssetClass(base),
                        minTick = tick
                    )
                )
            }
            return out.sortedWith(
                compareBy<RemoteSymbolEntry> {
                    when (it.quoteAsset) {
                        "USD" -> 0
                        "USDT", "USDC" -> 1
                        else -> 2
                    }
                }.thenBy { it.symbol }
            )
        }

        fun parseAlpacaAssetsCatalogJson(raw: String): List<RemoteSymbolEntry> {
            val trimmed = raw.trimStart()
            if (!trimmed.startsWith("[")) return emptyList()
            val arr = JSONArray(trimmed)
            val out = ArrayList<RemoteSymbolEntry>(arr.length().coerceAtMost(2000))
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (!obj.optBoolean("tradable", false)) continue
                val status = obj.optString("status", "active")
                if (status != "active") continue
                val ticker = obj.optString("symbol").uppercase().trim()
                if (ticker.isBlank() || ticker.contains(".")) continue
                val name = obj.optString("name", ticker).ifBlank { ticker }
                val exch = obj.optString("exchange", "US").ifBlank { "US" }
                out.add(
                    RemoteSymbolEntry(
                        providerId = ExchangeId.ALPACA.id,
                        providerShortName = ExchangeId.ALPACA.shortName,
                        symbol = ticker,
                        displayName = ticker,
                        baseAsset = ticker,
                        quoteAsset = "USD",
                        description = "$name ($exch)",
                        assetClass = AssetClass.STOCK,
                        minTick = 0.01
                    )
                )
            }
            return out.sortedBy { it.symbol }
        }

        fun parseSimpleFxCatalogJson(raw: String): List<RemoteSymbolEntry> {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return emptyList()

            fun inferSimpleFxAssetClass(sym: String, groupText: String): AssetClass {
                val s = sym.uppercase()
                val g = groupText.uppercase()
                return when {
                    s.startsWith("XAU") || s.startsWith("XAG") || g.contains("GOLD") || g.contains("METAL") || g.contains("COMMODIT") -> AssetClass.GOLD
                    g.contains("CRYPTO") || s.startsWith("BTC") || s.startsWith("ETH") || s.startsWith("SOL") || s.startsWith("XRP") -> AssetClass.CRYPTO
                    g.contains("IND") || s.startsWith("US500") || s.startsWith("US100") || s.startsWith("US30") || s.startsWith("DE40") || s.startsWith("UK100") -> AssetClass.INDEX
                    g.contains("FOREX") || g.contains("CURRENC") || g.contains("FX") -> AssetClass.FOREX
                    g.contains("EQUIT") || g.contains("STOCK") -> AssetClass.STOCK
                    s.length == 6 && (s.endsWith("USD") || s.endsWith("JPY") || s.endsWith("EUR") || s.endsWith("GBP")) -> AssetClass.FOREX
                    else -> AssetClass.INDEX
                }
            }

            fun parseEntry(symKey: String, obj: JSONObject): RemoteSymbolEntry? {
                if (obj.has("enabled") && !obj.optBoolean("enabled", true)) return null
                val sym = obj.optString("symbol", obj.optString("name", symKey)).uppercase().trim()
                if (sym.isBlank()) return null
                val group = obj.optString("group", obj.optString("type", obj.optString("category", "")))
                val descRaw = obj.optString("description", "").trim()
                val quote = obj.optString("quoteCurrency", obj.optString("quote", ""))
                    .uppercase()
                    .trim()
                    .ifBlank { if (sym.endsWith("USD")) "USD" else if (sym.endsWith("EUR")) "EUR" else "USD" }
                val base = obj.optString("baseCurrency", obj.optString("base", ""))
                    .uppercase()
                    .trim()
                    .ifBlank { if (sym.length > 3 && sym.endsWith(quote)) sym.removeSuffix(quote) else sym }
                val tick = obj.optDouble("step", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
                    ?: obj.optDouble("pipSize", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
                    ?: obj.optInt("digits", -1).takeIf { it in 0..8 }?.let { tickFromDecimals(it) }
                    ?: 0.01
                val assetClass = inferSimpleFxAssetClass(sym, group)
                val displayName = if (assetClass == AssetClass.INDEX || base == sym) sym else "$base/$quote"
                val desc = descRaw.ifBlank { "SimpleFX $sym" }
                return RemoteSymbolEntry(
                    providerId = "SIMPLEFX",
                    providerShortName = "SimpleFX",
                    symbol = sym,
                    displayName = displayName,
                    baseAsset = base,
                    quoteAsset = quote,
                    description = desc,
                    assetClass = assetClass,
                    minTick = tick
                )
            }

            val out = ArrayList<RemoteSymbolEntry>()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    parseEntry("", obj)?.let { out.add(it) }
                }
            } else if (trimmed.startsWith("{")) {
                val root = JSONObject(trimmed)
                val dataArr = root.optJSONArray("data")
                if (dataArr != null) {
                    for (i in 0 until dataArr.length()) {
                        val obj = dataArr.optJSONObject(i) ?: continue
                        parseEntry("", obj)?.let { out.add(it) }
                    }
                } else {
                    val targetObj = root.optJSONObject("data") ?: root
                    val keys = targetObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val obj = targetObj.optJSONObject(k) ?: continue
                        parseEntry(k, obj)?.let { out.add(it) }
                    }
                }
            }
            return out.sortedBy { it.symbol }
        }

        fun parseBitgetFuturesTickersJson(raw: String): Map<String, MarketTickerQuote> {
            if (!raw.trimStart().startsWith("{")) return emptyMap()
            val arr = JSONObject(raw).optJSONArray("data") ?: return emptyMap()
            val now = System.currentTimeMillis()
            val out = LinkedHashMap<String, MarketTickerQuote>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val sym = obj.optString("symbol").uppercase().trim()
                val last = obj.optString("lastPr").toDoubleOrNull()?.takeIf { it > 0.0 } ?: continue
                // Bitget change24h is fractional (e.g., "0.025" == +2.50%)
                val chgFrac = obj.optString("change24h").toDoubleOrNull() ?: 0.0
                val chgPct = chgFrac * 100.0
                val chgNet = obj.optString("changeUtc24h").toDoubleOrNull()?.takeIf { it.isFinite() }
                    ?: if ((1.0 + chgFrac) > 1e-6) last - (last / (1.0 + chgFrac)) else null
                val high = obj.optString("high24h").toDoubleOrNull()?.takeIf { it > 0.0 }
                val low = obj.optString("low24h").toDoubleOrNull()?.takeIf { it > 0.0 }
                val vol = obj.optString("usdtVolume").toDoubleOrNull()?.takeIf { it >= 0.0 }
                    ?: obj.optString("quoteVolume").toDoubleOrNull()?.takeIf { it >= 0.0 }
                val pid = ExchangeId.BITGET_FUTURES.id
                out[tickerKey(pid, sym)] = MarketTickerQuote(
                    providerId = pid,
                    symbol = sym,
                    lastPrice = last,
                    change24hPct = chgPct,
                    priceChange24h = chgNet,
                    high24h = high,
                    low24h = low,
                    volume24hQuote = vol,
                    updatedAtMs = now
                )
            }
            return out
        }

        fun parseBinanceTickersJson(raw: String): Map<String, MarketTickerQuote> {
            val trimmed = raw.trimStart()
            if (!trimmed.startsWith("[")) return emptyMap()
            val arr = JSONArray(trimmed)
            val now = System.currentTimeMillis()
            val out = LinkedHashMap<String, MarketTickerQuote>(arr.length())
            val pid = ExchangeId.BINANCE_SPOT.id
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val sym = obj.optString("symbol").uppercase().trim()
                val last = obj.optString("lastPrice").toDoubleOrNull()?.takeIf { it > 0.0 } ?: continue
                val chgPct = obj.optString("priceChangePercent").toDoubleOrNull() ?: 0.0
                val chgNet = obj.optString("priceChange").toDoubleOrNull()?.takeIf { it.isFinite() }
                    ?: run {
                        val denom = 1.0 + (chgPct / 100.0)
                        if (denom > 1e-6) last - (last / denom) else null
                    }
                val high = obj.optString("highPrice").toDoubleOrNull()?.takeIf { it > 0.0 }
                val low = obj.optString("lowPrice").toDoubleOrNull()?.takeIf { it > 0.0 }
                val vol = obj.optString("quoteVolume").toDoubleOrNull()?.takeIf { it >= 0.0 }
                out[tickerKey(pid, sym)] = MarketTickerQuote(
                    providerId = pid,
                    symbol = sym,
                    lastPrice = last,
                    change24hPct = chgPct,
                    priceChange24h = chgNet,
                    high24h = high,
                    low24h = low,
                    volume24hQuote = vol,
                    updatedAtMs = now
                )
            }
            return out
        }

        fun parseBybitTickersJson(raw: String): Map<String, MarketTickerQuote> {
            if (!raw.trimStart().startsWith("{")) return emptyMap()
            val arr = JSONObject(raw).optJSONObject("result")?.optJSONArray("list") ?: return emptyMap()
            val now = System.currentTimeMillis()
            val out = LinkedHashMap<String, MarketTickerQuote>(arr.length())
            val pid = ExchangeId.BYBIT_LINEAR.id
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val sym = obj.optString("symbol").uppercase().trim()
                val last = obj.optString("lastPrice").toDoubleOrNull()?.takeIf { it > 0.0 } ?: continue
                val chgFrac = obj.optString("price24hPcnt").toDoubleOrNull() ?: 0.0
                val chgPct = chgFrac * 100.0
                val chgNet = if ((1.0 + chgFrac) > 1e-6) last - (last / (1.0 + chgFrac)) else null
                val high = obj.optString("highPrice24h").toDoubleOrNull()?.takeIf { it > 0.0 }
                val low = obj.optString("lowPrice24h").toDoubleOrNull()?.takeIf { it > 0.0 }
                val vol = obj.optString("turnover24h").toDoubleOrNull()?.takeIf { it >= 0.0 }
                out[tickerKey(pid, sym)] = MarketTickerQuote(
                    providerId = pid,
                    symbol = sym,
                    lastPrice = last,
                    change24hPct = chgPct,
                    priceChange24h = chgNet,
                    high24h = high,
                    low24h = low,
                    volume24hQuote = vol,
                    updatedAtMs = now
                )
            }
            return out
        }

        fun parseOkxTickersJson(raw: String): Map<String, MarketTickerQuote> {
            if (!raw.trimStart().startsWith("{")) return emptyMap()
            val arr = JSONObject(raw).optJSONArray("data") ?: return emptyMap()
            val now = System.currentTimeMillis()
            val out = LinkedHashMap<String, MarketTickerQuote>(arr.length())
            val pid = ExchangeId.OKX_SWAP.id
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val sym = obj.optString("instId").uppercase().trim()
                val last = obj.optString("last").toDoubleOrNull()?.takeIf { it > 0.0 } ?: continue
                val open24h = obj.optString("open24h").toDoubleOrNull()?.takeIf { it > 0.0 }
                val chgPct = if (open24h != null) ((last - open24h) / open24h) * 100.0 else 0.0
                val chgNet = if (open24h != null) last - open24h else null
                val high = obj.optString("high24h").toDoubleOrNull()?.takeIf { it > 0.0 }
                val low = obj.optString("low24h").toDoubleOrNull()?.takeIf { it > 0.0 }
                val vol = obj.optString("volCcy24h").toDoubleOrNull()?.takeIf { it >= 0.0 }
                out[tickerKey(pid, sym)] = MarketTickerQuote(
                    providerId = pid,
                    symbol = sym,
                    lastPrice = last,
                    change24hPct = chgPct,
                    priceChange24h = chgNet,
                    high24h = high,
                    low24h = low,
                    volume24hQuote = vol,
                    updatedAtMs = now
                )
            }
            return out
        }
    }
}
