package com.shilpakala.app.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.shilpakala.app.R;
import com.shilpakala.app.utils.BiometricHelper;

public class LoginActivity extends AppCompatActivity {

    private EditText etPhone, etPassword;
    private Button btnLogin, btnBiometricLogin;
    private TextView tvGoToSignup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnBiometricLogin = findViewById(R.id.btnBiometricLogin);
        tvGoToSignup = findViewById(R.id.tvGoToSignup);

        btnLogin.setOnClickListener(v -> performLogin());
        
        tvGoToSignup.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, SignupActivity.class));
        });

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        if (btnBiometricLogin != null) {
            // Only show biometric option if the user has logged in once before
            if (prefs.getBoolean("has_logged_in_before", false)) {
                btnBiometricLogin.setVisibility(View.VISIBLE);
                btnBiometricLogin.setOnClickListener(v -> startBiometricAuth());
            } else {
                btnBiometricLogin.setVisibility(View.GONE);
            }
        }
    }

    private void startBiometricAuth() {
        BiometricHelper.showBiometricPrompt(this, new BiometricHelper.BiometricCallback() {
            @Override
            public void onAuthSuccess() {
                navigateToMain();
            }

            @Override
            public void onAuthError(String error) {
                Toast.makeText(LoginActivity.this, "Biometric failed: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void performLogin() {
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(phone) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String registeredPhone = prefs.getString("reg_phone", "");
        String registeredPassword = prefs.getString("reg_password", "");
        String registeredName = prefs.getString("reg_name", "Artisan");

        if (phone.equals(registeredPhone) && password.equals(registeredPassword)) {
            prefs.edit()
                    .putString("artisan_name", registeredName)
                    .putString("artisan_phone", phone)
                    .putBoolean("is_logged_in", true)
                    .putBoolean("has_logged_in_before", true)
                    .apply();

            navigateToMain();
        } else if (TextUtils.isEmpty(registeredPhone)) {
            Toast.makeText(this, "No account found. Please sign up first.", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Invalid phone number or password", Toast.LENGTH_SHORT).show();
        }
    }

    private void navigateToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
