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
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.model.Club;
import com.example.courtmate.model.Match;
import com.example.courtmate.repository.JoinedMatchRepository;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.ui.booking.BookCourtActivity;
import com.example.courtmate.ui.chat.ChatRoomActivity;
import com.example.courtmate.utils.ClubChatManager;
import com.example.courtmate.utils.NotificationStore;
import com.example.courtmate.utils.ShareHelper;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ClubDetailActivity extends BaseActivity {

    public static final String EXTRA_CLUB_ID = "club_id";

    private static final double START_LAT = 10.870157;
    private static final double START_LON = 106.788644;

    private static final String CURRENT_USER_KEY = "__current_user__";
    private static final int MAX_VISIBLE_AVATARS = 8;

    // Đồng bộ với danh sách khung giờ & sân con bên BookCourtActivity
    private static final String[] BOOKING_SLOTS = {
            "18:00 - 19:00",
            "19:00 - 20:00",
            "20:00 - 21:00",
            "21:00 - 22:00"
    };

    private static final int BOOKING_SUB_COURTS_COUNT = 3;

    private Club club;

    private View bottomLeaveChatContainer;
    private MaterialButton btnLeaveClubChat;
    private MaterialButton btnJoinClubChat;

    private LinearLayout layoutChatParticipants;
    private TextView tvChatParticipantsTitle;
    private LinearLayout containerChatAvatars;

    private ClubMatchAdapter matchAdapter;

    // Lưu tên các avatar hiển thị + tổng số lượng thành viên (tầm 100 - 200)
    private final Map<String, String> previewAvatarsMap = new LinkedHashMap<>();
    private int totalChatParticipantsCount = 0;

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

        initMockChatMembers();
        setupViews();
        setupMatches();
        renderChatParticipants();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (club != null) {
            initMockChatMembers();
            updateChatButtonsState();
            syncJoinedState();
            renderChatParticipants();
        }
    }

    // ==========================================
    // DỮ LIỆU GIẢ ĐỊNH THÀNH VIÊN NHÓM CHAT (100 - 200 NGƯỜI)
    // ==========================================

    private void initMockChatMembers() {
        previewAvatarsMap.clear();

        String[][] baseMembers = {
                {"m1", "Minh Anh"},
                {"m2", "Thanh Long"},
                {"m3", "Hoài Nam"},
                {"m4", "Đăng Khoa"},
                {"m5", "Bảo Phúc"},
                {"m6", "Duy Việt"},
                {"m7", "Quốc Anh"},
                {"m8", "Gia Huy"},
                {"m9", "Tuấn Kiệt"},
                {"m10", "Phương Thảo"},
                {"m11", "Khánh Linh"},
                {"m12", "Ngọc Trâm"}
        };

        int hash = Math.abs(club.getId().hashCode());
        int offset = hash % baseMembers.length;

        int baseCount = 110 + (hash % 86);

        for (int i = 0; i < MAX_VISIBLE_AVATARS; i++) {
            int idx = (i + offset) % baseMembers.length;
            previewAvatarsMap.put(baseMembers[idx][0], baseMembers[idx][1]);
        }

        boolean joined = ClubChatManager.isJoined(this, club.getId());
        if (joined) {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            previewAvatarsMap.put(CURRENT_USER_KEY, getCurrentUserDisplayName(user));
            totalChatParticipantsCount = baseCount + 1;
        } else {
            totalChatParticipantsCount = baseCount;
        }
    }

    // ==========================================
    // ĐỒNG BỘ TRẠNG THÁI THAM GIA KÈO
    // ==========================================

    private void syncJoinedState() {

        if (club == null || matchAdapter == null) return;

        new JoinedMatchRepository(this)
                .getActiveJoinedMatchIdsForUser(this, ids -> {

                    if (isFinishing() || isDestroyed()) return;

                    for (Match m : Match.getMatchesForClub(club)) {
                        m.setJoined(ids.contains(m.getId()));
                    }

                    matchAdapter.notifyDataSetChanged();
                });
    }

    // ==========================================
    // KHUNG GIỜ & SỐ SÂN CON THEO PHẦN ĐẶT SÂN
    // ==========================================

    private String getOperatingHoursRange() {
        if (BOOKING_SLOTS.length == 0) {
            return "18:00 - 22:00";
        }
        String firstSlot = BOOKING_SLOTS[0];
        String lastSlot = BOOKING_SLOTS[BOOKING_SLOTS.length - 1];

        String start = firstSlot.contains(" - ")
                ? firstSlot.split(" - ")[0].trim()
                : firstSlot.trim();
        String end = lastSlot.contains(" - ")
                ? lastSlot.split(" - ")[1].trim()
                : lastSlot.trim();

        return start + " - " + end;
    }

    private int getBookingSubCourtsCount() {
        return BOOKING_SUB_COURTS_COUNT;
    }

    private void updateStatLabels(TextView tvHours, TextView tvCourts) {
        tvHours.setText(getOperatingHoursRange());
        tvCourts.setText(getBookingSubCourtsCount() + " sân");

        // Cập nhật nhãn phụ ngay dưới 2 ô thống kê nếu tìm thấy TextView liền kề
        if (tvHours.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) tvHours.getParent();
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                if (child instanceof TextView && child != tvHours) {
                    ((TextView) child).setText("Khung giờ");
                    break;
                }
            }
        }

        if (tvCourts.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) tvCourts.getParent();
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                if (child instanceof TextView && child != tvCourts) {
                    ((TextView) child).setText("Sân con");
                    break;
                }
            }
        }
    }

    // ==========================================
    // KHỞI TẠO GIAO DIỆN
    // ==========================================

    private void setupViews() {

        ImageButton btnBack = findViewById(R.id.btnBack);

        View btnShare = findViewById(R.id.btnShareClub);

        TextView tvAvatar = findViewById(R.id.tvClubAvatar);
        TextView tvName = findViewById(R.id.tvClubName);
        TextView tvDesc = findViewById(R.id.tvClubDesc);

        TextView tvHours = findViewById(R.id.tvStatMatches);
        TextView tvCourts = findViewById(R.id.tvStatCourts);

        bottomLeaveChatContainer = findViewById(R.id.bottomJoinContainer);
        btnLeaveClubChat = findViewById(R.id.btnJoinClub);
        btnJoinClubChat = findViewById(R.id.btnJoinClubChat);

        layoutChatParticipants = findViewById(R.id.layoutChatParticipants);
        tvChatParticipantsTitle = findViewById(R.id.tvChatParticipantsTitle);
        containerChatAvatars = findViewById(R.id.containerChatAvatars);

        MaterialButton btnFindRoute = findViewById(R.id.btnFindRoute);
        View btnBookCourt = findViewById(R.id.btnBookCourt);

        btnBack.setOnClickListener(v -> finish());

        if (btnShare != null) {
            btnShare.setOnClickListener(v ->
                    ShareHelper.shareCourt(
                            this,
                            club.getName(),
                            club.getAddress(),
                            club.getLatitude(),
                            club.getLongitude()
                    )
            );
        }

        tvName.setText(club.getName());

        tvDesc.setText(getString(getClubDescriptionResId()));

        updateStatLabels(tvHours, tvCourts);

        String[] words = club.getName().trim().split("\\s+");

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

        int color = colors[
                Math.abs(club.getName().hashCode()) % colors.length
                ];

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(color);

        tvAvatar.setBackground(bg);

        if (btnJoinClubChat != null) {
            btnJoinClubChat.setOnClickListener(v -> onJoinOrOpenClubChat());
        }

        if (btnLeaveClubChat != null) {
            btnLeaveClubChat.setOnClickListener(v -> leaveClubChat());
        }

        btnFindRoute.setOnClickListener(v ->
                openMap(club.getLatitude(), club.getLongitude())
        );

        if (btnBookCourt != null) {
            btnBookCourt.setOnClickListener(v -> openBookCourt());
        }

        tvCourts.setOnClickListener(v -> openBookCourt());

        updateChatButtonsState();
    }

    // ==========================================
    // HIỂN THỊ DANH SÁCH & SỐ NGƯỜI THAM GIA CHAT
    // ==========================================

    private void renderChatParticipants() {
        if (layoutChatParticipants == null || tvChatParticipantsTitle == null || containerChatAvatars == null) {
            return;
        }

        if (totalChatParticipantsCount <= 0) {
            layoutChatParticipants.setVisibility(View.GONE);
            containerChatAvatars.removeAllViews();
            return;
        }

        List<String> previewNames = new ArrayList<>(previewAvatarsMap.values());

        layoutChatParticipants.setVisibility(View.VISIBLE);
        tvChatParticipantsTitle.setText("Người tham gia (" + totalChatParticipantsCount + ")");
        containerChatAvatars.removeAllViews();

        int[] colors = {
                0xFF2E9E6F,
                0xFF1877F2,
                0xFFE67E22,
                0xFF9B59B6,
                0xFFE74C3C,
                0xFF00ACC1
        };

        float density = getResources().getDisplayMetrics().density;
        int sizePx = (int) (36 * density);
        int overlapPx = (int) (6 * density);
        int borderPx = (int) (2 * density);

        int visibleCount = Math.min(previewNames.size(), MAX_VISIBLE_AVATARS);

        for (int i = 0; i < visibleCount; i++) {
            String memberName = previewNames.get(i);
            String initials = getInitials(memberName);

            TextView avatar = new TextView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizePx, sizePx);
            if (i > 0) {
                params.setMarginStart(-overlapPx);
            }
            avatar.setLayoutParams(params);
            avatar.setGravity(Gravity.CENTER);
            avatar.setText(initials);
            avatar.setTextColor(Color.WHITE);
            avatar.setTextSize(12f);
            avatar.setTypeface(avatar.getTypeface(), Typeface.BOLD);

            int bgColor = colors[i % colors.length];
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(bgColor);
            circle.setStroke(borderPx, Color.WHITE);
            avatar.setBackground(circle);

            containerChatAvatars.addView(avatar);
        }

        int extraCount = Math.max(0, totalChatParticipantsCount - visibleCount);
        if (extraCount > 0) {
            TextView moreBadge = new TextView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizePx, sizePx);
            params.setMarginStart(-overlapPx);
            moreBadge.setLayoutParams(params);
            moreBadge.setGravity(Gravity.CENTER);
            moreBadge.setText("+" + extraCount);
            moreBadge.setTextColor(Color.parseColor("#1B5E20"));
            moreBadge.setTextSize(11f);
            moreBadge.setTypeface(moreBadge.getTypeface(), Typeface.BOLD);

            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(Color.parseColor("#E8F5E9"));
            circle.setStroke(borderPx, Color.WHITE);
            moreBadge.setBackground(circle);

            containerChatAvatars.addView(moreBadge);
        }
    }

    private String getInitials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "TV";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0))
                    .toUpperCase(Locale.getDefault());
        }
        return name.substring(0, Math.min(2, name.length()))
                .toUpperCase(Locale.getDefault());
    }

    private String getCurrentUserDisplayName(FirebaseUser user) {
        if (user == null) return "Thành viên";
        String name = user.getDisplayName();
        if (name == null || name.trim().isEmpty()) {
            name = user.getEmail() != null ? user.getEmail() : "Thành viên";
        }
        return name.trim();
    }

    // ==========================================
    // THAM GIA / MỞ NHÓM CHAT & THÔNG BÁO
    // ==========================================

    private void onJoinOrOpenClubChat() {
        boolean alreadyJoined = ClubChatManager.isJoined(this, club.getId());

        if (!alreadyJoined) {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            String displayName = getCurrentUserDisplayName(user);

            ClubChatManager.joinChat(this, club.getId());
            previewAvatarsMap.put(CURRENT_USER_KEY, displayName);
            totalChatParticipantsCount += 1;
            renderChatParticipants();
            updateChatButtonsState();

            NotificationStore.addAndNotify(
                    this,
                    "Bạn đã tham gia nhóm chat \"" + club.getName() + "\"",
                    AppNotification.CATEGORY_CLUBS,
                    AppNotification.TYPE_CLUB_JOINED
            );
        }

        Intent intent = new Intent(
                ClubDetailActivity.this,
                ChatRoomActivity.class
        );
        intent.putExtra(ChatRoomActivity.EXTRA_GROUP_ID, club.getId());
        intent.putExtra(ChatRoomActivity.EXTRA_GROUP_NAME, club.getName());
        startActivity(intent);
    }

    // ==========================================
    // RỜI NHÓM CHAT & THÔNG BÁO
    // ==========================================

    private void leaveClubChat() {
        if (!ClubChatManager.isJoined(this, club.getId())) {
            return;
        }

        ClubChatManager.leaveChat(this, club.getId());
        previewAvatarsMap.remove(CURRENT_USER_KEY);
        totalChatParticipantsCount = Math.max(0, totalChatParticipantsCount - 1);
        renderChatParticipants();
        updateChatButtonsState();

        NotificationStore.addAndNotify(
                this,
                "Bạn đã rời nhóm chat \"" + club.getName() + "\"",
                AppNotification.CATEGORY_CLUBS,
                AppNotification.TYPE_CLUB_JOINED
        );
    }

    // ==========================================
    // CẬP NHẬT TRẠNG THÁI NÚT NHÓM CHAT & NÚT RỜI NHÓM CHAT
    // ==========================================

    private void updateChatButtonsState() {
        if (club == null) return;

        boolean joined = ClubChatManager.isJoined(this, club.getId());

        if (btnJoinClubChat != null) {
            if (joined) {
                btnJoinClubChat.setText("Mở nhóm chat");
            } else {
                btnJoinClubChat.setText(R.string.club_chat_join);
            }
        }

        if (btnLeaveClubChat != null) {
            if (joined) {
                if (bottomLeaveChatContainer != null) {
                    bottomLeaveChatContainer.setVisibility(View.VISIBLE);
                }
                btnLeaveClubChat.setVisibility(View.VISIBLE);
                btnLeaveClubChat.setText("Rời nhóm chat");
                btnLeaveClubChat.setBackgroundTintList(
                        ColorStateList.valueOf(Color.parseColor("#FFEBEE"))
                );
                btnLeaveClubChat.setTextColor(Color.parseColor("#D32F2F"));
                btnLeaveClubChat.setStrokeColor(
                        ColorStateList.valueOf(Color.parseColor("#FFEBEE"))
                );
            } else {
                btnLeaveClubChat.setVisibility(View.GONE);
                if (bottomLeaveChatContainer != null) {
                    bottomLeaveChatContainer.setVisibility(View.GONE);
                }
            }
        }
    }

    // ==========================================
    // TÌM ĐƯỜNG
    // ==========================================

    private void openMap(double endLat, double endLon) {

        String mapUrl =
                "https://www.google.com/maps/dir/?api=1"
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

    // ==========================================
    // MÔ TẢ CÂU LẠC BỘ
    // ==========================================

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

    // ==========================================
    // ĐẶT SÂN
    // ==========================================

    private void openBookCourt() {

        Intent intent = new Intent(
                this,
                BookCourtActivity.class
        );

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

    // ==========================================
    // DANH SÁCH KÈO SẮP TỚI
    // ==========================================

    private void setupMatches() {

        RecyclerView rvMatches =
                findViewById(R.id.rvUpcomingMatches);

        rvMatches.setLayoutManager(
                new LinearLayoutManager(this)
        );

        matchAdapter = new ClubMatchAdapter(
                Match.getMatchesForClub(club),
                club
        );

        rvMatches.setAdapter(matchAdapter);

        View tvSeeAll =
                findViewById(R.id.tvSeeAllMatches);

        if (tvSeeAll != null) {

            tvSeeAll.setOnClickListener(v -> {

                Intent intent = new Intent(
                        this,
                        ClubMatchesActivity.class
                );

                intent.putExtra(
                        ClubMatchesActivity.EXTRA_CLUB_ID,
                        club.getId()
                );

                startActivity(intent);
            });
        }
    }
}