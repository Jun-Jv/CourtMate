package com.example.courtmate.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.courtmate.model.AppNotification;
import com.example.courtmate.model.BookingItem;
import com.example.courtmate.model.BookingRecord;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CourtBookingStore {

    private static final String PREF_NAME = "courtmate_bookings_storage";
    private static final String KEY_CURRENT_USER = "current_user_key";
    private static final Gson gson = new Gson();

    private static final List<BookingRecord> RECORDS = new ArrayList<>();
    private static String activeUserKey = "guest_user";

    private static String resolveCurrentUserKey(Context context) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            return user.getUid();
        }
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_CURRENT_USER, "guest_user");
    }

    private static void ensureLoaded(Context context) {
        if (context == null) return;
        String currentKey = resolveCurrentUserKey(context);
        if (!currentKey.equals(activeUserKey) || RECORDS.isEmpty()) {
            activeUserKey = currentKey;
            loadFromDisk(context.getApplicationContext());
        }
    }

    private static void loadFromDisk(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString("bookings_" + activeUserKey, null);
        RECORDS.clear();
        if (json != null && !json.isEmpty()) {
            Type listType = new TypeToken<ArrayList<BookingRecord>>() {}.getType();
            List<BookingRecord> saved = gson.fromJson(json, listType);
            if (saved != null) {
                RECORDS.addAll(saved);
            }
        }
    }

    private static void saveToDisk(Context context) {
        if (context == null) return;
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = gson.toJson(RECORDS);
        prefs.edit().putString("bookings_" + activeUserKey, json).apply();
    }

    public static BookingRecord createAndSave(Context context,
                                              String venueName,
                                              String venueAddress,
                                              String receptionPhone,
                                              String dateLabel,
                                              String timeSlot,
                                              String courtName,
                                              int hours,
                                              int unitPriceVnd,
                                              int totalAmountVnd,
                                              String contactName,
                                              String contactPhone,
                                              double latitude,
                                              double longitude) {
        ensureLoaded(context);
        long suffix = 10000000L + (System.currentTimeMillis() % 89999999L);
        String id = "#BK" + suffix;
        BookingRecord record = new BookingRecord(
                id,
                venueName,
                venueAddress,
                receptionPhone,
                dateLabel,
                timeSlot,
                courtName,
                hours,
                unitPriceVnd,
                totalAmountVnd,
                contactName,
                contactPhone,
                "CONFIRMED",
                latitude,
                longitude
        );
        RECORDS.add(0, record);
        saveToDisk(context);

        NotificationStore.addAndNotify(
                context,
                "Booking confirmed at " + venueName + " (" + dateLabel + ", " + timeSlot + ")",
                AppNotification.CATEGORY_MATCHES,
                AppNotification.TYPE_BOOKING_CONFIRMED
        );

        return record;
    }

    public static BookingRecord addJoinedMatch(Context context, String matchTitle, String matchTime, String matchLocation) {
        ensureLoaded(context);
        String safeVenue = (matchLocation != null && !matchLocation.trim().isEmpty())
                ? matchLocation.trim()
                : ((matchTitle != null && !matchTitle.trim().isEmpty()) ? matchTitle.trim() : "CourtMate Match");
        String safeTime = (matchTime != null && !matchTime.trim().isEmpty())
                ? matchTime.trim()
                : "19:00 - 21:00";

        long suffix = 10000000L + (System.currentTimeMillis() % 89999999L);
        String id = "#JN" + suffix;

        BookingRecord record = new BookingRecord(
                id,
                safeVenue,
                "TP. Hồ Chí Minh",
                "028 3810 2024",
                "Tue, 19 Nov 2024",
                safeTime,
                "Match Session",
                2,
                0,
                0,
                "Player",
                "",
                "CONFIRMED",
                10.8006,
                106.6526
        );
        RECORDS.add(0, record);
        saveToDisk(context);

        String displayTitle = (matchTitle != null && !matchTitle.trim().isEmpty()) ? matchTitle.trim() : safeVenue;
        NotificationStore.addAndNotify(
                context,
                "You joined match \"" + displayTitle + "\" (" + safeTime + ")",
                AppNotification.CATEGORY_MATCHES,
                AppNotification.TYPE_MATCH_JOINED
        );

        return record;
    }

    public static BookingRecord findById(Context context, String bookingId) {
        ensureLoaded(context);
        if (bookingId == null) return null;
        for (BookingRecord item : RECORDS) {
            if (bookingId.equals(item.getBookingId())) {
                return item;
            }
        }
        return null;
    }

    public static void cancelBooking(Context context, String bookingId) {
        ensureLoaded(context);
        if (bookingId == null) return;
        for (int i = 0; i < RECORDS.size(); i++) {
            BookingRecord old = RECORDS.get(i);
            if (bookingId.equals(old.getBookingId())) {
                BookingRecord cancelledRecord = new BookingRecord(
                        old.getBookingId(),
                        old.getVenueName(),
                        old.getVenueAddress(),
                        old.getReceptionPhone(),
                        old.getDateLabel(),
                        old.getTimeSlot(),
                        old.getCourtName(),
                        old.getHours(),
                        old.getUnitPriceVnd(),
                        old.getTotalAmountVnd(),
                        old.getContactName(),
                        old.getContactPhone(),
                        "CANCELLED",
                        old.getLatitude(),
                        old.getLongitude()
                );
                RECORDS.set(i, cancelledRecord);
                saveToDisk(context);

                NotificationStore.addAndNotify(
                        context,
                        "Booking " + old.getBookingId() + " at " + old.getVenueName() + " has been cancelled",
                        AppNotification.CATEGORY_MATCHES,
                        AppNotification.TYPE_CANCELLED
                );
                break;
            }
        }
    }

    public static List<BookingItem> getItemsByTab(Context context, boolean upcoming) {
        ensureLoaded(context);
        List<BookingItem> result = new ArrayList<>();
        for (BookingRecord rec : RECORDS) {
            boolean isCancelled = "CANCELLED".equalsIgnoreCase(rec.getStatus());
            boolean isItemUpcoming = !isCancelled;

            if (isItemUpcoming == upcoming) {
                String dayNumber = "19";
                String monthShort = "NOV";
                if (rec.getDateLabel() != null) {
                    String[] parts = rec.getDateLabel().split(" ");
                    if (parts.length >= 3) {
                        dayNumber = parts[1];
                        monthShort = parts[2].toUpperCase(Locale.ENGLISH);
                    }
                }
                String shortCourt = (rec.getCourtName() != null && rec.getCourtName().contains(" - "))
                        ? rec.getCourtName().split(" - ")[0]
                        : (rec.getCourtName() != null ? rec.getCourtName() : "");
                String timeAndCourt = (rec.getTimeSlot() != null ? rec.getTimeSlot() : "") + " · " + shortCourt;

                result.add(new BookingItem(
                        rec.getBookingId(),
                        rec.getVenueName(),
                        dayNumber,
                        monthShort,
                        timeAndCourt,
                        rec.getStatus(),
                        isItemUpcoming,
                        rec.getLatitude(),
                        rec.getLongitude()
                ));
            }
        }
        return result;
    }

    public static int getJoinedMatchesCount(Context context) {
        ensureLoaded(context);
        int count = 0;
        for (BookingRecord rec : RECORDS) {
            boolean isCancelled = "CANCELLED".equalsIgnoreCase(rec.getStatus());
            if (!isCancelled) {
                count++;
            }
        }
        return count;
    }

    public static List<BookingRecord> getAll(Context context) {
        ensureLoaded(context);
        return new ArrayList<>(RECORDS);
    }

    public static String formatVnd(int amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(Locale.GERMANY);
        return formatter.format(amount) + "đ";
    }
}