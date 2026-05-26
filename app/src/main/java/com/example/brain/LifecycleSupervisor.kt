package com.example.brain

import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.util.Log

class LifecycleSupervisor(private val recoveryEngine: RecoveryEngine) : ComponentCallbacks2 {
    companion object {
        private const val TAG = "LifecycleSupervisor"
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        Log.v(TAG, "Device configuration updated (orientations/docking).")
    }

    override fun onLowMemory() {
        Log.e(TAG, "Low memory alert from operating system. Discharging buffers...")
        recoveryEngine.performResourceFlush()
    }

    override fun onTrimMemory(level: Int) {
        Log.i(TAG, "System trim requirements received. Level code: $level")
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            recoveryEngine.performResourceFlush()
        }
    }
}
