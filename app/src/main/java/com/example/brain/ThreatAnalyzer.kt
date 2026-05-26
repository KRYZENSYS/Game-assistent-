package com.example.brain

import com.example.vision.Detection

class ThreatAnalyzer {
    
    /**
     * Scores the aggregate threat level on a scale from 0 to 100 based on modern YOLOv8 classes.
     */
    fun calculateStrategicThreatIndex(detections: List<Detection>): Int {
        var baseScore = 0
        for (det in detections) {
            when (det.className) {
                "enemy player" -> {
                    // Closer targets have larger bounding boxes, denoting higher threat level
                    val sizeFactor = (det.boundingBox.width() * det.boundingBox.height() * 100).toInt()
                    baseScore += (30 + sizeFactor).coerceAtMost(60)
                }
                "knocked player" -> {
                    baseScore += 10
                }
                "vehicle" -> {
                    baseScore += 15
                }
            }
        }
        return baseScore.coerceIn(0, 100)
    }

    /**
     * Determines which coordinate zones present the highest danger thresholds.
     */
    fun findTopThreatZone(detections: List<Detection>): Detection? {
        return detections
            .filter { it.className == "enemy player" || it.className == "vehicle" }
            .maxByOrNull { it.confidence }
    }
}
