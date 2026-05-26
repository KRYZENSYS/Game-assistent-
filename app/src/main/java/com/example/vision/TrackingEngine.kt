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

    /**
     * Feeds the raw detections of the current frame, predicts existing tracks via motion estimation,
     * associates detections utilizing intersection-over-union (IoU) distance metrics,
     * updates active targets, and purges stale targets.
     */
    @Synchronized
    fun updateTracks(detections: List<Detection>): List<TrackedTarget> {
        // 1. Predict - Linear motion simulation (Kalman approximation step)
        for (track in activeTracks) {
            // Apply estimated movement velocity vector
            track.boundingBox = RectF(
                track.boundingBox.left + track.velocityX,
                track.boundingBox.top + track.velocityY,
                track.boundingBox.right + track.velocityX,
                track.boundingBox.bottom + track.velocityY
            )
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
                // Kalman Correction step: update bounding box, calculate real-time movement velocity vectors
                val oldCenterY = (track.boundingBox.top + track.boundingBox.bottom) / 2f
                val oldCenterX = (track.boundingBox.left + track.boundingBox.right) / 2f
                val newCenterY = (bestDetection.boundingBox.top + bestDetection.boundingBox.bottom) / 2f
                val newCenterX = (bestDetection.boundingBox.left + bestDetection.boundingBox.right) / 2f

                // Smooth dampening coefficients (0.3 smoothing)
                track.velocityX = track.velocityX * 0.7f + (newCenterX - oldCenterX) * 0.3f
                track.velocityY = track.velocityY * 0.7f + (newCenterY - oldCenterY) * 0.3f

                track.boundingBox = bestDetection.boundingBox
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
            activeTracks.add(newTrack)
            Log.d(TAG, "Assigned new Track ID #${newTrack.id} to '${newTrack.className}' tag.")
        }

        // 4. Cleanup step: Prune tracks exceeding persistence threshold
        val iterator = activeTracks.iterator()
        while (iterator.hasNext()) {
            val track = iterator.next()
            if (track.inactiveFrames > maxPersistenceFrames) {
                Log.d(TAG, "Purged stale tracked target ID #${track.id} ('${track.className}').")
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
