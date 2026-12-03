
package com.example.courtmate.ui.play;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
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
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.ui.booking.BookCourtActivity;
import com.example.courtmate.ui.chat.ChatRoomActivity;
import com.example.courtmate.ui.pathfinding.PathfindingActivity;
import com.example.courtmate.utils.ClubManager;
import com.example.courtmate.utils.ClubChatManager;
import com.example.courtmate.utils.NotificationStore;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;

import java.util.Locale;

public class ClubDetailActivity extends BaseActivity {

    public static final String EXTRA_CLUB_ID = "club_id";

    private Club club;

    private MaterialButton btnJoinClub;
    private MaterialButton btnJoinClubChat;

    private TextView tvMembers;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_club_detail);

        String clubId = getIntent().getStringExtra(EXTRA_CLUB_ID);

        if (clubId == null || clubId.isEmpty()) {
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
            updateJoinButton();
            updateClubChatButton();
        }
    }

    private void setupViews() {

        ImageButton btnBack = findViewById(R.id.btnBack);

        TextView tvAvatar = findViewById(R.id.tvClubAvatar);
        TextView tvName = findViewById(R.id.tvClubName);
        TextView tvDesc = findViewById(R.id.tvClubDesc);

        tvMembers = findViewById(R.id.tvStatMembers);

        TextView tvMatches = findViewById(R.id.tvStatMatches);
        TextView tvCourts = findViewById(R.id.tvStatCourts);

        btnJoinClub = findViewById(R.id.btnJoinClub);
        btnJoinClubChat = findViewById(R.id.btnJoinClubChat);

        MaterialButton btnFindRoute =
                findViewById(R.id.btnFindRoute);

        View btnBookCourt =
                findViewById(R.id.btnBookCourt);

        btnBack.setOnClickListener(v -> finish());

        // Thông tin sân
        tvName.setText(club.getName());
        tvDesc.setText(club.getDescription());

        updateMembersUI();

        tvMatches.setText(
                getString(
                        R.string.club_matches_per_week,
                        club.getMatchCount()
                )
        );

        tvCourts.setText(
                String.valueOf(club.getCourtCount())
        );

        // Avatar sân
        String[] words = club.getName().trim().split("\\s+");

        String initials = words[0].substring(0, 1);

        if (words.length > 1) {
            initials += words[1].substring(0, 1);
        }

        tvAvatar.setText(
                initials.toUpperCase(Locale.getDefault())
        );

        int[] colors = {
                0xFF2E9E6F,
                0xFF1877F2,
                0xFFE67E22,
                0xFF9B59B6,
                0xFFE74C3C
        };

        int color = colors[
                Math.abs(club.getName().hashCode()) % colors.length
                ];

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(color);

        tvAvatar.setBackground(bg);

        // Tham gia / rời group chat
        btnJoinClubChat.setOnClickListener(v -> joinClubChat());

        // Tham gia / rời sân
        btnJoinClub.setOnClickListener(v -> toggleClubMembership());

        // Tìm đường
        btnFindRoute.setOnClickListener(v -> {

            Intent intent = new Intent(
                    ClubDetailActivity.this,
                    PathfindingActivity.class
            );

            intent.putExtra(
                    PathfindingActivity.EXTRA_DEST_LAT,
                    club.getLatitude()
            );

            intent.putExtra(
                    PathfindingActivity.EXTRA_DEST_LON,
                    club.getLongitude()
            );

            intent.putExtra(
                    PathfindingActivity.EXTRA_DEST_NAME,
                    club.getName()
            );

            startActivity(intent);
        });

        // Đặt sân
        if (btnBookCourt != null) {
            btnBookCourt.setOnClickListener(v -> openBookCourt());
        }

        tvCourts.setOnClickListener(v -> openBookCourt());

        updateJoinButton();
        updateClubChatButton();
    }

    // Tham gia hoặc rời sân
    private void toggleClubMembership() {

        if (ClubManager.isJoined(this, club.getId())) {

            ClubManager.leaveClub(this, club.getId());

            // Rời sân đồng thời rời group chat
            ClubChatManager.leaveChat(this, club.getId());

            club.setMemberCount(
                    Math.max(0, club.getMemberCount() - 1)
            );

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

            club.setMemberCount(
                    club.getMemberCount() + 1
            );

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
        updateClubChatButton();
    }

    // Tham gia group chat riêng của sân
    // Tham gia hoặc rời group chat của sân
    private void joinClubChat() {

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    R.string.chat_login_required,
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        // Nếu đã tham gia thì thực hiện rời chat
        if (ClubChatManager.isJoined(this, club.getId())) {

            ClubChatManager.leaveChat(this, club.getId());

            // Thông báo đã rời group chat
            NotificationStore.addAndNotify(
                    this,
                    getString(
                            R.string.notification_left_club_chat,
                            club.getName()
                    ),
                    AppNotification.CATEGORY_CLUBS,
                    AppNotification.TYPE_CANCELLED
            );

            Toast.makeText(
                    this,
                    R.string.club_chat_leave,
                    Toast.LENGTH_SHORT
            ).show();

            updateClubChatButton();

            return;
        }

        // Nếu chưa tham gia thì thực hiện Join
        ClubChatManager.joinChat(
                this,
                club.getId()
        );

// Thông báo đã tham gia nhóm
        Toast.makeText(
                this,
                R.string.club_chat_join_success,
                Toast.LENGTH_SHORT
        ).show();

        updateClubChatButton();

        // Mở phòng chat sau khi tham gia
        Intent intent = new Intent(
                ClubDetailActivity.this,
                ChatRoomActivity.class
        );

        intent.putExtra(
                ChatRoomActivity.EXTRA_GROUP_ID,
                club.getId()
        );

        intent.putExtra(
                ChatRoomActivity.EXTRA_GROUP_NAME,
                club.getName()
        );

        startActivity(intent);
    }
    // Cập nhật trạng thái nút Join Club Chat
    // Cập nhật trạng thái nút Join / Leave Club Chat
    private void updateClubChatButton() {

        if (btnJoinClubChat == null || club == null) {
            return;
        }

        boolean joined = ClubChatManager.isJoined(
                this,
                club.getId()
        );

        if (joined) {
            btnJoinClubChat.setText(
                    R.string.club_chat_joined
            );
        } else {
            btnJoinClubChat.setText(
                    R.string.club_chat_join
            );
        }
    }
    // Mở màn hình đặt sân
    private void openBookCourt() {

        Intent intent = new Intent(
                ClubDetailActivity.this,
                BookCourtActivity.class
        );

        intent.putExtra(
                BookCourtActivity.EXTRA_VENUE_NAME,
                club.getName()
        );

        intent.putExtra(
                BookCourtActivity.EXTRA_VENUE_ADDRESS,
                club.getDescription()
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

    // Cập nhật số thành viên
    private void updateMembersUI() {

        tvMembers.setText(
                String.valueOf(club.getMemberCount())
        );
    }

    // Cập nhật nút Join / Leave sân
    private void updateJoinButton() {

        if (btnJoinClub == null || club == null) {
            return;
        }

        boolean isJoined = ClubManager.isJoined(
                this,
                club.getId()
        );

        if (isJoined) {

            btnJoinClub.setText(R.string.club_leave);

            btnJoinClub.setBackgroundTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#FFEBEE")
                    )
            );

            btnJoinClub.setTextColor(
                    Color.parseColor("#D32F2F")
            );

            btnJoinClub.setStrokeColor(
                    ColorStateList.valueOf(
                            Color.parseColor("#FFEBEE")
                    )
            );

        } else {

            btnJoinClub.setText(R.string.club_join);

            btnJoinClub.setBackgroundTintList(
                    ColorStateList.valueOf(
                            ContextCompat.getColor(
                                    this,
                                    R.color.cm_green
                            )
                    )
            );

            btnJoinClub.setTextColor(
                    ContextCompat.getColor(
                            this,
                            android.R.color.white
                    )
            );

            btnJoinClub.setStrokeWidth(0);
        }
    }

    // Hiển thị trận đấu sắp tới
    private void setupMatches() {

        RecyclerView rvMatches =
                findViewById(R.id.rvUpcomingMatches);

        rvMatches.setLayoutManager(
                new LinearLayoutManager(this)
        );

        rvMatches.setAdapter(
                new ClubMatchAdapter(
                        Match.getMatchesForClub(club),
                        club
                )
        );
    }
}
