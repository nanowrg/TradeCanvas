package com.example.data.network

import com.example.data.local.ApiConnectionEntity
import com.example.data.local.CustomProviderEntity
import com.example.model.AssetClass
import com.example.model.ExchangeId

enum class ProviderCategory {
    CRYPTO_EXCHANGE,
    BROKER_INDICES,
    MARKET_DATA_API,
    CUSTOM
}

data class CredentialFieldSpec(
    val key: String,
    val labelEs: String,
    val labelEn: String,
    val placeholder: String,
    val isSecret: Boolean = true,
    val isRequired: Boolean = true
)

data class ProviderSpec(
    val providerId: String,
    val displayName: String,
    val shortName: String,
    val category: ProviderCategory,
    val defaultAssetClass: AssetClass,
    val hasPublicCandlesWithoutKey: Boolean,
    val supportsLiveWs: Boolean,
    val supportsDemoEnv: Boolean,
    val authDescriptionEs: String,
    val authDescriptionEn: String,
    val credentialFields: List<CredentialFieldSpec>,
    val sampleSymbols: List<String>
)

object ProviderCatalog {

    val builtInProviders: List<ProviderSpec> = listOf(
        ProviderSpec(
            providerId = ExchangeId.BITGET_FUTURES.id,
            displayName = "Bitget Futures (USDT-M)",
            shortName = "Bitget",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = true,
            supportsDemoEnv = true,
            authDescriptionEs = "Datos públicos gratis. Para verificar cuenta usa HMAC-SHA256 + Passphrase (ACCESS-KEY, ACCESS-SIGN, ACCESS-PASSPHRASE).",
            authDescriptionEn = "Free public market data. Account verification uses HMAC-SHA256 + Passphrase (ACCESS-KEY, ACCESS-SIGN, ACCESS-PASSPHRASE).",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key", "API Key", "bg_...", isSecret = false),
                CredentialFieldSpec("apiSecret", "Secret Key", "Secret Key", "Secret Key", isSecret = true),
                CredentialFieldSpec("passphrase", "Passphrase", "Passphrase", "Passphrase", isSecret = true)
            ),
            sampleSymbols = listOf("BTCUSDT", "ETHUSDT", "SOLUSDT", "XAUUSDT")
        ),
        ProviderSpec(
            providerId = ExchangeId.BITUNIX_FUTURES.id,
            displayName = "Bitunix Futures",
            shortName = "Bitunix",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = true,
            supportsDemoEnv = false,
            authDescriptionEs = "Velas públicas gratis. La autenticación privada firma con doble SHA-256 (api-key, nonce, timestamp, sign) usando API Key + Secret Key.",
            authDescriptionEn = "Free public candles. Private auth signs via double SHA-256 (api-key, nonce, timestamp, sign) using API Key + Secret Key.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key (api-key)", "API Key (api-key)", "Bitunix API Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "Secret Key", "Secret Key", "Bitunix Secret Key", isSecret = true)
            ),
            sampleSymbols = listOf("BTCUSDT", "ETHUSDT", "SOLUSDT", "PAXGUSDT")
        ),
        ProviderSpec(
            providerId = "SIMPLEFX",
            displayName = "SimpleFX Broker",
            shortName = "SimpleFX",
            category = ProviderCategory.BROKER_INDICES,
            defaultAssetClass = AssetClass.INDEX,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = true,
            supportsDemoEnv = true,
            authDescriptionEs = "Velas y cotizaciones WS gratis (Cripto, Oro, Índices). Para tu cuenta SimpleFX ingresa API Key ID (clientId) y API Secret (v3 /api/v3/auth/key).",
            authDescriptionEn = "Free public candles & WS quotes (Crypto, Gold, Indices). For account verification enter API Key ID (clientId) & API Secret (/api/v3/auth/key).",
            credentialFields = listOf(
                CredentialFieldSpec("clientId", "Client ID / Key ID", "Client ID / Key ID", "SimpleFX clientId", isSecret = false),
                CredentialFieldSpec("clientSecret", "Client Secret", "Client Secret", "SimpleFX clientSecret", isSecret = true)
            ),
            sampleSymbols = listOf("BTCUSD", "ETHUSD", "XAUUSD", "US500", "US100", "DE40", "US30", "EURUSD")
        ),
        ProviderSpec(
            providerId = "OANDA_V20",
            displayName = "OANDA v20 (Practice / Live)",
            shortName = "OANDA",
            category = ProviderCategory.BROKER_INDICES,
            defaultAssetClass = AssetClass.INDEX,
            hasPublicCandlesWithoutKey = false,
            supportsLiveWs = false,
            supportsDemoEnv = true,
            authDescriptionEs = "Broker con API Practice gratuita para Oro (XAU_USD), Índices (SPX500_USD, NAS100_USD) y Forex. Requiere Bearer Access Token.",
            authDescriptionEn = "Free Practice & Live broker API for Gold (XAU_USD), Indices (SPX500_USD, NAS100_USD), and FX. Requires Bearer Access Token.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "Personal Access Token", "Personal Access Token", "oanda-token...", isSecret = true),
                CredentialFieldSpec("accountId", "Account ID (opcional)", "Account ID (optional)", "101-004-...", isSecret = false, isRequired = false)
            ),
            sampleSymbols = listOf("XAU_USD", "SPX500_USD", "NAS100_USD", "EUR_USD")
        ),
        ProviderSpec(
            providerId = ExchangeId.BYBIT_LINEAR.id,
            displayName = "Bybit v5 Linear",
            shortName = "Bybit",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = true,
            supportsDemoEnv = true,
            authDescriptionEs = "Datos públicos gratis (Live y Testnet). Cuenta privada usa X-BAPI-API-KEY + HMAC-SHA256.",
            authDescriptionEn = "Free public market data (Live & Testnet). Private account check uses X-BAPI-API-KEY + HMAC-SHA256.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key", "API Key", "Bybit API Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "API Secret", "API Secret", "Bybit Secret", isSecret = true)
            ),
            sampleSymbols = listOf("BTCUSDT", "ETHUSDT", "PAXGUSDT")
        ),
        ProviderSpec(
            providerId = ExchangeId.BINANCE_SPOT.id,
            displayName = "Binance Spot",
            shortName = "Binance",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = true,
            supportsDemoEnv = true,
            authDescriptionEs = "Datos Spot públicos gratis. Autenticación privada usa X-MBX-APIKEY + firma HMAC-SHA256.",
            authDescriptionEn = "Free public Spot data. Private authentication uses X-MBX-APIKEY + HMAC-SHA256 signature.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key", "API Key", "Binance API Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "Secret Key", "Secret Key", "Binance Secret Key", isSecret = true)
            ),
            sampleSymbols = listOf("BTCUSDT", "ETHUSDT", "SOLUSDT", "BNBUSDT")
        ),
        ProviderSpec(
            providerId = ExchangeId.OKX_SWAP.id,
            displayName = "OKX Perpetual Swap",
            shortName = "OKX",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = true,
            supportsDemoEnv = true,
            authDescriptionEs = "Datos públicos gratis. Autenticación privada usa OK-ACCESS-KEY, HMAC-SHA256 y Passphrase (soporta Demo Trading).",
            authDescriptionEn = "Free public data. Private auth uses OK-ACCESS-KEY, HMAC-SHA256, and Passphrase (supports Demo Trading).",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key", "API Key", "OKX API Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "Secret Key", "Secret Key", "OKX Secret", isSecret = true),
                CredentialFieldSpec("passphrase", "Passphrase", "Passphrase", "OKX Passphrase", isSecret = true)
            ),
            sampleSymbols = listOf("BTC-USDT-SWAP", "ETH-USDT-SWAP")
        ),
        ProviderSpec(
            providerId = "KRAKEN",
            displayName = "Kraken Spot",
            shortName = "Kraken",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = true,
            supportsDemoEnv = false,
            authDescriptionEs = "API pública OHLC y WebSocket v2 gratis. Cuenta privada opcional con API-Key + firma HMAC-SHA512.",
            authDescriptionEn = "Free public OHLC & WebSocket v2. Optional private account verification via API-Key + HMAC-SHA512.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key", "API Key", "Kraken Public Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "Private Key (Base64)", "Private Key (Base64)", "Kraken Private Key", isSecret = true)
            ),
            sampleSymbols = listOf("XBTUSD", "ETHUSD", "SOLUSD")
        ),
        ProviderSpec(
            providerId = ExchangeId.COINBASE.id,
            displayName = "Coinbase Exchange",
            shortName = "Coinbase",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = true,
            supportsDemoEnv = false,
            authDescriptionEs = "Datos Spot públicos gratis (BTC-USD, ETH-USD, SOL-USD) y WebSocket en vivo. Opcional: API Key Exchange + Secret + Passphrase.",
            authDescriptionEn = "Free public Spot market data (BTC-USD, ETH-USD, SOL-USD) & live WebSocket. Optional: Exchange API Key, Secret & Passphrase.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key (opcional)", "API Key (optional)", "Coinbase Key", isSecret = false, isRequired = false),
                CredentialFieldSpec("apiSecret", "Secret Base64 (opcional)", "Base64 Secret (optional)", "Coinbase Secret", isSecret = true, isRequired = false),
                CredentialFieldSpec("passphrase", "Passphrase (opcional)", "Passphrase (optional)", "Passphrase", isSecret = true, isRequired = false)
            ),
            sampleSymbols = listOf("BTC-USD", "ETH-USD", "SOL-USD")
        ),
        ProviderSpec(
            providerId = ExchangeId.ALPACA.id,
            displayName = "Alpaca Markets (US Stocks & Crypto)",
            shortName = "Alpaca",
            category = ProviderCategory.BROKER_INDICES,
            defaultAssetClass = AssetClass.STOCK,
            hasPublicCandlesWithoutKey = false,
            supportsLiveWs = false,
            supportsDemoEnv = true,
            authDescriptionEs = "Acciones USA (AAPL, NVDA, TSLA), ETFs (SPY, QQQ) y Cripto (BTC/USD) con API Paper o Live gratuita. Requiere APCA-API-KEY-ID y SECRET.",
            authDescriptionEn = "US Equities (AAPL, NVDA, TSLA), ETFs (SPY, QQQ) & Crypto (BTC/USD) via free Paper or Live API. Requires APCA-API-KEY-ID & SECRET.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "APCA-API-KEY-ID", "APCA-API-KEY-ID", "PK...", isSecret = false),
                CredentialFieldSpec("apiSecret", "APCA-API-SECRET-KEY", "APCA-API-SECRET-KEY", "Alpaca Secret Key", isSecret = true)
            ),
            sampleSymbols = listOf("AAPL", "NVDA", "TSLA", "SPY", "QQQ", "BTC/USD")
        ),
        ProviderSpec(
            providerId = "KUCOIN",
            displayName = "KuCoin Spot",
            shortName = "KuCoin",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = false,
            supportsDemoEnv = false,
            authDescriptionEs = "Velas Spot gratis sin clave. Para consultar cuentas KuCoin usa API Key + Secret + Passphrase.",
            authDescriptionEn = "Free public Spot candles. Private account check requires API Key, Secret, and Passphrase.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key", "API Key", "KuCoin Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "API Secret", "API Secret", "KuCoin Secret", isSecret = true),
                CredentialFieldSpec("passphrase", "Passphrase", "Passphrase", "KuCoin Passphrase", isSecret = true)
            ),
            sampleSymbols = listOf("BTC-USDT", "ETH-USDT", "SOL-USDT")
        ),
        ProviderSpec(
            providerId = "MEXC",
            displayName = "MEXC Spot",
            shortName = "MEXC",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = false,
            supportsDemoEnv = false,
            authDescriptionEs = "Velas públicas gratis sin clave. Cuenta privada usa X-MEXC-APIKEY + HMAC-SHA256.",
            authDescriptionEn = "Free public klines. Private verification uses X-MEXC-APIKEY + HMAC-SHA256.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "Access Key", "Access Key", "mx0v...", isSecret = false),
                CredentialFieldSpec("apiSecret", "Secret Key", "Secret Key", "MEXC Secret", isSecret = true)
            ),
            sampleSymbols = listOf("BTCUSDT", "ETHUSDT", "SOLUSDT")
        ),
        ProviderSpec(
            providerId = "GATE_IO",
            displayName = "Gate.io Spot v4",
            shortName = "Gate.io",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = false,
            supportsDemoEnv = false,
            authDescriptionEs = "Velas públicas Spot v4 gratis. Cuenta privada usa KEY + SIGN (HMAC-SHA512).",
            authDescriptionEn = "Free public Spot v4 candlesticks. Private check uses KEY + SIGN (HMAC-SHA512).",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "APIv4 Key", "APIv4 Key", "Gate Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "APIv4 Secret", "APIv4 Secret", "Gate Secret", isSecret = true)
            ),
            sampleSymbols = listOf("BTC_USDT", "ETH_USDT")
        ),
        ProviderSpec(
            providerId = "BINGX",
            displayName = "BingX Perpetual Swap",
            shortName = "BingX",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = false,
            supportsDemoEnv = false,
            authDescriptionEs = "Velas Swap v2 gratis sin clave. Cuenta privada usa X-BX-APIKEY + HMAC-SHA256.",
            authDescriptionEn = "Free public Swap v2 klines. Private account check uses X-BX-APIKEY + HMAC-SHA256.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key", "API Key", "BingX API Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "Secret Key", "Secret Key", "BingX Secret Key", isSecret = true)
            ),
            sampleSymbols = listOf("BTC-USDT", "ETH-USDT")
        ),
        ProviderSpec(
            providerId = "TWELVE_DATA",
            displayName = "Twelve Data (Free API)",
            shortName = "TwelveData",
            category = ProviderCategory.MARKET_DATA_API,
            defaultAssetClass = AssetClass.INDEX,
            hasPublicCandlesWithoutKey = false,
            supportsLiveWs = false,
            supportsDemoEnv = false,
            authDescriptionEs = "Plan gratuito (800 req/día) para Índices (SPX, NDX), Oro (XAU/USD) y Cripto (BTC/USD). Solo requiere API Key gratuita.",
            authDescriptionEn = "Free tier (800 req/day) for Indices (SPX, NDX), Gold (XAU/USD), and Crypto (BTC/USD). Requires free API Key.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key (twelvedata.com)", "API Key (twelvedata.com)", "Your Twelve Data API Key", isSecret = true)
            ),
            sampleSymbols = listOf("BTC/USD", "XAU/USD", "SPX", "NDX")
        ),
        ProviderSpec(
            providerId = "FINNHUB",
            displayName = "Finnhub (Free API)",
            shortName = "Finnhub",
            category = ProviderCategory.MARKET_DATA_API,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = false,
            supportsLiveWs = false,
            supportsDemoEnv = false,
            authDescriptionEs = "Plan gratuito (60 req/min) para Cripto (BINANCE:BTCUSDT), OANDA Gold (OANDA:XAU_USD) y Acciones/ETFs (SPY). Requiere Token gratuito.",
            authDescriptionEn = "Free tier (60 req/min) for Crypto (BINANCE:BTCUSDT), Gold (OANDA:XAU_USD), and Stocks/ETFs (SPY). Requires free Token.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "Finnhub Token", "Finnhub Token", "Your Finnhub API Token", isSecret = true)
            ),
            sampleSymbols = listOf("BINANCE:BTCUSDT", "OANDA:XAU_USD", "SPY")
        ),
        ProviderSpec(
            providerId = "ALPHA_VANTAGE",
            displayName = "Alpha Vantage (Free API)",
            shortName = "AlphaV",
            category = ProviderCategory.MARKET_DATA_API,
            defaultAssetClass = AssetClass.INDEX,
            hasPublicCandlesWithoutKey = false,
            supportsLiveWs = false,
            supportsDemoEnv = false,
            authDescriptionEs = "API gratuita para ETFs de Índices (SPY, QQQ, DIA) y Cripto (BTC). Requiere API Key gratuita.",
            authDescriptionEn = "Free API for Index ETFs (SPY, QQQ, DIA) and Crypto (BTC). Requires free API Key.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key (alphavantage.co)", "API Key (alphavantage.co)", "Your Alpha Vantage Key", isSecret = true)
            ),
            sampleSymbols = listOf("SPY", "QQQ", "BTC")
        ),
        ProviderSpec(
            providerId = ExchangeId.INDICES.id,
            displayName = "Global Indices & Gold (Yahoo)",
            shortName = "Índices",
            category = ProviderCategory.BROKER_INDICES,
            defaultAssetClass = AssetClass.INDEX,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = false,
            supportsDemoEnv = false,
            authDescriptionEs = "Fuente gratuita integrada sin credenciales para Oro (GC=F / XAUUSD), US30 (^DJI), SPX500 (^GSPC), NAS100 (^NDX), US2000, DAX40, FTSE100, JP225, HSI y ASX200.",
            authDescriptionEn = "Built-in keyless free feed for Gold (GC=F / XAUUSD), US30 (^DJI), SPX500 (^GSPC), NAS100 (^NDX), US2000, DAX40, FTSE100, JP225, HSI, and ASX200.",
            credentialFields = emptyList(),
            sampleSymbols = listOf("GC=F", "^GSPC", "^NDX", "^DJI", "^GDAXI")
        )
    )

    fun findSpec(providerId: String, customProviders: List<CustomProviderEntity> = emptyList()): ProviderSpec? {
        builtInProviders.firstOrNull { it.providerId == providerId }?.let { return it }
        val custom = customProviders.firstOrNull { it.providerId == providerId } ?: return null
        return ProviderSpec(
            providerId = custom.providerId,
            displayName = custom.name,
            shortName = custom.shortName,
            category = ProviderCategory.CUSTOM,
            defaultAssetClass = runCatching { AssetClass.valueOf(custom.defaultAssetClass) }.getOrDefault(AssetClass.CRYPTO),
            hasPublicCandlesWithoutKey = custom.authMode == "NONE",
            supportsLiveWs = custom.wsUrl.isNotBlank(),
            supportsDemoEnv = false,
            authDescriptionEs = "Proveedor REST personalizado (${custom.baseUrl}).",
            authDescriptionEn = "Custom REST provider (${custom.baseUrl}).",
            credentialFields = if (custom.authMode == "NONE") emptyList() else listOf(
                CredentialFieldSpec("apiKey", "API Key / Token", "API Key / Token", "Token o clave API", isSecret = true, isRequired = true),
                CredentialFieldSpec("apiSecret", "Secret (opcional HMAC)", "Secret (optional HMAC)", "Secret", isSecret = true, isRequired = false)
            ),
            sampleSymbols = emptyList()
        )
    }

    val DEFAULT_PUBLIC_SEARCH_PROVIDERS: Set<String> = setOf(
        ExchangeId.BITGET_FUTURES.id,
        ExchangeId.BINANCE_SPOT.id,
        ExchangeId.BYBIT_LINEAR.id,
        ExchangeId.INDICES.id
    )

    fun isProviderEnabledForSearch(
        providerId: String,
        apiConnections: List<ApiConnectionEntity>,
        customProviders: List<CustomProviderEntity>,
        hiddenProviderIds: Set<String>,
        activeProviderId: String
    ): Boolean {
        if (providerId in hiddenProviderIds) return false
        if (providerId in DEFAULT_PUBLIC_SEARCH_PROVIDERS) return true
        if (providerId == activeProviderId) return true
        if (apiConnections.any { it.providerId == providerId && it.enabled && it.encryptedPayload.isNotBlank() }) {
            return true
        }
        if (customProviders.any { it.providerId == providerId }) return true
        return false
    }

    fun shortNameFor(providerId: String, customProviders: List<CustomProviderEntity> = emptyList()): String =
        findSpec(providerId, customProviders)?.shortName ?: ExchangeId.fromId(providerId).shortName
}
