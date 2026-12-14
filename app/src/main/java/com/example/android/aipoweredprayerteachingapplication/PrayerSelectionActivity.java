package com.example.android.aipoweredprayerteachingapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class PrayerSelectionActivity extends AppCompatActivity {

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private FirebaseUser currentUser;

    // UI components - Toolbar
    private Toolbar toolbar;

    // UI components - Overall progress
    private ProgressBar progressBarOverall;
    private TextView tvProgressPercentage;

    // UI components - Obligatory prayers
    private CardView cardFajr, cardDhuhr, cardAsr, cardMaghrib, cardIsha;
    private ProgressBar progressBarFajr, progressBarDhuhr, progressBarAsr, progressBarMaghrib, progressBarIsha;
    private TextView tvFajrProgress, tvDhuhrProgress, tvAsrProgress, tvMaghribProgress, tvIshaProgress;
    private ImageView btnFajrDetails, btnDhuhrDetails, btnAsrDetails, btnMaghribDetails, btnIshaDetails;

    // UI components - Optional prayers
    private CardView cardDuha, cardTahajjud;
    private ProgressBar progressBarDuha, progressBarTahajjud;
    private TextView tvDuhaProgress, tvTahajjudProgress;
    private ImageView btnDuhaDetails, btnTahajjudDetails;
    private Button btnMoreOptionalPrayers;

    // Progress data
    private int overallProgress = 0;
    private int fajrProgress = 0;
    private int dhuhrProgress = 0;
    private int asrProgress = 0;
    private int maghribProgress = 0;
    private int ishaProgress = 0;
    private int duhaProgress = 0;
    private int tahajjudProgress = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prayer_selection);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance("https://ai-powered-prayer-default-rtdb.firebaseio.com/").getReference();
        currentUser = mAuth.getCurrentUser();

        // Initialize UI components
        initializeUI();

        // Setup toolbar
        setupToolbar();

        // Load prayer progress
        loadPrayerProgress();

        // Setup click listeners
        setupClickListeners();
    }

    private void initializeUI() {
        // Toolbar
        toolbar = findViewById(R.id.toolbar);

        // Overall progress
        progressBarOverall = findViewById(R.id.progressBarOverall);
        tvProgressPercentage = findViewById(R.id.tvProgressPercentage);

        // Obligatory prayers - Cards
        cardFajr = findViewById(R.id.cardFajr);
        cardDhuhr = findViewById(R.id.cardDhuhr);
        cardAsr = findViewById(R.id.cardAsr);
        cardMaghrib = findViewById(R.id.cardMaghrib);
        cardIsha = findViewById(R.id.cardIsha);

        // Obligatory prayers - Progress bars
        progressBarFajr = findViewById(R.id.progressBarFajr);
        progressBarDhuhr = findViewById(R.id.progressBarDhuhr);
        progressBarAsr = findViewById(R.id.progressBarAsr);
        progressBarMaghrib = findViewById(R.id.progressBarMaghrib);
        progressBarIsha = findViewById(R.id.progressBarIsha);

        // Obligatory prayers - Progress text
        tvFajrProgress = findViewById(R.id.tvFajrProgress);
        tvDhuhrProgress = findViewById(R.id.tvDhuhrProgress);
        tvAsrProgress = findViewById(R.id.tvAsrProgress);
        tvMaghribProgress = findViewById(R.id.tvMaghribProgress);
        tvIshaProgress = findViewById(R.id.tvIshaProgress);

        // Obligatory prayers - Detail buttons
        btnFajrDetails = findViewById(R.id.btnFajrDetails);
        btnDhuhrDetails = findViewById(R.id.btnDhuhrDetails);
        btnAsrDetails = findViewById(R.id.btnAsrDetails);
        btnMaghribDetails = findViewById(R.id.btnMaghribDetails);
        btnIshaDetails = findViewById(R.id.btnIshaDetails);

        // Optional prayers - Cards
        cardDuha = findViewById(R.id.cardDuha);
        cardTahajjud = findViewById(R.id.cardTahajjud);

        // Optional prayers - Progress bars
        progressBarDuha = findViewById(R.id.progressBarDuha);
        progressBarTahajjud = findViewById(R.id.progressBarTahajjud);

        // Optional prayers - Progress text
        tvDuhaProgress = findViewById(R.id.tvDuhaProgress);
        tvTahajjudProgress = findViewById(R.id.tvTahajjudProgress);

        // Optional prayers - Detail buttons
        btnDuhaDetails = findViewById(R.id.btnDuhaDetails);
        btnTahajjudDetails = findViewById(R.id.btnTahajjudDetails);

        // More optional prayers button
        btnMoreOptionalPrayers = findViewById(R.id.btnMoreOptionalPrayers);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void loadPrayerProgress() {
        if (currentUser != null) {
            // Load progress from Firebase for logged-in users
            mDatabase.child("users").child(currentUser.getUid()).child("progress").addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    if (dataSnapshot.exists()) {
                        // Overall progress
                        if (dataSnapshot.child("overallProgress").exists()) {
                            overallProgress = dataSnapshot.child("overallProgress").getValue(Integer.class) != null ?
                                    dataSnapshot.child("overallProgress").getValue(Integer.class) : 0;
                        }

                        // Fajr progress
                        if (dataSnapshot.child("fajrProgress").exists()) {
                            fajrProgress = dataSnapshot.child("fajrProgress").getValue(Integer.class) != null ?
                                    dataSnapshot.child("fajrProgress").getValue(Integer.class) : 0;
                        }

                        // Dhuhr progress
                        if (dataSnapshot.child("dhuhrProgress").exists()) {
                            dhuhrProgress = dataSnapshot.child("dhuhrProgress").getValue(Integer.class) != null ?
                                    dataSnapshot.child("dhuhrProgress").getValue(Integer.class) : 0;
                        }

                        // Asr progress
                        if (dataSnapshot.child("asrProgress").exists()) {
                            asrProgress = dataSnapshot.child("asrProgress").getValue(Integer.class) != null ?
                                    dataSnapshot.child("asrProgress").getValue(Integer.class) : 0;
                        }

                        // Maghrib progress
                        if (dataSnapshot.child("maghribProgress").exists()) {
                            maghribProgress = dataSnapshot.child("maghribProgress").getValue(Integer.class) != null ?
                                    dataSnapshot.child("maghribProgress").getValue(Integer.class) : 0;
                        }

                        // Isha progress
                        if (dataSnapshot.child("ishaProgress").exists()) {
                            ishaProgress = dataSnapshot.child("ishaProgress").getValue(Integer.class) != null ?
                                    dataSnapshot.child("ishaProgress").getValue(Integer.class) : 0;
                        }

                        // Duha progress
                        if (dataSnapshot.child("duhaProgress").exists()) {
                            duhaProgress = dataSnapshot.child("duhaProgress").getValue(Integer.class) != null ?
                                    dataSnapshot.child("duhaProgress").getValue(Integer.class) : 0;
                        }

                        // Tahajjud progress
                        if (dataSnapshot.child("tahajjudProgress").exists()) {
                            tahajjudProgress = dataSnapshot.child("tahajjudProgress").getValue(Integer.class) != null ?
                                    dataSnapshot.child("tahajjudProgress").getValue(Integer.class) : 0;
                        }

                        // Update UI with progress data
                        updateProgressUI();
                    } else {
                        // Create initial progress data if it doesn't exist
                        initializeProgressData();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Toast.makeText(PrayerSelectionActivity.this, "فشل في تحميل بيانات التقدم", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            // Load sample progress data for guest users
            overallProgress = 65;
            fajrProgress = 80;
            dhuhrProgress = 60;
            asrProgress = 45;
            maghribProgress = 70;
            ishaProgress = 55;
            duhaProgress = 30;
            tahajjudProgress = 20;

            // Update UI with progress data
            updateProgressUI();
        }
    }

    private void initializeProgressData() {
        if (currentUser != null) {
            // Initial progress for new users
            DatabaseReference userProgressRef = mDatabase.child("users").child(currentUser.getUid()).child("progress");

            userProgressRef.child("overallProgress").setValue(0);
            userProgressRef.child("fajrProgress").setValue(0);
            userProgressRef.child("dhuhrProgress").setValue(0);
            userProgressRef.child("asrProgress").setValue(0);
            userProgressRef.child("maghribProgress").setValue(0);
            userProgressRef.child("ishaProgress").setValue(0);
            userProgressRef.child("duhaProgress").setValue(0);
            userProgressRef.child("tahajjudProgress").setValue(0);
        }
    }

    private void updateProgressUI() {
        // Update overall progress
        progressBarOverall.setProgress(overallProgress);
        tvProgressPercentage.setText(overallProgress + "%");

        // Update Fajr progress
        progressBarFajr.setProgress(fajrProgress);
        tvFajrProgress.setText(fajrProgress + "%");

        // Update Dhuhr progress
        progressBarDhuhr.setProgress(dhuhrProgress);
        tvDhuhrProgress.setText(dhuhrProgress + "%");

        // Update Asr progress
        progressBarAsr.setProgress(asrProgress);
        tvAsrProgress.setText(asrProgress + "%");

        // Update Maghrib progress
        progressBarMaghrib.setProgress(maghribProgress);
        tvMaghribProgress.setText(maghribProgress + "%");

        // Update Isha progress
        progressBarIsha.setProgress(ishaProgress);
        tvIshaProgress.setText(ishaProgress + "%");

        // Update Duha progress
        progressBarDuha.setProgress(duhaProgress);
        tvDuhaProgress.setText(duhaProgress + "%");

        // Update Tahajjud progress
        progressBarTahajjud.setProgress(tahajjudProgress);
        tvTahajjudProgress.setText(tahajjudProgress + "%");
    }

    private void setupClickListeners() {
        // Obligatory prayers click listeners
        cardFajr.setOnClickListener(v -> openPrayerDetails("fajr", getString(R.string.fajr_prayer)));
        btnFajrDetails.setOnClickListener(v -> openPrayerDetails("fajr", getString(R.string.fajr_prayer)));

        cardDhuhr.setOnClickListener(v -> openPrayerDetails("dhuhr", getString(R.string.dhuhr_prayer)));
        btnDhuhrDetails.setOnClickListener(v -> openPrayerDetails("dhuhr", getString(R.string.dhuhr_prayer)));

        cardAsr.setOnClickListener(v -> openPrayerDetails("asr", getString(R.string.asr_prayer)));
        btnAsrDetails.setOnClickListener(v -> openPrayerDetails("asr", getString(R.string.asr_prayer)));

        cardMaghrib.setOnClickListener(v -> openPrayerDetails("maghrib", getString(R.string.maghrib_prayer)));
        btnMaghribDetails.setOnClickListener(v -> openPrayerDetails("maghrib", getString(R.string.maghrib_prayer)));

        cardIsha.setOnClickListener(v -> openPrayerDetails("isha", getString(R.string.isha_prayer)));
        btnIshaDetails.setOnClickListener(v -> openPrayerDetails("isha", getString(R.string.isha_prayer)));

        // Optional prayers click listeners
        cardDuha.setOnClickListener(v -> openPrayerDetails("duha", getString(R.string.duha_prayer)));
        btnDuhaDetails.setOnClickListener(v -> openPrayerDetails("duha", getString(R.string.duha_prayer)));

        cardTahajjud.setOnClickListener(v -> openPrayerDetails("tahajjud", getString(R.string.tahajjud_prayer)));
        btnTahajjudDetails.setOnClickListener(v -> openPrayerDetails("tahajjud", getString(R.string.tahajjud_prayer)));

        // More optional prayers button
        btnMoreOptionalPrayers.setOnClickListener(v -> {
            // Show a message or open a dialog with more optional prayers
            Toast.makeText(this, "المزيد من السنن قادمة قريبًا!", Toast.LENGTH_SHORT).show();
        });
    }

    private void openPrayerDetails(String prayerId, String prayerName) {
        // Open tutorial activity for the selected prayer
        Intent intent = new Intent(PrayerSelectionActivity.this, TutorialActivity.class);
        intent.putExtra("prayer_id", prayerId);
        intent.putExtra("prayer_name", prayerName);
        startActivity(intent);
    }

    /**
     * Helper method to update a specific prayer's progress in Firebase
     * This would be called after completing tutorial steps or practice sessions
     */
    private void updatePrayerProgress(String prayerId, int newProgress) {
        if (currentUser != null) {
            DatabaseReference userProgressRef = mDatabase.child("users").child(currentUser.getUid()).child("progress");
            userProgressRef.child(prayerId + "Progress").setValue(newProgress);

            // Also update overall progress (could be a weighted average)
            calculateAndUpdateOverallProgress();
        }
    }

    /**
     * Calculate and update the overall progress based on individual prayer progress
     */
    private void calculateAndUpdateOverallProgress() {
        // Simple average calculation for overall progress
        int totalProgress = fajrProgress + dhuhrProgress + asrProgress + maghribProgress + ishaProgress;
        int calculatedOverallProgress = totalProgress / 5;

        if (currentUser != null) {
            mDatabase.child("users").child(currentUser.getUid()).child("progress")
                    .child("overallProgress").setValue(calculatedOverallProgress);
        }
    }

    /**
     * This would be called from TutorialActivity or PracticeActivity when user completes steps
     */
    public static void updatePrayerProgressFromOtherActivity(String prayerId, int progressIncrement) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            DatabaseReference progressRef = FirebaseDatabase.getInstance()
                    .getReference("users").child(currentUser.getUid()).child("progress");

            progressRef.child(prayerId + "Progress").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    Integer currentProgress = dataSnapshot.getValue(Integer.class);
                    if (currentProgress != null) {
                        int newProgress = Math.min(currentProgress + progressIncrement, 100);
                        progressRef.child(prayerId + "Progress").setValue(newProgress);

                        // Now update overall progress
                        updateOverallProgressAfterIndividualUpdate(progressRef);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    // Handle error
                }
            });
        }
    }

    /**
     * Helper method to update overall progress after individual prayer progress update
     */
    private static void updateOverallProgressAfterIndividualUpdate(DatabaseReference progressRef) {
        progressRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                int fajr = dataSnapshot.child("fajrProgress").getValue(Integer.class) != null ?
                        dataSnapshot.child("fajrProgress").getValue(Integer.class) : 0;
                int dhuhr = dataSnapshot.child("dhuhrProgress").getValue(Integer.class) != null ?
                        dataSnapshot.child("dhuhrProgress").getValue(Integer.class) : 0;
                int asr = dataSnapshot.child("asrProgress").getValue(Integer.class) != null ?
                        dataSnapshot.child("asrProgress").getValue(Integer.class) : 0;
                int maghrib = dataSnapshot.child("maghribProgress").getValue(Integer.class) != null ?
                        dataSnapshot.child("maghribProgress").getValue(Integer.class) : 0;
                int isha = dataSnapshot.child("ishaProgress").getValue(Integer.class) != null ?
                        dataSnapshot.child("ishaProgress").getValue(Integer.class) : 0;

                int totalProgress = fajr + dhuhr + asr + maghrib + isha;
                int calculatedOverallProgress = totalProgress / 5;

                progressRef.child("overallProgress").setValue(calculatedOverallProgress);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                // Handle error
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh data when returning to this activity
        loadPrayerProgress();
    }
}