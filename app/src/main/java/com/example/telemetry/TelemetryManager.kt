package com.example.telemetry

import android.os.Build

class TelemetryManager {
    companion object {
        private const val TAG = "TelemetryManager"
    }

    private val sessionEventHistory = mutableListOf<String>()

    fun recordEvent(eventName: String) {
        val timestamp = System.currentTimeMillis()
        val entry = "Event: $eventName | Epoch: $timestamp"
        sessionEventHistory.add(entry)
        Logger.logEvent(TAG, "INFO", "Telemetry footprint added: $eventName")
    }

    fun compileSessionPayload(
        duration: Long,
        totalFrames: Int,
        avgInferenceTime: Float,
        failedFramesCount: Int
    ): String {
        return """
            {
              "system": {
                "os_api_level": ${Build.VERSION.SDK_INT},
                "hardware_device": "${Build.MODEL}",
                "manufacturer": "${Build.MANUFACTURER}"
              },
              "performance_metrics": {
                "active_trial_duration_sec": $duration,
                "total_frames_decoded": $totalFrames,
                "average_inference_latency_ms": $avgInferenceTime,
                "failed_frames": $failedFramesCount
              },
              "activity_timeline_entries": [
                ${sessionEventHistory.joinToString(",") { "\"$it\"" }}
              ]
            }
        """.trimIndent()
    }

    fun clearHistory() {
        sessionEventHistory.clear()
    }
}
