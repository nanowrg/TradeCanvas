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
    fun copilotUi_hiddenWhenKeyInactive_enablesInNewAndEdit_autoFixesAndOpensPreview() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ViewModelProvider(composeRule.activity)[TerminalViewModel::class.java]
        vm.deleteGeminiApiKey()
        GeminiKeyStore(context).deleteApiKey()
        composeRule.waitForIdle()

        // Step A: Open Pine Studio -> Add New -> Step 1 Name -> Step 2 Code while API Key is INACTIVE
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_pine_manager_from_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_hub_add_new_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_wizard_name_input").performTextInput("EMA AI Test")
        composeRule.onNodeWithTag("pine_wizard_step1_next").performClick()
        composeRule.waitForIdle()

        // Global visibility rule: Copilot icon MUST be absent when hasActiveGeminiKey == false
        composeRule.onNodeWithTag("pine_copilot_chat_button").assertDoesNotExist()
        composeRule.onNodeWithTag("pine_copilot_panel").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.waitForIdle()

        // Step B: Save Gemini API Key in Settings -> Data tab
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_3").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_data_gemini_ai_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_gemini_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("gemini_api_key_input").performScrollTo().performTextInput("AIzaSyModule2CopilotTestKey1234")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_gemini_key_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gemini_status_badge").assertTextContains("Activa")
        composeRule.onNodeWithTag("close_settings_button").performClick()
        composeRule.waitForIdle()

        // Configure scripted Gemini mock: Call 1 returns broken code, Call 2 returns valid Pine v6 code
        val callCount = AtomicInteger(0)
        var secondPromptBody = ""
        val mockHttp = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val idx = callCount.incrementAndGet()
                val req = chain.request()
                val buf = Buffer()
                req.body?.writeTo(buf)
                val bodyJson = JSONObject(buf.readUtf8())
                if (idx >= 2) {
                    val contents = bodyJson.getJSONArray("contents")
                    secondPromptBody = contents.getJSONObject(contents.length() - 1)
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")
                }
                val replyText = if (idx == 1) {
                    "Borrador inicial:\n```pine\n//@version=6\nindicator(\"EMA AI\", overlay=true)\ne = ta.unknown_magic(close, 9)\nplot(e, title=\"EMA\")\n```"
                } else {
                    "Corregido con función válida:\n```pine\n//@version=6\nindicator(\"EMA AI\", overlay=true)\ne = ta.ema(close, 9)\nplot(e, title=\"EMA 9\", color=#00E676, linewidth=2)\n```"
                }
                val respJson = JSONObject().apply {
                    put(
                        "candidates",
                        org.json.JSONArray().put(
                            JSONObject().put(
                                "content",
                                JSONObject().put(
                                    "parts",
                                    org.json.JSONArray().put(JSONObject().put("text", replyText))
                                )
                            )
                        )
                    )
                }.toString()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(respJson.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()
        vm.geminiRepository = GeminiRepository(httpClient = mockHttp)

        // Open Pine Studio -> Add New -> assign name -> Step 2
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_pine_manager_from_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_hub_add_new_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_wizard_name_input").performTextInput("EMA AI Test")
        composeRule.onNodeWithTag("pine_wizard_step1_next").performClick()
        composeRule.waitForIdle()

        // Copilot icon now appears in editor top bar
        composeRule.onNodeWithTag("pine_copilot_chat_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_copilot_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("copilot_publish_button").assertIsDisplayed()

        // Prompt #1 -> Gemini returns broken code
        composeRule.onNodeWithTag("copilot_prompt_input").performTextInput("Crea una EMA rápida")
        composeRule.onNodeWithTag("copilot_send_button").performClick()
        waitUntilCondition { !vm.uiState.value.isCopilotLoading && vm.uiState.value.copilotMessages.size >= 2 }

        // Press Publicar -> MUST fail validation, show error panel + Corregir errores, and NOT open preview
        composeRule.onNodeWithTag("copilot_publish_button").performClick()
        waitUntilCondition { vm.uiState.value.copilotPendingErrors.isNotEmpty() }

        composeRule.onNodeWithTag("copilot_error_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("copilot_fix_errors_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_live_preview_panel").assertDoesNotExist()

        // Press Corregir errores -> Gemini auto-fixes using error log
        composeRule.onNodeWithTag("copilot_fix_errors_button").performClick()
        waitUntilCondition { !vm.uiState.value.isCopilotLoading && callCount.get() >= 2 }
        assertTrue(secondPromptBody.contains("ta.unknown_magic"))

        // Press Publicar again -> 0 errors -> closes Copilot & opens existing Live Preview!
        composeRule.onNodeWithTag("copilot_publish_button").performClick()
        waitUntilCondition {
            composeRule.onAllNodesWithTag("pine_live_preview_panel").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pine_live_preview_panel").assertIsDisplayed()

        // Copilot button remains available in Fullscreen Edit mode for incremental refinements
        composeRule.onNodeWithTag("pine_copilot_chat_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_copilot_panel").assertIsDisplayed()
        composeRule.onNodeWithText("Crea una EMA rápida").assertIsDisplayed()
    }

    @Test
    fun copilotUi_quota429WithPendingErrors_savesDraftAndResumesInEditLater() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ViewModelProvider(composeRule.activity)[TerminalViewModel::class.java]
        vm.saveGeminiApiKey("AIzaSyQuotaResumeDraftKey12345")
        composeRule.waitForIdle()

        val httpCalls = AtomicInteger(0)
        val mockHttp = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val count = httpCalls.incrementAndGet()
                val req = chain.request()
                if (count == 1) {
                    val replyText = "Código con error:\n```pine\n//@version=6\nindicator(\"Draft Script\")\nx = ta.invalid_fn(close)\nplot(x)\n```"
                    val respJson = JSONObject().apply {
                        put(
                            "candidates",
                            org.json.JSONArray().put(
                                JSONObject().put(
                                    "content",
                                    JSONObject().put(
                                        "parts",
                                        org.json.JSONArray().put(JSONObject().put("text", replyText))
                                    )
                                )
                            )
                        )
                    }.toString()
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(respJson.toResponseBody("application/json".toMediaType()))
                        .build()
                } else {
                    val errBody = """{"error":{"code":429,"message":"Quota exceeded","status":"RESOURCE_EXHAUSTED"}}"""
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(429)
                        .message("Too Many Requests")
                        .body(errBody.toResponseBody("application/json".toMediaType()))
                        .build()
                }
            })
            .build()
        vm.geminiRepository = GeminiRepository(httpClient = mockHttp)

        // Create new script -> generate broken code -> Publish fails -> Corregir errores triggers 429
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_pine_manager_from_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_hub_add_new_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_wizard_name_input").performTextInput("Draft Recovery")
        composeRule.onNodeWithTag("pine_wizard_step1_next").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pine_copilot_chat_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("copilot_prompt_input").performTextInput("Indicador personalizado de ruptura")
        composeRule.onNodeWithTag("copilot_send_button").performClick()
        waitUntilCondition { !vm.uiState.value.isCopilotLoading && vm.uiState.value.copilotMessages.size >= 2 }

        composeRule.onNodeWithTag("copilot_publish_button").performClick()
        waitUntilCondition { vm.uiState.value.copilotPendingErrors.isNotEmpty() }

        // Now trigger auto-fix -> hits HTTP 429 RESOURCE_EXHAUSTED
        composeRule.onNodeWithTag("copilot_fix_errors_button").performClick()
        waitUntilCondition { vm.uiState.value.copilotShowSaveDraftOption }

        composeRule.onNodeWithTag("copilot_error_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("copilot_save_draft_button").assertIsDisplayed().performClick()
        waitUntilCondition {
            vm.pineScripts.value.any { !it.isBuiltIn && it.title == "Draft Recovery" }
        }

        val savedDraft = vm.pineScripts.value.first { !it.isBuiltIn && it.title == "Draft Recovery" }
        assertFalse("Saved broken draft must stay inactive on chart", savedDraft.isActive)
        assertTrue(vm.uiState.value.copilotDraftWithErrorsIds.contains(savedDraft.id))

        // Close Pine Studio completely, then reopen Edit on the saved draft script
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_pine_manager_from_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_hub_edit_btn").performClick()
        composeRule.waitForIdle()

        // If custom script list opened (multiple custom scripts), select Draft Recovery
        if (composeRule.onAllNodesWithText("Draft Recovery").fetchSemanticsNodes().isNotEmpty() &&
            composeRule.onAllNodesWithTag("pine_copilot_chat_button").fetchSemanticsNodes().isEmpty()
        ) {
            composeRule.onNodeWithTag("pine_draft_badge_${savedDraft.id}", useUnmergedTree = true).assertIsDisplayed()
            composeRule.onNodeWithText("Draft Recovery").performClick()
            composeRule.waitForIdle()
        }

        // Open Copilot on reopened saved script -> previous conversation & pending errors are preserved!
        composeRule.onNodeWithTag("pine_copilot_chat_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Indicador personalizado de ruptura").assertIsDisplayed()
        composeRule.onNodeWithTag("copilot_error_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("copilot_fix_errors_button").assertIsDisplayed()
    }

    @Test
    fun wizardAndEdit_blockInvalidManualCode_andFixWithAiButtonAutoCorrects() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ViewModelProvider(composeRule.activity)[TerminalViewModel::class.java]
        vm.deleteGeminiApiKey()
        GeminiKeyStore(context).deleteApiKey()
        composeRule.waitForIdle()

        // 1. Enter Create Step 2 with INACTIVE Gemini key & enter broken Pine code manually
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_pine_manager_from_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_hub_add_new_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_wizard_name_input").performTextInput("Manual Broken Fix")
        composeRule.onNodeWithTag("pine_wizard_step1_next").performClick()
        composeRule.waitForIdle()

        val brokenCode = "//@version=6\nindicator(\"Manual Broken\", overlay=true)\nx = ta.unknown_fn(close, 10)\nplot(x)"
        composeRule.onNodeWithTag("pine_wizard_code_input").performTextInput(brokenCode)
        composeRule.waitForIdle()

        // Press Siguiente -> MUST block save/apply, show error panel, and keep AI buttons hidden
        composeRule.onNodeWithTag("pine_wizard_step2_finish").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pine_wizard_error_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_wizard_fix_with_ai_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("pine_wizard_open_ai_chat_btn").assertDoesNotExist()
        assertFalse(
            "Broken script must NOT be applied or saved to chart",
            vm.pineScripts.value.any { it.title == "Manual Broken Fix" }
        )

        // 2. Activate Gemini Key & configure mock HTTP auto-fix
        vm.saveGeminiApiKey("AIzaSyManualFixBridgeTestKey999")
        composeRule.waitForIdle()

        val fixCalls = AtomicInteger(0)
        var capturedFixPrompt = ""
        val mockHttp = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                fixCalls.incrementAndGet()
                val req = chain.request()
                val buf = Buffer()
                req.body?.writeTo(buf)
                val bodyJson = JSONObject(buf.readUtf8())
                val contents = bodyJson.getJSONArray("contents")
                capturedFixPrompt = contents.getJSONObject(contents.length() - 1)
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                val fixedReply = """
                    Corregido:
                    ```pine
                    //@version=6
                    indicator("Manual Broken Fix", overlay=true)
                    x = ta.ema(close, 10)
                    plot(x, title="EMA 10", color=#00E676)
                    ```
                """.trimIndent()
                val respJson = JSONObject().put(
                    "candidates",
                    org.json.JSONArray().put(
                        JSONObject().put(
                            "content",
                            JSONObject().put(
                                "parts",
                                org.json.JSONArray().put(JSONObject().put("text", fixedReply))
                            )
                        )
                    )
                ).toString()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(respJson.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()
        vm.geminiRepository = GeminiRepository(httpClient = mockHttp)

        // Tap Siguiente again -> blocks & now offers "Corregir con IA" + "Abrir chat IA"
        composeRule.onNodeWithTag("pine_wizard_step2_finish").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_wizard_error_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_wizard_open_ai_chat_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("pine_wizard_fix_with_ai_btn").assertIsDisplayed().performClick()

        waitUntilCondition { !vm.uiState.value.isCopilotLoading && fixCalls.get() >= 1 }
        assertTrue(capturedFixPrompt.contains("ta.unknown_fn"))

        // Switch back to editor or close Copilot -> fixed code is in editor -> Siguiente now succeeds cleanly!
        composeRule.onNodeWithTag("copilot_manual_edit_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pine_wizard_step2_finish").performClick()

        waitUntilCondition {
            vm.pineScripts.value.any { !it.isBuiltIn && it.title == "Manual Broken Fix" }
        }
        val created = vm.pineScripts.value.first { !it.isBuiltIn && it.title == "Manual Broken Fix" }
        assertTrue(created.isActive)
        assertTrue(created.sourceCode.contains("ta.ema(close, 10)"))
    }
}
