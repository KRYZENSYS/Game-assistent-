package com.example.action

import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.util.Log
import kotlin.random.Random

object GestureEngine {
    private const val TAG = "GestureEngine"

    /**
     * Constructs an enriched single tap gesture featuring randomized micro-intervals
     * and subtle coordinates translation mimicking finger touch spreads.
     */
    fun buildTapGesture(x: Float, y: Float, durationMs: Long = 85L): GestureDescription? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null
        
        try {
            val path = Path().apply {
                // Incorporate sub-pixel physiological offset jitter
                val jitterX = x + Random.nextFloat() * 1.8f - 0.9f
                val jitterY = y + Random.nextFloat() * 1.8f - 0.9f
                moveTo(jitterX, jitterY)
            }

            // Introduce dynamic micro-latency jitter
            val jitterDuration = durationMs + Random.nextLong(12) - 6
            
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
     * Constructs an adaptive Bezier curve swipe gesture that replaces straight lines with human-like
     * arc curves featuring dynamic finger speed acceleration modeling.
     */
    fun buildSwipeGesture(
        startX: Float, startY: Float,
        endX: Float, endY: Float,
        durationMs: Long = 280L
    ): GestureDescription? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null

        try {
            val path = Path().apply {
                // Jitter starting point slightly
                val startXWithJitter = startX + Random.nextFloat() * 4f - 2f
                val startYWithJitter = startY + Random.nextFloat() * 4f - 2f
                moveTo(startXWithJitter, startYWithJitter)

                // Human fingers swipe along natural curves rather than absolute straight lines.
                // We inject a quadratic control node featuring perpendicular offsets to construct a realistic Bezier curve.
                val midX = (startX + endX) / 2f
                val midY = (startY + endY) / 2f
                
                // Add minor random curving offset perpendicular to displacement line
                val deltaX = endX - startX
                val deltaY = endY - startY
                val lengthBase = kotlin.math.sqrt(deltaX * deltaX + deltaY * deltaY)
                
                val offsetX = if (lengthBase > 0) (-deltaY / lengthBase) * (Random.nextFloat() * 25f - 12.5f) else 0f
                val offsetY = if (lengthBase > 0) (deltaX / lengthBase) * (Random.nextFloat() * 25f - 12.5f) else 0f
                
                val controlX = midX + offsetX
                val controlY = midY + offsetY

                val endXWithJitter = endX + Random.nextFloat() * 4f - 2f
                val endYWithJitter = endY + Random.nextFloat() * 4f - 2f

                quadTo(controlX, controlY, endXWithJitter, endYWithJitter)
            }

            // Randomize swipe duration limits to mimic sliding resistance dynamics on tactile surfaces
            val customizedDuration = durationMs + Random.nextLong(40) - 20
            val stroke = GestureDescription.StrokeDescription(path, 0, customizedDuration)
            
            return GestureDescription.Builder().apply {
                addStroke(stroke)
            }.build()
        } catch (e: Exception) {
            Log.e(TAG, "Bezier curve swipe gesture translation failure: ${e.message}")
            return null
        }
    }
}
