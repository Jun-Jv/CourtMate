package com.example.courtmate.model;

import java.io.Serializable;

public class BookingRecord implements Serializable {
    private final String bookingId;
    private final String venueName;
    private final String venueAddress;
    private final String receptionPhone;
    private final String dateLabel;
    private final String timeSlot;
    private final String courtName;
    private final int hours;
    private final long unitPriceVnd;
    private final long totalAmountVnd;
    private final String contactName;
    private final String contactPhone;
    private String status; // CONFIRMED, PENDING, CANCELLED
    private final double latitude;
    private final double longitude;

    public BookingRecord(String bookingId,
                         String venueName,
                         String venueAddress,
                         String receptionPhone,
                         String dateLabel,
                         String timeSlot,
                         String courtName,
                         int hours,
                         long unitPriceVnd,
                         long totalAmountVnd,
                         String contactName,
                         String contactPhone,
                         String status,
                         double latitude,
                         double longitude) {
        this.bookingId = bookingId;
        this.venueName = venueName;
        this.venueAddress = venueAddress;
        this.receptionPhone = receptionPhone;
        this.dateLabel = dateLabel;
        this.timeSlot = timeSlot;
        this.courtName = courtName;
        this.hours = hours;
        this.unitPriceVnd = unitPriceVnd;
        this.totalAmountVnd = totalAmountVnd;
        this.contactName = contactName;
        this.contactPhone = contactPhone;
        this.status = status;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getVenueName() {
        return venueName;
    }

    public String getVenueAddress() {
        return venueAddress;
    }

    public String getReceptionPhone() {
        return receptionPhone;
    }

    public String getDateLabel() {
        return dateLabel;
    }

    public String getTimeSlot() {
        return timeSlot;
    }

    public String getCourtName() {
        return courtName;
    }

    public int getHours() {
        return hours;
    }

    public long getUnitPriceVnd() {
        return unitPriceVnd;
    }

    public long getTotalAmountVnd() {
        return totalAmountVnd;
    }

    public String getContactName() {
        return contactName;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }
}