package com.shilpakala.app.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RealImageEnhancer @Inject constructor() : ImageEnhancer {

    override fun enhance(src: Bitmap): Bitmap? {
        val dest = Bitmap.createBitmap(src.width, src.height, src.config)
        val canvas = Canvas(dest)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val matrix = floatArrayOf(
            1.2f, 0f, 0f, 0f, 15f,
            0f, 1.2f, 0f, 0f, 15f,
            0f, 0f, 1.2f, 0f, 15f,
            0f, 0f, 0f, 1f, 0f
        )

        val colorMatrix = ColorMatrix(matrix)
        val saturationMatrix = ColorMatrix()
        saturationMatrix.setSaturation(1.15f)
        colorMatrix.postConcat(saturationMatrix)

        paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        canvas.drawBitmap(src, 0f, 0f, paint)

        return applySharpenOptimized(dest)
    }

    private fun applySharpenOptimized(src: Bitmap): Bitmap {
        val width = src.width
        val height = src.height
        val pixels = IntArray(width * height)
        val output = IntArray(width * height)

        src.getPixels(pixels, 0, width, 0, 0, width, height)
        System.arraycopy(pixels, 0, output, 0, pixels.size)

        for (y in 1 until height - 1) {
            val rowOffset = y * width
            for (x in 1 until width - 1) {
                val index = rowOffset + x

                val top = pixels[index - width]
                val left = pixels[index - 1]
                val center = pixels[index]
                val right = pixels[index + 1]
                val bottom = pixels[index + width]

                val r = (5 * ((center shr 16) and 0xFF)) - ((top shr 16) and 0xFF) - ((left shr 16) and 0xFF) - ((right shr 16) and 0xFF) - ((bottom shr 16) and 0xFF)
                val g = (5 * ((center shr 8) and 0xFF)) - ((top shr 8) and 0xFF) - ((left shr 8) and 0xFF) - ((right shr 8) and 0xFF) - ((bottom shr 8) and 0xFF)
                val b = (5 * (center and 0xFF)) - (top and 0xFF) - (left and 0xFF) - (right and 0xFF) - (bottom and 0xFF)

                output[index] = -0x1000000 or (clamp(r) shl 16) or (clamp(g) shl 8) or clamp(b)
            }
        }

        val dest = Bitmap.createBitmap(width, height, src.config)
        dest.setPixels(output, 0, width, 0, 0, width, height)
        return dest
    }

    private fun clamp(value: Int): Int {
        return if (value > 255) 255 else if (value < 0) 0 else value
    }
}
