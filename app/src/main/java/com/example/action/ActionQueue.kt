package com.example.action

import android.accessibilityservice.GestureDescription
import android.util.Log
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class ActionType {
    data class Tap(val x: Float, val y: Float, val label: String) : ActionType()
    data class Drag(val startX: Float, val startY: Float, val endX: Float, val endY: Float, val label: String) : ActionType()
}

class ActionQueue {
    companion object {
        private const val TAG = "ActionQueue"
    }

    private val actionChannel = Channel<ActionType>(capacity = Channel.BUFFERED)
    private val _actionsDispatchedCount = MutableStateFlow(0)
    val actionsDispatchedCount: StateFlow<Int> = _actionsDispatchedCount.asStateFlow()

    private val _queueSize = MutableStateFlow(0)
    val queueSize: StateFlow<Int> = _queueSize.asStateFlow()

    private val _lastActionString = MutableStateFlow("Engine Standby")
    val lastActionString: StateFlow<String> = _lastActionString.asStateFlow()

    suspend fun queueAction(action: ActionType) {
        actionChannel.send(action)
        _queueSize.value++
        Log.v(TAG, "Queued automation action: $action")
    }

    suspend fun pollAction(): ActionType? {
        val action = actionChannel.tryReceive().getOrNull()
        if (action != null) {
            _queueSize.value = (_queueSize.value - 1).coerceAtLeast(0)
        }
        return action
    }

    fun incrementDispatched(actionName: String) {
        _actionsDispatchedCount.value++
        _lastActionString.value = "Dispatched: $actionName"
    }

    fun resetCounts() {
        _actionsDispatchedCount.value = 0
        _queueSize.value = 0
        _lastActionString.value = "Engine Reset"
    }
}
