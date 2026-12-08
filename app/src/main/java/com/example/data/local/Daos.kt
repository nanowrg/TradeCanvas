package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CandleDao {
    @Query(
        "SELECT * FROM candles WHERE exchange = :exchange AND symbol = :symbol AND timeframe = :timeframe " +
            "ORDER BY openTimeMs ASC"
    )
    suspend fun getCandles(exchange: String, symbol: String, timeframe: String): List<CandleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCandles(candles: List<CandleEntity>)

    @Query("DELETE FROM candles")
    suspend fun clearAllCandles()

    @Query("SELECT COUNT(*) FROM candles")
    suspend fun getCandleCount(): Int

    @Query(
        "DELETE FROM candles WHERE exchange = :exchange AND symbol = :symbol AND timeframe = :timeframe " +
            "AND openTimeMs NOT IN (" +
            "SELECT openTimeMs FROM candles WHERE exchange = :exchange AND symbol = :symbol AND timeframe = :timeframe " +
            "ORDER BY openTimeMs DESC LIMIT :keepLimit)"
    )
    suspend fun trimOldCandles(exchange: String, symbol: String, timeframe: String, keepLimit: Int = 5500)
}

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlist ORDER BY isFavorite DESC, sortOrder ASC, symbol ASC")
    fun observeWatchlist(): Flow<List<WatchlistEntity>>

    @Query("SELECT * FROM watchlist")
    suspend fun getAll(): List<WatchlistEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(items: List<WatchlistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WatchlistEntity)

    @Query("UPDATE watchlist SET isFavorite = :favorite WHERE exchange = :exchange AND symbol = :symbol")
    suspend fun setFavorite(exchange: String, symbol: String, favorite: Boolean)

    @Query("DELETE FROM watchlist WHERE exchange = :exchange AND symbol = :symbol")
    suspend fun deleteSymbol(exchange: String, symbol: String)

    @Query("DELETE FROM watchlist WHERE exchange IN (:exchanges)")
    suspend fun deleteByExchanges(exchanges: List<String>)
}

@Dao
interface PineScriptDao {
    @Query("SELECT * FROM pine_scripts ORDER BY isBuiltIn DESC, updatedAtMs DESC")
    fun observeScripts(): Flow<List<PineScriptEntity>>

    @Query("SELECT * FROM pine_scripts")
    suspend fun getAll(): List<PineScriptEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(items: List<PineScriptEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(script: PineScriptEntity)

    @Query("UPDATE pine_scripts SET sourceCode = :sourceCode WHERE id = :id AND isBuiltIn = 1")
    suspend fun updateBuiltInSource(id: String, sourceCode: String)

    @Query("DELETE FROM pine_scripts WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomScript(id: String)
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM alert_rules ORDER BY createdAtMs DESC")
    fun observeRules(): Flow<List<AlertRuleEntity>>

    @Query("SELECT * FROM alert_events ORDER BY triggeredAtMs DESC LIMIT 100")
    fun observeEvents(): Flow<List<AlertEventEntity>>

    @Query("SELECT * FROM alert_rules WHERE enabled = 1")
    suspend fun getEnabledRules(): List<AlertRuleEntity>

    @Query("SELECT * FROM alert_rules ORDER BY createdAtMs DESC")
    suspend fun getAllRules(): List<AlertRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AlertRuleEntity): Long

    @Query("DELETE FROM alert_rules WHERE id = :id")
    suspend fun deleteRule(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: AlertEventEntity)

    @Query("DELETE FROM alert_events")
    suspend fun clearEvents()
}

@Dao
interface DrawingDao {
    @Query("SELECT * FROM chart_drawings WHERE exchange = :exchange AND symbol = :symbol ORDER BY zOrder ASC, createdAtMs ASC")
    fun observeDrawings(exchange: String, symbol: String): Flow<List<ChartDrawingEntity>>

    @Query("SELECT * FROM chart_drawings WHERE symbol = :symbol ORDER BY zOrder ASC, createdAtMs ASC")
    fun observeDrawingsBySymbol(symbol: String): Flow<List<ChartDrawingEntity>>

    @Query("SELECT * FROM chart_drawings WHERE symbol = :symbol ORDER BY zOrder ASC, createdAtMs ASC")
    suspend fun getDrawingsBySymbol(symbol: String): List<ChartDrawingEntity>

    @Query("SELECT * FROM chart_drawings ORDER BY zOrder ASC, createdAtMs ASC")
    suspend fun getAll(): List<ChartDrawingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(drawing: ChartDrawingEntity)

    @Query("DELETE FROM chart_drawings WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM chart_drawings WHERE exchange = :exchange AND symbol = :symbol")
    suspend fun clearForMarket(exchange: String, symbol: String)

    @Query("DELETE FROM chart_drawings")
    suspend fun clearAll()
}

@Dao
interface ApiConnectionDao {
    @Query("SELECT * FROM api_connections ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<ApiConnectionEntity>>

    @Query("SELECT * FROM api_connections")
    suspend fun getAll(): List<ApiConnectionEntity>

    @Query("SELECT * FROM api_connections WHERE providerId = :providerId")
    suspend fun getById(providerId: String): ApiConnectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(conn: ApiConnectionEntity)

    @Query("DELETE FROM api_connections WHERE providerId = :providerId")
    suspend fun deleteById(providerId: String)
}

@Dao
interface CustomProviderDao {
    @Query("SELECT * FROM custom_providers ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<CustomProviderEntity>>

    @Query("SELECT * FROM custom_providers")
    suspend fun getAll(): List<CustomProviderEntity>

    @Query("SELECT * FROM custom_providers WHERE providerId = :providerId")
    suspend fun getById(providerId: String): CustomProviderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(provider: CustomProviderEntity)

    @Query("DELETE FROM custom_providers WHERE providerId = :providerId")
    suspend fun deleteById(providerId: String)
}
