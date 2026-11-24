package com.example.courtmate.model;

public class AppNotification {
    public static final String CATEGORY_MATCHES = "MATCHES";
    public static final String CATEGORY_CLUBS = "CLUBS";

    public static final int TYPE_MATCH_JOINED = 1;
    public static final int TYPE_BOOKING_CONFIRMED = 2;
    public static final int TYPE_CLUB_JOINED = 3;
    public static final int TYPE_CANCELLED = 4;

    private String id;
    private String message;
    private String category; // "MATCHES" hoặc "CLUBS"
    private int iconType;
    private long timestamp;
    private boolean isRead;

    public AppNotification(String id, String message, String category, int iconType, long timestamp, boolean isRead) {
        this.id = id;
        this.message = message;
        this.category = category;
        this.iconType = iconType;
        this.timestamp = timestamp;
        this.isRead = isRead;
    }

    public String getId() { return id; }
    public String getMessage() { return message; }
    public String getCategory() { return category; }
    public int getIconType() { return iconType; }
    public long getTimestamp() { return timestamp; }
    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }
}