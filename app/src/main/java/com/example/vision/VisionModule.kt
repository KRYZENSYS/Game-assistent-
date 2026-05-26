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
    private val tracker = TrackingEngine(maxPersistenceFrames = 6, matchingThresholdIoU = 0.35f)

    private val _detectionFlow = MutableSharedFlow<List<Detection>>(extraBufferCapacity = 16)
    val detectionFlow: SharedFlow<List<Detection>> = _detectionFlow.asSharedFlow()

    private val _tracksFlow = MutableSharedFlow<List<TrackedTarget>>(extraBufferCapacity = 16)
    val tracksFlow: SharedFlow<List<TrackedTarget>> = _tracksFlow.asSharedFlow()

    private var framesProcessed = 0
    private var totalInferenceTimeSum = 0L

    fun getFramesProcessed(): Int = framesProcessed
    fun getAverageInferenceTimeMs(): Float {
        if (framesProcessed == 0) return 0f
        return totalInferenceTimeSum.toFloat() / framesProcessed
    }

    /**
     * Ingests a new frame byte buffer, executes YOLOv8 on-device model inference,
     * correlates tracks using motion models, and handles asset lifecycle recycles.
     */
    suspend fun digestFrame(bitmap: Bitmap) {
        val startTime = System.currentTimeMillis()
        try {
            // 1. Run inference
            val results = engine.runInference(bitmap)
            framesProcessed++
            val latency = System.currentTimeMillis() - startTime
            totalInferenceTimeSum += latency
            
            // 2. Feed ByteTrack multi-object tracking system
            val tracks = tracker.updateTracks(results)

            // 3. Emit matching state streams downstream
            _detectionFlow.emit(results)
            _tracksFlow.emit(tracks)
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
