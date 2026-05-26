package com.example.vision

import android.graphics.RectF

object NMSProcessor {
    /**
     * Filters a list of raw YOLO detections, discarding overlapping bounding boxes
     * with an Intersection over Union (IoU) greater than the given threshold.
     */
    fun performNMS(detections: List<Detection>, iouThreshold: Float): List<Detection> {
        // Sort detections by confidence in descending order
        val sortedDetections = detections.sortedByDescending { it.confidence }.toMutableList()
        val selectedDetections = mutableListOf<Detection>()

        while (sortedDetections.isNotEmpty()) {
            val current = sortedDetections.removeAt(0)
            selectedDetections.add(current)

            val iterator = sortedDetections.iterator()
            while (iterator.hasNext()) {
                val next = iterator.next()
                if (current.className == next.className) {
                    val iou = calculateIoU(current.boundingBox, next.boundingBox)
                    if (iou > iouThreshold) {
                        iterator.remove()
                    }
                }
            }
        }

        return selectedDetections
    }

    private fun calculateIoU(box1: RectF, box2: RectF): Float {
        val interLeft = maxOf(box1.left, box2.left)
        val interTop = maxOf(box1.top, box2.top)
        val interRight = minOf(box1.right, box2.right)
        val interBottom = minOf(box1.bottom, box2.bottom)

        if (interLeft < interRight && interTop < interBottom) {
            val intersectionArea = (interRight - interLeft) * (interBottom - interTop)
            val area1 = (box1.right - box1.left) * (box1.bottom - box1.top)
            val area2 = (box2.right - box2.left) * (box2.bottom - box2.top)
            val unionArea = area1 + area2 - intersectionArea
            return if (unionArea > 0) intersectionArea / unionArea else 0f
        }
        return 0f
    }
}
