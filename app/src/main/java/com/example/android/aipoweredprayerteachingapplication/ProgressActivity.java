package com.example.android.aipoweredprayerteachingapplication;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProgressActivity extends AppCompatActivity {

    private static final String TAG = "ProgressActivity";

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private FirebaseUser currentUser;

    // UI components
    private Toolbar toolbar;
    private TextView tvTotalTime, tvSessionCount, tvAvgAccuracy;
    private TextView tvStandingAccuracy, tvBowingAccuracy, tvProstrationAccuracy, tvSittingAccuracy;
    private TextView tvMonthYear;
    private ImageButton btnPrevMonth, btnNextMonth;
    private FrameLayout movementChartContainer, recitationChartContainer;
    private ProgressBar progressMilestone;
    private Button btnProstrationTutorial, btnRecitationPractice, btnSetReminder;

    // Calendar data
    private Calendar currentCalendar = Calendar.getInstance();
    private Map<String, Float> practiceDates = new HashMap<>();

    // Prayer position accuracy data
    private float standingAccuracy = 0f;
    private float bowingAccuracy = 0f;
    private float prostrationAccuracy = 0f;
    private float sittingAccuracy = 0f;

    // Charts
    private BarChart movementChart;
    private LineChart recitationChart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_progress);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance("https://ai-powered-prayer-default-rtdb.firebaseio.com/").getReference();
        currentUser = mAuth.getCurrentUser();

        // Initialize UI
        initializeUI();

        // Setup toolbar
        setupToolbar();

        // Setup listeners
        setupListeners();

        // Load user data
        loadUserData();

        // Setup Charts
        setupCharts();
    }

    private void initializeUI() {
        // Toolbar
        toolbar = findViewById(R.id.toolbar);

        // Summary stats
        tvTotalTime = findViewById(R.id.tvTotalTime);
        tvSessionCount = findViewById(R.id.tvSessionCount);
        tvAvgAccuracy = findViewById(R.id.tvAvgAccuracy);

        // Calendar navigation
        tvMonthYear = findViewById(R.id.tvMonthYear);
        btnPrevMonth = findViewById(R.id.btnPrevMonth);
        btnNextMonth = findViewById(R.id.btnNextMonth);

        // Position accuracy labels
        tvStandingAccuracy = findViewById(R.id.tvStandingAccuracy);
        tvBowingAccuracy = findViewById(R.id.tvBowingAccuracy);
        tvProstrationAccuracy = findViewById(R.id.tvProstrationAccuracy);
        tvSittingAccuracy = findViewById(R.id.tvSittingAccuracy);

        // Chart containers
        movementChartContainer = findViewById(R.id.movementChartContainer);
        recitationChartContainer = findViewById(R.id.recitationChartContainer);

        // Milestone progress
        progressMilestone = findViewById(R.id.progressMilestone);

        // Buttons
        btnProstrationTutorial = findViewById(R.id.btnProstrationTutorial);
        btnRecitationPractice = findViewById(R.id.btnRecitationPractice);
        btnSetReminder = findViewById(R.id.btnSetReminder);

        // Set current month/year
        updateCalendarDisplay();
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupListeners() {
        // Calendar navigation
        btnPrevMonth.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, -1);
            updateCalendarDisplay();
        });

        btnNextMonth.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, 1);
            updateCalendarDisplay();
        });

        // Tutorial/Practice buttons
        btnProstrationTutorial.setOnClickListener(v -> {
            Intent intent = new Intent(ProgressActivity.this, TutorialActivity.class);
            intent.putExtra("prayer_id", "fajr");
            intent.putExtra("step_index", 5); // Index for prostration step
            startActivity(intent);
        });

        btnRecitationPractice.setOnClickListener(v -> {
            Intent intent = new Intent(ProgressActivity.this, PracticeActivity.class);
            intent.putExtra("prayer_id", "fajr");
            intent.putExtra("practice_type", "recitation");
            startActivity(intent);
        });

        btnSetReminder.setOnClickListener(v -> {
            // Show a dialog or navigate to settings to set reminders
            Toast.makeText(this, "سيتم إضافة ميزة التذكير قريباً", Toast.LENGTH_SHORT).show();
        });
    }

    private void loadUserData() {
        if (currentUser == null) {
            Toast.makeText(this, "يرجى تسجيل الدخول لعرض التقدم", Toast.LENGTH_SHORT).show();
            return;
        }

        // Get user's progress data
        mDatabase.child("users").child(currentUser.getUid()).child("progress")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            // Get total practice time
                            Long totalTime = dataSnapshot.child("totalTime").getValue(Long.class);
                            if (totalTime != null) {
                                tvTotalTime.setText(String.valueOf(totalTime));
                            }

                            // Get total sessions
                            Long totalSessions = dataSnapshot.child("totalSessions").getValue(Long.class);
                            if (totalSessions != null) {
                                tvSessionCount.setText(String.valueOf(totalSessions));

                                // Update milestone progress (20 sessions milestone)
                                int milestoneProgress = Math.min(totalSessions.intValue() * 100 / 20, 100);
                                progressMilestone.setProgress(milestoneProgress);
                            }

                            // Load position-specific accuracy
                            updatePositionAccuracy(dataSnapshot);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Error loading progress data: " + databaseError.getMessage());
                    }
                });

        // Get practice sessions to calculate average accuracy and practice dates
        mDatabase.child("users").child(currentUser.getUid()).child("practiceSessions")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            processSessionData(dataSnapshot);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Error loading session data: " + databaseError.getMessage());
                    }
                });

        // Load achievements
        mDatabase.child("users").child(currentUser.getUid()).child("achievements")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            processAchievements(dataSnapshot);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Error loading achievements: " + databaseError.getMessage());
                    }
                });
    }

    private void processSessionData(DataSnapshot dataSnapshot) {
        float totalAccuracy = 0f;
        int sessionsWithAccuracy = 0;
        practiceDates.clear(); // Reset practice dates

        for (DataSnapshot sessionSnapshot : dataSnapshot.getChildren()) {
            // Get session data
            Long timestamp = sessionSnapshot.child("timestamp").getValue(Long.class);
            Double accuracy = sessionSnapshot.child("accuracy").getValue(Double.class);

            if (accuracy != null && accuracy > 0) {
                totalAccuracy += accuracy;
                sessionsWithAccuracy++;
            }

            // Store practice date and accuracy for calendar display
            if (timestamp != null) {
                Date date = new Date(timestamp);
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                String dateStr = sdf.format(date);

                // Use highest accuracy for days with multiple sessions
                if (accuracy != null) {
                    Float existingAccuracy = practiceDates.get(dateStr);
                    if (existingAccuracy == null || accuracy > existingAccuracy) {
                        practiceDates.put(dateStr, accuracy.floatValue());
                    }
                } else {
                    // If no accuracy data, just mark the day as practiced
                    if (!practiceDates.containsKey(dateStr)) {
                        practiceDates.put(dateStr, 0.5f); // Default value for days with practice
                    }
                }
            }
        }

        // Calculate and display average accuracy
        if (sessionsWithAccuracy > 0) {
            float avgAccuracy = totalAccuracy / sessionsWithAccuracy;
            tvAvgAccuracy.setText(String.format(Locale.getDefault(), "%d%%", Math.round(avgAccuracy * 100)));
        } else {
            tvAvgAccuracy.setText("0%");
        }

        // Update calendar view with practice dates
        // This would be implemented if we had a custom calendar view
        // For now, we're using placeholder calendar
    }

    private void processAchievements(DataSnapshot dataSnapshot) {
        // In a full implementation, this would dynamically populate the achievements grid
        // For now, we'll just count achievements and adjust visibility

        int achievementCount = (int) dataSnapshot.getChildrenCount();
        Log.d(TAG, "Achievement count: " + achievementCount);

        // This is a placeholder for achievement processing
        // In a real implementation, we would dynamically update the achievements section
    }

    private void updatePositionAccuracy(DataSnapshot progressData) {
        // In a real app, these would be stored in Firebase
        // For demo purposes, using placeholder values based on overall progress

        // Get overall progress
        Integer overallProgress = progressData.child("overallProgress").getValue(Integer.class);
        if (overallProgress == null) {
            overallProgress = 0;
        }

        // Simulate position-specific accuracy based on overall progress
        // with some variation between positions
        float baseAccuracy = overallProgress / 100f;

        standingAccuracy = Math.min(1f, baseAccuracy * 1.1f); // Slightly better than average
        bowingAccuracy = Math.min(1f, baseAccuracy * 0.9f);   // Slightly worse than average
        prostrationAccuracy = Math.min(1f, baseAccuracy * 0.85f); // Area that needs improvement
        sittingAccuracy = Math.min(1f, baseAccuracy);         // Average accuracy

        // Update UI
        tvStandingAccuracy.setText(String.format(Locale.getDefault(), "%d%%", Math.round(standingAccuracy * 100)));
        tvBowingAccuracy.setText(String.format(Locale.getDefault(), "%d%%", Math.round(bowingAccuracy * 100)));
        tvProstrationAccuracy.setText(String.format(Locale.getDefault(), "%d%%", Math.round(prostrationAccuracy * 100)));
        tvSittingAccuracy.setText(String.format(Locale.getDefault(), "%d%%", Math.round(sittingAccuracy * 100)));

        // Update movement chart with new data
        updateMovementChart();
    }

    private void updateCalendarDisplay() {
        // Format month/year in Arabic
        Locale arabicLocale = new Locale("ar");
        SimpleDateFormat monthYearFormat = new SimpleDateFormat("MMMM yyyy", arabicLocale);
        String monthYear = monthYearFormat.format(currentCalendar.getTime());
        tvMonthYear.setText(monthYear);

        // In a full implementation, this would update a custom calendar view
        // showing practice days and their accuracy levels
    }

    private void setupCharts() {
        // Set up Movement Chart (Bar Chart)
        movementChart = new BarChart(this);
        movementChart.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        movementChartContainer.addView(movementChart);

        configureMovementChart();
        updateMovementChart();

        // Set up Recitation Chart (Line Chart)
        recitationChart = new LineChart(this);
        recitationChart.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        recitationChartContainer.addView(recitationChart);

        configureRecitationChart();
        updateRecitationChart();
    }

    private void configureMovementChart() {
        // Configure chart appearance
        movementChart.getDescription().setEnabled(false);
        movementChart.setDrawGridBackground(false);
        movementChart.setDrawBarShadow(false);

        // Configure X axis
        XAxis xAxis = movementChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);

        // Set custom labels for x-axis
        final String[] positions = new String[]{"القيام", "الركوع", "السجود", "الجلوس"};
        xAxis.setValueFormatter(new IndexAxisValueFormatter(positions));
        xAxis.setGranularity(1f);

        // Configure Y axis
        YAxis leftAxis = movementChart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setAxisMaximum(100f);
        leftAxis.setDrawGridLines(true);

        // Disable right Y axis
        movementChart.getAxisRight().setEnabled(false);

        // Disable legend
        movementChart.getLegend().setEnabled(false);

        // Enable touch gestures
        movementChart.setTouchEnabled(true);
        movementChart.setDragEnabled(true);
        movementChart.setScaleEnabled(true);
    }

    private void updateMovementChart() {
        ArrayList<BarEntry> entries = new ArrayList<>();

        // Add entries for each position
        entries.add(new BarEntry(0, standingAccuracy * 100));
        entries.add(new BarEntry(1, bowingAccuracy * 100));
        entries.add(new BarEntry(2, prostrationAccuracy * 100));
        entries.add(new BarEntry(3, sittingAccuracy * 100));

        BarDataSet dataSet = new BarDataSet(entries, "دقة الحركات");

        // Set colors
        dataSet.setColors(new int[]{
                Color.parseColor("#4CAF50"), // Standing
                Color.parseColor("#2196F3"), // Bowing
                Color.parseColor("#FFC107"), // Prostration
                Color.parseColor("#9C27B0")  // Sitting
        });

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.7f);
        data.setValueTextSize(12f);

        movementChart.setData(data);
        movementChart.invalidate(); // Refresh
    }

    private void configureRecitationChart() {
        // Configure chart appearance
        recitationChart.getDescription().setEnabled(false);
        recitationChart.setDrawGridBackground(false);

        // Configure X axis
        XAxis xAxis = recitationChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);

        // Sample data for last 7 sessions
        final String[] sessions = new String[]{"1", "2", "3", "4", "5", "6", "7"};
        xAxis.setValueFormatter(new IndexAxisValueFormatter(sessions));
        xAxis.setGranularity(1f);

        // Configure Y axis
        YAxis leftAxis = recitationChart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setAxisMaximum(100f);
        leftAxis.setDrawGridLines(true);

        // Disable right Y axis
        recitationChart.getAxisRight().setEnabled(false);

        // Configure legend
        recitationChart.getLegend().setEnabled(false);

        // Enable touch gestures
        recitationChart.setTouchEnabled(true);
        recitationChart.setDragEnabled(true);
        recitationChart.setScaleEnabled(true);
    }

    private void updateRecitationChart() {
        ArrayList<Entry> entries = new ArrayList<>();

        // Simulate recitation progress over time
        // In a real app, this would come from actual session data
        entries.add(new Entry(0, 45f));
        entries.add(new Entry(1, 50f));
        entries.add(new Entry(2, 48f));
        entries.add(new Entry(3, 60f));
        entries.add(new Entry(4, 65f));
        entries.add(new Entry(5, 68f));
        entries.add(new Entry(6, 72f));

        LineDataSet dataSet = new LineDataSet(entries, "دقة التلاوة");
        dataSet.setColor(Color.parseColor("#2196F3"));
        dataSet.setLineWidth(2f);
        dataSet.setCircleColor(Color.parseColor("#2196F3"));
        dataSet.setCircleRadius(4f);
        dataSet.setDrawValues(true);
        dataSet.setValueTextSize(10f);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        LineData data = new LineData(dataSet);
        recitationChart.setData(data);
        recitationChart.invalidate(); // Refresh
    }
}