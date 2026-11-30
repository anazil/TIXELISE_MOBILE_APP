package com.app.tixelise.core.network

import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

@Serializable
private data class ApiErrorEnvelope(val error: ApiErrorBody = ApiErrorBody())

@Serializable
private data class ApiErrorBody(val code: String = "", val message: String = "")

data class ApiError(
    val code: String,
    val message: String,
    val httpStatus: Int? = null
) {
    /** Operator-facing text for the codes listed in API_FLOW.md. */
    fun userMessage(): String = when (code) {
        "NETWORK_ERROR" -> "Cannot reach the server. Check the Wi-Fi connection."
        "PARSE_ERROR" -> "Unexpected response from the server."
        "VALIDATION_ERROR" -> message.ifBlank { "Invalid credentials." }
        "TENANT_SUSPENDED" -> "This organisation is suspended."
        "TENANT_INACTIVE" -> "This organisation is deactivated."
        "MEMBERSHIP_INACTIVE" -> "Your staff profile is deactivated."
        "LICENSE_EXPIRED" -> "Licence expired for this organisation."
        "permission_denied", "FORBIDDEN" -> message.ifBlank { "You do not have permission for this action." }
        "ASSIGNMENT_REQUIRED" -> "You are not assigned to sell tickets for this event."
        "CATEGORY_NOT_ALLOWED" -> "This till may not sell that ticket type."
        "EVENT_NOT_SELLABLE" -> "This event is no longer on sale."
        "SALES_WINDOW_CLOSED" -> "The selling period for this event is over."
        "PRICE_UNAVAILABLE" -> "No price is configured for this ticket type."
        "SALE_CONFLICT" -> "A temporary conflict occurred. Please try again."
        "EMPTY_SALE" -> "Select at least one ticket."
        "INVALID_QUANTITY" -> "Quantity must be between 1 and 100."
        "IDEMPOTENCY_KEY_REQUIRED" -> "The sale could not be recorded. Please retry."
        "IDEMPOTENCY_CONFLICT" -> "This basket was already submitted. Please start again."
        "NOT_FOUND" -> "The event or ticket type no longer exists."
        else -> message.ifBlank { "Something went wrong. Please try again." }
    }
}

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

private val errorJson = Json { ignoreUnknownKeys = true }

fun Throwable.toApiError(): ApiError = when (this) {
    is HttpException -> {
        val status = code()
        val body = runCatching { response()?.errorBody()?.string() }.getOrNull()
        val envelope = body?.let {
            runCatching { errorJson.decodeFromString<ApiErrorEnvelope>(it) }.getOrNull()
        }
        val parsed = envelope?.error
        if (parsed != null && parsed.code.isNotBlank()) {
            ApiError(parsed.code, parsed.message, status)
        } else {
            ApiError("HTTP_$status", message().orEmpty(), status)
        }
    }
    is IOException -> ApiError("NETWORK_ERROR", message.orEmpty())
    is SerializationException -> ApiError("PARSE_ERROR", message.orEmpty())
    else -> ApiError("UNKNOWN", message.orEmpty())
}

suspend fun <T> apiCall(block: suspend () -> T): ApiResult<T> =
    try {
        ApiResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ApiResult.Failure(e.toApiError())
    }
