package com.shilpakala.app.utils

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.tasks.await

/**
 * Kotlin-specific utility for AI-powered background removal.
 * Renamed to AIProcessorUtilsKt to avoid collision with AIProcessorUtils.java
 */
object AIProcessorUtilsKt {

    suspend fun removeBackground(bitmap: Bitmap): Bitmap? {
        val options = SubjectSegmenterOptions.Builder()
            .enableForegroundBitmap()
            .build()
        
        val segmenter = SubjectSegmentation.getClient(options)
        val image = InputImage.fromBitmap(bitmap, 0)

        return try {
            // Converts the Task to a Suspend function
            val result = segmenter.process(image).await()
            result.foregroundBitmap
        } catch (e: Exception) {
            null
        } finally {
            segmenter.close()
        }
    }
}
