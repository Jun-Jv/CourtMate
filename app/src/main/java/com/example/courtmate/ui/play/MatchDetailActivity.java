package com.example.courtmate.ui.play;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.courtmate.R;
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.model.Match;
import com.example.courtmate.repository.JoinedMatchRepository;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.NotificationStore;
import com.example.courtmate.utils.RouteHelper;
import com.example.courtmate.utils.ShareHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class MatchDetailActivity extends BaseActivity {

    public static final String EXTRA_MATCH_ID = "match_id";

    private static final double START_LAT = 10.870157;
    private static final double START_LON = 106.788644;

    private Match match;
    private MaterialButton btnJoinMatch;
    private TextView tvPlayersTitle, tvSpotsLeft;
    private LinearLayout layoutAvatars;
    private JoinedMatchRepository joinedMatchRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_match_detail);

        joinedMatchRepository = new JoinedMatchRepository(this);

        String matchId = getIntent().getStringExtra(EXTRA_MATCH_ID);
        match = Match.getMatchById(matchId);

        if (match == null) {
            Toast.makeText(this, R.string.match_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setupViews();
        syncJoinedState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (match != null) {
            syncJoinedState();
        }
    }

    private void syncJoinedState() {
        if (match == null || isFinishing() || isDestroyed()) return;
        joinedMatchRepository.isJoined(this, match.getId(), isJoined -> {
            if (isFinishing() || isDestroyed()) return;
            match.setJoined(isJoined);
            updatePlayerUI();
            updateJoinButtonUI();
        });
    }

    private void setupViews() {
        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        View btnShare = findViewById(R.id.btnShareMatch);

        TextView tvSport = findViewById(R.id.tvSport);
        TextView tvTitle = findViewById(R.id.tvTitle);
        TextView tvTime = findViewById(R.id.tvTime);
        TextView tvLocation = findViewById(R.id.tvLocation);
        TextView tvSkill = findViewById(R.id.tvSkill);
        TextView tvPrice = findViewById(R.id.tvPrice);

        tvPlayersTitle = findViewById(R.id.tvPlayersTitle);
        tvSpotsLeft = findViewById(R.id.tvSpotsLeft);
        layoutAvatars = findViewById(R.id.layoutAvatars);
        btnJoinMatch = findViewById(R.id.btnJoinMatch);
        MaterialButton btnFindRoute = findViewById(R.id.btnFindRouteDetail);

        String timeFormatted = getString(
                R.string.match_time_duration,
                match.getTime(),
                getString(R.string.match_duration_two_hours)
        );

        tvSport.setText(match.getSport());
        tvTitle.setText(match.getTitle());
        tvTime.setText("📅 " + timeFormatted);
        tvSkill.setText("📊 " + getString(R.string.match_skill_details, match.getSkillLevel()));
        tvPrice.setText("💵 " + getString(R.string.match_price_details));

        tvLocation.setText("📍 " + getString(R.string.match_location_calculating, match.getLocation()));
        RouteHelper.getDistanceAsync(match.getLatitude(), match.getLongitude(), distanceText -> {
            if (isFinishing() || isDestroyed()) return;
            tvLocation.setText("📍 " + getString(R.string.match_location_distance, match.getLocation(), distanceText));
        });

        if (btnShare != null) {
            btnShare.setOnClickListener(v -> ShareHelper.shareMatch(
                    this,
                    match.getTitle(),
                    match.getLocation(),
                    timeFormatted,
                    match.getLatitude(),
                    match.getLongitude()
            ));
        }

        btnJoinMatch.setOnClickListener(v -> {
            btnJoinMatch.setEnabled(false);
            if (!match.isJoined()) {
                if (match.getCurrentPlayers() >= match.getMaxPlayers()) {
                    Toast.makeText(this, R.string.match_full_toast, Toast.LENGTH_SHORT).show();
                    btnJoinMatch.setEnabled(true);
                    return;
                }
                joinedMatchRepository.joinMatch(this, match, match.getTitle(), match.getTime(), match.getLocation(), success -> {
                    if (isFinishing() || isDestroyed()) return;
                    btnJoinMatch.setEnabled(true);
                    if (Boolean.TRUE.equals(success)) {
                        match.setCurrentPlayers(match.getCurrentPlayers() + 1);
                        match.setJoined(true);
                        updateJoinButtonUI();
                        updatePlayerUI();
                        showJoinSuccessDialog();
                    } else {
                        Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
                        updateJoinButtonUI();
                        updatePlayerUI();
                    }
                });
            } else {
                joinedMatchRepository.leaveMatch(this, match.getId(), success -> {
                    if (isFinishing() || isDestroyed()) return;
                    btnJoinMatch.setEnabled(true);
                    if (Boolean.TRUE.equals(success)) {
                        match.setCurrentPlayers(Math.max(0, match.getCurrentPlayers() - 1));
                        match.setJoined(false);
                        updateJoinButtonUI();
                        updatePlayerUI();
                        NotificationStore.addAndNotify(
                                this,
                                getString(R.string.notification_left_match, match.getTitle()),
                                AppNotification.CATEGORY_MATCHES,
                                AppNotification.TYPE_CANCELLED
                        );
                    } else {
                        Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
                        updateJoinButtonUI();
                        updatePlayerUI();
                    }
                });
            }
        });

        btnFindRoute.setOnClickListener(v -> openMap(match.getLatitude(), match.getLongitude()));
    }

    private void openMap(double endLat, double endLon) {
        String mapUrl = "https://www.google.com/maps/dir/?api=1"
                + "&origin=" + START_LAT + "," + START_LON
                + "&destination=" + endLat + "," + endLon
                + "&travelmode=driving";

        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(mapUrl)
        );

        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    R.string.pathfinding_map_error,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void updatePlayerUI() {
        tvPlayersTitle.setText(getString(R.string.match_players_title, match.getCurrentPlayers(), match.getMaxPlayers()));
        int spotsLeft = match.getMaxPlayers() - match.getCurrentPlayers();
        tvSpotsLeft.setText(getString(R.string.match_spots_left, spotsLeft));

        layoutAvatars.removeAllViews();
        generateAvatars(layoutAvatars, match.getCurrentPlayers());
    }

    private void showJoinSuccessDialog() {
        if (isFinishing() || isDestroyed()) return;

        String message = match.getTitle() + "\n" + match.getTime() + "\n" + match.getLocation();

        new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_CourtMate_Green)
                .setTitle(R.string.join_success_title)
                .setMessage(message)
                .setPositiveButton(R.string.join_success_view_bookings, (dialog, which) ->
                        startActivity(new Intent(this, MyBookingsActivity.class)))
                .setNegativeButton(android.R.string.ok, null)
                .show();
    }

    private void updateJoinButtonUI() {
        if (match.isJoined()) {
            btnJoinMatch.setText(R.string.match_leave);
            btnJoinMatch.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFEBEE")));
            btnJoinMatch.setTextColor(Color.parseColor("#D32F2F"));
        } else {
            btnJoinMatch.setText(R.string.match_join);
            btnJoinMatch.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.cm_green)));
            btnJoinMatch.setTextColor(ContextCompat.getColor(this, android.R.color.white));
        }
    }

    private void generateAvatars(LinearLayout container, int count) {
        String[] sampleNames = {"MA", "TL", "HN", "DK", "BP", "DV", "QA", "LM"};
        int[] colors = {0xFF2E9E6F, 0xFF1877F2, 0xFFE67E22, 0xFF9B59B6, 0xFFE74C3C, 0xFF00BCD4};

        for (int i = 0; i < count; i++) {
            TextView avatar = new TextView(this);
            int size = (int) (40 * getResources().getDisplayMetrics().density);
            int margin = (int) (-8 * getResources().getDisplayMetrics().density);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            if (i > 0) params.setMarginStart(margin);
            avatar.setLayoutParams(params);

            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(colors[i % colors.length]);
            bg.setStroke((int) (2 * getResources().getDisplayMetrics().density), 0xFFFFFFFF);

            avatar.setBackground(bg);
            avatar.setGravity(Gravity.CENTER);
            avatar.setTextColor(0xFFFFFFFF);
            avatar.setTextSize(14);
            avatar.setTypeface(null, Typeface.BOLD);
            avatar.setText(sampleNames[i % sampleNames.length]);

            container.addView(avatar);
        }
    }
}