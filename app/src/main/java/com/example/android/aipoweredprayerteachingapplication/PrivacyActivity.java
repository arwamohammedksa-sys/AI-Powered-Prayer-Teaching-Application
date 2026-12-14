package com.example.android.aipoweredprayerteachingapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class PrivacyActivity extends AppCompatActivity {

    private Toolbar toolbar;
    private Button btnAcceptPrivacy;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_privacy);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance("https://ai-powered-prayer-default-rtdb.firebaseio.com/").getReference();

        // Initialize SharedPreferences
        preferences = getSharedPreferences("app_preferences", MODE_PRIVATE);

        // Initialize UI components
        initializeUI();
        setupListeners();
    }

    private void initializeUI() {
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        btnAcceptPrivacy = findViewById(R.id.btnAcceptPrivacy);
    }

    private void setupListeners() {
        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });

        btnAcceptPrivacy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                acceptPrivacyPolicy();
            }
        });
    }

    private void acceptPrivacyPolicy() {
        // Save to SharedPreferences
        SharedPreferences.Editor editor = preferences.edit();
        editor.putBoolean("privacy_policy_accepted", true);
        editor.putLong("privacy_acceptance_timestamp", System.currentTimeMillis());
        editor.apply();

        // If user is logged in, save to Firebase
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();

            Map<String, Object> privacyData = new HashMap<>();
            privacyData.put("privacyPolicyAccepted", true);
            privacyData.put("acceptanceTimestamp", System.currentTimeMillis());

            mDatabase.child("users").child(userId).child("privacySettings").updateChildren(privacyData)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(PrivacyActivity.this, "تم قبول سياسة الخصوصية", Toast.LENGTH_SHORT).show();
                        navigateToNextScreen();
                    })
                    .addOnFailureListener(e -> {
                        // Even if Firebase update fails, we've saved to SharedPreferences
                        Toast.makeText(PrivacyActivity.this, "تم قبول سياسة الخصوصية", Toast.LENGTH_SHORT).show();
                        navigateToNextScreen();
                    });
        } else {
            Toast.makeText(PrivacyActivity.this, "تم قبول سياسة الخصوصية", Toast.LENGTH_SHORT).show();
            navigateToNextScreen();
        }
    }

    private void navigateToNextScreen() {
        // Check if this is the first launch
        boolean isFirstLaunch = preferences.getBoolean("is_first_launch", true);

        if (isFirstLaunch) {
            // First time user - proceed to onboarding or dashboard
            Intent intent = new Intent(PrivacyActivity.this, DashboardActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);

            // Update first launch preference
            SharedPreferences.Editor editor = preferences.edit();
            editor.putBoolean("is_first_launch", false);
            editor.apply();
        } else {
            // Returning to previous screen
            finish();
        }
    }

    @Override
    public void onBackPressed() {
        // Check if privacy policy must be accepted
        boolean policyMustBeAccepted = getIntent().getBooleanExtra("policy_must_be_accepted", false);

        if (policyMustBeAccepted) {
            // Show a message that policy must be accepted to continue
            Toast.makeText(this, "يجب قبول سياسة الخصوصية للاستمرار", Toast.LENGTH_LONG).show();
        } else {
            super.onBackPressed();
        }
    }

    // Method to request camera and microphone permissions
    private void requestPermissions() {
        // This would typically include code to request
        // android.permission.CAMERA and android.permission.RECORD_AUDIO
        // For brevity, this implementation is not included
        // You would use ActivityCompat.requestPermissions() here
    }
}