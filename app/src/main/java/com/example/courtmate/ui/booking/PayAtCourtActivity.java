package com.example.courtmate.ui.booking;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.example.courtmate.R;
import com.example.courtmate.repository.BookingRepository;
import com.example.courtmate.repository.UserRepository;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.example.courtmate.utils.MatchReminderScheduler;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PayAtCourtActivity extends BaseActivity {

    public static final String EXTRA_VENUE_NAME = "extra_venue_name";
    public static final String EXTRA_VENUE_ADDRESS = "extra_venue_address";
    public static final String EXTRA_DATE_LABEL = "extra_date_label";
    public static final String EXTRA_TIME_SLOT = "extra_time_slot";
    public static final String EXTRA_COURT_NAME = "extra_court_name";
    public static final String EXTRA_HOURS = "extra_hours";
    public static final String EXTRA_UNIT_PRICE = "extra_unit_price";
    public static final String EXTRA_TOTAL_AMOUNT = "extra_total_amount";
    public static final String EXTRA_CONTACT_NAME = "extra_contact_name";
    public static final String EXTRA_CONTACT_PHONE = "extra_contact_phone";
    public static final String EXTRA_LAT = "extra_lat";
    public static final String EXTRA_LON = "extra_lon";

    private BookingRepository bookingRepository;
    private UserRepository userRepository;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pay_at_court);

        bookingRepository = new BookingRepository(this);
        userRepository = new UserRepository(this);

        ImageButton btnBack = findViewById(R.id.btnBackPay);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        Intent src = getIntent();
        String venueName = src.getStringExtra(EXTRA_VENUE_NAME);
        String venueAddress = src.getStringExtra(EXTRA_VENUE_ADDRESS);
        String dateLabel = src.getStringExtra(EXTRA_DATE_LABEL);
        String timeSlot = src.getStringExtra(EXTRA_TIME_SLOT);
        String courtName = src.getStringExtra(EXTRA_COURT_NAME);
        int hours = src.getIntExtra(EXTRA_HOURS, 2);
        int unitPrice = src.getIntExtra(EXTRA_UNIT_PRICE, 120000);
        int totalAmount = src.getIntExtra(EXTRA_TOTAL_AMOUNT, 0);
        String contactName = src.getStringExtra(EXTRA_CONTACT_NAME);
        String contactPhone = src.getStringExtra(EXTRA_CONTACT_PHONE);
        double lat = src.getDoubleExtra(EXTRA_LAT, 10.8006);
        double lon = src.getDoubleExtra(EXTRA_LON, 106.6526);
        long startMillis = src.getLongExtra(MatchReminderScheduler.EXTRA_START_MILLIS, 0L);

        TextView tvPayVenue = findViewById(R.id.tvPayVenue);
        if (tvPayVenue != null && venueName != null) {
            tvPayVenue.setText(venueName);
        }

        TextView tvPayCourtRental = findViewById(R.id.tvPayCourtRental);
        if (tvPayCourtRental != null) {
            tvPayCourtRental.setText(getString(
                    R.string.review_rental,
                    hours,
                    CourtBookingStore.formatVnd(unitPrice),
                    CourtBookingStore.formatVnd(totalAmount)
            ));
        }

        TextView tvPayDueAtCourt = findViewById(R.id.tvPayDueAtCourt);
        if (tvPayDueAtCourt != null) {
            tvPayDueAtCourt.setText(getString(
                    R.string.details_due,
                    CourtBookingStore.formatVnd(totalAmount)
            ));
        }

        MaterialButton btnConfirm = findViewById(R.id.btnConfirmPayAtCourt);
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                btnConfirm.setEnabled(false);
                userRepository.getOrCreateUserForSession(this, userId -> {
                    if (userId == -1) {
                        btnConfirm.setEnabled(true);
                        Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String safeVenue = (venueName != null && !venueName.trim().isEmpty())
                            ? venueName : "Sân cầu lông Tân Bình";
                    String safeAddress = (venueAddress != null) ? venueAddress : "";
                    String safeDate = (dateLabel != null) ? dateLabel
                            : new SimpleDateFormat("EEE, dd MMM yyyy", Locale.ENGLISH).format(new Date());
                    String safeTime = (timeSlot != null) ? timeSlot : "19:00 - 21:00";
                    String safeCourt = (courtName != null) ? courtName : "Court 2";

                    bookingRepository.createDirectCourtBooking(
                            this,
                            userId,
                            safeVenue,
                            safeAddress,
                            "028 3810 2024",
                            safeDate,
                            safeTime,
                            safeCourt,
                            hours,
                            unitPrice,
                            totalAmount,
                            contactName != null ? contactName : "User",
                            contactPhone != null ? contactPhone : "",
                            lat,
                            lon,
                            new BookingRepository.BookingCallback() {
                                @Override
                                public void onSuccess(int bookingId) {
                                    bookingRepository.getBookingById(bookingId, userId, booking -> {
                                        String legacyId = (booking != null
                                                && booking.legacyBookingId != null
                                                && !booking.legacyBookingId.trim().isEmpty())
                                                ? booking.legacyBookingId
                                                : String.valueOf(bookingId);
                                        String reminderTitle = safeCourt + " (" + safeTime + ")";

                                        MatchReminderScheduler.scheduleReminders(
                                                PayAtCourtActivity.this,
                                                legacyId,
                                                reminderTitle,
                                                safeVenue,
                                                startMillis
                                        );

                                        Intent intent = new Intent(PayAtCourtActivity.this, BookingConfirmedActivity.class);
                                        intent.putExtra(BookingConfirmedActivity.EXTRA_BOOKING_ID, legacyId);
                                        startActivity(intent);
                                        finish();
                                    });
                                }

                                @Override
                                public void onError(String errorMessage) {
                                    btnConfirm.setEnabled(true);
                                    Toast.makeText(
                                            PayAtCourtActivity.this,
                                            getString(R.string.error_occurred, errorMessage),
                                            Toast.LENGTH_SHORT
                                    ).show();
                                }
                            }
                    );
                });
            });
        }
    }
}

