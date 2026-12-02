package com.example.data.network

import com.example.util.CompatBase64
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object CryptoSigner {

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(StandardCharsets.UTF_8))
        return toHex(digest)
    }

    fun sha512Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-512")
            .digest(input.toByteArray(StandardCharsets.UTF_8))
        return toHex(digest)
    }

    fun hmacSha256Hex(secret: String, payload: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        return toHex(mac.doFinal(payload.toByteArray(StandardCharsets.UTF_8)))
    }

    fun hmacSha256Base64(secret: String, payload: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        return CompatBase64.encodeToString(mac.doFinal(payload.toByteArray(StandardCharsets.UTF_8)))
    }

    fun hmacSha512Hex(secret: String, payload: String): String {
        val mac = Mac.getInstance("HmacSHA512")
        mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA512"))
        return toHex(mac.doFinal(payload.toByteArray(StandardCharsets.UTF_8)))
    }

    fun hmacSha512Base64(secretBytes: ByteArray, payloadBytes: ByteArray): String {
        val mac = Mac.getInstance("HmacSHA512")
        mac.init(SecretKeySpec(secretBytes, "HmacSHA512"))
        return CompatBase64.encodeToString(mac.doFinal(payloadBytes))
    }

    /**
     * Bitunix Futures v1 double SHA-256 signature:
     * digest = sha256Hex(nonce + timestamp + apiKey + sortedQueryParamsConcat + body)
     * sign   = sha256Hex(digest + secretKey)
     */
    fun bitunixDoubleSha256Sign(
        nonce: String,
        timestampMs: String,
        apiKey: String,
        secretKey: String,
        queryParams: Map<String, String> = emptyMap(),
        body: String = ""
    ): String {
        val sortedParams = queryParams.entries
            .sortedBy { it.key }
            .joinToString("") { "${it.key}${it.value}" }
        val firstDigest = sha256Hex("$nonce$timestampMs$apiKey$sortedParams$body")
        return sha256Hex("$firstDigest$secretKey")
    }

    private fun toHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append("%02x".format(b))
        }
        return sb.toString()
    }
}
