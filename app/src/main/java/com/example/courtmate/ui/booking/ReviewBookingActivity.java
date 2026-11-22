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
        int unitPrice = src.getIntExtra(EXTRA_UNIT_PRICE, 120000);
        int totalAmount = src.getIntExtra(EXTRA_TOTAL_AMOUNT, 240000);
        double lat = src.getDoubleExtra(EXTRA_LAT, 10.8006);
        double lon = src.getDoubleExtra(EXTRA_LON, 106.6526);

        TextView tvVenue = findViewById(R.id.tvReviewVenue);
        TextView tvAddress = findViewById(R.id.tvReviewAddress);
        TextView tvDate = findViewById(R.id.tvReviewDate);
        TextView tvTime = findViewById(R.id.tvReviewTime);
        TextView tvCourt = findViewById(R.id.tvReviewCourt);
        TextView tvRentalLine = findViewById(R.id.tvReviewRentalLine);
        TextView tvDueAtCourt = findViewById(R.id.tvReviewDueAtCourt);

        tvContactName = findViewById(R.id.tvReviewContactName);
        tvContactPhone = findViewById(R.id.tvReviewContactPhone);
        updateContactTexts();

        View contactParent = (View) tvContactName.getParent();
        if (contactParent != null) {
            contactParent.setOnClickListener(v -> showEditContactDialog());
        }

        tvVenue.setText(venueName != null ? venueName : "Sân cầu lông Tân Bình");
        tvAddress.setText(venueAddress != null ? venueAddress : "123 Hoàng Hoa Thám, Tân Bình, TP.HCM");
        tvDate.setText("Date: " + (dateLabel != null ? dateLabel : "Tue, 19 Nov 2024"));
        tvTime.setText("Time: " + (timeSlot != null ? timeSlot : "19:00 - 21:00"));
        tvCourt.setText("Court: " + (courtName != null ? courtName : "Court 2 - Indoor"));
        tvRentalLine.setText("Court rental (" + hours + "h x " + CourtBookingStore.formatVnd(unitPrice) + "): " + CourtBookingStore.formatVnd(totalAmount));
        tvDueAtCourt.setText("Due at court: " + CourtBookingStore.formatVnd(totalAmount));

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
            startActivity(next);
        });
    }

    private void showEditContactDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        final EditText edtName = new EditText(this);
        edtName.setHint("Name");
        edtName.setText(contactName);

        final EditText edtPhone = new EditText(this);
        edtPhone.setHint("Phone");
        edtPhone.setText(contactPhone);

        container.addView(edtName);
        container.addView(edtPhone);

        new AlertDialog.Builder(this)
                .setTitle("Booking contact")
                .setView(container)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = edtName.getText().toString().trim();
                    String newPhone = edtPhone.getText().toString().trim();
                    if (!newName.isEmpty()) contactName = newName;
                    contactPhone = newPhone;
                    SessionContactHelper.saveCurrentUserContact(this, contactName, contactPhone);
                    updateContactTexts();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateContactTexts() {
        if (tvContactName != null) {
            tvContactName.setText("Name: " + contactName);
        }
        if (tvContactPhone != null) {
            String displayPhone = (contactPhone != null && !contactPhone.isEmpty())
                    ? contactPhone
                    : "Not set (tap to add)";
            tvContactPhone.setText("Phone: " + displayPhone);
        }
    }
}