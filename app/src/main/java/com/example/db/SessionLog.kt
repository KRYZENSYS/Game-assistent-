package com.example.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "session_logs")
data class SessionLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val targetPackage: String,
    val durationSeconds: Long,
    val totalFramesProcessed: Int,
    val averageInferenceTimeMs: Float,
    val objectsDetectedCount: Int,
    val actionsDispatchedCount: Int,
    val averageFps: Float,
    val thermalStateMax: String,
    val resultSummary: String
)
