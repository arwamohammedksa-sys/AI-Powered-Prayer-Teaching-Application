package com.example.android.aipoweredprayerteachingapplication;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {

    // UI elements
    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private Button btnLogin, btnGoogleLogin, btnGuestLogin;
    private TextView tvRegister, tvPrivacyStatement;
    private TextView tvArabic, tvEnglish;
    private LinearLayout llLanguageToggle;

    // Firebase
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Initialize UI elements
        initializeUI();
        setupListeners();
    }

    @Override
    public void onStart() {
        super.onStart();
        // Check if user is signed in (non-null) and update UI accordingly.
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            goToDashboard();
        }
    }

    private void initializeUI() {
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        btnLogin = findViewById(R.id.btnLogin);
        btnGoogleLogin = findViewById(R.id.btnGoogleLogin);
        btnGuestLogin = findViewById(R.id.btnGuestLogin);

        tvRegister = findViewById(R.id.tvRegister);
        tvPrivacyStatement = findViewById(R.id.tvPrivacyStatement);

        tvArabic = findViewById(R.id.tvArabic);
        tvEnglish = findViewById(R.id.tvEnglish);
        llLanguageToggle = findViewById(R.id.llLanguageToggle);
    }

    private void setupListeners() {
        // Login button click
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loginUser();
            }
        });

        // Register text click
        tvRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, RegisterActivity.class);
                startActivity(intent);
            }
        });

        // Google login button click
        btnGoogleLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Implement Google Sign-In
                Toast.makeText(MainActivity.this, "تسجيل الدخول باستخدام جوجل", Toast.LENGTH_SHORT).show();
                // This would typically involve:
                // 1. Setting up GoogleSignInOptions
                // 2. Creating GoogleSignInClient
                // 3. Starting sign-in intent
                // 4. Handling result in onActivityResult
            }
        });

        // Guest login button click
        btnGuestLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Sign in anonymously
                signInAsGuest();
            }
        });

        // Language selection
        tvArabic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Set Arabic language
                setArabicLanguage();
            }
        });

        tvEnglish.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Set English language
                setEnglishLanguage();
            }
        });
    }

    private void loginUser() {
        // Get input values
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        // Validate inputs
        if (!validateInputs(email, password)) {
            return;
        }

        // Show progress
        // progressBar.setVisibility(View.VISIBLE);

        // Sign in with email and password
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        // progressBar.setVisibility(View.GONE);

                        if (task.isSuccessful()) {
                            // Sign in success, update UI with the signed-in user's information
                            goToDashboard();
                        } else {
                            // If sign in fails, display a message to the user.
                            Toast.makeText(MainActivity.this, "فشل تسجيل الدخول: تأكد من البريد الإلكتروني وكلمة المرور",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private boolean validateInputs(String email, String password) {
        boolean isValid = true;

        // Reset errors
        tilEmail.setError(null);
        tilPassword.setError(null);

        // Validate email
        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.error_email_required));
            isValid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.error_invalid_email));
            isValid = false;
        }

        // Validate password
        if (TextUtils.isEmpty(password)) {
            tilPassword.setError(getString(R.string.error_password_required));
            isValid = false;
        }

        return isValid;
    }

    private void signInAsGuest() {
        // Show progress
        // progressBar.setVisibility(View.VISIBLE);

        mAuth.signInAnonymously()
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        // progressBar.setVisibility(View.GONE);

                        if (task.isSuccessful()) {
                            // Sign in success
                            goToDashboard();
                        } else {
                            // If sign in fails, display a message to the user.
                            Toast.makeText(MainActivity.this, "فشل تسجيل الدخول كضيف",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private void goToDashboard() {
        Intent intent = new Intent(MainActivity.this, DashboardActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private void setArabicLanguage() {
        // Update UI to show Arabic is selected
        tvArabic.setBackgroundResource(R.drawable.language_selected_background);
        tvArabic.setTextColor(getResources().getColor(R.color.colorBackground));

        tvEnglish.setBackground(null);
        tvEnglish.setTextColor(getResources().getColor(R.color.colorText));

        // Set app locale to Arabic
        // LocaleHelper.setLocale(this, "ar");
        // recreate();

        // For demonstration purposes only
        Toast.makeText(this, "تم تحديد اللغة العربية", Toast.LENGTH_SHORT).show();
    }

    private void setEnglishLanguage() {
        // Update UI to show English is selected
        tvEnglish.setBackgroundResource(R.drawable.language_selected_background);
        tvEnglish.setTextColor(getResources().getColor(R.color.colorBackground));

        tvArabic.setBackground(null);
        tvArabic.setTextColor(getResources().getColor(R.color.colorText));

        // Set app locale to English
        // LocaleHelper.setLocale(this, "en");
        // recreate();

        // For demonstration purposes only
        Toast.makeText(this, "English language selected", Toast.LENGTH_SHORT).show();
    }
}