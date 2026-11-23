package com.example.courtmate.utils;

import com.example.courtmate.model.BookingItem;

import java.util.ArrayList;
import java.util.List;

public class BookingStore {

    private static final List<BookingItem> ITEMS = new ArrayList<>();
    private static boolean initialized = false;

    private static void ensureSeeded() {
        if (initialized) return;
        initialized = true;

        ITEMS.add(new BookingItem(
                "bk_1",
                "Sân cầu lông Tân Bình",
                "19",
                "NOV",
                "19:00 - 21:00 · Court 2",
                "CONFIRMED",
                true,
                10.8006,
                106.6526
        ));
        ITEMS.add(new BookingItem(
                "bk_2",
                "Sân Pickleball Thảo Điền",
                "22",
                "NOV",
                "06:30 - 08:00 · Court 1",
                "PENDING",
                true,
                10.8035,
                106.7347
        ));
        ITEMS.add(new BookingItem(
                "bk_3",
                "Sân bóng đá mini Phú Nhuận",
                "29",
                "NOV",
                "17:00 - 18:30 · Field A",
                "CONFIRMED",
                true,
                10.7992,
                106.6803
        ));
        ITEMS.add(new BookingItem(
                "bk_4",
                "Sân cầu lông Tân Bình",
                "10",
                "NOV",
                "18:00 - 19:30 · Court 4",
                "CONFIRMED",
                false,
                10.8006,
                106.6526
        ));
    }

    public static void addBooking(BookingItem item) {
        ensureSeeded();
        if (item != null) {
            ITEMS.add(0, item);
        }
    }

    public static void addJoinedMatch(String matchTitle, String matchTime, String matchLocation) {
        ensureSeeded();
        String safeTitle = (matchLocation != null && !matchLocation.trim().isEmpty())
                ? matchLocation.trim()
                : ((matchTitle != null && !matchTitle.trim().isEmpty()) ? matchTitle.trim() : "CourtMate Match");
        String safeTime = (matchTime != null && !matchTime.trim().isEmpty())
                ? matchTime.trim()
                : "Today · 19:00";

        ITEMS.add(0, new BookingItem(
                "joined_" + System.currentTimeMillis(),
                safeTitle,
                "19",
                "NOV",
                safeTime,
                "CONFIRMED",
                true,
                10.8006,
                106.6526
        ));
    }

    public static List<BookingItem> getByTab(boolean upcoming) {
        ensureSeeded();
        List<BookingItem> result = new ArrayList<>();
        for (BookingItem item : ITEMS) {
            if (item.isUpcoming() == upcoming) {
                result.add(item);
            }
        }
        return result;
    }

    public static int getTotalCount() {
        ensureSeeded();
        return ITEMS.size();
    }
}