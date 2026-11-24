package com.example.courtmate.ui.profile;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.courtmate.R;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.RatingStore;
import com.google.android.material.button.MaterialButton;

public class HelpFeedbackActivity extends BaseActivity {

    private TextView chipBooking, chipMatch, chipBug;
    private String selectedTopic = "Court Booking";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help_feedback);

        View header = findViewById(R.id.headerHelpFeedback);
        if (header != null) {
            final int baseTop = header.getPaddingTop();
            ViewCompat.setOnApplyWindowInsetsListener(header, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
                v.setPadding(
                        v.getPaddingLeft(),
                        Math.max(baseTop, bars.top + 8),
                        v.getPaddingRight(),
                        v.getPaddingBottom()
                );
                return insets;
            });
        }

        ImageButton btnBack = findViewById(R.id.btnBackHelp);
        btnBack.setOnClickListener(v -> finish());

        styleCard(findViewById(R.id.cardFaq1));
        styleCard(findViewById(R.id.cardFaq2));
        styleCard(findViewById(R.id.cardFaq3));
        styleCard(findViewById(R.id.cardFeedbackForm));

        setupFaqToggle(findViewById(R.id.cardFaq1), findViewById(R.id.tvFaqAns1));
        setupFaqToggle(findViewById(R.id.cardFaq2), findViewById(R.id.tvFaqAns2));
        setupFaqToggle(findViewById(R.id.cardFaq3), findViewById(R.id.tvFaqAns3));

        chipBooking = findViewById(R.id.chipTopicBooking);
        chipMatch = findViewById(R.id.chipTopicMatch);
        chipBug = findViewById(R.id.chipTopicBug);

        chipBooking.setOnClickListener(v -> selectTopic("Court Booking"));
        chipMatch.setOnClickListener(v -> selectTopic("Matches & Clubs"));
        chipBug.setOnClickListener(v -> selectTopic("App Experience"));

        selectTopic("Court Booking");

        RatingBar ratingBar = findViewById(R.id.ratingBarApp);
        EditText etComment = findViewById(R.id.etFeedbackContent);
        styleInputBox(etComment);

        MaterialButton btnSubmit = findViewById(R.id.btnSubmitFeedback);
        btnSubmit.setOnClickListener(v -> {
            float stars = ratingBar.getRating();

            if (stars <= 0f) {
                Toast.makeText(
                        this,
                        R.string.feedback_select_star,
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            String comment = etComment.getText().toString().trim();

            RatingStore.submitRatingAndFeedback(
                    this,
                    null,
                    selectedTopic,
                    stars,
                    comment
            );

            Toast.makeText(
                    this,
                    R.string.feedback_submitted,
                    Toast.LENGTH_SHORT
            ).show();

            finish();
        });

        findViewById(R.id.btnCallHotline).setOnClickListener(v -> {
            Intent intent = new Intent(
                    Intent.ACTION_DIAL,
                    Uri.parse("tel:02838102024")
            );
            startActivity(intent);
        });

        findViewById(R.id.btnEmailSupport).setOnClickListener(v -> {
            Intent intent = new Intent(
                    Intent.ACTION_SENDTO,
                    Uri.parse("mailto:support@courtmate.vn")
            );

            intent.putExtra(
                    Intent.EXTRA_SUBJECT,
                    getString(R.string.email_support_subject)
            );

            startActivity(Intent.createChooser(
                    intent,
                    getString(R.string.email_send_chooser)
            ));
        });
    }

    private void setupFaqToggle(View card, View answer) {
        card.setOnClickListener(v -> {
            boolean isVisible = answer.getVisibility() == View.VISIBLE;
            answer.setVisibility(isVisible ? View.GONE : View.VISIBLE);
        });
    }

    private void selectTopic(String topic) {
        selectedTopic = topic;

        styleChip(chipBooking, "Court Booking".equals(topic));
        styleChip(chipMatch, "Matches & Clubs".equals(topic));
        styleChip(chipBug, "App Experience".equals(topic));
    }

    private void styleChip(TextView chip, boolean selected) {
        float density = getResources().getDisplayMetrics().density;

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(100 * density);

        if (selected) {
            bg.setColor(Color.parseColor("#E8F5E9"));
            bg.setStroke(
                    (int) (1 * density),
                    Color.parseColor("#1E9E4A")
            );
            chip.setTextColor(Color.parseColor("#1E9E4A"));
        } else {
            bg.setColor(Color.WHITE);
            bg.setStroke(
                    (int) (1 * density),
                    Color.parseColor("#E5E7EB")
            );
            chip.setTextColor(Color.parseColor("#374151"));
        }

        chip.setBackground(bg);
    }

    private void styleCard(View view) {
        float density = getResources().getDisplayMetrics().density;

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(16 * density);
        bg.setStroke(
                (int) (1 * density),
                Color.parseColor("#E5E7EB")
        );

        view.setBackground(bg);
    }

    private void styleInputBox(View view) {
        float density = getResources().getDisplayMetrics().density;

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#F9FAFB"));
        bg.setCornerRadius(12 * density);
        bg.setStroke(
                (int) (1 * density),
                Color.parseColor("#D1D5DB")
        );

        view.setBackground(bg);
    }
}