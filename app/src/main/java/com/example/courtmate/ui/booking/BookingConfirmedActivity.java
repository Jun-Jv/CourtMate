package com.example.courtmate.ui.booking;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.example.courtmate.R;
import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.repository.BookingRepository;
import com.example.courtmate.repository.UserRepository;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.ui.main.MainActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.google.android.material.button.MaterialButton;

public class BookingConfirmedActivity extends BaseActivity {

    public static final String EXTRA_BOOKING_ID = "extra_booking_id";

    private BookingRepository bookingRepository;
    private UserRepository userRepository;
    private AppDatabase.Booking currentBooking;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_confirmed);

        bookingRepository = new BookingRepository(this);
        userRepository = new UserRepository(this);

        ImageButton btnBack = findViewById(R.id.btnBackConfirmed);
        btnBack.setOnClickListener(v -> finish());

        String bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);

        TextView tvId = findViewById(R.id.tvConfirmedBookingId);
        TextView tvVenue = findViewById(R.id.tvConfirmedVenue);
        TextView tvDate = findViewById(R.id.tvConfirmedDate);
        TextView tvSession = findViewById(R.id.tvConfirmedSession);
        TextView tvDue = findViewById(R.id.tvConfirmedDue);

        userRepository.getOrCreateUserForSession(this, userId -> {
            if (userId == -1 || bookingId == null) return;
            bookingRepository.getBookingByAnyId(this, bookingId, userId, booking -> {
                currentBooking = booking;
                if (booking != null) {
                    String displayId = (booking.legacyBookingId != null && !booking.legacyBookingId.isEmpty())
                            ? booking.legacyBookingId
                            : String.valueOf(booking.bookingId);

                    tvId.setText(getString(R.string.confirmed_booking_id, displayId));
                    tvVenue.setText(booking.venueName != null ? booking.venueName : "Sân cầu lông Tân Bình");
                    tvDate.setText(getString(R.string.confirmed_date, booking.bookingDate != null ? booking.bookingDate : "Tue, 19 Nov 2024"));

                    String timeStr = (booking.startTime != null && booking.endTime != null)
                            ? booking.startTime + " - " + booking.endTime
                            : "19:00 - 21:00";
                    String courtStr = booking.courtName != null ? booking.courtName : "Court 2";
                    tvSession.setText(getString(R.string.confirmed_session, timeStr, courtStr));

                    tvDue.setText(getString(R.string.confirmed_due, CourtBookingStore.formatVnd((int) booking.totalPrice)));
                }
            });
        });

        MaterialButton btnDetails = findViewById(R.id.btnViewBookingDetails);
        btnDetails.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookingDetailActivity.class);
            if (currentBooking != null) {
                String passId = (currentBooking.legacyBookingId != null && !currentBooking.legacyBookingId.isEmpty())
                        ? currentBooking.legacyBookingId
                        : String.valueOf(currentBooking.bookingId);
                intent.putExtra(BookingDetailActivity.EXTRA_BOOKING_ID, passId);
            } else if (bookingId != null) {
                intent.putExtra(BookingDetailActivity.EXTRA_BOOKING_ID, bookingId);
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
