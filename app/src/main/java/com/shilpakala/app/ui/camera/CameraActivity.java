package com.shilpakala.app.ui.camera;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.shilpakala.app.R;
import com.shilpakala.app.model.ProductInfo;
import com.shilpakala.app.ui.form.ProductFormActivity;
import com.shilpakala.app.ui.gallery.GalleryActivity;
import com.shilpakala.app.ui.preview.PreviewActivity;
import com.shilpakala.app.utils.PermissionUtils;
import com.shilpakala.app.utils.StorageUtils;

import java.io.File;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Camera screen (Step 2 of the workflow).
 */
public class CameraActivity extends AppCompatActivity {

    private static final String TAG = "CameraActivity";

    // ── Intent extras ──────────────────────────────────────────────────────
    public static final String EXTRA_PRODUCT_INFO  = ProductFormActivity.EXTRA_PRODUCT_INFO;
    public static final String EXTRA_IMAGE_PATH    = "extra_image_path";

    // ── CameraX ────────────────────────────────────────────────────────────
    private PreviewView                    previewView;
    private ImageCapture                   imageCapture;
    private Camera                         camera;
    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    private ExecutorService                cameraExecutor;

    // ── Camera state ───────────────────────────────────────────────────────
    private int  lensFacing     = CameraSelector.LENS_FACING_BACK;
    private int  flashMode      = ImageCapture.FLASH_MODE_OFF;
    private boolean isCapturing = false;   // guard against double-tap

    // ── Views ──────────────────────────────────────────────────────────────
    private CameraGuideOverlay guideOverlay;
    private Button             btnCapture;
    private ImageButton        btnBack, btnFlash, btnSwitchCamera, btnOpenGallery;
    private View               permissionOverlay;
    private View               btnGrantPermission;
    private TextView           tvProductNameInfo, tvWoodTypeInfo, tvPriceInfo;
    private CardView           productInfoStrip;

    // ── Data ───────────────────────────────────────────────────────────────
    private ProductInfo productInfo;

    // ─────────────────────────────────────────────────────────────────────
    // Lifecycle
    // ─────────────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Apply saved language preference
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String lang = prefs.getString("language", "en");
        updateLocale(this, lang);

        setContentView(R.layout.activity_camera);

        // Get product info passed from ProductFormActivity
        productInfo = (ProductInfo) getIntent().getSerializableExtra(EXTRA_PRODUCT_INFO);
        Log.d(TAG, "onCreate: received productInfo=" + productInfo);
        
        if (productInfo == null) {
            Toast.makeText(this, "Error: product info missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        cameraExecutor = Executors.newSingleThreadExecutor();

        bindViews();
        populateProductStrip();
        setupClickListeners();

        if (PermissionUtils.hasCameraPermission(this)) {
            startCamera();
        } else {
            showPermissionOverlay(true);
            PermissionUtils.requestCameraPermission(this);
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

    @Override
    protected void onResume() {
        super.onResume();
        guideOverlay.startAnimation();
    }

    @Override
    protected void onPause() {
        super.onPause();
        guideOverlay.stopAnimation();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
    }

    // ─────────────────────────────────────────────────────────────────────
    // View binding
    // ─────────────────────────────────────────────────────────────────────

    private void bindViews() {
        previewView      = findViewById(R.id.previewView);
        guideOverlay     = findViewById(R.id.guideOverlay);
        btnCapture       = findViewById(R.id.btnCapture);
        btnBack          = findViewById(R.id.btnBack);
        btnFlash         = findViewById(R.id.btnFlash);
        btnSwitchCamera  = findViewById(R.id.btnSwitchCamera);
        btnOpenGallery   = findViewById(R.id.btnOpenGallery);
        permissionOverlay= findViewById(R.id.permissionOverlay);
        btnGrantPermission = findViewById(R.id.btnGrantPermission);
        tvProductNameInfo= findViewById(R.id.tvProductNameInfo);
        tvWoodTypeInfo   = findViewById(R.id.tvWoodTypeInfo);
        tvPriceInfo      = findViewById(R.id.tvPriceInfo);
        productInfoStrip = findViewById(R.id.productInfoStrip);
    }

    /** Shows the product name/wood/price strip at the bottom so artisan can confirm. */
    private void populateProductStrip() {
        if (productInfo == null) return;
        tvProductNameInfo.setText(productInfo.getProductName());
        tvWoodTypeInfo.setText(productInfo.getWoodType());
        tvPriceInfo.setText("₹" + productInfo.getPrice());
    }

    // ─────────────────────────────────────────────────────────────────────
    // Click listeners
    // ─────────────────────────────────────────────────────────────────────

    private void setupClickListeners() {
        // Back / close camera
        btnBack.setOnClickListener(v -> finish());

        // Capture photo
        btnCapture.setOnClickListener(v -> {
            if (!isCapturing) {
                isCapturing = true;
                capturePhoto();
            }
        });

        // Toggle flash
        btnFlash.setOnClickListener(v -> toggleFlash());

        // Switch between front and back camera
        btnSwitchCamera.setOnClickListener(v -> switchCamera());

        // Open gallery shortcut
        btnOpenGallery.setOnClickListener(v -> {
            Intent intent = new Intent(CameraActivity.this, GalleryActivity.class);
            startActivity(intent);
        });

        // Grant permission button inside the overlay
        btnGrantPermission.setOnClickListener(v -> {
            if (PermissionUtils.shouldShowCameraRationale(this)) {
                PermissionUtils.requestCameraPermission(this);
            } else {
                // User permanently denied; send to settings
                showSettingsDialog();
            }
        });
    }

    // ─────────────────────────────────────────────────────────────────────
    // CameraX initialisation
    // ─────────────────────────────────────────────────────────────────────

    private void startCamera() {
        showPermissionOverlay(false);

        cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindCameraUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Camera provider error", e);
                Toast.makeText(this, "Failed to start camera", Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCameraUseCases(@NonNull ProcessCameraProvider cameraProvider) {
        // Unbind all before rebinding (needed on camera switch)
        cameraProvider.unbindAll();

        // Preview use case
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        // ImageCapture use case
        imageCapture = new ImageCapture.Builder()
                .setFlashMode(flashMode)
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build();

        // Select camera lens
        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build();

        try {
            camera = cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture);
        } catch (Exception e) {
            Log.e(TAG, "Use case binding failed", e);
            Toast.makeText(this, "Camera error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Capture photo
    // ─────────────────────────────────────────────────────────────────────

    private void capturePhoto() {
        if (imageCapture == null) {
            isCapturing = false;
            return;
        }

        // Create a temporary file for the raw image
        File photoFile;
        try {
            photoFile = StorageUtils.createTempImageFile(this);
        } catch (Exception e) {
            Log.e(TAG, "Cannot create temp file", e);
            Toast.makeText(this, "Storage error, cannot capture photo", Toast.LENGTH_SHORT).show();
            isCapturing = false;
            return;
        }

        ImageCapture.OutputFileOptions outputOptions =
                new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        // Visual feedback: briefly dim the preview
        previewView.setAlpha(0.4f);
        previewView.animate().alpha(1f).setDuration(300).start();

        imageCapture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {

                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
                        isCapturing = false;
                        Log.d(TAG, "Photo saved to temp: " + photoFile.getAbsolutePath());
                        openPreview(photoFile.getAbsolutePath());
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        isCapturing = false;
                        Log.e(TAG, "Capture failed", exception);
                        runOnUiThread(() ->
                            Toast.makeText(CameraActivity.this,
                                    "Capture failed: " + exception.getMessage(),
                                    Toast.LENGTH_SHORT).show()
                        );
                    }
                }
        );
    }

    // ─────────────────────────────────────────────────────────────────────
    // Flash toggle
    // ─────────────────────────────────────────────────────────────────────

    private void toggleFlash() {
        if (flashMode == ImageCapture.FLASH_MODE_OFF) {
            flashMode = ImageCapture.FLASH_MODE_ON;
            btnFlash.setImageResource(R.drawable.ic_flash_on);
            Toast.makeText(this, R.string.flash_on, Toast.LENGTH_SHORT).show();
        } else {
            flashMode = ImageCapture.FLASH_MODE_OFF;
            btnFlash.setImageResource(R.drawable.ic_flash_off);
            Toast.makeText(this, R.string.flash_off, Toast.LENGTH_SHORT).show();
        }
        if (imageCapture != null) {
            imageCapture.setFlashMode(flashMode);
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Switch camera lens
    // ─────────────────────────────────────────────────────────────────────

    private void switchCamera() {
        lensFacing = (lensFacing == CameraSelector.LENS_FACING_BACK)
                ? CameraSelector.LENS_FACING_FRONT
                : CameraSelector.LENS_FACING_BACK;

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindCameraUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Camera switch error", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    // ─────────────────────────────────────────────────────────────────────
    // Navigation to preview
    // ─────────────────────────────────────────────────────────────────────

    private void openPreview(String imagePath) {
        Log.d(TAG, "openPreview: path=" + imagePath + ", productInfo=" + productInfo);

        Intent intent = new Intent(this, PreviewActivity.class);
        intent.putExtra(PreviewActivity.EXTRA_IMAGE_PATH, imagePath);
        intent.putExtra(PreviewActivity.EXTRA_PRODUCT_INFO, productInfo);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // ─────────────────────────────────────────────────────────────────────
    // Permission overlay
    // ─────────────────────────────────────────────────────────────────────

    private void showPermissionOverlay(boolean show) {
        permissionOverlay.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void showSettingsDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.camera_permission_required)
                .setMessage(R.string.camera_permission_desc)
                .setPositiveButton("Open Settings", (d, w) -> PermissionUtils.openAppSettings(this))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ─────────────────────────────────────────────────────────────────────
    // Permission callback
    // ─────────────────────────────────────────────────────────────────────

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PermissionUtils.REQUEST_CAMERA_PERMISSION) {
            if (PermissionUtils.allGranted(grantResults)) {
                startCamera();
            } else {
                Toast.makeText(this,
                        "Camera permission is needed to take photos",
                        Toast.LENGTH_LONG).show();
                showPermissionOverlay(true);
            }
        }
    }
}
