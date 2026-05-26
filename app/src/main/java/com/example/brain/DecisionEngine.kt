package com.example.brain

import android.util.Log
import com.example.action.ActionQueue
import com.example.action.ActionType
import com.example.vision.Detection

class DecisionEngine(
    private val actionQueue: ActionQueue
) {
    companion object {
        private const val TAG = "DecisionEngine"
    }

    private val stateMachine = StateMachine()
    private val threatAnalyzer = ThreatAnalyzer()
    private val targetSelector = TargetSelector()

    /**
     * Ingests latest detections, updates logical state machines, and dispatches automated click streams.
     */
    suspend fun evaluateEnvironmentState(detections: List<Detection>) {
        // Calculate raw danger threats
        val threatIndex = threatAnalyzer.calculateStrategicThreatIndex(detections)
        
        // Simulating core statistics
        val dummyHp = if (detections.any { it.className == "health_bar" && it.confidence < 0.35f }) 30 else 85
        val dummyEnemies = detections.count { it.className == "competitor" }
        
        val currentState = stateMachine.handleEvaluations(dummyHp, dummyEnemies, backpackFull = false)
        Log.d(TAG, "Automation evaluation state: $currentState, Global Threat level: $threatIndex%")

        // Query the selector to identify action target points
        val targetedChoice = targetSelector.selectTacticalTarget(detections)
        if (targetedChoice != null) {
            // Translate normalized vectors back to action bounds and queue them
            val physicalX = targetedChoice.normalizedCoords.x * 1920
            val physicalY = targetedChoice.normalizedCoords.y * 1080
            
            actionQueue.queueAction(
                ActionType.Tap(
                    physicalX, physicalY,
                    label = targetedChoice.name
                )
            )
        }
    }
}
