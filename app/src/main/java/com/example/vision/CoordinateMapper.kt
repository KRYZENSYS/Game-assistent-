package com.example.vision

import android.graphics.PointF
import android.graphics.RectF

class CoordinateMapper(
    private var screenWidth: Int = 1920,
    private var screenHeight: Int = 1080,
    private var modelInputSize: Int = 640
) {
    /**
     * Updates mapped viewport limits at runtime (e.g., orientation shift or folding status).
     */
    fun updateScreenDimensions(width: Int, height: Int) {
        this.screenWidth = width
        this.screenHeight = height
    }

    /**
     * Standardizes a coordinate point from model size to real pixel coordinate point.
     */
    fun transformPoint(normalizedX: Float, normalizedY: Float): PointF {
        val physicalX = normalizedX * screenWidth
        val physicalY = normalizedY * screenHeight
        return PointF(physicalX, physicalY)
    }

    /**
     * Standardizes normalized bounding boxes [0.0 - 1.0] to screen physical rectangle borders.
     */
    fun transformRect(rect: RectF): RectF {
        return RectF(
            rect.left * screenWidth,
            rect.top * screenHeight,
            rect.right * screenWidth,
            rect.bottom * screenHeight
        )
    }
}
