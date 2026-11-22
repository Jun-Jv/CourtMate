package com.example.courtmate.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

public final class SessionContactHelper {

    private static final String PREFS_NAME = "courtmate_session_contact";
    private static final String KEY_USER_NAME = "current_user_name";
    private static final String KEY_USER_PHONE = "current_user_phone";

    private SessionContactHelper() {
    }

    public static void saveCurrentUserContact(Context context, String name, String phone) {
        if (context == null) {
            return;
        }
        String safeName = !TextUtils.isEmpty(name) ? name.trim() : "Player";
        String safePhone = phone != null ? phone.trim() : "";

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_USER_NAME, safeName)
                .putString(KEY_USER_PHONE, safePhone)
                .apply();
    }

    public static String getCurrentUserName(Context context) {
        if (context == null) {
            return "Player";
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String name = prefs.getString(KEY_USER_NAME, "Player");
        return !TextUtils.isEmpty(name) ? name : "Player";
    }

    public static String getCurrentUserPhone(Context context) {
        if (context == null) {
            return "";
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String phone = prefs.getString(KEY_USER_PHONE, "");
        return phone != null ? phone : "";
    }
}