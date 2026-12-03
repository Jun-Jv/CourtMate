package com.example.courtmate.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.example.courtmate.ui.receiver.MatchReminderReceiver;

import java.util.concurrent.TimeUnit;

public class MatchReminderScheduler {

    public static final String EXTRA_BOOKING_ID = "extra_booking_id";
    public static final String EXTRA_TITLE = "extra_title";
    public static final String EXTRA_VENUE = "extra_venue";
    public static final String EXTRA_REMINDER_STAGE = "extra_reminder_stage";
    public static final String EXTRA_START_MILLIS = "extra_start_millis";

    public static final int STAGE_2_HOURS = 1;
    public static final int STAGE_1_HOUR = 2;
    public static final int STAGE_30_MINS = 3;

    private MatchReminderScheduler() {
    }

    public static void scheduleReminders(Context context, String bookingId, String title, String venueName, long startMillis) {
        if (context == null || bookingId == null || startMillis <= 0L) {
            return;
        }

        long now = System.currentTimeMillis();
        long twoHoursBefore = startMillis - TimeUnit.HOURS.toMillis(2);
        long oneHourBefore = startMillis - TimeUnit.HOURS.toMillis(1);
        long thirtyMinsBefore = startMillis - TimeUnit.MINUTES.toMillis(30);

        if (twoHoursBefore > now) {
            scheduleSingleReminder(context, bookingId, title, venueName, startMillis, STAGE_2_HOURS, twoHoursBefore);
        }
        if (oneHourBefore > now) {
            scheduleSingleReminder(context, bookingId, title, venueName, startMillis, STAGE_1_HOUR, oneHourBefore);
        }
        if (thirtyMinsBefore > now) {
            scheduleSingleReminder(context, bookingId, title, venueName, startMillis, STAGE_30_MINS, thirtyMinsBefore);
        }
    }

    public static void cancelReminders(Context context, String bookingId) {
        if (context == null || bookingId == null) {
            return;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        int[] stages = {STAGE_2_HOURS, STAGE_1_HOUR, STAGE_30_MINS};
        for (int stage : stages) {
            PendingIntent pendingIntent = buildPendingIntent(context, bookingId, "", "", 0L, stage, PendingIntent.FLAG_NO_CREATE);
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent);
                pendingIntent.cancel();
            }
        }
    }

    private static void scheduleSingleReminder(
            Context context,
            String bookingId,
            String title,
            String venueName,
            long startMillis,
            int stage,
            long triggerAtMillis
    ) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        PendingIntent pendingIntent = buildPendingIntent(
                context,
                bookingId,
                title,
                venueName,
                startMillis,
                stage,
                PendingIntent.FLAG_UPDATE_CURRENT
        );
        if (pendingIntent == null) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        }
    }

    private static PendingIntent buildPendingIntent(
            Context context,
            String bookingId,
            String title,
            String venueName,
            long startMillis,
            int stage,
            int extraFlags
    ) {
        Intent intent = new Intent(context.getApplicationContext(), MatchReminderReceiver.class);
        intent.putExtra(EXTRA_BOOKING_ID, bookingId);
        intent.putExtra(EXTRA_TITLE, title);
        intent.putExtra(EXTRA_VENUE, venueName);
        intent.putExtra(EXTRA_START_MILLIS, startMillis);
        intent.putExtra(EXTRA_REMINDER_STAGE, stage);

        int requestCode = (bookingId + "_" + stage).hashCode();
        int flags = extraFlags | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(context.getApplicationContext(), requestCode, intent, flags);
    }
}