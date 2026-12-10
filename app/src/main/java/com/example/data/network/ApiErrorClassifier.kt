package com.example.data.network

import org.json.JSONException
import org.json.JSONObject
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

enum class ApiErrorCategory {
    INVALID_AUTH,
    GEO_OR_FORBIDDEN,
    RATE_LIMIT,
    NOT_FOUND,
    TIMEOUT,
    DNS_OR_OFFLINE,
    SSL_ERROR,
    INCOMPATIBLE_FORMAT,
    SERVER_ERROR,
    SECURITY_BLOCKED,
    UNKNOWN
}

data class ClassifiedApiError(
    val category: ApiErrorCategory,
    val httpCode: Int?,
    val title: String,
    val message: String,
    val hint: String
)

class ApiRequestException(
    val classified: ClassifiedApiError,
    cause: Throwable? = null
) : IllegalStateException(classified.message, cause)

/**
 * Classifies HTTP status codes, network/TLS exceptions, and JSON schema errors into
 * clear, actionable user-facing diagnostics.
 */
object ApiErrorClassifier {

    fun fromHttp(
        providerName: String,
        httpCode: Int,
        rawBody: String = "",
        retryAfterSec: Int? = null
    ): ClassifiedApiError {
        val apiMsg = extractProviderMessage(rawBody)
        val detailSuffix = if (apiMsg.isNotBlank()) " ($apiMsg)" else ""
        return when (httpCode) {
            401 -> ClassifiedApiError(
                category = ApiErrorCategory.INVALID_AUTH,
                httpCode = 401,
                title = "Error 401: API Key inválida",
                message = "Error 401 ($providerName): API Key, Token o firma inválidos$detailSuffix",
                hint = "Verifica la API Key, Secret, formato Bearer/Header y permisos de lectura."
            )
            403 -> ClassifiedApiError(
                category = ApiErrorCategory.GEO_OR_FORBIDDEN,
                httpCode = 403,
                title = "Error 403 / Geo-bloqueo",
                message = "Error 403 / Geo-bloqueo ($providerName): Acceso denegado o región restringida$detailSuffix",
                hint = "El servidor rechazó la solicitud (WAF, permisos o restricción geográfica). Revisa cabeceras o usa VPN/mirror."
            )
            451 -> ClassifiedApiError(
                category = ApiErrorCategory.GEO_OR_FORBIDDEN,
                httpCode = 451,
                title = "Error 451 / Geo-bloqueo regional",
                message = "Error 451 / Geo-bloqueo ($providerName): Servicio restringido en tu ubicación$detailSuffix",
                hint = "Prueba con otro exchange público (Bybit, Bitget, Kraken) o un mirror compatible."
            )
            404 -> ClassifiedApiError(
                category = ApiErrorCategory.NOT_FOUND,
                httpCode = 404,
                title = "Error 404: Endpoint o símbolo no encontrado",
                message = "Error 404 ($providerName): Ruta o símbolo inexistente$detailSuffix",
                hint = "Revisa la Base URL, la ruta de velas ({symbol}, {interval}) y el formato del símbolo."
            )
            429 -> {
                val waitHint = retryAfterSec?.let { " Espera ~${it}s." } ?: " Espera unos segundos."
                ClassifiedApiError(
                    category = ApiErrorCategory.RATE_LIMIT,
                    httpCode = 429,
                    title = "Error 429: Rate Limit excedido",
                    message = "Error 429 ($providerName): Límite de peticiones superado.$waitHint$detailSuffix",
                    hint = "Reduce la frecuencia de sondeo (Polling REST) o espera a que se reinicie la cuota del proveedor."
                )
            }
            in 500..599 -> ClassifiedApiError(
                category = ApiErrorCategory.SERVER_ERROR,
                httpCode = httpCode,
                title = "Error HTTP $httpCode: Servidor no disponible",
                message = "Error HTTP $httpCode ($providerName): El servidor del proveedor falló$detailSuffix",
                hint = "Fallo temporal en el servidor remoto. Reintenta en unos momentos."
            )
            else -> ClassifiedApiError(
                category = ApiErrorCategory.UNKNOWN,
                httpCode = httpCode,
                title = "Error HTTP $httpCode",
                message = "Error HTTP $httpCode ($providerName)$detailSuffix",
                hint = "Comprueba los parámetros de la solicitud y la documentación del proveedor."
            )
        }
    }

    fun fromThrowable(providerName: String, t: Throwable): ClassifiedApiError {
        if (t is ApiRequestException) return t.classified
        val msg = t.message.orEmpty()
        return when {
            t is SocketTimeoutException || t is InterruptedIOException || msg.contains("timeout", ignoreCase = true) ->
                ClassifiedApiError(
                    category = ApiErrorCategory.TIMEOUT,
                    httpCode = null,
                    title = "Timeout de red",
                    message = "Timeout de red ($providerName): El servidor tardó demasiado en responder",
                    hint = "Verifica tu conexión a internet o si el endpoint es accesible desde tu red."
                )
            t is UnknownHostException || t is ConnectException ->
                ClassifiedApiError(
                    category = ApiErrorCategory.DNS_OR_OFFLINE,
                    httpCode = null,
                    title = "Error DNS / Sin conexión",
                    message = "Error de conexión ($providerName): No se pudo alcanzar el servidor (${t.message ?: "sin red"})",
                    hint = "Comprueba la URL base (https://) y tu conexión Wi-Fi o datos móviles."
                )
            t is SSLException ->
                ClassifiedApiError(
                    category = ApiErrorCategory.SSL_ERROR,
                    httpCode = null,
                    title = "Error SSL / Certificado",
                    message = "Error SSL ($providerName): No se pudo establecer conexión TLS segura",
                    hint = "El certificado HTTPS del servidor fue rechazado o es incompatible."
                )
            t is JSONException ||
                msg.contains("JSON", ignoreCase = true) ||
                msg.contains("0 velas", ignoreCase = true) ||
                msg.contains("incompatible", ignoreCase = true) ||
                msg.contains("Missing", ignoreCase = true) ||
                msg.contains("Empty", ignoreCase = true) ->
                ClassifiedApiError(
                    category = ApiErrorCategory.INCOMPATIBLE_FORMAT,
                    httpCode = null,
                    title = "Formato de respuesta incompatible",
                    message = "Formato de respuesta incompatible ($providerName): ${msg.ifBlank { "JSON no válido o ruta de datos incorrecta" }}",
                    hint = "Verifica 'Ruta array JSON' y el mapeo de campos T / O / H / L / C / V."
                )
            msg.contains("Blocked endpoint", ignoreCase = true) || msg.contains("Blocked request", ignoreCase = true) ->
                ClassifiedApiError(
                    category = ApiErrorCategory.SECURITY_BLOCKED,
                    httpCode = null,
                    title = "Endpoint bloqueado por seguridad",
                    message = msg,
                    hint = "Solo se permiten endpoints públicos HTTPS válidos (sin IPs privadas ni HTTP plano)."
                )
            msg.contains("HTTP 401") -> fromHttp(providerName, 401, msg)
            msg.contains("HTTP 403") -> fromHttp(providerName, 403, msg)
            msg.contains("HTTP 451") -> fromHttp(providerName, 451, msg)
            msg.contains("HTTP 404") -> fromHttp(providerName, 404, msg)
            msg.contains("HTTP 429") -> fromHttp(providerName, 429, msg)
            else -> ClassifiedApiError(
                category = ApiErrorCategory.UNKNOWN,
                httpCode = null,
                title = "Error de conexión",
                message = if (msg.isNotBlank()) "$providerName: $msg" else "Error de conexión con $providerName",
                hint = "Revisa la URL, las credenciales y el símbolo de prueba."
            )
        }
    }

    fun extractProviderMessage(rawBody: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) return ""
        return runCatching {
            val root = JSONObject(trimmed)
            listOf("message", "msg", "retMsg", "errorMessage", "error_description", "Note", "Information", "Error Message")
                .firstNotNullOfOrNull { key ->
                    root.optString(key).trim().takeIf { it.isNotBlank() && it != "null" }
                }
                ?: root.optJSONObject("error")?.optString("message")?.trim()?.takeIf { it.isNotBlank() }
                ?: root.optJSONObject("chart")?.optJSONObject("error")?.optString("description")?.trim()?.takeIf { it.isNotBlank() }
                ?: root.optString("error").trim().takeIf { it.isNotBlank() && !it.startsWith("{") }
                ?: ""
        }.getOrDefault("")
    }

    fun formatCompactError(classified: ClassifiedApiError): String =
        if (classified.hint.isNotBlank()) "${classified.message}. ${classified.hint}" else classified.message
}
