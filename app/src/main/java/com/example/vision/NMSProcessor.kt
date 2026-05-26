package com.example.vision

import android.graphics.RectF

object NMSProcessor {
    /**
     * Executes Union Intersection testing to prune overlapping detections.
     */
    fun performNMS(detections: List<Detection>, iouThreshold: Float): List<Detection> {
        val sortedDetections = detections.sortedByDescending { it.confidence }
        val result = mutableListOf<Detection>()
        val active = BooleanArray(sortedDetections.size) { true }

        for (i in sortedDetections.indices) {
            if (!active[i]) continue
            val current = sortedDetections[i]
            result.add(current)
            
            for (j in i + 1 until sortedDetections.size) {
                if (!active[j]) continue
                val next = sortedDetections[j]
                
                // If they have same class, check overlap
                if (current.classIndex == next.classIndex) {
                    val iou = calculateIoU(current.boundingBox, next.boundingBox)
                    if (iou > iouThreshold) {
                        active[j] = false
                    }
                }
            }
        }
        return result
    }

    private fun calculateIoU(box1: RectF, box2: RectF): Float {
        val intersectionLeft = maxOf(box1.left, box2.left)
        val intersectionTop = maxOf(box1.top, box2.top)
        val intersectionRight = minOf(box1.right, box2.right)
        val intersectionBottom = minOf(box1.bottom, box2.bottom)

        val intersectionArea = maxOf(0f, intersectionRight - intersectionLeft) * 
                             maxOf(0f, intersectionBottom - intersectionTop)
                             
        val areaBox1 = (box1.right - box1.left) * (box1.bottom - box1.top)
        val areaBox2 = (box2.right - box2.left) * (box2.bottom - box2.top)
        
        val unionArea = areaBox1 + areaBox2 - intersectionArea
        if (unionArea <= 0f) return 0f
        return intersectionArea / unionArea
    }
}
