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
 * Returns coordinates normalized to the "upright" preview dimensions.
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
        
        // ML Kit handles rotation internally. 
        // Bounding boxes returned are relative to the "upright" image.
        val image = InputImage.fromMediaImage(mediaImage, rotation)

        val textTask = textRecognizer.process(image)
        val objectTask = objectDetector.process(image)

        Tasks.whenAllComplete(textTask, objectTask).addOnCompleteListener {
            val textBlocks = if (textTask.isSuccessful) {
                textTask.result?.textBlocks?.map { it.boundingBox ?: Rect() } ?: emptyList()
            } else emptyList()

            val objectBlocks = if (objectTask.isSuccessful) {
                objectTask.result?.map { it.boundingBox } ?: emptyList()
            } else emptyList()

            // Swapping dimensions if the sensor is rotated (e.g., 90/270 degrees)
            val isRotated = rotation == 90 || rotation == 270
            val uprightW = if (isRotated) imageProxy.height else imageProxy.width
            val uprightH = if (isRotated) imageProxy.width else imageProxy.height

            // Dimensions are now upright, ready for direct scaling in UI.
            // We pass 0 for rotation because ML Kit has already normalized coordinates to "upright" orientation.
            listener.onDetectionUpdate(objectBlocks, textBlocks, uprightW, uprightH, 0)
            imageProxy.close()
        }
    }
}
