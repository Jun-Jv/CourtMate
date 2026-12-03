package com.example.courtmate.ui.booking;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.example.courtmate.R;
import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.repository.BookingRepository;
import com.example.courtmate.repository.UserRepository;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.example.courtmate.utils.MatchReminderScheduler;
import com.example.courtmate.utils.NotificationStore;
import com.google.android.material.button.MaterialButton;

public class CancelBookingActivity extends BaseActivity {

    public static final String EXTRA_BOOKING_ID = "extra_booking_id";

    private static final int[] REASON_RESOURCES = {
            R.string.cancel_reason_1,
            R.string.cancel_reason_2,
            R.string.cancel_reason_3,
            R.string.cancel_reason_4
    };

    private int selectedReasonIndex = 0;
    private LinearLayout layoutReasonsList;
    private BookingRepository bookingRepository;
    private UserRepository userRepository;
    private AppDatabase.Booking bookingEntity;
    private int currentUserId = -1;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cancel_booking);

        bookingRepository = new BookingRepository(this);
        userRepository = new UserRepository(this);

        ImageButton btnBack = findViewById(R.id.btnBackCancelBooking);
        btnBack.setOnClickListener(v -> finish());

        String bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);

        TextView tvSubtitle = findViewById(R.id.tvCancelSubtitle);
        TextView tvTotal = findViewById(R.id.tvCancelTotal);
        TextView tvPaid = findViewById(R.id.tvCancelPaid);
        tvPaid.setText(getString(
                R.string.cancel_paid,
                CourtBookingStore.formatVnd(0L)
        ));

        userRepository.getOrCreateUserForSession(this, userId -> {
            currentUserId = userId;
            if (userId == -1 || bookingId == null) return;
            bookingRepository.getBookingByAnyId(bookingId, userId, booking -> {
                bookingEntity = booking;
                if (booking != null) {
                    String startHour = (booking.startTime != null) ? booking.startTime : "19:00";
                    String shortDate = (booking.bookingDate != null) ? booking.bookingDate.replace(" 2024", "") : "";
                    String venue = (booking.venueName != null) ? booking.venueName : "Sân cầu lông Tân Bình";

                    tvSubtitle.setText(venue + " · " + shortDate + ", " + startHour);
                    tvTotal.setText(getString(R.string.cancel_total, CourtBookingStore.formatVnd(booking.totalPrice)));
                } else {
                    tvSubtitle.setText(getString(R.string.cancel_default_subtitle));
                    tvTotal.setText(getString(R.string.cancel_total, CourtBookingStore.formatVnd(240000)));
                }
            });
        });

        layoutReasonsList = findViewById(R.id.layoutReasonsList);
        renderReasons();

        MaterialButton btnKeep = findViewById(R.id.btnKeepMyBooking);
        btnKeep.setOnClickListener(v -> finish());

        MaterialButton btnCancel = findViewById(R.id.btnConfirmCancelBooking);
        btnCancel.setOnClickListener(v -> {
            if (bookingEntity != null && currentUserId != -1) {
                btnCancel.setEnabled(false);
                bookingRepository.cancelBooking(bookingEntity.bookingId, currentUserId, success -> {
                    if (Boolean.TRUE.equals(success)) {
                        String displayId = (bookingEntity.legacyBookingId != null && !bookingEntity.legacyBookingId.isEmpty())
                                ? bookingEntity.legacyBookingId
                                : String.valueOf(bookingEntity.bookingId);
                        String venue = (bookingEntity.venueName != null) ? bookingEntity.venueName : "Sân cầu lông Tân Bình";

                        MatchReminderScheduler.cancelReminders(CancelBookingActivity.this, displayId);
                        MatchReminderScheduler.cancelReminders(CancelBookingActivity.this, String.valueOf(bookingEntity.bookingId));

                        NotificationStore.addAndNotify(
                                CancelBookingActivity.this,
                                "Booking " + displayId + " at " + venue + " has been cancelled",
                                AppNotification.CATEGORY_MATCHES,
                                AppNotification.TYPE_CANCELLED
                        );

                        Toast.makeText(
                                CancelBookingActivity.this,
                                getString(R.string.cancel_success),
                                Toast.LENGTH_SHORT
                        ).show();
                        finish();
                    } else {
                        btnCancel.setEnabled(true);
                        Toast.makeText(
                                CancelBookingActivity.this,
                                getString(R.string.error_generic),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
            } else {
                finish();
            }
        });
    }

    private void renderReasons() {
        layoutReasonsList.removeAllViews();

        int padV = (int) (10 * getResources().getDisplayMetrics().density);
        int padH = (int) (10 * getResources().getDisplayMetrics().density);

        for (int i = 0; i < REASON_RESOURCES.length; i++) {
            final int idx = i;
            boolean active = idx == selectedReasonIndex;

            LinearLayout row = new LinearLayout(this);

            row.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));

            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(padH, padV, padH, padV);

            row.setBackgroundColor(
                    active
                            ? Color.parseColor("#E6F4EA")
                            : Color.TRANSPARENT
            );

            TextView tvReason = new TextView(this);

            LinearLayout.LayoutParams rParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                    );

            tvReason.setLayoutParams(rParams);
            tvReason.setText(getString(REASON_RESOURCES[i]));
            tvReason.setTextSize(13f);
            tvReason.setTextColor(Color.parseColor("#111827"));

            row.addView(tvReason);

            if (active) {
                TextView tvSelected = new TextView(this);

                tvSelected.setText(getString(R.string.cancel_reason_selected));
                tvSelected.setTextSize(12f);
                tvSelected.setTextColor(Color.parseColor("#1E9E4A"));

                row.addView(tvSelected);
            }

            row.setOnClickListener(v -> {
                selectedReasonIndex = idx;
                renderReasons();
            });

            layoutReasonsList.addView(row);
        }
    }
}