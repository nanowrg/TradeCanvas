package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AlertDao
import com.example.data.local.AlertEventEntity
import com.example.data.local.AlertRuleEntity
import com.example.data.local.DegenDatabase
import com.example.data.repository.AlertDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlertCustomMessageAndRotationTest {

    private class InMemoryAlertDao : AlertDao {
        private var nextId = 1L
        private val rulesFlow = MutableStateFlow<List<AlertRuleEntity>>(emptyList())
        private val eventsFlow = MutableStateFlow<List<AlertEventEntity>>(emptyList())

        override fun observeRules(): Flow<List<AlertRuleEntity>> = rulesFlow.asStateFlow()
        override fun observeEvents(): Flow<List<AlertEventEntity>> = eventsFlow.asStateFlow()
        override suspend fun getEnabledRules(): List<AlertRuleEntity> = rulesFlow.value.filter { it.enabled }
        override suspend fun getAllRules(): List<AlertRuleEntity> = rulesFlow.value
        override suspend fun upsertRule(rule: AlertRuleEntity): Long {
            val id = if (rule.id == 0L) nextId++ else rule.id
            val stored = rule.copy(id = id)
            rulesFlow.value = rulesFlow.value.filterNot { it.id == id } + stored
            return id
        }
        override suspend fun deleteRule(id: Long) {
            rulesFlow.value = rulesFlow.value.filterNot { it.id == id }
        }
        override suspend fun insertEvent(event: AlertEventEntity) {
            eventsFlow.value = listOf(event) + eventsFlow.value
        }
        override suspend fun clearEvents() {
            eventsFlow.value = emptyList()
        }
    }

    @Test
    fun evaluatePriceTickUsesCustomMessageWhenProvidedAndFallsBackWhenBlank() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dao = InMemoryAlertDao()
        val dispatcher = AlertDispatcher(ctx, dao)

        dispatcher.addPriceRule(
            providerId = "BITGET_FUTURES",
            symbol = "BTCUSDT",
            conditionType = "PRICE_ABOVE",
            thresholdPrice = 100_000.0,
            customMessage = "  Ruptura confirmada, revisar entrada  "
        )
        dispatcher.addPriceRule(
            providerId = "BITGET_FUTURES",
            symbol = "ETHUSDT",
            conditionType = "PRICE_BELOW",
            thresholdPrice = 3_000.0,
            customMessage = "   "
        )

        val stored = dao.getAllRules()
        assertEquals("Ruptura confirmada, revisar entrada", stored.first { it.symbol == "BTCUSDT" }.customMessage)
        assertNull(stored.first { it.symbol == "ETHUSDT" }.customMessage)

        val customEvent = dispatcher.evaluatePriceTick(
            providerId = "BITGET_FUTURES",
            providerShortName = "Bitget",
            symbol = "BTCUSDT",
            prevPrice = 99_500.0,
            currentPrice = 100_200.0,
            webhookUrl = ""
        )
        assertNotNull(customEvent)
        assertEquals("Ruptura confirmada, revisar entrada", customEvent!!.message)

        val fallbackEvent = dispatcher.evaluatePriceTick(
            providerId = "BITGET_FUTURES",
            providerShortName = "Bitget",
            symbol = "ETHUSDT",
            prevPrice = 3_050.0,
            currentPrice = 2_980.0,
            webhookUrl = ""
        )
        assertNotNull(fallbackEvent)
        assertTrue(fallbackEvent!!.message.contains("PRICE_BELOW"))
        assertTrue(fallbackEvent.message.contains("2980"))
    }

    @Test
    fun migration8To9AddsCustomMessageColumnPreservingExistingRows() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(ctx)
            .name(null) // in-memory SQLite
            .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE alert_rules (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            exchange TEXT NOT NULL,
                            symbol TEXT NOT NULL,
                            conditionType TEXT NOT NULL,
                            thresholdPrice REAL,
                            signalName TEXT,
                            enabled INTEGER NOT NULL,
                            lastTriggeredAtMs INTEGER,
                            createdAtMs INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        try {
            val db = helper.writableDatabase
            db.execSQL(
                "INSERT INTO alert_rules (exchange, symbol, conditionType, thresholdPrice, signalName, enabled, lastTriggeredAtMs, createdAtMs) " +
                    "VALUES ('BITGET_FUTURES', 'BTCUSDT', 'PRICE_ABOVE', 95000.0, NULL, 1, NULL, 1000)"
            )

            DegenDatabase.MIGRATION_8_9.migrate(db)

            db.query("SELECT symbol, customMessage FROM alert_rules").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("BTCUSDT", cursor.getString(0))
                assertTrue(cursor.isNull(1))
            }
            db.execSQL("UPDATE alert_rules SET customMessage = 'Soporte clave'")
            db.query("SELECT customMessage FROM alert_rules").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Soporte clave", cursor.getString(0))
            }
        } finally {
            helper.close()
        }
    }

    @Test
    fun mainActivityUsesSensorOrientation() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val info = ctx.packageManager.getActivityInfo(
            ComponentName(ctx, MainActivity::class.java),
            0
        )
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR, info.screenOrientation)
    }
}
