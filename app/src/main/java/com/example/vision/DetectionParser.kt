package com.example.vision

import android.graphics.RectF

class DetectionParser(private val confidenceThreshold: Float = 0.45f) {
    
    // Configured for HUD labels and target classification markers
    private val classes = listOf(
        "competitor", "airdrop_package", "minimap_alert", 
        "ammo_counter", "health_bar", "backpack_inventory", 
        "armor_vest", "helmet_level", "tactical_icon"
    )

    /**
     * Decodes linear/flat output arrays of dimension [1, 9, 8400] typical of YOLOv8-tiny models.
     */
    fun parseYOLOv8Outputs(outputArray: FloatArray, numElements: Int): List<Detection> {
        val detections = mutableListOf<Detection>()
        val numClasses = classes.size
        val totalPredictions = outputArray.size / (4 + numClasses) // e.g. 13 elements total per prediction
        
        for (i in 0 until totalPredictions) {
            val offset = i * (4 + numClasses)
            if (offset + 4 + numClasses > outputArray.size) break

            // YOLO outputs: tx, ty, tw, th, and class probabilities
            val centerX = outputArray[offset]
            val centerY = outputArray[offset + 1]
            val width = outputArray[offset + 2]
            val height = outputArray[offset + 3]

            // Find class index with max probability score
            var maxProb = 0.0f
            var maxClassIndex = -1
            for (c in 0 until numClasses) {
                val prob = outputArray[offset + 4 + c]
                if (prob > maxProb) {
                    maxProb = prob
                    maxClassIndex = c
                }
            }

            if (maxProb >= confidenceThreshold && maxClassIndex != -1) {
                // Map bounding box dimensions
                val x1 = (centerX - width / 2f).coerceIn(0f, 1f)
                val y1 = (centerY - height / 2f).coerceIn(0f, 1f)
                val x2 = (centerX + width / 2f).coerceIn(0f, 1f)
                val y2 = (centerY + height / 2f).coerceIn(0f, 1f)

                detections.add(
                    Detection(
                        boundingBox = RectF(x1, y1, x2, y2),
                        classIndex = maxClassIndex,
                        className = classes[maxClassIndex],
                        confidence = maxProb
                    )
                )
            }
        }
        return detections
    }

    /**
     * Research utility: Simulates or maps telemetry signals when physical weights are empty.
     */
    fun generateResearchDetections(aspectRatio: Float = 1.77f): List<Detection> {
        val result = mutableListOf<Detection>()
        
        // Simulating highly localized player HUD items
        result.add(
            Detection(
                boundingBox = RectF(0.40f, 0.88f, 0.60f, 0.94f), // Bottom middle health indicator
                classIndex = 4,
                className = "health_bar",
                confidence = 0.94f
            )
        )
        result.add(
            Detection(
                boundingBox = RectF(0.72f, 0.75f, 0.90f, 0.92f), // Bottom right ammunition counter
                classIndex = 3,
                className = "ammo_counter",
                confidence = 0.89f
            )
        )
        result.add(
            Detection(
                boundingBox = RectF(0.78f, 0.04f, 0.96f, 0.28f), // Top right minimap bounds
                classIndex = 2,
                className = "minimap_alert",
                confidence = 0.82f
            )
        )
        return result
    }
}
