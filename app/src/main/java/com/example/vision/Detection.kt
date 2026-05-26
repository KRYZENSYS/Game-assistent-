package com.example.vision

import android.graphics.RectF

data class Detection(
    val boundingBox: RectF,
    val classIndex: Int,
    val className: String,
    val confidence: Float
)
