package com.example.courtmate.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.courtmate.db.AppDatabase;

public class UserRepository {

    private final AppDatabase db;
    private final Handler mainHandler;

    public interface Callback<T> {
        void onResult(T result);
    }

    public UserRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void getOrCreateUserId(String firebaseUid, String name, String phone, Callback<Integer> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase.User user = db.userDao().getByFirebaseUid(firebaseUid);
            if (user == null) {
                user = new AppDatabase.User();
                user.firebaseUid = firebaseUid;
                user.name = name != null ? name : "User";
                user.phone = phone != null ? phone : "";
                user.password = "";
                long insertedId = db.userDao().insert(user);
                user.userId = (int) insertedId;
            }
            final int userId = user.userId;
            mainHandler.post(() -> callback.onResult(userId));
        });
    }

    public void getUserByFirebaseUid(String firebaseUid, Callback<AppDatabase.User> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase.User user = db.userDao().getByFirebaseUid(firebaseUid);
            mainHandler.post(() -> callback.onResult(user));
        });
    }
}
