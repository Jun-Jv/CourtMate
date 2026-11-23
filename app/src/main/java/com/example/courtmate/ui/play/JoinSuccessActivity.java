package com.example.courtmate.ui.play;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.example.courtmate.R;
import com.example.courtmate.model.Match;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.ui.main.MainActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.google.android.material.button.MaterialButton;

public class JoinSuccessActivity extends BaseActivity {

    public static final String EXTRA_MATCH_TITLE = "extra_match_title";
    public static final String EXTRA_MATCH_TIME = "extra_match_time";
    public static final String EXTRA_MATCH_LOCATION = "extra_match_location";

    public static void start(Context context, Match match) {
        Intent intent = new Intent(context, JoinSuccessActivity.class);
        if (match != null) {
            intent.putExtra(EXTRA_MATCH_TITLE, match.getTitle());
            intent.putExtra(EXTRA_MATCH_TIME, match.getTime());
            intent.putExtra(EXTRA_MATCH_LOCATION, match.getLocation());
        }
        context.startActivity(intent);
    }

    public static void start(Context context, String title, String time, String location) {
        Intent intent = new Intent(context, JoinSuccessActivity.class);
        intent.putExtra(EXTRA_MATCH_TITLE, title);
        intent.putExtra(EXTRA_MATCH_TIME, time);
        intent.putExtra(EXTRA_MATCH_LOCATION, location);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_join_success);

        TextView tvMatchTitle = findViewById(R.id.tvMatchTitle);
        TextView tvMatchTime = findViewById(R.id.tvMatchTime);
        TextView tvMatchLocation = findViewById(R.id.tvMatchLocation);
        MaterialButton btnViewBookings = findViewById(R.id.btnViewBookings);
        MaterialButton btnBackHome = findViewById(R.id.btnBackHome);

        String title = getIntent().getStringExtra(EXTRA_MATCH_TITLE);
        String time = getIntent().getStringExtra(EXTRA_MATCH_TIME);
        String location = getIntent().getStringExtra(EXTRA_MATCH_LOCATION);

        String displayTitle = (title != null && !title.trim().isEmpty())
                ? title.trim()
                : getString(R.string.join_success_sample_title);
        String displayTime = (time != null && !time.trim().isEmpty())
                ? time.trim()
                : getString(R.string.join_success_sample_time);
        String displayLocation = (location != null && !location.trim().isEmpty())
                ? location.trim()
                : getString(R.string.join_success_sample_location);

        tvMatchTitle.setText(displayTitle);
        tvMatchTime.setText(displayTime);
        tvMatchLocation.setText(displayLocation);

        // SỬA QUAN TRỌNG: Lưu trận đã tham gia vào CourtBookingStore để đồng bộ vĩnh viễn với My bookings
        CourtBookingStore.addJoinedMatch(this, displayTitle, displayTime, displayLocation);

        btnViewBookings.setOnClickListener(v -> {
            Intent intent = new Intent(this, MyBookingsActivity.class);
            startActivity(intent);
            finish();
        });

        btnBackHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }
}