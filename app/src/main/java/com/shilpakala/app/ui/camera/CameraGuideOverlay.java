package com.shilpakala.app.ui.camera;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

/**
 * Custom View drawn on top of the CameraX PreviewView.
 *
 * Renders:
 *  - A semi-transparent dark overlay covering the area outside the guide frame
 *  - A golden guide rectangle with rounded corners (the "frame" artisan aligns product to)
 *  - Animated corner "L-shape" accents
 *  - A subtle pulsing animation on the border to draw attention
 *
 * The guide frame is centred horizontally and sits in the upper-middle of the screen.
 */
public class CameraGuideOverlay extends View {

    // ── Colours ────────────────────────────────────────────────────────────
    private static final int COLOR_OVERLAY      = Color.parseColor("#88000000"); // dim surround
    private static final int COLOR_GUIDE_BORDER = Color.parseColor("#FFE082");   // golden frame
    private static final int COLOR_CORNER       = Color.parseColor("#FFC107");   // bright corner
    private static final int COLOR_TRANSPARENT  = Color.TRANSPARENT;

    // ── Geometry (set in onSizeChanged) ───────────────────────────────────
    private RectF guideRect = new RectF();   // The clear "window" rectangle
    private float cornerLen;                 // Length of each corner arm
    private float cornerRadius = 20f;        // dp, set in init

    // ── Paints ────────────────────────────────────────────────────────────
    private final Paint overlayPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clearPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cornerPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);

    // ── Animation ─────────────────────────────────────────────────────────
    private float pulseAlpha = 1.0f;    // border alpha oscillates between 0.6 and 1.0
    private ValueAnimator pulseAnimator;

    // ─────────────────────────────────────────────────────────────────────
    // Constructors
    // ─────────────────────────────────────────────────────────────────────

    public CameraGuideOverlay(Context context) {
        super(context);
        init(context);
    }

    public CameraGuideOverlay(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public CameraGuideOverlay(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    // ─────────────────────────────────────────────────────────────────────
    // Initialisation
    // ─────────────────────────────────────────────────────────────────────

    private void init(Context context) {
        float dp = context.getResources().getDisplayMetrics().density;
        cornerRadius = dp * 16f;
        cornerLen    = dp * 40f;

        // Make this view render into its own layer so Porter-Duff CLEAR works
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        // Overlay paint: covers everything OUTSIDE the guide rect
        overlayPaint.setColor(COLOR_OVERLAY);
        overlayPaint.setStyle(Paint.Style.FILL);

        // Clear paint: punches a transparent hole for the guide rect
        clearPaint.setColor(COLOR_TRANSPARENT);
        clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));

        // Border: golden rounded rect
        borderPaint.setColor(COLOR_GUIDE_BORDER);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp * 2.5f);

        // Corner accents: thicker, brighter gold
        cornerPaint.setColor(COLOR_CORNER);
        cornerPaint.setStyle(Paint.Style.STROKE);
        cornerPaint.setStrokeWidth(dp * 4.5f);
        cornerPaint.setStrokeCap(Paint.Cap.ROUND);

        startPulseAnimation();
    }

    // ─────────────────────────────────────────────────────────────────────
    // Size change – compute guide rect
    // ─────────────────────────────────────────────────────────────────────

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);

        // Guide frame: 85% of width, square-ish, vertically centred slightly above mid
        float guideWidth  = w * 0.85f;
        float guideHeight = guideWidth * 1.05f;  // slightly taller than wide

        float left   = (w - guideWidth)  / 2f;
        float top    = (h - guideHeight) / 2f - h * 0.04f; // shift slightly up
        float right  = left + guideWidth;
        float bottom = top  + guideHeight;

        guideRect.set(left, top, right, bottom);
    }

    // ─────────────────────────────────────────────────────────────────────
    // Drawing
    // ─────────────────────────────────────────────────────────────────────

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth();
        int h = getHeight();

        // 1. Fill entire view with the dark overlay
        canvas.drawRect(0, 0, w, h, overlayPaint);

        // 2. Punch a clear rectangle (the guide window)
        canvas.drawRoundRect(guideRect, cornerRadius, cornerRadius, clearPaint);

        // 3. Draw the golden border on top of the guide rect
        borderPaint.setAlpha((int) (255 * pulseAlpha));
        canvas.drawRoundRect(guideRect, cornerRadius, cornerRadius, borderPaint);

        // 4. Draw corner "L" arms (always fully opaque for visibility)
        cornerPaint.setAlpha(255);
        drawCorners(canvas);
    }

    /**
     * Draws the four "L-shape" corner accents just inside the guide rectangle.
     */
    private void drawCorners(Canvas canvas) {
        float l = guideRect.left;
        float t = guideRect.top;
        float r = guideRect.right;
        float b = guideRect.bottom;
        float cLen = cornerLen;
        float r2   = cornerRadius * 0.6f; // tighter inner radius at corner joints

        // ── Top-left ──
        canvas.drawLine(l, t + cLen, l, t + r2, cornerPaint);  // vertical
        canvas.drawLine(l + r2, t, l + cLen, t, cornerPaint);  // horizontal

        // ── Top-right ──
        canvas.drawLine(r, t + cLen, r, t + r2, cornerPaint);
        canvas.drawLine(r - r2, t, r - cLen, t, cornerPaint);

        // ── Bottom-left ──
        canvas.drawLine(l, b - cLen, l, b - r2, cornerPaint);
        canvas.drawLine(l + r2, b, l + cLen, b, cornerPaint);

        // ── Bottom-right ──
        canvas.drawLine(r, b - cLen, r, b - r2, cornerPaint);
        canvas.drawLine(r - r2, b, r - cLen, b, cornerPaint);
    }

    // ─────────────────────────────────────────────────────────────────────
    // Pulse animation
    // ─────────────────────────────────────────────────────────────────────

    private void startPulseAnimation() {
        pulseAnimator = ValueAnimator.ofFloat(0.55f, 1.0f);
        pulseAnimator.setDuration(1200);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseAnimator.addUpdateListener(animator -> {
            pulseAlpha = (float) animator.getAnimatedValue();
            invalidate();
        });
        pulseAnimator.start();
    }

    /** Stop the animation to save battery when the view is not visible. */
    public void stopAnimation() {
        if (pulseAnimator != null && pulseAnimator.isRunning()) {
            pulseAnimator.cancel();
        }
    }

    /** Resume the pulse animation. */
    public void startAnimation() {
        if (pulseAnimator != null && !pulseAnimator.isRunning()) {
            pulseAnimator.start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopAnimation();
    }

    /**
     * Exposes the guide rectangle so CameraActivity can use it for cropping hints.
     */
    public RectF getGuideRect() {
        return guideRect;
    }
}
