package com.shilpakala.app.ui.form;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.shilpakala.app.R;
import com.shilpakala.app.model.ProductInfo;
import com.shilpakala.app.ui.camera.CameraActivity;

import java.util.Locale;

public class ProductFormActivity extends AppCompatActivity {

    private static final String TAG = "ProductFormActivity";
    private static final String PREFS_NAME = "UserPrefs";
    private static final String KEY_ARTISAN_NAME = "artisan_name";
    public static final String EXTRA_PRODUCT_INFO = "extra_product_info";

    private TextInputLayout   tilProductName, tilWoodType, tilPrice, tilArtisanName;
    private TextInputEditText etProductName, etWoodType, etPrice, etArtisanName;
    private Button            btnNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Apply saved language preference
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String lang = prefs.getString("language", "en");
        updateLocale(this, lang);

        setContentView(R.layout.activity_product_form);

        setupToolbar();
        bindViews();
        loadSavedData();
        setupListeners();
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
            getSupportActionBar().setTitle(R.string.form_title);
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void bindViews() {
        tilProductName  = findViewById(R.id.tilProductName);
        tilWoodType     = findViewById(R.id.tilWoodType);
        tilPrice        = findViewById(R.id.tilPrice);
        tilArtisanName  = findViewById(R.id.tilArtisanName);

        etProductName   = findViewById(R.id.etProductName);
        etWoodType      = findViewById(R.id.etWoodType);
        etPrice         = findViewById(R.id.etPrice);
        etArtisanName   = findViewById(R.id.etArtisanName);

        btnNext         = findViewById(R.id.btnNext);
    }

    private void loadSavedData() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String savedArtisan = prefs.getString(KEY_ARTISAN_NAME, "");
        if (!TextUtils.isEmpty(savedArtisan)) {
            etArtisanName.setText(savedArtisan);
        }
    }

    private void setupListeners() {
        btnNext.setOnClickListener(v -> {
            hideKeyboard();
            if (validateForm()) {
                saveData();
                openCamera();
            }
        });
    }

    private void saveData() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_ARTISAN_NAME, getTextFrom(etArtisanName)).apply();
    }

    private boolean validateForm() {
        boolean valid = true;
        String productName = getTextFrom(etProductName);
        String woodType    = getTextFrom(etWoodType);
        String price       = getTextFrom(etPrice);
        String artisanName = getTextFrom(etArtisanName);

        String errorMsg = getString(R.string.error_required);

        if (TextUtils.isEmpty(productName)) { tilProductName.setError(errorMsg); valid = false; } else { tilProductName.setError(null); }
        if (TextUtils.isEmpty(woodType)) { tilWoodType.setError(errorMsg); valid = false; } else { tilWoodType.setError(null); }
        if (TextUtils.isEmpty(price)) { tilPrice.setError(errorMsg); valid = false; } else { tilPrice.setError(null); }
        if (TextUtils.isEmpty(artisanName)) { tilArtisanName.setError(errorMsg); valid = false; } else { tilArtisanName.setError(null); }

        return valid;
    }

    private void openCamera() {
        ProductInfo productInfo = new ProductInfo(
                getTextFrom(etProductName),
                getTextFrom(etWoodType),
                getTextFrom(etPrice),
                getTextFrom(etArtisanName)
        );
        
        Intent intent = new Intent(this, CameraActivity.class);
        intent.putExtra(EXTRA_PRODUCT_INFO, productInfo);
        startActivity(intent);
        overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
    }

    private String getTextFrom(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && getCurrentFocus() != null) {
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }
    }
}
