package com.example.ui.overlay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class OverlayController {
    var isOverlayVisible by mutableStateOf(true)
        private set

    var showTuningHUD by mutableStateOf(false)

    fun toggleOverlayVisibility() {
        isOverlayVisible = !isOverlayVisible
    }

    fun dismissTuningDialog() {
        showTuningHUD = false
    }

    fun launchTuningDialog() {
        showTuningHUD = true
    }
}
