package com.shilpakala.app.ui.camera

import android.annotation.SuppressLint
import android.graphics.Rect
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.android.gms.tasks.Tasks

/**
 * Combined AI Analyzer for high-speed Object and Text detection.
 * It passes RAW sensor coordinates and rotation to the UI for precise mapping.
 */
class SmartAnalyzer(
    private val listener: DetectionListener
) : ImageAnalysis.Analyzer {

    interface DetectionListener {
        fun onDetectionUpdate(objects: List<Rect>, text: List<Rect>, width: Int, height: Int, rotation: Int)
    }

    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val objectDetector = ObjectDetection.getClient(
        ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
            .build()
    )

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image ?: run {
            imageProxy.close()
            return
        }
        val rotation = imageProxy.imageInfo.rotationDegrees
        
        // ML Kit detects objects relative to the RAW sensor coordinates.
        val image = InputImage.fromMediaImage(mediaImage, rotation)

        val textTask = textRecognizer.process(image)
        val objectTask = objectDetector.process(image)

        Tasks.whenAllComplete(textTask, objectTask).addOnCompleteListener {
            val textBlocks = textTask.result?.textBlocks?.map { it.boundingBox ?: Rect() } ?: emptyList()
            val objectBlocks = objectTask.result?.map { it.boundingBox } ?: emptyList()

            // Pass raw imageProxy dimensions (landscape) and rotation to the UI
            listener.onDetectionUpdate(objectBlocks, textBlocks, imageProxy.width, imageProxy.height, rotation)
            imageProxy.close()
        }
    }
}
