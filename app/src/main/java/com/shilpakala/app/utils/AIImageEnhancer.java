package com.shilpakala.app.utils;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;

/**
 * Utility for enhancing product images using Android's Canvas/Paint APIs.
 * Applies sharpening, contrast adjustment, and color correction.
 */
public class AIImageEnhancer {

    /**
     * Enhances the image by applying contrast, brightness, and sharpness.
     */
    public static Bitmap enhance(Bitmap src) {
        Bitmap dest = Bitmap.createBitmap(src.getWidth(), src.getHeight(), src.getConfig());
        Canvas canvas = new Canvas(dest);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 1. Contrast & Brightness Enhancement
        // Matrix values: [R,G,B,A,Offset]
        // Increase contrast to 1.2x (1.2 multiplier)
        // Increase brightness by +15 units
        float[] matrix = {
            1.2f, 0, 0, 0, 15,
            0, 1.2f, 0, 0, 15,
            0, 0, 1.2f, 0, 15,
            0, 0, 0, 1, 0
        };
        
        ColorMatrix colorMatrix = new ColorMatrix(matrix);
        // Add saturation for more premium product appeal
        ColorMatrix saturationMatrix = new ColorMatrix();
        saturationMatrix.setSaturation(1.15f);
        colorMatrix.postConcat(saturationMatrix);

        paint.setColorFilter(new ColorMatrixColorFilter(colorMatrix));
        canvas.drawBitmap(src, 0, 0, paint);

        // 2. Sharpening Filter
        // Applies a convolution kernel to enhance edges
        return applySharpen(dest);
    }

    private static Bitmap applySharpen(Bitmap src) {
        // A standard 3x3 sharpening kernel
        float[] kernel = {
             0, -1,  0,
            -1,  5, -1,
             0, -1,  0
        };

        // Note: For production-grade sharpening on large Bitmaps, 
        // we use a ColorMatrix or a simple convolution pass.
        // This is a direct pixel-level sharpener.
        Bitmap dest = Bitmap.createBitmap(src.getWidth(), src.getHeight(), src.getConfig());
        
        // Simple manual convolution pass for sharpening
        for (int y = 1; y < src.getHeight() - 1; y++) {
            for (int x = 1; x < src.getWidth() - 1; x++) {
                int p1 = src.getPixel(x, y - 1);
                int p2 = src.getPixel(x - 1, y);
                int p3 = src.getPixel(x, y);
                int p4 = src.getPixel(x + 1, y);
                int p5 = src.getPixel(x, y + 1);

                int r = (int) (5 * Color.red(p3) - Color.red(p1) - Color.red(p2) - Color.red(p4) - Color.red(p5));
                int g = (int) (5 * Color.green(p3) - Color.green(p1) - Color.green(p2) - Color.green(p4) - Color.green(p5));
                int b = (int) (5 * Color.blue(p3) - Color.blue(p1) - Color.blue(p2) - Color.blue(p4) - Color.blue(p5));

                dest.setPixel(x, y, Color.rgb(clamp(r), clamp(g), clamp(b)));
            }
        }
        return dest;
    }

    private static int clamp(int val) {
        return Math.max(0, Math.min(255, val));
    }
}
