package com.example.brain

import android.content.Context
import android.os.PowerManager
import android.util.Log

class PowerManagerModule(private val context: Context) {
    private var wakeLock: PowerManager.WakeLock? = null

    fun acquireWakeLock() {
        if (wakeLock != null) return
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AGAA::ResearchWakeLock").apply {
                acquire(10 * 60 * 1000L) // 10 minutes maximum duration
            }
            Log.i("PowerManagerModule", "Partial WakeLock safety locks active.")
        } catch (e: Exception) {
            Log.e("PowerManagerModule", "Wakelock buffer exception: ${e.message}")
        }
    }

    fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                }
            }
            wakeLock = null
            Log.i("PowerManagerModule", "Partial power WakeLock released.")
        } catch (e: Exception) {
            Log.e("PowerManagerModule", "Wakelock release exception: ${e.message}")
        }
    }
}
