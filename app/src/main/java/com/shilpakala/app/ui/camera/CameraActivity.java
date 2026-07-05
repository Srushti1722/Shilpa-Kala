package com.shilpakala.app.ui.camera;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Rect;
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
import androidx.camera.core.ImageAnalysis;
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
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Camera screen with Real-time AI Object and Text Detection.
 */
public class CameraActivity extends AppCompatActivity {

    private static final String TAG = "CameraActivity";

    public static final String EXTRA_PRODUCT_INFO  = ProductFormActivity.EXTRA_PRODUCT_INFO;
    public static final String EXTRA_IMAGE_PATH    = "extra_image_path";

    private PreviewView                    previewView;
    private ImageCapture                   imageCapture;
    private ImageAnalysis                  imageAnalysis;
    private Camera                         camera;
    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    private ExecutorService                cameraExecutor;

    private int  lensFacing     = CameraSelector.LENS_FACING_BACK;
    private int  flashMode      = ImageCapture.FLASH_MODE_OFF;
    private boolean isCapturing = false;

    private CameraGuideOverlay guideOverlay;
    private Button             btnCapture;
    private ImageButton        btnBack, btnFlash, btnSwitchCamera, btnOpenGallery;
    private View               permissionOverlay;
    private View               btnGrantPermission;
    private TextView           tvProductNameInfo, tvWoodTypeInfo, tvPriceInfo;
    private CardView           productInfoStrip;

    private ProductInfo productInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String lang = prefs.getString("language", "en");
        updateLocale(this, lang);

        setContentView(R.layout.activity_camera);

        productInfo = (ProductInfo) getIntent().getSerializableExtra(EXTRA_PRODUCT_INFO);
        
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

    private void populateProductStrip() {
        if (productInfo == null) return;
        tvProductNameInfo.setText(productInfo.getProductName());
        tvWoodTypeInfo.setText(productInfo.getWoodType());
        tvPriceInfo.setText("₹" + productInfo.getPrice());
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnCapture.setOnClickListener(v -> {
            if (!isCapturing) {
                isCapturing = true;
                capturePhoto();
            }
        });
        btnFlash.setOnClickListener(v -> toggleFlash());
        btnSwitchCamera.setOnClickListener(v -> switchCamera());
        btnOpenGallery.setOnClickListener(v -> {
            Intent intent = new Intent(CameraActivity.this, GalleryActivity.class);
            startActivity(intent);
        });
        btnGrantPermission.setOnClickListener(v -> {
            if (PermissionUtils.shouldShowCameraRationale(this)) {
                PermissionUtils.requestCameraPermission(this);
            } else {
                showSettingsDialog();
            }
        });
    }

    private void startCamera() {
        showPermissionOverlay(false);
        cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindCameraUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Camera provider error", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCameraUseCases(@NonNull ProcessCameraProvider cameraProvider) {
        cameraProvider.unbindAll();

        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        imageCapture = new ImageCapture.Builder()
                .setFlashMode(flashMode)
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build();

        // Use SmartAnalyzer for combined Object and Text detection
        imageAnalysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setTargetRotation(previewView.getDisplay().getRotation())
                .build();

        imageAnalysis.setAnalyzer(cameraExecutor, new SmartAnalyzer(new SmartAnalyzer.DetectionListener() {
            @Override
            public void onDetectionUpdate(@NonNull List<Rect> objects, @NonNull List<Rect> text, int width, int height, int rotation) {
                // Update overlay with detected bounding boxes and metadata
                runOnUiThread(() -> {
                    if (guideOverlay != null) {
                        guideOverlay.updateDetection(objects, text, width, height, rotation);
                    }
                });
            }
        }));

        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build();

        try {
            camera = cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture, imageAnalysis);
        } catch (Exception e) {
            Log.e(TAG, "Use case binding failed", e);
        }
    }

    private void capturePhoto() {
        if (imageCapture == null) {
            isCapturing = false;
            return;
        }

        File photoFile;
        try {
            photoFile = StorageUtils.createTempImageFile(this);
        } catch (Exception e) {
            isCapturing = false;
            return;
        }

        ImageCapture.OutputFileOptions outputOptions =
                new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        previewView.setAlpha(0.4f);
        previewView.animate().alpha(1f).setDuration(300).start();

        imageCapture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
                        isCapturing = false;
                        openPreview(photoFile.getAbsolutePath());
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        isCapturing = false;
                    }
                }
        );
    }

    private void toggleFlash() {
        if (flashMode == ImageCapture.FLASH_MODE_OFF) {
            flashMode = ImageCapture.FLASH_MODE_ON;
            btnFlash.setImageResource(R.drawable.ic_flash_on);
        } else {
            flashMode = ImageCapture.FLASH_MODE_OFF;
            btnFlash.setImageResource(R.drawable.ic_flash_off);
        }
        if (imageCapture != null) {
            imageCapture.setFlashMode(flashMode);
        }
    }

    private void switchCamera() {
        lensFacing = (lensFacing == CameraSelector.LENS_FACING_BACK)
                ? CameraSelector.LENS_FACING_FRONT
                : CameraSelector.LENS_FACING_BACK;
        startCamera();
    }

    private void openPreview(String imagePath) {
        Intent intent = new Intent(this, PreviewActivity.class);
        intent.putExtra(PreviewActivity.EXTRA_IMAGE_PATH, imagePath);
        intent.putExtra(PreviewActivity.EXTRA_PRODUCT_INFO, productInfo);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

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

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PermissionUtils.REQUEST_CAMERA_PERMISSION) {
            if (PermissionUtils.allGranted(grantResults)) {
                startCamera();
            } else {
                showPermissionOverlay(true);
            }
        }
    }
}
