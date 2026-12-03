package com.example.courtmate.ui.play;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.model.Club;
import com.example.courtmate.model.Match;
import com.example.courtmate.repository.JoinedMatchRepository;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.ui.booking.BookCourtActivity;
import com.example.courtmate.utils.ClubManager;
import com.example.courtmate.utils.NotificationStore;
import com.example.courtmate.utils.ShareHelper;
import com.google.android.material.button.MaterialButton;

import java.util.Locale;

public class ClubDetailActivity extends BaseActivity {

    public static final String EXTRA_CLUB_ID = "club_id";

    private static final double START_LAT = 10.870157;
    private static final double START_LON = 106.788644;

    private Club club;
    private MaterialButton btnJoinClub;
    private TextView tvMembers;
    private ClubMatchAdapter matchAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_club_detail);

        String clubId = getIntent().getStringExtra(EXTRA_CLUB_ID);

        if (clubId == null) {
            finish();
            return;
        }

        for (Club c : Club.sampleClubs()) {
            if (c.getId().equals(clubId)) {
                club = c;
                break;
            }
        }

        if (club == null) {
            finish();
            return;
        }

        setupViews();
        setupMatches();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (club != null) {
            updateMembersUI();
            if (btnJoinClub != null) {
                updateJoinButton();
            }
            syncJoinedState();
        }
    }

    // Đồng bộ trạng thái "đã tham gia" từ database (danh sách trận được cache trong bộ nhớ nên sẽ mất khi mở lại)
    private void syncJoinedState() {
        if (club == null || matchAdapter == null) return;

        new JoinedMatchRepository(this).getActiveJoinedMatchIdsForUser(this, ids -> {
            if (isFinishing() || isDestroyed()) return;
            for (Match m : Match.getMatchesForClub(club)) {
                m.setJoined(ids.contains(m.getId()));
            }
            matchAdapter.notifyDataSetChanged();
        });
    }

    private void setupViews() {
        ImageButton btnBack = findViewById(R.id.btnBack);

        View btnShare = findViewById(R.id.btnShareClub);

        TextView tvAvatar = findViewById(R.id.tvClubAvatar);
        TextView tvName = findViewById(R.id.tvClubName);
        TextView tvDesc = findViewById(R.id.tvClubDesc);

        tvMembers = findViewById(R.id.tvStatMembers);
        TextView tvMatches = findViewById(R.id.tvStatMatches);
        TextView tvCourts = findViewById(R.id.tvStatCourts);

        btnJoinClub = findViewById(R.id.btnJoinClub);

        MaterialButton btnFindRoute = findViewById(R.id.btnFindRoute);
        View btnBookCourt = findViewById(R.id.btnBookCourt);

        btnBack.setOnClickListener(v -> finish());

        if (btnShare != null) {
            btnShare.setOnClickListener(v -> ShareHelper.shareCourt(
                    this,
                    club.getName(),
                    club.getAddress(),
                    club.getLatitude(),
                    club.getLongitude()
            ));
        }

        tvName.setText(club.getName());

        tvDesc.setText(getString(getClubDescriptionResId()));

        updateMembersUI();

        tvMatches.setText(getString(
                R.string.club_matches_per_week,
                club.getMatchCount()
        ));

        tvCourts.setText(String.valueOf(club.getCourtCount()));

        String[] words = club.getName().split(" ");
        String initials = words[0].substring(0, 1);

        if (words.length > 1) {
            initials += words[1].substring(0, 1);
        }

        tvAvatar.setText(initials.toUpperCase(Locale.getDefault()));

        int[] colors = {
                0xFF2E9E6F,
                0xFF1877F2,
                0xFFE67E22,
                0xFF9B59B6,
                0xFFE74C3C
        };

        int color = colors[Math.abs(club.getName().hashCode()) % colors.length];

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(color);
        tvAvatar.setBackground(bg);

        btnJoinClub.setOnClickListener(v -> {
            if (ClubManager.isJoined(this, club.getId())) {
                ClubManager.leaveClub(this, club.getId());
                NotificationStore.addAndNotify(
                        this,
                        getString(
                                R.string.notification_left_club,
                                club.getName()
                        ),
                        AppNotification.CATEGORY_CLUBS,
                        AppNotification.TYPE_CANCELLED
                );
            } else {
                ClubManager.joinClub(this, club.getId());
                NotificationStore.addAndNotify(
                        this,
                        getString(
                                R.string.notification_joined_club,
                                club.getName()
                        ),
                        AppNotification.CATEGORY_CLUBS,
                        AppNotification.TYPE_CLUB_JOINED
                );
            }

            updateMembersUI();
            updateJoinButton();
        });

        btnFindRoute.setOnClickListener(v -> openMap(club.getLatitude(), club.getLongitude()));

        if (btnBookCourt != null) {
            btnBookCourt.setOnClickListener(v -> openBookCourt());
        }

        tvCourts.setOnClickListener(v -> openBookCourt());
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

    private int getClubDescriptionResId() {
        switch (club.getId()) {

            case "club_nong_lam":
                return R.string.club_nong_lam_desc;

            case "club_tan_binh":
                return R.string.club_tan_binh_desc;

            case "club_thu_duc_badminton":
                return R.string.club_thu_duc_badminton_desc;

            case "club_thao_dien":
                return R.string.club_thao_dien_desc;

            case "club_binh_thanh_pickleball":
                return R.string.club_binh_thanh_pickleball_desc;

            case "club_district7_pickleball":
                return R.string.club_district7_pickleball_desc;

            case "club_phu_nhuan_football":
                return R.string.club_phu_nhuan_football_desc;

            case "club_thu_duc_football":
                return R.string.club_thu_duc_football_desc;

            case "club_go_vap_football":
                return R.string.club_go_vap_football_desc;

            case "club_binh_thanh_volleyball":
                return R.string.club_binh_thanh_volleyball_desc;

            case "club_thu_duc_volleyball":
                return R.string.club_thu_duc_volleyball_desc;

            case "club_go_vap_volleyball":
                return R.string.club_go_vap_volleyball_desc;

            default:
                return R.string.club_default_desc;
        }
    }

    private void openBookCourt() {
        Intent intent = new Intent(this, BookCourtActivity.class);

        intent.putExtra(
                BookCourtActivity.EXTRA_VENUE_NAME,
                club.getName()
        );

        intent.putExtra(
                BookCourtActivity.EXTRA_VENUE_ADDRESS,
                club.getAddress()
        );

        intent.putExtra(
                BookCourtActivity.EXTRA_LAT,
                club.getLatitude()
        );

        intent.putExtra(
                BookCourtActivity.EXTRA_LON,
                club.getLongitude()
        );

        startActivity(intent);
    }

    private void updateMembersUI() {
        tvMembers.setText(String.valueOf(ClubManager.getAdjustedMemberCount(this, club)));
    }

    private void updateJoinButton() {
        boolean isJoined = ClubManager.isJoined(this, club.getId());

        if (isJoined) {
            btnJoinClub.setText(R.string.club_leave);

            btnJoinClub.setBackgroundTintList(
                    ColorStateList.valueOf(Color.parseColor("#FFEBEE"))
            );

            btnJoinClub.setTextColor(Color.parseColor("#D32F2F"));

            btnJoinClub.setStrokeColor(
                    ColorStateList.valueOf(Color.parseColor("#FFEBEE"))
            );

        } else {
            btnJoinClub.setText(R.string.club_join);

            btnJoinClub.setBackgroundTintList(
                    ColorStateList.valueOf(
                            ContextCompat.getColor(this, R.color.cm_green)
                    )
            );

            btnJoinClub.setTextColor(
                    ContextCompat.getColor(this, android.R.color.white)
            );

            btnJoinClub.setStrokeWidth(0);
        }
    }

    private void setupMatches() {
        RecyclerView rvMatches = findViewById(R.id.rvUpcomingMatches);

        rvMatches.setLayoutManager(new LinearLayoutManager(this));

        matchAdapter = new ClubMatchAdapter(
                Match.getMatchesForClub(club),
                club
        );
        rvMatches.setAdapter(matchAdapter);

        View tvSeeAll = findViewById(R.id.tvSeeAllMatches);
        if (tvSeeAll != null) {
            tvSeeAll.setOnClickListener(v -> {
                Intent intent = new Intent(this, ClubMatchesActivity.class);
                intent.putExtra(ClubMatchesActivity.EXTRA_CLUB_ID, club.getId());
                startActivity(intent);
            });
        }
    }
}