package com.example.brain.recoil

import android.util.Log
import kotlin.random.Random

enum class WeaponProfile(
    val baseVerticalRecoil: Float,
    val baseHorizontalRecoil: Float,
    val patternDampeningFactor: Float,
    val fireRateMs: Long
) {
    M416(baseVerticalRecoil = 3.2f, baseHorizontalRecoil = 1.1f, patternDampeningFactor = 0.95f, fireRateMs = 86L),
    BERYL_M762(baseVerticalRecoil = 4.8f, baseHorizontalRecoil = 1.8f, patternDampeningFactor = 0.88f, fireRateMs = 90L),
    AWM(baseVerticalRecoil = 18.0f, baseHorizontalRecoil = 5.0f, patternDampeningFactor = 0.30f, fireRateMs = 1850L)
}

/**
 * Recoil Compensation Engine.
 * Simulates a hardware-aware continuous pull-down algorithm. Calculates pixel displacement adjustments (dx, dy)
 * to offset automatic firing rise vectors under selected weapon characteristics.
 */
class RecoilCompensator {
    companion object {
        private const val TAG = "RecoilCompensator"
    }

    private var activeShotCount = 0
    private var lastShotTimestamp = 0L

    /**
     * Resets action continuous timers when active fire triggers are released.
     */
    fun resetContinuousRecoilTracker() {
        activeShotCount = 0
        lastShotTimestamp = 0L
    }

    /**
     * Computes the compensated displacement offset required to keep aim centered.
     * Incorporates biological fatigue: the longer the fire bursts continue, the larger the variance drift from muscular fatigue.
     */
    fun calculateAdaptiveRecoilOffset(weapon: WeaponProfile): Pair<Float, Float> {
        val currentTime = System.currentTimeMillis()
        
        // Track continuous burst intervals
        if (currentTime - lastShotTimestamp < weapon.fireRateMs * 2) {
            activeShotCount++
        } else {
            activeShotCount = 1
        }
        lastShotTimestamp = currentTime

        // 1. Calculate base dynamic compensation
        // First few shots have distinct punchy recoil; thereafter, compensation curves saturate
        val scalingScalar = if (activeShotCount < 5) {
            1.0f + (activeShotCount * 0.15f)
        } else {
            1.6f * kotlin.math.pow(weapon.patternDampeningFactor.toDouble(), (activeShotCount - 5).toDouble()).toFloat()
        }

        // 2. Muscular Fatigue & Jitter Modelling
        // Jitter scales up as bursts lengthen mimicking human micro-hand shakes
        val fatigueJitterX = Random.nextFloat() * (0.2f * activeShotCount) - (0.1f * activeShotCount)
        val fatigueJitterY = Random.nextFloat() * (0.4f * activeShotCount) - (0.2f * activeShotCount)

        // 3. Compute ultimate pixel correction displacement
        val compensationDy = (weapon.baseVerticalRecoil * scalingScalar) + fatigueJitterY
        val compensationDx = (weapon.baseHorizontalRecoil * (Random.nextFloat() * 1.5f - 0.75f) * scalingScalar) + fatigueJitterX

        Log.d(TAG, "Compensation pull-down for ${weapon.name} (shot #$activeShotCount): dx=${"%.2f".format(compensationDx)}px, dy=${"%.2f".format(compensationDy)}px")
        
        // Return displacement compensations (pull axis downward, so dy is positive pulling down, dx is side stabilizer)
        return Pair(compensationDx, compensationDy)
    }
}
