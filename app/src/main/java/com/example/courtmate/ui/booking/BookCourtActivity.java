package com.example.courtmate.ui.booking;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.example.courtmate.R;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.example.courtmate.utils.MatchReminderScheduler;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BookCourtActivity extends BaseActivity {

    public static final String EXTRA_VENUE_NAME = "extra_venue_name";
    public static final String EXTRA_VENUE_ADDRESS = "extra_venue_address";
    public static final String EXTRA_LAT = "extra_lat";
    public static final String EXTRA_LON = "extra_lon";

    private static final String[] COURT_STATES = {
            "FULL", "SELECTED", "AVAILABLE"
    };

    private static final String[] SLOTS = {
            "18:00 - 19:00",
            "19:00 - 20:00",
            "20:00 - 21:00",
            "21:00 - 22:00"
    };

    private static final int SLOT_PRICE = 120000;

    private String venueName;
    private String venueAddress = "123 Hoàng Hoa Thám, Tân Bình, TP.HCM";

    private double venueLat = 10.8006;
    private double venueLon = 106.6526;

    private int selectedDayIndex = 0;
    private int selectedCourtIndex = 1;

    private final List<Integer> selectedSlotIndices = new ArrayList<>();

    private LinearLayout layoutDaysRow;
    private LinearLayout layoutCourtsList;
    private LinearLayout layoutSlotsList;

    private TextView tvSummarySession;
    private TextView tvSummaryTotal;
    private TextView tvMonthTitle;

    private Calendar selectedDate;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_court);

        venueName = getString(R.string.booking_default_venue);

        // Nhận thông tin sân
        String passedName = getIntent().getStringExtra(EXTRA_VENUE_NAME);
        String passedAddress = getIntent().getStringExtra(EXTRA_VENUE_ADDRESS);

        if (passedName != null && !passedName.trim().isEmpty()) {
            venueName = passedName.trim();
        }

        if (passedAddress != null && !passedAddress.trim().isEmpty()) {
            venueAddress = passedAddress.trim();
        }

        venueLat = getIntent().getDoubleExtra(EXTRA_LAT, 10.8006);
        venueLon = getIntent().getDoubleExtra(EXTRA_LON, 106.6526);

        // Khung giờ mặc định
        selectedSlotIndices.add(1);
        selectedSlotIndices.add(2);

        // Nút quay lại
        ImageButton btnBack = findViewById(R.id.btnBackBookCourt);
        btnBack.setOnClickListener(v -> finish());

        // Tên sân
        TextView tvVenue = findViewById(R.id.tvBookVenueName);
        tvVenue.setText(venueName);

        // Ngày mặc định: hôm nay
        selectedDate = Calendar.getInstance();

        // Tiêu đề tháng
        tvMonthTitle = findViewById(R.id.tvMonthTitle);

        // Nút Change month
        TextView tvChangeMonth = findViewById(R.id.tvChangeMonth);

        updateMonthTitle();

        tvChangeMonth.setOnClickListener(v -> showMonthPicker());

        // Các danh sách hiển thị
        layoutDaysRow = findViewById(R.id.layoutDaysRow);
        layoutCourtsList = findViewById(R.id.layoutCourtsList);
        layoutSlotsList = findViewById(R.id.layoutSlotsList);

        // Thông tin tổng kết
        tvSummarySession = findViewById(R.id.tvSummarySession);
        tvSummaryTotal = findViewById(R.id.tvSummaryTotal);

        // Nút tiếp tục
        MaterialButton btnContinue = findViewById(R.id.btnContinueToReview);
        btnContinue.setOnClickListener(v -> openReviewScreen());

        // Hiển thị dữ liệu
        renderDays();
        renderCourts();
        renderSlots();
        updateSummary();
    }

    // Hiển thị hộp thoại chọn ngày, tháng, năm
    private void showMonthPicker() {

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {

                    selectedDate.set(
                            year,
                            month,
                            dayOfMonth
                    );

                    selectedDayIndex = 0;

                    updateMonthTitle();
                    renderDays();
                    updateSummary();
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
        );

        dialog.show();
    }

    // Cập nhật tiêu đề tháng
    private void updateMonthTitle() {

        SimpleDateFormat format =
                new SimpleDateFormat("MMMM yyyy", Locale.getDefault());

        tvMonthTitle.setText(format.format(selectedDate.getTime()));
    }

    // Lấy ngày được chọn
    private String getSelectedDateLabel() {

        Calendar date = (Calendar) selectedDate.clone();

        date.add(
                Calendar.DAY_OF_MONTH,
                selectedDayIndex
        );

        SimpleDateFormat format =
                new SimpleDateFormat(
                        "EEE, dd MMM yyyy",
                        Locale.getDefault()
                );

        return format.format(date.getTime());
    }

    // Tính thời điểm bắt đầu trận (milliseconds) từ ngày và khung giờ đầu tiên được chọn
    private long computeStartMillis() {
        Calendar cal = (Calendar) selectedDate.clone();
        cal.add(Calendar.DAY_OF_MONTH, selectedDayIndex);

        int minIdx = Integer.MAX_VALUE;
        for (int idx : selectedSlotIndices) {
            if (idx >= 0 && idx < SLOTS.length && idx < minIdx) {
                minIdx = idx;
            }
        }

        String startSlot = (minIdx != Integer.MAX_VALUE)
                ? SLOTS[minIdx].split(" - ")[0]
                : "19:00";

        String[] parts = startSlot.split(":");
        int hour = 19;
        int minute = 0;
        try {
            hour = Integer.parseInt(parts[0].trim());
            if (parts.length > 1) {
                minute = Integer.parseInt(parts[1].trim());
            }
        } catch (NumberFormatException ignored) {
        }

        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    // Hiển thị 5 ngày liên tiếp
    private void renderDays() {

        layoutDaysRow.removeAllViews();

        int pad = (int) (8 * getResources()
                .getDisplayMetrics().density);

        int margin = (int) (4 * getResources()
                .getDisplayMetrics().density);

        for (int i = 0; i < 5; i++) {

            final int idx = i;

            Calendar date = (Calendar) selectedDate.clone();

            date.add(
                    Calendar.DAY_OF_MONTH,
                    i
            );

            boolean active = idx == selectedDayIndex;

            LinearLayout item = new LinearLayout(this);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                    );

            if (i > 0) {
                params.setMarginStart(margin);
            }

            item.setLayoutParams(params);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(pad, pad, pad, pad);

            item.setBackgroundColor(
                    active
                            ? Color.parseColor("#E6F4EA")
                            : Color.parseColor("#F9FAFB")
            );

            // Thứ trong tuần
            TextView tvW = new TextView(this);

            tvW.setText(
                    new SimpleDateFormat(
                            "EEE",
                            Locale.getDefault()
                    ).format(date.getTime())
            );

            tvW.setTextSize(11f);

            tvW.setTextColor(
                    active
                            ? Color.parseColor("#1E9E4A")
                            : Color.parseColor("#6B7280")
            );

            // Ngày trong tháng
            TextView tvD = new TextView(this);

            tvD.setText(
                    String.valueOf(
                            date.get(Calendar.DAY_OF_MONTH)
                    )
            );

            tvD.setTextSize(14f);

            tvD.setTextColor(
                    active
                            ? Color.parseColor("#1E9E4A")
                            : Color.parseColor("#111827")
            );

            item.addView(tvW);
            item.addView(tvD);

            // Chọn ngày
            item.setOnClickListener(v -> {

                selectedDayIndex = idx;

                renderDays();
                updateSummary();
            });

            layoutDaysRow.addView(item);
        }
    }

    private String[] getCourtNames() {
        return new String[]{
                getString(R.string.booking_court_1),
                getString(R.string.booking_court_2),
                getString(R.string.booking_court_3)
        };
    }

    // Hiển thị danh sách sân
    private void renderCourts() {

        layoutCourtsList.removeAllViews();

        int padV = (int) (10 * getResources()
                .getDisplayMetrics().density);

        int padH = (int) (10 * getResources()
                .getDisplayMetrics().density);

        String[] courtNames = getCourtNames();

        for (int i = 0; i < courtNames.length; i++) {

            final int idx = i;

            String state = COURT_STATES[i];

            boolean isFull = "FULL".equals(state);
            boolean isSelected = idx == selectedCourtIndex;

            LinearLayout row = new LinearLayout(this);

            row.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    )
            );

            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(padH, padV, padH, padV);

            row.setBackgroundColor(
                    isSelected
                            ? Color.parseColor("#F0FDF4")
                            : Color.TRANSPARENT
            );

            TextView tvName = new TextView(this);

            LinearLayout.LayoutParams nameParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                    );

            tvName.setLayoutParams(nameParams);
            tvName.setText(courtNames[i]);
            tvName.setTextSize(13f);

            tvName.setTextColor(
                    isFull
                            ? Color.parseColor("#9CA3AF")
                            : Color.parseColor("#111827")
            );

            TextView tvState = new TextView(this);

            tvState.setTextSize(12f);

            if (isFull) {
                tvState.setText(R.string.booking_full);
                tvState.setTextColor(Color.parseColor("#9CA3AF"));
            } else if (isSelected) {
                tvState.setText(R.string.booking_selected);
                tvState.setTextColor(Color.parseColor("#1E9E4A"));
            } else {
                tvState.setText(R.string.booking_available);
                tvState.setTextColor(Color.parseColor("#1E9E4A"));
            }

            row.addView(tvName);
            row.addView(tvState);

            if (!isFull) {

                row.setOnClickListener(v -> {

                    selectedCourtIndex = idx;

                    renderCourts();
                    updateSummary();
                });
            }

            layoutCourtsList.addView(row);
        }
    }

    // Hiển thị danh sách khung giờ
    private void renderSlots() {

        layoutSlotsList.removeAllViews();

        int padV = (int) (10 * getResources()
                .getDisplayMetrics().density);

        int padH = (int) (10 * getResources()
                .getDisplayMetrics().density);

        for (int i = 0; i < SLOTS.length; i++) {

            final int idx = i;

            boolean active = selectedSlotIndices.contains(idx);

            LinearLayout row = new LinearLayout(this);

            row.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    )
            );

            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(padH, padV, padH, padV);

            row.setBackgroundColor(
                    active
                            ? Color.parseColor("#E6F4EA")
                            : Color.TRANSPARENT
            );

            TextView tvTime = new TextView(this);

            LinearLayout.LayoutParams tParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                    );

            tvTime.setLayoutParams(tParams);
            tvTime.setText(SLOTS[i]);
            tvTime.setTextSize(13f);
            tvTime.setTextColor(Color.parseColor("#111827"));

            TextView tvRight = new TextView(this);

            tvRight.setTextSize(12f);

            if (active) {
                tvRight.setText(R.string.booking_selected);
                tvRight.setTextColor(Color.parseColor("#1E9E4A"));
            } else {
                tvRight.setText("120k");
                tvRight.setTextColor(Color.parseColor("#111827"));
            }

            row.addView(tvTime);
            row.addView(tvRight);

            row.setOnClickListener(v -> {

                if (selectedSlotIndices.contains(idx)) {

                    if (selectedSlotIndices.size() > 1) {

                        selectedSlotIndices.remove(
                                Integer.valueOf(idx)
                        );

                    } else {

                        Toast.makeText(
                                this,
                                R.string.booking_select_slot_error,
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                } else {

                    selectedSlotIndices.add(idx);
                }

                renderSlots();
                updateSummary();
            });

            layoutSlotsList.addView(row);
        }
    }

    // Ghép các khung giờ đã chọn
    private String buildCombinedTimeSlot() {

        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;

        for (int idx : selectedSlotIndices) {

            if (idx < min) min = idx;
            if (idx > max) max = idx;
        }

        if (min == Integer.MAX_VALUE) {
            return "19:00 - 21:00";
        }

        String start = SLOTS[min].split(" - ")[0];
        String end = SLOTS[max].split(" - ")[1];

        return start + " - " + end;
    }

    // Cập nhật thông tin tổng kết
    private void updateSummary() {

        int hours = Math.max(1, selectedSlotIndices.size());

        int total = hours * SLOT_PRICE;

        String courtShort = getCourtNames()[selectedCourtIndex].split(" · ")[0];
        String hourLabel = getString(hours > 1
                ? R.string.booking_hour_plural
                : R.string.booking_hour_singular);

        tvSummarySession.setText(getString(
                R.string.booking_summary_session, hours, hourLabel, courtShort));

        tvSummaryTotal.setText(
                CourtBookingStore.formatVnd(total)
        );
    }

    // Chuyển sang màn hình xác nhận đặt sân
    private void openReviewScreen() {

        int hours = Math.max(1, selectedSlotIndices.size());

        int total = hours * SLOT_PRICE;

        String courtFull =
                getCourtNames()[selectedCourtIndex].replace(" · ", " - ");

        Intent intent = new Intent(
                this,
                ReviewBookingActivity.class
        );

        intent.putExtra(
                ReviewBookingActivity.EXTRA_VENUE_NAME,
                venueName
        );

        intent.putExtra(
                ReviewBookingActivity.EXTRA_VENUE_ADDRESS,
                venueAddress
        );

        intent.putExtra(
                ReviewBookingActivity.EXTRA_DATE_LABEL,
                getSelectedDateLabel()
        );

        intent.putExtra(
                ReviewBookingActivity.EXTRA_TIME_SLOT,
                buildCombinedTimeSlot()
        );

        intent.putExtra(
                ReviewBookingActivity.EXTRA_COURT_NAME,
                courtFull
        );

        intent.putExtra(
                ReviewBookingActivity.EXTRA_HOURS,
                hours
        );

        intent.putExtra(
                ReviewBookingActivity.EXTRA_UNIT_PRICE,
                SLOT_PRICE
        );

        intent.putExtra(
                ReviewBookingActivity.EXTRA_TOTAL_AMOUNT,
                total
        );

        intent.putExtra(
                ReviewBookingActivity.EXTRA_LAT,
                venueLat
        );

        intent.putExtra(
                ReviewBookingActivity.EXTRA_LON,
                venueLon
        );

        intent.putExtra(
                MatchReminderScheduler.EXTRA_START_MILLIS,
                computeStartMillis()
        );

        startActivity(intent);
    }
}