package com.example.brain

import android.graphics.PointF
import com.example.vision.Detection

class TargetSelector {
    
    /**
     * Identifies appropriate click targets from list. Returns prioritized coordinate.
     */
    fun selectTacticalTarget(detections: List<Detection>): TargetMarker? {
        // High priority: health bar triggers healing actions
        val healthBar = detections.find { it.className == "health_bar" }
        if (healthBar != null && healthBar.confidence < 0.35f) {
            // Click healing icon coordinates on simulated hud
            return TargetMarker(PointF(0.48f, 0.75f), "Heal Item Click", 0.95f)
        }

        // Secondary priority: click items in inventory/loot
        val backpackItem = detections.find { it.className == "backpack_inventory" }
        if (backpackItem != null) {
            val center = PointF(
                backpackItem.boundingBox.centerX(),
                backpackItem.boundingBox.centerY()
            )
            return TargetMarker(center, "Inventory Item Pickup", backpackItem.confidence)
        }

        // Tertiary priority: tactical navigation
        val minimapAlert = detections.find { it.className == "minimap_alert" }
        if (minimapAlert != null) {
            val center = PointF(
                minimapAlert.boundingBox.centerX(),
                minimapAlert.boundingBox.centerY()
            )
            return TargetMarker(center, "Minimap Course Adjust", minimapAlert.confidence)
        }

        return null
    }
}

data class TargetMarker(
    val normalizedCoords: PointF,
    val name: String,
    val priorityScore: Float
)
