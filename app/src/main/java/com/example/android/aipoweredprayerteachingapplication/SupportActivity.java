package com.example.android.aipoweredprayerteachingapplication;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class SupportActivity extends AppCompatActivity {

    // UI components - Toolbar
    private Toolbar toolbar;

    // UI components - Search
    private EditText etSearch;

    // UI components - Quick Help
    private RecyclerView rvQuickHelp;
    private List<QuickHelpItem> quickHelpItems;
    private QuickHelpAdapter quickHelpAdapter;

    // UI components - Tutorial videos
    private LinearLayout layoutTutorial1, layoutTutorial2, layoutTutorial3, layoutSeeAllVideos;

    // UI components - FAQs
    private LinearLayout layoutFaq1, layoutFaq2, layoutFaq3, layoutFaq4, layoutSeeAllFaqs;
    private TextView tvFaq1Answer, tvFaq2Answer, tvFaq3Answer, tvFaq4Answer;
    private ImageView ivExpandFaq1, ivExpandFaq2, ivExpandFaq3, ivExpandFaq4;
    private boolean isFaq1Expanded = false, isFaq2Expanded = false, isFaq3Expanded = false, isFaq4Expanded = false;

    // UI components - Contact Support
    private LinearLayout layoutEmailSupport, layoutSupportForm, layoutLiveChat;
    private TextView tvChatStatus;
    private ExtendedFloatingActionButton fabContactSupport;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_support);

        // Initialize UI components
        initializeUI();

        // Setup toolbar
        setupToolbar();

        // Setup quick help items
        setupQuickHelp();

        // Setup listeners
        setupListeners();

        // Setup search functionality
        setupSearch();
    }

    private void initializeUI() {
        // Toolbar
        toolbar = findViewById(R.id.toolbar);

        // Search
        etSearch = findViewById(R.id.etSearch);

        // Quick Help
        rvQuickHelp = findViewById(R.id.rvQuickHelp);

        // Tutorial videos
        layoutTutorial1 = findViewById(R.id.layoutTutorial1);
        layoutTutorial2 = findViewById(R.id.layoutTutorial2);
        layoutTutorial3 = findViewById(R.id.layoutTutorial3);
        layoutSeeAllVideos = findViewById(R.id.layoutSeeAllVideos);

        // FAQs
        layoutFaq1 = findViewById(R.id.layoutFaq1);
        layoutFaq2 = findViewById(R.id.layoutFaq2);
        layoutFaq3 = findViewById(R.id.layoutFaq3);
        layoutFaq4 = findViewById(R.id.layoutFaq4);
        layoutSeeAllFaqs = findViewById(R.id.layoutSeeAllFaqs);

        tvFaq1Answer = findViewById(R.id.tvFaq1Answer);
        tvFaq2Answer = findViewById(R.id.tvFaq2Answer);
        tvFaq3Answer = findViewById(R.id.tvFaq3Answer);
        tvFaq4Answer = findViewById(R.id.tvFaq4Answer);

        ivExpandFaq1 = findViewById(R.id.ivExpandFaq1);
        ivExpandFaq2 = findViewById(R.id.ivExpandFaq2);
        ivExpandFaq3 = findViewById(R.id.ivExpandFaq3);
        ivExpandFaq4 = findViewById(R.id.ivExpandFaq4);

        // Contact Support
        layoutEmailSupport = findViewById(R.id.layoutEmailSupport);
        layoutSupportForm = findViewById(R.id.layoutSupportForm);
        layoutLiveChat = findViewById(R.id.layoutLiveChat);
        tvChatStatus = findViewById(R.id.tvChatStatus);
        fabContactSupport = findViewById(R.id.fabContactSupport);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupQuickHelp() {
        // Initialize quick help items
        quickHelpItems = new ArrayList<>();
        quickHelpItems.add(new QuickHelpItem(R.drawable.ic_camera_help, getString(R.string.camera_setup)));
        quickHelpItems.add(new QuickHelpItem(R.drawable.ic_posture_analysis, getString(R.string.posture_analysis)));
        quickHelpItems.add(new QuickHelpItem(R.drawable.ic_voice_recognition, getString(R.string.voice_recognition)));
        quickHelpItems.add(new QuickHelpItem(R.drawable.ic_account_help, getString(R.string.account_setup)));

        // Set up RecyclerView
        quickHelpAdapter = new QuickHelpAdapter(this, quickHelpItems);
        rvQuickHelp.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvQuickHelp.setAdapter(quickHelpAdapter);
    }

    private void setupListeners() {
        // Tutorial video listeners
        layoutTutorial1.setOnClickListener(v -> openTutorialVideo("intro"));
        layoutTutorial2.setOnClickListener(v -> openTutorialVideo("practice"));
        layoutTutorial3.setOnClickListener(v -> openTutorialVideo("tracking"));
        layoutSeeAllVideos.setOnClickListener(v -> openAllTutorialVideos());

        // FAQ listeners
        layoutFaq1.setOnClickListener(v -> toggleFaqAnswer(1, tvFaq1Answer, ivExpandFaq1, isFaq1Expanded));
        layoutFaq2.setOnClickListener(v -> toggleFaqAnswer(2, tvFaq2Answer, ivExpandFaq2, isFaq2Expanded));
        layoutFaq3.setOnClickListener(v -> toggleFaqAnswer(3, tvFaq3Answer, ivExpandFaq3, isFaq3Expanded));
        layoutFaq4.setOnClickListener(v -> toggleFaqAnswer(4, tvFaq4Answer, ivExpandFaq4, isFaq4Expanded));
        layoutSeeAllFaqs.setOnClickListener(v -> openAllFaqs());

        // Contact support listeners
        layoutEmailSupport.setOnClickListener(v -> sendSupportEmail());
        layoutSupportForm.setOnClickListener(v -> openSupportForm());
        layoutLiveChat.setOnClickListener(v -> startLiveChat());
        fabContactSupport.setOnClickListener(v -> showSupportOptions());
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Do nothing
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Filter FAQs and help items based on search query
                String query = s.toString().toLowerCase().trim();
                filterContent(query);
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Do nothing
            }
        });
    }

    private void filterContent(String query) {
        // In a real app, you would implement filtering logic here
        // For demonstration, we'll just show a toast
        if (!query.isEmpty()) {
            Toast.makeText(this, "جاري البحث عن: " + query, Toast.LENGTH_SHORT).show();
        }
    }

    private void openTutorialVideo(String videoId) {
        // In a real app, you would open the video player activity with the specific video
        Toast.makeText(this, "فتح الفيديو التعليمي: " + videoId, Toast.LENGTH_SHORT).show();

        // Example implementation - could navigate to a VideoPlayerActivity
        // Intent intent = new Intent(SupportActivity.this, VideoPlayerActivity.class);
        // intent.putExtra("video_id", videoId);
        // startActivity(intent);
    }

    private void openAllTutorialVideos() {
        // In a real app, you would navigate to a screen with all tutorial videos
        Toast.makeText(this, "عرض جميع مقاطع الفيديو التعليمية", Toast.LENGTH_SHORT).show();
    }

    private void toggleFaqAnswer(int faqNumber, TextView answerTextView, ImageView expandIcon, boolean isExpanded) {
        // Toggle visibility of answer
        if (isExpanded) {
            answerTextView.setVisibility(View.GONE);
            expandIcon.setImageResource(R.drawable.ic_expand);
        } else {
            answerTextView.setVisibility(View.VISIBLE);
            expandIcon.setImageResource(R.drawable.ic_collapse);

            // Hide other answers
            if (faqNumber != 1) {
                tvFaq1Answer.setVisibility(View.GONE);
                ivExpandFaq1.setImageResource(R.drawable.ic_expand);
                isFaq1Expanded = false;
            }
            if (faqNumber != 2) {
                tvFaq2Answer.setVisibility(View.GONE);
                ivExpandFaq2.setImageResource(R.drawable.ic_expand);
                isFaq2Expanded = false;
            }
            if (faqNumber != 3) {
                tvFaq3Answer.setVisibility(View.GONE);
                ivExpandFaq3.setImageResource(R.drawable.ic_expand);
                isFaq3Expanded = false;
            }
            if (faqNumber != 4) {
                tvFaq4Answer.setVisibility(View.GONE);
                ivExpandFaq4.setImageResource(R.drawable.ic_expand);
                isFaq4Expanded = false;
            }
        }

        // Update state
        switch (faqNumber) {
            case 1:
                isFaq1Expanded = !isFaq1Expanded;
                break;
            case 2:
                isFaq2Expanded = !isFaq2Expanded;
                break;
            case 3:
                isFaq3Expanded = !isFaq3Expanded;
                break;
            case 4:
                isFaq4Expanded = !isFaq4Expanded;
                break;
        }
    }

    private void openAllFaqs() {
        // In a real app, you would navigate to a complete FAQ screen
        Toast.makeText(this, "عرض جميع الأسئلة الشائعة", Toast.LENGTH_SHORT).show();
    }

    private void sendSupportEmail() {
        try {
            Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
            emailIntent.setData(Uri.parse("mailto:support@prayerapp.com"));
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, "استفسار من تطبيق تعليم الصلاة");
            startActivity(Intent.createChooser(emailIntent, "إرسال بريد إلكتروني"));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "لا يوجد تطبيق بريد إلكتروني مثبت", Toast.LENGTH_SHORT).show();
        }
    }

    private void openSupportForm() {
        // In a real app, you would navigate to a support form screen
        Toast.makeText(this, "فتح نموذج الدعم", Toast.LENGTH_SHORT).show();

        // Example implementation
        // Intent intent = new Intent(SupportActivity.this, SupportFormActivity.class);
        // startActivity(intent);
    }

    private void startLiveChat() {
        // In a real app, you would initialize a chat SDK or navigate to a chat screen
        Toast.makeText(this, "بدء الدردشة المباشرة مع فريق الدعم", Toast.LENGTH_SHORT).show();
    }

    private void showSupportOptions() {
        // In a real app, you might show a dialog with support options
        // For simplicity, we'll just scroll to the contact support section
        layoutEmailSupport.requestFocus();
        layoutEmailSupport.getParent().requestChildFocus(layoutEmailSupport, layoutEmailSupport);
    }

    // Inner classes for RecyclerView

    // Quick Help Item class
    private static class QuickHelpItem {
        private int iconResourceId;
        private String categoryName;

        public QuickHelpItem(int iconResourceId, String categoryName) {
            this.iconResourceId = iconResourceId;
            this.categoryName = categoryName;
        }

        public int getIconResourceId() {
            return iconResourceId;
        }

        public String getCategoryName() {
            return categoryName;
        }
    }

    // Quick Help Adapter
    private static class QuickHelpAdapter extends RecyclerView.Adapter<QuickHelpAdapter.ViewHolder> {
        private Context context;
        private List<QuickHelpItem> items;

        public QuickHelpAdapter(Context context, List<QuickHelpItem> items) {
            this.context = context;
            this.items = items;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_quick_help, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            QuickHelpItem item = items.get(position);

            holder.ivHelpIcon.setImageResource(item.getIconResourceId());
            holder.tvHelpCategory.setText(item.getCategoryName());

            holder.itemView.setOnClickListener(v -> {
                // Handle quick help item click
                Toast.makeText(context, "مساعدة سريعة: " + item.getCategoryName(), Toast.LENGTH_SHORT).show();

                // In a real app, you would navigate to a specific help article
                // Intent intent = new Intent(context, HelpArticleActivity.class);
                // intent.putExtra("category", item.getCategoryName());
                // context.startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            ImageView ivHelpIcon;
            TextView tvHelpCategory;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                ivHelpIcon = itemView.findViewById(R.id.ivHelpIcon);
                tvHelpCategory = itemView.findViewById(R.id.tvHelpCategory);
            }
        }
    }
}