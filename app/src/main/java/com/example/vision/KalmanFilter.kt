package com.example.vision

import android.graphics.RectF

/**
 * A state-space linear Kalman Filter in Kotlin for stabilizing bounding boxes and target tracking vectors.
 * Models a 4-dimensional state [x, y, vx, vy] denoting:
 * - (x, y) centroid position
 * - (vx, vy) current velocity vectors
 */
class KalmanFilter(
    private val dt: Float = 1.0f, // time step
    private val processNoiseQ: Float = 0.05f,
    private val measurementNoiseR: Float = 0.5f
) {
    // State estimate: [x, y, vx, vy]
    private var x = 0f
    private var y = 0f
    private var vx = 0f
    private var vy = 0f

    // Error Covariance Matrix diagonals (simplified representation)
    private var covarianceX = 1f
    private var covarianceY = 1f
    private var covarianceVx = 1f
    private var covarianceVy = 1f

    private var isInitialized = false

    /**
     * Initializes state vector with initial coordinates.
     */
    fun initialize(startX: Float, startY: Float) {
        x = startX
        y = startY
        vx = 0f
        vy = 0f
        covarianceX = 1f
        covarianceY = 1f
        covarianceVx = 1f
        covarianceVy = 1f
        isInitialized = true
    }

    /**
     * Performs State Prediction (Time Update):
     * x_pred = A * x
     * P_pred = A * P * A_T + Q
     */
    fun predict() {
        if (!isInitialized) return

        // State update based on constant velocity transition matrix
        x += vx * dt
        y += vy * dt

        // Covariance extrapolation: P = P + Q
        covarianceX += covarianceVx * (dt * dt) + processNoiseQ
        covarianceY += covarianceVy * (dt * dt) + processNoiseQ
        covarianceVx += processNoiseQ
        covarianceVy += processNoiseQ
    }

    /**
     * Performs State Correction (Measurement Update):
     * K = P * H_T * (H * P * H_T + R)^-1
     * x = x + K * (z - H * x)
     * P = (I - K * H) * P
     */
    fun update(measuredX: Float, measuredY: Float) {
        if (!isInitialized) {
            initialize(measuredX, measuredY)
            return
        }

        // Kalman gain calculation: K = P / (P + R)
        val gainX = covarianceX / (covarianceX + measurementNoiseR)
        val gainY = covarianceY / (covarianceY + measurementNoiseR)

        // Correction vector updates (innovations)
        val innovationX = measuredX - x
        val innovationY = measuredY - y

        // Update Position State Estimates
        x += gainX * innovationX
        y += gainY * innovationY

        // Estimate and smooth Velocity Vectors [vx, vy] based on updates
        vx = vx * 0.7f + (gainX * innovationX / dt) * 0.3f
        vy = vy * 0.7f + (gainY * innovationY / dt) * 0.3f

        // Post-measurement updating of State Error Covariance (Joseph form approximation)
        covarianceX *= (1f - gainX)
        covarianceY *= (1f - gainY)
    }

    /**
     * Retrieves the smoothed target positions as coordinates.
     */
    fun getEstimatedPosition(): Pair<Float, Float> {
        return Pair(x, y)
    }

    /**
     * Retrieves current velocity movement vectors.
     */
    fun getEstimatedVelocity(): Pair<Float, Float> {
        return Pair(vx, vy)
    }
}
