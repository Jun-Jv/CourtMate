package com.example.courtmate.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.sync.SyncWorker;

import java.util.List;

public class BookingRepository {

    private final AppDatabase db;
    private final Handler mainHandler;

    public interface Callback<T> {
        void onResult(T result);
    }

    public interface BookingCallback {
        void onSuccess(int bookingId);
        void onError(String errorMessage);
    }

    public BookingRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void createBooking(Context context, int userId, AppDatabase.SanField field,
                              AppDatabase.TimeSlot slot, String date, BookingCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                int bookingId = db.createBooking(userId, field, slot, date);
                SyncWorker.enqueueSyncWork(context);
                mainHandler.post(() -> callback.onSuccess(bookingId));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    public LiveData<List<AppDatabase.Booking>> observeMyBookings(int userId) {
        return db.bookingDao().observeMyBookings(userId);
    }

    public void getBookingById(int bookingId, Callback<AppDatabase.Booking> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase.Booking booking = db.bookingDao().getById(bookingId);
            mainHandler.post(() -> callback.onResult(booking));
        });
    }

    public void cancelBooking(int bookingId, Callback<Boolean> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            db.bookingDao().cancel(bookingId, System.currentTimeMillis());
            mainHandler.post(() -> callback.onResult(true));
        });
    }
}
