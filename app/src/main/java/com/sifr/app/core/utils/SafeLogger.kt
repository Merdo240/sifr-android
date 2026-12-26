package com.sifr.app.core.utils

import android.util.Log
import com.sifr.app.BuildConfig

/**
 * Privacy-first logger. Never pass personal names, notes, keys, or passphrases here.
 * Debug logging is strictly disabled in release builds.
 */
object SafeLogger {
    private const val TAG_PREFIX = "Sifr/"

    fun d(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            runCatching { Log.d(TAG_PREFIX + tag, message) }
        }
    }

    fun w(tag: String, message: String, errorType: String? = null) {
        if (BuildConfig.DEBUG) {
            val suffix = if (errorType != null) " [error=$errorType]" else ""
            runCatching { Log.w(TAG_PREFIX + tag, "$message$suffix") }
        }
    }

    fun e(tag: String, message: String, errorType: String? = null) {
        if (BuildConfig.DEBUG) {
            val suffix = if (errorType != null) " [error=$errorType]" else ""
            runCatching { Log.e(TAG_PREFIX + tag, "$message$suffix") }
        }
    }
}
