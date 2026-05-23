package com.shilpakala.app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.Log;

import com.shilpakala.app.R;
import com.shilpakala.app.model.ProductInfo;

/**
 * Handles all image branding operations using Android's Bitmap and Canvas APIs.
 * Localized strings are used to support both English and Kannada.
 */
public class ImageBrandingUtils {

    private static final String TAG = "ImageBrandingUtils";

    // Brand colors
    private static final int COLOR_PRIMARY       = Color.parseColor("#B5450B");
    private static final int COLOR_PRIMARY_DARK  = Color.parseColor("#8B3209");
    private static final int COLOR_GOLD          = Color.parseColor("#FFC107");
    private static final int COLOR_GOLD_DARK     = Color.parseColor("#FF8F00");
    private static final int COLOR_WHITE         = Color.WHITE;
    private static final int COLOR_GREEN         = Color.parseColor("#2E7D32");
    private static final int COLOR_BLACK_SEMI    = Color.parseColor("#CC000000");

    public static Bitmap applyBranding(Bitmap source, ProductInfo productInfo, Context context) {
        if (source == null) return null;

        Bitmap branded = source.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas   = new Canvas(branded);

        int w = branded.getWidth();
        int h = branded.getHeight();
        float density = context.getResources().getDisplayMetrics().density;

        drawBorderFrame(canvas, w, h, density);
        drawTopBanner(canvas, w, density, context);
        drawBottomPanel(canvas, w, h, productInfo, density, context);
        drawPriceTag(canvas, w, h, productInfo, density, context);
        drawHeritageCornerBadge(canvas, w, density, context);

        return branded;
    }

    private static void drawBorderFrame(Canvas canvas, int w, int h, float dp) {
        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(COLOR_GOLD);
        borderPaint.setStrokeWidth(dp * 4f);
        canvas.drawRect(dp * 6, dp * 6, w - dp * 6, h - dp * 6, borderPaint);

        borderPaint.setColor(COLOR_PRIMARY);
        borderPaint.setStrokeWidth(dp * 1.5f);
        canvas.drawRect(dp * 11, dp * 11, w - dp * 11, h - dp * 11, borderPaint);

        Paint cornerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        cornerPaint.setColor(COLOR_GOLD);
        float cSize = dp * 12f;
        float margin = dp * 3f;
        canvas.drawRect(margin, margin, margin + cSize, margin + cSize, cornerPaint);
        canvas.drawRect(w - margin - cSize, margin, w - margin, margin + cSize, cornerPaint);
        canvas.drawRect(margin, h - margin - cSize, margin + cSize, h - margin, cornerPaint);
        canvas.drawRect(w - margin - cSize, h - margin - cSize, w - margin, h - margin, cornerPaint);
    }

    private static void drawTopBanner(Canvas canvas, int w, float dp, Context context) {
        float bannerH = dp * 56f;
        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        LinearGradient gradient = new LinearGradient(0, 0, w, bannerH,
                new int[]{COLOR_PRIMARY_DARK, COLOR_PRIMARY, COLOR_PRIMARY_DARK},
                null, Shader.TileMode.CLAMP);
        bgPaint.setShader(gradient);
        canvas.drawRect(0, 0, w, bannerH, bgPaint);

        Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(COLOR_GOLD);
        linePaint.setStrokeWidth(dp * 2f);
        canvas.drawLine(0, bannerH, w, bannerH, linePaint);

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(COLOR_WHITE);
        textPaint.setTextSize(dp * 16f);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(context.getString(R.string.brand_handmade_title), w / 2f, bannerH * 0.55f, textPaint);

        Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subPaint.setColor(COLOR_GOLD);
        subPaint.setTextSize(dp * 10f);
        subPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(context.getString(R.string.brand_heritage_subtitle), w / 2f, bannerH * 0.85f, subPaint);
    }

    private static void drawBottomPanel(Canvas canvas, int w, int h, ProductInfo info, float dp, Context context) {
        float panelH = dp * 110f;
        float panelTop = h - panelH;

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(COLOR_BLACK_SEMI);
        canvas.drawRect(0, panelTop, w, h, bgPaint);

        Paint namePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        namePaint.setColor(COLOR_WHITE);
        namePaint.setTextSize(dp * 22f);
        namePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText(info.getProductName(), dp * 20, panelTop + dp * 35, namePaint);

        Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setColor(COLOR_GOLD);
        labelPaint.setTextSize(dp * 13f);
        canvas.drawText(context.getString(R.string.brand_label_wood, info.getWoodType()), dp * 20, panelTop + dp * 60, labelPaint);

        labelPaint.setColor(Color.LTGRAY);
        canvas.drawText(context.getString(R.string.brand_label_artisan, info.getArtisanName()), dp * 20, panelTop + dp * 82, labelPaint);
    }

    private static void drawPriceTag(Canvas canvas, int w, int h, ProductInfo info, float dp, Context context) {
        float tagW = dp * 100f;
        float tagH = dp * 60f;
        float right = w - dp * 20;
        float bottom = h - dp * 30;
        RectF tagRect = new RectF(right - tagW, bottom - tagH, right, bottom);

        Paint tagPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tagPaint.setColor(COLOR_GOLD);
        canvas.drawRoundRect(tagRect, dp * 12, dp * 12, tagPaint);

        Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setColor(COLOR_PRIMARY_DARK);
        labelPaint.setTextSize(dp * 10f);
        labelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(context.getString(R.string.brand_label_price), tagRect.centerX(), tagRect.top + dp * 18, labelPaint);

        Paint pricePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pricePaint.setColor(Color.BLACK);
        pricePaint.setTextSize(dp * 22f);
        pricePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        pricePaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("₹" + info.getPrice(), tagRect.centerX(), tagRect.top + dp * 45, pricePaint);
    }

    private static void drawHeritageCornerBadge(Canvas canvas, int w, float dp, Context context) {
        float cx = w - dp * 50;
        float cy = dp * 100;
        float r = dp * 32;

        Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        badgePaint.setColor(COLOR_GREEN);
        canvas.drawCircle(cx, cy, r, badgePaint);

        Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setColor(COLOR_GOLD);
        ringPaint.setStrokeWidth(dp * 2f);
        canvas.drawCircle(cx, cy, r - dp * 2, ringPaint);

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(COLOR_WHITE);
        textPaint.setTextSize(dp * 12f);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(context.getString(R.string.brand_gi_tag), cx, cy - dp * 2, textPaint);

        textPaint.setTextSize(dp * 8f);
        textPaint.setColor(COLOR_GOLD);
        canvas.drawText(context.getString(R.string.brand_tagged), cx, cy + dp * 12, textPaint);
    }

    public static Bitmap scaleBitmap(Bitmap bitmap, int maxSize) {
        if (bitmap == null) return null;
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        if (w <= maxSize && h <= maxSize) return bitmap;
        float scale = Math.min((float) maxSize / w, (float) maxSize / h);
        return Bitmap.createScaledBitmap(bitmap, Math.round(w * scale), Math.round(h * scale), true);
    }

    public static Bitmap loadBitmap(String path, int maxPixels) {
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, options);
            int scale = 1;
            while (options.outWidth / scale > maxPixels || options.outHeight / scale > maxPixels) scale *= 2;
            options.inJustDecodeBounds = false;
            options.inSampleSize = scale;
            return BitmapFactory.decodeFile(path, options);
        } catch (Exception e) {
            return null;
        }
    }
}
