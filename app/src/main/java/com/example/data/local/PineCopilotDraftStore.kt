package com.example.data.local

import android.content.Context
import com.example.data.repository.GeminiChatTurn
import com.example.data.repository.GeminiRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class PineCopilotDraftState(
    val scriptId: String,
    val scriptTitle: String,
    val codeDraft: String = "",
    val lastPublishedCode: String = "",
    val pendingErrors: List<String> = emptyList(),
    val isDraftWithErrors: Boolean = false,
    val hasQuotaOrNetworkBlock: Boolean = false,
    val messages: List<GeminiChatTurn> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

/**
 * Stores per-scriptId Copilot conversation history, generated code drafts,
 * and pending compiler/runtime errors in private app storage as atomic JSON files.
 * Never stores API keys.
 */
class PineCopilotDraftStore(context: Context) {

    private val lock = Any()
    private val dir: File = File(context.applicationContext.filesDir, "pine_copilot_drafts").apply {
        if (!exists()) mkdirs()
    }

    private val _draftWithErrorIds = MutableStateFlow(scanDraftWithErrorIds())
    val draftWithErrorIds: StateFlow<Set<String>> = _draftWithErrorIds.asStateFlow()

    fun load(scriptId: String): PineCopilotDraftState? {
        if (scriptId.isBlank()) return null
        synchronized(lock) {
            val file = fileFor(scriptId)
            if (!file.exists()) return null
            return runCatching {
                val json = JSONObject(file.readText(Charsets.UTF_8))
                parseState(json, scriptId)
            }.getOrNull()
        }
    }

    fun save(state: PineCopilotDraftState) {
        if (state.scriptId.isBlank()) return
        synchronized(lock) {
            if (!dir.exists()) dir.mkdirs()
            val payload = JSONObject().apply {
                put("scriptId", state.scriptId)
                put("scriptTitle", state.scriptTitle)
                put("codeDraft", state.codeDraft)
                put("lastPublishedCode", state.lastPublishedCode)
                put("isDraftWithErrors", state.isDraftWithErrors)
                put("hasQuotaOrNetworkBlock", state.hasQuotaOrNetworkBlock)
                put("updatedAtMs", state.updatedAtMs)
                put(
                    "pendingErrors",
                    JSONArray().apply {
                        state.pendingErrors.forEach { put(it) }
                    }
                )
                put(
                    "messages",
                    JSONArray().apply {
                        state.messages.takeLast(40).forEach { turn ->
                            put(
                                JSONObject().apply {
                                    put("id", turn.id)
                                    put("role", turn.role.name)
                                    put("text", turn.text)
                                    put("timestampMs", turn.timestampMs)
                                }
                            )
                        }
                    }
                )
            }.toString(2)

            val target = fileFor(state.scriptId)
            val tmp = File(dir, "${target.name}.tmp")
            tmp.writeText(payload, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(payload, Charsets.UTF_8)
                tmp.delete()
            }
            _draftWithErrorIds.value = scanDraftWithErrorIds()
        }
    }

    fun delete(scriptId: String) {
        if (scriptId.isBlank()) return
        synchronized(lock) {
            val target = fileFor(scriptId)
            if (target.exists()) target.delete()
            _draftWithErrorIds.value = scanDraftWithErrorIds()
        }
    }

    fun refreshDraftIndex() {
        synchronized(lock) {
            _draftWithErrorIds.value = scanDraftWithErrorIds()
        }
    }

    private fun scanDraftWithErrorIds(): Set<String> {
        val files = dir.listFiles() ?: return emptySet()
        val ids = LinkedHashSet<String>()
        files.forEach { f ->
            if (!f.isFile || !f.name.endsWith(".json")) return@forEach
            runCatching {
                val json = JSONObject(f.readText(Charsets.UTF_8))
                val isDraft = json.optBoolean("isDraftWithErrors", false)
                val errorsArr = json.optJSONArray("pendingErrors")
                val hasErr = isDraft || (errorsArr != null && errorsArr.length() > 0 && json.optBoolean("hasQuotaOrNetworkBlock", false))
                val id = json.optString("scriptId", "")
                if (hasErr && id.isNotBlank()) ids.add(id)
            }
        }
        return ids
    }

    private fun parseState(json: JSONObject, fallbackId: String): PineCopilotDraftState {
        val errArr = json.optJSONArray("pendingErrors")
        val errors = buildList {
            if (errArr != null) {
                for (i in 0 until errArr.length()) {
                    val s = errArr.optString(i, "").trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }
        val msgArr = json.optJSONArray("messages")
        val msgs = buildList {
            if (msgArr != null) {
                for (i in 0 until msgArr.length()) {
                    val item = msgArr.optJSONObject(i) ?: continue
                    val role = runCatching {
                        GeminiRole.valueOf(item.optString("role", GeminiRole.USER.name))
                    }.getOrDefault(GeminiRole.USER)
                    val text = item.optString("text", "")
                    if (text.isBlank()) continue
                    add(
                        GeminiChatTurn(
                            id = item.optString("id", "turn_$i"),
                            role = role,
                            text = text,
                            timestampMs = item.optLong("timestampMs", 0L)
                        )
                    )
                }
            }
        }
        return PineCopilotDraftState(
            scriptId = json.optString("scriptId", fallbackId).ifBlank { fallbackId },
            scriptTitle = json.optString("scriptTitle", ""),
            codeDraft = json.optString("codeDraft", ""),
            lastPublishedCode = json.optString("lastPublishedCode", ""),
            pendingErrors = errors,
            isDraftWithErrors = json.optBoolean("isDraftWithErrors", false),
            hasQuotaOrNetworkBlock = json.optBoolean("hasQuotaOrNetworkBlock", false),
            messages = msgs,
            updatedAtMs = json.optLong("updatedAtMs", System.currentTimeMillis())
        )
    }

    private fun fileFor(scriptId: String): File {
        val safe = scriptId.replace(Regex("[^A-Za-z0-9._-]"), "_").take(96).ifBlank { "default" }
        return File(dir, "$safe.json")
    }
}
