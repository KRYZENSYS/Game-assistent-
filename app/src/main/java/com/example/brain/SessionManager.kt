package com.example.brain

import android.content.Context
import android.util.Log
import com.example.db.AppDatabase
import com.example.db.SessionLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionManager(private val context: Context) {
    companion object {
        private const val TAG = "SessionManager"
    }

    private val db = AppDatabase.getDatabase(context)
    
    private val _isSessionActive = MutableStateFlow(false)
    val isSessionActive: StateFlow<Boolean> = _isSessionActive.asStateFlow()

    private var startTimeMillis = 0L
    private val _sessionDurationSeconds = MutableStateFlow(0L)
    val sessionDurationSeconds: StateFlow<Long> = _sessionDurationSeconds.asStateFlow()

    fun startSession() {
        startTimeMillis = System.currentTimeMillis()
        _sessionDurationSeconds.value = 0L
        _isSessionActive.value = true
        Log.i(TAG, "New live game analysis trial began.")
    }

    fun updateDuration() {
        if (_isSessionActive.value) {
            _sessionDurationSeconds.value = (System.currentTimeMillis() - startTimeMillis) / 1000
        }
    }

    suspend fun stopAndPersistSession(
        targetPackage: String,
        totalFrames: Int,
        avgInferenceTime: Float,
        detectedCount: Int,
        actionsDispatched: Int,
        avgFps: Float,
        maxThermal: String = "NORMAL"
    ): Long {
        if (!_isSessionActive.value) return -1
        
        _isSessionActive.value = false
        val duration = (System.currentTimeMillis() - startTimeMillis) / 1000
        
        val log = SessionLog(
            targetPackage = targetPackage,
            durationSeconds = duration,
            totalFramesProcessed = totalFrames,
            averageInferenceTimeMs = avgInferenceTime,
            objectsDetectedCount = detectedCount,
            actionsDispatchedCount = actionsDispatched,
            averageFps = avgFps,
            thermalStateMax = maxThermal,
            resultSummary = "Tactical run complete. Processed $totalFrames frames with avg precision."
        )

        val logId = db.sessionDao().insertSession(log)
        Log.i(TAG, "Saved evaluation results in database with identifier: $logId")
        return logId
    }
}
