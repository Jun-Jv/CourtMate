package com.example.courtmate.ui.booking;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.example.courtmate.R;
import com.example.courtmate.model.BookingRecord;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.ui.main.MainActivity;
import com.example.courtmate.ui.pathfinding.PathfindingActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.example.courtmate.utils.RatingStore;
import com.google.android.material.button.MaterialButton;

public class BookingDetailActivity extends BaseActivity {

    public static final String EXTRA_BOOKING_ID = "extra_booking_id";

    private String bookingId;
    private BookingRecord record;

    private TextView tvStatus;
    private TextView tvBookingId;
    private TextView tvDateTime;
    private TextView tvSessionSub;
    private TextView tvVenueName;
    private TextView tvVenueAddress;
    private TextView tvReception;
    private TextView tvBookedBy;
    private TextView tvDueAtCourt;
    private TextView tvNote;
    private MaterialButton btnRateBooking;
    private MaterialButton btnCancelBooking;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_detail);

        ImageButton btnBack = findViewById(R.id.btnBackBookingDetail);
        btnBack.setOnClickListener(v -> finish());

        bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);
        record = CourtBookingStore.findById(this, bookingId);

        tvStatus = findViewById(R.id.tvDetailStatus);
        tvBookingId = findViewById(R.id.tvDetailBookingId);
        tvDateTime = findViewById(R.id.tvDetailDateTime);
        tvSessionSub = findViewById(R.id.tvDetailSessionSub);
        tvVenueName = findViewById(R.id.tvDetailVenueName);
        tvVenueAddress = findViewById(R.id.tvDetailVenueAddress);
        tvReception = findViewById(R.id.tvDetailReception);
        tvBookedBy = findViewById(R.id.tvDetailBookedBy);
        tvDueAtCourt = findViewById(R.id.tvDetailDueAtCourt);
        tvNote = findViewById(R.id.tvDetailNote);

        MaterialButton btnDirections = findViewById(R.id.btnGetDirections);
        btnRateBooking = findViewById(R.id.btnRateBooking);
        MaterialButton btnReschedule = findViewById(R.id.btnRescheduleBooking);
        btnCancelBooking = findViewById(R.id.btnOpenCancelBooking);
        MaterialButton btnBackToHome = findViewById(R.id.btnBackToHome);

        btnDirections.setOnClickListener(v -> {
            if (record == null) return;
            Intent intent = new Intent(this, PathfindingActivity.class);
            intent.putExtra(PathfindingActivity.EXTRA_DEST_LAT, record.getLatitude());
            intent.putExtra(PathfindingActivity.EXTRA_DEST_LON, record.getLongitude());
            intent.putExtra(PathfindingActivity.EXTRA_DEST_NAME, record.getVenueName());
            startActivity(intent);
        });

        btnRateBooking.setOnClickListener(v -> showRateDialog());

        btnReschedule.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookCourtActivity.class);
            if (record != null) {
                intent.putExtra(BookCourtActivity.EXTRA_VENUE_NAME, record.getVenueName());
                intent.putExtra(BookCourtActivity.EXTRA_VENUE_ADDRESS, record.getVenueAddress());
                intent.putExtra(BookCourtActivity.EXTRA_LAT, record.getLatitude());
                intent.putExtra(BookCourtActivity.EXTRA_LON, record.getLongitude());
            }
            startActivity(intent);
        });

        btnCancelBooking.setOnClickListener(v -> {
            if (record == null) return;
            Intent intent = new Intent(this, CancelBookingActivity.class);
            intent.putExtra(CancelBookingActivity.EXTRA_BOOKING_ID, record.getBookingId());
            startActivity(intent);
        });

        btnBackToHome.setOnClickListener(v -> {
            Intent intent = new Intent(BookingDetailActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        bindData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        record = CourtBookingStore.findById(this, bookingId);
        bindData();
    }

    private void showRateDialog() {
        if (record == null) return;

        if (RatingStore.isTargetRated(this, record.getBookingId())) {
            Toast.makeText(this, R.string.rating_already, Toast.LENGTH_SHORT).show();
            return;
        }

        float density = getResources().getDisplayMetrics().density;

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(
                (int) (20 * density),
                (int) (16 * density),
                (int) (20 * density),
                (int) (8 * density)
        );

        RatingBar ratingBar = new RatingBar(this);
        ratingBar.setNumStars(5);
        ratingBar.setStepSize(0.5f);
        ratingBar.setRating(5.0f);
        ratingBar.setProgressTintList(
                ColorStateList.valueOf(Color.parseColor("#1E9E4A"))
        );

        LinearLayout.LayoutParams rbParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );

        rbParams.gravity = Gravity.CENTER_HORIZONTAL;
        ratingBar.setLayoutParams(rbParams);

        EditText etComment = new EditText(this);
        etComment.setHint(R.string.rating_hint);
        etComment.setMinLines(2);

        LinearLayout.LayoutParams etParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );

        etParams.topMargin = (int) (12 * density);
        etComment.setLayoutParams(etParams);

        container.addView(ratingBar);
        container.addView(etComment);

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.rating_title, record.getVenueName()))
                .setView(container)
                .setPositiveButton(R.string.rating_submit, (dialog, which) -> {

                    float stars = ratingBar.getRating();

                    if (stars <= 0f) {
                        Toast.makeText(
                                this,
                                R.string.rating_select_star,
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    RatingStore.submitRatingAndFeedback(
                            this,
                            record.getBookingId(),
                            record.getVenueName(),
                            stars,
                            etComment.getText().toString().trim()
                    );

                    Toast.makeText(
                            this,
                            R.string.rating_thanks,
                            Toast.LENGTH_SHORT
                    ).show();

                    updateRateButtonState();
                })
                .setNegativeButton(R.string.review_cancel, null)
                .show();
    }
    private void updateRateButtonState() {
        if (record == null || btnRateBooking == null) return;
        boolean isCancelled = "CANCELLED".equalsIgnoreCase(record.getStatus());
        boolean alreadyRated = RatingStore.isTargetRated(this, record.getBookingId());

        if (isCancelled) {
            btnRateBooking.setEnabled(false);
            btnRateBooking.setText(R.string.rating_unavailable);
            btnRateBooking.setTextColor(Color.parseColor("#9CA3AF"));
            btnRateBooking.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#E5E7EB")));
        } else if (alreadyRated) {
            btnRateBooking.setEnabled(false);
            btnRateBooking.setText(R.string.rating_done);
            btnRateBooking.setTextColor(Color.parseColor("#1E9E4A"));
            btnRateBooking.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
            btnRateBooking.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
        } else {
            btnRateBooking.setEnabled(true);
            btnRateBooking.setText(R.string.rating_experience);
            btnRateBooking.setTextColor(Color.parseColor("#1E9E4A"));
            btnRateBooking.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
            btnRateBooking.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#1E9E4A")));
        }
    }

    private void bindData() {
        if (record == null) return;

        String status = record.getStatus();
        boolean isCancelled = "CANCELLED".equalsIgnoreCase(status);
        tvStatus.setText(
                isCancelled
                        ? R.string.details_cancelled
                        : R.string.details_confirmed
        );
        tvStatus.setTextColor(isCancelled ? Color.parseColor("#D32F2F") : Color.parseColor("#1E9E4A"));

        tvBookingId.setText(record.getBookingId());
        String startHour = record.getTimeSlot() != null && record.getTimeSlot().contains(" - ")
                ? record.getTimeSlot().split(" - ")[0]
                : "19:00";
        String shortDate = record.getDateLabel() != null
                ? record.getDateLabel().replace(" 2024", "")
                : "Tue, 19 Nov";
        tvDateTime.setText(shortDate + " · " + startHour);
        tvSessionSub.setText(record.getHours() + " hours · " + record.getCourtName());

        tvVenueName.setText(record.getVenueName());
        tvVenueAddress.setText(record.getVenueAddress());
        tvReception.setText(getString(
                R.string.details_reception,
                record.getReceptionPhone()
        ));

        tvBookedBy.setText(getString(
                R.string.details_booked_by,
                record.getContactName()
        ));
        String dueFormatted = CourtBookingStore.formatVnd(record.getTotalAmountVnd());
        tvDueAtCourt.setText(getString(
                R.string.details_due,
                dueFormatted
        ));
        tvNote.setText("Show booking ID " + record.getBookingId()
                + " at reception. Pay " + dueFormatted
                + " directly to the venue. Session: " + record.getTimeSlot() + ".");

        if (isCancelled) {
            btnCancelBooking.setEnabled(false);
            btnCancelBooking.setText(R.string.details_cancelled);
        } else {
            btnCancelBooking.setEnabled(true);
            btnCancelBooking.setText(R.string.details_cancel);
        }

        updateRateButtonState();
    }
}