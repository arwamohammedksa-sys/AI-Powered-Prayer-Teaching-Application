package com.example.android.aipoweredprayerteachingapplication;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Log;
import android.util.Size;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.camera.core.AspectRatio;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraInfo;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.tabs.TabLayout;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseDetection;
import com.google.mlkit.vision.pose.PoseDetector;
import com.google.mlkit.vision.pose.PoseLandmark;
import com.google.mlkit.vision.pose.accurate.AccuratePoseDetectorOptions;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class PracticeActivity extends AppCompatActivity {

    private static final String TAG = "PracticeActivity";
    private static final int REQUEST_CAMERA_PERMISSION = 100;
    private static final int REQUEST_AUDIO_PERMISSION = 101;
    private static final int REQUEST_SPEECH_RECOGNITION = 102;

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private FirebaseUser currentUser;

    // UI components - Toolbar
    private Toolbar toolbar;
    private TextView tvPrayerName;

    // UI components - Tabs
    private TabLayout tabLayout;
    private int currentTab = 0; // 0 for posture, 1 for recitation

    // UI components - Camera and pose detection
    private PreviewView cameraPreview;
    private ImageView poseOverlay;
    private CardView referencePostureCard;
    private ImageView referencePostureImage;
    private CardView accuracyIndicator;
    private TextView tvAccuracyPercentage;

    // UI components - Recitation
    private LinearLayout recitationPracticeLayout;
    private TextView tvRecitationInstructions;
    private TextView tvRecitationText;
    private Button btnPlayReference;
    private ImageView btnRecordVoice;
    private TextView tvRecordingStatus;
    private TextView tvRecordingTime;

    // UI components - Feedback
    private CardView feedbackPanel;
    private TextView tvCurrentFeedback;
    private LinearLayout correctionSuggestionsLayout;
    private TextView tvCorrectionSuggestions;
    private ImageView btnExpandFeedback;
    private Button btnShowTutorial, btnFinishPractice;

    // UI components - Countdown
    private FrameLayout countdownOverlay;
    private TextView tvCountdown;

    // Camera processing
    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    private PoseDetector poseDetector;
    private Executor executor = Executors.newSingleThreadExecutor();
    private boolean processingFrame = false;
    private float poseAccuracy = 0.0f;

    // Recitation processing
    private SpeechRecognizer speechRecognizer;
    private MediaPlayer recitationPlayer;
    private boolean isRecording = false;
    private CountDownTimer recordingTimer;
    private long recordingStartTime;

    // Practice data
    private String prayerId;
    private String prayerName;
    private int currentStepIndex = 0;
    private List<PrayerStep> steps = new ArrayList<>();
    private PrayerStep currentStep;
    private PrayerPosition currentPosition = PrayerPosition.STANDING;
    private PrayerPosition detectedPosition = PrayerPosition.STANDING;

    // Stats tracking
    private int sessionDuration = 0;
    private int correctPostureCount = 0;
    private int totalPostureChecks = 0;
    private Handler statsHandler = new Handler();
    private Runnable statsRunnable;
    private Handler positionCheckHandler = new Handler();
    private Runnable positionCheckRunnable;

    private boolean isInitializingSpeechRecognizer = false;
    private Handler speechRetryHandler = new Handler();

    // For continuous UI updates
    private Handler uiHandler = new Handler(Looper.getMainLooper());
    private PrayerPoseFeedback lastFeedback;
    private Runnable feedbackUpdateRunnable = new Runnable() {
        @Override
        public void run() {
            if (lastFeedback != null) {
                updateFeedbackUI(lastFeedback);
            }
            uiHandler.postDelayed(this, 1000); // Update every second
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_practice);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance("https://ai-powered-prayer-default-rtdb.firebaseio.com/").getReference();
        currentUser = mAuth.getCurrentUser();

        // Get prayer information from intent
        prayerId = getIntent().getStringExtra("prayer_id");
        prayerName = getIntent().getStringExtra("prayer_name");
        currentStepIndex = getIntent().getIntExtra("step_index", 0);

        if (prayerId == null) {
            prayerId = "fajr"; // Default to Fajr if not specified
        }

        if (prayerName == null) {
            prayerName = "صلاة الفجر"; // Default prayer name
        }

        // Initialize UI components
        initializeUI();

        // Setup toolbar
        setupToolbar();

        // Setup tabs
        setupTabs();

        // Request necessary permissions
        requestPermissions();

        // Load prayer steps
        loadPrayerSteps();

        // Setup stats tracking
        setupStatsTracking();

        // Start feedback updates
        uiHandler.post(feedbackUpdateRunnable);
    }

    private void initializeUI() {
        // Toolbar
        toolbar = findViewById(R.id.toolbar);
        tvPrayerName = findViewById(R.id.tvPrayerName);

        // Tabs
        tabLayout = findViewById(R.id.tabLayout);

        // Camera and pose detection
        cameraPreview = findViewById(R.id.cameraPreview);
        poseOverlay = findViewById(R.id.poseOverlay);
        referencePostureCard = findViewById(R.id.referencePostureCard);
        referencePostureImage = findViewById(R.id.referencePostureImage);
        accuracyIndicator = findViewById(R.id.accuracyIndicator);
        tvAccuracyPercentage = findViewById(R.id.tvAccuracyPercentage);

        // Recitation
        recitationPracticeLayout = findViewById(R.id.recitationPracticeLayout);
        tvRecitationInstructions = findViewById(R.id.tvRecitationInstructions);
        tvRecitationText = findViewById(R.id.tvRecitationText);
        btnPlayReference = findViewById(R.id.btnPlayReference);
        btnRecordVoice = findViewById(R.id.btnRecordVoice);
        tvRecordingStatus = findViewById(R.id.tvRecordingStatus);
        tvRecordingTime = findViewById(R.id.tvRecordingTime);

        // Feedback
        feedbackPanel = findViewById(R.id.feedbackPanel);
        tvCurrentFeedback = findViewById(R.id.tvCurrentFeedback);
        correctionSuggestionsLayout = findViewById(R.id.correctionSuggestionsLayout);
        tvCorrectionSuggestions = findViewById(R.id.tvCorrectionSuggestions);
        btnExpandFeedback = findViewById(R.id.btnExpandFeedback);
        btnShowTutorial = findViewById(R.id.btnShowTutorial);
        btnFinishPractice = findViewById(R.id.btnFinishPractice);

        // Countdown
        countdownOverlay = findViewById(R.id.countdownOverlay);
        tvCountdown = findViewById(R.id.tvCountdown);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        tvPrayerName.setText(prayerName);

        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupTabs() {
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int position = tab.getPosition();
                currentTab = position;

                if (position == 0) {
                    // Posture practice
                    cameraPreview.setVisibility(View.VISIBLE);
                    poseOverlay.setVisibility(View.VISIBLE);
                    referencePostureCard.setVisibility(View.VISIBLE);
                    accuracyIndicator.setVisibility(View.VISIBLE);
                    recitationPracticeLayout.setVisibility(View.GONE);

                    // Stop any ongoing recording
                    stopRecording();

                    // Make sure camera is running
                    setupPoseDetection();
                } else {
                    // Recitation practice
                    cameraPreview.setVisibility(View.GONE);
                    poseOverlay.setVisibility(View.GONE);
                    referencePostureCard.setVisibility(View.GONE);
                    accuracyIndicator.setVisibility(View.GONE);
                    recitationPracticeLayout.setVisibility(View.VISIBLE);

                    // Update recitation text if in recitation mode
                    if (currentStep != null) {
                        tvRecitationText.setText(currentStep.getRecitationArabic());
                    }

                    // Setup speech recognition
                    setupSpeechRecognition();
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                // Do nothing
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                // Do nothing
            }
        });
    }

    private void requestPermissions() {
        // Request camera permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
        } else {
            setupPoseDetection();
        }

        // Request audio permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_AUDIO_PERMISSION);
        } else {
            setupSpeechRecognition();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                setupPoseDetection();
            } else {
                Toast.makeText(this, "يلزم الوصول إلى الكاميرا لتحليل الوضعية", Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQUEST_AUDIO_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                setupSpeechRecognition();
            } else {
                Toast.makeText(this, "يلزم الوصول إلى الميكروفون لتحليل التلاوة", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void loadPrayerSteps() {
        // In a real app, you would load this from Firebase or a local database
        // For simplicity, we'll create some sample steps

        // Create sample steps for the selected prayer
        if (prayerId.equals("fajr")) {
            createFajrPrayerSteps();
        } else if (prayerId.equals("dhuhr")) {
            createDhuhrPrayerSteps();
        } else {
            // Default to Fajr steps
            createFajrPrayerSteps();
        }

        // Set current step
        if (currentStepIndex >= 0 && currentStepIndex < steps.size()) {
            currentStep = steps.get(currentStepIndex);
            currentPosition = getPrayerPositionFromStep(currentStep);

            // Load reference image for current position
            loadReferenceImage();

            // Update recitation text if in recitation mode
            if (currentTab == 1 && currentStep != null) {
                tvRecitationText.setText(currentStep.getRecitationArabic());
            }
        }

        // Show countdown to start practice
        startPracticeCountdown();
    }

    private void createFajrPrayerSteps() {
        // Sample steps for Fajr prayer - similar to TutorialActivity
        steps.add(new PrayerStep(
                "النية والتكبير",
                "وضعية القيام",
                "النية للصلاة والبدء بالتكبير",
                "اقف باستقامة متجهاً نحو القبلة. انوِ بقلبك أداء صلاة الفجر لله تعالى، ثم ارفع يديك إلى مستوى أذنيك أو كتفيك وقل \"الله أكبر\".",
                "الله أكبر",
                "Allahu Akbar",
                "الله أكبر",
                "- النية تكون في القلب ولا تُلفظ.\n- يجب أن تكون مستقبلاً للقبلة بكامل جسدك.\n- ارفع يديك حتى تحاذي أطراف أصابعك أذنيك أو كتفيك.",
                "- التلفظ بالنية.\n- رفع اليدين قبل التكبير أو بعده.\n- عدم استقبال القبلة بشكل صحيح.",
                "reference_standing",
                "audio_fajr_step1"
        ));

        steps.add(new PrayerStep(
                "الركوع",
                "وضعية الركوع",
                "الركوع والتسبيح",
                "كبر (الله أكبر) ثم انحن من الخصر إلى الأمام حتى يصبح ظهرك مستوياً موازياً للأرض. ضع يديك على ركبتيك مع فرد الأصابع. انظر إلى موضع سجودك، وقل \"سبحان ربي العظيم\" ثلاث مرات.",
                "سُبْحَانَ رَبِّيَ الْعَظِيمِ",
                "Subhana rabbiyal 'adhim",
                "سبحان ربي العظيم",
                "- يجب أن يكون الظهر مستوياً أفقياً.\n- اليدين مفرودتي الأصابع على الركبتين.\n- قول التسبيح ثلاث مرات على الأقل.",
                "- عدم استواء الظهر (الانحناء الجزئي).\n- النظر إلى الأعلى أثناء الركوع.\n- الإسراع في التسبيح دون الطمأنينة.",
                "reference_ruku",
                "audio_fajr_step4"
        ));

        steps.add(new PrayerStep(
                "السجود",
                "وضعية السجود",
                "السجود والتسبيح",
                "كبر (الله أكبر) ثم انزل إلى السجود، واسجد على سبعة أعضاء: الجبهة مع الأنف، اليدين، الركبتين، وأطراف القدمين. ضع يديك على الأرض بجانب رأسك، وقل \"سبحان ربي الأعلى\" ثلاث مرات.",
                "سُبْحَانَ رَبِّيَ الْأَعْلَى",
                "Subhana rabbiyal a'la",
                "سبحان ربي الأعلى",
                "- السجود على الأعضاء السبعة.\n- توجيه أصابع القدمين واليدين إلى القبلة.\n- المباعدة بين الذراعين والبطن والفخذين.",
                "- وضع المرفقين على الأرض (افتراش الذراعين).\n- رفع القدمين عن الأرض.\n- النقر في السجود (الإسراع فيه).",
                "reference_sujood",
                "audio_fajr_step6"
        ));
    }

    private void createDhuhrPrayerSteps() {
        steps.add(new PrayerStep(
                "النية والتكبير",
                "وضعية القيام",
                "النية للصلاة والبدء بالتكبير",
                "اقف باستقامة متجهاً نحو القبلة. انوِ بقلبك أداء صلاة الفجر لله تعالى، ثم ارفع يديك إلى مستوى أذنيك أو كتفيك وقل \"الله أكبر\".",
                "الله أكبر",
                "Allahu Akbar",
                "الله أكبر",
                "- النية تكون في القلب ولا تُلفظ.\n- يجب أن تكون مستقبلاً للقبلة بكامل جسدك.\n- ارفع يديك حتى تحاذي أطراف أصابعك أذنيك أو كتفيك.",
                "- التلفظ بالنية.\n- رفع اليدين قبل التكبير أو بعده.\n- عدم استقبال القبلة بشكل صحيح.",
                "reference_standing",
                "audio_fajr_step1"
        ));

        steps.add(new PrayerStep(
                "الركوع",
                "وضعية الركوع",
                "الركوع والتسبيح",
                "كبر (الله أكبر) ثم انحن من الخصر إلى الأمام حتى يصبح ظهرك مستوياً موازياً للأرض. ضع يديك على ركبتيك مع فرد الأصابع. انظر إلى موضع سجودك، وقل \"سبحان ربي العظيم\" ثلاث مرات.",
                "سُبْحَانَ رَبِّيَ الْعَظِيمِ",
                "Subhana rabbiyal 'adhim",
                "سبحان ربي العظيم",
                "- يجب أن يكون الظهر مستوياً أفقياً.\n- اليدين مفرودتي الأصابع على الركبتين.\n- قول التسبيح ثلاث مرات على الأقل.",
                "- عدم استواء الظهر (الانحناء الجزئي).\n- النظر إلى الأعلى أثناء الركوع.\n- الإسراع في التسبيح دون الطمأنينة.",
                "reference_ruku",
                "audio_fajr_step4"
        ));

        steps.add(new PrayerStep(
                "السجود",
                "وضعية السجود",
                "السجود والتسبيح",
                "كبر (الله أكبر) ثم انزل إلى السجود، واسجد على سبعة أعضاء: الجبهة مع الأنف، اليدين، الركبتين، وأطراف القدمين. ضع يديك على الأرض بجانب رأسك، وقل \"سبحان ربي الأعلى\" ثلاث مرات.",
                "سُبْحَانَ رَبِّيَ الْأَعْلَى",
                "Subhana rabbiyal a'la",
                "سبحان ربي الأعلى",
                "- السجود على الأعضاء السبعة.\n- توجيه أصابع القدمين واليدين إلى القبلة.\n- المباعدة بين الذراعين والبطن والفخذين.",
                "- وضع المرفقين على الأرض (افتراش الذراعين).\n- رفع القدمين عن الأرض.\n- النقر في السجود (الإسراع فيه).",
                "reference_sujood",
                "audio_fajr_step6"
        ));
    }


    private PrayerPosition getPrayerPositionFromStep(PrayerStep step) {
        String positionName = step.getPrayerPartName().toLowerCase();

        if (positionName.contains("القيام")) {
            return PrayerPosition.STANDING;
        } else if (positionName.contains("الركوع")) {
            return PrayerPosition.RUKU;
        } else if (positionName.contains("السجود")) {
            return PrayerPosition.SUJOOD;
        } else if (positionName.contains("الجلوس")) {
            return PrayerPosition.SITTING;
        } else {
            return PrayerPosition.STANDING; // Default
        }
    }

    private void loadReferenceImage() {
        // Load reference image based on current position
        int resourceId;

        switch (currentPosition) {
            case STANDING:
                resourceId = R.drawable.reference_standing;
                break;
            case RUKU:
                resourceId = R.drawable.reference_ruku;
                break;
            case SUJOOD:
                resourceId = R.drawable.reference_sujood;
                break;
            case SITTING:
                resourceId = R.drawable.reference_sitting;
                break;
            default:
                resourceId = R.drawable.reference_standing;
                break;
        }

        referencePostureImage.setImageResource(resourceId);
    }

    private void startPracticeCountdown() {
        countdownOverlay.setVisibility(View.VISIBLE);

        new CountDownTimer(3000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int secondsRemaining = (int) (millisUntilFinished / 1000) + 1;
                tvCountdown.setText(String.valueOf(secondsRemaining));
            }

            @Override
            public void onFinish() {
                countdownOverlay.setVisibility(View.GONE);

                // Start camera preview and pose detection
                if (currentTab == 0) {
                    setupPoseDetection();
                }
            }
        }.start();
    }

    private void setupPoseDetection() {
        // Check if we have camera permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // Initialize pose detector if not already done
        if (poseDetector == null) {
            AccuratePoseDetectorOptions options = new AccuratePoseDetectorOptions.Builder()
                    .setDetectorMode(AccuratePoseDetectorOptions.STREAM_MODE)
                    // إزالة سطر setModelComplexity غير المدعوم
                    .build();

            poseDetector = PoseDetection.getClient(options);
        }

        // Setup camera
        cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindCameraUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Error setting up camera: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(this));

        positionCheckRunnable = new Runnable() {
            @Override
            public void run() {
                // If we have detected a new position, update the reference image
                if (detectedPosition != currentPosition) {
                    currentPosition = detectedPosition;
                    loadReferenceImage();
                    Log.d(TAG, "Periodic check updated reference image to: " + currentPosition);
                }
                positionCheckHandler.postDelayed(this, 2000); // Check every 2 seconds
            }
        };
        positionCheckHandler.postDelayed(positionCheckRunnable, 2000);
    }

    private void bindCameraUseCases(ProcessCameraProvider cameraProvider) {
        // Log available cameras
        try {
            for (CameraInfo cameraInfo : cameraProvider.getAvailableCameraInfos()) {
                Log.d(TAG, "Available camera: " + cameraInfo);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error checking cameras: " + e.getMessage());
        }

        // Setup preview use case
        Preview preview = new Preview.Builder()
                .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                .build();

        preview.setSurfaceProvider(cameraPreview.getSurfaceProvider());

        // Setup image analysis use case
        // استخدم إما Resolution أو AspectRatio، وليس كلاهما
        ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                // .setTargetAspectRatio(AspectRatio.RATIO_4_3) // تعليق هذا السطر
                .setTargetResolution(new Size(640, 480)) // استخدم هذا فقط
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                .build();

        imageAnalysis.setAnalyzer(executor, this::analyzePose);

        // استخدم نهج أكثر مرونة للكاميرا
        CameraSelector cameraSelector;
        try {
            // استخدم الكاميرا الخلفية بدلاً من الأمامية نظراً للخطأ السابق
            cameraSelector = new CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                    .build();

            // تحقق مما إذا كانت الكاميرا المحددة متاحة
            if (cameraProvider.hasCamera(cameraSelector)) {
                Log.d(TAG, "Back camera is available");
            } else {
                // إذا كانت الكاميرا الخلفية غير متاحة، استخدم محدد الكاميرا الافتراضي
                Log.d(TAG, "No back camera available, using default");
                cameraSelector = new CameraSelector.Builder().build();
            }
        } catch (Exception e) {
            Log.w(TAG, "Error selecting camera: " + e.getMessage());
            // استخدم الكاميرا الافتراضية
            cameraSelector = new CameraSelector.Builder().build();
        }

        try {
            // قم بإلغاء ارتباط أي استخدامات للكاميرا قبل إعادة الربط
            cameraProvider.unbindAll();

            // ربط حالات الاستخدام بالكاميرا
            Camera camera = cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageAnalysis);

            Log.d(TAG, "Camera bound successfully");

        } catch (Exception e) {
            Log.e(TAG, "Use case binding failed", e);
        }
    }

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void analyzePose(ImageProxy imageProxy) {
        if (processingFrame) {
            imageProxy.close();
            return;
        }

        processingFrame = true;

        try {
            @SuppressWarnings("UnsafeOptInUsageError")
            InputImage image = InputImage.fromMediaImage(
                    imageProxy.getImage(),
                    imageProxy.getImageInfo().getRotationDegrees()
            );

            // Process the image with ML Kit
            poseDetector.process(image)
                    .addOnSuccessListener(pose -> {
                        // Process pose landmarks
                        processPoseLandmarks(pose, imageProxy.getWidth(), imageProxy.getHeight());
                        processingFrame = false;
                        imageProxy.close();
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Pose detection failed: " + e.getMessage());
                        processingFrame = false;
                        imageProxy.close();
                    });
        } catch (Exception e) {
            Log.e(TAG, "Error in analyzePose: " + e.getMessage());
            processingFrame = false;
            imageProxy.close();
        }
    }

    private void processPoseLandmarks(Pose pose, int width, int height) {
        List<PoseLandmark> landmarks = pose.getAllPoseLandmarks();
        if (landmarks.isEmpty()) {
            return;
        }

        // Draw landmarks on overlay
        drawPoseOverlay(landmarks, width, height);

        // Detect prayer position based on pose
        detectedPosition = detectPrayerPosition(landmarks);

        // Compare with reference pose
        PrayerPoseFeedback feedback = analyzePoseAccuracy(landmarks, currentPosition);
        lastFeedback = feedback; // Store feedback for UI updates

        // Update UI with feedback
        runOnUiThread(() -> updateFeedbackUI(feedback));
    }

    private void drawPoseOverlay(List<PoseLandmark> landmarks, int width, int height) {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        // Clear previous drawing
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);

        // Paint for drawing landmarks
        Paint landmarkPaint = new Paint();
        landmarkPaint.setColor(Color.GREEN);
        landmarkPaint.setStrokeWidth(6f);
        landmarkPaint.setStyle(Paint.Style.FILL);

        // Paint for drawing connecting lines
        Paint linePaint = new Paint();
        linePaint.setColor(Color.GREEN);
        linePaint.setStrokeWidth(3f);
        linePaint.setStyle(Paint.Style.STROKE);

        // Special paint for angle indicators
        Paint anglePaint = new Paint();
        anglePaint.setColor(Color.YELLOW);
        anglePaint.setTextSize(30f);
        anglePaint.setStyle(Paint.Style.FILL);

        // Draw landmarks
        for (PoseLandmark landmark : landmarks) {
            canvas.drawCircle(landmark.getPosition().x, landmark.getPosition().y, 8f, landmarkPaint);
        }

        // Draw connections
        drawPoseConnections(canvas, landmarks, linePaint);

        // Draw important angles for position detection
        drawAngleIndicators(canvas, landmarks, anglePaint);

        // Update overlay ImageView on UI thread
        runOnUiThread(() -> {
            poseOverlay.setImageBitmap(bitmap);
        });
    }

    private void drawAngleIndicators(Canvas canvas, List<PoseLandmark> landmarks, Paint paint) {
        // Draw critical angles for different positions

        // Draw spine angle for standing and ruku
        PoseLandmark nose = getLandmarkByType(landmarks, PoseLandmark.NOSE);
        PoseLandmark leftShoulder = getLandmarkByType(landmarks, PoseLandmark.LEFT_SHOULDER);
        PoseLandmark leftHip = getLandmarkByType(landmarks, PoseLandmark.LEFT_HIP);
        PoseLandmark leftKnee = getLandmarkByType(landmarks, PoseLandmark.LEFT_KNEE);

        if (nose != null && leftShoulder != null && leftHip != null) {
            double spineAngle = calculateAngle(
                    nose.getPosition().x, nose.getPosition().y,
                    leftShoulder.getPosition().x, leftShoulder.getPosition().y,
                    leftHip.getPosition().x, leftHip.getPosition().y
            );

            // Draw spine angle text
            canvas.drawText(String.format(Locale.getDefault(), "%.1f°", spineAngle),
                    leftShoulder.getPosition().x + 20,
                    leftShoulder.getPosition().y,
                    paint);
        }

        // Draw knee angle for sitting and sujood
        if (leftHip != null && leftKnee != null) {
            PoseLandmark leftAnkle = getLandmarkByType(landmarks, PoseLandmark.LEFT_ANKLE);
            if (leftAnkle != null) {
                double kneeAngle = calculateAngle(
                        leftHip.getPosition().x, leftHip.getPosition().y,
                        leftKnee.getPosition().x, leftKnee.getPosition().y,
                        leftAnkle.getPosition().x, leftAnkle.getPosition().y
                );

                // Draw knee angle text
                canvas.drawText(String.format(Locale.getDefault(), "%.1f°", kneeAngle),
                        leftKnee.getPosition().x + 20,
                        leftKnee.getPosition().y,
                        paint);
            }
        }
    }

    private void drawPoseConnections(Canvas canvas, List<PoseLandmark> landmarks, Paint paint) {
        // Helper method to get landmark safely
        // Draw connections between landmarks

        // BODY CONNECTIONS

        // Face
        PoseLandmark nose = getLandmarkByType(landmarks, PoseLandmark.NOSE);
        PoseLandmark leftEye = getLandmarkByType(landmarks, PoseLandmark.LEFT_EYE);
        PoseLandmark rightEye = getLandmarkByType(landmarks, PoseLandmark.RIGHT_EYE);
        PoseLandmark leftEar = getLandmarkByType(landmarks, PoseLandmark.LEFT_EAR);
        PoseLandmark rightEar = getLandmarkByType(landmarks, PoseLandmark.RIGHT_EAR);

        drawLine(canvas, nose, leftEye, paint);
        drawLine(canvas, nose, rightEye, paint);
        drawLine(canvas, leftEye, leftEar, paint);
        drawLine(canvas, rightEye, rightEar, paint);

        // Torso
        PoseLandmark leftShoulder = getLandmarkByType(landmarks, PoseLandmark.LEFT_SHOULDER);
        PoseLandmark rightShoulder = getLandmarkByType(landmarks, PoseLandmark.RIGHT_SHOULDER);
        PoseLandmark leftHip = getLandmarkByType(landmarks, PoseLandmark.LEFT_HIP);
        PoseLandmark rightHip = getLandmarkByType(landmarks, PoseLandmark.RIGHT_HIP);

        drawLine(canvas, leftShoulder, rightShoulder, paint);
        drawLine(canvas, leftShoulder, leftHip, paint);
        drawLine(canvas, rightShoulder, rightHip, paint);
        drawLine(canvas, leftHip, rightHip, paint);

        // Arms
        PoseLandmark leftElbow = getLandmarkByType(landmarks, PoseLandmark.LEFT_ELBOW);
        PoseLandmark rightElbow = getLandmarkByType(landmarks, PoseLandmark.RIGHT_ELBOW);
        PoseLandmark leftWrist = getLandmarkByType(landmarks, PoseLandmark.LEFT_WRIST);
        PoseLandmark rightWrist = getLandmarkByType(landmarks, PoseLandmark.RIGHT_WRIST);

        drawLine(canvas, leftShoulder, leftElbow, paint);
        drawLine(canvas, leftElbow, leftWrist, paint);
        drawLine(canvas, rightShoulder, rightElbow, paint);
        drawLine(canvas, rightElbow, rightWrist, paint);

        // Legs
        PoseLandmark leftKnee = getLandmarkByType(landmarks, PoseLandmark.LEFT_KNEE);
        PoseLandmark rightKnee = getLandmarkByType(landmarks, PoseLandmark.RIGHT_KNEE);
        PoseLandmark leftAnkle = getLandmarkByType(landmarks, PoseLandmark.LEFT_ANKLE);
        PoseLandmark rightAnkle = getLandmarkByType(landmarks, PoseLandmark.RIGHT_ANKLE);

        drawLine(canvas, leftHip, leftKnee, paint);
        drawLine(canvas, leftKnee, leftAnkle, paint);
        drawLine(canvas, rightHip, rightKnee, paint);
        drawLine(canvas, rightKnee, rightAnkle, paint);
    }

    private void drawLine(Canvas canvas, PoseLandmark start, PoseLandmark end, Paint paint) {
        if (start != null && end != null) {
            canvas.drawLine(
                    start.getPosition().x, start.getPosition().y,
                    end.getPosition().x, end.getPosition().y,
                    paint
            );
        }
    }

    private PoseLandmark getLandmarkByType(List<PoseLandmark> landmarks, int type) {
        for (PoseLandmark landmark : landmarks) {
            if (landmark.getLandmarkType() == type) {
                return landmark;
            }
        }
        return null;
    }

    private PrayerPosition detectPrayerPosition(List<PoseLandmark> landmarks) {
        // Get key landmarks
        PoseLandmark nose = getLandmarkByType(landmarks, PoseLandmark.NOSE);
        PoseLandmark leftShoulder = getLandmarkByType(landmarks, PoseLandmark.LEFT_SHOULDER);
        PoseLandmark rightShoulder = getLandmarkByType(landmarks, PoseLandmark.RIGHT_SHOULDER);
        PoseLandmark leftHip = getLandmarkByType(landmarks, PoseLandmark.LEFT_HIP);
        PoseLandmark rightHip = getLandmarkByType(landmarks, PoseLandmark.RIGHT_HIP);
        PoseLandmark leftKnee = getLandmarkByType(landmarks, PoseLandmark.LEFT_KNEE);
        PoseLandmark rightKnee = getLandmarkByType(landmarks, PoseLandmark.RIGHT_KNEE);
        PoseLandmark leftAnkle = getLandmarkByType(landmarks, PoseLandmark.LEFT_ANKLE);
        PoseLandmark rightAnkle = getLandmarkByType(landmarks, PoseLandmark.RIGHT_ANKLE);

        // Return default if missing critical landmarks
        if (nose == null || leftShoulder == null || leftHip == null || leftKnee == null) {
            return PrayerPosition.STANDING; // Default
        }

        // Calculate spine angle (upper body)
        double upperSpineAngle = calculateVerticalAngle(nose, leftShoulder);
        double lowerSpineAngle = calculateVerticalAngle(leftShoulder, leftHip);

        // Calculate knee angle
        double kneeAngle = 180.0;
        if (leftHip != null && leftKnee != null && leftAnkle != null) {
            kneeAngle = calculateAngle(
                    leftHip.getPosition().x, leftHip.getPosition().y,
                    leftKnee.getPosition().x, leftKnee.getPosition().y,
                    leftAnkle.getPosition().x, leftAnkle.getPosition().y
            );
        }

        // Calculate relative heights
        float noseHeight = nose.getPosition().y;
        float shoulderHeight = (leftShoulder.getPosition().y + rightShoulder.getPosition().y) / 2;
        float hipHeight = (leftHip.getPosition().y + rightHip.getPosition().y) / 2;
        float kneeHeight = (leftKnee.getPosition().y + rightKnee.getPosition().y) / 2;
        float ankleHeight = (leftAnkle.getPosition().y + rightAnkle.getPosition().y) / 2;

        // Log key values for debugging
        Log.d(TAG, String.format("Upper spine angle: %.2f, Lower spine angle: %.2f, Knee angle: %.2f",
                upperSpineAngle, lowerSpineAngle, kneeAngle));
        Log.d(TAG, String.format("Relative heights - Nose: %.1f, Shoulder: %.1f, Hip: %.1f, Knee: %.1f, Ankle: %.1f",
                noseHeight, shoulderHeight, hipHeight, kneeHeight, ankleHeight));

        // DECISION TREE for position detection

        // SUJOOD (prostration) - Nose is lowest, and close to the ground
        if (noseHeight > hipHeight && noseHeight > kneeHeight && Math.abs(kneeAngle - 90) < 45) {
            Log.d(TAG, "Detected SUJOOD position");
            return PrayerPosition.SUJOOD;
        }

        // RUKU (bowing) - Back is horizontal (spine angle close to 90 degrees)
        if (Math.abs(lowerSpineAngle - 90) < 30 && upperSpineAngle > 45 && upperSpineAngle < 135) {
            Log.d(TAG, "Detected RUKU position");
            return PrayerPosition.RUKU;
        }

        // SITTING - Knee angle is acute and hips are lower
        if (kneeAngle < 120 && hipHeight > shoulderHeight && Math.abs(upperSpineAngle) < 30) {
            Log.d(TAG, "Detected SITTING position");
            return PrayerPosition.SITTING;
        }

        // STANDING (default) - Spine is vertical
        if (Math.abs(upperSpineAngle) < 30 && Math.abs(lowerSpineAngle) < 30) {
            Log.d(TAG, "Detected STANDING position");
            return PrayerPosition.STANDING;
        }

        // If no clear position is detected, return the default
        Log.d(TAG, "No clear position detected, defaulting to STANDING");
        return PrayerPosition.STANDING;
    }

    private PrayerPoseFeedback analyzePoseAccuracy(List<PoseLandmark> landmarks, PrayerPosition targetPosition) {
        PrayerPoseFeedback feedback = new PrayerPoseFeedback();
        List<String> corrections = new ArrayList<>();
        float totalAccuracy = 1.0f; // Start with perfect score and subtract for errors

        // First check if the detected position matches the target position
        if (detectedPosition != targetPosition) {
            corrections.add(String.format("أنت في وضعية %s بينما يجب أن تكون في وضعية %s",
                    getArabicPositionName(detectedPosition), getArabicPositionName(targetPosition)));
            totalAccuracy -= 0.5f; // Major deduction for wrong position
        }

        if (detectedPosition != currentPosition) {
            currentPosition = detectedPosition;
            runOnUiThread(() -> {
                loadReferenceImage();
            });
        }

        // Get key landmarks
        PoseLandmark nose = getLandmarkByType(landmarks, PoseLandmark.NOSE);
        PoseLandmark leftShoulder = getLandmarkByType(landmarks, PoseLandmark.LEFT_SHOULDER);
        PoseLandmark rightShoulder = getLandmarkByType(landmarks, PoseLandmark.RIGHT_SHOULDER);
        PoseLandmark leftElbow = getLandmarkByType(landmarks, PoseLandmark.LEFT_ELBOW);
        PoseLandmark rightElbow = getLandmarkByType(landmarks, PoseLandmark.RIGHT_ELBOW);
        PoseLandmark leftWrist = getLandmarkByType(landmarks, PoseLandmark.LEFT_WRIST);
        PoseLandmark rightWrist = getLandmarkByType(landmarks, PoseLandmark.RIGHT_WRIST);
        PoseLandmark leftHip = getLandmarkByType(landmarks, PoseLandmark.LEFT_HIP);
        PoseLandmark rightHip = getLandmarkByType(landmarks, PoseLandmark.RIGHT_HIP);
        PoseLandmark leftKnee = getLandmarkByType(landmarks, PoseLandmark.LEFT_KNEE);
        PoseLandmark rightKnee = getLandmarkByType(landmarks, PoseLandmark.RIGHT_KNEE);
        PoseLandmark leftAnkle = getLandmarkByType(landmarks, PoseLandmark.LEFT_ANKLE);
        PoseLandmark rightAnkle = getLandmarkByType(landmarks, PoseLandmark.RIGHT_ANKLE);
        PoseLandmark leftEar = getLandmarkByType(landmarks, PoseLandmark.LEFT_EAR);
        PoseLandmark rightEar = getLandmarkByType(landmarks, PoseLandmark.RIGHT_EAR);

        // Analyze specific aspects of each position
        switch (targetPosition) {
            case STANDING:
                // Check if body is upright
                if (leftShoulder != null && leftHip != null) {
                    double spineAngle = calculateVerticalAngle(leftShoulder, leftHip);
                    if (Math.abs(spineAngle) > 15) {
                        corrections.add("قف باستقامة أكثر مع شد عضلات البطن");
                        totalAccuracy -= 0.2f;
                    }
                }

                // Check hands position for standing (should be on chest)
                if (leftWrist != null && rightWrist != null && leftShoulder != null && rightShoulder != null) {
                    boolean handsNearChest = areHandsOnChest(leftWrist, rightWrist, leftShoulder, rightShoulder);
                    if (!handsNearChest) {
                        corrections.add("ضع يديك على صدرك، اليمنى فوق اليسرى");
                        totalAccuracy -= 0.2f;
                    }
                }

                // Check head position (should be looking slightly down)
                if (nose != null && leftShoulder != null) {
                    boolean isHeadCorrect = isHeadPositionCorrect(nose, leftShoulder);
                    if (!isHeadCorrect) {
                        corrections.add("انظر إلى موضع السجود");
                        totalAccuracy -= 0.1f;
                    }
                }
                break;

            case RUKU:
                // Check if back is horizontal
                if (leftShoulder != null && leftHip != null) {
                    double backAngle = calculateHorizontalAngle(leftShoulder, leftHip);
                    if (Math.abs(backAngle - 90) > 15) {
                        corrections.add("اجعل ظهرك موازيًا للأرض");
                        totalAccuracy -= 0.3f;
                    }
                }

                // Check hands on knees
                if (leftWrist != null && leftKnee != null) {
                    float distance = calculateDistance(leftWrist, leftKnee);
                    if (distance > 200) { // Threshold value, adjust as needed
                        corrections.add("ضع يديك على ركبتيك مع فرد الأصابع");
                        totalAccuracy -= 0.2f;
                    }
                }

                // Check head alignment with back
                if (nose != null && leftShoulder != null && leftHip != null) {
                    boolean isHeadAligned = isHeadAlignedWithBack(nose, leftShoulder, leftHip);
                    if (!isHeadAligned) {
                        corrections.add("اجعل رأسك مستقيمًا مع ظهرك، لا ترفعه ولا تخفضه");
                        totalAccuracy -= 0.1f;
                    }
                }
                break;

            case SUJOOD:
                // Check if forehead is near the ground (lowest point)
                if (nose != null && leftAnkle != null) {
                    float headHeight = nose.getPosition().y;
                    float ankleHeight = leftAnkle.getPosition().y;

                    if (headHeight < ankleHeight - 100) { // Head should be lower than ankles
                        corrections.add("خفض رأسك أكثر ليكون جبينك وأنفك ملامسين للأرض");
                        totalAccuracy -= 0.3f;
                    }
                }

                // Check hands position
                if (leftWrist != null && leftEar != null) {
                    boolean areHandsNearHead = areHandsNearHead(leftWrist, rightWrist, leftEar);
                    if (!areHandsNearHead) {
                        corrections.add("ضع يديك على الأرض بجانب رأسك");
                        totalAccuracy -= 0.2f;
                    }
                }

                // Check knee position (should be bent)
                if (leftHip != null && leftKnee != null && leftAnkle != null) {
                    double kneeAngle = calculateAngle(
                            leftHip.getPosition().x, leftHip.getPosition().y,
                            leftKnee.getPosition().x, leftKnee.getPosition().y,
                            leftAnkle.getPosition().x, leftAnkle.getPosition().y
                    );

                    if (kneeAngle > 120) { // Knees should be bent
                        corrections.add("تأكد من ثني ركبتيك بشكل صحيح");
                        totalAccuracy -= 0.15f;
                    }
                }
                break;

            case SITTING:
                // Check sitting posture
                if (leftHip != null && leftKnee != null && leftAnkle != null) {
                    double kneeAngle = calculateAngle(
                            leftHip.getPosition().x, leftHip.getPosition().y,
                            leftKnee.getPosition().x, leftKnee.getPosition().y,
                            leftAnkle.getPosition().x, leftAnkle.getPosition().y
                    );

                    if (kneeAngle > 100) { // Knees should be bent in sitting
                        corrections.add("اجلس على رجلك اليسرى وانصب القدم اليمنى");
                        totalAccuracy -= 0.3f;
                    }
                }

                // Check upper body posture (should be upright)
                if (nose != null && leftShoulder != null && leftHip != null) {
                    double upperSpineAngle = calculateVerticalAngle(nose, leftShoulder);
                    if (Math.abs(upperSpineAngle) > 20) {
                        corrections.add("حافظ على استقامة ظهرك أثناء الجلوس");
                        totalAccuracy -= 0.2f;
                    }
                }

                // Check hands on thighs
                if (leftWrist != null && leftKnee != null && leftHip != null) {
                    boolean handsOnThighs = isHandNearThigh(leftWrist, leftHip, leftKnee);
                    if (!handsOnThighs) {
                        corrections.add("ضع يديك على فخذيك");
                        totalAccuracy -= 0.2f;
                    }
                }
                break;
        }

        // Ensure accuracy is within 0-1 range
        totalAccuracy = Math.max(0f, totalAccuracy);

        // Update stats
        if (totalAccuracy > 0.8f) {
            correctPostureCount++;
        }
        totalPostureChecks++;

        // Update average accuracy
        poseAccuracy = totalAccuracy;

        // Set feedback properties
        feedback.setCorrections(corrections);
        feedback.setAccuracy(totalAccuracy);
        feedback.setCorrect(corrections.isEmpty());

        return feedback;
    }

    // Helper methods for position analysis

    private double calculateAngle(float x1, float y1, float x2, float y2, float x3, float y3) {
        // Calculate the angle between three points (angle at p2)
        double angle1 = Math.atan2(y1 - y2, x1 - x2);
        double angle2 = Math.atan2(y3 - y2, x3 - x2);

        double result = Math.toDegrees(angle2 - angle1);

        // Normalize result to 0-180
        result = Math.abs(result);
        if (result > 180) result = 360 - result;

        return result;
    }

    private double calculateVerticalAngle(PoseLandmark top, PoseLandmark bottom) {
        double dx = top.getPosition().x - bottom.getPosition().x;
        double dy = top.getPosition().y - bottom.getPosition().y;
        return Math.toDegrees(Math.atan2(dx, dy));
    }

    private double calculateHorizontalAngle(PoseLandmark front, PoseLandmark back) {
        double dx = front.getPosition().x - back.getPosition().x;
        double dy = front.getPosition().y - back.getPosition().y;
        return Math.toDegrees(Math.atan2(dy, dx));
    }

    private float calculateDistance(PoseLandmark landmark1, PoseLandmark landmark2) {
        float dx = landmark1.getPosition().x - landmark2.getPosition().x;
        float dy = landmark1.getPosition().y - landmark2.getPosition().y;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private boolean areHandsOnChest(PoseLandmark leftWrist, PoseLandmark rightWrist,
                                    PoseLandmark leftShoulder, PoseLandmark rightShoulder) {
        // Calculate chest area boundaries
        float chestTop = (leftShoulder.getPosition().y + rightShoulder.getPosition().y) / 2;
        float chestBottom = chestTop + 200; // Approximate chest height
        float chestLeft = Math.min(leftShoulder.getPosition().x, rightShoulder.getPosition().x);
        float chestRight = Math.max(leftShoulder.getPosition().x, rightShoulder.getPosition().x);

        // Check if hands are in chest area
        boolean leftHandOnChest = leftWrist.getPosition().y > chestTop &&
                leftWrist.getPosition().y < chestBottom &&
                leftWrist.getPosition().x > chestLeft &&
                leftWrist.getPosition().x < chestRight;

        boolean rightHandOnChest = rightWrist.getPosition().y > chestTop &&
                rightWrist.getPosition().y < chestBottom &&
                rightWrist.getPosition().x > chestLeft &&
                rightWrist.getPosition().x < chestRight;

        return leftHandOnChest && rightHandOnChest;
    }

    private boolean isHeadPositionCorrect(PoseLandmark nose, PoseLandmark shoulder) {
        // For standing position, head should be slightly tilted down
        return nose.getPosition().y < shoulder.getPosition().y;
    }

    private boolean isHeadAlignedWithBack(PoseLandmark nose, PoseLandmark shoulder, PoseLandmark hip) {
        // Calculate back angle
        double backAngle = calculateHorizontalAngle(shoulder, hip);

        // Calculate head-to-back angle
        double headAngle = calculateHorizontalAngle(nose, shoulder);

        // Check if angles are similar (head aligned with back)
        return Math.abs(backAngle - headAngle) < 15;
    }

    private boolean areHandsNearHead(PoseLandmark leftWrist, PoseLandmark rightWrist, PoseLandmark ear) {
        // For sujood position, hands should be near the head
        float maxDistance = 250; // Adjust as needed

        float leftDistance = calculateDistance(leftWrist, ear);
        float rightDistance = rightWrist != null ? calculateDistance(rightWrist, ear) : Float.MAX_VALUE;

        return leftDistance < maxDistance && rightDistance < maxDistance;
    }

    private boolean isHandNearThigh(PoseLandmark wrist, PoseLandmark hip, PoseLandmark knee) {
        // Calculate thigh midpoint
        float thighMidX = (hip.getPosition().x + knee.getPosition().x) / 2;
        float thighMidY = (hip.getPosition().y + knee.getPosition().y) / 2;

        // Calculate distance from wrist to thigh midpoint
        float dx = wrist.getPosition().x - thighMidX;
        float dy = wrist.getPosition().y - thighMidY;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        // Thigh length for reference
        float thighLength = calculateDistance(hip, knee);

        // Hand should be within a certain distance of thigh
        return distance < thighLength * 0.6;
    }

    private String getArabicPositionName(PrayerPosition position) {
        if (position == null) {
            return "غير معروف"; // Unknown
        }

        switch (position) {
            case STANDING:
                return "القيام";
            case RUKU:
                return "الركوع";
            case SUJOOD:
                return "السجود";
            case SITTING:
                return "الجلوس";
            default:
                return "غير معروف";
        }
    }

    private void updateFeedbackUI(PrayerPoseFeedback feedback) {
        // Update accuracy indicator
        tvAccuracyPercentage.setText(Math.round(feedback.getAccuracy() * 100) + "%");

        // Color code based on accuracy
        int color;
        if (feedback.getAccuracy() >= 0.8f) {
            color = ContextCompat.getColor(this, R.color.colorHighAccuracy);
        } else if (feedback.getAccuracy() >= 0.5f) {
            color = ContextCompat.getColor(this, R.color.colorMediumAccuracy);
        } else {
            color = ContextCompat.getColor(this, R.color.colorLowAccuracy);
        }
        accuracyIndicator.setCardBackgroundColor(color);

        // Update feedback text
        if (feedback.isCorrect()) {
            tvCurrentFeedback.setText("أحسنت! الوضعية صحيحة.");
            // Hide correction suggestions
            correctionSuggestionsLayout.setVisibility(View.GONE);
        } else {
            // Show main feedback
            if (detectedPosition != currentPosition) {
                tvCurrentFeedback.setText(String.format("الوضعية غير صحيحة. أنت في وضعية %s بينما يجب أن تكون في وضعية %s",
                        getArabicPositionName(detectedPosition),
                        getArabicPositionName(currentPosition)));
            } else {
                tvCurrentFeedback.setText("هناك بعض النقاط التي تحتاج إلى تحسين:");
            }

            // Show correction suggestions
            correctionSuggestionsLayout.setVisibility(View.VISIBLE);
            StringBuilder suggestions = new StringBuilder();
            List<String> corrections = feedback.getCorrections();
            for (int i = 0; i < corrections.size(); i++) {
                suggestions.append(i + 1).append(". ").append(corrections.get(i)).append("\n");
            }
            tvCorrectionSuggestions.setText(suggestions.toString());
        }
    }
    private boolean isSpeechRecognitionAvailable() {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> activities = pm.queryIntentActivities(
                new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH), 0);
        boolean isAvailable = activities.size() != 0;

        if (!isAvailable) {
            Log.e(TAG, "Speech recognition is not available on this device");
        }

        return isAvailable;
    }
    private void setupSpeechRecognition() {
        // Check if we have audio permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // Check if speech recognition is available on this device
        try {
            PackageManager pm = getPackageManager();
            List<ResolveInfo> activities = pm.queryIntentActivities(
                    new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH), 0);
            boolean isAvailable = activities.size() != 0;

            if (!isAvailable) {
                Log.e(TAG, "Speech recognition is not available on this device");
                Toast.makeText(this, "التعرف على الكلام غير متاح على هذا الجهاز", Toast.LENGTH_LONG).show();
                return;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error checking speech recognition availability", e);
        }

        // Initialize speech recognizer if not already done
        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
                Log.d(TAG, "SpeechRecognizer created successfully");
                setupRecognitionListener();
            }

            // Setup recording button
            btnRecordVoice.setOnClickListener(v -> {
                if (!isRecording) {
                    startRecording();
                } else {
                    stopRecording();
                }
            });

            // Setup reference audio playback
            btnPlayReference.setOnClickListener(v -> {
                playReferenceRecitation();
            });
        } catch (Exception e) {
            Log.e(TAG, "Error creating SpeechRecognizer: " + e.getMessage(), e);
            Toast.makeText(this, "فشل في تهيئة التعرف على الكلام: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void startRecording() {
        if (isRecording) {
            stopRecording();
            return;
        }

        // Check if speech recognizer exists, if not create it
        if (speechRecognizer == null) {
            try {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
                setupRecognitionListener();
                Log.d(TAG, "Created new SpeechRecognizer in startRecording");
            } catch (Exception e) {
                Log.e(TAG, "Failed to create SpeechRecognizer", e);
                Toast.makeText(this, "فشل في إنشاء نظام التعرف على الكلام", Toast.LENGTH_SHORT).show();
                return; // Exit the method if we can't create the recognizer
            }
        }

        // Now we can safely use speechRecognizer
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);

            // Try system default language first, which often works better
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toString());

            // Also add Arabic as a preferred language
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar");

            // Improved parameters for better recognition
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "قم بتلاوة النص");

            Log.d(TAG, "Starting speech recognition with language: " + Locale.getDefault().toString());
            speechRecognizer.startListening(intent);
            isRecording = true;
            recordingStartTime = System.currentTimeMillis();
            updateRecordingUI(true);
        } catch (Exception e) {
            Log.e(TAG, "Error starting recording: " + e.getMessage(), e);
            Toast.makeText(this, "فشل في بدء التسجيل: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            updateRecordingUI(false);
            isRecording = false;

            // If direct speech recognition fails, try the activity-based fallback
            tryActivityRecognition();
        }
    }

    private void destroyAndRecreateRecognizer() {
        // Prevent multiple simultaneous initializations
        if (isInitializingSpeechRecognizer) {
            Log.d(TAG, "Already initializing speech recognizer, ignoring request");
            return;
        }

        isInitializingSpeechRecognizer = true;

        // First safely destroy the existing recognizer
        if (speechRecognizer != null) {
            try {
                speechRecognizer.destroy();
                speechRecognizer = null;
                Log.d(TAG, "Successfully destroyed old speech recognizer");
            } catch (Exception e) {
                Log.e(TAG, "Error destroying speech recognizer", e);
            }
        }

        // Wait a moment before creating a new one
        speechRetryHandler.postDelayed(() -> {
            try {
                // Create new recognizer
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
                setupRecognitionListener();

                // Now start listening
                startListening();

                Log.d(TAG, "Successfully recreated speech recognizer");
            } catch (Exception e) {
                Log.e(TAG, "Failed to recreate speech recognizer", e);
                Toast.makeText(this, "تعذر تهيئة التعرف على الكلام", Toast.LENGTH_SHORT).show();
                updateRecordingUI(false);
            } finally {
                isInitializingSpeechRecognizer = false;
            }
        }, 300); // Small delay to ensure previous instance is fully released
    }

    private void setupRecognitionListener() {
        if (speechRecognizer == null) return;

        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle bundle) {
                Log.d(TAG, "Speech recognizer is ready for speech");
                updateRecordingUI(true);
            }

            @Override
            public void onBeginningOfSpeech() {
                Log.d(TAG, "Speech began");
                startRecordingTimer();
            }

            @Override
            public void onRmsChanged(float v) {
                // Optional: update UI to show audio levels
            }

            @Override
            public void onBufferReceived(byte[] bytes) {
                // Not used
            }

            @Override
            public void onEndOfSpeech() {
                Log.d(TAG, "Speech ended");
                updateRecordingUI(false);
                stopRecordingTimer();
            }

            @Override
            public void onError(int error) {
                Log.e(TAG, "Speech recognition error: " + error);

                // Handle errors
                stopRecording();
                String errorMessage;
                switch (error) {
                    case SpeechRecognizer.ERROR_AUDIO:
                        errorMessage = "خطأ في الصوت";
                        break;
                    case SpeechRecognizer.ERROR_CLIENT:
                        errorMessage = "خطأ في التطبيق";
                        break;
                    case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                        errorMessage = "الإذن غير كافٍ";
                        break;
                    case SpeechRecognizer.ERROR_NETWORK:
                        errorMessage = "خطأ في الشبكة";
                        break;
                    case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                        errorMessage = "انتهت مهلة الشبكة";
                        break;
                    case SpeechRecognizer.ERROR_NO_MATCH:
                        errorMessage = "لم يتم التعرف على الكلام";
                        break;
                    case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                        errorMessage = "النظام مشغول";
                        break;
                    case SpeechRecognizer.ERROR_SERVER:
                        errorMessage = "خطأ في الخادم";
                        break;
                    case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                        errorMessage = "لم يتم اكتشاف صوت";
                        break;
                    default:
                        errorMessage = "خطأ غير معروف";
                        break;
                }
                Toast.makeText(PracticeActivity.this, errorMessage, Toast.LENGTH_SHORT).show();

                // If we get certain errors, try the fallback method
                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                        error == SpeechRecognizer.ERROR_CLIENT ||
                        error == SpeechRecognizer.ERROR_NO_MATCH) {
                    tryActivityRecognition();
                }
            }

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                Log.d(TAG, "Speech recognition results received: " + (matches != null ? matches.size() : 0) + " matches");

                if (matches != null && !matches.isEmpty()) {
                    String recitationText = matches.get(0);
                    Log.d(TAG, "Recognized text: " + recitationText);
                    analyzeRecitation(recitationText);
                } else {
                    Log.e(TAG, "No speech recognition results found");
                    Toast.makeText(PracticeActivity.this, "لم يتم التعرف على أي كلام", Toast.LENGTH_SHORT).show();
                }

                isRecording = false;
            }

            @Override
            public void onPartialResults(Bundle bundle) {
                // Optional: handle partial results
            }

            @Override
            public void onEvent(int i, Bundle bundle) {
                // Not used
            }
        });
    }

    // 4. Simplified method to start listening
    private void startListening() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);

            // Use default language instead of trying to force Arabic which might not be supported well
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toString());

            // More relaxed parameters
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);

            // Don't set too strict timing constraints
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "قم بتلاوة النص");

            Log.d(TAG, "Starting speech recognition with default language");
            speechRecognizer.startListening(intent);

            isRecording = true;
            recordingStartTime = System.currentTimeMillis();
            updateRecordingUI(true);
        } catch (Exception e) {
            Log.e(TAG, "Error starting speech recognition", e);
            isRecording = false;
            updateRecordingUI(false);
            Toast.makeText(this, "فشل بدء التسجيل: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    private void tryActivityRecognition() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "قم بتلاوة النص");
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);

            // Try to use the system's default language
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toString());

            startActivityForResult(intent, REQUEST_SPEECH_RECOGNITION);
            Log.d(TAG, "Started activity-based speech recognition");
        } catch (ActivityNotFoundException e) {
            Log.e(TAG, "Speech recognition activity not found", e);
            Toast.makeText(this, "هذا الجهاز لا يدعم التعرف على الكلام", Toast.LENGTH_LONG).show();
        }
    }
    private void tryFallbackSpeechRecognition() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "قم بتلاوة النص");
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
            startActivityForResult(intent, REQUEST_SPEECH_RECOGNITION);

            Log.d(TAG, "Started fallback speech recognition activity");
        } catch (ActivityNotFoundException e) {
            Log.e(TAG, "Speech recognition not supported on this device", e);
            Toast.makeText(this, "هذا الجهاز لا يدعم التعرف على الكلام", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_SPEECH_RECOGNITION) {
            if (resultCode == RESULT_OK && data != null) {
                ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (matches != null && !matches.isEmpty()) {
                    String recitationText = matches.get(0);
                    Log.d(TAG, "Activity speech recognition result: " + recitationText);
                    analyzeRecitation(recitationText);
                } else {
                    Log.d(TAG, "Activity speech recognition: no results received");
                    Toast.makeText(this, "لم يتم التعرف على أي كلام", Toast.LENGTH_SHORT).show();
                }
            } else {
                Log.d(TAG, "Activity speech recognition failed: resultCode=" + resultCode);
                if (resultCode != RESULT_CANCELED) {
                    Toast.makeText(this, "فشل التعرف على الكلام", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private void stopRecording() {
        if (isRecording && speechRecognizer != null) {
            try {
                speechRecognizer.stopListening();
            } catch (Exception e) {
                Log.e(TAG, "Error stopping speech recognizer", e);
            }
        }

        isRecording = false;
        stopRecordingTimer();
        updateRecordingUI(false);
    }

    private void updateRecordingUI(boolean isRecording) {
        if (isRecording) {
            btnRecordVoice.setImageResource(R.drawable.ic_stop);
            tvRecordingStatus.setText("جاري التسجيل...");
            tvRecordingStatus.setTextColor(ContextCompat.getColor(this, R.color.colorWarning));
        } else {
            btnRecordVoice.setImageResource(R.drawable.ic_mic);
            tvRecordingStatus.setText(getString(R.string.tap_to_start_recording));
            tvRecordingStatus.setTextColor(ContextCompat.getColor(this, R.color.colorText));
            tvRecordingTime.setText("00:00");
        }
    }

    private void startRecordingTimer() {
        // Start timer to track recording duration
        recordingTimer = new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                // Update timer display
                long elapsedTime = System.currentTimeMillis() - recordingStartTime;
                updateTimerDisplay(elapsedTime);
            }

            @Override
            public void onFinish() {
                // Auto-stop if recording exceeds 60 seconds
                stopRecording();
            }
        };
        recordingTimer.start();
    }

    private void stopRecordingTimer() {
        if (recordingTimer != null) {
            recordingTimer.cancel();
            recordingTimer = null;
        }
    }

    private void updateTimerDisplay(long elapsedMillis) {
        int seconds = (int) (elapsedMillis / 1000) % 60;
        int minutes = (int) (elapsedMillis / (1000 * 60));
        String timeString = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
        tvRecordingTime.setText(timeString);
    }

    private void analyzeRecitation(String recitationText) {
        // Log the incoming recognized text
        Log.d(TAG, "Analyzing recitation: " + recitationText);

        // Get reference text for current step
        String referenceRecitation = currentStep.getRecitationArabic();
        String translationText = currentStep.getRecitationTranslation();
        String transliterationText = currentStep.getRecitationTransliteration();

        Log.d(TAG, "Reference texts - Arabic: " + referenceRecitation +
                ", Transliteration: " + transliterationText +
                ", Translation: " + translationText);

        // Calculate similarity against all three forms
        float similarityToArabic = calculateTextSimilarity(recitationText, referenceRecitation);
        float similarityToTranslation = calculateTextSimilarity(recitationText, translationText);
        float similarityToTransliteration = calculateTextSimilarity(recitationText, transliterationText);

        Log.d(TAG, "Similarity scores - To Arabic: " + similarityToArabic +
                ", To Translation: " + similarityToTranslation +
                ", To Transliteration: " + similarityToTransliteration);

        // Use the best matching similarity
        float bestSimilarity = Math.max(Math.max(similarityToArabic, similarityToTranslation),
                similarityToTransliteration);

        // Give extra weight to transliteration comparison since speech recognition
        // returns text in Latin script which is closer to transliteration
        if (similarityToTransliteration > 0.5f) {
            bestSimilarity = Math.max(bestSimilarity, similarityToTransliteration * 1.2f);
        }

        Log.d(TAG, "Best similarity: " + bestSimilarity);

        // Generate feedback based on the best similarity
        RecitationFeedback feedback = generateRecitationFeedback(recitationText,
                bestSimilarity > similarityToArabic ? transliterationText : referenceRecitation,
                bestSimilarity);

        // Update UI
        updateRecitationFeedbackUI(feedback);
    }

    private float calculateTextSimilarity(String text1, String text2) {
        // Clean and normalize the strings
        text1 = normalizeText(text1);
        text2 = normalizeText(text2);

        // Early exit for empty strings
        if (text1.isEmpty() || text2.isEmpty()) {
            return 0.0f;
        }

        // Check if both texts are in the same script (Arabic vs Latin)
        boolean text1HasArabic = containsArabicCharacters(text1);
        boolean text2HasArabic = containsArabicCharacters(text2);

        // If one is Arabic and one is Latin, use keyword matching
        if (text1HasArabic != text2HasArabic) {
            return calculateKeywordSimilarity(text1, text2);
        }

        // For transliterated Arabic in speech recognition results
        if (text1.contains("allah") || text1.contains("akbar") || text1.contains("subhan") ||
                text1.contains("rabbi") || text1.contains("azeem") || text1.contains("ala")) {
            float keywordSimilarity = calculateKeywordSimilarity(text1, text2);

            // If the keyword similarity is decent, give it more weight
            if (keywordSimilarity > 0.4f) {
                return keywordSimilarity;
            }
        }

        // Otherwise use standard similarity with character-level distance
        int distance = levenshteinDistance(text1, text2);
        int maxLength = Math.max(text1.length(), text2.length());

        return Math.max(0f, 1 - (float)distance / maxLength);
    }

    private boolean containsArabicCharacters(String text) {
        for (char c : text.toCharArray()) {
            if (c >= 0x0600 && c <= 0x06FF) {  // Basic Arabic character range
                return true;
            }
        }
        return false;
    }

    private String normalizeText(String text) {
        if (text == null) return "";

        // Remove diacritics and normalize Arabic text
        String normalized = text.toLowerCase()
                .replaceAll("[\u064B-\u065F]", "")  // Arabic diacritics
                .replaceAll("[.,;:!?\"']", "")      // Punctuation
                .replaceAll("\\s+", " ")            // Multiple spaces to single space
                .trim();

        // Normalize common variants in transliteration
        normalized = normalized.replaceAll("\\ballah(u)?\\b", "allah")
                .replaceAll("\\bakbar\\b", "akbar")
                .replaceAll("\\bsub[h|7]an(a)?\\b", "subhan")
                .replaceAll("\\brabbi(y)?(al)?\\b", "rabbi")
                .replaceAll("\\b(a|')a(d|z)(h|e|i|ee)m\\b", "azeem")
                .replaceAll("\\b(a|')a(l|'l)a\\b", "ala");

        return normalized;
    }

    private float calculateKeywordSimilarity(String spoken, String reference) {
        // Split into words
        String[] spokenWords = spoken.split("\\s+");
        String[] referenceWords = reference.split("\\s+");

        // Create maps of prayer terms and their variations - more comprehensive
        Map<String, List<String>> prayerTerms = new HashMap<>();
        prayerTerms.put("allah", Arrays.asList("allah", "allahu", "allah", "god", "الله"));
        prayerTerms.put("akbar", Arrays.asList("akbar", "akbaru", "great", "greatest", "أكبر"));
        prayerTerms.put("subhan", Arrays.asList("subhan", "subhana", "glory", "glorious", "glorified", "سبحان"));
        prayerTerms.put("rabbi", Arrays.asList("rabbi", "rabi", "rabbiyal", "lord", "my lord", "ربي"));
        prayerTerms.put("azeem", Arrays.asList("azeem", "azim", "adhim", "azhim", "almighty", "greatest", "العظيم"));
        prayerTerms.put("ala", Arrays.asList("ala", "a'la", "aala", "high", "most high", "highest", "الأعلى"));
        prayerTerms.put("hu", Arrays.asList("hu", "hoo", "is", "هو"));

        // Count words found in both texts
        int totalMatches = 0;
        int spokenKeyTerms = 0;

        // Check each spoken word against prayer terms
        for (String spokenWord : spokenWords) {
            boolean foundMatch = false;

            // Skip very short words
            if (spokenWord.length() <= 1) continue;

            for (Map.Entry<String, List<String>> entry : prayerTerms.entrySet()) {
                // Check if the spoken word matches any term variant
                for (String variant : entry.getValue()) {
                    if (variant.equals(spokenWord) || variant.contains(spokenWord) || spokenWord.contains(variant)) {
                        spokenKeyTerms++;
                        foundMatch = true;

                        // Check if this term appears in the reference
                        for (String refWord : referenceWords) {
                            for (String refVariant : entry.getValue()) {
                                if (refVariant.equals(refWord) || refVariant.contains(refWord) || refWord.contains(refVariant)) {
                                    totalMatches++;
                                    break;
                                }
                            }
                        }
                        break;
                    }
                }
                if (foundMatch) break;
            }
        }

        // If there were no key terms found in the spoken text, return a low score
        if (spokenKeyTerms == 0) return 0.1f;

        // Calculate similarity as the ratio of matched terms to spoken key terms
        float similarity = (float) totalMatches / spokenKeyTerms;

        // Apply a minimum threshold for very short phrases
        return Math.max(0.2f, Math.min(1.0f, similarity));
    }

    // This is the RecitationFeedback generation method with improved thresholds
    private RecitationFeedback generateRecitationFeedback(String recitation, String reference, float similarity) {
        RecitationFeedback feedback = new RecitationFeedback();
        List<String> corrections = new ArrayList<>();

        feedback.setAccuracy(similarity);

        // Log the final similarity that will be used for feedback
        Log.d(TAG, "Final similarity for feedback: " + similarity);

        if (similarity >= 0.7f) {  // Lowered from 0.9f to be more forgiving
            // Good recitation
            feedback.setCorrect(true);
        } else if (similarity >= 0.5f) {  // Lowered from 0.7f
            // Decent but with some errors
            feedback.setCorrect(false);
            corrections.add("تلاوتك جيدة ولكن هناك بعض الأخطاء البسيطة، حاول مرة أخرى");
        } else if (similarity >= 0.3f) {  // Lowered from 0.5f
            // Moderate, significant errors
            feedback.setCorrect(false);
            corrections.add("هناك اختلافات بين تلاوتك والنص الصحيح، استمع إلى المرجع مرة أخرى");
            corrections.add("تأكد من نطق الكلمات بشكل صحيح");
        } else {
            // Poor match
            feedback.setCorrect(false);
            corrections.add("حاول التركيز على النص المعروض والتلاوة بصوت واضح");
            corrections.add("يمكنك الاستماع إلى المرجع عدة مرات قبل المحاولة مرة أخرى");
        }

        feedback.setMispronunciations(corrections);
        return feedback;
    }
    private String normalizeArabicText(String text) {
        // Remove diacritics and normalize Arabic text
        return text.replaceAll("[\u064B-\u065F]", "").trim();
    }

    private int levenshteinDistance(String a, String b) {
        // Implementation of Levenshtein distance algorithm
        int[][] dp = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) {
            for (int j = 0; j <= b.length(); j++) {
                if (i == 0) {
                    dp[i][j] = j;
                } else if (j == 0) {
                    dp[i][j] = i;
                } else {
                    dp[i][j] = min(
                            dp[i-1][j-1] + (a.charAt(i-1) == b.charAt(j-1) ? 0 : 1),
                            dp[i-1][j] + 1,
                            dp[i][j-1] + 1);
                }
            }
        }

        return dp[a.length()][b.length()];
    }

    private int min(int a, int b, int c) {
        return Math.min(Math.min(a, b), c);
    }

    private void updateRecitationFeedbackUI(RecitationFeedback feedback) {
        // Update feedback panel
        if (feedback.isCorrect()) {
            tvCurrentFeedback.setText("أحسنت! تلاوتك صحيحة.");
            correctionSuggestionsLayout.setVisibility(View.GONE);
        } else {
            StringBuilder feedbackText = new StringBuilder();
            feedbackText.append("يحتاج نطقك إلى تحسين (دقة ").append(Math.round(feedback.getAccuracy() * 100)).append("%)");
            tvCurrentFeedback.setText(feedbackText.toString());

            // Show correction suggestions
            correctionSuggestionsLayout.setVisibility(View.VISIBLE);
            StringBuilder suggestions = new StringBuilder();
            List<String> corrections = feedback.getMispronunciations();
            for (int i = 0; i < corrections.size(); i++) {
                suggestions.append(i + 1).append(". ").append(corrections.get(i)).append("\n");
            }
            tvCorrectionSuggestions.setText(suggestions.toString());
        }
    }

    private void playReferenceRecitation() {
        try {
            // Stop any currently playing recitation
            if (recitationPlayer != null) {
                recitationPlayer.release();
            }

            // Create new MediaPlayer for recitation
            recitationPlayer = new MediaPlayer();

            // For a real app, you would load audio from assets or a URL
            // This is a simplified version using a sample URI
            String audioPath = "android.resource://" + getPackageName() + "/raw/" + currentStep.getAudioFile();
            Uri audioUri = Uri.parse(audioPath);

            recitationPlayer.setDataSource(this, audioUri);
            recitationPlayer.prepare();
            recitationPlayer.start();

            // Update button appearance
            btnPlayReference.setEnabled(false);

            // Reset button when audio completes
            recitationPlayer.setOnCompletionListener(mp -> {
                btnPlayReference.setEnabled(true);
            });

        } catch (Exception e) {
            Toast.makeText(this, "خطأ في تشغيل التلاوة المرجعية: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            btnPlayReference.setEnabled(true);
        }
    }

    private void setupStatsTracking() {
        // Start a timer to track session duration
        statsRunnable = new Runnable() {
            @Override
            public void run() {
                sessionDuration++;
                statsHandler.postDelayed(this, 1000);
            }
        };
        statsHandler.postDelayed(statsRunnable, 1000);

        // Setup button listeners
        btnShowTutorial.setOnClickListener(v -> {
            Intent intent = new Intent(PracticeActivity.this, TutorialActivity.class);
            intent.putExtra("prayer_id", prayerId);
            intent.putExtra("prayer_name", prayerName);
            intent.putExtra("step_index", currentStepIndex);
            startActivity(intent);
        });

        btnFinishPractice.setOnClickListener(v -> {
            saveSessionData();
            finish();
        });

        btnExpandFeedback.setOnClickListener(v -> {
            if (correctionSuggestionsLayout.getVisibility() == View.VISIBLE) {
                correctionSuggestionsLayout.setVisibility(View.GONE);
                btnExpandFeedback.setImageResource(R.drawable.ic_expand);
            } else {
                correctionSuggestionsLayout.setVisibility(View.VISIBLE);
                btnExpandFeedback.setImageResource(R.drawable.ic_collapse);
            }
        });
    }

    private void saveSessionData() {
        if (currentUser != null) {
            // Calculate overall accuracy
            float overallAccuracy = totalPostureChecks > 0 ? (float) correctPostureCount / totalPostureChecks : 0;

            // Create session data
            Map<String, Object> sessionData = new HashMap<>();
            sessionData.put("prayerId", prayerId);
            sessionData.put("duration", sessionDuration);
            sessionData.put("accuracy", overallAccuracy);
            sessionData.put("timestamp", System.currentTimeMillis());

            // Save to user's practice sessions
            String sessionId = mDatabase.child("users").child(currentUser.getUid())
                    .child("practiceSessions").push().getKey();

            if (sessionId != null) {
                mDatabase.child("users").child(currentUser.getUid())
                        .child("practiceSessions").child(sessionId).setValue(sessionData);
            }

            // Update user statistics
            mDatabase.child("users").child(currentUser.getUid()).child("progress")
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                            Long totalTime = dataSnapshot.child("totalTime").getValue(Long.class);
                            Long totalSessions = dataSnapshot.child("totalSessions").getValue(Long.class);

                            if (totalTime == null) totalTime = 0L;
                            if (totalSessions == null) totalSessions = 0L;

                            // Update stats
                            mDatabase.child("users").child(currentUser.getUid()).child("progress")
                                    .child("totalTime").setValue(totalTime + sessionDuration / 60);
                            mDatabase.child("users").child(currentUser.getUid()).child("progress")
                                    .child("totalSessions").setValue(totalSessions + 1);

                            // Increase prayer progress
                            updatePrayerProgress();
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError databaseError) {
                            Log.e(TAG, "Error updating statistics: " + databaseError.getMessage());
                        }
                    });

            Toast.makeText(this, "تم حفظ بيانات الجلسة بنجاح", Toast.LENGTH_SHORT).show();
        }
    }

    private void updatePrayerProgress() {
        // Increment prayer progress based on practice quality
        if (currentUser != null) {
            String progressKey = prayerId + "Progress";
            float accuracy = totalPostureChecks > 0 ? (float) correctPostureCount / totalPostureChecks : 0;

            // Calculate progress increment based on accuracy
            int progressIncrement;
            if (accuracy >= 0.8f) {
                progressIncrement = 5; // Good performance
            } else if (accuracy >= 0.6f) {
                progressIncrement = 3; // Average performance
            } else {
                progressIncrement = 1; // Poor performance but still give some credit
            }

            // Update prayer-specific progress
            mDatabase.child("users").child(currentUser.getUid()).child("progress")
                    .child(progressKey).addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                            Integer currentProgress = dataSnapshot.getValue(Integer.class);
                            if (currentProgress == null) currentProgress = 0;

                            // Cap at 100%
                            int newProgress = Math.min(100, currentProgress + progressIncrement);

                            // Save updated progress
                            mDatabase.child("users").child(currentUser.getUid()).child("progress")
                                    .child(progressKey).setValue(newProgress);

                            // Check for achievements
                            checkForAchievements(newProgress);

                            // Update overall progress
                            updateOverallProgress();
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError databaseError) {
                            Log.e(TAG, "Error updating prayer progress: " + databaseError.getMessage());
                        }
                    });
        }
    }

    private void updateOverallProgress() {
        // Update overall prayer progress based on individual prayer progresses
        if (currentUser != null) {
            mDatabase.child("users").child(currentUser.getUid()).child("progress")
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                            int fajrProgress = getValue(dataSnapshot.child("fajrProgress"), 0);
                            int dhuhrProgress = getValue(dataSnapshot.child("dhuhrProgress"), 0);
                            int asrProgress = getValue(dataSnapshot.child("asrProgress"), 0);
                            int maghribProgress = getValue(dataSnapshot.child("maghribProgress"), 0);
                            int ishaProgress = getValue(dataSnapshot.child("ishaProgress"), 0);

                            // Calculate overall progress (average of all prayers)
                            int totalProgress = fajrProgress + dhuhrProgress + asrProgress + maghribProgress + ishaProgress;
                            int overallProgress = totalProgress / 5;

                            // Update overall progress
                            mDatabase.child("users").child(currentUser.getUid()).child("progress")
                                    .child("overallProgress").setValue(overallProgress);
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError databaseError) {
                            Log.e(TAG, "Error updating overall progress: " + databaseError.getMessage());
                        }
                    });
        }
    }

    private int getValue(DataSnapshot snapshot, int defaultValue) {
        Integer value = snapshot.getValue(Integer.class);
        return value != null ? value : defaultValue;
    }

    private void checkForAchievements(int newProgress) {
        // Check for achievements based on progress
        if (currentUser == null) return;

        if (newProgress >= 100) {
            // Complete mastery achievement
            addAchievement("إتقان " + prayerName,
                    "لقد أتقنت " + prayerName + " بنسبة 100%",
                    "badge_mastery");
        } else if (newProgress >= 75 && newProgress < 80) {
            // Great progress achievement
            addAchievement("تقدم كبير في " + prayerName,
                    "لقد وصلت إلى 75% من إتقان " + prayerName,
                    "badge_progress");
        } else if (newProgress >= 50 && newProgress < 55) {
            // Halfway achievement
            addAchievement("نصف الطريق",
                    "لقد وصلت إلى 50% من إتقان " + prayerName,
                    "badge_halfway");
        }

        // Check for practice count achievements
        mDatabase.child("users").child(currentUser.getUid()).child("progress")
                .child("totalSessions").addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        Long sessionCount = dataSnapshot.getValue(Long.class);
                        if (sessionCount == null) return;

                        if (sessionCount == 5L) {
                            addAchievement("المثابرة",
                                    "أكملت 5 جلسات تدريب!",
                                    "badge_consistency");
                        } else if (sessionCount == 20L) {
                            addAchievement("التفاني",
                                    "أكملت 20 جلسة تدريب!",
                                    "badge_dedication");
                        } else if (sessionCount == 50L) {
                            addAchievement("الالتزام",
                                    "أكملت 50 جلسة تدريب!",
                                    "badge_commitment");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Error checking session count: " + databaseError.getMessage());
                    }
                });
    }

    private void addAchievement(String title, String description, String badgeId) {
        if (currentUser == null) return;

        // Create achievement data
        Map<String, Object> achievement = new HashMap<>();
        achievement.put("title", title);
        achievement.put("description", description);
        achievement.put("badge", badgeId);
        achievement.put("timestamp", System.currentTimeMillis());

        // Format current date
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        achievement.put("date", sdf.format(new Date()));

        // Check if achievement already exists
        mDatabase.child("users").child(currentUser.getUid()).child("achievements")
                .orderByChild("title").equalTo(title)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        if (!dataSnapshot.exists()) {
                            // Add new achievement
                            String achievementId = mDatabase.child("users").child(currentUser.getUid())
                                    .child("achievements").push().getKey();

                            if (achievementId != null) {
                                mDatabase.child("users").child(currentUser.getUid())
                                        .child("achievements").child(achievementId).setValue(achievement);

                                // Show achievement notification
                                Toast.makeText(PracticeActivity.this,
                                        "إنجاز جديد: " + title, Toast.LENGTH_LONG).show();
                            }
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Error adding achievement: " + databaseError.getMessage());
                    }
                });
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Stop camera processing
        if (cameraPreview != null) {
            ProcessCameraProvider cameraProvider;
            try {
                cameraProvider = cameraProviderFuture.get();
                cameraProvider.unbindAll();
            } catch (Exception e) {
                Log.e(TAG, "Error unbinding camera: " + e.getMessage());
            }
        }
        if (speechRecognizer != null) {
            try {
                speechRecognizer.destroy();
                speechRecognizer = null;
            } catch (Exception e) {
                Log.e(TAG, "Error destroying speech recognizer", e);
            }
        }

        // Stop recording if active
        stopRecording();

        // Stop any playing recitation
        if (recitationPlayer != null && recitationPlayer.isPlaying()) {
            recitationPlayer.stop();
        }

        // Stop UI updates
        uiHandler.removeCallbacks(feedbackUpdateRunnable);
        positionCheckHandler.removeCallbacks(positionCheckRunnable);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Resume camera if in posture tab
        if (currentTab == 0) {
            setupPoseDetection();
            positionCheckHandler.post(positionCheckRunnable);
        }

        // Resume UI updates
        uiHandler.post(feedbackUpdateRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        speechRetryHandler.removeCallbacksAndMessages(null);
        // Release resources
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }

        if (recitationPlayer != null) {
            recitationPlayer.release();
            recitationPlayer = null;
        }

        // Stop stats tracking
        statsHandler.removeCallbacks(statsRunnable);
        uiHandler.removeCallbacks(feedbackUpdateRunnable);
        positionCheckHandler.removeCallbacks(positionCheckRunnable);
    }

    @Override
    public void onBackPressed() {
        // Show confirmation dialog if practice has been ongoing
        if (sessionDuration > 60) { // More than a minute
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("إنهاء التدريب")
                    .setMessage("هل أنت متأكد من أنك تريد إنهاء جلسة التدريب؟ سيتم حفظ تقدمك.")
                    .setPositiveButton("نعم", (dialog, which) -> {
                        saveSessionData();
                        finish();
                    })
                    .setNegativeButton("لا", (dialog, which) -> dialog.dismiss())
                    .show();
        } else {
            super.onBackPressed();
        }
    }

    // Inner class for PrayerStep, mimics the one in TutorialActivity
    private static class PrayerStep {
        private String title;
        private String prayerPartName;
        private String subtitle;
        private String description;
        private String recitationArabic;
        private String recitationTransliteration;
        private String recitationTranslation;
        private String notes;
        private String mistakes;
        private String referenceImage;
        private String audioFile;

        public PrayerStep(String title, String prayerPartName, String subtitle, String description,
                          String recitationArabic, String recitationTransliteration, String recitationTranslation,
                          String notes, String mistakes, String referenceImage, String audioFile) {
            this.title = title;
            this.prayerPartName = prayerPartName;
            this.subtitle = subtitle;
            this.description = description;
            this.recitationArabic = recitationArabic;
            this.recitationTransliteration = recitationTransliteration;
            this.recitationTranslation = recitationTranslation;
            this.notes = notes;
            this.mistakes = mistakes;
            this.referenceImage = referenceImage;
            this.audioFile = audioFile;
        }

        public String getTitle() {
            return title;
        }

        public String getPrayerPartName() {
            return prayerPartName;
        }

        public String getSubtitle() {
            return subtitle;
        }

        public String getDescription() {
            return description;
        }

        public String getRecitationArabic() {
            return recitationArabic;
        }

        public String getRecitationTransliteration() {
            return recitationTransliteration;
        }

        public String getRecitationTranslation() {
            return recitationTranslation;
        }

        public String getNotes() {
            return notes;
        }

        public String getMistakes() {
            return mistakes;
        }

        public String getReferenceImage() {
            return referenceImage;
        }

        public String getAudioFile() {
            return audioFile;
        }
    }

    // Prayer positions enum
    private enum PrayerPosition {
        STANDING,
        RUKU,
        SUJOOD,
        SITTING
    }

    // Feedback classes
    private static class PrayerPoseFeedback {
        private boolean isCorrect;
        private List<String> corrections;
        private float accuracy;

        public boolean isCorrect() {
            return isCorrect;
        }

        public void setCorrect(boolean correct) {
            isCorrect = correct;
        }

        public List<String> getCorrections() {
            return corrections;
        }

        public void setCorrections(List<String> corrections) {
            this.corrections = corrections;
        }

        public float getAccuracy() {
            return accuracy;
        }

        public void setAccuracy(float accuracy) {
            this.accuracy = accuracy;
        }
    }

    private static class RecitationFeedback {
        private boolean isCorrect;
        private List<String> mispronunciations;
        private float accuracy;

        public boolean isCorrect() {
            return isCorrect;
        }

        public void setCorrect(boolean correct) {
            isCorrect = correct;
        }

        public List<String> getMispronunciations() {
            return mispronunciations;
        }

        public void setMispronunciations(List<String> mispronunciations) {
            this.mispronunciations = mispronunciations;
        }

        public float getAccuracy() {
            return accuracy;
        }

        public void setAccuracy(float accuracy) {
            this.accuracy = accuracy;
        }
    }
}