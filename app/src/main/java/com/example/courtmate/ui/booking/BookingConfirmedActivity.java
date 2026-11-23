package com.example.courtmate.ui.booking;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.example.courtmate.R;
import com.example.courtmate.model.BookingRecord;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.ui.main.MainActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.google.android.material.button.MaterialButton;

public class BookingConfirmedActivity extends BaseActivity {

    public static final String EXTRA_BOOKING_ID = "extra_booking_id";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_confirmed);

        ImageButton btnBack = findViewById(R.id.btnBackConfirmed);
        btnBack.setOnClickListener(v -> finish());

        String bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);
        // Sửa lỗi tại đây: truyền thêm 'this' (Context) vào hàm findById
        BookingRecord record = CourtBookingStore.findById(this, bookingId);

        TextView tvId = findViewById(R.id.tvConfirmedBookingId);
        TextView tvVenue = findViewById(R.id.tvConfirmedVenue);
        TextView tvDate = findViewById(R.id.tvConfirmedDate);
        TextView tvSession = findViewById(R.id.tvConfirmedSession);
        TextView tvDue = findViewById(R.id.tvConfirmedDue);

        if (record != null) {
            tvId.setText("Booking ID: " + record.getBookingId());
            tvVenue.setText(record.getVenueName());
            tvDate.setText("Date: " + record.getDateLabel());
            tvSession.setText("Session: " + record.getTimeSlot() + " · " + record.getCourtName());
            tvDue.setText("Due at court: " + CourtBookingStore.formatVnd(record.getTotalAmountVnd()));
        }

        MaterialButton btnDetails = findViewById(R.id.btnViewBookingDetails);
        btnDetails.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookingDetailActivity.class);
            if (record != null) {
                intent.putExtra(BookingDetailActivity.EXTRA_BOOKING_ID, record.getBookingId());
            }
            startActivity(intent);
        });

        MaterialButton btnHome = findViewById(R.id.btnBackToHomeFromConfirmed);
        btnHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }
}