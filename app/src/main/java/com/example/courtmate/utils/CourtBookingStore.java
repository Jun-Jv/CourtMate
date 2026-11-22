package com.example.courtmate.utils;

import com.example.courtmate.model.BookingRecord;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CourtBookingStore {

    private static final List<BookingRecord> RECORDS = new ArrayList<>();
    private static boolean initialized = false;

    private static void ensureSeeded() {
        if (initialized) return;
        initialized = true;

        RECORDS.add(new BookingRecord(
                "#BK19112402",
                "Sân cầu lông Tân Bình",
                "123 Hoàng Hoa Thám, Tân Bình, TP.HCM",
                "028 3810 2024",
                "Tue, 19 Nov 2024",
                "19:00 - 21:00",
                "Court 2 - Indoor",
                2,
                120000,
                240000,
                "Khoa",
                "+84 90 123 4567",
                "CONFIRMED",
                10.8006,
                106.6526
        ));
    }

    public static BookingRecord createAndSave(String venueName,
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
        ensureSeeded();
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
        return record;
    }

    public static BookingRecord findById(String bookingId) {
        ensureSeeded();
        if (bookingId == null) return null;
        for (BookingRecord item : RECORDS) {
            if (bookingId.equals(item.getBookingId())) {
                return item;
            }
        }
        return RECORDS.isEmpty() ? null : RECORDS.get(0);
    }

    public static List<BookingRecord> getAll() {
        ensureSeeded();
        return new ArrayList<>(RECORDS);
    }

    public static String formatVnd(int amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(Locale.GERMANY);
        return formatter.format(amount) + "đ";
    }
}