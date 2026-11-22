package com.example.courtmate.ui.booking;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.example.courtmate.R;
import com.example.courtmate.model.BookingRecord;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.google.android.material.button.MaterialButton;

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

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pay_at_court);

        ImageButton btnBack = findViewById(R.id.btnBackPay);
        btnBack.setOnClickListener(v -> finish());

        Intent src = getIntent();
        String venueName = src.getStringExtra(EXTRA_VENUE_NAME);
        String venueAddress = src.getStringExtra(EXTRA_VENUE_ADDRESS);
        String dateLabel = src.getStringExtra(EXTRA_DATE_LABEL);
        String timeSlot = src.getStringExtra(EXTRA_TIME_SLOT);
        String courtName = src.getStringExtra(EXTRA_COURT_NAME);
        int hours = src.getIntExtra(EXTRA_HOURS, 2);
        int unitPrice = src.getIntExtra(EXTRA_UNIT_PRICE, 120000);
        int totalAmount = src.getIntExtra(EXTRA_TOTAL_AMOUNT, 240000);
        String contactName = src.getStringExtra(EXTRA_CONTACT_NAME);
        String contactPhone = src.getStringExtra(EXTRA_CONTACT_PHONE);
        double lat = src.getDoubleExtra(EXTRA_LAT, 10.8006);
        double lon = src.getDoubleExtra(EXTRA_LON, 106.6526);

        String safeVenue = venueName != null ? venueName : "Sân cầu lông Tân Bình";
        String safeAddress = venueAddress != null ? venueAddress : "123 Hoàng Hoa Thám, Tân Bình, TP.HCM";
        String safeDate = dateLabel != null ? dateLabel : "Tue, 19 Nov 2024";
        String safeTime = timeSlot != null ? timeSlot : "19:00 - 21:00";
        String safeCourt = courtName != null ? courtName : "Court 2 - Indoor";
        String safeName = contactName != null ? contactName : "Khoa";
        String safePhone = contactPhone != null ? contactPhone : "+84 90 123 4567";

        TextView tvVenue = findViewById(R.id.tvPayVenue);
        TextView tvRental = findViewById(R.id.tvPayCourtRental);
        TextView tvDue = findViewById(R.id.tvPayDueAtCourt);

        tvVenue.setText("Venue: " + safeVenue);
        tvRental.setText("Court rental (" + hours + " hours): " + CourtBookingStore.formatVnd(totalAmount));
        tvDue.setText("Due at court: " + CourtBookingStore.formatVnd(totalAmount));

        MaterialButton btnConfirm = findViewById(R.id.btnConfirmPayAtCourt);
        btnConfirm.setOnClickListener(v -> {
            BookingRecord created = CourtBookingStore.createAndSave(
                    safeVenue,
                    safeAddress,
                    "028 3810 2024",
                    safeDate,
                    safeTime,
                    safeCourt,
                    hours,
                    unitPrice,
                    totalAmount,
                    safeName,
                    safePhone,
                    lat,
                    lon
            );

            Intent intent = new Intent(this, BookingConfirmedActivity.class);
            intent.putExtra(BookingConfirmedActivity.EXTRA_BOOKING_ID, created.getBookingId());
            startActivity(intent);
            finish();
        });
    }
}