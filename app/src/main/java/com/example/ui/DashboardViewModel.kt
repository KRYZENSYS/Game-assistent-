package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.db.AppDatabase
import com.example.db.GameRepository
import com.example.db.PreferencesManager
import com.example.db.SessionLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Modern MVVM state coordinator.
 * Maintains pristine lifecycle-aware UI state bindings, eliminating hard dependencies from Composables.
 */
class DashboardViewModel(
    application: Application
) : AndroidViewModel(application) {
    
    // Core Repository references
    private val database = AppDatabase.getDatabase(application)
    private val prefs = PreferencesManager(application)
    val repository = GameRepository(database.sessionDao(), prefs)

    // Stream of database session archives (reactive SQLite updates)
    val savedSessions = repository.allSessions

    // Config observable states
    private val _targetPackage = MutableStateFlow(repository.getTargetPackage())
    val targetPackage: StateFlow<String> = _targetPackage.asStateFlow()

    private val _confidenceThreshold = MutableStateFlow(repository.getConfidenceThreshold())
    val confidenceThreshold: StateFlow<Float> = _confidenceThreshold.asStateFlow()

    private val _frameRateLimit = MutableStateFlow(repository.getFrameRateLimit())
    val frameRateLimit: StateFlow<Int> = _frameRateLimit.asStateFlow()

    private val _inferenceDelegate = MutableStateFlow(repository.getInferenceDelegate())
    val inferenceDelegate: StateFlow<Int> = _inferenceDelegate.asStateFlow()

    private val _isQuantizationInt8 = MutableStateFlow(repository.isQuantizationInt8())
    val isQuantizationInt8: StateFlow<Boolean> = _isQuantizationInt8.asStateFlow()

    /**
     * Commits target package configuration.
     */
    fun saveTargetPackage(pkg: String) {
        repository.setTargetPackage(pkg)
        _targetPackage.value = pkg
    }

    /**
     * Commits prediction confidence configuration.
     */
    fun saveConfidenceThreshold(threshold: Float) {
        repository.setConfidenceThreshold(threshold)
        _confidenceThreshold.value = threshold
    }

    /**
     * Commits processing frame rate limits.
     */
    fun saveFrameRateLimit(limit: Int) {
        repository.setFrameRateLimit(limit)
        _frameRateLimit.value = limit
    }

    /**
     * Commits hardware acceleration delegate configuration.
     */
    fun saveInferenceDelegate(delegate: Int) {
        repository.setInferenceDelegate(delegate)
        _inferenceDelegate.value = delegate
    }

    /**
     * Commits quantization fast INT8 optimization.
     */
    fun saveQuantizationInt8(enabled: Boolean) {
        repository.setQuantizationInt8(enabled)
        _isQuantizationInt8.value = enabled
    }

    /**
     * Truncates historical logs.
     */
    fun clearDatabaseSessions() {
        viewModelScope.launch {
            repository.clearSessions()
        }
    }
}
