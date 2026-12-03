package com.example.courtmate.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.courtmate.db.AppDatabase;

import java.util.List;

public class VenueRepository {

    private final AppDatabase db;
    private final Handler mainHandler;

    public interface Callback<T> {
        void onResult(T result);
    }

    public VenueRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public LiveData<List<AppDatabase.SanField>> observeAllFields() {
        return db.fieldDao().observeAll();
    }

    public void getFieldById(int sanId, Callback<AppDatabase.SanField> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase.SanField field = db.fieldDao().getById(sanId);
            mainHandler.post(() -> callback.onResult(field));
        });
    }

    public void getTimeSlotsForVenue(int sanId, Callback<List<AppDatabase.TimeSlot>> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<AppDatabase.TimeSlot> slots = db.timeSlotDao().getBySan(sanId);
            mainHandler.post(() -> callback.onResult(slots));
        });
    }
}
