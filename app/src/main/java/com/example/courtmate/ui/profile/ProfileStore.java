package com.example.courtmate.ui.profile;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

public final class ProfileStore {

    private static final String PREFS_NAME = "ProfilePrefs";
    private static final String KEY_NAME = "full_name";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_LOCATION = "location";
    private static final String KEY_SPORTS = "sports";

    private ProfileStore() {}

    public static String getFullName(Context context, String fallback) {
        String v = prefs(context).getString(key(KEY_NAME), "");
        return v.isEmpty() ? fallback : v;
    }

    public static String getPhone(Context context) {
        return prefs(context).getString(key(KEY_PHONE), "");
    }

    public static String getLocation(Context context) {
        return prefs(context).getString(key(KEY_LOCATION), "");
    }

    public static List<Sport> getSports(Context context) {
        List<Sport> out = new ArrayList<>();
        String raw = prefs(context).getString(key(KEY_SPORTS), "");
        if (raw.isEmpty()) return out;
        for (String part : raw.split(",")) {
            Sport s = Sport.fromKey(part);
            if (s != null) out.add(s);
        }
        return out;
    }

    public static void save(Context context, String name, String phone,
                            String location, List<Sport> sports) {
        StringBuilder sb = new StringBuilder();
        for (Sport s : sports) {
            if (sb.length() > 0) sb.append(',');
            sb.append(s.key);
        }
        prefs(context).edit()
                .putString(key(KEY_NAME), name)
                .putString(key(KEY_PHONE), phone)
                .putString(key(KEY_LOCATION), location)
                .putString(key(KEY_SPORTS), sb.toString())
                .apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static String key(String field) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return (user == null ? "guest" : user.getUid()) + ":" + field;
    }
}