package com.example.core

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashReportRecord(
    val timestampMs: Long = 0L,
    val threadName: String = "",
    val exceptionType: String = "",
    val message: String = "",
    val stackTrace: String = "",
    val isFatal: Boolean = true
) {
    val hasCrash: Boolean get() = timestampMs > 0L && (exceptionType.isNotBlank() || message.isNotBlank())

    fun formattedText(): String {
        val time = if (timestampMs > 0L) {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timestampMs))
        } else "unknown"
        val kind = if (isFatal) "FATAL" else "NON-FATAL"
        return buildString {
            appendLine("[$kind] $time (thread: $threadName)")
            appendLine("$exceptionType: $message")
            if (stackTrace.isNotBlank()) {
                appendLine()
                append(stackTrace)
            }
        }.trim()
    }
}

object CrashReportStore {
    private const val TAG = "CrashReportStore"
    private const val PREFS_NAME = "studio_crash_log"
    private const val KEY_TS = "last_ts"
    private const val KEY_THREAD = "last_thread"
    private const val KEY_TYPE = "last_type"
    private const val KEY_MSG = "last_msg"
    private const val KEY_STACK = "last_stack"
    private const val KEY_FATAL = "last_fatal"

    @Volatile
    private var handlerInstalled = false

    private val _lastCrash = MutableStateFlow(CrashReportRecord())
    val lastCrash: StateFlow<CrashReportRecord> = _lastCrash.asStateFlow()

    fun installHandler(context: Context) {
        val appContext = context.applicationContext
        loadFromPrefs(appContext)
        if (handlerInstalled) return
        synchronized(this) {
            if (handlerInstalled) return
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    saveCrash(appContext, thread.name, throwable, isFatal = true)
                    Log.e(TAG, "Captured uncaught crash on thread=${thread.name}", throwable)
                } catch (_: Throwable) {
                    // Never throw inside crash handler
                }
                previous?.uncaughtException(thread, throwable)
            }
            handlerInstalled = true
        }
    }

    fun recordNonFatal(context: Context, tag: String, throwable: Throwable) {
        runCatching {
            val appContext = context.applicationContext
            saveCrash(appContext, tag, throwable, isFatal = false)
            Log.w(TAG, "Recorded non-fatal [$tag]: ${throwable.message}")
        }
    }

    fun loadFromPrefs(context: Context): CrashReportRecord {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val record = CrashReportRecord(
                timestampMs = prefs.getLong(KEY_TS, 0L),
                threadName = prefs.getString(KEY_THREAD, "").orEmpty(),
                exceptionType = prefs.getString(KEY_TYPE, "").orEmpty(),
                message = prefs.getString(KEY_MSG, "").orEmpty(),
                stackTrace = prefs.getString(KEY_STACK, "").orEmpty(),
                isFatal = prefs.getBoolean(KEY_FATAL, true)
            )
            _lastCrash.value = record
            record
        }.getOrDefault(CrashReportRecord())
    }

    fun clear(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
        _lastCrash.value = CrashReportRecord()
    }

    private fun saveCrash(
        appContext: Context,
        threadName: String,
        throwable: Throwable,
        isFatal: Boolean
    ) {
        val now = System.currentTimeMillis()
        val type = throwable.javaClass.name
        val msg = throwable.message?.take(400).orEmpty()
        val stack = throwable.stackTraceToString().take(2400)
        // commit() synchronously so fatal crashes persist before process termination
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_TS, now)
            .putString(KEY_THREAD, threadName.take(80))
            .putString(KEY_TYPE, type)
            .putString(KEY_MSG, msg)
            .putString(KEY_STACK, stack)
            .putBoolean(KEY_FATAL, isFatal)
            .commit()
        _lastCrash.value = CrashReportRecord(
            timestampMs = now,
            threadName = threadName.take(80),
            exceptionType = type,
            message = msg,
            stackTrace = stack,
            isFatal = isFatal
        )
    }
}
