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

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MyBookingsActivity extends BaseActivity {

    public static final String STATUS_COMPLETED = "COMPLETED";

    private static final long MATCH_DURATION_MILLIS = 2L * 60L * 60L * 1000L;

    private BookingAdapter adapter;
    private TextView tvEmptyBookings;
    private boolean showingUpcoming = true;

    private BookingRepository bookingRepository;
    private UserRepository userRepository;
    private JoinedMatchRepository joinedMatchRepository;
    private List<AppDatabase.Booking> currentBookingEntities = new ArrayList<>();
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
        filterAndSetItems();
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
        long now = System.currentTimeMillis();

        for (AppDatabase.Booking rec : currentBookingEntities) {
            if (rec == null) continue;

            boolean isCancelled = "CANCELLED".equalsIgnoreCase(rec.status);
            boolean isCompleted = !isCancelled && hasBookingFinished(rec, now);
            boolean isItemUpcoming = !isCancelled && !isCompleted;
            if (isItemUpcoming != showingUpcoming) continue;

            Date parsedDate = parseBookingDate(rec.bookingDate);

            String dayNumber = "--";
            String monthShort = "";
            if (parsedDate != null) {
                Calendar cal = Calendar.getInstance();
                cal.setTime(parsedDate);
                dayNumber = String.valueOf(cal.get(Calendar.DAY_OF_MONTH));
                monthShort = new SimpleDateFormat("MMM", Locale.ENGLISH)
                        .format(parsedDate).toUpperCase(Locale.ENGLISH);
            } else if (rec.bookingDate != null) {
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
            String timeAndCourt = timeSlotStr + " \u00B7 " + courtStr;

            String displayId = (rec.legacyBookingId != null && !rec.legacyBookingId.isEmpty())
                    ? rec.legacyBookingId
                    : String.valueOf(rec.bookingId);

            double lat = rec.latitude != null ? rec.latitude : 10.8006;
            double lon = rec.longitude != null ? rec.longitude : 106.6526;
            String title = rec.venueName != null
                    ? rec.venueName
                    : "S\u00E2n c\u1EA7u l\u00F4ng T\u00E2n B\u00ECnh";

            items.add(new BookingItem(
                    displayId,
                    title,
                    dayNumber,
                    monthShort,
                    timeAndCourt,
                    isCompleted ? STATUS_COMPLETED : rec.status,
                    isItemUpcoming,
                    lat,
                    lon
            ));
        }

        for (AppDatabase.JoinedMatch jm : currentMatchEntities) {
            if (jm == null) continue;

            boolean isLeft = "LEFT".equalsIgnoreCase(jm.status);
            boolean isCompleted = !isLeft && hasMatchFinished(jm, now);
            boolean isItemUpcoming = !isLeft && !isCompleted;
            if (isItemUpcoming != showingUpcoming) continue;

            String dayLabel = "--";
            String monthLabel = "MATCH";
            String timePart = jm.time != null ? jm.time : "";
            if (jm.startMillis > 0) {
                Date startDate = new Date(jm.startMillis);
                dayLabel = new SimpleDateFormat("dd", Locale.ENGLISH).format(startDate);
                monthLabel = new SimpleDateFormat("MMM", Locale.ENGLISH)
                        .format(startDate).toUpperCase(Locale.ENGLISH);
            } else if (timePart.contains(" - ")) {
                String[] parts = timePart.split(" - ", 2);
                dayLabel = parts[0];
                timePart = parts[1];
            }
            String where = jm.location != null ? jm.location : "";
            String timeAndPlace = where.isEmpty() ? timePart : timePart + " \u00B7 " + where;
            String matchKey = jm.matchId != null ? jm.matchId : String.valueOf(jm.legacyId);

            String displayStatus;
            if (isLeft) {
                displayStatus = "CANCELLED";
            } else if (isCompleted) {
                displayStatus = STATUS_COMPLETED;
            } else {
                displayStatus = "JOINED";
            }

            items.add(new BookingItem(
                    "match:" + matchKey,
                    jm.title != null ? jm.title : "Match",
                    dayLabel,
                    monthLabel,
                    timeAndPlace,
                    displayStatus,
                    isItemUpcoming,
                    jm.latitude,
                    jm.longitude
            ));
        }

        // Danh sách CLB đã tham gia / đã rời (xóa khối này nếu chỉ muốn hiện đặt sân và trận đấu)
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

    private boolean hasBookingFinished(AppDatabase.Booking rec, long nowMillis) {
        Date date = parseBookingDate(rec.bookingDate);
        if (date == null) return false;

        Calendar cal = Calendar.getInstance();
        cal.setTime(date);

        int hour = 23;
        int minute = 59;
        if (rec.endTime != null) {
            int[] hm = parseHourMinute(rec.endTime);
            if (hm != null) {
                hour = hm[0];
                minute = hm[1];
            }
        }

        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        return cal.getTimeInMillis() < nowMillis;
    }

    private boolean hasMatchFinished(AppDatabase.JoinedMatch jm, long nowMillis) {
        if (jm.startMillis > 0) {
            return jm.startMillis + MATCH_DURATION_MILLIS < nowMillis;
        }

        if (jm.time == null || !jm.time.contains(" - ")) return false;

        String[] parts = jm.time.split(" - ", 2);
        String label = parts[0].trim().toLowerCase(Locale.ROOT);
        int[] hm = parseHourMinute(parts[1]);
        if (hm == null) return false;

        Calendar cal = Calendar.getInstance();
        if (label.equals("today") || label.equals("h\u00F4m nay")) {
            cal.setTimeInMillis(jm.joinedAt);
        }

        int dayOffset = resolveDayOffset(label, cal.get(Calendar.DAY_OF_WEEK));
        if (dayOffset < 0) return false;

        cal.add(Calendar.DAY_OF_YEAR, dayOffset);
        cal.set(Calendar.HOUR_OF_DAY, hm[0]);
        cal.set(Calendar.MINUTE, hm[1]);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        return cal.getTimeInMillis() + MATCH_DURATION_MILLIS < nowMillis;
    }

    private int resolveDayOffset(String label, int baseDayOfWeek) {
        if (label.equals("today") || label.equals("h\u00F4m nay")) return 0;
        if (label.equals("tomorrow") || label.equals("ng\u00E0y mai")) return 1;

        int target = -1;
        if (label.startsWith("mon") || label.equals("th\u1EE9 2") || label.equals("th\u1EE9 hai")) {
            target = Calendar.MONDAY;
        } else if (label.startsWith("tue") || label.equals("th\u1EE9 3") || label.equals("th\u1EE9 ba")) {
            target = Calendar.TUESDAY;
        } else if (label.startsWith("wed") || label.equals("th\u1EE9 4") || label.equals("th\u1EE9 t\u01B0")) {
            target = Calendar.WEDNESDAY;
        } else if (label.startsWith("thu") || label.equals("th\u1EE9 5") || label.equals("th\u1EE9 n\u0103m")) {
            target = Calendar.THURSDAY;
        } else if (label.startsWith("fri") || label.equals("th\u1EE9 6") || label.equals("th\u1EE9 s\u00E1u")) {
            target = Calendar.FRIDAY;
        } else if (label.startsWith("sat") || label.equals("th\u1EE9 7") || label.equals("th\u1EE9 b\u1EA3y")) {
            target = Calendar.SATURDAY;
        } else if (label.startsWith("sun") || label.equals("ch\u1EE7 nh\u1EADt") || label.equals("cn")) {
            target = Calendar.SUNDAY;
        }

        if (target == -1) return -1;
        return (target - baseDayOfWeek + 7) % 7;
    }

    @Nullable
    private int[] parseHourMinute(String text) {
        if (text == null) return null;
        String[] hm = text.trim().split(":");
        if (hm.length < 2) return null;
        try {
            return new int[]{Integer.parseInt(hm[0].trim()), Integer.parseInt(hm[1].trim())};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Nullable
    private Date parseBookingDate(@Nullable String text) {
        if (text == null || text.trim().isEmpty()) return null;

        Locale[] locales = new Locale[]{
                Locale.getDefault(),
                Locale.ENGLISH,
                new Locale("vi", "VN")
        };

        for (Locale locale : locales) {
            try {
                SimpleDateFormat format = new SimpleDateFormat("EEE, dd MMM yyyy", locale);
                format.setLenient(false);
                Date parsed = format.parse(text.trim());
                if (parsed != null) return parsed;
            } catch (ParseException ignored) {
            }
        }
        return null;
    }
}