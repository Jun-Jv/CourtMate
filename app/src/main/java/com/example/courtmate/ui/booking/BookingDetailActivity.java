package com.example.courtmate.ui.booking;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.example.courtmate.R;
import com.example.courtmate.model.BookingRecord;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.ui.main.MainActivity;
import com.example.courtmate.ui.pathfinding.PathfindingActivity;
import com.example.courtmate.utils.CourtBookingStore;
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
    private MaterialButton btnCancelBooking;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_detail);

        ImageButton btnBack = findViewById(R.id.btnBackBookingDetail);
        btnBack.setOnClickListener(v -> finish());

        bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);
        record = CourtBookingStore.findById(bookingId);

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
        MaterialButton btnReschedule = findViewById(R.id.btnRescheduleBooking);
        btnCancelBooking = findViewById(R.id.btnOpenCancelBooking);

        // Khai báo nút Về trang chủ
        MaterialButton btnBackToHome = findViewById(R.id.btnBackToHome);

        btnDirections.setOnClickListener(v -> {
            if (record == null) return;
            Intent intent = new Intent(this, PathfindingActivity.class);
            intent.putExtra(PathfindingActivity.EXTRA_DEST_LAT, record.getLatitude());
            intent.putExtra(PathfindingActivity.EXTRA_DEST_LON, record.getLongitude());
            intent.putExtra(PathfindingActivity.EXTRA_DEST_NAME, record.getVenueName());
            startActivity(intent);
        });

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

        // Xử lý sự kiện khi bấm nút Về trang chủ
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
        record = CourtBookingStore.findById(bookingId);
        bindData();
    }

    private void bindData() {
        if (record == null) return;

        String status = record.getStatus();
        boolean isCancelled = "CANCELLED".equalsIgnoreCase(status);
        tvStatus.setText(isCancelled ? "Cancelled" : "Confirmed");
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
        tvReception.setText("Reception: " + record.getReceptionPhone());
        tvBookedBy.setText("Booked by: " + record.getContactName());
        String dueFormatted = CourtBookingStore.formatVnd(record.getTotalAmountVnd());
        tvDueAtCourt.setText("Due at court: " + dueFormatted);
        tvNote.setText("Show booking ID " + record.getBookingId()
                + " at reception. Pay " + dueFormatted
                + " directly to the venue. Session: " + record.getTimeSlot() + ".");

        if (isCancelled) {
            btnCancelBooking.setEnabled(false);
            btnCancelBooking.setText("Booking cancelled");
        } else {
            btnCancelBooking.setEnabled(true);
            btnCancelBooking.setText(R.string.details_cancel);
        }
    }
}