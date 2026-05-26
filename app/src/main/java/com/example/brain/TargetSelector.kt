package com.example.brain

import android.graphics.PointF
import com.example.vision.Detection

class TargetSelector {
    
    /**
     * Identifies appropriate click targets from list. Returns prioritized coordinate.
     */
    fun selectTacticalTarget(detections: List<Detection>): TargetMarker? {
        // High priority: center weapon icon clicking
        val weaponIcon = detections.find { it.className == "weapon icon" }
        if (weaponIcon != null) {
            val center = PointF(
                weaponIcon.boundingBox.centerX(),
                weaponIcon.boundingBox.centerY()
            )
            return TargetMarker(center, "Engage Weapon Trigger", weaponIcon.confidence)
        }

        // Secondary priority: click items in elite loot boxes
        val lootBox = detections.find { it.className == "loot box" }
        if (lootBox != null) {
            val center = PointF(
                lootBox.boundingBox.centerX(),
                lootBox.boundingBox.centerY()
            )
            return TargetMarker(center, "Loot Item Pickup Priority", lootBox.confidence)
        }

        // Tertiary priority: tactical competitor targeting
        val enemy = detections.find { it.className == "enemy player" }
        if (enemy != null) {
            val center = PointF(
                enemy.boundingBox.centerX(),
                enemy.boundingBox.centerY()
            )
            return TargetMarker(center, "Target Tracking Lock", enemy.confidence)
        }

        return null
    }
}

data class TargetMarker(
    val normalizedCoords: PointF,
    val name: String,
    val priorityScore: Float
)
