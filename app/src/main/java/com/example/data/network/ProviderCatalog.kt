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

    val FIXED_DEFAULT_PROVIDERS: Set<String> = setOf(
        ExchangeId.BITUNIX_FUTURES.id,
        ExchangeId.BINANCE_SPOT.id,
        ExchangeId.BITGET_FUTURES.id,
        "SIMPLEFX"
    )

    fun isFixedDefault(providerId: String): Boolean = providerId in FIXED_DEFAULT_PROVIDERS

    val builtInProviders: List<ProviderSpec> = listOf(
        ProviderSpec(
            providerId = ExchangeId.BITUNIX_FUTURES.id,
            displayName = "Bitunix Futures",
            shortName = "Bitunix",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = true,
            supportsDemoEnv = false,
            authDescriptionEs = "Predeterminado · Velas públicas gratis. Firma privada opcional: doble SHA-256 (API Key + Secret).",
            authDescriptionEn = "Default · Free public candles. Optional private auth: double SHA-256 (API Key + Secret).",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key (api-key)", "API Key (api-key)", "Bitunix API Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "Secret Key", "Secret Key", "Bitunix Secret Key", isSecret = true)
            ),
            sampleSymbols = listOf("BTCUSDT", "ETHUSDT", "SOLUSDT", "PAXGUSDT")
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
            authDescriptionEs = "Predeterminado · Spot público gratis. Cuenta privada opcional: X-MBX-APIKEY + HMAC-SHA256.",
            authDescriptionEn = "Default · Free public Spot data. Optional private auth: X-MBX-APIKEY + HMAC-SHA256.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key", "API Key", "Binance API Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "Secret Key", "Secret Key", "Binance Secret Key", isSecret = true)
            ),
            sampleSymbols = listOf("BTCUSDT", "ETHUSDT", "SOLUSDT", "BNBUSDT")
        ),
        ProviderSpec(
            providerId = ExchangeId.BITGET_FUTURES.id,
            displayName = "Bitget Futures (USDT-M)",
            shortName = "Bitget",
            category = ProviderCategory.CRYPTO_EXCHANGE,
            defaultAssetClass = AssetClass.CRYPTO,
            hasPublicCandlesWithoutKey = true,
            supportsLiveWs = true,
            supportsDemoEnv = true,
            authDescriptionEs = "Predeterminado · Datos públicos gratis. Cuenta privada opcional: HMAC-SHA256 + Passphrase.",
            authDescriptionEn = "Default · Free public market data. Optional private auth: HMAC-SHA256 + Passphrase.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key", "API Key", "bg_...", isSecret = false),
                CredentialFieldSpec("apiSecret", "Secret Key", "Secret Key", "Secret Key", isSecret = true),
                CredentialFieldSpec("passphrase", "Passphrase", "Passphrase", "Passphrase", isSecret = true)
            ),
            sampleSymbols = listOf("BTCUSDT", "ETHUSDT", "SOLUSDT", "XAUUSDT")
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
            authDescriptionEs = "Predeterminado · Velas y WS gratis (Cripto, Oro, Índices, Forex). Cuenta v3 opcional con Client ID y Secret.",
            authDescriptionEn = "Default · Free public candles & WS (Crypto, Gold, Indices, FX). Optional v3 auth with Client ID & Secret.",
            credentialFields = listOf(
                CredentialFieldSpec("clientId", "Client ID / Key ID", "Client ID / Key ID", "SimpleFX clientId", isSecret = false),
                CredentialFieldSpec("clientSecret", "Client Secret", "Client Secret", "SimpleFX clientSecret", isSecret = true)
            ),
            sampleSymbols = listOf("BTCUSD", "ETHUSD", "XAUUSD", "US500", "US100", "DE40", "US30", "EURUSD")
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
            authDescriptionEs = "Fuente gratuita integrada sin credenciales para Oro (GC=F), US30, SPX500, NAS100, DAX40, JP225 y Forex.",
            authDescriptionEn = "Built-in keyless free feed for Gold (GC=F), US30, SPX500, NAS100, DAX40, JP225 & FX.",
            credentialFields = emptyList(),
            sampleSymbols = listOf("GC=F", "^GSPC", "^NDX", "^DJI", "^GDAXI")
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
            authDescriptionEs = "Datos públicos gratis (Live y Testnet). Cuenta privada opcional con X-BAPI-API-KEY + HMAC-SHA256.",
            authDescriptionEn = "Free public market data (Live & Testnet). Optional private auth with X-BAPI-API-KEY + HMAC-SHA256.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key", "API Key", "Bybit API Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "API Secret", "API Secret", "Bybit Secret", isSecret = true)
            ),
            sampleSymbols = listOf("BTCUSDT", "ETHUSDT", "PAXGUSDT")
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
            authDescriptionEs = "Datos públicos gratis. Cuenta privada opcional con OK-ACCESS-KEY, HMAC-SHA256 y Passphrase.",
            authDescriptionEn = "Free public data. Optional private auth with OK-ACCESS-KEY, HMAC-SHA256, and Passphrase.",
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
            authDescriptionEn = "Free public OHLC & WebSocket v2. Optional private auth via API-Key + HMAC-SHA512.",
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
            authDescriptionEs = "Datos Spot públicos gratis (BTC-USD, ETH-USD, SOL-USD) y WebSocket en vivo.",
            authDescriptionEn = "Free public Spot market data (BTC-USD, ETH-USD, SOL-USD) & live WebSocket.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key (opcional)", "API Key (optional)", "Coinbase Key", isSecret = false, isRequired = false),
                CredentialFieldSpec("apiSecret", "Secret Base64 (opcional)", "Base64 Secret (optional)", "Coinbase Secret", isSecret = true, isRequired = false),
                CredentialFieldSpec("passphrase", "Passphrase (opcional)", "Passphrase (optional)", "Passphrase", isSecret = true, isRequired = false)
            ),
            sampleSymbols = listOf("BTC-USD", "ETH-USD", "SOL-USD")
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
            authDescriptionEs = "Velas Spot gratis sin clave. Cuenta privada opcional con API Key + Secret + Passphrase.",
            authDescriptionEn = "Free public Spot candles. Optional private auth with API Key, Secret, and Passphrase.",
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
            authDescriptionEs = "Velas públicas gratis sin clave. Cuenta privada opcional con X-MEXC-APIKEY + HMAC-SHA256.",
            authDescriptionEn = "Free public klines. Optional private auth with X-MEXC-APIKEY + HMAC-SHA256.",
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
            authDescriptionEs = "Velas públicas Spot v4 gratis. Cuenta privada opcional con KEY + SIGN (HMAC-SHA512).",
            authDescriptionEn = "Free public Spot v4 candlesticks. Optional private auth with KEY + SIGN (HMAC-SHA512).",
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
            authDescriptionEs = "Velas Swap v2 gratis sin clave. Cuenta privada opcional con X-BX-APIKEY + HMAC-SHA256.",
            authDescriptionEn = "Free public Swap v2 klines. Optional private auth with X-BX-APIKEY + HMAC-SHA256.",
            credentialFields = listOf(
                CredentialFieldSpec("apiKey", "API Key", "API Key", "BingX API Key", isSecret = false),
                CredentialFieldSpec("apiSecret", "Secret Key", "Secret Key", "BingX Secret Key", isSecret = true)
            ),
            sampleSymbols = listOf("BTC-USDT", "ETH-USDT")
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
            supportsLiveWs = false,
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

    val DEFAULT_PUBLIC_SEARCH_PROVIDERS: Set<String> = FIXED_DEFAULT_PROVIDERS + setOf(
        ExchangeId.INDICES.id
    )

    fun isProviderEnabledForSearch(
        providerId: String,
        apiConnections: List<ApiConnectionEntity>,
        customProviders: List<CustomProviderEntity>,
        hiddenProviderIds: Set<String>,
        activeProviderId: String
    ): Boolean {
        if (providerId in FIXED_DEFAULT_PROVIDERS) return true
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
