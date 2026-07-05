package com.shilpakala.app.ui.camera;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom View for real-time AI guidance.
 * Projected coordinates ensure boxes "stick" to physical objects.
 */
public class CameraGuideOverlay extends View {

    private static final int COLOR_OVERLAY      = Color.parseColor("#88000000");
    private static final int COLOR_GUIDE_BORDER = Color.parseColor("#FFE082");
    private static final int COLOR_CORNER       = Color.parseColor("#FFC107");
    private static final int COLOR_PRODUCT_BOX  = Color.parseColor("#4CAF50"); // Green
    private static final int COLOR_TEXT_BOX     = Color.parseColor("#2196F3"); // Blue

    private RectF guideRect = new RectF();
    private float cornerLen;
    private float cornerRadius = 20f;

    private final Paint overlayPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clearPaint      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cornerPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint productBoxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textBoxPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float pulseAlpha = 1.0f;
    private ValueAnimator pulseAnimator;

    private List<Rect> detectedObjects = new ArrayList<>();
    private List<Rect> detectedText = new ArrayList<>();
    private int imgW, imgH, rotation;

    public CameraGuideOverlay(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        float dp = context.getResources().getDisplayMetrics().density;
        cornerRadius = dp * 16f;
        cornerLen    = dp * 40f;

        setLayerType(LAYER_TYPE_SOFTWARE, null);
        overlayPaint.setColor(COLOR_OVERLAY);
        clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        
        borderPaint.setColor(COLOR_GUIDE_BORDER);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp * 2.5f);

        cornerPaint.setColor(COLOR_CORNER);
        cornerPaint.setStyle(Paint.Style.STROKE);
        cornerPaint.setStrokeWidth(dp * 4.5f);
        cornerPaint.setStrokeCap(Paint.Cap.ROUND);

        productBoxPaint.setColor(COLOR_PRODUCT_BOX);
        productBoxPaint.setStyle(Paint.Style.STROKE);
        productBoxPaint.setStrokeWidth(dp * 3f);

        textBoxPaint.setColor(COLOR_TEXT_BOX);
        textBoxPaint.setStyle(Paint.Style.STROKE);
        textBoxPaint.setStrokeWidth(dp * 2f);

        startPulseAnimation();
    }

    public void updateDetection(List<Rect> objects, List<Rect> text, int w, int h, int rot) {
        this.detectedObjects = objects;
        this.detectedText = text;
        this.imgW = w;
        this.imgH = h;
        this.rotation = rot;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float gW = w * 0.85f;
        float gH = gW * 1.05f;
        guideRect.set((w - gW)/2f, (h - gH)/2f - h * 0.04f, (w + gW)/2f, (h + gH)/2f - h * 0.04f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawRect(0, 0, getWidth(), getHeight(), overlayPaint);
        canvas.drawRoundRect(guideRect, cornerRadius, cornerRadius, clearPaint);

        if (imgW > 0) {
            Matrix matrix = calculateMappingMatrix();
            drawBoxes(canvas, detectedObjects, productBoxPaint, matrix);
            drawBoxes(canvas, detectedText, textBoxPaint, matrix);
        }

        borderPaint.setAlpha((int) (255 * pulseAlpha));
        canvas.drawRoundRect(guideRect, cornerRadius, cornerRadius, borderPaint);
        drawCorners(canvas);
    }

    /**
     * Creates a transformation matrix to map sensor-space coordinates to UI-view coordinates.
     */
    private Matrix calculateMappingMatrix() {
        Matrix matrix = new Matrix();
        float viewW = getWidth();
        float viewH = getHeight();

        // 1. Move sensor center to origin for rotation
        matrix.postTranslate(-imgW / 2f, -imgH / 2f);
        
        // 2. Rotate to match view orientation (usually 90deg for portrait)
        matrix.postRotate(rotation);
        
        // 3. Move back to center of rotated space
        boolean flipped = rotation == 90 || rotation == 270;
        float rotatedW = flipped ? imgH : imgW;
        float rotatedH = flipped ? imgW : imgH;
        matrix.postTranslate(rotatedW / 2f, rotatedH / 2f);
        
        // 4. Scale to match View size (FillCenter logic)
        float scale = Math.max(viewW / rotatedW, viewH / rotatedH);
        matrix.postScale(scale, scale);
        
        // 5. Center in the View (offset for cropping)
        float offsetX = (viewW - rotatedW * scale) / 2f;
        float offsetY = (viewH - rotatedH * scale) / 2f;
        matrix.postTranslate(offsetX, offsetY);
        
        return matrix;
    }

    private void drawBoxes(Canvas canvas, List<Rect> boxes, Paint paint, Matrix matrix) {
        if (boxes == null) return;
        for (Rect r : boxes) {
            RectF rectF = new RectF(r);
            matrix.mapRect(rectF); // Transform sensor Rect to View Rect
            canvas.drawRect(rectF, paint);
        }
    }

    private void drawCorners(Canvas canvas) {
        float l = guideRect.left, t = guideRect.top, r = guideRect.right, b = guideRect.bottom;
        float c = cornerLen, r2 = cornerRadius * 0.6f;
        canvas.drawLine(l, t + c, l, t + r2, cornerPaint);
        canvas.drawLine(l + r2, t, l + c, t, cornerPaint);
        canvas.drawLine(r, t + c, r, t + r2, cornerPaint);
        canvas.drawLine(r - r2, t, r - c, t, cornerPaint);
        canvas.drawLine(l, b - c, l, b - r2, cornerPaint);
        canvas.drawLine(l + r2, b, l + c, b, cornerPaint);
        canvas.drawLine(r, b - c, r, b - r2, cornerPaint);
        canvas.drawLine(r - r2, b, r - c, b, cornerPaint);
    }

    private void startPulseAnimation() {
        pulseAnimator = ValueAnimator.ofFloat(0.6f, 1.0f);
        pulseAnimator.setDuration(1200);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.addUpdateListener(a -> { pulseAlpha = (float) a.getAnimatedValue(); invalidate(); });
        pulseAnimator.start();
    }

    public void startAnimation() { if (pulseAnimator != null) pulseAnimator.start(); }
    public void stopAnimation() { if (pulseAnimator != null) pulseAnimator.cancel(); }
}
