package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PineCopilotDraftState
import com.example.data.local.PineCopilotDraftStore
import com.example.data.repository.GeminiChatTurn
import com.example.data.repository.GeminiRepository
import com.example.data.repository.GeminiRole
import com.example.data.repository.PineCopilotEngine
import com.example.data.security.GeminiKeyStore
import com.example.engine.pine.PineStarterLibrary
import com.example.i18n.AppLanguage
import com.example.viewmodel.TerminalViewModel
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class GeminiModule2Test {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitUntilCondition(timeoutMs: Long = 6_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            Thread.sleep(25L)
            ShadowLooper.idleMainLooper()
            composeRule.waitForIdle()
        }
        ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()
    }

    @Test
    fun pineCopilotDraftStore_persistsChatCodeAndErrorsPerScriptId() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PineCopilotDraftStore(context)
        val alphaId = "custom_alpha_test_1"
        val betaId = "custom_beta_test_2"
        store.delete(alphaId)
        store.delete(betaId)

        val alphaState = PineCopilotDraftState(
            scriptId = alphaId,
            scriptTitle = "Alpha EMA",
            codeDraft = "//@version=6\nindicator(\"Alpha\")\nplot(ta.bogus(close, 9))",
            lastPublishedCode = "",
            pendingErrors = listOf("L3: Unsupported function 'ta.bogus' in TradeCanvas Pine v6"),
            isDraftWithErrors = true,
            hasQuotaOrNetworkBlock = true,
            messages = listOf(
                GeminiChatTurn(id = "u1", role = GeminiRole.USER, text = "Crea un indicador EMA"),
                GeminiChatTurn(id = "m1", role = GeminiRole.MODEL, text = "Aquí tienes el código")
            )
        )
        store.save(alphaState)

        assertTrue(store.draftWithErrorIds.value.contains(alphaId))
        assertFalse(store.draftWithErrorIds.value.contains(betaId))

        // Reload in fresh instance
        val reloadedStore = PineCopilotDraftStore(context)
        assertTrue(reloadedStore.draftWithErrorIds.value.contains(alphaId))
        val loaded = reloadedStore.load(alphaId)
        assertNotNull(loaded)
        assertEquals("Alpha EMA", loaded!!.scriptTitle)
        assertEquals(2, loaded.messages.size)
        assertEquals("Crea un indicador EMA", loaded.messages[0].text)
        assertEquals(1, loaded.pendingErrors.size)
        assertTrue(loaded.isDraftWithErrors)
        assertTrue(loaded.hasQuotaOrNetworkBlock)

        reloadedStore.delete(alphaId)
        assertFalse(reloadedStore.draftWithErrorIds.value.contains(alphaId))
    }

    @Test
    fun pineCopilotEngine_validatesStarters_catchesErrors_andExtractsFencedCode() {
        // 1. All 9 built-in TradeCanvas Pine v6 starter templates must pass validation cleanly
        PineStarterLibrary.examples.forEach { starter ->
            val report = PineCopilotEngine.validatePineScript(
                scriptId = starter.id,
                title = starter.titleEn,
                sourceCode = starter.sourceCode,
                candles = emptyList()
            )
            assertTrue(
                "Starter ${starter.id} failed validation: ${report.formattedErrors}",
                report.isValid
            )
        }

        // 2. Broken scripts must fail with actionable line diagnostics
        val brokenMissingDecl = PineCopilotEngine.validatePineScript(
            scriptId = "broken_1",
            title = "Broken",
            sourceCode = "x = ta.unknown_func(close, 10)\nplot(x",
            candles = emptyList()
        )
        assertFalse(brokenMissingDecl.isValid)
        assertTrue(brokenMissingDecl.formattedErrors.any { it.contains("ta.unknown_func") })
        assertTrue(brokenMissingDecl.formattedErrors.any { it.contains("Unclosed '('") })
        assertTrue(brokenMissingDecl.formattedErrors.any { it.contains("Missing indicator") })

        // 3. Fenced Pine extraction & System Prompt spec coverage
        val reply = """
            Claro, aquí tienes tu script:
            ```pine
            //@version=5
            indicator("EMA 21", overlay=true)
            plot(ta.ema(close, 21), title="EMA 21", color=#00E676)
            ```
        """.trimIndent()
        val extracted = PineCopilotEngine.extractPineCode(reply)
        assertNotNull(extracted)
        assertTrue(extracted!!.startsWith("//@version=6"))
        assertTrue(extracted.contains("ta.ema(close, 21)"))

        val sysPrompt = PineCopilotEngine.buildCopilotSystemPrompt(
            language = AppLanguage.ES,
            scriptTitle = "Test Script",
            currentCode = ""
        )
        assertTrue(sysPrompt.contains("ta.ema"))
        assertTrue(sysPrompt.contains("strategy.entry"))
        assertTrue(sysPrompt.contains("input.int"))
    }

    @Test
    fun pineStudio_hidesAiCopilotEvenWhenGeminiKeyIsActive() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ViewModelProvider(composeRule.activity)[TerminalViewModel::class.java]
        vm.saveGeminiApiKey("AIzaSyVerifyPineAiRemovedKey12345")
        composeRule.waitForIdle()

        // Main screen chart AI Analyst button now lives inside bottom 3-dots menu when key is active
        composeRule.onNodeWithTag("chart_more_tools_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_chart_analyst_button").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_pine_manager_from_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_hub_add_new_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_wizard_name_input").performTextInput("No AI Pine Test")
        composeRule.onNodeWithTag("pine_wizard_step1_next").performClick()
        composeRule.waitForIdle()

        // AI Copilot UI must NOT exist in Pine Studio even with an active Gemini key
        composeRule.onNodeWithTag("pine_copilot_chat_button").assertDoesNotExist()
        composeRule.onNodeWithTag("pine_copilot_panel").assertDoesNotExist()

        // Manual broken code still gets blocked by local validator with no AI fix buttons
        val brokenCode = "//@version=6\nindicator(\"Broken\", overlay=true)\nx = ta.unknown_fn(close, 10)\nplot(x)"
        composeRule.onNodeWithTag("pine_wizard_code_input").performTextInput(brokenCode)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_wizard_step2_finish").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_wizard_error_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_wizard_fix_with_ai_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("pine_wizard_open_ai_chat_btn").assertDoesNotExist()
        assertFalse(vm.pineScripts.value.any { it.title == "No AI Pine Test" })
    }
}
