package com.example.vision

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.db.PreferencesManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class VisionModule(
    private val context: Context,
    private val prefs: PreferencesManager
) {
    companion object {
        private const val TAG = "VisionModule"
    }

    private val engine = DetectionEngine(context, prefs)
    private val processor = FrameProcessor()
    private val mapper = CoordinateMapper()

    private val _detectionFlow = MutableSharedFlow<List<Detection>>(extraBufferCapacity = 16)
    val detectionFlow: SharedFlow<List<Detection>> = _detectionFlow.asSharedFlow()

    private var framesProcessed = 0
    private var totalInferenceTimeSum = 0L

    fun getFramesProcessed(): Int = framesProcessed
    fun getAverageInferenceTimeMs(): Float {
        if (framesProcessed == 0) return 0f
        return totalInferenceTimeSum.toFloat() / framesProcessed
    }

    /**
     * Ingests a new frame byte buffer and processes it.
     */
    suspend fun digestFrame(bitmap: Bitmap) {
        val startTime = System.currentTimeMillis()
        try {
            val results = engine.runInference(bitmap)
            framesProcessed++
            totalInferenceTimeSum += (System.currentTimeMillis() - startTime)
            
            // Deliver telemetry triggers downstream
            _detectionFlow.emit(results)
        } catch (e: Exception) {
            Log.e(TAG, "Frame analysis pipeline failure: ${e.message}")
        } finally {
            processor.recycleBitmap(bitmap)
        }
    }

    fun shutdown() {
        processor.clearPool()
        Log.i(TAG, "Vision Engine framework successfully unloaded.")
    }
}
