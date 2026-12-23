package com.example.data.security

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TelegramConfigState(
    val hasToken: Boolean = false,
    val maskedToken: String = "",
    val chatId: String = "",
    val enabled: Boolean = false
) {
    val isConfigured: Boolean
        get() = enabled && hasToken && chatId.isNotBlank()
}

/**
 * Local encrypted persistence for Telegram Bot API alerts integration.
 * The Bot Token is encrypted with Android Keystore AES-256-GCM (falling back to app-bound AES/GCM
 * only under Robolectric), never logged or exported in plain backups.
 */
class TelegramConfigStore(
    context: Context,
    private val cipher: GeminiSecretCipher? = null
) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_FILE_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<TelegramConfigState> = _state.asStateFlow()

    private fun encryptValue(plaintext: String): String {
        return cipher?.encrypt(plaintext)
            ?: DefaultGeminiSecretCipher.encryptWithContext(appContext, plaintext)
    }

    private fun decryptValue(encoded: String): String {
        return cipher?.decrypt(encoded)
            ?: DefaultGeminiSecretCipher.decryptWithContext(appContext, encoded)
    }

    private fun readDecryptedToken(): String {
        val rawEncrypted = prefs.getString(KEY_BOT_TOKEN_ENC, "").orEmpty()
        if (rawEncrypted.isBlank()) return ""
        return normalizeBotToken(decryptValue(rawEncrypted))
    }

    private fun readDecryptedChatId(): String {
        val rawEncrypted = prefs.getString(KEY_CHAT_ID_ENC, "").orEmpty()
        if (rawEncrypted.isNotBlank()) {
            return runCatching { decryptValue(rawEncrypted) }.getOrDefault("").trim()
        }
        val legacyPlain = prefs.getString(KEY_CHAT_ID, "").orEmpty().trim()
        if (legacyPlain.isNotBlank()) {
            val encrypted = runCatching { encryptValue(legacyPlain) }.getOrNull()?.takeIf { it.isNotBlank() }
            if (encrypted != null) {
                prefs.edit()
                    .putString(KEY_CHAT_ID_ENC, encrypted)
                    .remove(KEY_CHAT_ID)
                    .commit()
            }
            return legacyPlain
        }
        return ""
    }

    private fun readState(): TelegramConfigState {
        val token = readDecryptedToken()
        val chatId = readDecryptedChatId()
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        return TelegramConfigState(
            hasToken = token.isNotBlank(),
            maskedToken = buildMask(token),
            chatId = chatId,
            enabled = enabled
        )
    }

    fun getBotToken(): String = readDecryptedToken()

    fun getChatId(): String = readDecryptedChatId()

    fun saveConfig(rawToken: String?, rawChatId: String, enabled: Boolean): Boolean {
        val cleanChatId = rawChatId.trim()
        val candidateToken = rawToken?.let { normalizeBotToken(it) }?.takeIf { it.isNotBlank() }
        val resolvedToken = candidateToken ?: readDecryptedToken()
        if (resolvedToken.isBlank() || !resolvedToken.contains(':') || cleanChatId.isBlank()) {
            return false
        }
        val encryptedToken = if (candidateToken != null) {
            runCatching { encryptValue(resolvedToken) }.getOrNull()?.takeIf { it.isNotBlank() } ?: return false
        } else {
            prefs.getString(KEY_BOT_TOKEN_ENC, "").orEmpty()
        }
        val encryptedChatId = runCatching { encryptValue(cleanChatId) }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: return false
        if (encryptedToken.isBlank()) return false
        val committed = prefs.edit()
            .putString(KEY_BOT_TOKEN_ENC, encryptedToken)
            .putString(KEY_CHAT_ID_ENC, encryptedChatId)
            .remove(KEY_CHAT_ID)
            .putBoolean(KEY_ENABLED, enabled)
            .commit()
        if (!committed) return false
        _state.value = TelegramConfigState(
            hasToken = true,
            maskedToken = buildMask(resolvedToken),
            chatId = cleanChatId,
            enabled = enabled
        )
        return true
    }

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).commit()
        _state.value = readState()
    }

    fun clearConfig() {
        prefs.edit()
            .remove(KEY_BOT_TOKEN_ENC)
            .remove(KEY_CHAT_ID_ENC)
            .remove(KEY_CHAT_ID)
            .putBoolean(KEY_ENABLED, false)
            .commit()
        _state.value = TelegramConfigState()
    }

    fun refreshFromStorage() {
        _state.value = readState()
    }

    companion object {
        private const val PREFS_FILE_NAME = "tradecanvas_telegram_secure_prefs"
        private const val KEY_BOT_TOKEN_ENC = "telegram_bot_token_enc_v1"
        private const val KEY_CHAT_ID_ENC = "telegram_chat_id_enc_v1"
        private const val KEY_CHAT_ID = "telegram_chat_id_v1"
        private const val KEY_ENABLED = "telegram_enabled_v1"

        fun normalizeBotToken(raw: String): String {
            val trimmed = raw.trim()
            return if (trimmed.startsWith("bot", ignoreCase = true) && trimmed.contains(':')) {
                trimmed.substring(3).trim()
            } else {
                trimmed
            }
        }

        fun buildMask(rawToken: String): String {
            val t = rawToken.trim()
            if (t.isEmpty()) return ""
            return if (t.length <= 10) {
                LocalCredentialCrypto.maskSecret(t)
            } else {
                "${t.take(6)}••••••${t.takeLast(4)}"
            }
        }
    }
}
