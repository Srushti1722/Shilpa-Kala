package com.shilpakala.app.utils;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Utility for AI-powered background removal using ML Kit Subject Segmentation.
 */
public class AIProcessorUtils {

    private static final String TAG = "AIProcessorUtils";
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface BackgroundRemovalCallback {
        void onSuccess(Bitmap result);
        void onFailure(String error);
    }

    /**
     * Removes the background from a bitmap using ML Kit's Subject Segmentation.
     * This version uses enableForegroundBitmap() which is more efficient and accurate
     * than manual mask processing.
     */
    public static void removeBackground(Bitmap bitmap, BackgroundRemovalCallback callback) {
        // enableForegroundBitmap() returns the subject on a transparent background directly.
        SubjectSegmenterOptions options = new SubjectSegmenterOptions.Builder()
                .enableForegroundBitmap()
                .build();
        
        SubjectSegmenter segmenter = SubjectSegmentation.getClient(options);
        InputImage image = InputImage.fromBitmap(bitmap, 0);

        segmenter.process(image)
                .addOnSuccessListener(result -> {
                    // This listener runs on the UI thread by default.
                    Bitmap foreground = result.getForegroundBitmap();
                    if (foreground != null) {
                        callback.onSuccess(foreground);
                    } else {
                        callback.onFailure("No subject detected");
                    }
                    // Closing the segmenter helps free up memory for the next operation
                    segmenter.close();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Subject segmentation failed", e);
                    callback.onFailure(e.getMessage());
                    segmenter.close();
                });
    }
}
