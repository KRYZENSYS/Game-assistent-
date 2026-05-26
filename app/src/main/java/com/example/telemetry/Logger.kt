package com.example.telemetry

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Logger {
    private const val TAG = "AGAA_Logger"
    private val maxLines = 150
    private val logBuffer = ArrayList<String>(maxLines)

    private val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    @Synchronized
    fun logEvent(tag: String, level: String, message: String) {
        val timestamp = format.format(Date())
        val output = "[$timestamp] [$level] [$tag] $message"
        
        // Print to standard logcat
        when (level) {
            "ERROR" -> Log.e(TAG, output)
            "WARN" -> Log.w(TAG, output)
            "INFO" -> Log.i(TAG, output)
            else -> Log.d(TAG, output)
        }

        if (logBuffer.size >= maxLines) {
            logBuffer.removeAt(0)
        }
        logBuffer.add(output)
    }

    @Synchronized
    fun getFormattedLogs(): List<String> = ArrayList(logBuffer)

    @Synchronized
    fun clearLogs() {
        logBuffer.clear()
    }
}
