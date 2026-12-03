package com.example.courtmate.ui.receiver;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.courtmate.R;
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.ui.main.MainActivity;
import com.example.courtmate.utils.MatchReminderScheduler;
import com.example.courtmate.utils.NotificationStore;

public class MatchReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "courtmate_match_reminders";
    private static final String CHANNEL_NAME = "Nhắc nhở lịch chơi";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }

        String bookingId = intent.getStringExtra(MatchReminderScheduler.EXTRA_BOOKING_ID);
        String title = intent.getStringExtra(MatchReminderScheduler.EXTRA_TITLE);
        String venueName = intent.getStringExtra(MatchReminderScheduler.EXTRA_VENUE);
        int stage = intent.getIntExtra(MatchReminderScheduler.EXTRA_REMINDER_STAGE, MatchReminderScheduler.STAGE_2_HOURS);

        String safeTitle = (title == null || title.trim().isEmpty()) ? "Lịch chơi" : title.trim();
        String safeVenue = (venueName == null || venueName.trim().isEmpty()) ? "" : " tại " + venueName.trim();

        String timeLabel;
        if (stage == MatchReminderScheduler.STAGE_2_HOURS) {
            timeLabel = "còn 2 tiếng nữa";
        } else if (stage == MatchReminderScheduler.STAGE_1_HOUR) {
            timeLabel = "còn 1 tiếng nữa";
        } else {
            timeLabel = "còn 30 phút nữa";
        }

        String message = "Sắp tới lịch chơi: " + safeTitle + safeVenue + " (" + timeLabel + ").";

        createNotificationChannel(context);

        Intent openAppIntent = new Intent(context, MainActivity.class);
        openAppIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int openRequestCode = ((bookingId != null ? bookingId : "default") + "_open_" + stage).hashCode();

        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                openRequestCode,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Nhắc nhở lịch chơi")
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentIntent);

        try {
            int notificationId = ((bookingId != null ? bookingId : "default") + "_notif_" + stage).hashCode();
            NotificationManagerCompat.from(context).notify(notificationId, builder.build());
        } catch (SecurityException ignored) {
        }

        NotificationStore.addAndNotify(
                context,
                message,
                "bookings",
                AppNotification.TYPE_BOOKING_CONFIRMED
        );
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Thông báo nhắc nhở trước lịch chơi 2 tiếng, 1 tiếng và 30 phút");
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}