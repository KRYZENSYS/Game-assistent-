package com.example.brain.aim

import android.graphics.PointF
import android.util.Log
import kotlin.math.pow

data class BallisticWeapon(
    val muzzleVelocity: Float, // m/s (e.g., 900 m/s for M416)
    val gravityEffect: Float = 9.81f, // m/s^2 local atmospheric gravity
    val dragCoefficient: Float = 0.0015f // wind resistance coefficient
) {
    companion object {
        val M416 = BallisticWeapon(muzzleVelocity = 880f)
        val AWM = BallisticWeapon(muzzleVelocity = 945f, dragCoefficient = 0.0008f)
    }
}

/**
 * Advanced Aim Core coordinates computer with Physics-aware tracking loops.
 */
class AimCore(
    private var aimSmoothFactor: Float = 0.15f // [0.0 - 1.0] (Lower is smoother, higher is faster snap-on)
) {
    companion object {
        private const val TAG = "AimCore"
    }

    // Centroid exponential smoothing trace
    private var smoothedTargetX = -1f
    private var smoothedTargetY = -1f

    /**
     * Resets smoothing cache when aim tracking losses lock.
     */
    fun resetSmoothLocks() {
        smoothedTargetX = -1f
        smoothedTargetY = -1f
    }

    /**
     * Ingests target details and estimates exact predictive targeting alignment points.
     * Incorporates Ballistic flight delays, gravity bullet drop, target velocity vector leading, and dynamic EMA smoothing.
     *
     * @param targetCentroid Normalized current position (x,y in range 0.0 .. 1.0)
     * @param targetVelocity Normalized velocity (dx, dy) in pixels/frame or normalized units
     * @param estimatedDistance Estimated real-world depth distance in meters (e.g. 100m)
     * @param weapon Active ballistic profile details
     */
    fun calculateAdvancedTargetPoint(
        targetCentroid: PointF,
        targetVelocity: Pair<Float, Float>,
        estimatedDistance: Float,
        weapon: BallisticWeapon
    ): PointF {
        // 1. Calculate Bullet Flight Time
        // Account for velocity degradation due to drag wind-resistance: v(t) = v0 * e^(-ct)
        val averageSpeed = weapon.muzzleVelocity * (1f - (weapon.dragCoefficient * estimatedDistance / 10f))
        val flightTimeSeconds = if (averageSpeed > 0) estimatedDistance / averageSpeed else 0f

        // 2. Ballistic Prediction (Target Leading)
        // Offset final aim point by distance target is expected to crawl/run during flight duration
        val targetLeadingX = targetCentroid.x + (targetVelocity.first * flightTimeSeconds)
        
        // 3. Ballistic Gravity Bullet Drop Adjustment
        // y_drop = 0.5 * g * t^2. (Normalized coordinate axis increases downward, so drop pulls coordinate down.
        // Therefore, we must target HIGHER than the person to hit them - which means subtracting coordinate value on screen!)
        val gravitationalDropMetric = 0.5f * weapon.gravityEffect * flightTimeSeconds.pow(2)
        // Map drop metric (meters) back to screen scaling factor (approximated model)
        val normalizedDropY = gravitationalDropMetric / (estimatedDistance * 0.1f) // approximate FOV angle maps
        val targetLeadingY = targetCentroid.y - normalizedDropY.coerceIn(0f, 0.15f) + (targetVelocity.second * flightTimeSeconds)

        // 4. Human Aim Smoothing (Exponential Moving Average)
        if (smoothedTargetX < 0f || smoothedTargetY < 0f) {
            smoothedTargetX = targetLeadingX
            smoothedTargetY = targetLeadingY
        } else {
            // Apply smoothing interpolation representing musculoskeletal latency
            smoothedTargetX = smoothedTargetX + aimSmoothFactor * (targetLeadingX - smoothedTargetX)
            smoothedTargetY = smoothedTargetY + aimSmoothFactor * (targetLeadingY - smoothedTargetY)
        }

        Log.d(TAG, "Ballistics: Dist=${estimatedDistance}m, FlightTime=${"%.3f".format(flightTimeSeconds)}s, DropOffset=${"%.4f".format(normalizedDropY)}, FinalTarget=(${"%.3f".format(smoothedTargetX)}, ${"%.3f".format(smoothedTargetY)})")
        
        return PointF(smoothedTargetX, smoothedTargetY)
    }

    /**
     * Translates a pixel target displacement offset into direct Gyroscope Angular Velocity Degree movements.
     * Maps physical offsets to micro-sensor angles for hardware orientation corrections.
     */
    fun translateToGyroscopeAngles(
        offsetX: Float,
        offsetY: Float,
        sensitivityProfile: Float = 1.0f
    ): Pair<Float, Float> {
        // Gyroscope moves crosshairs by outputting degree/sec rotations.
        // Map pixel offsets linearly to rotational velocities (simulated values)
        val gyroSensitivityScale = 0.015f * sensitivityProfile
        val gyroX = -offsetX * gyroSensitivityScale // rotating phone to tracking axis
        val gyroY = offsetY * gyroSensitivityScale

        return Pair(gyroX, gyroY)
    }
}
