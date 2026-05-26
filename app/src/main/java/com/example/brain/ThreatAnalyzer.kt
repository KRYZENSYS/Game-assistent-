package com.example.brain

import com.example.vision.Detection
import kotlin.math.abs

class ThreatAnalyzer {
    
    /**
     * Scores the aggregate threat level on a scale from 0 to 100 based on incoming bounding boxes.
     */
    fun calculateStrategicThreatIndex(detections: List<Detection>): Int {
        var baseScore = 0
        for (det in detections) {
            when (det.className) {
                "competitor" -> {
                    // Closer targets have larger sizes, denoting higher threat level
                    val sizeFactor = (det.boundingBox.width() * det.boundingBox.height() * 100).toInt()
                    baseScore += (25 + sizeFactor).coerceAtMost(55)
                }
                "minimap_alert" -> {
                    baseScore += 18
                }
                "health_bar" -> {
                    // Lower health increases vulnerable threat states
                    if (det.confidence < 0.35f) {
                        baseScore += 20
                    }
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
            .filter { it.className == "competitor" || it.className == "minimap_alert" }
            .maxByOrNull { it.confidence }
    }
}
