package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "candles",
    primaryKeys = ["exchange", "symbol", "timeframe", "openTimeMs"],
    indices = [Index(value = ["exchange", "symbol", "timeframe", "openTimeMs"])]
)
data class CandleEntity(
    val exchange: String,
    val symbol: String,
    val timeframe: String,
    val openTimeMs: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
    val isConfirmed: Boolean
)

@Entity(
    tableName = "watchlist",
    primaryKeys = ["exchange", "symbol"]
)
data class WatchlistEntity(
    val exchange: String,
    val symbol: String,
    val displayName: String,
    val description: String,
    val assetClass: String,
    val timezone: String,
    val minTick: Double,
    val isFavorite: Boolean,
    val sortOrder: Int
)

@Entity(tableName = "watchlist_groups")
data class WatchlistGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val sortOrder: Int,
    val createdAtMs: Long
)

@Entity(
    tableName = "watchlist_group_items",
    primaryKeys = ["groupId", "exchange", "symbol"],
    indices = [Index(value = ["groupId", "sortOrder"])]
)
data class WatchlistGroupItemEntity(
    val groupId: String,
    val exchange: String,
    val symbol: String,
    val sortOrder: Int,
    val sectionName: String = "",
    val flagColorHex: Long = 0L
)

@Entity(tableName = "pine_scripts")
data class PineScriptEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceCode: String,
    val isBuiltIn: Boolean,
    val isActive: Boolean,
    val inputOverridesJson: String,
    val updatedAtMs: Long
)

@Entity(tableName = "alert_rules")
data class AlertRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exchange: String,
    val symbol: String,
    val conditionType: String, // PRICE_ABOVE, PRICE_BELOW, SCRIPT_SIGNAL
    val thresholdPrice: Double?,
    val signalName: String?,
    val enabled: Boolean,
    val lastTriggeredAtMs: Long?,
    val createdAtMs: Long,
    val customMessage: String? = null
)

@Entity(tableName = "alert_events")
data class AlertEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val exchange: String,
    val title: String,
    val message: String,
    val webhookSent: Boolean,
    val webhookStatus: String,
    val triggeredAtMs: Long
)

@Entity(
    tableName = "chart_drawings",
    indices = [Index(value = ["exchange", "symbol"])]
)
data class ChartDrawingEntity(
    @PrimaryKey val id: String,
    val exchange: String,
    val symbol: String,
    val toolType: String,
    val timeMs1: Long,
    val price1: Double,
    val timeMs2: Long,
    val price2: Double,
    val colorHex: Long,
    val strokeWidth: Float,
    val lineStyle: String,
    val labelText: String,
    val createdAtMs: Long,
    val price3: Double = 0.0,
    val isLocked: Boolean = false,
    val timeMs3: Long = 0L,
    val pointsJson: String = "[]",
    val styleConfigJson: String = "{}",
    val paneId: String = "main",
    val zOrder: Int = 0,
    val timeframeVisibilityJson: String = "[]"
)

@Entity(tableName = "api_connections")
data class ApiConnectionEntity(
    @PrimaryKey val providerId: String,
    val encryptedPayload: String,
    val environment: String, // LIVE or DEMO
    val enabled: Boolean,
    val lastTestStatus: String, // UNTESTED, OK, ERROR
    val lastTestMessage: String,
    val accountSummary: String,
    val updatedAtMs: Long
)

@Entity(tableName = "custom_providers")
data class CustomProviderEntity(
    @PrimaryKey val providerId: String,
    val name: String,
    val shortName: String,
    val defaultAssetClass: String, // CRYPTO, GOLD, INDEX
    val baseUrl: String,
    val candlesPath: String,
    val authMode: String, // NONE, QUERY_PARAM, HEADER, BEARER, HMAC_SHA256_HEADER
    val authParamName: String,
    val tf1m: String,
    val tf5m: String,
    val tf15m: String,
    val tf1h: String,
    val tf4h: String,
    val tf1d: String,
    val dataArrayPath: String,
    val timestampField: String,
    val openField: String,
    val highField: String,
    val lowField: String,
    val closeField: String,
    val volumeField: String,
    val timestampUnit: String, // MS, SEC, ISO
    val wsUrl: String,
    val createdAtMs: Long
)
