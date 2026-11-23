
package com.example.courtmate.utils;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.courtmate.R;
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.ui.profile.NotificationsActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public class NotificationStore {

    private static final String PREF_NAME =
            "courtmate_notifications_storage";

    private static final String CHANNEL_ID =
            "courtmate_alerts_v2";

    private static final Gson gson = new Gson();

    private static final AtomicInteger NOTIF_ID_COUNTER =
            new AtomicInteger(1000);

    private static String getUserKey() {
        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        return (user != null)
                ? "notifs_" + user.getUid()
                : "notifs_guest";
    }

    public static synchronized List<AppNotification> getAll(
            Context context
    ) {
        if (context == null) {
            return new ArrayList<>();
        }

        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(
                        PREF_NAME,
                        Context.MODE_PRIVATE
                );

        String json = prefs.getString(getUserKey(), null);

        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }

        Type listType =
                new TypeToken<ArrayList<AppNotification>>() {
                }.getType();

        List<AppNotification> list =
                gson.fromJson(json, listType);

        return list != null ? list : new ArrayList<>();
    }

    private static synchronized void saveAll(
            Context context,
            List<AppNotification> list
    ) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(
                        PREF_NAME,
                        Context.MODE_PRIVATE
                );

        prefs.edit()
                .putString(getUserKey(), gson.toJson(list))
                .apply();
    }

    public static List<AppNotification> getByCategory(
            Context context,
            String category
    ) {
        List<AppNotification> all = getAll(context);

        if (category == null
                || "ALL".equalsIgnoreCase(category)) {
            return all;
        }

        List<AppNotification> filtered = new ArrayList<>();

        for (AppNotification item : all) {
            if (category.equalsIgnoreCase(item.getCategory())) {
                filtered.add(item);
            }
        }

        return filtered;
    }

    public static synchronized void addAndNotify(
            Context context,
            String message,
            String category,
            int iconType
    ) {
        if (context == null) return;

        List<AppNotification> list = getAll(context);

        AppNotification newItem = new AppNotification(
                UUID.randomUUID().toString(),
                message,
                category,
                iconType,
                System.currentTimeMillis(),
                false
        );

        list.add(0, newItem);

        saveAll(context, list);

        showSystemNotification(context, newItem);
    }

    public static synchronized void markAsRead(
            Context context,
            String notificationId
    ) {
        if (context == null || notificationId == null) {
            return;
        }

        List<AppNotification> list = getAll(context);

        boolean changed = false;

        for (AppNotification item : list) {
            if (notificationId.equals(item.getId())
                    && !item.isRead()) {

                item.setRead(true);
                changed = true;
                break;
            }
        }

        if (changed) {
            saveAll(context, list);
        }
    }

    /**
     * Chuyển nội dung thông báo đã lưu sang ngôn ngữ hiện tại.
     * Hỗ trợ cả dữ liệu cũ lưu bằng tiếng Anh và tiếng Việt.
     */
    public static String getLocalizedMessage(
            Context context,
            AppNotification item
    ) {
        if (context == null
                || item == null
                || item.getMessage() == null) {
            return "";
        }

        String message = item.getMessage();

        // Rời một trận đấu.
        if (message.startsWith("You left match \"")
                && message.endsWith("\"")) {

            String title = message.substring(
                    "You left match \"".length(),
                    message.length() - 1
            );

            return context.getString(
                    R.string.notification_left_match,
                    title
            );
        }

        if (message.startsWith("Bạn đã rời kèo \"")
                && message.endsWith("\"")) {

            String title = message.substring(
                    "Bạn đã rời kèo \"".length(),
                    message.length() - 1
            );

            return context.getString(
                    R.string.notification_left_match,
                    title
            );
        }

        // Tham gia một trận đấu.
        if (message.startsWith("You joined match \"")) {

            int endTitle = message.indexOf("\" (");

            if (endTitle > 0 && message.endsWith(")")) {

                String title = message.substring(
                        "You joined match \"".length(),
                        endTitle
                );

                String time = message.substring(
                        endTitle + 3,
                        message.length() - 1
                );

                return context.getString(
                        R.string.notification_joined_match,
                        title,
                        time
                );
            }
        }

        // Rời câu lạc bộ.
        if (message.startsWith("You left ")) {

            String clubName = message.substring(
                    "You left ".length()
            );

            return context.getString(
                    R.string.notification_left_club,
                    clubName
            );
        }

        if (message.startsWith("Bạn đã rời ")) {

            String clubName = message.substring(
                    "Bạn đã rời ".length()
            );

            return context.getString(
                    R.string.notification_left_club,
                    clubName
            );
        }

        // Tham gia câu lạc bộ.
        if (message.startsWith("You joined ")) {

            String clubName = message.substring(
                    "You joined ".length()
            );

            return context.getString(
                    R.string.notification_joined_club,
                    clubName
            );
        }

        if (message.startsWith("Bạn đã tham gia ")) {

            String clubName = message.substring(
                    "Bạn đã tham gia ".length()
            );

            return context.getString(
                    R.string.notification_joined_club,
                    clubName
            );
        }

        // Xác nhận đặt sân.
        String bookingPrefix = "Booking confirmed at ";

        if (message.startsWith(bookingPrefix)) {

            String content = message.substring(
                    bookingPrefix.length()
            );

            int bracket = content.indexOf(" (");

            if (bracket > 0 && content.endsWith(")")) {

                String venue = content.substring(
                        0,
                        bracket
                );

                String dateAndTime = content.substring(
                        bracket + 2,
                        content.length() - 1
                );

                // Dùng dấu phẩy cuối cùng để tránh tách nhầm
                // nếu ngày có chứa dấu phẩy.
                int comma = dateAndTime.lastIndexOf(", ");

                if (comma > 0) {

                    String date = dateAndTime.substring(
                            0,
                            comma
                    );

                    String time = dateAndTime.substring(
                            comma + 2
                    );

                    return context.getString(
                            R.string.notification_booking_confirmed,
                            venue,
                            date,
                            time
                    );
                }
            }
        }

        // Hủy đặt sân.
        String cancelPrefix = "Booking ";
        String cancelSuffix = " has been cancelled";

        if (message.startsWith(cancelPrefix)
                && message.endsWith(cancelSuffix)) {

            String content = message.substring(
                    cancelPrefix.length(),
                    message.length() - cancelSuffix.length()
            );

            int atIndex = content.indexOf(" at ");

            if (atIndex > 0) {

                String bookingId = content.substring(
                        0,
                        atIndex
                );

                String venue = content.substring(
                        atIndex + 4
                );

                return context.getString(
                        R.string.notification_booking_cancelled,
                        bookingId,
                        venue
                );
            }
        }

        // Đánh giá ứng dụng.
        String feedbackPrefix = "Thank you! Your ";
        String feedbackMiddle = " rating (";
        String feedbackSuffix = ") has been recorded.";

        if (message.startsWith(feedbackPrefix)
                && message.endsWith(feedbackSuffix)) {

            int middleIndex = message.indexOf(feedbackMiddle);

            if (middleIndex > 0) {

                String stars = message.substring(
                        feedbackPrefix.length(),
                        middleIndex
                );

                String category = message.substring(
                        middleIndex + feedbackMiddle.length(),
                        message.length() - feedbackSuffix.length()
                );

                return context.getString(
                        R.string.notification_feedback_recorded,
                        stars,
                        category
                );
            }
        }

        // Nội dung không thuộc các mẫu trên được giữ nguyên.
        return message;
    }

    private static void showSystemNotification(
            Context context,
            AppNotification item
    ) {
        if (context == null || item == null) return;

        String message = getLocalizedMessage(context, item);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(
                            R.string.notification_channel_name
                    ),
                    NotificationManager.IMPORTANCE_HIGH
            );

            channel.setDescription(
                    context.getString(
                            R.string.notification_channel_description
                    )
            );

            channel.enableVibration(true);

            NotificationManager manager =
                    context.getSystemService(
                            NotificationManager.class
                    );

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        int notifId = NOTIF_ID_COUNTER.incrementAndGet();

        Intent intent = new Intent(
                context,
                NotificationsActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
        );

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(
                        context,
                        CHANNEL_ID
                )
                        .setSmallIcon(
                                R.drawable.ic_profile_notifications
                        )
                        .setContentTitle("CourtMate")
                        .setContentText(message)
                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(message)
                        )
                        .setPriority(
                                NotificationCompat.PRIORITY_HIGH
                        )
                        .setDefaults(
                                NotificationCompat.DEFAULT_ALL
                        )
                        .setAutoCancel(true)
                        .setContentIntent(pendingIntent);

        NotificationManagerCompat.from(context).notify(
                notifId,
                builder.build()
        );
    }

    public static String formatRelativeTime(
            Context context,
            long timestamp
    ) {
        if (context == null) {
            return "";
        }

        long diff = Math.max(
                0,
                System.currentTimeMillis() - timestamp
        );

        long minutes = diff / (60 * 1000);

        if (minutes < 1) {
            return context.getString(
                    R.string.notification_just_now
            );
        }

        if (minutes < 60) {
            return context.getString(
                    R.string.notification_minutes_ago,
                    minutes
            );
        }

        long hours = minutes / 60;

        if (hours < 24) {

            if (hours == 1) {
                return context.getString(
                        R.string.notification_hour_ago
                );
            }

            return context.getString(
                    R.string.notification_hours_ago,
                    hours
            );
        }

        long days = hours / 24;

        if (days == 1) {
            return context.getString(
                    R.string.notification_yesterday
            );
        }

        return context.getString(
                R.string.notification_days_ago,
                days
        );
    }

    // Giữ lại hàm cũ để không ảnh hưởng các nơi khác đang sử dụng.
    public static String formatRelativeTime(long timestamp) {

        long diff = Math.max(
                0,
                System.currentTimeMillis() - timestamp
        );

        long minutes = diff / (60 * 1000);

        if (minutes < 1) return "Just now";

        if (minutes < 60) {
            return minutes + " min ago";
        }

        long hours = minutes / 60;

        if (hours < 24) {
            return hours + (
                    hours == 1
                            ? " hour ago"
                            : " hours ago"
            );
        }

        long days = hours / 24;

        if (days == 1) return "Yesterday";

        return days + " days ago";
    }
}
