package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.R
import com.example.engine.pine.MewEvoSource
import com.example.engine.pine.MewNativeEvaluator
import com.example.engine.pine.OrbNativeEvaluator
import com.example.model.AssetClass
import com.example.model.ExchangeId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CandleEntity::class,
        WatchlistEntity::class,
        PineScriptEntity::class,
        AlertRuleEntity::class,
        AlertEventEntity::class,
        ChartDrawingEntity::class,
        ApiConnectionEntity::class,
        CustomProviderEntity::class,
        WatchlistGroupEntity::class,
        WatchlistGroupItemEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class DegenDatabase : RoomDatabase() {
    abstract fun candleDao(): CandleDao
    abstract fun watchlistDao(): WatchlistDao
    abstract fun pineScriptDao(): PineScriptDao
    abstract fun alertDao(): AlertDao
    abstract fun drawingDao(): DrawingDao
    abstract fun apiConnectionDao(): ApiConnectionDao
    abstract fun customProviderDao(): CustomProviderDao
    abstract fun watchlistGroupDao(): WatchlistGroupDao

    companion object {
        @Volatile
        private var INSTANCE: DegenDatabase? = null

        @Volatile
        private var instanceDbPath: String? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chart_drawings ADD COLUMN price3 REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE chart_drawings ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chart_drawings ADD COLUMN timeMs3 INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chart_drawings ADD COLUMN pointsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE chart_drawings ADD COLUMN styleConfigJson TEXT NOT NULL DEFAULT '{}'")
                db.execSQL("ALTER TABLE chart_drawings ADD COLUMN paneId TEXT NOT NULL DEFAULT 'main'")
                db.execSQL("ALTER TABLE chart_drawings ADD COLUMN zOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chart_drawings ADD COLUMN timeframeVisibilityJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `watchlist_groups` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `colorHex` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `watchlist_group_items` (
                        `groupId` TEXT NOT NULL,
                        `exchange` TEXT NOT NULL,
                        `symbol` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`groupId`, `exchange`, `symbol`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_watchlist_group_items_groupId_sortOrder` ON `watchlist_group_items` (`groupId`, `sortOrder`)"
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE watchlist_group_items ADD COLUMN sectionName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE watchlist_group_items ADD COLUMN flagColorHex INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alert_rules ADD COLUMN customMessage TEXT")
            }
        }

        fun getInstance(context: Context): DegenDatabase {
            val appCtx = context.applicationContext
            val dbPath = appCtx.getDatabasePath("degenview_terminal.db").absolutePath
            val existing = INSTANCE
            if (existing != null && instanceDbPath == dbPath) {
                return existing
            }
            return synchronized(this) {
                val recheck = INSTANCE
                if (recheck != null && instanceDbPath == dbPath) {
                    return@synchronized recheck
                }
                // In Robolectric, each test creates a distinct app DB path; do not close the
                // previous instance synchronously because its background Room Flow observers may still be draining.
                val instance = Room.databaseBuilder(
                    appCtx,
                    DegenDatabase::class.java,
                    "degenview_terminal.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instanceDbPath = dbPath
                CoroutineScope(Dispatchers.IO).launch {
                    seedDefaults(instance, appCtx)
                }
                instance
            }
        }

        private fun loadMewEvoSource(context: Context): String =
            runCatching {
                context.resources.openRawResource(R.raw.mew_evo)
                    .bufferedReader()
                    .use { it.readText() }
                    .takeIf { it.isNotBlank() }
            }.getOrNull() ?: MewEvoSource.MEW_EVO_SCRIPT_HEADER

        suspend fun seedDefaults(db: DegenDatabase, context: Context? = null) {
            db.watchlistDao().deleteByExchanges(listOf("BITGET_SPOT", "BINANCE_FUTURES"))
            db.watchlistDao().deleteSymbol("SIMPLEFX", "SPX500")
            db.watchlistDao().deleteSymbol("SIMPLEFX", "NDX100")
            db.watchlistDao().deleteSymbol("SIMPLEFX", "GER40")
            val defaultWatchlist = listOf(
                // Bitget Futures (USDT-M only)
                WatchlistEntity(ExchangeId.BITGET_FUTURES.id, "BTCUSDT", "BTC/USDT", "Bitcoin USDT Perpetual", AssetClass.CRYPTO.name, "UTC", 0.1, true, 1),
                WatchlistEntity(ExchangeId.BITGET_FUTURES.id, "ETHUSDT", "ETH/USDT", "Ethereum USDT Perpetual", AssetClass.CRYPTO.name, "UTC", 0.01, true, 2),
                WatchlistEntity(ExchangeId.BITGET_FUTURES.id, "SOLUSDT", "SOL/USDT", "Solana USDT Perpetual", AssetClass.CRYPTO.name, "UTC", 0.001, true, 3),
                WatchlistEntity(ExchangeId.BITGET_FUTURES.id, "XRPUSDT", "XRP/USDT", "Ripple USDT Perpetual", AssetClass.CRYPTO.name, "UTC", 0.0001, false, 4),
                WatchlistEntity(ExchangeId.BITGET_FUTURES.id, "XAUUSDT", "XAU/USDT", "Gold Tether Perpetual", AssetClass.GOLD.name, "UTC", 0.01, true, 5),
                // Bitunix Futures
                WatchlistEntity(ExchangeId.BITUNIX_FUTURES.id, "BTCUSDT", "BTC/USDT", "Bitunix Bitcoin Perp", AssetClass.CRYPTO.name, "UTC", 0.1, true, 10),
                WatchlistEntity(ExchangeId.BITUNIX_FUTURES.id, "ETHUSDT", "ETH/USDT", "Bitunix Ethereum Perp", AssetClass.CRYPTO.name, "UTC", 0.01, false, 11),
                WatchlistEntity(ExchangeId.BITUNIX_FUTURES.id, "SOLUSDT", "SOL/USDT", "Bitunix Solana Perp", AssetClass.CRYPTO.name, "UTC", 0.001, false, 12),
                WatchlistEntity(ExchangeId.BITUNIX_FUTURES.id, "PAXGUSDT", "XAU/PAXG", "Bitunix Gold PAXG Perp", AssetClass.GOLD.name, "UTC", 0.1, false, 13),
                // Bybit Linear
                WatchlistEntity(ExchangeId.BYBIT_LINEAR.id, "BTCUSDT", "BTC/USDT", "Bybit Bitcoin Perpetual", AssetClass.CRYPTO.name, "UTC", 0.1, true, 20),
                WatchlistEntity(ExchangeId.BYBIT_LINEAR.id, "ETHUSDT", "ETH/USDT", "Bybit Ethereum Perpetual", AssetClass.CRYPTO.name, "UTC", 0.01, true, 21),
                WatchlistEntity(ExchangeId.BYBIT_LINEAR.id, "PAXGUSDT", "XAU/PAXG", "Bybit Gold Token Perp", AssetClass.GOLD.name, "UTC", 0.1, false, 22),
                // Binance Spot (Spot only)
                WatchlistEntity(ExchangeId.BINANCE_SPOT.id, "BTCUSDT", "BTC/USDT", "Bitcoin / Tether Binance Spot", AssetClass.CRYPTO.name, "UTC", 0.01, true, 30),
                WatchlistEntity(ExchangeId.BINANCE_SPOT.id, "ETHUSDT", "ETH/USDT", "Ethereum / Tether Binance Spot", AssetClass.CRYPTO.name, "UTC", 0.01, false, 31),
                WatchlistEntity(ExchangeId.BINANCE_SPOT.id, "SOLUSDT", "SOL/USDT", "Solana / Tether Binance Spot", AssetClass.CRYPTO.name, "UTC", 0.01, false, 32),
                WatchlistEntity(ExchangeId.BINANCE_SPOT.id, "BNBUSDT", "BNB/USDT", "BNB / Tether Binance Spot", AssetClass.CRYPTO.name, "UTC", 0.01, false, 33),
                WatchlistEntity(ExchangeId.BINANCE_SPOT.id, "PAXGUSDT", "PAXG/USDT", "Gold PAX Binance Spot", AssetClass.GOLD.name, "UTC", 0.1, false, 34),
                // OKX Swap
                WatchlistEntity(ExchangeId.OKX_SWAP.id, "BTC-USDT-SWAP", "BTC/USDT", "OKX Bitcoin Swap", AssetClass.CRYPTO.name, "UTC", 0.1, false, 40),
                WatchlistEntity(ExchangeId.OKX_SWAP.id, "ETH-USDT-SWAP", "ETH/USDT", "OKX Ethereum Swap", AssetClass.CRYPTO.name, "UTC", 0.01, false, 41),
                // Global Indices (for ORB Evo v4) & Gold Futures (Yahoo Finance Free)
                WatchlistEntity(ExchangeId.INDICES.id, "^GSPC", "SPX500", "S&P 500 Index", AssetClass.INDEX.name, "America/New_York", 0.25, true, 50),
                WatchlistEntity(ExchangeId.INDICES.id, "^NDX", "NAS100", "Nasdaq 100 Index", AssetClass.INDEX.name, "America/New_York", 0.25, true, 51),
                WatchlistEntity(ExchangeId.INDICES.id, "^DJI", "US30", "Dow Jones 30 Index", AssetClass.INDEX.name, "America/New_York", 1.0, true, 52),
                WatchlistEntity(ExchangeId.INDICES.id, "^RUT", "US2000", "Russell 2000 Index", AssetClass.INDEX.name, "America/New_York", 0.1, false, 53),
                WatchlistEntity(ExchangeId.INDICES.id, "^GDAXI", "DAX40", "DAX Performance Index", AssetClass.INDEX.name, "Europe/Berlin", 0.5, true, 54),
                WatchlistEntity(ExchangeId.INDICES.id, "^FTSE", "FTSE100", "FTSE 100 Index", AssetClass.INDEX.name, "Europe/London", 0.5, false, 55),
                WatchlistEntity(ExchangeId.INDICES.id, "^STOXX50E", "SX5E", "Euro Stoxx 50", AssetClass.INDEX.name, "Europe/Berlin", 0.5, false, 56),
                WatchlistEntity(ExchangeId.INDICES.id, "^N225", "JP225", "Nikkei 225 Index", AssetClass.INDEX.name, "Asia/Tokyo", 1.0, false, 57),
                WatchlistEntity(ExchangeId.INDICES.id, "^HSI", "HSI", "Hang Seng Index", AssetClass.INDEX.name, "Asia/Hong_Kong", 1.0, false, 58),
                WatchlistEntity(ExchangeId.INDICES.id, "^AXJO", "ASX200", "S&P/ASX 200 Index", AssetClass.INDEX.name, "Australia/Sydney", 0.5, false, 59),
                WatchlistEntity(ExchangeId.INDICES.id, "GC=F", "XAU/USD", "Gold Futures (XAU/USD)", AssetClass.GOLD.name, "America/New_York", 0.1, true, 59),
                // Free Forex Majors (Yahoo Finance Free)
                WatchlistEntity(ExchangeId.INDICES.id, "EURUSD=X", "EUR/USD", "Euro / US Dollar (Yahoo Free)", AssetClass.FOREX.name, "UTC", 0.0001, true, 60),
                WatchlistEntity(ExchangeId.INDICES.id, "GBPUSD=X", "GBP/USD", "British Pound / US Dollar (Yahoo Free)", AssetClass.FOREX.name, "UTC", 0.0001, false, 61),
                WatchlistEntity(ExchangeId.INDICES.id, "USDJPY=X", "USD/JPY", "US Dollar / Japanese Yen (Yahoo Free)", AssetClass.FOREX.name, "UTC", 0.001, false, 62),
                WatchlistEntity(ExchangeId.INDICES.id, "AUDUSD=X", "AUD/USD", "Australian Dollar / US Dollar (Yahoo Free)", AssetClass.FOREX.name, "UTC", 0.0001, false, 63),
                WatchlistEntity(ExchangeId.INDICES.id, "USDCAD=X", "USD/CAD", "US Dollar / Canadian Dollar (Yahoo Free)", AssetClass.FOREX.name, "UTC", 0.0001, false, 64),
                WatchlistEntity(ExchangeId.INDICES.id, "USDCHF=X", "USD/CHF", "US Dollar / Swiss Franc (Yahoo Free)", AssetClass.FOREX.name, "UTC", 0.0001, false, 65),
                // SimpleFX Broker (Free Public Candles + WS + v3 Key Auth)
                WatchlistEntity("SIMPLEFX", "BTCUSD", "BTCUSD", "SimpleFX Bitcoin / USD", AssetClass.CRYPTO.name, "UTC", 0.1, false, 66),
                WatchlistEntity("SIMPLEFX", "ETHUSD", "ETHUSD", "SimpleFX Ethereum / USD", AssetClass.CRYPTO.name, "UTC", 0.01, false, 67),
                WatchlistEntity("SIMPLEFX", "XAUUSD", "XAUUSD", "SimpleFX Gold Spot", AssetClass.GOLD.name, "UTC", 0.01, false, 68),
                WatchlistEntity("SIMPLEFX", "US500", "US500", "SimpleFX S&P 500 Index", AssetClass.INDEX.name, "America/New_York", 0.25, false, 69),
                WatchlistEntity("SIMPLEFX", "US100", "US100", "SimpleFX Nasdaq 100 Index", AssetClass.INDEX.name, "America/New_York", 0.25, false, 70),
                WatchlistEntity("SIMPLEFX", "DE40", "DE40", "SimpleFX Germany DAX 40", AssetClass.INDEX.name, "Europe/Berlin", 0.5, false, 71),
                WatchlistEntity("SIMPLEFX", "US30", "US30", "SimpleFX Dow Jones 30 Index", AssetClass.INDEX.name, "America/New_York", 1.0, false, 71),
                WatchlistEntity("SIMPLEFX", "EURUSD", "EUR/USD", "SimpleFX Euro / US Dollar", AssetClass.FOREX.name, "UTC", 0.00001, false, 71),
                // Kraken, KuCoin, MEXC, Gate.io, BingX (Free Public Crypto APIs + Optional Private Keys)
                WatchlistEntity("KRAKEN", "XBTUSD", "BTC/USD", "Kraken Bitcoin / USD", AssetClass.CRYPTO.name, "UTC", 0.1, false, 72),
                WatchlistEntity("KRAKEN", "ETHUSD", "ETH/USD", "Kraken Ethereum / USD", AssetClass.CRYPTO.name, "UTC", 0.01, false, 73),
                WatchlistEntity("KUCOIN", "BTC-USDT", "BTC/USDT", "KuCoin Bitcoin Spot", AssetClass.CRYPTO.name, "UTC", 0.1, false, 75),
                WatchlistEntity("KUCOIN", "ETH-USDT", "ETH/USDT", "KuCoin Ethereum Spot", AssetClass.CRYPTO.name, "UTC", 0.01, false, 76),
                WatchlistEntity("MEXC", "BTCUSDT", "BTC/USDT", "MEXC Bitcoin Spot", AssetClass.CRYPTO.name, "UTC", 0.01, false, 80),
                WatchlistEntity("MEXC", "SOLUSDT", "SOL/USDT", "MEXC Solana Spot", AssetClass.CRYPTO.name, "UTC", 0.001, false, 81),
                WatchlistEntity("GATE_IO", "BTC_USDT", "BTC/USDT", "Gate.io Bitcoin Spot", AssetClass.CRYPTO.name, "UTC", 0.1, false, 85),
                WatchlistEntity("GATE_IO", "ETH_USDT", "ETH/USDT", "Gate.io Ethereum Spot", AssetClass.CRYPTO.name, "UTC", 0.01, false, 86),
                WatchlistEntity("BINGX", "BTC-USDT", "BTC/USDT", "BingX Bitcoin Perp", AssetClass.CRYPTO.name, "UTC", 0.1, false, 90),
                WatchlistEntity("BINGX", "ETH-USDT", "ETH/USDT", "BingX Ethereum Perp", AssetClass.CRYPTO.name, "UTC", 0.01, false, 91),
                // OANDA v20 (Free Practice / Live Token), Twelve Data, Finnhub, Alpha Vantage
                WatchlistEntity("OANDA_V20", "XAU_USD", "XAU/USD", "OANDA Gold Spot", AssetClass.GOLD.name, "America/New_York", 0.01, false, 95),
                WatchlistEntity("OANDA_V20", "EUR_USD", "EUR/USD", "OANDA Euro / US Dollar", AssetClass.FOREX.name, "UTC", 0.0001, false, 96),
                WatchlistEntity("OANDA_V20", "SPX500_USD", "SPX500", "OANDA S&P 500 CFD", AssetClass.INDEX.name, "America/New_York", 0.25, false, 97),
                WatchlistEntity("OANDA_V20", "NAS100_USD", "NAS100", "OANDA Nasdaq 100 CFD", AssetClass.INDEX.name, "America/New_York", 0.25, false, 98),
                WatchlistEntity("TWELVE_DATA", "BTC/USD", "BTC/USD", "Twelve Data Bitcoin", AssetClass.CRYPTO.name, "UTC", 0.1, false, 100),
                WatchlistEntity("TWELVE_DATA", "XAU/USD", "XAU/USD", "Twelve Data Gold", AssetClass.GOLD.name, "America/New_York", 0.01, false, 101),
                WatchlistEntity("TWELVE_DATA", "SPX", "SPX500", "Twelve Data S&P 500", AssetClass.INDEX.name, "America/New_York", 0.25, false, 102),
                WatchlistEntity("FINNHUB", "BINANCE:BTCUSDT", "BTC/USDT", "Finnhub Crypto Feed", AssetClass.CRYPTO.name, "UTC", 0.1, false, 105),
                WatchlistEntity("FINNHUB", "OANDA:XAU_USD", "XAU/USD", "Finnhub Gold Feed", AssetClass.GOLD.name, "America/New_York", 0.01, false, 106),
                WatchlistEntity("ALPHA_VANTAGE", "SPY", "SPX500 ETF", "Alpha Vantage SPY", AssetClass.INDEX.name, "America/New_York", 0.01, false, 110),
                // Coinbase Exchange (Public + Optional Keys)
                WatchlistEntity(ExchangeId.COINBASE.id, "BTC-USD", "BTC/USD", "Coinbase Bitcoin USD", AssetClass.CRYPTO.name, "UTC", 0.01, false, 115),
                WatchlistEntity(ExchangeId.COINBASE.id, "ETH-USD", "ETH/USD", "Coinbase Ethereum USD", AssetClass.CRYPTO.name, "UTC", 0.01, false, 116),
                WatchlistEntity(ExchangeId.COINBASE.id, "SOL-USD", "SOL/USD", "Coinbase Solana USD", AssetClass.CRYPTO.name, "UTC", 0.01, false, 117),
                // Alpaca Markets (US Stocks/ETFs & Crypto)
                WatchlistEntity(ExchangeId.ALPACA.id, "AAPL", "AAPL", "Apple Inc. (US Equity)", AssetClass.STOCK.name, "America/New_York", 0.01, false, 120),
                WatchlistEntity(ExchangeId.ALPACA.id, "NVDA", "NVDA", "NVIDIA Corp. (US Equity)", AssetClass.STOCK.name, "America/New_York", 0.01, false, 121),
                WatchlistEntity(ExchangeId.ALPACA.id, "TSLA", "TSLA", "Tesla Inc. (US Equity)", AssetClass.STOCK.name, "America/New_York", 0.01, false, 122),
                WatchlistEntity(ExchangeId.ALPACA.id, "SPY", "SPY", "SPDR S&P 500 ETF", AssetClass.INDEX.name, "America/New_York", 0.01, false, 123),
                WatchlistEntity(ExchangeId.ALPACA.id, "QQQ", "QQQ", "Invesco QQQ Trust", AssetClass.INDEX.name, "America/New_York", 0.01, false, 124),
                WatchlistEntity(ExchangeId.ALPACA.id, "BTC/USD", "BTC/USD", "Alpaca Crypto BTC/USD", AssetClass.CRYPTO.name, "UTC", 0.1, false, 125)
            )
            db.watchlistDao().insertIgnore(defaultWatchlist)

            val nowMs = System.currentTimeMillis()
            val groupDao = db.watchlistGroupDao()
            if (groupDao.getGroupCount() == 0) {
                val seedGroups = listOf(
                    WatchlistGroupEntity("list_crypto", "Cripto", 0xFF00E676L, 0, nowMs),
                    WatchlistGroupEntity("list_indices", "Índices NY", 0xFF2962FFL, 1, nowMs + 1L),
                    WatchlistGroupEntity("list_gold_macro", "Oro & Macro", 0xFFFACC15L, 2, nowMs + 2L),
                    WatchlistGroupEntity("list_forex", "Forex", 0xFF06B6D4L, 3, nowMs + 3L)
                )
                groupDao.insertGroupsIgnore(seedGroups)
                val seedItems = listOf(
                    // Cripto
                    WatchlistGroupItemEntity("list_crypto", ExchangeId.BITGET_FUTURES.id, "BTCUSDT", 0, sectionName = "BITGET FUT"),
                    WatchlistGroupItemEntity("list_crypto", ExchangeId.BITGET_FUTURES.id, "ETHUSDT", 1, sectionName = "BITGET FUT"),
                    WatchlistGroupItemEntity("list_crypto", ExchangeId.BITGET_FUTURES.id, "SOLUSDT", 2, sectionName = "BITGET FUT"),
                    WatchlistGroupItemEntity("list_crypto", ExchangeId.BITGET_FUTURES.id, "XRPUSDT", 3, sectionName = "BITGET FUT"),
                    WatchlistGroupItemEntity("list_crypto", ExchangeId.BINANCE_SPOT.id, "BNBUSDT", 4, sectionName = "SPOT"),
                    // Índices NY
                    WatchlistGroupItemEntity("list_indices", ExchangeId.INDICES.id, "^GSPC", 0, sectionName = "INDICES"),
                    WatchlistGroupItemEntity("list_indices", ExchangeId.INDICES.id, "^NDX", 1, sectionName = "INDICES"),
                    WatchlistGroupItemEntity("list_indices", ExchangeId.INDICES.id, "^DJI", 2, sectionName = "INDICES"),
                    WatchlistGroupItemEntity("list_indices", ExchangeId.INDICES.id, "^RUT", 3, sectionName = "INDICES"),
                    WatchlistGroupItemEntity("list_indices", ExchangeId.INDICES.id, "^GDAXI", 4, sectionName = "INDICES"),
                    // Oro & Macro
                    WatchlistGroupItemEntity("list_gold_macro", ExchangeId.INDICES.id, "GC=F", 0, sectionName = "ORO & MACRO"),
                    WatchlistGroupItemEntity("list_gold_macro", ExchangeId.BITGET_FUTURES.id, "XAUUSDT", 1, sectionName = "ORO & MACRO"),
                    WatchlistGroupItemEntity("list_gold_macro", ExchangeId.BINANCE_SPOT.id, "PAXGUSDT", 2, sectionName = "ORO & MACRO"),
                    WatchlistGroupItemEntity("list_gold_macro", ExchangeId.INDICES.id, "^GSPC", 3, sectionName = "INDICES"),
                    // Forex
                    WatchlistGroupItemEntity("list_forex", ExchangeId.INDICES.id, "EURUSD=X", 0, sectionName = "FOREX"),
                    WatchlistGroupItemEntity("list_forex", ExchangeId.INDICES.id, "GBPUSD=X", 1, sectionName = "FOREX"),
                    WatchlistGroupItemEntity("list_forex", ExchangeId.INDICES.id, "USDJPY=X", 2, sectionName = "FOREX"),
                    WatchlistGroupItemEntity("list_forex", ExchangeId.INDICES.id, "AUDUSD=X", 3, sectionName = "FOREX"),
                    WatchlistGroupItemEntity("list_forex", ExchangeId.INDICES.id, "USDCAD=X", 4, sectionName = "FOREX"),
                    WatchlistGroupItemEntity("list_forex", ExchangeId.INDICES.id, "USDCHF=X", 5, sectionName = "FOREX")
                )
                groupDao.insertGroupItemsIgnore(seedItems)
            }
            db.pineScriptDao().deleteById(MewEvoSource.MEW_EVO_ID)
            val defaultScripts = buildList {
                add(
                    PineScriptEntity(
                        id = OrbNativeEvaluator.ORB_ID,
                        title = OrbNativeEvaluator.ORB_TITLE,
                        sourceCode = OrbNativeEvaluator.HEADER_SOURCE,
                        isBuiltIn = true,
                        isActive = true,
                        inputOverridesJson = "{}",
                        updatedAtMs = nowMs
                    )
                )
                add(
                    PineScriptEntity(
                        id = MewNativeEvaluator.MEW_ID,
                        title = MewNativeEvaluator.MEW_TITLE,
                        sourceCode = MewNativeEvaluator.HEADER_SOURCE,
                        isBuiltIn = true,
                        isActive = false,
                        inputOverridesJson = "{}",
                        updatedAtMs = nowMs - 500L
                    )
                )
                MewEvoSource.BUNDLED_SAMPLE_SCRIPTS.forEachIndexed { idx, sample ->
                    add(
                        PineScriptEntity(
                            id = sample.id,
                            title = sample.title,
                            sourceCode = sample.sourceCode,
                            isBuiltIn = false,
                            isActive = false,
                            inputOverridesJson = "{}",
                            updatedAtMs = nowMs - ((idx + 1) * 1000L)
                        )
                    )
                }
            }
            db.pineScriptDao().insertIgnore(defaultScripts)
            db.pineScriptDao().updateBuiltInSource(OrbNativeEvaluator.ORB_ID, OrbNativeEvaluator.HEADER_SOURCE)
            db.pineScriptDao().updateBuiltInSource(MewNativeEvaluator.MEW_ID, MewNativeEvaluator.HEADER_SOURCE)
        }
    }
}
