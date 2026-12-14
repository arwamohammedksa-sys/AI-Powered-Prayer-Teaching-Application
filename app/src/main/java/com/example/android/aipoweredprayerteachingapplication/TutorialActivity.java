package com.example.android.aipoweredprayerteachingapplication;

import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class TutorialActivity extends AppCompatActivity {

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private FirebaseUser currentUser;

    // UI components - Toolbar
    private Toolbar toolbar;
    private TextView tvPrayerName;

    // UI components - Video player
    private VideoView videoView;
    private MediaController mediaController;
    private LinearLayout videoControls;
    private ImageView btnPlayPause, btnFullscreen, btnReplay;
    private SeekBar seekBar;
    private TextView tvDuration;
    private boolean isPlaying = true;

    // UI components - Progress tracking
    private TextView tvStepCount, tvPrayerPartName;
    private LinearProgressIndicator stepProgressBar;

    // UI components - Step content
    private TextView tvStepTitle, tvStepDescription;
    private CardView cardRecitation, cardNotes, cardMistakes;
    private TextView tvRecitationArabic, tvRecitationTransliteration, tvRecitationTranslation;
    private TextView tvNotes, tvMistakes;
    private ImageView btnPlayRecitation;
    private Button btnPracticeRecitation;

    // UI components - Navigation
    private Button btnPrevious, btnNext;

    // Data
    private String prayerId;
    private String prayerName;
    private int currentStep = 0;
    private List<PrayerStep> steps = new ArrayList<>();
    private MediaPlayer recitationPlayer;
    private boolean continueLastSession = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tutorial);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance("https://ai-powered-prayer-default-rtdb.firebaseio.com/").getReference();
        currentUser = mAuth.getCurrentUser();

        // Get prayer information from intent
        prayerId = getIntent().getStringExtra("prayer_id");
        prayerName = getIntent().getStringExtra("prayer_name");
        continueLastSession = getIntent().getBooleanExtra("continue_last_session", false);

        // Initialize UI components
        initializeUI();

        // Setup toolbar
        setupToolbar();

        // Load prayer steps
        loadPrayerSteps();

        // Setup video player
        setupVideoPlayer();

        // Setup button listeners
        setupListeners();
    }

    private void initializeUI() {
        // Toolbar
        toolbar = findViewById(R.id.toolbar);
        tvPrayerName = findViewById(R.id.tvPrayerName);

        // Video player
        videoView = findViewById(R.id.videoView);
        videoControls = findViewById(R.id.videoControls);
        btnPlayPause = findViewById(R.id.btnPlayPause);
        btnFullscreen = findViewById(R.id.btnFullscreen);
        btnReplay = findViewById(R.id.btnReplay);
        seekBar = findViewById(R.id.seekBar);
        tvDuration = findViewById(R.id.tvDuration);

        // Progress tracking
        tvStepCount = findViewById(R.id.tvStepCount);
        tvPrayerPartName = findViewById(R.id.tvPrayerPartName);
        stepProgressBar = findViewById(R.id.stepProgressBar);

        // Step content
        tvStepTitle = findViewById(R.id.tvStepTitle);
        tvStepDescription = findViewById(R.id.tvStepDescription);
        cardRecitation = findViewById(R.id.cardRecitation);
        cardNotes = findViewById(R.id.cardNotes);
        cardMistakes = findViewById(R.id.cardMistakes);
        tvRecitationArabic = findViewById(R.id.tvRecitationArabic);
        tvRecitationTransliteration = findViewById(R.id.tvRecitationTransliteration);
        tvRecitationTranslation = findViewById(R.id.tvRecitationTranslation);
        tvNotes = findViewById(R.id.tvNotes);
        tvMistakes = findViewById(R.id.tvMistakes);
        btnPlayRecitation = findViewById(R.id.btnPlayRecitation);
        btnPracticeRecitation = findViewById(R.id.btnPracticeRecitation);

        // Navigation buttons
        btnPrevious = findViewById(R.id.btnPrevious);
        btnNext = findViewById(R.id.btnNext);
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

    private void loadPrayerSteps() {
        // For a real app, you would load these from Firebase or a local database
        // This is a simplified version with hardcoded steps for demonstration

        // Create sample steps for Fajr prayer
        if (prayerId == null || prayerId.isEmpty()) {
            prayerId = "fajr"; // Default to Fajr if not specified
        }

        switch (prayerId) {
            case "fajr":
                createFajrPrayerSteps();
                break;
            case "dhuhr":
                createDhuhrPrayerSteps();
                break;
            case "asr":
                createAsrPrayerSteps();
                break;
            case "maghrib":
                createMaghribPrayerSteps();
                break;
            case "isha":
                createIshaPrayerSteps();
                break;
            case "duha":
                createDuhaPrayerSteps();
                break;
            case "tahajjud":
                createTahajjudPrayerSteps();
                break;
            default:
                createFajrPrayerSteps();
                break;
        }

        // If continuing from last session, get last step
        if (continueLastSession && currentUser != null) {
            mDatabase.child("users").child(currentUser.getUid()).child("progress")
                    .child("lastStep").addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                            if (dataSnapshot.exists()) {
                                int lastStep = dataSnapshot.getValue(Integer.class);
                                if (lastStep >= 0 && lastStep < steps.size()) {
                                    currentStep = lastStep;
                                    updateStepContent();
                                }
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError databaseError) {
                            // Handle error
                        }
                    });
        } else {
            // Start from the beginning
            updateStepContent();
        }
    }

    private void createFajrPrayerSteps() {
        // Sample steps for Fajr prayer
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
                "video_fajr_step1",
                "audio_fajr_step1"
        ));

        steps.add(new PrayerStep(
                "القيام وقراءة الفاتحة",
                "وضعية القيام",
                "وضع اليدين على الصدر وقراءة الفاتحة",
                "ضع يدك اليمنى فوق يدك اليسرى على صدرك. اقرأ دعاء الاستفتاح ثم أعوذ بالله من الشيطان الرجيم، بسم الله الرحمن الرحيم، ثم اقرأ سورة الفاتحة.",
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ ﴿١﴾ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿٢﴾ الرَّحْمَنِ الرَّحِيمِ ﴿٣﴾ مَالِكِ يَوْمِ الدِّينِ ﴿٤﴾ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ﴿٥﴾ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ﴿٦﴾ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ ﴿٧﴾",
                "Bismillahir rahmanir raheem. Alhamdu lillahi rabbil 'alamin. Ar-rahmanir raheem. Maliki yawmid deen. Iyyaka na'budu wa iyyaka nasta'in. Ihdinas siratal mustaqim. Siratal ladhina an'amta 'alayhim, ghayril maghdubi 'alayhim wa lad dallin.",
                "بسم الله الرحمن الرحيم. الحمد لله رب العالمين. الرحمن الرحيم. مالك يوم الدين. إياك نعبد وإياك نستعين. اهدنا الصراط المستقيم. صراط الذين أنعمت عليهم غير المغضوب عليهم ولا الضالين.",
                "- وضع اليد اليمنى فوق اليسرى على الصدر.\n- قراءة الفاتحة كاملة واجبة في كل ركعة.\n- يجب الإنصات والتدبر أثناء القراءة.",
                "- ترك قراءة الفاتحة أو قراءتها بشكل غير صحيح.\n- تحريك الجسم أثناء القراءة.\n- النظر إلى غير موضع السجود.",
                "video_fajr_step1",
                "audio_fajr_step1"
        ));

        // Add more steps for the complete prayer
        steps.add(new PrayerStep(
                "قراءة سورة بعد الفاتحة",
                "وضعية القيام",
                "قراءة سورة قصيرة بعد الفاتحة",
                "بعد الانتهاء من قراءة الفاتحة، اقرأ سورة قصيرة أو بعض الآيات من القرآن الكريم. يمكنك قراءة سورة الإخلاص كمثال.",
                "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾",
                "Qul huwa Allahu ahad. Allahu samad. Lam yalid wa lam yulad. Wa lam yakun lahu kufuwan ahad.",
                "قل هو الله أحد. الله الصمد. لم يلد ولم يولد. ولم يكن له كفواً أحد.",
                "- يفضل قراءة سورة كاملة بعد الفاتحة.\n- يجوز قراءة أي سورة أو آيات من القرآن.\n- الحفاظ على الخشوع والتدبر أثناء القراءة.",
                "- الخطأ في مخارج الحروف وصفاتها.\n- القراءة بسرعة دون تدبر معاني الآيات.\n- ترك قراءة سورة بعد الفاتحة.",
                "video_fajr_step1",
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
                "video_fajr_step1",
                "audio_fajr_step1"
        ));

        steps.add(new PrayerStep(
                "الرفع من الركوع",
                "وضعية القيام",
                "الاعتدال والقيام من الركوع",
                "ارفع رأسك وجذعك من الركوع مع رفع يديك إلى مستوى الكتفين أو الأذنين قائلاً \"سمع الله لمن حمده\". ثم عندما تستوي واقفاً قل \"ربنا ولك الحمد\".",
                "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ، رَبَّنَا وَلَكَ الْحَمْدُ",
                "Sami'allahu liman hamidah, Rabbana wa lakal hamd",
                "سمع الله لمن حمده، ربنا ولك الحمد",
                "- يجب الاعتدال تماماً من الركوع قبل السجود.\n- الطمأنينة في هذا الركن مهمة.\n- قول الذكر المشروع كاملاً.",
                "- الإسراع في الرفع من الركوع دون طمأنينة.\n- عدم الاعتدال بشكل كامل قبل السجود.\n- ترك ذكر الرفع من الركوع.",
                "video_fajr_step1",
                "audio_fajr_step1"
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
                "video_fajr_step1",
                "audio_fajr_step1"
        ));

        steps.add(new PrayerStep(
                "الجلوس بين السجدتين",
                "وضعية الجلوس",
                "الجلوس بين السجدتين والدعاء",
                "ارفع رأسك من السجود قائلاً \"الله أكبر\" واجلس مفترشاً رجلك اليسرى والقدم اليمنى منصوبة، وضع يديك على ركبتيك. قل \"رب اغفر لي، رب اغفر لي\".",
                "رَبِّ اغْفِرْ لِي، رَبِّ اغْفِرْ لِي",
                "Rabbighfir li, Rabbighfir li",
                "رب اغفر لي، رب اغفر لي",
                "- الجلوس المطمئن بين السجدتين.\n- وضع اليدين على الركبتين أو الفخذين.\n- استقبال أصابع القدم اليمنى للقبلة.",
                "- الإسراع في الجلسة (نقر الجلسة).\n- ترك الدعاء بين السجدتين.\n- عدم الجلوس بالطريقة الصحيحة.",
                "video_fajr_step1",
                "audio_fajr_step1"
        ));


    }

    private void createDhuhrPrayerSteps() {
        // Sample steps for Dhuhr prayer
        // Similar structure to Fajr but with 4 rakats
        steps.add(new PrayerStep(
                "النية والتكبير",
                "وضعية القيام",
                "النية للصلاة والبدء بالتكبير",
                "اقف باستقامة متجهاً نحو القبلة. انوِ بقلبك أداء صلاة الظهر لله تعالى، ثم ارفع يديك إلى مستوى أذنيك أو كتفيك وقل \"الله أكبر\".",
                "الله أكبر",
                "Allahu Akbar",
                "الله أكبر",
                "- النية تكون في القلب ولا تُلفظ.\n- يجب أن تكون مستقبلاً للقبلة بكامل جسدك.\n- ارفع يديك حتى تحاذي أطراف أصابعك أذنيك أو كتفيك.",
                "- التلفظ بالنية.\n- رفع اليدين قبل التكبير أو بعده.\n- عدم استقبال القبلة بشكل صحيح.",
                "video_dhuhr_step1",
                "audio_dhuhr_step1"
        ));

        steps.add(new PrayerStep(
                "القيام وقراءة الفاتحة",
                "وضعية القيام",
                "وضع اليدين على الصدر وقراءة الفاتحة",
                "ضع يدك اليمنى فوق يدك اليسرى على صدرك. اقرأ دعاء الاستفتاح ثم أعوذ بالله من الشيطان الرجيم، بسم الله الرحمن الرحيم، ثم اقرأ سورة الفاتحة.",
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ ﴿١﴾ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿٢﴾ الرَّحْمَنِ الرَّحِيمِ ﴿٣﴾ مَالِكِ يَوْمِ الدِّينِ ﴿٤﴾ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ﴿٥﴾ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ﴿٦﴾ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ ﴿٧﴾",
                "Bismillahir rahmanir raheem. Alhamdu lillahi rabbil 'alamin. Ar-rahmanir raheem. Maliki yawmid deen. Iyyaka na'budu wa iyyaka nasta'in. Ihdinas siratal mustaqim. Siratal ladhina an'amta 'alayhim, ghayril maghdubi 'alayhim wa lad dallin.",
                "بسم الله الرحمن الرحيم. الحمد لله رب العالمين. الرحمن الرحيم. مالك يوم الدين. إياك نعبد وإياك نستعين. اهدنا الصراط المستقيم. صراط الذين أنعمت عليهم غير المغضوب عليهم ولا الضالين.",
                "- وضع اليد اليمنى فوق اليسرى على الصدر.\n- قراءة الفاتحة كاملة واجبة في كل ركعة.\n- يجب الإنصات والتدبر أثناء القراءة.",
                "- ترك قراءة الفاتحة أو قراءتها بشكل غير صحيح.\n- تحريك الجسم أثناء القراءة.\n- النظر إلى غير موضع السجود.",
                "video_dhuhr_step1",
                "audio_dhuhr_step1"
        ));

        // Add more steps for the complete prayer
        steps.add(new PrayerStep(
                "قراءة سورة بعد الفاتحة",
                "وضعية القيام",
                "قراءة سورة قصيرة بعد الفاتحة",
                "بعد الانتهاء من قراءة الفاتحة، اقرأ سورة قصيرة أو بعض الآيات من القرآن الكريم. يمكنك قراءة سورة الإخلاص كمثال.",
                "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾",
                "Qul huwa Allahu ahad. Allahu samad. Lam yalid wa lam yulad. Wa lam yakun lahu kufuwan ahad.",
                "قل هو الله أحد. الله الصمد. لم يلد ولم يولد. ولم يكن له كفواً أحد.",
                "- يفضل قراءة سورة كاملة بعد الفاتحة.\n- يجوز قراءة أي سورة أو آيات من القرآن.\n- الحفاظ على الخشوع والتدبر أثناء القراءة.",
                "- الخطأ في مخارج الحروف وصفاتها.\n- القراءة بسرعة دون تدبر معاني الآيات.\n- ترك قراءة سورة بعد الفاتحة.",
                "video_dhuhr_step1",
                "audio_dhuhr_step1"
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
                "video_dhuhr_step1",
                "audio_dhuhr_step1"
        ));

        steps.add(new PrayerStep(
                "الرفع من الركوع",
                "وضعية القيام",
                "الاعتدال والقيام من الركوع",
                "ارفع رأسك وجذعك من الركوع مع رفع يديك إلى مستوى الكتفين أو الأذنين قائلاً \"سمع الله لمن حمده\". ثم عندما تستوي واقفاً قل \"ربنا ولك الحمد\".",
                "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ، رَبَّنَا وَلَكَ الْحَمْدُ",
                "Sami'allahu liman hamidah, Rabbana wa lakal hamd",
                "سمع الله لمن حمده، ربنا ولك الحمد",
                "- يجب الاعتدال تماماً من الركوع قبل السجود.\n- الطمأنينة في هذا الركن مهمة.\n- قول الذكر المشروع كاملاً.",
                "- الإسراع في الرفع من الركوع دون طمأنينة.\n- عدم الاعتدال بشكل كامل قبل السجود.\n- ترك ذكر الرفع من الركوع.",
                "video_dhuhr_step1",
                "audio_dhuhr_step1"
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
                "video_dhuhr_step1",
                "audio_dhuhr_step1"
        ));

        steps.add(new PrayerStep(
                "الجلوس بين السجدتين",
                "وضعية الجلوس",
                "الجلوس بين السجدتين والدعاء",
                "ارفع رأسك من السجود قائلاً \"الله أكبر\" واجلس مفترشاً رجلك اليسرى والقدم اليمنى منصوبة، وضع يديك على ركبتيك. قل \"رب اغفر لي، رب اغفر لي\".",
                "رَبِّ اغْفِرْ لِي، رَبِّ اغْفِرْ لِي",
                "Rabbighfir li, Rabbighfir li",
                "رب اغفر لي، رب اغفر لي",
                "- الجلوس المطمئن بين السجدتين.\n- وضع اليدين على الركبتين أو الفخذين.\n- استقبال أصابع القدم اليمنى للقبلة.",
                "- الإسراع في الجلسة (نقر الجلسة).\n- ترك الدعاء بين السجدتين.\n- عدم الجلوس بالطريقة الصحيحة.",
                "video_dhuhr_step1",
                "audio_dhuhr_step1"
        ));
    }

    private void createAsrPrayerSteps() {
        // Sample steps for Asr prayer
        // Similar structure to Dhuhr but specific to Asr
        steps.add(new PrayerStep(
                "النية والتكبير",
                "وضعية القيام",
                "النية للصلاة والبدء بالتكبير",
                "اقف باستقامة متجهاً نحو القبلة. انوِ بقلبك أداء صلاة العصر لله تعالى، ثم ارفع يديك إلى مستوى أذنيك أو كتفيك وقل \"الله أكبر\".",
                "الله أكبر",
                "Allahu Akbar",
                "الله أكبر",
                "- النية تكون في القلب ولا تُلفظ.\n- يجب أن تكون مستقبلاً للقبلة بكامل جسدك.\n- ارفع يديك حتى تحاذي أطراف أصابعك أذنيك أو كتفيك.",
                "- التلفظ بالنية.\n- رفع اليدين قبل التكبير أو بعده.\n- عدم استقبال القبلة بشكل صحيح.",
                "video_asr_step1",
                "audio_asr_step1"
        ));

        steps.add(new PrayerStep(
                "القيام وقراءة الفاتحة",
                "وضعية القيام",
                "وضع اليدين على الصدر وقراءة الفاتحة",
                "ضع يدك اليمنى فوق يدك اليسرى على صدرك. اقرأ دعاء الاستفتاح ثم أعوذ بالله من الشيطان الرجيم، بسم الله الرحمن الرحيم، ثم اقرأ سورة الفاتحة.",
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ ﴿١﴾ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿٢﴾ الرَّحْمَنِ الرَّحِيمِ ﴿٣﴾ مَالِكِ يَوْمِ الدِّينِ ﴿٤﴾ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ﴿٥﴾ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ﴿٦﴾ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ ﴿٧﴾",
                "Bismillahir rahmanir raheem. Alhamdu lillahi rabbil 'alamin. Ar-rahmanir raheem. Maliki yawmid deen. Iyyaka na'budu wa iyyaka nasta'in. Ihdinas siratal mustaqim. Siratal ladhina an'amta 'alayhim, ghayril maghdubi 'alayhim wa lad dallin.",
                "بسم الله الرحمن الرحيم. الحمد لله رب العالمين. الرحمن الرحيم. مالك يوم الدين. إياك نعبد وإياك نستعين. اهدنا الصراط المستقيم. صراط الذين أنعمت عليهم غير المغضوب عليهم ولا الضالين.",
                "- وضع اليد اليمنى فوق اليسرى على الصدر.\n- قراءة الفاتحة كاملة واجبة في كل ركعة.\n- يجب الإنصات والتدبر أثناء القراءة.",
                "- ترك قراءة الفاتحة أو قراءتها بشكل غير صحيح.\n- تحريك الجسم أثناء القراءة.\n- النظر إلى غير موضع السجود.",
                "video_asr_step1",
                "audio_asr_step1"
        ));

        // Add more steps for the complete prayer
        steps.add(new PrayerStep(
                "قراءة سورة بعد الفاتحة",
                "وضعية القيام",
                "قراءة سورة قصيرة بعد الفاتحة",
                "بعد الانتهاء من قراءة الفاتحة، اقرأ سورة قصيرة أو بعض الآيات من القرآن الكريم. يمكنك قراءة سورة الإخلاص كمثال.",
                "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾",
                "Qul huwa Allahu ahad. Allahu samad. Lam yalid wa lam yulad. Wa lam yakun lahu kufuwan ahad.",
                "قل هو الله أحد. الله الصمد. لم يلد ولم يولد. ولم يكن له كفواً أحد.",
                "- يفضل قراءة سورة كاملة بعد الفاتحة.\n- يجوز قراءة أي سورة أو آيات من القرآن.\n- الحفاظ على الخشوع والتدبر أثناء القراءة.",
                "- الخطأ في مخارج الحروف وصفاتها.\n- القراءة بسرعة دون تدبر معاني الآيات.\n- ترك قراءة سورة بعد الفاتحة.",
                "video_asr_step1",
                "audio_asr_step1"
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
                "video_asr_step1",
                "audio_asr_step1"
        ));

        steps.add(new PrayerStep(
                "الرفع من الركوع",
                "وضعية القيام",
                "الاعتدال والقيام من الركوع",
                "ارفع رأسك وجذعك من الركوع مع رفع يديك إلى مستوى الكتفين أو الأذنين قائلاً \"سمع الله لمن حمده\". ثم عندما تستوي واقفاً قل \"ربنا ولك الحمد\".",
                "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ، رَبَّنَا وَلَكَ الْحَمْدُ",
                "Sami'allahu liman hamidah, Rabbana wa lakal hamd",
                "سمع الله لمن حمده، ربنا ولك الحمد",
                "- يجب الاعتدال تماماً من الركوع قبل السجود.\n- الطمأنينة في هذا الركن مهمة.\n- قول الذكر المشروع كاملاً.",
                "- الإسراع في الرفع من الركوع دون طمأنينة.\n- عدم الاعتدال بشكل كامل قبل السجود.\n- ترك ذكر الرفع من الركوع.",
                "video_asr_step1",
                "audio_asr_step1"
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
                "video_asr_step1",
                "audio_asr_step1"
        ));

        steps.add(new PrayerStep(
                "الجلوس بين السجدتين",
                "وضعية الجلوس",
                "الجلوس بين السجدتين والدعاء",
                "ارفع رأسك من السجود قائلاً \"الله أكبر\" واجلس مفترشاً رجلك اليسرى والقدم اليمنى منصوبة، وضع يديك على ركبتيك. قل \"رب اغفر لي، رب اغفر لي\".",
                "رَبِّ اغْفِرْ لِي، رَبِّ اغْفِرْ لِي",
                "Rabbighfir li, Rabbighfir li",
                "رب اغفر لي، رب اغفر لي",
                "- الجلوس المطمئن بين السجدتين.\n- وضع اليدين على الركبتين أو الفخذين.\n- استقبال أصابع القدم اليمنى للقبلة.",
                "- الإسراع في الجلسة (نقر الجلسة).\n- ترك الدعاء بين السجدتين.\n- عدم الجلوس بالطريقة الصحيحة.",
                "video_asr_step1",
                "audio_asr_step1"
        ));
    }

    private void createMaghribPrayerSteps() {
        // Sample steps for Maghrib prayer
        // Similar structure but 3 rakats
        steps.add(new PrayerStep(
                "النية والتكبير",
                "وضعية القيام",
                "النية للصلاة والبدء بالتكبير",
                "اقف باستقامة متجهاً نحو القبلة. انوِ بقلبك أداء صلاة المغرب لله تعالى، ثم ارفع يديك إلى مستوى أذنيك أو كتفيك وقل \"الله أكبر\".",
                "الله أكبر",
                "Allahu Akbar",
                "الله أكبر",
                "- النية تكون في القلب ولا تُلفظ.\n- يجب أن تكون مستقبلاً للقبلة بكامل جسدك.\n- ارفع يديك حتى تحاذي أطراف أصابعك أذنيك أو كتفيك.",
                "- التلفظ بالنية.\n- رفع اليدين قبل التكبير أو بعده.\n- عدم استقبال القبلة بشكل صحيح.",
                "video_maghrib_step1",
                "audio_maghrib_step1"
        ));

        steps.add(new PrayerStep(
                "القيام وقراءة الفاتحة",
                "وضعية القيام",
                "وضع اليدين على الصدر وقراءة الفاتحة",
                "ضع يدك اليمنى فوق يدك اليسرى على صدرك. اقرأ دعاء الاستفتاح ثم أعوذ بالله من الشيطان الرجيم، بسم الله الرحمن الرحيم، ثم اقرأ سورة الفاتحة.",
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ ﴿١﴾ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿٢﴾ الرَّحْمَنِ الرَّحِيمِ ﴿٣﴾ مَالِكِ يَوْمِ الدِّينِ ﴿٤﴾ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ﴿٥﴾ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ﴿٦﴾ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ ﴿٧﴾",
                "Bismillahir rahmanir raheem. Alhamdu lillahi rabbil 'alamin. Ar-rahmanir raheem. Maliki yawmid deen. Iyyaka na'budu wa iyyaka nasta'in. Ihdinas siratal mustaqim. Siratal ladhina an'amta 'alayhim, ghayril maghdubi 'alayhim wa lad dallin.",
                "بسم الله الرحمن الرحيم. الحمد لله رب العالمين. الرحمن الرحيم. مالك يوم الدين. إياك نعبد وإياك نستعين. اهدنا الصراط المستقيم. صراط الذين أنعمت عليهم غير المغضوب عليهم ولا الضالين.",
                "- وضع اليد اليمنى فوق اليسرى على الصدر.\n- قراءة الفاتحة كاملة واجبة في كل ركعة.\n- يجب الإنصات والتدبر أثناء القراءة.",
                "- ترك قراءة الفاتحة أو قراءتها بشكل غير صحيح.\n- تحريك الجسم أثناء القراءة.\n- النظر إلى غير موضع السجود.",
                "video_maghrib_step1",
                "audio_maghrib_step1"
        ));

        // Add more steps for the complete prayer
        steps.add(new PrayerStep(
                "قراءة سورة بعد الفاتحة",
                "وضعية القيام",
                "قراءة سورة قصيرة بعد الفاتحة",
                "بعد الانتهاء من قراءة الفاتحة، اقرأ سورة قصيرة أو بعض الآيات من القرآن الكريم. يمكنك قراءة سورة الإخلاص كمثال.",
                "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾",
                "Qul huwa Allahu ahad. Allahu samad. Lam yalid wa lam yulad. Wa lam yakun lahu kufuwan ahad.",
                "قل هو الله أحد. الله الصمد. لم يلد ولم يولد. ولم يكن له كفواً أحد.",
                "- يفضل قراءة سورة كاملة بعد الفاتحة.\n- يجوز قراءة أي سورة أو آيات من القرآن.\n- الحفاظ على الخشوع والتدبر أثناء القراءة.",
                "- الخطأ في مخارج الحروف وصفاتها.\n- القراءة بسرعة دون تدبر معاني الآيات.\n- ترك قراءة سورة بعد الفاتحة.",
                "video_maghrib_step1",
                "audio_maghrib_step1"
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
                "video_maghrib_step1",
                "audio_maghrib_step1"
        ));

        steps.add(new PrayerStep(
                "الرفع من الركوع",
                "وضعية القيام",
                "الاعتدال والقيام من الركوع",
                "ارفع رأسك وجذعك من الركوع مع رفع يديك إلى مستوى الكتفين أو الأذنين قائلاً \"سمع الله لمن حمده\". ثم عندما تستوي واقفاً قل \"ربنا ولك الحمد\".",
                "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ، رَبَّنَا وَلَكَ الْحَمْدُ",
                "Sami'allahu liman hamidah, Rabbana wa lakal hamd",
                "سمع الله لمن حمده، ربنا ولك الحمد",
                "- يجب الاعتدال تماماً من الركوع قبل السجود.\n- الطمأنينة في هذا الركن مهمة.\n- قول الذكر المشروع كاملاً.",
                "- الإسراع في الرفع من الركوع دون طمأنينة.\n- عدم الاعتدال بشكل كامل قبل السجود.\n- ترك ذكر الرفع من الركوع.",
                "video_maghrib_step1",
                "audio_maghrib_step1"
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
                "video_maghrib_step1",
                "audio_maghrib_step1"
        ));

        steps.add(new PrayerStep(
                "الجلوس بين السجدتين",
                "وضعية الجلوس",
                "الجلوس بين السجدتين والدعاء",
                "ارفع رأسك من السجود قائلاً \"الله أكبر\" واجلس مفترشاً رجلك اليسرى والقدم اليمنى منصوبة، وضع يديك على ركبتيك. قل \"رب اغفر لي، رب اغفر لي\".",
                "رَبِّ اغْفِرْ لِي، رَبِّ اغْفِرْ لِي",
                "Rabbighfir li, Rabbighfir li",
                "رب اغفر لي، رب اغفر لي",
                "- الجلوس المطمئن بين السجدتين.\n- وضع اليدين على الركبتين أو الفخذين.\n- استقبال أصابع القدم اليمنى للقبلة.",
                "- الإسراع في الجلسة (نقر الجلسة).\n- ترك الدعاء بين السجدتين.\n- عدم الجلوس بالطريقة الصحيحة.",
                "video_maghrib_step1",
                "audio_maghrib_step1"
        ));
    }

    private void createIshaPrayerSteps() {
        // Sample steps for Isha prayer
        // Similar structure to Dhuhr but specific to Isha
        steps.add(new PrayerStep(
                "النية والتكبير",
                "وضعية القيام",
                "النية للصلاة والبدء بالتكبير",
                "اقف باستقامة متجهاً نحو القبلة. انوِ بقلبك أداء صلاة العشاء لله تعالى، ثم ارفع يديك إلى مستوى أذنيك أو كتفيك وقل \"الله أكبر\".",
                "الله أكبر",
                "Allahu Akbar",
                "الله أكبر",
                "- النية تكون في القلب ولا تُلفظ.\n- يجب أن تكون مستقبلاً للقبلة بكامل جسدك.\n- ارفع يديك حتى تحاذي أطراف أصابعك أذنيك أو كتفيك.",
                "- التلفظ بالنية.\n- رفع اليدين قبل التكبير أو بعده.\n- عدم استقبال القبلة بشكل صحيح.",
                "video_isha_step1",
                "audio_isha_step1"
        ));

        steps.add(new PrayerStep(
                "القيام وقراءة الفاتحة",
                "وضعية القيام",
                "وضع اليدين على الصدر وقراءة الفاتحة",
                "ضع يدك اليمنى فوق يدك اليسرى على صدرك. اقرأ دعاء الاستفتاح ثم أعوذ بالله من الشيطان الرجيم، بسم الله الرحمن الرحيم، ثم اقرأ سورة الفاتحة.",
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ ﴿١﴾ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿٢﴾ الرَّحْمَنِ الرَّحِيمِ ﴿٣﴾ مَالِكِ يَوْمِ الدِّينِ ﴿٤﴾ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ﴿٥﴾ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ﴿٦﴾ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ ﴿٧﴾",
                "Bismillahir rahmanir raheem. Alhamdu lillahi rabbil 'alamin. Ar-rahmanir raheem. Maliki yawmid deen. Iyyaka na'budu wa iyyaka nasta'in. Ihdinas siratal mustaqim. Siratal ladhina an'amta 'alayhim, ghayril maghdubi 'alayhim wa lad dallin.",
                "بسم الله الرحمن الرحيم. الحمد لله رب العالمين. الرحمن الرحيم. مالك يوم الدين. إياك نعبد وإياك نستعين. اهدنا الصراط المستقيم. صراط الذين أنعمت عليهم غير المغضوب عليهم ولا الضالين.",
                "- وضع اليد اليمنى فوق اليسرى على الصدر.\n- قراءة الفاتحة كاملة واجبة في كل ركعة.\n- يجب الإنصات والتدبر أثناء القراءة.",
                "- ترك قراءة الفاتحة أو قراءتها بشكل غير صحيح.\n- تحريك الجسم أثناء القراءة.\n- النظر إلى غير موضع السجود.",
                "video_isha_step1",
                "audio_isha_step1"
        ));

        // Add more steps for the complete prayer
        steps.add(new PrayerStep(
                "قراءة سورة بعد الفاتحة",
                "وضعية القيام",
                "قراءة سورة قصيرة بعد الفاتحة",
                "بعد الانتهاء من قراءة الفاتحة، اقرأ سورة قصيرة أو بعض الآيات من القرآن الكريم. يمكنك قراءة سورة الإخلاص كمثال.",
                "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾",
                "Qul huwa Allahu ahad. Allahu samad. Lam yalid wa lam yulad. Wa lam yakun lahu kufuwan ahad.",
                "قل هو الله أحد. الله الصمد. لم يلد ولم يولد. ولم يكن له كفواً أحد.",
                "- يفضل قراءة سورة كاملة بعد الفاتحة.\n- يجوز قراءة أي سورة أو آيات من القرآن.\n- الحفاظ على الخشوع والتدبر أثناء القراءة.",
                "- الخطأ في مخارج الحروف وصفاتها.\n- القراءة بسرعة دون تدبر معاني الآيات.\n- ترك قراءة سورة بعد الفاتحة.",
                "video_isha_step1",
                "audio_isha_step1"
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
                "video_isha_step1",
                "audio_isha_step1"
        ));

        steps.add(new PrayerStep(
                "الرفع من الركوع",
                "وضعية القيام",
                "الاعتدال والقيام من الركوع",
                "ارفع رأسك وجذعك من الركوع مع رفع يديك إلى مستوى الكتفين أو الأذنين قائلاً \"سمع الله لمن حمده\". ثم عندما تستوي واقفاً قل \"ربنا ولك الحمد\".",
                "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ، رَبَّنَا وَلَكَ الْحَمْدُ",
                "Sami'allahu liman hamidah, Rabbana wa lakal hamd",
                "سمع الله لمن حمده، ربنا ولك الحمد",
                "- يجب الاعتدال تماماً من الركوع قبل السجود.\n- الطمأنينة في هذا الركن مهمة.\n- قول الذكر المشروع كاملاً.",
                "- الإسراع في الرفع من الركوع دون طمأنينة.\n- عدم الاعتدال بشكل كامل قبل السجود.\n- ترك ذكر الرفع من الركوع.",
                "video_isha_step1",
                "audio_isha_step1"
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
                "video_isha_step1",
                "audio_isha_step1"
        ));

        steps.add(new PrayerStep(
                "الجلوس بين السجدتين",
                "وضعية الجلوس",
                "الجلوس بين السجدتين والدعاء",
                "ارفع رأسك من السجود قائلاً \"الله أكبر\" واجلس مفترشاً رجلك اليسرى والقدم اليمنى منصوبة، وضع يديك على ركبتيك. قل \"رب اغفر لي، رب اغفر لي\".",
                "رَبِّ اغْفِرْ لِي، رَبِّ اغْفِرْ لِي",
                "Rabbighfir li, Rabbighfir li",
                "رب اغفر لي، رب اغفر لي",
                "- الجلوس المطمئن بين السجدتين.\n- وضع اليدين على الركبتين أو الفخذين.\n- استقبال أصابع القدم اليمنى للقبلة.",
                "- الإسراع في الجلسة (نقر الجلسة).\n- ترك الدعاء بين السجدتين.\n- عدم الجلوس بالطريقة الصحيحة.",
                "video_isha_step1",
                "audio_isha_step1"
        ));
    }

    private void createDuhaPrayerSteps() {
        // Sample steps for Duha prayer
        // Optional prayer
        steps.add(new PrayerStep(
                "النية والتكبير",
                "وضعية القيام",
                "النية للصلاة والبدء بالتكبير",
                "اقف باستقامة متجهاً نحو القبلة. انوِ بقلبك أداء صلاة الضحى لله تعالى، ثم ارفع يديك إلى مستوى أذنيك أو كتفيك وقل \"الله أكبر\".",
                "الله أكبر",
                "Allahu Akbar",
                "الله أكبر",
                "- النية تكون في القلب ولا تُلفظ.\n- صلاة الضحى من ركعتين إلى ثمان ركعات.\n- وقتها من ارتفاع الشمس قيد رمح إلى قبيل الزوال.",
                "- التلفظ بالنية.\n- أداؤها قبل ارتفاع الشمس قيد رمح أو بعد الزوال.\n- عدم استقبال القبلة بشكل صحيح.",
                "video_duha_step1",
                "audio_duha_step1"
        ));

        steps.add(new PrayerStep(
                "القيام وقراءة الفاتحة",
                "وضعية القيام",
                "وضع اليدين على الصدر وقراءة الفاتحة",
                "ضع يدك اليمنى فوق يدك اليسرى على صدرك. اقرأ دعاء الاستفتاح ثم أعوذ بالله من الشيطان الرجيم، بسم الله الرحمن الرحيم، ثم اقرأ سورة الفاتحة.",
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ ﴿١﴾ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿٢﴾ الرَّحْمَنِ الرَّحِيمِ ﴿٣﴾ مَالِكِ يَوْمِ الدِّينِ ﴿٤﴾ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ﴿٥﴾ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ﴿٦﴾ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ ﴿٧﴾",
                "Bismillahir rahmanir raheem. Alhamdu lillahi rabbil 'alamin. Ar-rahmanir raheem. Maliki yawmid deen. Iyyaka na'budu wa iyyaka nasta'in. Ihdinas siratal mustaqim. Siratal ladhina an'amta 'alayhim, ghayril maghdubi 'alayhim wa lad dallin.",
                "بسم الله الرحمن الرحيم. الحمد لله رب العالمين. الرحمن الرحيم. مالك يوم الدين. إياك نعبد وإياك نستعين. اهدنا الصراط المستقيم. صراط الذين أنعمت عليهم غير المغضوب عليهم ولا الضالين.",
                "- وضع اليد اليمنى فوق اليسرى على الصدر.\n- قراءة الفاتحة كاملة واجبة في كل ركعة.\n- يجب الإنصات والتدبر أثناء القراءة.",
                "- ترك قراءة الفاتحة أو قراءتها بشكل غير صحيح.\n- تحريك الجسم أثناء القراءة.\n- النظر إلى غير موضع السجود.",
                "video_duha_step1",
                "audio_duha_step1"
        ));

        // Add more steps for the complete prayer
        steps.add(new PrayerStep(
                "قراءة سورة بعد الفاتحة",
                "وضعية القيام",
                "قراءة سورة قصيرة بعد الفاتحة",
                "بعد الانتهاء من قراءة الفاتحة، اقرأ سورة قصيرة أو بعض الآيات من القرآن الكريم. يمكنك قراءة سورة الإخلاص كمثال.",
                "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾",
                "Qul huwa Allahu ahad. Allahu samad. Lam yalid wa lam yulad. Wa lam yakun lahu kufuwan ahad.",
                "قل هو الله أحد. الله الصمد. لم يلد ولم يولد. ولم يكن له كفواً أحد.",
                "- يفضل قراءة سورة كاملة بعد الفاتحة.\n- يجوز قراءة أي سورة أو آيات من القرآن.\n- الحفاظ على الخشوع والتدبر أثناء القراءة.",
                "- الخطأ في مخارج الحروف وصفاتها.\n- القراءة بسرعة دون تدبر معاني الآيات.\n- ترك قراءة سورة بعد الفاتحة.",
                "video_duha_step1",
                "audio_duha_step1"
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
                "video_duha_step1",
                "audio_duha_step1"
        ));

        steps.add(new PrayerStep(
                "الرفع من الركوع",
                "وضعية القيام",
                "الاعتدال والقيام من الركوع",
                "ارفع رأسك وجذعك من الركوع مع رفع يديك إلى مستوى الكتفين أو الأذنين قائلاً \"سمع الله لمن حمده\". ثم عندما تستوي واقفاً قل \"ربنا ولك الحمد\".",
                "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ، رَبَّنَا وَلَكَ الْحَمْدُ",
                "Sami'allahu liman hamidah, Rabbana wa lakal hamd",
                "سمع الله لمن حمده، ربنا ولك الحمد",
                "- يجب الاعتدال تماماً من الركوع قبل السجود.\n- الطمأنينة في هذا الركن مهمة.\n- قول الذكر المشروع كاملاً.",
                "- الإسراع في الرفع من الركوع دون طمأنينة.\n- عدم الاعتدال بشكل كامل قبل السجود.\n- ترك ذكر الرفع من الركوع.",
                "video_duha_step1",
                "audio_duha_step1"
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
                "video_duha_step1",
                "audio_duha_step1"
        ));

        steps.add(new PrayerStep(
                "الجلوس بين السجدتين",
                "وضعية الجلوس",
                "الجلوس بين السجدتين والدعاء",
                "ارفع رأسك من السجود قائلاً \"الله أكبر\" واجلس مفترشاً رجلك اليسرى والقدم اليمنى منصوبة، وضع يديك على ركبتيك. قل \"رب اغفر لي، رب اغفر لي\".",
                "رَبِّ اغْفِرْ لِي، رَبِّ اغْفِرْ لِي",
                "Rabbighfir li, Rabbighfir li",
                "رب اغفر لي، رب اغفر لي",
                "- الجلوس المطمئن بين السجدتين.\n- وضع اليدين على الركبتين أو الفخذين.\n- استقبال أصابع القدم اليمنى للقبلة.",
                "- الإسراع في الجلسة (نقر الجلسة).\n- ترك الدعاء بين السجدتين.\n- عدم الجلوس بالطريقة الصحيحة.",
                "video_duha_step1",
                "audio_duha_step1"
        ));
    }

    private void createTahajjudPrayerSteps() {
        // Sample steps for Tahajjud prayer
        // Optional night prayer
        steps.add(new PrayerStep(
                "النية والتكبير",
                "وضعية القيام",
                "النية للصلاة والبدء بالتكبير",
                "اقف باستقامة متجهاً نحو القبلة. انوِ بقلبك أداء صلاة التهجد لله تعالى، ثم ارفع يديك إلى مستوى أذنيك أو كتفيك وقل \"الله أكبر\".",
                "الله أكبر",
                "Allahu Akbar",
                "الله أكبر",
                "- النية تكون في القلب ولا تُلفظ.\n- صلاة التهجد من أفضل النوافل.\n- وقتها بعد العشاء إلى طلوع الفجر، وأفضله الثلث الأخير من الليل.",
                "- التلفظ بالنية.\n- أداؤها قبل صلاة العشاء أو بعد طلوع الفجر.\n- عدم استقبال القبلة بشكل صحيح.",
                "video_tahajjud_step1",
                "audio_tahajjud_step1"
        ));

        steps.add(new PrayerStep(
                "القيام وقراءة الفاتحة",
                "وضعية القيام",
                "وضع اليدين على الصدر وقراءة الفاتحة",
                "ضع يدك اليمنى فوق يدك اليسرى على صدرك. اقرأ دعاء الاستفتاح ثم أعوذ بالله من الشيطان الرجيم، بسم الله الرحمن الرحيم، ثم اقرأ سورة الفاتحة.",
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ ﴿١﴾ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿٢﴾ الرَّحْمَنِ الرَّحِيمِ ﴿٣﴾ مَالِكِ يَوْمِ الدِّينِ ﴿٤﴾ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ﴿٥﴾ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ﴿٦﴾ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ ﴿٧﴾",
                "Bismillahir rahmanir raheem. Alhamdu lillahi rabbil 'alamin. Ar-rahmanir raheem. Maliki yawmid deen. Iyyaka na'budu wa iyyaka nasta'in. Ihdinas siratal mustaqim. Siratal ladhina an'amta 'alayhim, ghayril maghdubi 'alayhim wa lad dallin.",
                "بسم الله الرحمن الرحيم. الحمد لله رب العالمين. الرحمن الرحيم. مالك يوم الدين. إياك نعبد وإياك نستعين. اهدنا الصراط المستقيم. صراط الذين أنعمت عليهم غير المغضوب عليهم ولا الضالين.",
                "- وضع اليد اليمنى فوق اليسرى على الصدر.\n- قراءة الفاتحة كاملة واجبة في كل ركعة.\n- يجب الإنصات والتدبر أثناء القراءة.",
                "- ترك قراءة الفاتحة أو قراءتها بشكل غير صحيح.\n- تحريك الجسم أثناء القراءة.\n- النظر إلى غير موضع السجود.",
                "video_fajr_step1",
                "audio_fajr_step1"
        ));

        // Add more steps for the complete prayer
        steps.add(new PrayerStep(
                "قراءة سورة بعد الفاتحة",
                "وضعية القيام",
                "قراءة سورة قصيرة بعد الفاتحة",
                "بعد الانتهاء من قراءة الفاتحة، اقرأ سورة قصيرة أو بعض الآيات من القرآن الكريم. يمكنك قراءة سورة الإخلاص كمثال.",
                "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾",
                "Qul huwa Allahu ahad. Allahu samad. Lam yalid wa lam yulad. Wa lam yakun lahu kufuwan ahad.",
                "قل هو الله أحد. الله الصمد. لم يلد ولم يولد. ولم يكن له كفواً أحد.",
                "- يفضل قراءة سورة كاملة بعد الفاتحة.\n- يجوز قراءة أي سورة أو آيات من القرآن.\n- الحفاظ على الخشوع والتدبر أثناء القراءة.",
                "- الخطأ في مخارج الحروف وصفاتها.\n- القراءة بسرعة دون تدبر معاني الآيات.\n- ترك قراءة سورة بعد الفاتحة.",
                "video_fajr_step1",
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
                "video_fajr_step1",
                "audio_fajr_step1"
        ));

        steps.add(new PrayerStep(
                "الرفع من الركوع",
                "وضعية القيام",
                "الاعتدال والقيام من الركوع",
                "ارفع رأسك وجذعك من الركوع مع رفع يديك إلى مستوى الكتفين أو الأذنين قائلاً \"سمع الله لمن حمده\". ثم عندما تستوي واقفاً قل \"ربنا ولك الحمد\".",
                "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ، رَبَّنَا وَلَكَ الْحَمْدُ",
                "Sami'allahu liman hamidah, Rabbana wa lakal hamd",
                "سمع الله لمن حمده، ربنا ولك الحمد",
                "- يجب الاعتدال تماماً من الركوع قبل السجود.\n- الطمأنينة في هذا الركن مهمة.\n- قول الذكر المشروع كاملاً.",
                "- الإسراع في الرفع من الركوع دون طمأنينة.\n- عدم الاعتدال بشكل كامل قبل السجود.\n- ترك ذكر الرفع من الركوع.",
                "video_fajr_step1",
                "audio_fajr_step1"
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
                "video_fajr_step1",
                "audio_fajr_step1"
        ));

        steps.add(new PrayerStep(
                "الجلوس بين السجدتين",
                "وضعية الجلوس",
                "الجلوس بين السجدتين والدعاء",
                "ارفع رأسك من السجود قائلاً \"الله أكبر\" واجلس مفترشاً رجلك اليسرى والقدم اليمنى منصوبة، وضع يديك على ركبتيك. قل \"رب اغفر لي، رب اغفر لي\".",
                "رَبِّ اغْفِرْ لِي، رَبِّ اغْفِرْ لِي",
                "Rabbighfir li, Rabbighfir li",
                "رب اغفر لي، رب اغفر لي",
                "- الجلوس المطمئن بين السجدتين.\n- وضع اليدين على الركبتين أو الفخذين.\n- استقبال أصابع القدم اليمنى للقبلة.",
                "- الإسراع في الجلسة (نقر الجلسة).\n- ترك الدعاء بين السجدتين.\n- عدم الجلوس بالطريقة الصحيحة.",
                "video_fajr_step1",
                "audio_fajr_step1"
        ));
    }

    private void setupVideoPlayer() {
        // For a real app, you would load the video from assets or a URL
        // This is a simplified version for demonstration

        // Sample video URI (replace with your actual video path)
        // For demonstration, we'll use a dummy URI
        String videoPath = "android.resource://" + getPackageName() + "/raw/" + steps.get(currentStep).getVideoFile();
        Uri videoUri = Uri.parse(videoPath);

        try {
            // Setup video view
            videoView.setVideoURI(videoUri);

            // Create media controller
            mediaController = new MediaController(this);
            mediaController.setAnchorView(videoView);
            videoView.setMediaController(null); // We'll use our custom controls

            // Prepare video and start playing
            videoView.setOnPreparedListener(mp -> {
                // Start playback
                videoView.start();

                // Setup seek bar
                setupSeekBar(mp);

                // Update duration text
                int totalDuration = mp.getDuration();
                String totalTime = formatTime(totalDuration);
                tvDuration.setText("00:00 / " + totalTime);

                // Start seekbar update thread
                updateSeekBar();
            });

            // Set completion listener
            videoView.setOnCompletionListener(mp -> {
                // Change play button icon to reflect stopped state
                btnPlayPause.setImageResource(R.drawable.ic_play);
                isPlaying = false;
            });

        } catch (Exception e) {
            Toast.makeText(this, "Error loading video: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void setupSeekBar(MediaPlayer mp) {
        seekBar.setMax(mp.getDuration());
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    videoView.seekTo(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                // Pause video while seeking
                videoView.pause();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                // Resume video after seeking
                videoView.start();
                btnPlayPause.setImageResource(R.drawable.ic_pause);
                isPlaying = true;
            }
        });
    }

    private void updateSeekBar() {
        // Update seekbar position every 1 second
        new Thread(() -> {
            while (videoView != null) {
                try {
                    if (videoView.isPlaying()) {
                        int currentPosition = videoView.getCurrentPosition();
                        int duration = videoView.getDuration();

                        // Update UI on main thread
                        runOnUiThread(() -> {
                            seekBar.setProgress(currentPosition);
                            String currentTime = formatTime(currentPosition);
                            String totalTime = formatTime(duration);
                            tvDuration.setText(currentTime + " / " + totalTime);
                        });
                    }

                    // Sleep for 1 second
                    Thread.sleep(1000);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private String formatTime(int timeMs) {
        // Format time as MM:SS
        long minutes = TimeUnit.MILLISECONDS.toMinutes(timeMs);
        long seconds = TimeUnit.MILLISECONDS.toSeconds(timeMs) - TimeUnit.MINUTES.toSeconds(minutes);
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }

    private void setupListeners() {
        // Video control buttons
        btnPlayPause.setOnClickListener(v -> {
            if (isPlaying) {
                videoView.pause();
                btnPlayPause.setImageResource(R.drawable.ic_play);
            } else {
                videoView.start();
                btnPlayPause.setImageResource(R.drawable.ic_pause);
            }
            isPlaying = !isPlaying;
        });

        btnFullscreen.setOnClickListener(v -> {
            // Implement fullscreen functionality
            Toast.makeText(this, "الوضع ملء الشاشة", Toast.LENGTH_SHORT).show();
        });

        btnReplay.setOnClickListener(v -> {
            videoView.seekTo(0);
            videoView.start();
            btnPlayPause.setImageResource(R.drawable.ic_pause);
            isPlaying = true;
        });

        // Recitation buttons
        btnPlayRecitation.setOnClickListener(v -> {
            playRecitation();
        });

        btnPracticeRecitation.setOnClickListener(v -> {
            // Start recitation practice activity
            Intent intent = new Intent(TutorialActivity.this, PracticeActivity.class);
            intent.putExtra("practice_type", "recitation");
            intent.putExtra("prayer_id", prayerId);
            intent.putExtra("step_index", currentStep);
            startActivity(intent);
        });

        // Navigation buttons
        btnPrevious.setOnClickListener(v -> {
            navigateToPreviousStep();
        });

        btnNext.setOnClickListener(v -> {
            navigateToNextStep();
        });
    }

    private void playRecitation() {
        try {
            // Stop any currently playing recitation
            if (recitationPlayer != null) {
                recitationPlayer.release();
            }

            // Create new MediaPlayer for recitation
            recitationPlayer = new MediaPlayer();

            // For a real app, you would load audio from assets or a URL
            // This is a simplified version using a sample URI
            String audioPath = "android.resource://" + getPackageName() + "/raw/" + steps.get(currentStep).getAudioFile();
            Uri audioUri = Uri.parse(audioPath);

            recitationPlayer.setDataSource(this, audioUri);
            recitationPlayer.prepare();
            recitationPlayer.start();

            // Change button appearance temporarily
            btnPlayRecitation.setImageResource(R.drawable.ic_pause);

            // Reset button when audio completes
            recitationPlayer.setOnCompletionListener(mp -> {
                btnPlayRecitation.setImageResource(R.drawable.ic_play);
            });

        } catch (Exception e) {
            Toast.makeText(this, "خطأ في تشغيل التلاوة: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            btnPlayRecitation.setImageResource(R.drawable.ic_play);
        }
    }

    private void navigateToPreviousStep() {
        if (currentStep > 0) {
            currentStep--;
            updateStepContent();
            saveLastStep();
        } else {
            Toast.makeText(this, "هذه هي الخطوة الأولى", Toast.LENGTH_SHORT).show();
        }
    }

    private void navigateToNextStep() {
        if (currentStep < steps.size() - 1) {
            currentStep++;
            updateStepContent();
            saveLastStep();
            updatePrayerProgress();
        } else {
            // Last step completed
            Toast.makeText(this, "أحسنت! لقد أكملت جميع خطوات الصلاة", Toast.LENGTH_SHORT).show();

            // Update progress to indicate completion
            if (currentUser != null) {
                // Increment progress percentage in Firebase
                incrementPrayerProgress();
            }

            // Option to go to practice mode
            showPracticePrompt();
        }
    }

    private void updateStepContent() {
        // Reset video position for new step
        resetVideoForNewStep();

        // Get current step
        PrayerStep step = steps.get(currentStep);

        // Update step position indicator
        tvStepCount.setText((currentStep + 1) + "/" + steps.size());

        // Calculate and update progress bar
        int progressPercentage = (int) (((float) (currentStep + 1) / steps.size()) * 100);
        stepProgressBar.setProgress(progressPercentage);

        // Update prayer part name
        tvPrayerPartName.setText(step.getPrayerPartName());

        // Update step title and description
        tvStepTitle.setText(step.getTitle());
        tvStepDescription.setText(step.getDescription());

        // Update recitation text
        tvRecitationArabic.setText(step.getRecitationArabic());
        tvRecitationTransliteration.setText(step.getRecitationTransliteration());
        tvRecitationTranslation.setText(step.getRecitationTranslation());

        // Update notes and mistakes
        tvNotes.setText(step.getNotes());
        tvMistakes.setText(step.getMistakes());

        // Update video
        updateVideoSource(step.getVideoFile());
    }

    private void resetVideoForNewStep() {
        // Stop and reset any currently playing video
        if (videoView != null) {
            videoView.stopPlayback();
            isPlaying = false;
            btnPlayPause.setImageResource(R.drawable.ic_play);
        }
    }

    private void updateVideoSource(String videoFileName) {
        try {
            // For a real app, you would load from assets or a URL
            // This is a simplified version for demonstration
            String videoPath = "android.resource://" + getPackageName() + "/raw/" + videoFileName;
            Uri videoUri = Uri.parse(videoPath);

            videoView.setVideoURI(videoUri);
            videoView.requestFocus();

            // Prepare and start video
            videoView.setOnPreparedListener(mp -> {
                videoView.start();
                btnPlayPause.setImageResource(R.drawable.ic_pause);
                isPlaying = true;

                // Setup seek bar
                setupSeekBar(mp);
            });

        } catch (Exception e) {
            Toast.makeText(this, "خطأ في تحميل الفيديو: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void saveLastStep() {
        if (currentUser != null) {
            // Save last viewed step to Firebase
            mDatabase.child("users").child(currentUser.getUid()).child("progress")
                    .child("lastPrayer").setValue(prayerId);

            mDatabase.child("users").child(currentUser.getUid()).child("progress")
                    .child("lastStep").setValue(currentStep);
        }
    }

    private void updatePrayerProgress() {
        // Update progress after each step completion
        if (currentUser != null) {
            // Calculate progress percentage based on completed steps
            int progressPercentage = (int) (((float) (currentStep + 1) / steps.size()) * 100);

            // Set as current prayer progress if it's higher than existing
            DatabaseReference progressRef = mDatabase.child("users").child(currentUser.getUid())
                    .child("progress").child(prayerId + "Progress");

            progressRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    Integer currentProgress = dataSnapshot.getValue(Integer.class);
                    if (currentProgress == null || progressPercentage > currentProgress) {
                        progressRef.setValue(progressPercentage);

                        // Also update overall progress
                        updateOverallProgress();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    // Handle error
                }
            });
        }
    }

    private void incrementPrayerProgress() {
        if (currentUser != null) {
            // Increment progress by 10% (or another value) when completing all steps
            DatabaseReference progressRef = mDatabase.child("users").child(currentUser.getUid())
                    .child("progress").child(prayerId + "Progress");

            progressRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    Integer currentProgress = dataSnapshot.getValue(Integer.class);
                    if (currentProgress != null) {
                        int newProgress = Math.min(currentProgress + 10, 100); // Increment but cap at 100%
                        progressRef.setValue(newProgress);

                        // Also update overall progress
                        updateOverallProgress();

                        // Check for achievements
                        checkForAchievements(newProgress);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    // Handle error
                }
            });
        }
    }

    private void updateOverallProgress() {
        if (currentUser != null) {
            DatabaseReference userProgressRef = mDatabase.child("users").child(currentUser.getUid()).child("progress");

            userProgressRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    // Calculate average of all prayer progresses
                    int fajrProgress = dataSnapshot.child("fajrProgress").getValue(Integer.class) != null ?
                            dataSnapshot.child("fajrProgress").getValue(Integer.class) : 0;
                    int dhuhrProgress = dataSnapshot.child("dhuhrProgress").getValue(Integer.class) != null ?
                            dataSnapshot.child("dhuhrProgress").getValue(Integer.class) : 0;
                    int asrProgress = dataSnapshot.child("asrProgress").getValue(Integer.class) != null ?
                            dataSnapshot.child("asrProgress").getValue(Integer.class) : 0;
                    int maghribProgress = dataSnapshot.child("maghribProgress").getValue(Integer.class) != null ?
                            dataSnapshot.child("maghribProgress").getValue(Integer.class) : 0;
                    int ishaProgress = dataSnapshot.child("ishaProgress").getValue(Integer.class) != null ?
                            dataSnapshot.child("ishaProgress").getValue(Integer.class) : 0;

                    int totalProgress = fajrProgress + dhuhrProgress + asrProgress + maghribProgress + ishaProgress;
                    int overallProgress = totalProgress / 5;

                    // Update overall progress
                    userProgressRef.child("overallProgress").setValue(overallProgress);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    // Handle error
                }
            });
        }
    }

    private void checkForAchievements(int newProgress) {
        // Example achievement logic
        if (newProgress >= 100) {
            // Prayer mastery achievement
            addAchievement("إتقان صلاة " + prayerName, "أكملت جميع خطوات صلاة " + prayerName + " بنجاح");
        } else if (newProgress >= 50 && prayerId.equals("fajr")) {
            // Fajr halfway achievement
            addAchievement("تقدم في صلاة الفجر", "أكملت 50% من دروس صلاة الفجر");
        }
    }

    private void addAchievement(String title, String description) {
        if (currentUser != null) {
            // Create achievement object
            Map<String, Object> achievement = new HashMap<>();
            achievement.put("title", title);
            achievement.put("description", description);
            achievement.put("timestamp", System.currentTimeMillis());

            // Add to user's achievements
            mDatabase.child("users").child(currentUser.getUid())
                    .child("achievements").push().setValue(achievement);

            // Show achievement notification
            Toast.makeText(this, "إنجاز جديد: " + title, Toast.LENGTH_LONG).show();
        }
    }

    private void showPracticePrompt() {
        // Show dialog asking if user wants to practice
        new AlertDialog.Builder(this)
                .setTitle("أحسنت!")
                .setMessage("لقد أكملت التعلم النظري. هل تريد الانتقال إلى وضع التدريب لتطبيق ما تعلمته؟")
                .setPositiveButton("نعم، أريد التدريب", (dialog, which) -> {
                    // Navigate to practice activity
                    Intent intent = new Intent(TutorialActivity.this, PracticeActivity.class);
                    intent.putExtra("prayer_id", prayerId);
                    intent.putExtra("prayer_name", prayerName);
                    startActivity(intent);
                })
                .setNegativeButton("لاحقاً", (dialog, which) -> {
                    dialog.dismiss();
                })
                .show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Pause video when activity is paused
        if (videoView != null && videoView.isPlaying()) {
            videoView.pause();
            btnPlayPause.setImageResource(R.drawable.ic_play);
            isPlaying = false;
        }

        // Pause recitation if playing
        if (recitationPlayer != null && recitationPlayer.isPlaying()) {
            recitationPlayer.pause();
            btnPlayRecitation.setImageResource(R.drawable.ic_play);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Release resources
        if (videoView != null) {
            videoView.stopPlayback();
        }

        if (recitationPlayer != null) {
            recitationPlayer.release();
            recitationPlayer = null;
        }
    }

    // Inner class for prayer steps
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
        private String videoFile;
        private String audioFile;

        public PrayerStep(String title, String prayerPartName, String subtitle, String description,
                          String recitationArabic, String recitationTransliteration, String recitationTranslation,
                          String notes, String mistakes, String videoFile, String audioFile) {
            this.title = title;
            this.prayerPartName = prayerPartName;
            this.subtitle = subtitle;
            this.description = description;
            this.recitationArabic = recitationArabic;
            this.recitationTransliteration = recitationTransliteration;
            this.recitationTranslation = recitationTranslation;
            this.notes = notes;
            this.mistakes = mistakes;
            this.videoFile = videoFile;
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

        public String getVideoFile() {
            return videoFile;
        }

        public String getAudioFile() {
            return audioFile;
        }
    }
}