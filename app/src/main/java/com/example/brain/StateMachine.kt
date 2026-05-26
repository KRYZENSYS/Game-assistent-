package com.example.brain

import android.util.Log

enum class AGAAState {
    STANDBY,
    EXPLORING,
    LOOTING,
    HEALING,
    ENGAGED_COMBAT,
    RETREATING
}

class StateMachine(initialState: AGAAState = AGAAState.STANDBY) {
    companion object {
        private const val TAG = "StateMachine"
    }

    private var currentState: AGAAState = initialState

    fun getCurrentState(): AGAAState = currentState

    fun transitionTo(newState: AGAAState) {
        if (currentState == newState) return
        Log.i(TAG, "Tactical automation state transition: $currentState ➔ $newState")
        currentState = newState
    }

    fun handleEvaluations(hpPercentage: Int, enemyCount: Int, backpackFull: Boolean): AGAAState {
        val nextState = when {
            hpPercentage < 35 -> AGAAState.HEALING
            enemyCount > 0 -> {
                if (hpPercentage < 50) AGAAState.RETREATING else AGAAState.ENGAGED_COMBAT
            }
            backpackFull -> AGAAState.EXPLORING
            else -> AGAAState.LOOTING
        }
        transitionTo(nextState)
        return currentState
    }
}
