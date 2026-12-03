package com.example.courtmate.ui.play;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;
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
import com.example.courtmate.model.MatchPricing;
import com.example.courtmate.repository.JoinedMatchRepository;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.example.courtmate.utils.GoogleMapsHelper;
import com.example.courtmate.utils.LocationUtils;
import com.example.courtmate.utils.NotificationStore;
import com.example.courtmate.utils.RouteHelper;
import com.example.courtmate.utils.ShareHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class MatchDetailActivity extends BaseActivity {

    public static final String EXTRA_MATCH_ID = "match_id";
    public static final String EXTRA_FALLBACK_TITLE = "fallback_title";
    public static final String EXTRA_FALLBACK_TIME = "fallback_time";
    public static final String EXTRA_FALLBACK_LOCATION = "fallback_location";
    public static final String EXTRA_FALLBACK_LAT = "fallback_lat";
    public static final String EXTRA_FALLBACK_LON = "fallback_lon";

    private static final double START_LAT = 10.870157;
    private static final double START_LON = 106.788644;

    private Match match;
    private MaterialButton btnJoinMatch;
    private TextView tvPlayersTitle, tvSpotsLeft, tvPrice, tvCourtRentalTotal;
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
            String fallbackTitle = getIntent().getStringExtra(EXTRA_FALLBACK_TITLE);
            String fallbackTime = getIntent().getStringExtra(EXTRA_FALLBACK_TIME);
            String fallbackLocation = getIntent().getStringExtra(EXTRA_FALLBACK_LOCATION);
            double fallbackLat = getIntent().getDoubleExtra(EXTRA_FALLBACK_LAT, START_LAT);
            double fallbackLon = getIntent().getDoubleExtra(EXTRA_FALLBACK_LON, START_LON);

            if (fallbackTitle != null && !fallbackTitle.trim().isEmpty()) {
                String safeId = (matchId != null && !matchId.trim().isEmpty())
                        ? matchId.trim()
                        : "fallback_" + Math.abs(fallbackTitle.hashCode());
                String safeTime = (fallbackTime != null && !fallbackTime.trim().isEmpty())
                        ? fallbackTime.trim()
                        : "18:00 - 20:00";
                String safeLocation = (fallbackLocation != null && !fallbackLocation.trim().isEmpty())
                        ? fallbackLocation.trim()
                        : "TP. Hồ Chí Minh";

                match = new Match(
                        safeId,
                        getString(R.string.sport_badminton),
                        safeTime,
                        fallbackTitle.trim(),
                        safeLocation,
                        4,
                        8,
                        fallbackLat,
                        fallbackLon,
                        120_000L,
                        2,
                        "Trung bình"
                );
                match.setJoined(true);
            }
        }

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
            match.syncJoinedState(isJoined);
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
        tvPrice = findViewById(R.id.tvPrice);
        tvCourtRentalTotal = findViewById(R.id.tvCourtRentalTotal);

        tvPlayersTitle = findViewById(R.id.tvPlayersTitle);
        tvSpotsLeft = findViewById(R.id.tvSpotsLeft);
        layoutAvatars = findViewById(R.id.layoutAvatars);
        btnJoinMatch = findViewById(R.id.btnJoinMatch);
        MaterialButton btnFindRoute = findViewById(R.id.btnFindRouteDetail);

        String timeFormatted = getString(
                R.string.match_time_duration,
                match.getTime(),
                getString(R.string.match_duration_hours, match.getDurationHours())
        );

        tvSport.setText(match.getSport());
        tvTitle.setText(match.getTitle());
        tvTime.setText("📅 " + timeFormatted);
        tvSkill.setText("📊 " + getString(R.string.match_skill_details, match.getSkillLevel()));
        updatePricingUI();

        tvLocation.setText("📍 " + getString(R.string.match_location_calculating, match.getLocation()));
        LocationUtils.getCurrentLocation(this, location -> {
            if (isFinishing() || isDestroyed()) return;
            if (location == null) {
                tvLocation.setText("📍 " + match.getLocation());
                return;
            }
            RouteHelper.getDistanceAsync(
                    location.getLatitude(),
                    location.getLongitude(),
                    match.getLatitude(),
                    match.getLongitude(),
                    distanceText -> {
                        if (isFinishing() || isDestroyed()) return;
                        tvLocation.setText("📍 " + getString(
                                R.string.match_location_distance,
                                match.getLocation(),
                                distanceText
                        ));
                    }
            );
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
        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                GoogleMapsHelper.directionsUri(endLat, endLon)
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
        int spotsLeft = Math.max(0, match.getMaxPlayers() - match.getCurrentPlayers());
        tvSpotsLeft.setText(getString(R.string.match_spots_left, spotsLeft));

        layoutAvatars.removeAllViews();
        generateAvatars(layoutAvatars, match.getCurrentPlayers());
        updatePricingUI();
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
            btnJoinMatch.setEnabled(true);
        } else if (match.getCurrentPlayers() >= match.getMaxPlayers()) {
            btnJoinMatch.setText(R.string.match_full_label);
            btnJoinMatch.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.cm_pill_bg)
            ));
            btnJoinMatch.setTextColor(ContextCompat.getColor(this, R.color.cm_text_sub));
            btnJoinMatch.setEnabled(false);
        } else {
            btnJoinMatch.setText(R.string.match_join);
            btnJoinMatch.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.cm_green)));
            btnJoinMatch.setTextColor(ContextCompat.getColor(this, android.R.color.white));
            btnJoinMatch.setEnabled(true);
        }
    }

    private void updatePricingUI() {
        boolean matchFullForViewer = !match.isJoined()
                && match.getCurrentPlayers() >= match.getMaxPlayers();
        int estimatedParticipants = MatchPricing.getShareCount(
                match.getCurrentPlayers(),
                match.isJoined()
        );
        long courtShare = MatchPricing.calculatePerPersonShare(
                match.getTotalCourtPrice(),
                estimatedParticipants
        );
        String price = CourtBookingStore.formatVnd(match.getTotalCourtPrice());
        String playerCount = String.valueOf(estimatedParticipants);
        String rentalLine = getString(
                R.string.match_court_rental_total,
                price,
                estimatedParticipants
        );
        SpannableString styledRentalLine = new SpannableString(rentalLine);
        int priceStart = rentalLine.indexOf(price);
        int playerCountStart = priceStart < 0
                ? -1
                : rentalLine.indexOf(playerCount, priceStart + price.length());
        int playerCountSeparator = playerCountStart < 0
                ? -1
                : rentalLine.indexOf(' ', playerCountStart + playerCount.length());
        int playerCountEnd = playerCountSeparator < 0
                ? -1
                : rentalLine.indexOf(' ', playerCountSeparator + 1);
        if (playerCountEnd < 0 && playerCountStart >= 0) {
            playerCountEnd = rentalLine.length();
        }
        if (priceStart >= 0) {
            styledRentalLine.setSpan(
                    new StyleSpan(Typeface.BOLD),
                    priceStart,
                    priceStart + price.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
        if (playerCountStart >= 0 && playerCountEnd > playerCountStart) {
            styledRentalLine.setSpan(
                    new StyleSpan(Typeface.BOLD),
                    playerCountStart,
                    playerCountEnd,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
        tvCourtRentalTotal.setText(styledRentalLine);
        tvPrice.setText(matchFullForViewer
                ? getString(R.string.match_full_toast)
                : getString(
                R.string.match_price_details,
                CourtBookingStore.formatVnd(courtShare)
        ));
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