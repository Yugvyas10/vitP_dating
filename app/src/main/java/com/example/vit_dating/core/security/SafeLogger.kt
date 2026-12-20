package com.example.vit_dating.core.security

import android.util.Log
import com.example.vit_dating.BuildConfig

/**
 * Debug-only logger to avoid leaking operational details or PII in release builds.
 */
object SafeLogger {
    private const val DEFAULT_TAG = "VitDating"

    fun d(tag: String = DEFAULT_TAG, message: String) {
        if (BuildConfig.DEBUG) {
            runCatching { Log.d(tag, message) }
        }
    }

    fun w(tag: String = DEFAULT_TAG, message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            runCatching { Log.w(tag, message, throwable) }
        }
    }

    fun e(tag: String = DEFAULT_TAG, message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            runCatching { Log.e(tag, message, throwable) }
        }
    }
}
