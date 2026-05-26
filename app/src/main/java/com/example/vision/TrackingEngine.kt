package com.example.vision

import android.graphics.RectF
import android.util.Log

data class TrackedTarget(
    val id: Int,
    var boundingBox: RectF,
    val className: String,
    var velocityX: Float = 0f,
    var velocityY: Float = 0f,
    var inactiveFrames: Int = 0,
    var confidence: Float
)

class TrackingEngine(
    private val maxPersistenceFrames: Int = 5,
    private val matchingThresholdIoU: Float = 0.3f
) {
    companion object {
        private const val TAG = "TrackingEngine"
    }

    private var nextTrackId = 1
    private val activeTracks = mutableListOf<TrackedTarget>()
    private val kalmanFilters = mutableMapOf<Int, KalmanFilter>()

    /**
     * Feeds the raw detections of the current frame, predicts existing tracks via motion estimation,
     * associates detections utilizing intersection-over-union (IoU) distance metrics,
     * updates active targets, and purges stale targets.
     */
    @Synchronized
    fun updateTracks(detections: List<Detection>): List<TrackedTarget> {
        // 1. Predict - Linear motion simulation (Kalman approximation step)
        for (track in activeTracks) {
            val filter = kalmanFilters[track.id]
            if (filter != null) {
                filter.predict()
                val (estX, estY) = filter.getEstimatedPosition()
                val (estVx, estVy) = filter.getEstimatedVelocity()
                
                // Keep the same box dimensions but translate center point smoothly
                val w = track.boundingBox.width()
                val h = track.boundingBox.height()
                track.boundingBox = RectF(
                    estX - w / 2f,
                    estY - h / 2f,
                    estX + w / 2f,
                    estY + h / 2f
                )
                track.velocityX = estVx
                track.velocityY = estVy
            } else {
                // Apply estimated movement velocity vector fallback
                track.boundingBox = RectF(
                    track.boundingBox.left + track.velocityX,
                    track.boundingBox.top + track.velocityY,
                    track.boundingBox.right + track.velocityX,
                    track.boundingBox.bottom + track.velocityY
                )
            }
            track.inactiveFrames++
        }

        // 2. Associate detections to existing tracks via IoU matching
        val unmatchedDetections = detections.toMutableList()
        val matchedTracks = mutableSetOf<TrackedTarget>()

        for (track in activeTracks) {
            var bestDetection: Detection? = null
            var bestIoU = 0f

            for (detection in unmatchedDetections) {
                if (detection.className == track.className) {
                    val iou = calculateIoU(track.boundingBox, detection.boundingBox)
                    if (iou > bestIoU && iou >= matchingThresholdIoU) {
                        bestIoU = iou
                        bestDetection = detection
                    }
                }
            }

            if (bestDetection != null) {
                val newCenterX = bestDetection.boundingBox.centerX()
                val newCenterY = bestDetection.boundingBox.centerY()

                // Register or update Kalman filters for current target track
                val filter = kalmanFilters.getOrPut(track.id) {
                    KalmanFilter().apply { initialize(newCenterX, newCenterY) }
                }
                filter.update(newCenterX, newCenterY)
                val (estX, estY) = filter.getEstimatedPosition()
                val (estVx, estVy) = filter.getEstimatedVelocity()

                val w = bestDetection.boundingBox.width()
                val h = bestDetection.boundingBox.height()

                // Apply bounding box stabilization (stabilize coords using Kalman estimates instead of raw detections)
                track.boundingBox = RectF(
                    estX - w / 2f,
                    estY - h / 2f,
                    estX + w / 2f,
                    estY + h / 2f
                )
                track.velocityX = estVx
                track.velocityY = estVy
                track.confidence = bestDetection.confidence
                track.inactiveFrames = 0 // Reset inactive persistence clock

                unmatchedDetections.remove(bestDetection)
                matchedTracks.add(track)
            }
        }

        // 3. Spawning step: New unmatched detections become new physical target tracks
        for (newDet in unmatchedDetections) {
            val newTrack = TrackedTarget(
                id = nextTrackId++,
                boundingBox = newDet.boundingBox,
                className = newDet.className,
                confidence = newDet.confidence
            )
            val newFilter = KalmanFilter().apply {
                initialize(newDet.boundingBox.centerX(), newDet.boundingBox.centerY())
            }
            kalmanFilters[newTrack.id] = newFilter
            activeTracks.add(newTrack)
            Log.d(TAG, "Assigned new Track ID #${newTrack.id} with Kalman stabilizer to '${newTrack.className}' tag.")
        }

        // 4. Cleanup step: Prune tracks exceeding persistence threshold
        val iterator = activeTracks.iterator()
        while (iterator.hasNext()) {
            val track = iterator.next()
            if (track.inactiveFrames > maxPersistenceFrames) {
                Log.d(TAG, "Purged stale tracked target ID #${track.id} ('${track.className}').")
                kalmanFilters.remove(track.id)
                iterator.remove()
            }
        }

        return activeTracks.toList()
    }

    private fun calculateIoU(box1: RectF, box2: RectF): Float {
        val interLeft = maxOf(box1.left, box2.left)
        val interTop = maxOf(box1.top, box2.top)
        val interRight = minOf(box1.right, box2.right)
        val interBottom = minOf(box1.bottom, box2.bottom)

        if (interLeft < interRight && interTop < interBottom) {
            val intersectionArea = (interRight - interLeft) * (interBottom - interTop)
            val area1 = (box1.right - box1.left) * (box1.bottom - box1.top)
            val area2 = (box2.right - box2.left) * (box2.bottom - box2.top)
            val unionArea = area1 + area2 - intersectionArea
            return if (unionArea > 0) intersectionArea / unionArea else 0f
        }
        return 0f
    }
}
