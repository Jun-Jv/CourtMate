package com.example.courtmate.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.model.BookingRecord;
import com.example.courtmate.sync.SyncWorker;
import com.example.courtmate.utils.NotificationStore;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class BookingRepository {

    private final AppDatabase db;
    private final Handler mainHandler;

    public interface Callback<T> {
        void onResult(T result);
    }

    public interface BookingCallback {
        void onSuccess(int bookingId);

        void onError(String errorMessage);
    }

    public BookingRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void ensureLegacyBookingsMigratedSync(Context context) {
        if (context == null) return;
        String prefKey = "legacy_guest_bk_migrated_v1";

        AppDatabase.MigrationMarker marker = db.migrationMarkerDao().getByKey(prefKey);
        if (marker != null) {
            return;
        }

        SharedPreferences migrationPrefs = context.getApplicationContext().getSharedPreferences("courtmate_migration_prefs", Context.MODE_PRIVATE);
        if (migrationPrefs.getBoolean(prefKey, false)) {
            return;
        }

        UserRepository userRepository = new UserRepository(context);
        int legacyGuestUserId = userRepository.getOrCreateLegacyGuestUserSync();
        if (legacyGuestUserId == -1) {
            return;
        }

        SharedPreferences bookingStoragePrefs = context.getApplicationContext().getSharedPreferences("courtmate_bookings_storage", Context.MODE_PRIVATE);
        String json = bookingStoragePrefs.getString("bookings_guest_user", null);

        if (json == null || json.trim().isEmpty()) {
            db.runInTransaction(() -> db.migrationMarkerDao().insert(new AppDatabase.MigrationMarker(prefKey, System.currentTimeMillis())));
            migrationPrefs.edit().putBoolean(prefKey, true).apply();
            return;
        }

        List<BookingRecord> legacyRecords = null;
        try {
            Type listType = new TypeToken<ArrayList<BookingRecord>>() {
            }.getType();
            legacyRecords = new Gson().fromJson(json, listType);
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }

        if (legacyRecords == null || legacyRecords.isEmpty()) {
            db.runInTransaction(() -> db.migrationMarkerDao().insert(new AppDatabase.MigrationMarker(prefKey, System.currentTimeMillis())));
            migrationPrefs.edit().putBoolean(prefKey, true).apply();
            return;
        }

        try {
            final List<BookingRecord> recordsToImport = legacyRecords;
            final boolean[] allValid = new boolean[]{true};

            db.runInTransaction(() -> {
                for (BookingRecord rec : recordsToImport) {
                    if (rec == null || rec.getBookingId() == null || !rec.getBookingId().startsWith("#BK")) {
                        allValid[0] = false;
                        continue;
                    }

                    AppDatabase.Booking existing = db.bookingDao().getByLegacyId(rec.getBookingId(), legacyGuestUserId);
                    if (existing == null) {
                        AppDatabase.Booking b = new AppDatabase.Booking();
                        b.legacyBookingId = rec.getBookingId();
                        b.userId = legacyGuestUserId;
                        b.sanId = null;
                        b.venueName = rec.getVenueName();
                        b.venueAddress = rec.getVenueAddress();
                        b.receptionPhone = rec.getReceptionPhone();
                        b.bookingDate = rec.getDateLabel();
                        b.startTime = (rec.getTimeSlot() != null && rec.getTimeSlot().contains(" - "))
                                ? rec.getTimeSlot().split(" - ")[0]
                                : "19:00";
                        b.endTime = (rec.getTimeSlot() != null && rec.getTimeSlot().contains(" - "))
                                ? rec.getTimeSlot().split(" - ")[1]
                                : "21:00";
                        b.courtName = rec.getCourtName();
                        b.hours = rec.getHours() > 0 ? rec.getHours() : 1;
                        b.totalPrice = rec.getTotalAmountVnd();
                        b.unitPriceVnd = rec.getUnitPriceVnd();
                        b.pricePerPerson = roundUpPerPersonVnd(b.totalPrice, 10);
                        b.contactName = rec.getContactName();
                        b.contactPhone = rec.getContactPhone();
                        b.status = (rec.getStatus() != null && !rec.getStatus().isEmpty()) ? rec.getStatus() : "CONFIRMED";
                        b.latitude = rec.getLatitude();
                        b.longitude = rec.getLongitude();
                        b.createdAt = System.currentTimeMillis();
                        b.inviteCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

                        int newBookingId = (int) db.bookingDao().insert(b);
                        db.participantDao().insert(new AppDatabase.BookingParticipant(newBookingId, legacyGuestUserId));
                    }
                }

                if (allValid[0]) {
                    db.migrationMarkerDao().insert(new AppDatabase.MigrationMarker(prefKey, System.currentTimeMillis()));
                }
            });

            if (allValid[0]) {
                migrationPrefs.edit().putBoolean(prefKey, true).apply();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void createDirectCourtBooking(Context context, int userId, String venueName, String venueAddress,
                                         String receptionPhone, String dateLabel, String timeSlot,
                                         String courtName, int hours, long unitPrice, long totalAmount,
                                         String contactName, String contactPhone, double lat, double lon,
                                         BookingCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                long suffix = 10000000L + (System.currentTimeMillis() % 89999999L);
                String legacyId = "#BK" + suffix;

                int bookingId = db.runInTransaction(() -> {
                    AppDatabase.Booking b = new AppDatabase.Booking();
                    b.legacyBookingId = legacyId;
                    b.userId = userId;
                    b.sanId = null;
                    b.venueName = (venueName != null && !venueName.trim().isEmpty()) ? venueName.trim() : "Sân cầu lông Tân Bình";
                    b.venueAddress = (venueAddress != null) ? venueAddress : "";
                    b.receptionPhone = (receptionPhone != null) ? receptionPhone : "028 3810 2024";
                    b.bookingDate = (dateLabel != null) ? dateLabel
                            : new SimpleDateFormat("EEE, dd MMM yyyy", Locale.ENGLISH).format(new Date());
                    b.startTime = (timeSlot != null && timeSlot.contains(" - ")) ? timeSlot.split(" - ")[0] : "19:00";
                    b.endTime = (timeSlot != null && timeSlot.contains(" - ")) ? timeSlot.split(" - ")[1] : "21:00";
                    b.courtName = (courtName != null) ? courtName : "Court 2";
                    b.hours = hours > 0 ? hours : 1;
                    b.totalPrice = totalAmount;
                    b.unitPriceVnd = unitPrice;
                    b.pricePerPerson = roundUpPerPersonVnd(b.totalPrice, 10);
                    b.contactName = (contactName != null) ? contactName : "User";
                    b.contactPhone = (contactPhone != null) ? contactPhone : "";
                    b.status = "CONFIRMED";
                    b.latitude = lat;
                    b.longitude = lon;
                    b.createdAt = System.currentTimeMillis();
                    b.inviteCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

                    int newBookingId = (int) db.bookingDao().insert(b);
                    db.participantDao().insert(new AppDatabase.BookingParticipant(newBookingId, userId));
                    return newBookingId;
                });

                NotificationStore.addAndNotify(
                        context,
                        "Booking confirmed at " + venueName + " (" + dateLabel + ", " + timeSlot + ")",
                        AppNotification.CATEGORY_MATCHES,
                        AppNotification.TYPE_BOOKING_CONFIRMED
                );

                SyncWorker.enqueueSyncWork(context);
                mainHandler.post(() -> callback.onSuccess(bookingId));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    public void createBooking(Context context, int userId, AppDatabase.SanField field,
                              AppDatabase.TimeSlot slot, String date, BookingCallback callback) {
        List<AppDatabase.TimeSlot> slots = new ArrayList<>();
        if (slot != null) {
            slots.add(slot);
        }
        createBookingWithSlots(context, userId, field, slots, date, callback);
    }

    public void createBookingWithSlots(Context context, int userId, AppDatabase.SanField field,
                                       List<AppDatabase.TimeSlot> slots, String date, BookingCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                int bookingId = db.runInTransaction(() -> {
                    if (field == null) {
                        throw new IllegalArgumentException("Venue field cannot be null");
                    }
                    if (slots == null || slots.isEmpty()) {
                        throw new IllegalArgumentException("At least one time slot is required");
                    }

                    if (field.maxPlayers <= 0) {
                        throw new IllegalArgumentException("Venue maxPlayers must be > 0");
                    }
                    List<AppDatabase.SlotUsage> usage = db.bookingDao().getSlotUsage(field.sanId, date);
                    for (AppDatabase.TimeSlot s : slots) {
                        for (AppDatabase.SlotUsage u : usage) {
                            if (u.slotId == s.slotId) {
                                throw new IllegalStateException("Khung giờ " + s.startTime + " đã có người đặt");
                            }
                        }
                    }

                    long total = 0;
                    for (AppDatabase.TimeSlot s : slots) {
                        total += (s.price != null) ? s.price : field.price;
                    }

                    long perPerson = roundUpPerPersonVnd(total, field.maxPlayers);

                    AppDatabase.Booking b = new AppDatabase.Booking();
                    b.userId = userId;
                    b.sanId = field.sanId;
                    b.bookingDate = date;
                    b.startTime = slots.get(0).startTime;
                    b.endTime = slots.get(slots.size() - 1).endTime;
                    b.venueName = field.name;
                    b.venueAddress = field.address;
                    b.hours = Math.max(1, slots.size());
                    b.totalPrice = total;
                    b.unitPriceVnd = (slots.get(0).price != null) ? slots.get(0).price : field.price;
                    b.pricePerPerson = perPerson;
                    b.status = "CONFIRMED";
                    b.syncStatus = "PENDING_SYNC";
                    b.chatRoomSyncStatus = "PENDING_SYNC";
                    b.inviteCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

                    int newBookingId = (int) db.bookingDao().insert(b);

                    for (int i = 0; i < slots.size(); i++) {
                        db.bookingSlotDao().insert(new AppDatabase.BookingSlot(newBookingId, slots.get(i).slotId, i));
                    }

                    db.participantDao().insert(new AppDatabase.BookingParticipant(newBookingId, userId));
                    return newBookingId;
                });

                SyncWorker.enqueueSyncWork(context);
                mainHandler.post(() -> callback.onSuccess(bookingId));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    public LiveData<List<AppDatabase.Booking>> observeMyBookings(int userId) {
        return db.bookingDao().observeMyBookings(userId);
    }

    public void getBookingById(int bookingId, Callback<AppDatabase.Booking> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase.Booking booking = db.bookingDao().getById(bookingId);
            mainHandler.post(() -> callback.onResult(booking));
        });
    }

    public void getBookingById(int bookingId, int userId, Callback<AppDatabase.Booking> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase.Booking booking = db.bookingDao().getByIdAndUserId(bookingId, userId);
            mainHandler.post(() -> callback.onResult(booking));
        });
    }

    public void getBookingByLegacyId(String legacyId, int userId, Callback<AppDatabase.Booking> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase.Booking booking = db.bookingDao().getByLegacyId(legacyId, userId);
            mainHandler.post(() -> callback.onResult(booking));
        });
    }

    public void getBookingByAnyId(Context context, String idOrCode, int userId, Callback<AppDatabase.Booking> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            if (context != null) {
                ensureLegacyBookingsMigratedSync(context);
            }
            AppDatabase.Booking booking = null;
            if (idOrCode != null) {
                try {
                    int id = Integer.parseInt(idOrCode);
                    booking = db.bookingDao().getByIdAndUserId(id, userId);
                } catch (NumberFormatException ignored) {
                }

                if (booking == null) {
                    booking = db.bookingDao().getByLegacyId(idOrCode, userId);
                }
                if (booking == null) {
                    booking = db.bookingDao().getByInviteCodeAndUserId(idOrCode, userId);
                }
            }
            final AppDatabase.Booking result = booking;
            mainHandler.post(() -> callback.onResult(result));
        });
    }

    public void getBookingByAnyId(String idOrCode, int userId, Callback<AppDatabase.Booking> callback) {
        getBookingByAnyId(null, idOrCode, userId, callback);
    }

    public void getSlotIdsForBooking(int bookingId, Callback<List<Integer>> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Integer> slotIds = db.bookingSlotDao().getSlotIdsForBooking(bookingId);
            mainHandler.post(() -> callback.onResult(slotIds));
        });
    }

    public void cancelBooking(int bookingId, Callback<Boolean> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            db.bookingDao().cancel(bookingId, System.currentTimeMillis());
            mainHandler.post(() -> callback.onResult(true));
        });
    }

    public void cancelBooking(int bookingId, int userId, Callback<Boolean> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            boolean success = db.runInTransaction(() -> {
                int rowsUpdated = db.bookingDao().cancelForUser(bookingId, userId, System.currentTimeMillis());
                if (rowsUpdated > 0) {
                    db.participantDao().refundAll(bookingId);
                    return true;
                }
                return false;
            });
            mainHandler.post(() -> callback.onResult(success));
        });
    }

    private static long roundUpPerPersonVnd(long totalAmountVnd, int participantCount) {
        if (totalAmountVnd <= 0) {
            return 0L;
        }
        long count = Math.max(1, participantCount);
        long share = totalAmountVnd / count;
        if (totalAmountVnd % count != 0) {
            share++;
        }
        long roundedThousands = share / 1_000L;
        if (share % 1_000L != 0) {
            roundedThousands++;
        }
        return roundedThousands * 1_000L;
    }
}
