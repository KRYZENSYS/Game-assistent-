package com.example.vision

import android.graphics.Bitmap
import java.nio.ByteBuffer
import java.nio.ByteOrder

object TensorUtils {
    /**
     * Prepares standard float ByteBuffer for YOLO-tiny models (size * size * 3 * 4 bytes).
     */
    fun convertBitmapToByteBuffer(bitmap: Bitmap, size: Int): ByteBuffer {
        val byteBuffer = ByteBuffer.allocateDirect(4 * size * size * 3)
        byteBuffer.order(ByteOrder.nativeOrder())
        val intValues = IntArray(size * size)
        bitmap.getPixels(intValues, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        
        var pixel = 0
        for (i in 0 until size) {
            for (j in 0 until size) {
                val value = intValues[pixel++]
                // Normalize float channels to 0.0 - 1.0
                byteBuffer.putFloat(((value shr 16 and 0xFF) / 255.0f))
                byteBuffer.putFloat(((value shr 8 and 0xFF) / 255.0f))
                byteBuffer.putFloat(((value and 0xFF) / 255.0f))
            }
        }
        return byteBuffer
    }

    /**
     * Quantizes bitmap data to INT8 range (-128 to 127) for optimized models, minimizing energy draw.
     */
    fun convertBitmapToQuantizedBuffer(bitmap: Bitmap, size: Int, scale: Float = 0.0039f, zeroPoint: Int = -128): ByteBuffer {
        val byteBuffer = ByteBuffer.allocateDirect(size * size * 3)
        byteBuffer.order(ByteOrder.nativeOrder())
        val intValues = IntArray(size * size)
        bitmap.getPixels(intValues, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        
        var pixel = 0
        for (i in 0 until size) {
            for (j in 0 until size) {
                val value = intValues[pixel++]
                val r = (value shr 16 and 0xFF) / 255.0f
                val g = (value shr 8 and 0xFF) / 255.0f
                val b = (value and 0xFF) / 255.0f
                
                // Scale and offset quantization
                val qR = ((r / scale) + zeroPoint).toInt().coerceIn(-128, 127).toByte()
                val qG = ((g / scale) + zeroPoint).toInt().coerceIn(-128, 127).toByte()
                val qB = ((b / scale) + zeroPoint).toInt().coerceIn(-128, 127).toByte()
                
                byteBuffer.put(qR)
                byteBuffer.put(qG)
                byteBuffer.put(qB)
            }
        }
        return byteBuffer
    }
}
