package com.example.opt

import android.util.Log

class PerformanceProfiler {
    companion object {
        private const val TAG = "PerformanceProfiler"
    }

    private var totalInferenceCount = 0
    private var accumulativeLatencyMs = 0L

    fun recordInferenceLatency(latencyMs: Long) {
        totalInferenceCount++
        accumulativeLatencyMs += latencyMs
        Log.v(TAG, "Profiling - Latency: ${latencyMs}ms | Cumulative Frames: $totalInferenceCount")
    }

    fun getAverageLatency(): Float {
        if (totalInferenceCount == 0) return 0f
        return accumulativeLatencyMs.toFloat() / totalInferenceCount
    }

    fun printDiagnosticsSummary() {
        val avg = getAverageLatency()
        Log.i(TAG, """
            ==== Edge AI Profiling Report ====
            Total Processed Frames : $totalInferenceCount
            Average Inference Latency : ${"%.2f".format(avg)} ms
            Pipeline Efficiency Status: ${if (avg < 30) "OPTIMAL (<30ms)" else "THROTTLED"}
            =================================
        """.trimIndent())
    }
}
