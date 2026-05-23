package com.shilpakala.app.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.shilpakala.app.R;
import com.shilpakala.app.ui.form.ProductFormActivity;
import com.shilpakala.app.ui.gallery.GalleryActivity;
import com.shilpakala.app.utils.PermissionUtils;
import com.shilpakala.app.utils.StorageUtils;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        
        // Apply saved language preference before setting content view
        String lang = prefs.getString("language", "en");
        updateLocale(this, lang);

        // Check authentication
        if (!prefs.getBoolean("is_logged_in", false)) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        StorageUtils.cleanupTempFiles(this);
        PermissionUtils.requestAllPermissions(this);

        setupButtons();
        setupStepCards();
    }

    private void setupButtons() {
        View btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnTakePhoto.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ProductFormActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
        });

        View btnViewGallery = findViewById(R.id.btnViewGallery);
        btnViewGallery.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, GalleryActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
        });

        View btnLanguageSwitch = findViewById(R.id.btnLanguageSwitch);
        if (btnLanguageSwitch != null) {
            btnLanguageSwitch.setOnClickListener(v -> {
                String currentLang = prefs.getString("language", "en");
                String newLang = currentLang.equals("en") ? "kn" : "en";
                
                prefs.edit().putString("language", newLang).apply();
                
                // Restart activity to apply changes
                Intent intent = getIntent();
                finish();
                startActivity(intent);
            });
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

    private void setupStepCards() {
        // Use string resources instead of hardcoded arrays for localization
        int[] cardIds = {R.id.step1, R.id.step2, R.id.step3, R.id.step4};
        int[] titleIds = {R.string.step1_title, R.string.step2_title, R.string.step3_title, R.string.step4_title};
        int[] descIds = {R.string.step1_desc, R.string.step2_desc, R.string.step3_desc, R.string.step4_desc};
        String[] emojis = {"📝", "📷", "✨", "📤"};

        for (int i = 0; i < cardIds.length; i++) {
            View card = findViewById(cardIds[i]);
            if (card == null) continue;

            TextView tvNum   = card.findViewById(R.id.tvStepNumber);
            TextView tvTitle = card.findViewById(R.id.tvStepTitle);
            TextView tvDesc  = card.findViewById(R.id.tvStepDesc);
            TextView tvEmoji = card.findViewById(R.id.tvStepEmoji);

            if (tvNum   != null) tvNum.setText(String.valueOf(i + 1));
            if (tvTitle != null) tvTitle.setText(getString(titleIds[i]));
            if (tvDesc  != null) tvDesc.setText(getString(descIds[i]));
            if (tvEmoji != null) tvEmoji.setText(emojis[i]);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }
}
