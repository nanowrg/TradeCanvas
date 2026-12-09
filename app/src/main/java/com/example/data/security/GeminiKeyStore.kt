package com.example.data.security

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.example.util.CompatBase64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

interface GeminiSecretCipher {
    fun encrypt(plaintext: String): String
    fun decrypt(encoded: String): String
}

object DefaultGeminiSecretCipher : GeminiSecretCipher {
    private const val JVM_FALLBACK_PREFIX = "v1j:"
    private const val GCM_TAG_BITS = 128

    private fun isRobolectricHarness(): Boolean =
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    private fun deriveAppBoundFallbackKey(context: Context): SecretKeySpec {
        val seed = "tradecanvas::gemini::${context.packageName}::${context.filesDir.absolutePath}"
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(StandardCharsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    fun encryptWithContext(context: Context, plaintext: String): String {
        if (plaintext.isBlank()) return ""
        val hwResult = runCatching { LocalCredentialCrypto.encryptString(plaintext) }
        if (hwResult.isSuccess) {
            return hwResult.getOrThrow()
        }
        if (!isRobolectricHarness()) {
            throw hwResult.exceptionOrNull()
                ?: IllegalStateException("Android Keystore encryption unavailable")
        }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveAppBoundFallbackKey(context), GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        return "$JVM_FALLBACK_PREFIX${CompatBase64.encodeToString(iv)}:${CompatBase64.encodeToString(cipherBytes)}"
    }

    fun decryptWithContext(context: Context, encoded: String): String {
        if (encoded.isBlank()) return ""
        if (encoded.startsWith("v1:")) {
            return LocalCredentialCrypto.decryptString(encoded)
        }
        if (encoded.startsWith(JVM_FALLBACK_PREFIX) && isRobolectricHarness()) {
            val parts = encoded.split(":", limit = 3)
            if (parts.size != 3) return ""
            return runCatching {
                val iv = CompatBase64.decode(parts[1])
                val cipherBytes = CompatBase64.decode(parts[2])
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, deriveAppBoundFallbackKey(context), GCMParameterSpec(GCM_TAG_BITS, iv))
                String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
            }.getOrDefault("")
        }
        return ""
    }

    override fun encrypt(plaintext: String): String = LocalCredentialCrypto.encryptString(plaintext)

    override fun decrypt(encoded: String): String = LocalCredentialCrypto.decryptString(encoded)
}

/**
 * Local encrypted persistence for the user's Gemini API Key.
 * Backed by Android Keystore AES-256-GCM ciphertext in MODE_PRIVATE SharedPreferences,
 * never exported in JSON backups and never logged.
 */
class GeminiKeyStore(
    context: Context,
    private val cipher: GeminiSecretCipher? = null
) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_FILE_NAME, Context.MODE_PRIVATE)

    private val _hasActiveGeminiKey = MutableStateFlow(readDecryptedKey().isNotBlank())
    val hasActiveGeminiKey: StateFlow<Boolean> = _hasActiveGeminiKey.asStateFlow()

    private val _maskedKeyPreview = MutableStateFlow(buildMask(readDecryptedKey()))
    val maskedKeyPreview: StateFlow<String> = _maskedKeyPreview.asStateFlow()

    private fun encryptValue(plaintext: String): String {
        return cipher?.encrypt(plaintext)
            ?: DefaultGeminiSecretCipher.encryptWithContext(appContext, plaintext)
    }

    private fun decryptValue(encoded: String): String {
        return cipher?.decrypt(encoded)
            ?: DefaultGeminiSecretCipher.decryptWithContext(appContext, encoded)
    }

    private fun readDecryptedKey(): String {
        val rawEncrypted = prefs.getString(KEY_GEMINI_API_KEY_ENC, "").orEmpty()
        if (rawEncrypted.isBlank()) return ""
        return decryptValue(rawEncrypted).trim()
    }

    fun getApiKey(): String = readDecryptedKey()

    fun saveApiKey(rawKey: String): Boolean {
        val cleaned = rawKey.trim()
        if (cleaned.length < 16) return false
        val encrypted = runCatching { encryptValue(cleaned) }.getOrNull() ?: return false
        if (encrypted.isBlank()) return false
        val committed = prefs.edit()
            .putString(KEY_GEMINI_API_KEY_ENC, encrypted)
            .commit()
        if (!committed) return false
        _hasActiveGeminiKey.value = true
        _maskedKeyPreview.value = buildMask(cleaned)
        return true
    }

    fun deleteApiKey() {
        prefs.edit().remove(KEY_GEMINI_API_KEY_ENC).commit()
        _hasActiveGeminiKey.value = false
        _maskedKeyPreview.value = ""
    }

    fun refreshFromStorage() {
        val key = readDecryptedKey()
        _hasActiveGeminiKey.value = key.isNotBlank()
        _maskedKeyPreview.value = buildMask(key)
    }

    companion object {
        private const val PREFS_FILE_NAME = "tradecanvas_ai_secure_prefs"
        private const val KEY_GEMINI_API_KEY_ENC = "gemini_api_key_enc_v1"

        fun buildMask(rawKey: String): String {
            val t = rawKey.trim()
            if (t.isEmpty()) return ""
            return if (t.length <= 8) {
                LocalCredentialCrypto.maskSecret(t)
            } else {
                "${t.take(4)}••••••••${t.takeLast(4)}"
            }
        }
    }
}
