package com.example.db

import android.content.Context
import android.content.SharedPreferences

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("agaa_prefs", Context.MODE_PRIVATE)

    companion object {
        const val KEY_TARGET_PACKAGE = "target_package"
        const val KEY_CONFIDENCE_THRESHOLD = "confidence_threshold"
        const val KEY_INFERENCE_DELEGATE = "inference_delegate" // 0: CPU, 1: GPU, 2: NNAPI
        const val KEY_QUANTIZATION_INT8 = "quantization_int8"
        const val KEY_FRAME_RATE_LIMIT = "frame_rate_limit"
        const val KEY_HUMANLIKE_STIMULATION = "humanlike_stimulation"
    }

    var targetPackage: String
        get() = prefs.getString(KEY_TARGET_PACKAGE, "com.tencent.ig") ?: "com.tencent.ig"
        set(value) = prefs.edit().putString(KEY_TARGET_PACKAGE, value).apply()

    var confidenceThreshold: Float
        get() = prefs.getFloat(KEY_CONFIDENCE_THRESHOLD, 0.45f)
        set(value) = prefs.edit().putFloat(KEY_CONFIDENCE_THRESHOLD, value).apply()

    var inferenceDelegate: Int
        get() = prefs.getInt(KEY_INFERENCE_DELEGATE, 1) // Default to GPU
        set(value) = prefs.edit().putInt(KEY_INFERENCE_DELEGATE, value).apply()

    var isQuantizationInt8: Boolean
        get() = prefs.getBoolean(KEY_QUANTIZATION_INT8, true)
        set(value) = prefs.edit().putBoolean(KEY_QUANTIZATION_INT8, value).apply()

    var frameRateLimit: Int
        get() = prefs.getInt(KEY_FRAME_RATE_LIMIT, 30)
        set(value) = prefs.edit().putInt(KEY_FRAME_RATE_LIMIT, value).apply()

    var isHumanlikeStimulation: Boolean
        get() = prefs.getBoolean(KEY_HUMANLIKE_STIMULATION, true)
        set(value) = prefs.edit().putBoolean(KEY_HUMANLIKE_STIMULATION, value).apply()
}
