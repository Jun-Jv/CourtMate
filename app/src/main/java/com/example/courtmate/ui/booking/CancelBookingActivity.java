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
import com.example.courtmate.model.BookingRecord;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.CourtBookingStore;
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

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cancel_booking);

        ImageButton btnBack = findViewById(R.id.btnBackCancelBooking);
        btnBack.setOnClickListener(v -> finish());

        String bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);
        // Sửa 1: Truyền thêm 'this' (Context) vào hàm findById
        BookingRecord record = CourtBookingStore.findById(this, bookingId);

        TextView tvSubtitle = findViewById(R.id.tvCancelSubtitle);
        TextView tvTotal = findViewById(R.id.tvCancelTotal);

        if (record != null) {
            String startHour = record.getTimeSlot() != null
                    && record.getTimeSlot().contains(" - ")
                    ? record.getTimeSlot().split(" - ")[0]
                    : "19:00";

            String shortDate = record.getDateLabel() != null
                    ? record.getDateLabel().replace(" 2024", "")
                    : "";

            tvSubtitle.setText(
                    record.getVenueName() + " · " + shortDate + ", " + startHour
            );

            tvTotal.setText(getString(
                    R.string.cancel_total,
                    CourtBookingStore.formatVnd(record.getTotalAmountVnd())
            ));

        } else {
            tvSubtitle.setText(
                    getString(R.string.cancel_default_subtitle)
            );

            tvTotal.setText(getString(
                    R.string.cancel_total,
                    "240.000đ"
            ));
        }

        layoutReasonsList = findViewById(R.id.layoutReasonsList);
        renderReasons();

        MaterialButton btnKeep = findViewById(R.id.btnKeepMyBooking);
        btnKeep.setOnClickListener(v -> finish());

        MaterialButton btnCancel = findViewById(R.id.btnConfirmCancelBooking);
        btnCancel.setOnClickListener(v -> {
            // Sửa 2: Gọi cancelBooking để cập nhật trạng thái và lưu vĩnh viễn xuống bộ nhớ máy
            if (bookingId != null) {
                CourtBookingStore.cancelBooking(this, bookingId);
            }

            Toast.makeText(
                    this,
                    getString(R.string.cancel_success),
                    Toast.LENGTH_SHORT
            ).show();

            finish();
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