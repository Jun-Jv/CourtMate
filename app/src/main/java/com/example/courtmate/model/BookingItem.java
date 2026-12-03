package com.example.courtmate.model;

public class BookingItem {
    private final String id;
    private final String title;
    private final String dayNumber;
    private final String monthShort;
    private final String timeAndCourt;
    private final String status; // "CONFIRMED" hoặc "PENDING"
    private final boolean upcoming;
    private final double latitude;
    private final double longitude;

    public BookingItem(String id,
                       String title,
                       String dayNumber,
                       String monthShort,
                       String timeAndCourt,
                       String status,
                       boolean upcoming,
                       double latitude,
                       double longitude) {
        this.id = id;
        this.title = title;
        this.dayNumber = dayNumber;
        this.monthShort = monthShort;
        this.timeAndCourt = timeAndCourt;
        this.status = status;
        this.upcoming = upcoming;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDayNumber() {
        return dayNumber;
    }

    public String getMonthShort() {
        return monthShort;
    }

    public String getTimeAndCourt() {
        return timeAndCourt;
    }

    public String getStatus() {
        return status;
    }

    public boolean isUpcoming() {
        return upcoming;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }
}