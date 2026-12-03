package com.example.courtmate.ui.booking;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.example.courtmate.R;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.example.courtmate.utils.MatchReminderScheduler;
import com.example.courtmate.utils.SessionContactHelper;
import com.google.android.material.button.MaterialButton;

public class ReviewBookingActivity extends BaseActivity {

    public static final String EXTRA_VENUE_NAME = "extra_venue_name";
    public static final String EXTRA_VENUE_ADDRESS = "extra_venue_address";
    public static final String EXTRA_DATE_LABEL = "extra_date_label";
    public static final String EXTRA_TIME_SLOT = "extra_time_slot";
    public static final String EXTRA_COURT_NAME = "extra_court_name";
    public static final String EXTRA_HOURS = "extra_hours";
    public static final String EXTRA_UNIT_PRICE = "extra_unit_price";
    public static final String EXTRA_TOTAL_AMOUNT = "extra_total_amount";
    public static final String EXTRA_LAT = "extra_lat";
    public static final String EXTRA_LON = "extra_lon";

    private String contactName;
    private String contactPhone;
    private TextView tvContactName;
    private TextView tvContactPhone;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review_booking);

        contactName = SessionContactHelper.getCurrentUserName(this);
        contactPhone = SessionContactHelper.getCurrentUserPhone(this);

        ImageButton btnBack = findViewById(R.id.btnBackReview);
        btnBack.setOnClickListener(v -> finish());

        Intent src = getIntent();
        String venueName = src.getStringExtra(EXTRA_VENUE_NAME);
        String venueAddress = src.getStringExtra(EXTRA_VENUE_ADDRESS);
        String dateLabel = src.getStringExtra(EXTRA_DATE_LABEL);
        String timeSlot = src.getStringExtra(EXTRA_TIME_SLOT);
        String courtName = src.getStringExtra(EXTRA_COURT_NAME);
        int hours = src.getIntExtra(EXTRA_HOURS, 2);
        long unitPrice = src.getLongExtra(EXTRA_UNIT_PRICE, 120_000L);
        long totalAmount = src.getLongExtra(EXTRA_TOTAL_AMOUNT, 240_000L);
        double lat = src.getDoubleExtra(EXTRA_LAT, 10.8006);
        double lon = src.getDoubleExtra(EXTRA_LON, 106.6526);
        long startMillis = src.getLongExtra(MatchReminderScheduler.EXTRA_START_MILLIS, 0L);

        TextView tvVenue = findViewById(R.id.tvReviewVenue);
        TextView tvAddress = findViewById(R.id.tvReviewAddress);
        TextView tvDate = findViewById(R.id.tvReviewDate);
        TextView tvTime = findViewById(R.id.tvReviewTime);
        TextView tvCourt = findViewById(R.id.tvReviewCourt);
        TextView tvRentalLine = findViewById(R.id.tvReviewRentalLine);
        TextView tvOverdueFeeNote = findViewById(R.id.tvOverdueFeeNote);

        tvContactName = findViewById(R.id.tvReviewContactName);
        tvContactPhone = findViewById(R.id.tvReviewContactPhone);
        updateContactTexts();

        View contactParent = (View) tvContactName.getParent();
        if (contactParent != null) {
            contactParent.setOnClickListener(v -> showEditContactDialog());
        }

        tvVenue.setText(venueName != null ? venueName : "Sân cầu lông Tân Bình");
        tvAddress.setText(venueAddress != null ? venueAddress : "123 Hoàng Hoa Thám, Tân Bình, TP.HCM");
        tvDate.setText(getString(
                R.string.review_date,
                dateLabel != null ? dateLabel : "Tue, 19 Nov 2024"
        ));

        tvTime.setText(getString(
                R.string.review_time,
                timeSlot != null ? timeSlot : "19:00 - 21:00"
        ));

        tvCourt.setText(getString(
                R.string.review_court,
                courtName != null ? courtName : "Court 2 - Indoor"
        ));

        tvRentalLine.setText(getString(
                R.string.review_rental,
                hours,
                CourtBookingStore.formatVnd(unitPrice),
                CourtBookingStore.formatVnd(totalAmount)
        ));

        tvOverdueFeeNote.setText(getString(
                R.string.booking_overdue_fee_note,
                CourtBookingStore.formatVnd(10_000L)
        ));

        MaterialButton btnContinue = findViewById(R.id.btnContinueToPayment);
        btnContinue.setOnClickListener(v -> {
            Intent next = new Intent(this, PayAtCourtActivity.class);
            next.putExtra(PayAtCourtActivity.EXTRA_VENUE_NAME, tvVenue.getText().toString());
            next.putExtra(PayAtCourtActivity.EXTRA_VENUE_ADDRESS, tvAddress.getText().toString());
            next.putExtra(PayAtCourtActivity.EXTRA_DATE_LABEL, dateLabel);
            next.putExtra(PayAtCourtActivity.EXTRA_TIME_SLOT, timeSlot);
            next.putExtra(PayAtCourtActivity.EXTRA_COURT_NAME, courtName);
            next.putExtra(PayAtCourtActivity.EXTRA_HOURS, hours);
            next.putExtra(PayAtCourtActivity.EXTRA_UNIT_PRICE, unitPrice);
            next.putExtra(PayAtCourtActivity.EXTRA_TOTAL_AMOUNT, totalAmount);
            next.putExtra(PayAtCourtActivity.EXTRA_CONTACT_NAME, contactName);
            next.putExtra(PayAtCourtActivity.EXTRA_CONTACT_PHONE, contactPhone);
            next.putExtra(PayAtCourtActivity.EXTRA_LAT, lat);
            next.putExtra(PayAtCourtActivity.EXTRA_LON, lon);
            next.putExtra(MatchReminderScheduler.EXTRA_START_MILLIS, startMillis);
            startActivity(next);
        });
    }

    private void showEditContactDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        final EditText edtName = new EditText(this);
        edtName.setHint(R.string.review_name_hint);
        edtName.setText(contactName);

        final EditText edtPhone = new EditText(this);
        edtPhone.setHint(R.string.review_phone_input_hint);
        edtPhone.setText(contactPhone);

        container.addView(edtName);
        container.addView(edtPhone);

        new AlertDialog.Builder(this)
                .setTitle(R.string.review_contact)
                .setView(container)
                .setPositiveButton(R.string.review_save, (dialog, which) -> {
                    String newName = edtName.getText().toString().trim();
                    String newPhone = edtPhone.getText().toString().trim();
                    if (!newName.isEmpty()) contactName = newName;
                    contactPhone = newPhone;
                    SessionContactHelper.saveCurrentUserContact(this, contactName, contactPhone);
                    updateContactTexts();
                })
                .setNegativeButton(R.string.review_cancel, null)
                .show();
    }

    private void updateContactTexts() {
        if (tvContactName != null) {
            tvContactName.setText(getString(
                    R.string.review_name,
                    contactName
            ));
        }
        if (tvContactPhone != null) {
            String displayPhone = (contactPhone != null && !contactPhone.isEmpty())
                    ? contactPhone
                    : "Not set (tap to add)";
            tvContactPhone.setText(getString(
                    R.string.review_phone,
                    displayPhone
            ));
        }
    }
}