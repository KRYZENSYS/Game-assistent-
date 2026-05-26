package com.example.opt

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.util.Log

class ThermalManager(private val context: Context) {
    companion object {
        private const val TAG = "ThermalManager"
    }

    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager

    /**
     * Inspects OS thermal status logs and returns simplified classification labels.
     */
    fun checkThermalStates(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val status = powerManager.currentThermalStatus
            return when (status) {
                PowerManager.THERMAL_STATUS_NONE -> "NONE"
                PowerManager.THERMAL_STATUS_LIGHT -> "LIGHT"
                PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE"
                PowerManager.THERMAL_STATUS_SEVERE -> "SEVERE"
                PowerManager.THERMAL_STATUS_CRITICAL -> {
                    Log.w(TAG, "Thermal Status Critical! Activating low-frequency throttles.")
                    "CRITICAL"
                }
                else -> "THROTTLED"
            }
        }
        return "NORMAL"
    }

    /**
     * Determines the optimal target frame frequency for the capture loops to survive extreme heat.
     */
    fun resolveTargetFpsLimit(currentConfigLimit: Int): Int {
        val state = checkThermalStates()
        return when (state) {
            "CRITICAL" -> 15 // Severe throttle to protect chips
            "SEVERE" -> currentConfigLimit / 2
            "MODERATE" -> (currentConfigLimit * 0.75).toInt()
            else -> currentConfigLimit
        }
    }
}
