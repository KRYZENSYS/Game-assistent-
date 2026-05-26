package com.example.vision

import android.graphics.RectF

class DetectionParser(private val confidenceThreshold: Float = 0.45f) {

    private val classes = listOf(
        "enemy player", "helmet", "knocked player", "vehicle", "loot box", "weapon icon", "crosshair zone"
    )

    /**
     * Decodes linear/flat output arrays of dimension [1, 4+C, 8400] typical of YOLOv8-tiny models.
     */
    fun parseYOLOv8OutputsNested(outputArray: FloatArray, numClasses: Int, numAnchors: Int): List<Detection> {
        val detections = mutableListOf<Detection>()
        
        for (col in 0 until numAnchors) {
            // YOLOv8 models pack [4 + C, 8400], transposing coordinate indexes
            val cx = outputArray[0 * numAnchors + col]
            val cy = outputArray[1 * numAnchors + col]
            val w = outputArray[2 * numAnchors + col]
            val h = outputArray[3 * numAnchors + col]

            var maxScore = 0.0f
            var maxClassIndex = -1
            for (c in 0 until numClasses) {
                val score = outputArray[(4 + c) * numAnchors + col]
                if (score > maxScore) {
                    maxScore = score
                    maxClassIndex = c
                }
            }

            if (maxScore >= confidenceThreshold && maxClassIndex != -1) {
                val x1 = (cx - w / 2f).coerceIn(0f, 1f)
                val y1 = (cy - h / 2f).coerceIn(0f, 1f)
                val x2 = (cx + w / 2f).coerceIn(0f, 1f)
                val y2 = (cy + h / 2f).coerceIn(0f, 1f)

                detections.add(
                    Detection(
                        boundingBox = RectF(x1, y1, x2, y2),
                        classIndex = maxClassIndex,
                        className = classes[maxClassIndex],
                        confidence = maxScore
                    )
                )
            }
        }
        return detections
    }
}
