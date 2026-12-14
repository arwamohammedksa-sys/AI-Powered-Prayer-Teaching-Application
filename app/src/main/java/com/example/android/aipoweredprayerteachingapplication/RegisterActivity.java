package com.example.android.aipoweredprayerteachingapplication;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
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
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    // UI elements
    private ImageButton btnBack;
    private TextInputLayout tilFullName, tilEmail, tilPassword, tilConfirmPassword, tilAge;
    private TextInputEditText etFullName, etEmail, etPassword, etConfirmPassword, etAge;
    private RadioGroup rgGender;
    private RadioButton rbMale, rbFemale;
    private CheckBox cbTerms;
    private Button btnRegister;
    private TextView tvLoginRedirect, tvPrivacyPolicy;

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Initialize Firebase Auth and Database
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance("https://ai-powered-prayer-default-rtdb.firebaseio.com/").getReference();

        // Initialize UI elements
        initializeUI();
        setupListeners();
    }

    private void initializeUI() {
        btnBack = findViewById(R.id.btnBack);

        tilFullName = findViewById(R.id.tilFullName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        tilAge = findViewById(R.id.tilAge);

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        etAge = findViewById(R.id.etAge);

        rgGender = findViewById(R.id.rgGender);
        rbMale = findViewById(R.id.rbMale);
        rbFemale = findViewById(R.id.rbFemale);

        cbTerms = findViewById(R.id.cbTerms);

        btnRegister = findViewById(R.id.btnRegister);

        tvLoginRedirect = findViewById(R.id.tvLoginRedirect);
        tvPrivacyPolicy = findViewById(R.id.tvPrivacyPolicy);
    }

    private void setupListeners() {
        // Back button click
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });

        // Register button click
        btnRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registerUser();
            }
        });

        // Login redirect click
        tvLoginRedirect.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Privacy policy click
        tvPrivacyPolicy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(RegisterActivity.this, PrivacyActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            }
        });
    }

    private void registerUser() {
        // Get input values
        final String fullName = etFullName.getText().toString().trim();
        final String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();
        final String age = etAge.getText().toString().trim();
        final String gender = rbMale.isChecked() ? "ذكر" : "أنثى";
        boolean termsAccepted = cbTerms.isChecked();

        // Validate inputs
        if (!validateInputs(fullName, email, password, confirmPassword, age, termsAccepted)) {
            return;
        }

        // Show progress
        // progressBar.setVisibility(View.VISIBLE);

        // Create user in Firebase Auth
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        // progressBar.setVisibility(View.GONE);

                        if (task.isSuccessful()) {
                            // Sign in success, update UI with the signed-in user's information
                            FirebaseUser user = mAuth.getCurrentUser();
                            if (user != null) {
                                // Save user data to Firebase Database
                                saveUserDataToDatabase(user.getUid(), fullName, email, gender, age);
                            }
                        } else {
                            // If sign in fails, display a message to the user.
                            Toast.makeText(RegisterActivity.this, "فشل التسجيل: " + task.getException().getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private boolean validateInputs(String fullName, String email, String password, String confirmPassword, String age, boolean termsAccepted) {
        boolean isValid = true;

        // Reset errors
        tilFullName.setError(null);
        tilEmail.setError(null);
        tilPassword.setError(null);
        tilConfirmPassword.setError(null);
        tilAge.setError(null);

        // Validate full name
        if (TextUtils.isEmpty(fullName)) {
            tilFullName.setError(getString(R.string.error_name_required));
            isValid = false;
        }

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
        } else if (password.length() < 6) {
            tilPassword.setError(getString(R.string.error_password_length));
            isValid = false;
        }

        // Validate confirm password
        if (TextUtils.isEmpty(confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.error_password_required));
            isValid = false;
        } else if (!password.equals(confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.error_passwords_not_match));
            isValid = false;
        }

        // Validate age
        if (TextUtils.isEmpty(age)) {
            tilAge.setError(getString(R.string.error_age_required));
            isValid = false;
        }

        // Validate terms acceptance
        if (!termsAccepted) {
            Toast.makeText(this, getString(R.string.error_terms_required), Toast.LENGTH_SHORT).show();
            isValid = false;
        }

        return isValid;
    }

    private void saveUserDataToDatabase(String userId, String fullName, String email, String gender, String age) {
        // Create a User object or a HashMap
        Map<String, Object> user = new HashMap<>();
        user.put("fullName", fullName);
        user.put("email", email);
        user.put("gender", gender);
        user.put("age", age);
        user.put("createdAt", System.currentTimeMillis());

        // Initial progress settings
        Map<String, Object> progress = new HashMap<>();
        progress.put("overallProgress", 0);
        progress.put("fajrProgress", 0);
        progress.put("dhuhrProgress", 0);
        progress.put("asrProgress", 0);
        progress.put("maghribProgress", 0);
        progress.put("ishaProgress", 0);
        user.put("progress", progress);

        // Save to Firebase Database
        mDatabase.child("users").child(userId).setValue(user)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            Toast.makeText(RegisterActivity.this, getString(R.string.registration_success), Toast.LENGTH_SHORT).show();

                            // Navigate to Dashboard or Main Activity
                            Intent intent = new Intent(RegisterActivity.this, DashboardActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(intent);
                            finish();
                        } else {
                            Toast.makeText(RegisterActivity.this, "فشل حفظ بيانات المستخدم: " + task.getException().getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }
}