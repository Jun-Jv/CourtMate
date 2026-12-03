package com.example.courtmate.ui.play;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.model.BookingItem;
import com.example.courtmate.model.Club;
import com.example.courtmate.repository.BookingRepository;
import com.example.courtmate.repository.JoinedMatchRepository;
import com.example.courtmate.repository.UserRepository;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.ClubManager;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Locale;

public class MyBookingsActivity extends BaseActivity {

    private BookingAdapter adapter;
    private TextView tvEmptyBookings;
    private boolean showingUpcoming = true;

    private BookingRepository bookingRepository;
    private UserRepository userRepository;
    private List<AppDatabase.Booking> currentBookingEntities = new ArrayList<>();
    private JoinedMatchRepository joinedMatchRepository;
    private List<AppDatabase.JoinedMatch> currentMatchEntities = new ArrayList<>();
    private boolean observing = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_bookings);
        bookingRepository = new BookingRepository(this);
        userRepository = new UserRepository(this);
        joinedMatchRepository = new JoinedMatchRepository(this);

        View header = findViewById(R.id.headerBookings);
        if (header != null) {
            final int baseTopPadding = header.getPaddingTop();
            ViewCompat.setOnApplyWindowInsetsListener(header, (v, insets) -> {
                Insets statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
                v.setPadding(
                        v.getPaddingLeft(),
                        Math.max(baseTopPadding, statusBars.top + 8),
                        v.getPaddingRight(),
                        v.getPaddingBottom()
                );
                return insets;
            });
        }

        ImageButton btnBack = findViewById(R.id.btnBackBookings);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        tvEmptyBookings = findViewById(R.id.tvEmptyBookings);
        RecyclerView rvBookings = findViewById(R.id.rvBookings);
        rvBookings.setLayoutManager(new LinearLayoutManager(this));

        adapter = new BookingAdapter();
        rvBookings.setAdapter(adapter);

        TabLayout tabBookings = findViewById(R.id.tabBookings);
        tabBookings.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showingUpcoming = tab.getPosition() == 0;
                filterAndSetItems();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        setupDataObservation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        setupDataObservation();
        filterAndSetItems(); // club lưu ở SharedPreferences, cần làm mới khi quay lại màn hình
    }

    private void setupDataObservation() {
        if (observing) return;
        observing = true;
        AppDatabase.databaseWriteExecutor.execute(() -> {
            bookingRepository.ensureLegacyBookingsMigratedSync(this);
            userRepository.getOrCreateUserForSession(this, userId -> {
                if (userId == -1) {
                    observing = false;
                    return;
                }
                bookingRepository.observeMyBookings(userId).observe(this, bookings -> {
                    if (bookings != null) {
                        currentBookingEntities = bookings;
                        filterAndSetItems();
                    }
                });
                joinedMatchRepository.observeAllMatches(userId).observe(this, matches -> {
                    if (matches != null) {
                        currentMatchEntities = matches;
                        filterAndSetItems();
                    }
                });
            });
        });
    }

    private void filterAndSetItems() {
        List<BookingItem> items = new ArrayList<>();
        for (AppDatabase.Booking rec : currentBookingEntities) {
            if (rec == null) continue;
            boolean isCancelled = "CANCELLED".equalsIgnoreCase(rec.status);
            boolean isItemUpcoming = !isCancelled;

            if (isItemUpcoming == showingUpcoming) {
                String dayNumber = "19";
                String monthShort = "NOV";
                if (rec.bookingDate != null) {
                    String[] parts = rec.bookingDate.split(" ");
                    if (parts.length >= 3) {
                        dayNumber = parts[1];
                        monthShort = parts[2].toUpperCase(Locale.ENGLISH);
                    }
                }
                String courtStr = (rec.courtName != null && rec.courtName.contains(" - "))
                        ? rec.courtName.split(" - ")[0]
                        : (rec.courtName != null ? rec.courtName : "Court 2");

                String timeSlotStr = (rec.startTime != null && rec.endTime != null)
                        ? rec.startTime + " - " + rec.endTime
                        : "19:00 - 21:00";
                String timeAndCourt = timeSlotStr + " · " + courtStr;

                String displayId = (rec.legacyBookingId != null && !rec.legacyBookingId.isEmpty())
                        ? rec.legacyBookingId
                        : String.valueOf(rec.bookingId);

                double lat = rec.latitude != null ? rec.latitude : 10.8006;
                double lon = rec.longitude != null ? rec.longitude : 106.6526;
                String title = rec.venueName != null ? rec.venueName : "Sân cầu lông Tân Bình";

                items.add(new BookingItem(
                        displayId,
                        title,
                        dayNumber,
                        monthShort,
                        timeAndCourt,
                        rec.status,
                        isItemUpcoming,
                        lat,
                        lon
                ));
            }
        }

        for (AppDatabase.JoinedMatch jm : currentMatchEntities) {
            if (jm == null) continue;
            boolean isLeft = "LEFT".equalsIgnoreCase(jm.status);
            boolean isItemUpcoming = !isLeft;
            if (isItemUpcoming != showingUpcoming) continue;

            String dayLabel = "--";
            String timePart = jm.time != null ? jm.time : "";
            if (timePart.contains(" - ")) {
                String[] parts = timePart.split(" - ", 2);
                dayLabel = parts[0];
                timePart = parts[1];
            }
            String where = jm.location != null ? jm.location : "";
            String timeAndPlace = where.isEmpty() ? timePart : timePart + " · " + where;
            String matchKey = jm.matchId != null ? jm.matchId : String.valueOf(jm.legacyId);

            items.add(new BookingItem(
                    "match:" + matchKey,
                    jm.title != null ? jm.title : "Match",
                    dayLabel,
                    "MATCH",
                    timeAndPlace,
                    isLeft ? "LEFT" : "JOINED",
                    isItemUpcoming,
                    jm.latitude,
                    jm.longitude
            ));
        }

        Set<String> leftClubIds = ClubManager.getLeftClubIds(this);
        for (Club club : Club.sampleClubs()) {
            boolean joined = ClubManager.isJoined(this, club.getId());
            boolean left = !joined && leftClubIds.contains(club.getId());
            if (!joined && !left) continue;
            if (joined != showingUpcoming) continue;

            items.add(new BookingItem(
                    "club:" + club.getId(),
                    club.getName(),
                    "--",
                    "CLUB",
                    club.getAddress() != null ? club.getAddress() : "",
                    joined ? "JOINED" : "LEFT",
                    joined,
                    club.getLatitude(),
                    club.getLongitude()
            ));
        }

        adapter.setItems(items);
        tvEmptyBookings.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }
}


