package com.example.courtmate.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.example.courtmate.db.AppDatabase;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.UUID;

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

    public static String getOrCreateGuestIdentity(Context context) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences("courtmate_session_prefs", Context.MODE_PRIVATE);
        String uuid = prefs.getString("guest_identity_uuid", null);
        if (uuid == null || uuid.isEmpty()) {
            uuid = "guest_" + UUID.randomUUID().toString();
            prefs.edit().putString("guest_identity_uuid", uuid).apply();
        }
        return uuid;
    }

    public static void resetGuestIdentityOnLogout(Context context) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences("courtmate_session_prefs", Context.MODE_PRIVATE);
        String newUuid = "guest_" + UUID.randomUUID().toString();
        prefs.edit().putString("guest_identity_uuid", newUuid).apply();
    }

    public void getOrCreateUserForSession(Context context, Callback<Integer> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
            AppDatabase.User user;

            if (fbUser != null) {
                String uid = fbUser.getUid();
                user = db.userDao().getByFirebaseUid(uid);
                if (user == null) {
                    AppDatabase.User newUser = new AppDatabase.User();
                    newUser.firebaseUid = uid;
                    newUser.guestKey = null;
                    newUser.name = (fbUser.getDisplayName() != null && !fbUser.getDisplayName().isEmpty()) ? fbUser.getDisplayName() : "Player";
                    String rawPhone = fbUser.getPhoneNumber();
                    newUser.phone = (rawPhone != null && !rawPhone.trim().isEmpty()) ? rawPhone.trim() : null;
                    newUser.password = "";
                    try {
                        long id = db.userDao().insert(newUser);
                        newUser.userId = (int) id;
                        user = newUser;
                    } catch (Exception e) {
                        user = db.userDao().getByFirebaseUid(uid);
                        if (user == null) {
                            // có thể trùng phone (unique) -> thử lại không kèm phone
                            try {
                                newUser.phone = null;
                                long id = db.userDao().insert(newUser);
                                newUser.userId = (int) id;
                                user = newUser;
                            } catch (Exception ignored) {
                                user = db.userDao().getByFirebaseUid(uid);
                            }
                        }
                    }
                }
            } else {
                String guestKey = getOrCreateGuestIdentity(context);
                user = db.userDao().getByGuestKey(guestKey);
                if (user == null) {
                    AppDatabase.User newUser = new AppDatabase.User();
                    newUser.firebaseUid = null;
                    newUser.guestKey = guestKey;
                    newUser.name = "Guest Player";
                    newUser.phone = null;
                    newUser.password = "";
                    try {
                        long id = db.userDao().insert(newUser);
                        newUser.userId = (int) id;
                        user = newUser;
                    } catch (Exception e) {
                        user = db.userDao().getByGuestKey(guestKey);
                    }
                }
            }

            final int userId = (user != null) ? user.userId : -1;
            mainHandler.post(() -> callback.onResult(userId));
        });
    }

    public int getOrCreateLegacyGuestUserSync() {
        AppDatabase.User user = db.userDao().getByGuestKey("legacy_guest_user");
        if (user == null) {
            AppDatabase.User newUser = new AppDatabase.User();
            newUser.firebaseUid = null;
            newUser.guestKey = "legacy_guest_user";
            newUser.name = "Legacy Guest";
            newUser.phone = null;
            newUser.password = "";
            try {
                long id = db.userDao().insert(newUser);
                newUser.userId = (int) id;
                user = newUser;
            } catch (Exception e) {
                user = db.userDao().getByGuestKey("legacy_guest_user");
            }
        }
        return (user != null) ? user.userId : -1;
    }

    public void getOrCreateUserId(String firebaseUid, String name, String phone, Callback<Integer> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase.User user = db.userDao().getByFirebaseUid(firebaseUid);
            if (user == null) {
                AppDatabase.User newUser = new AppDatabase.User();
                newUser.firebaseUid = firebaseUid;
                newUser.guestKey = null;
                newUser.name = (name != null && !name.isEmpty()) ? name : "User";
                newUser.phone = (phone != null && !phone.trim().isEmpty()) ? phone.trim() : null;
                newUser.password = "";
                try {
                    long insertedId = db.userDao().insert(newUser);
                    newUser.userId = (int) insertedId;
                    user = newUser;
                } catch (Exception e) {
                    user = db.userDao().getByFirebaseUid(firebaseUid);
                    if (user == null) {
                        try {
                            newUser.phone = null;
                            long insertedId = db.userDao().insert(newUser);
                            newUser.userId = (int) insertedId;
                            user = newUser;
                        } catch (Exception ignored) {
                            user = db.userDao().getByFirebaseUid(firebaseUid);
                        }
                    }
                }
            }
            final int userId = (user != null) ? user.userId : -1;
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
