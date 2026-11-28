package com.example.courtmate.ui.booking;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.example.courtmate.R;
import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.repository.BookingRepository;
import com.example.courtmate.repository.UserRepository;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.ui.main.MainActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.example.courtmate.utils.RatingStore;
import com.example.courtmate.utils.ShareHelper;
import com.google.android.material.button.MaterialButton;

public class BookingDetailActivity extends BaseActivity {

    public static final String EXTRA_BOOKING_ID = "extra_booking_id";

    private static final double START_LAT = 10.870157;
    private static final double START_LON = 106.788644;

    private String bookingId;
    private AppDatabase.Booking bookingEntity;
    private BookingRepository bookingRepository;
    private UserRepository userRepository;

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

        bookingRepository = new BookingRepository(this);
        userRepository = new UserRepository(this);

        ImageButton btnBack = findViewById(R.id.btnBackBookingDetail);
        btnBack.setOnClickListener(v -> finish());

        View btnShare = findViewById(R.id.btnShareBooking);

        bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);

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

        if (btnShare != null) {
            btnShare.setOnClickListener(v -> shareCurrentBooking());
        }

        btnDirections.setOnClickListener(v -> {
            if (bookingEntity == null) return;
            double lat = bookingEntity.latitude != null ? bookingEntity.latitude : 10.8006;
            double lon = bookingEntity.longitude != null ? bookingEntity.longitude : 106.6526;
            openMap(lat, lon);
        });

        btnRateBooking.setOnClickListener(v -> showRateDialog());

        btnReschedule.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookCourtActivity.class);
            if (bookingEntity != null) {
                intent.putExtra(BookCourtActivity.EXTRA_VENUE_NAME, bookingEntity.venueName);
                intent.putExtra(BookCourtActivity.EXTRA_VENUE_ADDRESS, bookingEntity.venueAddress);
                intent.putExtra(BookCourtActivity.EXTRA_LAT, bookingEntity.latitude != null ? bookingEntity.latitude : 10.8006);
                intent.putExtra(BookCourtActivity.EXTRA_LON, bookingEntity.longitude != null ? bookingEntity.longitude : 106.6526);
            }
            startActivity(intent);
        });

        btnCancelBooking.setOnClickListener(v -> {
            if (bookingEntity == null) return;
            String passId = (bookingEntity.legacyBookingId != null && !bookingEntity.legacyBookingId.isEmpty())
                    ? bookingEntity.legacyBookingId
                    : String.valueOf(bookingEntity.bookingId);
            Intent intent = new Intent(this, CancelBookingActivity.class);
            intent.putExtra(CancelBookingActivity.EXTRA_BOOKING_ID, passId);
            startActivity(intent);
        });

        btnBackToHome.setOnClickListener(v -> {
            Intent intent = new Intent(BookingDetailActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        loadData();
    }

    private void shareCurrentBooking() {
        if (bookingEntity == null) {
            Toast.makeText(this, R.string.error_occurred, Toast.LENGTH_SHORT).show();
            return;
        }

        String venueName = bookingEntity.venueName != null ? bookingEntity.venueName : "Sân cầu lông Tân Bình";
        String dateStr = bookingEntity.bookingDate != null ? bookingEntity.bookingDate : "";
        String slotStr = (bookingEntity.startTime != null && bookingEntity.endTime != null)
                ? bookingEntity.startTime + " - " + bookingEntity.endTime
                : (bookingEntity.startTime != null ? bookingEntity.startTime : "");
        if (bookingEntity.courtName != null && !bookingEntity.courtName.isEmpty()) {
            slotStr = slotStr.isEmpty() ? bookingEntity.courtName : (slotStr + " · " + bookingEntity.courtName);
        }

        double lat = bookingEntity.latitude != null ? bookingEntity.latitude : 0.0;
        double lon = bookingEntity.longitude != null ? bookingEntity.longitude : 0.0;

        ShareHelper.shareBooking(this, venueName, dateStr, slotStr, lat, lon);
    }

    private void openMap(double endLat, double endLon) {
        String mapUrl = "https://www.google.com/maps/dir/?api=1"
                + "&origin=" + START_LAT + "," + START_LON
                + "&destination=" + endLat + "," + endLon
                + "&travelmode=driving";

        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(mapUrl)
        );

        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    R.string.pathfinding_map_error,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        if (bookingId == null) return;
        userRepository.getOrCreateUserForSession(this, userId -> {
            if (userId == -1) return;
            bookingRepository.getBookingByAnyId(this, bookingId, userId, booking -> {
                bookingEntity = booking;
                bindData();
            });
        });
    }

    private void showRateDialog() {
        if (bookingEntity == null) return;

        String targetId = (bookingEntity.legacyBookingId != null && !bookingEntity.legacyBookingId.isEmpty())
                ? bookingEntity.legacyBookingId
                : String.valueOf(bookingEntity.bookingId);

        if (RatingStore.isTargetRated(this, targetId)) {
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

        String venueTitle = bookingEntity.venueName != null ? bookingEntity.venueName : "Venue";

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.rating_title, venueTitle))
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
                            targetId,
                            venueTitle,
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
        if (bookingEntity == null || btnRateBooking == null) return;
        boolean isCancelled = "CANCELLED".equalsIgnoreCase(bookingEntity.status);
        String targetId = (bookingEntity.legacyBookingId != null && !bookingEntity.legacyBookingId.isEmpty())
                ? bookingEntity.legacyBookingId
                : String.valueOf(bookingEntity.bookingId);
        boolean alreadyRated = RatingStore.isTargetRated(this, targetId);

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
        if (bookingEntity == null) return;

        String status = bookingEntity.status;
        boolean isCancelled = "CANCELLED".equalsIgnoreCase(status);
        tvStatus.setText(
                isCancelled
                        ? R.string.details_cancelled
                        : R.string.details_confirmed
        );
        tvStatus.setTextColor(isCancelled ? Color.parseColor("#D32F2F") : Color.parseColor("#1E9E4A"));

        String displayId = (bookingEntity.legacyBookingId != null && !bookingEntity.legacyBookingId.isEmpty())
                ? bookingEntity.legacyBookingId
                : String.valueOf(bookingEntity.bookingId);
        tvBookingId.setText(displayId);

        String startHour = (bookingEntity.startTime != null) ? bookingEntity.startTime : "19:00";
        String shortDate = (bookingEntity.bookingDate != null)
                ? bookingEntity.bookingDate.replace(" 2024", "")
                : "Tue, 19 Nov";
        tvDateTime.setText(shortDate + " · " + startHour);

        String courtStr = bookingEntity.courtName != null ? bookingEntity.courtName : "Court 2";
        tvSessionSub.setText(bookingEntity.hours + " hours · " + courtStr);

        tvVenueName.setText(bookingEntity.venueName != null ? bookingEntity.venueName : "Sân cầu lông Tân Bình");
        tvVenueAddress.setText(bookingEntity.venueAddress != null ? bookingEntity.venueAddress : "123 Hoàng Hoa Thám, Tân Bình, TP.HCM");
        tvReception.setText(getString(
                R.string.details_reception,
                bookingEntity.receptionPhone != null ? bookingEntity.receptionPhone : "028 3810 2024"
        ));

        tvBookedBy.setText(getString(
                R.string.details_booked_by,
                bookingEntity.contactName != null ? bookingEntity.contactName : "User"
        ));
        String dueFormatted = CourtBookingStore.formatVnd((int) bookingEntity.totalPrice);
        tvDueAtCourt.setText(getString(
                R.string.details_due,
                dueFormatted
        ));
        String sessionTimeStr = (bookingEntity.startTime != null && bookingEntity.endTime != null)
                ? bookingEntity.startTime + " - " + bookingEntity.endTime
                : "19:00 - 21:00";
        tvNote.setText("Show booking ID " + displayId
                + " at reception. Pay " + dueFormatted
                + " directly to the venue. Session: " + sessionTimeStr + ".");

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