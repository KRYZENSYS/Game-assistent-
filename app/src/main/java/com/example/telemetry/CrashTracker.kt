package com.example.telemetry

import android.content.Context
import android.util.Log

class CrashTracker(
    private val context: Context,
    private val fallbackHandler: Thread.UncaughtExceptionHandler? = Thread.getDefaultUncaughtExceptionHandler()
) : Thread.UncaughtExceptionHandler {

    init {
        Thread.setDefaultUncaughtExceptionHandler(this)
    }

    override fun uncaughtException(thread: Thread, exception: Throwable) {
        val message = exception.localizedMessage ?: "Null Exception Message"
        val stackTrace = exception.stackTrace.joinToString("\n") { it.toString() }

        Log.e("CrashTracker", "FATAL CRASH TRAPPED!")
        Log.e("CrashTracker", "Thread: ${thread.name} | Error: $message")
        Log.e("CrashTracker", stackTrace)

        // Ensure we execute fallback default handlers
        fallbackHandler?.uncaughtException(thread, exception)
    }
}
