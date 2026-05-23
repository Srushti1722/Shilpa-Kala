package com.shilpakala.app.ui.preview;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.FileProvider;

import com.shilpakala.app.R;
import com.shilpakala.app.model.ProductInfo;
import com.shilpakala.app.utils.AIImageEnhancer;
import com.shilpakala.app.utils.AIProcessorUtils;
import com.shilpakala.app.utils.ImageBrandingUtils;
import com.shilpakala.app.utils.StorageUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.ref.WeakReference;
import java.util.Locale;

public class PreviewActivity extends AppCompatActivity {

    private static final String TAG = "PreviewActivity";

    public static final String EXTRA_IMAGE_PATH   = "extra_image_path";
    public static final String EXTRA_PRODUCT_INFO = "extra_product_info";

    private ImageView   ivBrandedImage;
    private ProgressBar progressBar;
    private Button      btnSave, btnShare, btnRetake, btnAutoEnhance, btnRemoveBackground, btnAddBackground, btnRotate;
    private TextView    tvDetailProductName, tvDetailWoodType,
                        tvDetailArtisan, tvDetailPrice;
    private HorizontalScrollView backgroundSelector;
    private LinearLayout backgroundContainer;

    private ProductInfo productInfo;
    private String      rawImagePath;
    
    // State management
    private Bitmap      baseBitmap;               // The original scaled photo
    private Bitmap      transparentSubjectBitmap; // The product with transparent background
    private Bitmap      brandedBitmap;            // The final composite image shown to user
    
    private int         currentBackgroundResId = -1;
    private boolean     isBackgroundRemoved = false;
    private boolean     isProcessing = false;

    private final int[] backgroundResources = {
            R.drawable.pic1, R.drawable.pic2, R.drawable.pic3, R.drawable.pic4,
            R.drawable.pic5, R.drawable.pic6, R.drawable.pic7, R.drawable.pic8
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Apply saved language preference
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String lang = prefs.getString("language", "en");
        updateLocale(this, lang);

        setContentView(R.layout.activity_preview);

        Intent intent = getIntent();
        if (intent != null) {
            rawImagePath = intent.getStringExtra(EXTRA_IMAGE_PATH);
            productInfo  = (ProductInfo) intent.getSerializableExtra(EXTRA_PRODUCT_INFO);
        }

        setupToolbar();
        bindViews();
        
        if (productInfo != null) {
            populateDetailCard();
        }
        
        if (rawImagePath != null) {
            startInitialLoading();
        }
    }

    private void updateLocale(Context context, String languageCode) {
        Locale locale = new Locale(languageCode);
        Locale.setDefault(locale);
        Resources resources = context.getResources();
        Configuration config = resources.getConfiguration();
        config.setLocale(locale);
        resources.updateConfiguration(config, resources.getDisplayMetrics());
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.preview_title);
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void bindViews() {
        ivBrandedImage       = findViewById(R.id.ivBrandedImage);
        progressBar          = findViewById(R.id.progressBar);
        btnSave              = findViewById(R.id.btnSave);
        btnShare             = findViewById(R.id.btnShare);
        btnRetake            = findViewById(R.id.btnRetake);
        btnAutoEnhance       = findViewById(R.id.btnAutoEnhance);
        btnRemoveBackground  = findViewById(R.id.btnRemoveBackground);
        btnAddBackground     = findViewById(R.id.btnAddBackground);
        btnRotate            = findViewById(R.id.btnRotate);
        backgroundSelector   = findViewById(R.id.backgroundSelector);
        backgroundContainer  = findViewById(R.id.backgroundContainer);
        tvDetailProductName  = findViewById(R.id.tvDetailProductName);
        tvDetailWoodType     = findViewById(R.id.tvDetailWoodType);
        tvDetailArtisan      = findViewById(R.id.tvDetailArtisan);
        tvDetailPrice        = findViewById(R.id.tvDetailPrice);

        setButtonsEnabled(false);

        btnAutoEnhance.setOnClickListener(v -> applyEnhancement());
        btnRemoveBackground.setOnClickListener(v -> toggleBackgroundRemoval());
        btnRotate.setOnClickListener(v -> rotateImage());
        
        btnSave.setOnClickListener(v -> saveImageToGallery());
        btnShare.setOnClickListener(v -> shareImage());
        btnRetake.setOnClickListener(v -> onBackPressed());

        // Setup background selector with center-cropped thumbnails
        float density = getResources().getDisplayMetrics().density;
        int thumbSize = (int) (80 * density);
        for (int resId : backgroundResources) {
            ImageView iv = new ImageView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(thumbSize, thumbSize);
            params.setMargins((int)(8*density), (int)(8*density), (int)(8*density), (int)(8*density));
            iv.setLayoutParams(params);
            iv.setImageResource(resId);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setPadding(4, 4, 4, 4);
            iv.setBackgroundResource(R.drawable.bg_icon_button);
            iv.setOnClickListener(v -> selectBackground(resId));
            backgroundContainer.addView(iv);
        }

        btnAddBackground.setOnClickListener(v -> {
            backgroundSelector.setVisibility(backgroundSelector.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
        });
    }

    private void rotateImage() {
        if (baseBitmap == null) return;
        
        Matrix matrix = new Matrix();
        matrix.postRotate(90);
        baseBitmap = Bitmap.createBitmap(baseBitmap, 0, 0, baseBitmap.getWidth(), baseBitmap.getHeight(), matrix, true);
        
        if (transparentSubjectBitmap != null) {
            transparentSubjectBitmap = Bitmap.createBitmap(transparentSubjectBitmap, 0, 0, transparentSubjectBitmap.getWidth(), transparentSubjectBitmap.getHeight(), matrix, true);
        }
        
        updatePreview();
    }

    private void toggleBackgroundRemoval() {
        if (isProcessing) return;
        
        if (isBackgroundRemoved) {
            isBackgroundRemoved = false;
            currentBackgroundResId = -1;
            updatePreview();
        } else {
            if (transparentSubjectBitmap != null) {
                isBackgroundRemoved = true;
                updatePreview();
            } else {
                performBackgroundRemoval(() -> {
                    isBackgroundRemoved = true;
                    updatePreview();
                });
            }
        }
    }

    private void selectBackground(int resId) {
        if (isProcessing) return;
        currentBackgroundResId = resId;
        if (transparentSubjectBitmap != null) {
            isBackgroundRemoved = true;
            updatePreview();
        } else {
            performBackgroundRemoval(() -> {
                isBackgroundRemoved = true;
                updatePreview();
            });
        }
    }

    private void performBackgroundRemoval(Runnable onComplete) {
        if (baseBitmap == null) return;
        isProcessing = true;
        progressBar.setVisibility(View.VISIBLE);
        setButtonsEnabled(false);
        
        AIProcessorUtils.removeBackground(baseBitmap, new AIProcessorUtils.BackgroundRemovalCallback() {
            @Override
            public void onSuccess(Bitmap result) {
                transparentSubjectBitmap = result;
                runOnUiThread(() -> {
                    isProcessing = false;
                    if (onComplete != null) onComplete.run();
                });
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> {
                    isProcessing = false;
                    progressBar.setVisibility(View.GONE);
                    setButtonsEnabled(true);
                    String msg = getString(R.string.msg_detection_failed, error);
                    Toast.makeText(PreviewActivity.this, msg, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void updatePreview() {
        if (baseBitmap == null) return;
        progressBar.setVisibility(View.VISIBLE);
        setButtonsEnabled(false);

        new Thread(() -> {
            Bitmap combined;
            if (isBackgroundRemoved && transparentSubjectBitmap != null) {
                if (currentBackgroundResId != -1) {
                    Bitmap bg = BitmapFactory.decodeResource(getResources(), currentBackgroundResId);
                    combined = mergeBackgroundWithCenterCrop(transparentSubjectBitmap, bg);
                } else {
                    combined = transparentSubjectBitmap.copy(Bitmap.Config.ARGB_8888, true);
                }
            } else {
                combined = baseBitmap.copy(Bitmap.Config.ARGB_8888, true);
            }

            // Always re-apply branding on the latest background state
            Bitmap finalImage = ImageBrandingUtils.applyBranding(combined, productInfo, this);

            runOnUiThread(() -> {
                brandedBitmap = finalImage;
                ivBrandedImage.setImageBitmap(brandedBitmap);
                progressBar.setVisibility(View.GONE);
                setButtonsEnabled(true);
                backgroundSelector.setVisibility(View.GONE);
                btnRemoveBackground.setText(isBackgroundRemoved ? 
                        getString(R.string.btn_show_original) : getString(R.string.btn_remove_bg));
            });
        }).start();
    }

    private Bitmap mergeBackgroundWithCenterCrop(Bitmap product, Bitmap background) {
        Bitmap finalImage = Bitmap.createBitmap(product.getWidth(), product.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(finalImage);
        
        float scale;
        float dx = 0, dy = 0;
        float productRatio = (float) product.getWidth() / product.getHeight();
        float bgRatio = (float) background.getWidth() / background.getHeight();

        if (bgRatio > productRatio) {
            scale = (float) product.getHeight() / background.getHeight();
            dx = (product.getWidth() - background.getWidth() * scale) * 0.5f;
        } else {
            scale = (float) product.getWidth() / background.getWidth();
            dy = (product.getHeight() - background.getHeight() * scale) * 0.5f;
        }

        Matrix matrix = new Matrix();
        matrix.setScale(scale, scale);
        matrix.postTranslate(dx, dy);
        
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        canvas.drawBitmap(background, matrix, paint);
        canvas.drawBitmap(product, 0, 0, null);
        
        return finalImage;
    }

    private void applyEnhancement() {
        if (brandedBitmap == null || isProcessing) return;
        progressBar.setVisibility(View.VISIBLE);
        new Thread(() -> {
            brandedBitmap = AIImageEnhancer.enhance(brandedBitmap);
            runOnUiThread(() -> {
                ivBrandedImage.setImageBitmap(brandedBitmap);
                progressBar.setVisibility(View.GONE);
            });
        }).start();
    }

    private void startInitialLoading() {
        progressBar.setVisibility(View.VISIBLE);
        new InitialLoadTask(this).execute(rawImagePath);
    }

    private static class InitialLoadTask extends AsyncTask<String, Void, Bitmap> {
        private final WeakReference<PreviewActivity> activityRef;
        InitialLoadTask(PreviewActivity activity) { this.activityRef = new WeakReference<>(activity); }

        @Override
        protected Bitmap doInBackground(String... paths) {
            PreviewActivity activity = activityRef.get();
            if (activity == null) return null;
            Bitmap raw = ImageBrandingUtils.loadBitmap(paths[0], 2048);
            return ImageBrandingUtils.scaleBitmap(raw, 1920);
        }

        @Override
        protected void onPostExecute(Bitmap result) {
            PreviewActivity activity = activityRef.get();
            if (activity == null || result == null) return;
            activity.baseBitmap = result;
            activity.updatePreview();
        }
    }

    private void saveImageToGallery() {
        if (brandedBitmap == null) return;
        File savedFile = StorageUtils.saveBrandedImage(this, brandedBitmap, productInfo.getProductName());
        if (savedFile != null) {
            Toast.makeText(this, R.string.msg_saved, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, R.string.msg_save_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void shareImage() {
        if (brandedBitmap == null) return;
        try {
            File cachePath = new File(getCacheDir(), "images");
            cachePath.mkdirs();
            File file = new File(cachePath, "shilpakala_export.jpg");
            FileOutputStream stream = new FileOutputStream(file);
            brandedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream);
            stream.close();

            Uri contentUri = FileProvider.getUriForFile(this, getPackageName() + ".provider", file);
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("image/jpeg");
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Share your craft via"));
        } catch (Exception e) {
            Toast.makeText(this, "Error sharing: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void populateDetailCard() {
        tvDetailProductName.setText(productInfo.getProductName());
        tvDetailWoodType.setText(productInfo.getWoodType());
        tvDetailArtisan.setText(productInfo.getArtisanName());
        tvDetailPrice.setText("₹ " + productInfo.getPrice());
    }

    private void setButtonsEnabled(boolean enabled) {
        btnSave.setEnabled(enabled);
        btnShare.setEnabled(enabled);
        btnRetake.setEnabled(enabled);
        btnAutoEnhance.setEnabled(enabled);
        btnRemoveBackground.setEnabled(enabled);
        btnAddBackground.setEnabled(enabled);
        btnRotate.setEnabled(enabled);
    }
}
