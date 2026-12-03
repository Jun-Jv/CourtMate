package com.example.courtmate.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.courtmate.R;
import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.model.BookingRecord;
import com.example.courtmate.model.Match;
import com.example.courtmate.utils.CourtBookingStore;
import com.example.courtmate.utils.NotificationStore;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class JoinedMatchRepository {

    private final AppDatabase db;
    private final UserRepository userRepository;
    private final Handler mainHandler;

    public interface Callback<T> {
        void onResult(T result);
    }

    public JoinedMatchRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.userRepository = new UserRepository(context);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public LiveData<List<AppDatabase.JoinedMatch>> observeAllMatches(int userId) {
        return db.joinedMatchDao().observeAllMatches(userId);
    }

    public void joinMatch(Context context, Match match, String title, String time,
                          String location, Callback<Boolean> callback) {
        if (match == null || match.getId() == null || match.getId().trim().isEmpty()) {
            if (callback != null) callback.onResult(false);
            return;
        }

        final String matchId = match.getId().trim();
        final String safeTitle = (match.getTitle() != null && !match.getTitle().trim().isEmpty()) ? match.getTitle().trim() : title;
        final String safeTime = (match.getTime() != null && !match.getTime().trim().isEmpty()) ? match.getTime().trim() : time;
        final String safeLocation = (match.getLocation() != null && !match.getLocation().trim().isEmpty()) ? match.getLocation().trim() : location;
        final double lat = match.getLatitude();
        final double lon = match.getLongitude();
        final long startMillis = match.getStartMillis();

        userRepository.getOrCreateUserForSession(context, userId ->

        {
            if (userId == -1) {
                if (callback != null) callback.onResult(false);
                return;
            }
            AppDatabase.databaseWriteExecutor.execute(() -> {
                boolean success = false;
                try {
                    db.runInTransaction(() -> {
                        long now = System.currentTimeMillis();
                        int updated = db.joinedMatchDao().updateJoinedStatus(userId, matchId, now);
                        if (updated > 0) {
                            db.joinedMatchDao().refreshMatchInfo(userId, matchId, safeTime, startMillis);
                        }
                        if (updated == 0) {
                            AppDatabase.JoinedMatch jm = new AppDatabase.JoinedMatch();
                            jm.userId = userId;
                            jm.matchId = matchId;
                            jm.title = safeTitle;
                            jm.time = safeTime;
                            jm.location = safeLocation;
                            jm.latitude = lat;
                            jm.longitude = lon;
                            jm.startMillis = startMillis;
                            jm.status = "JOINED";
                            jm.joinedAt = now;
                            long insertedId = db.joinedMatchDao().insert(jm);
                            if (insertedId == -1L) {
                                int fallbackUpdated = db.joinedMatchDao().updateJoinedStatus(userId, matchId, now);
                                if (fallbackUpdated == 0) {
                                    throw new IllegalStateException("Failed to insert or update joined status for match: " + matchId);
                                }
                            }
                        }
                    });
                    AppDatabase.JoinedMatch confirmed = db.joinedMatchDao().getByMatchId(userId, matchId);
                    success = (confirmed != null && "JOINED".equalsIgnoreCase(confirmed.status));
                } catch (Exception e) {
                    e.printStackTrace();
                }
                final boolean res = success;
                mainHandler.post(() -> {
                    if (res) {
                        NotificationStore.addAndNotify(
                                context,
                                context.getString(R.string.notification_joined_match, safeTitle, safeTime),
                                AppNotification.CATEGORY_MATCHES,
                                AppNotification.TYPE_BOOKING_CONFIRMED
                        );
                    }
                    if (callback != null) callback.onResult(res);
                });
            });
        });
    }

    public void leaveMatch(Context context, String matchId, Callback<Boolean> callback) {
        if (matchId == null || matchId.trim().isEmpty()) {
            if (callback != null) callback.onResult(false);
            return;
        }
        final String safeMatchId = matchId.trim();
        userRepository.getOrCreateUserForSession(context, userId -> {
            if (userId == -1) {
                if (callback != null) callback.onResult(false);
                return;
            }
            AppDatabase.databaseWriteExecutor.execute(() -> {
                boolean success = false;
                try {
                    db.runInTransaction(() -> {
                        int leftRows = db.joinedMatchDao().leaveMatch(userId, safeMatchId);
                        if (leftRows == 0) {
                            throw new IllegalStateException("No active joined match record found to leave");
                        }
                    });
                    success = true;
                } catch (Exception e) {
                    e.printStackTrace();
                }
                final boolean res = success;
                mainHandler.post(() -> {
                    if (callback != null) callback.onResult(res);
                });
            });
        });
    }

    public void isJoined(Context context, String matchId, Callback<Boolean> callback) {
        if (matchId == null || matchId.trim().isEmpty()) {
            if (callback != null) callback.onResult(false);
            return;
        }
        final String safeMatchId = matchId.trim();
        userRepository.getOrCreateUserForSession(context, userId -> {
            if (userId == -1) {
                if (callback != null) callback.onResult(false);
                return;
            }
            AppDatabase.databaseWriteExecutor.execute(() -> {
                AppDatabase.JoinedMatch existing = db.joinedMatchDao().getByMatchId(userId, safeMatchId);
                boolean joined = existing != null && "JOINED".equalsIgnoreCase(existing.status);
                mainHandler.post(() -> callback.onResult(joined));
            });
        });
    }

    public void countJoinedMatches(Context context, Callback<Integer> callback) {
        userRepository.getOrCreateUserForSession(context, userId -> {
            if (userId == -1) {
                if (callback != null) callback.onResult(0);
                return;
            }
            AppDatabase.databaseWriteExecutor.execute(() -> {
                ensureLegacyJoinedMatchesMigratedSync(context, userId);
                int count = db.joinedMatchDao().countJoinedMatches(userId);
                mainHandler.post(() -> callback.onResult(count));
            });
        });
    }

    public void getActiveJoinedMatchIdsForUser(Context context, Callback<Set<String>> callback) {
        userRepository.getOrCreateUserForSession(context, userId -> {
            if (userId == -1) {
                if (callback != null) callback.onResult(new HashSet<>());
                return;
            }
            AppDatabase.databaseWriteExecutor.execute(() -> {
                ensureLegacyJoinedMatchesMigratedSync(context, userId);
                List<AppDatabase.JoinedMatch> list = db.joinedMatchDao().getJoinedMatchesSync(userId);
                Set<String> matchIds = new HashSet<>();
                for (AppDatabase.JoinedMatch jm : list) {
                    if (jm.matchId != null) {
                        matchIds.add(jm.matchId);
                    }
                }
                mainHandler.post(() -> callback.onResult(matchIds));
            });
        });
    }

    private void ensureLegacyJoinedMatchesMigratedSync(Context context, int currentUserId) {
        SharedPreferences migrationPrefs = context.getSharedPreferences("courtmate_migration_prefs", Context.MODE_PRIVATE);
        FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();

        if (fbUser != null) {
            String uid = fbUser.getUid();
            String prefKey = "jn_migrated_fb_" + uid;
            if (migrationPrefs.getBoolean(prefKey, false)) {
                return;
            }

            try {
                db.runInTransaction(() -> {
                    List<BookingRecord> legacyRecords = CourtBookingStore.getAll(context);
                    for (BookingRecord rec : legacyRecords) {
                        if (rec.getBookingId() != null && rec.getBookingId().startsWith("#JN")) {
                            AppDatabase.JoinedMatch existing = db.joinedMatchDao().getByLegacyId(rec.getBookingId(), currentUserId);
                            if (existing == null) {
                                AppDatabase.JoinedMatch jm = new AppDatabase.JoinedMatch();
                                jm.userId = currentUserId;
                                jm.legacyId = rec.getBookingId();
                                jm.title = rec.getVenueName();
                                jm.time = rec.getTimeSlot();
                                jm.location = rec.getVenueAddress();
                                jm.latitude = rec.getLatitude();
                                jm.longitude = rec.getLongitude();
                                jm.status = "CANCELLED".equalsIgnoreCase(rec.getStatus()) ? "LEFT" : "JOINED";
                                db.joinedMatchDao().insert(jm);
                            }
                        }
                    }
                });
                migrationPrefs.edit().putBoolean(prefKey, true).apply();
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            String prefKey = "legacy_guest_jn_migrated_v1";
            if (migrationPrefs.getBoolean(prefKey, false)) {
                return;
            }

            int legacyGuestUserId = userRepository.getOrCreateLegacyGuestUserSync();
            if (legacyGuestUserId == -1) {
                return;
            }

            try {
                db.runInTransaction(() -> {
                    List<BookingRecord> legacyRecords = CourtBookingStore.getAll(context);
                    for (BookingRecord rec : legacyRecords) {
                        if (rec.getBookingId() != null && rec.getBookingId().startsWith("#JN")) {
                            AppDatabase.JoinedMatch existing = db.joinedMatchDao().getByLegacyId(rec.getBookingId(), legacyGuestUserId);
                            if (existing == null) {
                                AppDatabase.JoinedMatch jm = new AppDatabase.JoinedMatch();
                                jm.userId = legacyGuestUserId;
                                jm.legacyId = rec.getBookingId();
                                jm.title = rec.getVenueName();
                                jm.time = rec.getTimeSlot();
                                jm.location = rec.getVenueAddress();
                                jm.latitude = rec.getLatitude();
                                jm.longitude = rec.getLongitude();
                                jm.status = "CANCELLED".equalsIgnoreCase(rec.getStatus()) ? "LEFT" : "JOINED";
                                db.joinedMatchDao().insert(jm);
                            }
                        }
                    }
                });
                migrationPrefs.edit().putBoolean(prefKey, true).apply();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}