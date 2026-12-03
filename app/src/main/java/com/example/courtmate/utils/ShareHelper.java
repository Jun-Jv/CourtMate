package com.example.courtmate.utils;

import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class ShareHelper {

    private ShareHelper() {
    }

    public static void shareCourt(Context context, String clubName, String address, double lat, double lon) {
        StringBuilder text = new StringBuilder();
        text.append("CourtMate - Sân thể thao: ").append(clubName);
        if (address != null && !address.trim().isEmpty()) {
            text.append("\nĐịa chỉ: ").append(address.trim());
        }
        if (lat != 0 || lon != 0) {
            text.append("\nBản đồ: https://www.google.com/maps/dir/?api=1&destination=")
                    .append(lat).append(",").append(lon).append("&travelmode=driving");
        }
        shareText(context, "Chia sẻ thông tin sân", text.toString());
    }

    public static void shareMatch(Context context, String title, String clubName, String timeInfo, double lat, double lon) {
        StringBuilder text = new StringBuilder();
        text.append("CourtMate - Kèo đấu: ").append(title);
        if (clubName != null && !clubName.trim().isEmpty()) {
            text.append("\nSân: ").append(clubName.trim());
        }
        if (timeInfo != null && !timeInfo.trim().isEmpty()) {
            text.append("\nThời gian: ").append(timeInfo.trim());
        }
        if (lat != 0 || lon != 0) {
            text.append("\nBản đồ: https://www.google.com/maps/dir/?api=1&destination=")
                    .append(lat).append(",").append(lon).append("&travelmode=driving");
        }
        shareText(context, "Chia sẻ trận đấu", text.toString());
    }

    public static void shareBooking(Context context, String venueName, String dateStr, String slotStr, double lat, double lon) {
        StringBuilder text = new StringBuilder();
        text.append("CourtMate - Lịch đặt sân: ").append(venueName);
        if (dateStr != null && !dateStr.trim().isEmpty()) {
            text.append("\nNgày: ").append(dateStr.trim());
        }
        if (slotStr != null && !slotStr.trim().isEmpty()) {
            text.append("\nKhung giờ: ").append(slotStr.trim());
        }
        if (lat != 0 || lon != 0) {
            text.append("\nBản đồ: https://www.google.com/maps/dir/?api=1&destination=")
                    .append(lat).append(",").append(lon).append("&travelmode=driving");
        }
        shareText(context, "Chia sẻ lịch đặt sân", text.toString());
    }

    public static void shareText(Context context, String chooserTitle, String content) {
        if (context == null || content == null || content.trim().isEmpty()) {
            return;
        }
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_TEXT, content);

        Intent chooser = Intent.createChooser(sendIntent, chooserTitle);
        if (!(context instanceof android.app.Activity)) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        try {
            context.startActivity(chooser);
        } catch (Exception e) {
            Toast.makeText(context, "Không thể mở ứng dụng chia sẻ", Toast.LENGTH_SHORT).show();
        }
    }
}