package com.example.android.aipoweredprayerteachingapplication;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class DashboardActivity extends AppCompatActivity {

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private FirebaseUser currentUser;

    // UI components
    private TextView tvWelcomeMessage, tvDailyQuote;
    private TextView tvContinueLearningTitle, tvContinueLearningDescription;
    private TextView tvTotalTime, tvTotalSessions, tvReminderTime;
    private ImageView ivContinueLearningIcon;
    private ImageButton btnContinueLearning;
    private CardView cardContinueLearning;
    private Button btnSnoozeReminder, btnStartPractice;
    private RecyclerView rvPrayerTiles, rvAchievements;
    private BottomNavigationView bottomNavigation;
    private FrameLayout progressChartContainer;
    private LineChart progressChart;

    // Data
    private List<PrayerTile> prayerTiles = new ArrayList<>();
    private List<Achievement> achievements = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance("https://ai-powered-prayer-default-rtdb.firebaseio.com/").getReference();
        currentUser = mAuth.getCurrentUser();

        // Initialize UI components
        initializeUI();

        // Setup bottom navigation
        setupBottomNavigation();

        setupProgressChart();

        loadPracticeData();

        // Load user data
        loadUserData();

        // Setup prayer tiles
        setupPrayerTiles();

        // Setup achievements
        setupAchievements();

        // Setup listeners
        setupListeners();

        // Set random daily quote
        setRandomDailyQuote();
    }

    private void initializeUI() {
        // TextViews
        tvWelcomeMessage = findViewById(R.id.tvWelcomeMessage);
        tvDailyQuote = findViewById(R.id.tvDailyQuote);
        tvContinueLearningTitle = findViewById(R.id.tvContinueLearningTitle);
        tvContinueLearningDescription = findViewById(R.id.tvContinueLearningDescription);
        tvTotalTime = findViewById(R.id.tvTotalTime);
        tvTotalSessions = findViewById(R.id.tvTotalSessions);
        tvReminderTime = findViewById(R.id.tvReminderTime);
        progressChartContainer = findViewById(R.id.progressChartContainer);

        progressChartContainer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DashboardActivity.this, ProgressActivity.class);
                startActivity(intent);
            }
        });

        // ImageViews
        ivContinueLearningIcon = findViewById(R.id.ivContinueLearningIcon);
        btnContinueLearning = findViewById(R.id.btnContinueLearning);

        // CardViews
        cardContinueLearning = findViewById(R.id.cardContinueLearning);

        // Buttons
        btnSnoozeReminder = findViewById(R.id.btnSnoozeReminder);
        btnStartPractice = findViewById(R.id.btnStartPractice);

        // RecyclerViews
        rvPrayerTiles = findViewById(R.id.rvPrayerTiles);
        rvAchievements = findViewById(R.id.rvAchievements);

        // BottomNavigationView
        bottomNavigation = findViewById(R.id.bottomNavigation);

        // Set current time for reminder (just for display)
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        tvReminderTime.setText(timeFormat.format(new Date()));
    }

    private void setupProgressChart() {
        // Create new LineChart
        progressChart = new LineChart(this);

        // Set layout parameters
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        progressChart.setLayoutParams(layoutParams);

        // Configure chart appearance
        progressChart.getDescription().setEnabled(false);
        progressChart.setDrawGridBackground(false);
        progressChart.setTouchEnabled(true);
        progressChart.setDragEnabled(true);
        progressChart.setScaleEnabled(true);
        progressChart.setPinchZoom(true);
        progressChart.setBackgroundColor(Color.TRANSPARENT);

        // Configure X axis (days of week)
        XAxis xAxis = progressChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);

        // Set days of week labels in Arabic
        final String[] daysOfWeek = new String[]{"السبت", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة"};
        xAxis.setValueFormatter(new IndexAxisValueFormatter(daysOfWeek));

        // Configure Y axis (left - for practice minutes)
        YAxis leftAxis = progressChart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setAxisMinimum(0f); // Start at zero
        leftAxis.setTextColor(Color.parseColor("#757575"));

        // Disable right Y axis
        progressChart.getAxisRight().setEnabled(false);

        // Disable legend
        progressChart.getLegend().setEnabled(false);

        // Add chart to container
        progressChartContainer.removeAllViews();
        progressChartContainer.addView(progressChart);
    }

    private void loadPracticeData() {
        if (currentUser == null) {
            // If not logged in, show sample data
            setChartSampleData();
            return;
        }

        // Get practice sessions from Firebase
        mDatabase.child("users").child(currentUser.getUid()).child("practiceSessions")
                .orderByChild("timestamp")
                .limitToLast(7) // Get last 7 sessions
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            // Process practice data
                            processSessionData(dataSnapshot);
                        } else {
                            // If no data, show sample
                            setChartSampleData();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        // On error, show sample data
                        setChartSampleData();
                    }
                });
    }

    private void processSessionData(DataSnapshot dataSnapshot) {
        // Create map to store practice duration per day
        int[] dayOfWeekTotals = new int[7]; // Sun-Sat

        // Process each session
        for (DataSnapshot sessionSnapshot : dataSnapshot.getChildren()) {
            Long timestamp = sessionSnapshot.child("timestamp").getValue(Long.class);
            Long duration = sessionSnapshot.child("duration").getValue(Long.class);

            if (timestamp != null && duration != null) {
                // Convert timestamp to day of week (0 = Sunday, 6 = Saturday)
                Calendar calendar = Calendar.getInstance();
                calendar.setTimeInMillis(timestamp);
                int dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1; // Adjust to 0-based index

                // Convert to our array index (0 = Saturday, 6 = Friday in Arabic calendar)
                int arabicDayIndex = (dayOfWeek + 1) % 7;

                // Add duration to the corresponding day
                dayOfWeekTotals[arabicDayIndex] += duration / 60; // Convert seconds to minutes
            }
        }

        // Create entries from the data
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            entries.add(new Entry(i, dayOfWeekTotals[i]));
        }

        // Update chart with data
        updateProgressChart(entries);
    }

    private void setChartSampleData() {
        // Sample data when no real data is available
        List<Entry> entries = new ArrayList<>();
        entries.add(new Entry(0, 15)); // Saturday: 15 min
        entries.add(new Entry(1, 10)); // Sunday: 10 min
        entries.add(new Entry(2, 20)); // Monday: 20 min
        entries.add(new Entry(3, 5));  // Tuesday: 5 min
        entries.add(new Entry(4, 15)); // Wednesday: 15 min
        entries.add(new Entry(5, 25)); // Thursday: 25 min
        entries.add(new Entry(6, 30)); // Friday: 30 min

        // Update chart with sample data
        updateProgressChart(entries);
    }

    private void updateProgressChart(List<Entry> entries) {
        // Create dataset
        LineDataSet dataSet = new LineDataSet(entries, "وقت التدريب");

        // Customize the line
        dataSet.setColor(Color.parseColor("#4CAF50")); // Green line
        dataSet.setLineWidth(2f);

        // Customize the circles
        dataSet.setCircleColor(Color.parseColor("#4CAF50"));
        dataSet.setCircleHoleColor(Color.WHITE);
        dataSet.setCircleRadius(4f);

        // Customize values
        dataSet.setValueTextSize(10f);
        dataSet.setValueTextColor(Color.parseColor("#4CAF50"));

        // Make the line smooth
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        // Fill area under the line
        dataSet.setDrawFilled(true);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.JELLY_BEAN_MR2) {
            // Fill with gradient
            GradientDrawable gradient = new GradientDrawable();
            gradient.setColors(new int[] {
                    Color.parseColor("#804CAF50"),
                    Color.parseColor("#004CAF50")
            });
            gradient.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
            dataSet.setFillDrawable(gradient);
        } else {
            // For older devices
            dataSet.setFillColor(Color.parseColor("#804CAF50"));
        }

        // Create LineData object with the dataset
        LineData lineData = new LineData(dataSet);

        // Set data to chart
        progressChart.setData(lineData);

        // Refresh the chart
        progressChart.invalidate();

        // Animate chart
        progressChart.animateY(1000);
    }

    private void setupBottomNavigation() {
        bottomNavigation.setSelectedItemId(R.id.nav_home);

        bottomNavigation.setOnNavigationItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                // Already on home, do nothing
                return true;
            } else if (itemId == R.id.nav_learn) {
                // Open prayer selection screen
                Intent intent = new Intent(DashboardActivity.this, PrayerSelectionActivity.class);
                startActivity(intent);
                return true;
            } else if (itemId == R.id.nav_practice) {
                // Open practice screen
                Intent intent = new Intent(DashboardActivity.this, PracticeActivity.class);
                startActivity(intent);
                return true;
            } else if (itemId == R.id.nav_profile) {
                // Open settings/profile screen
                Intent intent = new Intent(DashboardActivity.this, SettingsActivity.class);
                startActivity(intent);
                return true;
            }
            else if (itemId == R.id.nav_progress) {
                // Open settings/profile screen
                Intent intent = new Intent(DashboardActivity.this, ProgressActivity.class);
                startActivity(intent);
                return true;
            }

            return false;
        });
    }

    private void loadUserData() {
        if (currentUser != null) {
            // Get user data from Firebase
            mDatabase.child("users").child(currentUser.getUid()).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    if (dataSnapshot.exists()) {
                        // Get user name for welcome message
                        Object fullNameObj = dataSnapshot.child("fullName").getValue();
                        if (fullNameObj != null) {
                            String fullName = String.valueOf(fullNameObj); // Safely convert any type to String
                            String welcomeText = getString(R.string.welcome_user, fullName);
                            tvWelcomeMessage.setText(welcomeText);
                        }

                        // Get progress data
                        DataSnapshot progressData = dataSnapshot.child("progress");
                        if (progressData.exists()) {
                            // Get last tutorial session
                            Object lastPrayerObj = progressData.child("lastPrayer").getValue();
                            Object lastStepObj = progressData.child("lastStep").getValue();

                            String lastPrayer = lastPrayerObj != null ? String.valueOf(lastPrayerObj) : null;
                            String lastStep = lastStepObj != null ? String.valueOf(lastStepObj) : null;

                            if (lastPrayer != null && lastStep != null) {
                                tvContinueLearningTitle.setText(lastPrayer);
                                tvContinueLearningDescription.setText(getString(R.string.continue_from_last_session));

                                // Set appropriate image based on prayer name
                                setPrayerIcon(lastPrayer);
                            }

                            // Set statistics
                            Long totalTime = progressData.child("totalTime").getValue(Long.class);
                            Long totalSessions = progressData.child("totalSessions").getValue(Long.class);

                            if (totalTime != null) {
                                tvTotalTime.setText(totalTime + " " + getString(R.string.total_minutes));
                            }

                            if (totalSessions != null) {
                                tvTotalSessions.setText(totalSessions + " " + getString(R.string.practice_sessions));
                            }
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Toast.makeText(DashboardActivity.this, "فشل في تحميل بيانات المستخدم", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            // Guest user
            tvWelcomeMessage.setText(getString(R.string.welcome_user, "الضيف"));
        }
    }

    private void setPrayerIcon(String prayerName) {
        // Set icon based on prayer name
        // In a real app, you would use actual resource IDs
        if (prayerName.contains("الفجر")) {
            ivContinueLearningIcon.setImageResource(R.drawable.ic_prayer_fajr);
        } else if (prayerName.contains("الظهر")) {
            ivContinueLearningIcon.setImageResource(R.drawable.ic_prayer_dhuhr);
        } else if (prayerName.contains("العصر")) {
            ivContinueLearningIcon.setImageResource(R.drawable.ic_prayer_asr);
        } else if (prayerName.contains("المغرب")) {
            ivContinueLearningIcon.setImageResource(R.drawable.ic_prayer_maghrib);
        } else if (prayerName.contains("العشاء")) {
            ivContinueLearningIcon.setImageResource(R.drawable.ic_prayer_isha);
        } else {
            ivContinueLearningIcon.setImageResource(R.drawable.ic_prayer_pose);
        }
    }

    private void setupPrayerTiles() {
        // Create sample prayer tiles
        prayerTiles.add(new PrayerTile("صلاة الفجر", "ركعتان", 80, R.drawable.ic_prayer_fajr));
        prayerTiles.add(new PrayerTile("صلاة الظهر", "أربع ركعات", 60, R.drawable.ic_prayer_dhuhr));
        prayerTiles.add(new PrayerTile("صلاة العصر", "أربع ركعات", 45, R.drawable.ic_prayer_asr));
        prayerTiles.add(new PrayerTile("صلاة المغرب", "ثلاث ركعات", 70, R.drawable.ic_prayer_maghrib));
        prayerTiles.add(new PrayerTile("صلاة العشاء", "أربع ركعات", 55, R.drawable.ic_prayer_isha));

        // Set up RecyclerView
        PrayerTileAdapter adapter = new PrayerTileAdapter(this, prayerTiles, prayer -> {
            // Handle prayer tile click
            Intent intent = new Intent(DashboardActivity.this, TutorialActivity.class);
            intent.putExtra("prayer_name", prayer.getName());
            startActivity(intent);
        });

        rvPrayerTiles.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvPrayerTiles.setAdapter(adapter);
    }

    private void setupAchievements() {
        // Create sample achievements
        achievements.add(new Achievement(
                "إتقان الركوع",
                "لقد أتممت الركوع بشكل صحيح 5 مرات متتالية",
                "اليوم، 10:30 ص",
                R.drawable.badge_accuracy
        ));

        achievements.add(new Achievement(
                "مواظبة التدريب",
                "أكملت 7 أيام متتالية من التدريب",
                "أمس، 08:15 م",
                R.drawable.badge_consistency
        ));

        achievements.add(new Achievement(
                "حفظ التشهد",
                "أتممت حفظ التشهد بنسبة نجاح 100%",
                "منذ يومين، 02:45 م",
                R.drawable.badge_dedication
        ));

        // Set up RecyclerView
        AchievementAdapter adapter = new AchievementAdapter(this, achievements);
        rvAchievements.setLayoutManager(new LinearLayoutManager(this));
        rvAchievements.setAdapter(adapter);
    }

    private void setupListeners() {
        // Continue learning card click
        cardContinueLearning.setOnClickListener(v -> {
            String prayerName = tvContinueLearningTitle.getText().toString();
            Intent intent = new Intent(DashboardActivity.this, TutorialActivity.class);
            intent.putExtra("prayer_name", prayerName);
            intent.putExtra("continue_last_session", true);
            startActivity(intent);
        });

        // Continue learning button click
        btnContinueLearning.setOnClickListener(v -> {
            String prayerName = tvContinueLearningTitle.getText().toString();
            Intent intent = new Intent(DashboardActivity.this, TutorialActivity.class);
            intent.putExtra("prayer_name", prayerName);
            intent.putExtra("continue_last_session", true);
            startActivity(intent);
        });

        // Reminder buttons
        btnSnoozeReminder.setOnClickListener(v -> {
            Toast.makeText(this, "تم تأجيل التذكير", Toast.LENGTH_SHORT).show();
            // In a real app, you would reschedule the notification
        });

        btnStartPractice.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, PracticeActivity.class);
            startActivity(intent);
        });
    }

    private void setRandomDailyQuote() {
        // Array of Islamic quotes
        String[] quotes = {
                "من حسن إسلام المرء تركه ما لا يعنيه",
                "إنما الأعمال بالنيات، وإنما لكل امرئٍ ما نوى",
                "من سلك طريقًا يلتمس فيه علمًا سهل الله له به طريقًا إلى الجنة",
                "لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه",
                "خيركم من تعلم القرآن وعلمه",
                "الطهور شطر الإيمان، والحمد لله تملأ الميزان"
        };

        // Select random quote
        int randomIndex = new Random().nextInt(quotes.length);
        tvDailyQuote.setText(quotes[randomIndex]);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Make sure bottom navigation is set to home
        bottomNavigation.setSelectedItemId(R.id.nav_home);
    }

    // Inner classes for adapters

    // PrayerTile model class
    private static class PrayerTile {
        private String name;
        private String description;
        private int progress;
        private int imageResourceId;

        public PrayerTile(String name, String description, int progress, int imageResourceId) {
            this.name = name;
            this.description = description;
            this.progress = progress;
            this.imageResourceId = imageResourceId;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public int getProgress() {
            return progress;
        }

        public int getImageResourceId() {
            return imageResourceId;
        }
    }

    // Prayer tile adapter
    private static class PrayerTileAdapter extends RecyclerView.Adapter<PrayerTileAdapter.ViewHolder> {
        private Context context;
        private List<PrayerTile> prayerTiles;
        private OnPrayerClickListener listener;

        public interface OnPrayerClickListener {
            void onPrayerClick(PrayerTile prayer);
        }

        public PrayerTileAdapter(Context context, List<PrayerTile> prayerTiles, OnPrayerClickListener listener) {
            this.context = context;
            this.prayerTiles = prayerTiles;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_prayer_tile, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            PrayerTile prayer = prayerTiles.get(position);

            holder.tvPrayerName.setText(prayer.getName());
            holder.tvPrayerDescription.setText(prayer.getDescription());
            holder.tvProgressPercentage.setText(prayer.getProgress() + "%");
            holder.ivPrayerImage.setImageResource(prayer.getImageResourceId());

            holder.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPrayerClick(prayer);
                }
            });
        }

        @Override
        public int getItemCount() {
            return prayerTiles.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            ImageView ivPrayerImage;
            TextView tvPrayerName, tvPrayerDescription, tvProgressPercentage;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                ivPrayerImage = itemView.findViewById(R.id.ivPrayerImage);
                tvPrayerName = itemView.findViewById(R.id.tvPrayerName);
                tvPrayerDescription = itemView.findViewById(R.id.tvPrayerDescription);
                tvProgressPercentage = itemView.findViewById(R.id.tvProgressPercentage);
            }
        }
    }

    // Achievement model class
    private static class Achievement {
        private String title;
        private String description;
        private String date;
        private int badgeResourceId;

        public Achievement(String title, String description, String date, int badgeResourceId) {
            this.title = title;
            this.description = description;
            this.date = date;
            this.badgeResourceId = badgeResourceId;
        }

        public String getTitle() {
            return title;
        }

        public String getDescription() {
            return description;
        }

        public String getDate() {
            return date;
        }

        public int getBadgeResourceId() {
            return badgeResourceId;
        }
    }

    // Achievement adapter
    private static class AchievementAdapter extends RecyclerView.Adapter<AchievementAdapter.ViewHolder> {
        private Context context;
        private List<Achievement> achievements;

        public AchievementAdapter(Context context, List<Achievement> achievements) {
            this.context = context;
            this.achievements = achievements;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_achievement, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Achievement achievement = achievements.get(position);

            holder.tvAchievementTitle.setText(achievement.getTitle());
            holder.tvAchievementDescription.setText(achievement.getDescription());
            holder.tvAchievementDate.setText(achievement.getDate());
            holder.ivAchievementBadge.setImageResource(achievement.getBadgeResourceId());
        }

        @Override
        public int getItemCount() {
            return achievements.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            ImageView ivAchievementBadge;
            TextView tvAchievementTitle, tvAchievementDescription, tvAchievementDate;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                ivAchievementBadge = itemView.findViewById(R.id.ivAchievementBadge);
                tvAchievementTitle = itemView.findViewById(R.id.tvAchievementTitle);
                tvAchievementDescription = itemView.findViewById(R.id.tvAchievementDescription);
                tvAchievementDate = itemView.findViewById(R.id.tvAchievementDate);
            }
        }
    }
}