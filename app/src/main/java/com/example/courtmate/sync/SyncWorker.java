package com.example.courtmate.sync;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.repository.ChatRepository;
import com.google.android.gms.tasks.Tasks;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class SyncWorker extends Worker {

    private static final String TAG = "SyncWorker";
    public static final String WORK_NAME = "CourtMateSyncWork";

    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Log.d(TAG, "Starting background sync...");
        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        List<AppDatabase.Booking> pendingBookings = db.bookingDao().getPendingSyncBookings();

        if (pendingBookings.isEmpty()) {
            Log.d(TAG, "No pending bookings to sync.");
            return Result.success();
        }

        boolean allSuccess = true;

        for (AppDatabase.Booking b : pendingBookings) {
            try {
                if ("PENDING_SYNC".equals(b.chatRoomSyncStatus)) {
                    int sanId = (b.sanId != null) ? b.sanId : 0;
                    Tasks.await(ChatRepository.createRoom(b.bookingId, sanId, b.userId), 15, TimeUnit.SECONDS);
                    b.chatRoomSyncStatus = "SYNCED";
                }
                b.syncStatus = "SYNCED";
                db.bookingDao().updateSyncStatus(b.bookingId, b.syncStatus, b.chatRoomSyncStatus);
            } catch (Exception e) {
                Log.e(TAG, "Failed to sync booking #" + b.bookingId, e);
                allSuccess = false;
            }
        }

        return allSuccess ? Result.success() : Result.retry();
    }

    public static void enqueueSyncWork(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        OneTimeWorkRequest syncRequest = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, syncRequest);
    }
}
