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

    private static final String PREF_NAME = "courtmate_notifications_storage";
    private static final String CHANNEL_ID = "courtmate_alerts_v2";
    private static final String CHANNEL_NAME = "CourtMate Alerts";
    private static final Gson gson = new Gson();
    private static final AtomicInteger NOTIF_ID_COUNTER = new AtomicInteger(1000);

    private static String getUserKey() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return (user != null) ? "notifs_" + user.getUid() : "notifs_guest";
    }

    public static synchronized List<AppNotification> getAll(Context context) {
        if (context == null) return new ArrayList<>();
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(getUserKey(), null);
        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }
        Type listType = new TypeToken<ArrayList<AppNotification>>() {}.getType();
        List<AppNotification> list = gson.fromJson(json, listType);
        return list != null ? list : new ArrayList<>();
    }

    private static synchronized void saveAll(Context context, List<AppNotification> list) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(getUserKey(), gson.toJson(list)).commit();
    }

    public static List<AppNotification> getByCategory(Context context, String category) {
        List<AppNotification> all = getAll(context);
        if (category == null || "ALL".equalsIgnoreCase(category)) {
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

    public static synchronized void addAndNotify(Context context, String message, String category, int iconType) {
        if (context == null) return;
        Context appCtx = context.getApplicationContext();

        List<AppNotification> list = getAll(appCtx);
        AppNotification newItem = new AppNotification(
                UUID.randomUUID().toString(),
                message,
                category,
                iconType,
                System.currentTimeMillis(),
                false
        );
        list.add(0, newItem);
        saveAll(appCtx, list);

        showSystemNotification(appCtx, message);
    }

    public static synchronized void markAsRead(Context context, String notificationId) {
        if (context == null || notificationId == null) return;
        List<AppNotification> list = getAll(context);
        boolean changed = false;
        for (AppNotification item : list) {
            if (notificationId.equals(item.getId()) && !item.isRead()) {
                item.setRead(true);
                changed = true;
                break;
            }
        }
        if (changed) {
            saveAll(context, list);
        }
    }

    private static void showSystemNotification(Context context, String message) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Thông báo đặt sân, tham gia trận đấu và câu lạc bộ");
            channel.enableVibration(true);
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        int notifId = NOTIF_ID_COUNTER.incrementAndGet();

        Intent intent = new Intent(context, NotificationsActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_profile_notifications)
                .setContentTitle("CourtMate")
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat.from(context).notify(notifId, builder.build());
    }

    public static String formatRelativeTime(long timestamp) {
        long diff = Math.max(0, System.currentTimeMillis() - timestamp);
        long minutes = diff / (60 * 1000);
        if (minutes < 1) return "Just now";
        if (minutes < 60) return minutes + " min ago";
        long hours = minutes / 60;
        if (hours < 24) return hours + (hours == 1 ? " hour ago" : " hours ago");
        long days = hours / 24;
        if (days == 1) return "Yesterday";
        return days + " days ago";
    }
}