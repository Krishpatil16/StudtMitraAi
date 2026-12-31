package com.example.core

import android.util.Log
import kotlinx.coroutines.CancellationException

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE,
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val retryable: Boolean = true) : UiState<Nothing>
}

class CloudApiException(
    val statusCode: Int,
    override val message: String,
    val path: String? = null,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

/**
 * Formats and rethrows repository errors cleanly while preserving coroutine cancellation.
 */
fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): Nothing {
    if (exception is CancellationException) throw exception
    val detail = exception.localizedMessage?.takeIf { it.isNotBlank() } ?: "Cloudflare D1 sync error"
    Log.e("CampusCloudDb", "Database $operationType failed on $path: $detail", exception)
    throw if (exception is CloudApiException) {
        exception
    } else {
        IllegalStateException("Cloud sync failed ($operationType): $detail", exception)
    }
}
