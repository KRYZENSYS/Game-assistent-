package com.example.db

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Clean Architecture Game Repository.
 * Direct implementation of the Repository Pattern to centralize data streams and preference values.
 */
class GameRepository(
    private val sessionDao: SessionDao,
    private val prefs: PreferencesManager
) {
    // 1. Session logs access streams from Room DB
    val allSessions: Flow<List<SessionLog>> = sessionDao.getAllSessions()

    suspend fun recordSession(session: SessionLog) = withContext(Dispatchers.IO) {
        sessionDao.insertSession(session)
    }

    suspend fun clearSessions() = withContext(Dispatchers.IO) {
        sessionDao.clearAllSessions()
    }

    // 2. Preferences delegates mapping with encapsulation
    fun getTargetPackage(): String = prefs.targetPackage
    fun setTargetPackage(packageName: String) {
        prefs.targetPackage = packageName
    }

    fun getConfidenceThreshold(): Float = prefs.confidenceThreshold
    fun setConfidenceThreshold(threshold: Float) {
        prefs.confidenceThreshold = threshold
    }

    fun getInferenceDelegate(): Int = prefs.inferenceDelegate
    fun setInferenceDelegate(delegate: Int) {
        prefs.inferenceDelegate = delegate
    }

    fun isQuantizationInt8(): Boolean = prefs.isQuantizationInt8
    fun setQuantizationInt8(enabled: Boolean) {
        prefs.isQuantizationInt8 = enabled
    }

    fun getFrameRateLimit(): Int = prefs.frameRateLimit
    fun setFrameRateLimit(limit: Int) {
        prefs.frameRateLimit = limit
    }

    fun isHumanlikeStimulation(): Boolean = prefs.isHumanlikeStimulation
    fun setHumanlikeStimulation(enabled: Boolean) {
        prefs.isHumanlikeStimulation = enabled
    }
}
