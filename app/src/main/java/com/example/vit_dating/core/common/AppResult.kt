package com.example.vit_dating.core.common

/**
 * Typed outcome wrapper for repository and use-case operations.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: UiError) : AppResult<Nothing>
}

sealed interface UiError {
    val message: String

    data class Validation(override val message: String) : UiError
    data class Unauthorized(override val message: String = "Please sign in with your @vit.edu email.") : UiError
    data class Forbidden(override val message: String = "You do not have permission to perform this action.") : UiError
    data class Network(override val message: String = "Check your internet connection and try again.") : UiError
    data class RateLimited(override val message: String = "You've reached your daily limit. Try again later.") : UiError
    data class BackendNotConfigured(
        override val message: String = "Backend credentials are not configured for this build."
    ) : UiError
    data class Server(override val message: String = "Something went wrong on our end. Please try again.") : UiError
    data class Unknown(override val message: String = "An unexpected error occurred.") : UiError
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Failure -> this
}

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(data)
    return this
}

inline fun <T> AppResult<T>.onFailure(action: (UiError) -> Unit): AppResult<T> {
    if (this is AppResult.Failure) action(error)
    return this
}

fun <T> AppResult<T>.getOrNull(): T? = (this as? AppResult.Success)?.data
