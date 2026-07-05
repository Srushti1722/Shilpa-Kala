package com.shilpakala.app.ui.camera

import android.annotation.SuppressLint
import android.graphics.Rect
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions

class ObjectAnalyzer(
    private val onObjectDetected: (List<Rect>, Int, Int) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = ObjectDetectorOptions.Builder()
        .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
        .enableClassification() // Optional: if you want to know what it is
        .build()

    private val detector = ObjectDetection.getClient(options)

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val rotation = imageProxy.imageInfo.rotationDegrees
            val image = InputImage.fromMediaImage(mediaImage, rotation)

            detector.process(image)
                .addOnSuccessListener { detectedObjects ->
                    val blocks = detectedObjects.map { it.boundingBox }
                    // Pass detections back to UI. 
                    // Note: If rotation is 90/270, width and height are swapped in the upright image.
                    if (rotation == 90 || rotation == 270) {
                        onObjectDetected(blocks, imageProxy.height, imageProxy.width)
                    } else {
                        onObjectDetected(blocks, imageProxy.width, imageProxy.height)
                    }
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }
}
