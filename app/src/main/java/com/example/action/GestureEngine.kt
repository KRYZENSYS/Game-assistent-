package com.example.action

import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.util.Log
import kotlin.random.Random

object GestureEngine {
    private const val TAG = "GestureEngine"

    /**
     * Constructs a single tap path gesture descriptive configuration at pixel coordinates.
     */
    fun buildTapGesture(x: Float, y: Float, durationMs: Long = 85L): GestureDescription? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null
        
        try {
            val path = Path().apply {
                // Introducing sub-pixel spatial coordinate jitter for research automation realism
                val jitterX = x + Random.nextFloat() * 1.5f - 0.75f
                val jitterY = y + Random.nextFloat() * 1.5f - 0.75f
                moveTo(jitterX, jitterY)
            }

            // Introduce dynamic micro-latency jitter to mimic physiological variations
            val jitterDuration = durationMs + Random.nextLong(10) - 5
            
            val stroke = GestureDescription.StrokeDescription(path, 0, jitterDuration)
            return GestureDescription.Builder().apply {
                addStroke(stroke)
            }.build()
        } catch (e: Exception) {
            Log.e(TAG, "Gesture configuration builder mismatch: ${e.message}")
            return null
        }
    }

    /**
     * Constructs a linear drag/swipe path gesture descriptive configuration.
     */
    fun buildSwipeGesture(
        startX: Float, startY: Float,
        endX: Float, endY: Float,
        durationMs: Long = 320L
    ): GestureDescription? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null

        try {
            val path = Path().apply {
                moveTo(startX + Random.nextFloat() * 2f - 1f, startY + Random.nextFloat() * 2f - 1f)
                // Linear curve mapping
                lineTo(endX + Random.nextFloat() * 2f - 1f, endY + Random.nextFloat() * 2f - 1f)
            }

            val stroke = GestureDescription.StrokeDescription(path, 0, durationMs)
            return GestureDescription.Builder().apply {
                addStroke(stroke)
            }.build()
        } catch (e: Exception) {
            Log.e(TAG, "Swipe gesture definition failure: ${e.message}")
            return null
        }
    }
}
