package com.example.android.aipoweredprayerteachingapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class SettingsActivity extends AppCompatActivity {

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private FirebaseUser currentUser;

    // UI components - Profile section
    private TextView tvUserName, tvUserEmail, tvCurrentLanguage;
    private ImageView btnEditProfile;
    private LinearLayout layoutChangePassword, layoutLanguage;

    // UI components - Privacy controls
    private SwitchMaterial switchDataStorage, switchCameraAccess, switchMicrophoneAccess;
    private LinearLayout layoutDeleteData;

    // UI components - Notification settings
    private SwitchMaterial switchDailyReminders, switchAchievementNotifications;
    private LinearLayout layoutReminderTime;
    private TextView tvReminderTime;

    // UI components - Feedback settings
    private SwitchMaterial switchVoiceFeedback, switchVibrationFeedback;
    private SeekBar seekBarVolume;
    private TextView tvVolumePercentage;

    // UI components - Practice settings
    private RadioGroup rgDifficultyLevel;
    private RadioButton rbEasy, rbMedium, rbHard;
    private SeekBar seekBarSensitivity;
    private TextView tvDifficultyLevel, tvSensitivityLevel;
    private LinearLayout layoutCalibration;
    private Button btnStartCalibration;

    // UI components - About section
    private TextView tvAppVersion;
    private  androidx.appcompat.widget.Toolbar toolbar;
    private LinearLayout layoutPrivacyPolicy, layoutTerms, layoutContactSupport, layoutLogout;

    // SharedPreferences
    private SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance("https://ai-powered-prayer-default-rtdb.firebaseio.com/").getReference();
        currentUser = mAuth.getCurrentUser();

        // Initialize SharedPreferences
        preferences = getSharedPreferences("app_preferences", MODE_PRIVATE);

        // Initialize UI
        initializeUI();

        // Setup listeners
        setupListeners();

        // Load user settings
        loadUserSettings();
    }

    private void initializeUI() {
        // Toolbar
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Profile section
        tvUserName = findViewById(R.id.tvUserName);
        tvUserEmail = findViewById(R.id.tvUserEmail);
        tvCurrentLanguage = findViewById(R.id.tvCurrentLanguage);
        btnEditProfile = findViewById(R.id.btnEditProfile);
        layoutChangePassword = findViewById(R.id.layoutChangePassword);
        layoutLanguage = findViewById(R.id.layoutLanguage);

        // Privacy controls
        switchDataStorage = findViewById(R.id.switchDataStorage);
        switchCameraAccess = findViewById(R.id.switchCameraAccess);
        switchMicrophoneAccess = findViewById(R.id.switchMicrophoneAccess);
        layoutDeleteData = findViewById(R.id.layoutDeleteData);

        // Notification settings
        switchDailyReminders = findViewById(R.id.switchDailyReminders);
        switchAchievementNotifications = findViewById(R.id.switchAchievementNotifications);
        layoutReminderTime = findViewById(R.id.layoutReminderTime);
        tvReminderTime = findViewById(R.id.tvReminderTime);

        // Feedback settings
        switchVoiceFeedback = findViewById(R.id.switchVoiceFeedback);
        switchVibrationFeedback = findViewById(R.id.switchVibrationFeedback);
        seekBarVolume = findViewById(R.id.seekBarVolume);
        tvVolumePercentage = findViewById(R.id.tvVolumePercentage);

        // Practice settings
        rgDifficultyLevel = findViewById(R.id.rgDifficultyLevel);
        rbEasy = findViewById(R.id.rbEasy);
        rbMedium = findViewById(R.id.rbMedium);
        rbHard = findViewById(R.id.rbHard);
        seekBarSensitivity = findViewById(R.id.seekBarSensitivity);
        tvDifficultyLevel = findViewById(R.id.tvDifficultyLevel);
        tvSensitivityLevel = findViewById(R.id.tvSensitivityLevel);
        layoutCalibration = findViewById(R.id.layoutCalibration);
        btnStartCalibration = findViewById(R.id.btnStartCalibration);

        // About section
        tvAppVersion = findViewById(R.id.tvAppVersion);
        layoutPrivacyPolicy = findViewById(R.id.layoutPrivacyPolicy);
        layoutTerms = findViewById(R.id.layoutTerms);
        layoutContactSupport = findViewById(R.id.layoutContactSupport);
        layoutLogout = findViewById(R.id.layoutLogout);

        // Set app version
        try {
            String versionName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            tvAppVersion.setText(versionName);
        } catch (Exception e) {
            tvAppVersion.setText("1.0.0");
        }
    }

    private void setupListeners() {
        // Toolbar back button
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        // Profile section
        btnEditProfile.setOnClickListener(v -> openEditProfileScreen());
        layoutChangePassword.setOnClickListener(v -> openChangePasswordScreen());
        layoutLanguage.setOnClickListener(v -> showLanguageSelectionDialog());

        // Privacy controls
        switchDataStorage.setOnCheckedChangeListener((buttonView, isChecked) -> savePrivacySetting("dataStorage", isChecked));
        switchCameraAccess.setOnCheckedChangeListener((buttonView, isChecked) -> savePrivacySetting("cameraAccess", isChecked));
        switchMicrophoneAccess.setOnCheckedChangeListener((buttonView, isChecked) -> savePrivacySetting("microphoneAccess", isChecked));
        layoutDeleteData.setOnClickListener(v -> showDeleteDataConfirmationDialog());

        // Notification settings
        switchDailyReminders.setOnCheckedChangeListener((buttonView, isChecked) -> saveNotificationSetting("dailyReminders", isChecked));
        switchAchievementNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> saveNotificationSetting("achievementNotifications", isChecked));
        layoutReminderTime.setOnClickListener(v -> showTimePickerDialog());

        // Feedback settings
        switchVoiceFeedback.setOnCheckedChangeListener((buttonView, isChecked) -> saveFeedbackSetting("voiceFeedback", isChecked));
        switchVibrationFeedback.setOnCheckedChangeListener((buttonView, isChecked) -> saveFeedbackSetting("vibrationFeedback", isChecked));

        seekBarVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvVolumePercentage.setText(progress + "%");
                if (fromUser) {
                    saveFeedbackSetting("volume", progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // Practice settings
        rgDifficultyLevel.setOnCheckedChangeListener((group, checkedId) -> {
            String difficulty;
            if (checkedId == R.id.rbEasy) {
                difficulty = "سهل";
                tvDifficultyLevel.setText(getString(R.string.easy_difficulty));
            } else if (checkedId == R.id.rbHard) {
                difficulty = "صعب";
                tvDifficultyLevel.setText(getString(R.string.hard_difficulty));
            } else {
                difficulty = "متوسط";
                tvDifficultyLevel.setText(getString(R.string.medium_difficulty));
            }
            savePracticeSetting("difficultyLevel", difficulty);
        });

        seekBarSensitivity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateSensitivityLevelText(progress);
                if (fromUser) {
                    savePracticeSetting("sensitivity", progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        layoutCalibration.setOnClickListener(v -> startCameraCalibration());

        // About section
        layoutPrivacyPolicy.setOnClickListener(v -> openPrivacyPolicy());
        layoutTerms.setOnClickListener(v -> openTermsOfService());
        layoutContactSupport.setOnClickListener(v -> openContactSupport());
        layoutLogout.setOnClickListener(v -> logoutUser());
    }

    private void loadUserSettings() {
        if (currentUser != null) {
            // Load user profile info
            mDatabase.child("users").child(currentUser.getUid()).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    if (dataSnapshot.exists()) {
                        String fullName = dataSnapshot.child("fullName").getValue(String.class);
                        String email = dataSnapshot.child("email").getValue(String.class);

                        if (fullName != null) {
                            tvUserName.setText(fullName);
                        }

                        if (email != null) {
                            tvUserEmail.setText(email);
                        }

                        // Load privacy settings
                        DataSnapshot privacySettings = dataSnapshot.child("privacySettings");
                        if (privacySettings.exists()) {
                            Boolean dataStorage = privacySettings.child("dataStorage").getValue(Boolean.class);
                            Boolean cameraAccess = privacySettings.child("cameraAccess").getValue(Boolean.class);
                            Boolean microphoneAccess = privacySettings.child("microphoneAccess").getValue(Boolean.class);

                            switchDataStorage.setChecked(dataStorage != null ? dataStorage : true);
                            switchCameraAccess.setChecked(cameraAccess != null ? cameraAccess : true);
                            switchMicrophoneAccess.setChecked(microphoneAccess != null ? microphoneAccess : true);
                        }

                        // Load notification settings
                        DataSnapshot notificationSettings = dataSnapshot.child("notificationSettings");
                        if (notificationSettings.exists()) {
                            Boolean dailyReminders = notificationSettings.child("dailyReminders").getValue(Boolean.class);
                            Boolean achievementNotifications = notificationSettings.child("achievementNotifications").getValue(Boolean.class);
                            String reminderTime = notificationSettings.child("reminderTime").getValue(String.class);

                            switchDailyReminders.setChecked(dailyReminders != null ? dailyReminders : true);
                            switchAchievementNotifications.setChecked(achievementNotifications != null ? achievementNotifications : true);

                            if (reminderTime != null) {
                                tvReminderTime.setText(reminderTime);
                            }
                        }

                        // Load feedback settings
                        DataSnapshot feedbackSettings = dataSnapshot.child("feedbackSettings");
                        if (feedbackSettings.exists()) {
                            Boolean voiceFeedback = feedbackSettings.child("voiceFeedback").getValue(Boolean.class);
                            Boolean vibrationFeedback = feedbackSettings.child("vibrationFeedback").getValue(Boolean.class);
                            Integer volume = feedbackSettings.child("volume").getValue(Integer.class);

                            switchVoiceFeedback.setChecked(voiceFeedback != null ? voiceFeedback : true);
                            switchVibrationFeedback.setChecked(vibrationFeedback != null ? vibrationFeedback : true);

                            if (volume != null) {
                                seekBarVolume.setProgress(volume);
                                tvVolumePercentage.setText(volume + "%");
                            }
                        }

                        // Load practice settings
                        DataSnapshot practiceSettings = dataSnapshot.child("practiceSettings");
                        if (practiceSettings.exists()) {
                            String difficultyLevel = practiceSettings.child("difficultyLevel").getValue(String.class);
                            Integer sensitivity = practiceSettings.child("sensitivity").getValue(Integer.class);

                            if (difficultyLevel != null) {
                                switch (difficultyLevel) {
                                    case "سهل":
                                        rbEasy.setChecked(true);
                                        tvDifficultyLevel.setText(getString(R.string.easy_difficulty));
                                        break;
                                    case "صعب":
                                        rbHard.setChecked(true);
                                        tvDifficultyLevel.setText(getString(R.string.hard_difficulty));
                                        break;
                                    default:
                                        rbMedium.setChecked(true);
                                        tvDifficultyLevel.setText(getString(R.string.medium_difficulty));
                                        break;
                                }
                            }

                            if (sensitivity != null) {
                                seekBarSensitivity.setProgress(sensitivity);
                                updateSensitivityLevelText(sensitivity);
                            }
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Toast.makeText(SettingsActivity.this, "فشل تحميل الإعدادات", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            // Load from SharedPreferences for guest users
            boolean dataStorage = preferences.getBoolean("data_storage", true);
            boolean cameraAccess = preferences.getBoolean("camera_access", true);
            boolean microphoneAccess = preferences.getBoolean("microphone_access", true);
            boolean dailyReminders = preferences.getBoolean("daily_reminders", true);
            boolean achievementNotifications = preferences.getBoolean("achievement_notifications", true);
            boolean voiceFeedback = preferences.getBoolean("voice_feedback", true);
            boolean vibrationFeedback = preferences.getBoolean("vibration_feedback", true);
            int volume = preferences.getInt("feedback_volume", 70);
            String difficultyLevel = preferences.getString("difficulty_level", "متوسط");
            int sensitivity = preferences.getInt("pose_sensitivity", 50);

            // Set UI components
            switchDataStorage.setChecked(dataStorage);
            switchCameraAccess.setChecked(cameraAccess);
            switchMicrophoneAccess.setChecked(microphoneAccess);
            switchDailyReminders.setChecked(dailyReminders);
            switchAchievementNotifications.setChecked(achievementNotifications);
            switchVoiceFeedback.setChecked(voiceFeedback);
            switchVibrationFeedback.setChecked(vibrationFeedback);
            seekBarVolume.setProgress(volume);
            tvVolumePercentage.setText(volume + "%");

            // Set difficulty level
            if (difficultyLevel.equals("سهل")) {
                rbEasy.setChecked(true);
                tvDifficultyLevel.setText(getString(R.string.easy_difficulty));
            } else if (difficultyLevel.equals("صعب")) {
                rbHard.setChecked(true);
                tvDifficultyLevel.setText(getString(R.string.hard_difficulty));
            } else {
                rbMedium.setChecked(true);
                tvDifficultyLevel.setText(getString(R.string.medium_difficulty));
            }

            // Set sensitivity
            seekBarSensitivity.setProgress(sensitivity);
            updateSensitivityLevelText(sensitivity);

            // Show guest UI
            tvUserName.setText("مستخدم ضيف");
            tvUserEmail.setText("");

            // Disable features not available for guests
            layoutChangePassword.setEnabled(false);
        }
    }

    private void updateSensitivityLevelText(int progress) {
        if (progress < 33) {
            tvSensitivityLevel.setText(getString(R.string.low_sensitivity));
        } else if (progress < 67) {
            tvSensitivityLevel.setText(getString(R.string.medium_sensitivity));
        } else {
            tvSensitivityLevel.setText(getString(R.string.high_sensitivity));
        }
    }

    private void savePrivacySetting(String key, boolean value) {
        if (currentUser != null) {
            mDatabase.child("users").child(currentUser.getUid())
                    .child("privacySettings").child(key).setValue(value);
        }

        // Also save to SharedPreferences
        SharedPreferences.Editor editor = preferences.edit();
        editor.putBoolean(key, value);
        editor.apply();
    }

    private void saveNotificationSetting(String key, boolean value) {
        if (currentUser != null) {
            mDatabase.child("users").child(currentUser.getUid())
                    .child("notificationSettings").child(key).setValue(value);
        }

        // Also save to SharedPreferences
        SharedPreferences.Editor editor = preferences.edit();
        editor.putBoolean(key, value);
        editor.apply();
    }

    private void saveFeedbackSetting(String key, Object value) {
        if (currentUser != null) {
            mDatabase.child("users").child(currentUser.getUid())
                    .child("feedbackSettings").child(key).setValue(value);
        }

        // Also save to SharedPreferences
        SharedPreferences.Editor editor = preferences.edit();
        if (value instanceof Boolean) {
            editor.putBoolean(key, (Boolean) value);
        } else if (value instanceof Integer) {
            editor.putInt(key, (Integer) value);
        } else if (value instanceof String) {
            editor.putString(key, (String) value);
        }
        editor.apply();
    }

    private void savePracticeSetting(String key, Object value) {
        if (currentUser != null) {
            mDatabase.child("users").child(currentUser.getUid())
                    .child("practiceSettings").child(key).setValue(value);
        }

        // Also save to SharedPreferences
        SharedPreferences.Editor editor = preferences.edit();
        if (value instanceof Boolean) {
            editor.putBoolean(key, (Boolean) value);
        } else if (value instanceof Integer) {
            editor.putInt(key, (Integer) value);
        } else if (value instanceof String) {
            editor.putString(key, (String) value);
        }
        editor.apply();
    }

    private void openEditProfileScreen() {
        // Intent to edit profile activity
        Toast.makeText(this, "تعديل الملف الشخصي", Toast.LENGTH_SHORT).show();
        // Implement profile editing functionality
    }

    private void openChangePasswordScreen() {
        // Check if user is authenticated
        if (currentUser != null && !currentUser.isAnonymous()) {
            // Intent to change password activity or dialog
            Toast.makeText(this, "تغيير كلمة المرور", Toast.LENGTH_SHORT).show();
            // Implement password change functionality
        } else {
            Toast.makeText(this, "يجب تسجيل الدخول لتغيير كلمة المرور", Toast.LENGTH_SHORT).show();
        }
    }

    private void showLanguageSelectionDialog() {
        final String[] languages = {"العربية", "English"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("اختر اللغة");
        builder.setSingleChoiceItems(languages, 0, (dialog, which) -> {
            String selectedLanguage = languages[which];
            tvCurrentLanguage.setText(selectedLanguage);

            // Save language preference
            SharedPreferences.Editor editor = preferences.edit();
            editor.putString("app_language", selectedLanguage);
            editor.apply();

            if (currentUser != null) {
                mDatabase.child("users").child(currentUser.getUid())
                        .child("preferences").child("language").setValue(selectedLanguage);
            }

            Toast.makeText(this, "تم تحديد " + selectedLanguage, Toast.LENGTH_SHORT).show();
            dialog.dismiss();

            // In a real app, you would change the app's locale here
            // and restart the activity to apply language changes
        });
        builder.show();
    }

    private void showDeleteDataConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("حذف البيانات");
        builder.setMessage("هل أنت متأكد من رغبتك في حذف جميع بياناتك؟ لا يمكن التراجع عن هذا الإجراء.");
        builder.setPositiveButton("نعم، حذف البيانات", (dialog, which) -> {
            deleteUserData();
        });
        builder.setNegativeButton("إلغاء", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void deleteUserData() {
        if (currentUser != null) {
            // Delete user data from Firebase
            mDatabase.child("users").child(currentUser.getUid()).removeValue()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(SettingsActivity.this, "تم حذف بياناتك بنجاح", Toast.LENGTH_SHORT).show();

                        // Clear local preferences
                        SharedPreferences.Editor editor = preferences.edit();
                        editor.clear();
                        editor.apply();

                        // Option to delete account or just stay with cleared data
                        showDeleteAccountConfirmationDialog();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(SettingsActivity.this, "فشل في حذف البيانات", Toast.LENGTH_SHORT).show();
                    });
        } else {
            // Just clear local preferences for guest users
            SharedPreferences.Editor editor = preferences.edit();
            editor.clear();
            editor.apply();

            Toast.makeText(this, "تم حذف البيانات المحلية", Toast.LENGTH_SHORT).show();

            // Restart app or return to main screen
            Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        }
    }

    private void showDeleteAccountConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("حذف الحساب");
        builder.setMessage("هل ترغب أيضًا في حذف حسابك بالكامل؟");
        builder.setPositiveButton("نعم، حذف الحساب", (dialog, which) -> {
            deleteUserAccount();
        });
        builder.setNegativeButton("لا، الاحتفاظ بالحساب", (dialog, which) -> {
            dialog.dismiss();
            // Restart app with cleared data
            Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
        builder.show();
    }

    private void deleteUserAccount() {
        if (currentUser != null) {
            currentUser.delete()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(SettingsActivity.this, "تم حذف الحساب بنجاح", Toast.LENGTH_SHORT).show();

                            // Return to login screen
                            Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(intent);
                            finish();
                        } else {
                            Toast.makeText(SettingsActivity.this, "فشل في حذف الحساب: " + task.getException().getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    private void showTimePickerDialog() {
        // Time picker code would go here
        // For Android Material TimePickerDialog
        Toast.makeText(this, "اختيار وقت التذكير", Toast.LENGTH_SHORT).show();
    }

    private void startCameraCalibration() {
        // Intent to camera calibration activity
        Toast.makeText(this, "بدء معايرة الكاميرا", Toast.LENGTH_SHORT).show();
        // Implement camera calibration
    }

    private void openPrivacyPolicy() {
        Intent intent = new Intent(SettingsActivity.this, PrivacyActivity.class);
        startActivity(intent);
    }

    private void openTermsOfService() {
        // Intent to terms of service activity
        Toast.makeText(this, "شروط الخدمة", Toast.LENGTH_SHORT).show();
        // Implement terms of service page
    }

    private void openContactSupport() {
        Intent intent = new Intent(SettingsActivity.this, SupportActivity.class);
        startActivity(intent);
    }

    private void logoutUser() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("تسجيل الخروج");
        builder.setMessage("هل أنت متأكد من رغبتك في تسجيل الخروج؟");
        builder.setPositiveButton("نعم", (dialog, which) -> {
            // Sign out from Firebase
            mAuth.signOut();

            // Return to login screen
            Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
        builder.setNegativeButton("لا", (dialog, which) -> dialog.dismiss());
        builder.show();
    }
}