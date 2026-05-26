package com.example.vision

import android.graphics.Bitmap
import android.media.Image
import android.media.ImageReader
import android.util.Log
import java.nio.ByteBuffer

class FrameProcessor(
    private val maxPoolSize: Int = 3
) {
    companion object {
        private const val TAG = "FrameProcessor"
    }

    // High performance memory management utilizing reusable bitmaps
    private val bitmapPool = ArrayList<Bitmap>(maxPoolSize)

    /**
     * Extracts pixel channels from ImageReader surface bytes into a recycled bitmap.
     */
    fun processImageReaderFrame(reader: ImageReader): Bitmap? {
        var image: Image? = null
        try {
            image = reader.acquireLatestImage() ?: return null
            val planes = image.planes
            val buffer = planes[0].buffer
            val pixelStride = planes[0].pixelStride
            val rowStride = planes[0].rowStride
            val rowPadding = rowStride - pixelStride * image.width

            // Recycle bitmap if available of matching size
            val width = image.width
            val height = image.height
            val bitmap = obtainBitmapFromPool(width, height) ?: Bitmap.createBitmap(
                width + rowPadding / pixelStride,
                height,
                Bitmap.Config.ARGB_8888
            )

            bitmap.copyPixelsFromBuffer(buffer)
            return bitmap
        } catch (e: Exception) {
            Log.e(TAG, "Graphics hardware memory reading mismatch error: ${e.message}")
            return null
        } finally {
            image?.close()
        }
    }

    @Synchronized
    private fun obtainBitmapFromPool(width: Int, height: Int): Bitmap? {
        for (i in bitmapPool.indices) {
            val bmp = bitmapPool[i]
            if (bmp.width == width && bmp.height == height) {
                bitmapPool.removeAt(i)
                return bmp
            }
        }
        return null
    }

    /**
     * Frees resources or re-adds canvas bitmaps back into recycled pool buffers.
     */
    @Synchronized
    fun recycleBitmap(bitmap: Bitmap) {
        if (bitmapPool.size < maxPoolSize && !bitmap.isRecycled) {
            bitmapPool.add(bitmap)
        } else {
            bitmap.recycle()
        }
    }

    /**
     * Completely cleans allocations.
     */
    @Synchronized
    fun clearPool() {
        bitmapPool.forEach { it.recycle() }
        bitmapPool.clear()
    }
}
