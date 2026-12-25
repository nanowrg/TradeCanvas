package com.example.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.example.util.CompatBase64
import org.json.JSONObject
import java.net.InetAddress
import java.net.URI
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object LocalCredentialCrypto {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "degenview_api_cred_aes_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateAndroidKey(): SecretKey? {
        return runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE)
            ks.load(null)
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        }.getOrNull()
    }

    fun encryptMap(values: Map<String, String>): String {
        val cleaned = values.filterValues { it.isNotBlank() }
        if (cleaned.isEmpty()) return ""
        val json = JSONObject().apply {
            cleaned.forEach { (k, v) -> put(k, v) }
        }.toString()
        return encryptString(json)
    }

    fun decryptMap(payload: String): Map<String, String> {
        if (payload.isBlank()) return emptyMap()
        val jsonStr = decryptString(payload)
        if (jsonStr.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(jsonStr)
            val out = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out[k] = obj.optString(k, "")
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun encryptString(plaintext: String): String {
        if (plaintext.isBlank()) return ""
        val key = getOrCreateAndroidKey()
            ?: error("Hardware-backed Android Keystore is unavailable on this device.")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        return "v1:${CompatBase64.encodeToString(iv)}:${CompatBase64.encodeToString(cipherBytes)}"
    }

    fun decryptString(encoded: String): String {
        if (encoded.isBlank()) return ""
        if (!encoded.startsWith("v1:")) return ""
        val parts = encoded.split(":", limit = 3)
        if (parts.size != 3) return ""
        return runCatching {
            val key = getOrCreateAndroidKey() ?: return@runCatching ""
            val iv = CompatBase64.decode(parts[1])
            val cipherBytes = CompatBase64.decode(parts[2])
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        }.getOrDefault("")
    }

    fun maskSecret(secret: String?): String {
        if (secret.isNullOrBlank()) return ""
        return if (secret.length <= 4) "••••" else "••••${secret.takeLast(4)}"
    }

    fun randomNonceHex(byteLen: Int = 16): String {
        val bytes = ByteArray(byteLen)
        SecureRandom().nextBytes(bytes)
        val sb = StringBuilder(byteLen * 2)
        for (b in bytes) {
            sb.append("%02x".format(b))
        }
        return sb.toString()
    }
}

object UrlSecurityValidator {

    data class ValidationResult(val isValid: Boolean, val errorMessage: String = "")

    fun validateHttpsEndpoint(rawUrl: String, allowWss: Boolean = false): ValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            return ValidationResult(false, "URL cannot be empty")
        }
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return ValidationResult(false, "Malformed URL")
        val scheme = uri.scheme?.lowercase().orEmpty()
        val allowedSchemes = if (allowWss) setOf("https", "wss") else setOf("https")
        if (scheme !in allowedSchemes) {
            return ValidationResult(false, "Only secure HTTPS endpoints are allowed")
        }
        val host = uri.host?.lowercase()?.trim().orEmpty()
        if (host.isBlank()) {
            return ValidationResult(false, "Missing host name")
        }
        if (isPrivateOrLoopbackHost(host)) {
            return ValidationResult(false, "Private or local network hosts are blocked")
        }
        return ValidationResult(true)
    }

    fun validateWssEndpoint(rawUrl: String): ValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            return ValidationResult(false, "WebSocket URL cannot be empty")
        }
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return ValidationResult(false, "Malformed WebSocket URL")
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "wss") {
            return ValidationResult(false, "Only secure wss:// WebSocket endpoints are allowed")
        }
        val host = uri.host?.lowercase()?.trim().orEmpty()
        if (host.isBlank()) {
            return ValidationResult(false, "Missing WebSocket host name")
        }
        if (isPrivateOrLoopbackHost(host)) {
            return ValidationResult(false, "Private or local network hosts are blocked")
        }
        return ValidationResult(true)
    }

    fun isPrivateOrLoopbackHost(rawHost: String): Boolean {
        val host = rawHost.lowercase().trim().trim('[', ']')
        if (host == "localhost" || host == "localhost.localdomain" || host.endsWith(".localhost") || host.endsWith(".local") || host.endsWith(".internal")) return true
        if (host == "::1" || host == "0:0:0:0:0:0:0:1" || host.startsWith("fc") || host.startsWith("fd") || host.startsWith("fe80:") || host.startsWith("::ffff:")) {
            return true
        }
        // Fast IPv4 check without requiring DNS in unit tests
        val ipv4Parts = host.split(".")
        if (ipv4Parts.size == 4 && ipv4Parts.all { p -> p.toIntOrNull()?.let { it in 0..255 } == true }) {
            val a = ipv4Parts[0].toInt()
            val b = ipv4Parts[1].toInt()
            if (a == 0 || a == 10 || a == 127) return true
            if (a == 169 && b == 254) return true
            if (a == 172 && b in 16..31) return true
            if (a == 192 && b == 168) return true
            if (a == 100 && b in 64..127) return true // CGNAT
        }
        // Best-effort InetAddress check if numeric literal
        if (host.all { it.isDigit() || it == '.' || it == ':' || it in 'a'..'f' }) {
            val addr = runCatching { InetAddress.getByName(host) }.getOrNull()
            if (addr != null && (addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress || addr.isAnyLocalAddress || addr.isMulticastAddress)) {
                return true
            }
        }
        return false
    }
}
