package com.example.brain

import android.util.Log
import java.util.concurrent.atomic.AtomicLong

class WatchdogManager(private val recoveryEngine: RecoveryEngine) {
    companion object {
        private const val TAG = "WatchdogManager"
    }

    private val lastHeartbeatTime = AtomicLong(0L)
    private var isMonitoring = false

    fun feedWatchdog() {
        lastHeartbeatTime.set(System.currentTimeMillis())
    }

    fun startMonitoring() {
        isMonitoring = true
        feedWatchdog()
        Log.i(TAG, "Hardware watchdog thread armed and scanning.")
    }

    fun checkHealth() {
        if (!isMonitoring) return
        
        val elapsed = System.currentTimeMillis() - lastHeartbeatTime.get()
        if (elapsed > 5000) { // Thread hasn't fed the watchdog in over 5 seconds
            Log.e(TAG, "Stall warning. Heartbeat missing since ${elapsed}ms!")
            recoveryEngine.performHotRestart()
            feedWatchdog() // Reset timer to prevent double loops
        }
    }

    fun stopMonitoring() {
        isMonitoring = false
        Log.v(TAG, "Watchdog disarmed.")
    }
}
