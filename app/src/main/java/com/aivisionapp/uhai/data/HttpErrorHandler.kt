package com.aivisionapp.uhai.data

import android.util.Log
import com.aivisionapp.uhai.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import retrofit2.HttpException
import java.io.IOException

// Represents nested error metadata commonly returned by API error payloads.
@Serializable
data class ErrorDetail(
    val code: String? = null,
    val status: String? = null,
    val message: String? = null,
    val reason: String? = null
)

// Supports both wrapped ("error": { ... }) and top-level error JSON structures.
@Serializable
data class ApiErrorEnvelope(
    val error: ErrorDetail? = null,
    val code: String? = null,
    val status: String? = null,
    val message: String? = null
)

// Lenient JSON parser tolerant of extra or non-strict fields in error responses.
private val errorJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

/**
 * Converts a [Throwable] from a network or API call into a user-friendly English message.
 */
fun resolveErrorMessage(
    throwable: Throwable,
    tag: String = "HttpErrorHandler"
): Int {
    if (throwable is HttpException) {
        val code = throwable.code()
        // Read errorBody() once so it can be logged and parsed safely.
        val rawBody = runCatching { throwable.response()?.errorBody()?.string() }.getOrNull()

        if (!rawBody.isNullOrBlank()) {
            Log.e(tag, "HTTP $code error body: $rawBody")
        }

        val extracted = extractErrorSignals(rawBody)
        val combinedText = listOfNotNull(
            extracted.code,
            extracted.status,
            extracted.reason,
            extracted.message,
            rawBody
        ).joinToString(" ")

        // Check API key issues before generic HTTP status mapping.
        if (isApiKeyError(combinedText)) {
            return R.string.error_camera_phpto_capture
        }

        return when (code) {
            400 -> extracted.message
                ?.takeIf { it.isNotBlank() }
                ?.let { R.string.error_gemini_http_req_format }
                ?: R.string.error_gemini_http_invalid_req
            401, 403 -> R.string.error_gemini_http_auth_fail
            429 -> R.string.error_gemini_http_api_lismit_exceed
            in 500..599 -> R.string.error_gemini_http_temp_server_error
            else -> R.string.error_gemini_http_while_process_req
        }
    }

    if (throwable is IOException) {
        Log.e(tag, "Network error", throwable)
        return R.string.error_gemini_http_network_connection
    }

    Log.e(tag, "Unexpected error", throwable)
    return R.string.error_gemini_http_unexpected_error
}

// Holds normalized fields extracted from a raw JSON error body.
private data class ErrorSignals(
    val code: String?,
    val status: String?,
    val reason: String?,
    val message: String?
)

// Parses structured fields and fallback detail metadata from the error body.
private fun extractErrorSignals(rawBody: String?): ErrorSignals {
    if (rawBody.isNullOrBlank()) {
        return ErrorSignals(null, null, null, null)
    }

    val envelope = runCatching {
        errorJson.decodeFromString<ApiErrorEnvelope>(rawBody)
    }.getOrNull()

    val rootObj = runCatching {
        errorJson.parseToJsonElement(rawBody) as? JsonObject
    }.getOrNull()

    val firstDetailReason = extractFirstDetailReason(rootObj)

    return ErrorSignals(
        code = envelope?.error?.code ?: envelope?.code,
        status = envelope?.error?.status ?: envelope?.status,
        reason = envelope?.error?.reason ?: firstDetailReason,
        message = envelope?.error?.message ?: envelope?.message
    )
}

// Extracts the first reason or domain value inside error.details if present.
private fun extractFirstDetailReason(rootObj: JsonObject?): String? {
    val errorObj = rootObj?.get("error") as? JsonObject ?: rootObj ?: return null
    val detailsArray = errorObj["details"] as? JsonArray ?: return null
    val firstObj = detailsArray.firstOrNull() as? JsonObject ?: return null
    return firstObj["reason"].asStringOrNull()
        ?: firstObj["domain"].asStringOrNull()
}

// Safely converts a JsonElement into a string when it is a JSON primitive.
private fun JsonElement?.asStringOrNull(): String? =
    (this as? JsonPrimitive)?.contentOrNull

// Detects common API key error keywords across extracted fields and raw text.
private fun isApiKeyError(text: String): Boolean {
    val normalized = text.lowercase()
    return "api key" in normalized ||
            "apikey" in normalized ||
            "api_key" in normalized ||
            "invalid_api_key" in normalized ||
            "api_key_invalid" in normalized
}