package com.example.opt

import android.util.Log
import com.example.db.PreferencesManager

class AdaptiveInferenceController(
    private val prefs: PreferencesManager,
    private val profiler: PerformanceProfiler
) {
    companion object {
        private const val TAG = "AdaptiveInferenceController"
    }

    /**
     * Inspects performance metrics, applying neural delegation optimizations if lag spikes are discovered.
     */
    fun evaluateAndTuneHardwarePerformance() {
        val avgLatency = profiler.getAverageLatency()
        
        if (avgLatency > 35.0f) {
            Log.w(TAG, "Latency spike detected (${"%.1f".format(avgLatency)}ms). Shifting to full INT8 quantized acceleration.")
            if (!prefs.isQuantizationInt8) {
                prefs.isQuantizationInt8 = true
            }
            if (prefs.inferenceDelegate == 0) { // CPU
                prefs.inferenceDelegate = 1 // Force GPU delegate
                Log.i(TAG, "Successfully transferred inference pipelines from CPU to GPU.")
            }
        } else if (avgLatency < 15.0f) {
            Log.d(TAG, "Core pipelines are operating well within budget bounds (${"%.1f".format(avgLatency)}ms).")
        }
    }
}
