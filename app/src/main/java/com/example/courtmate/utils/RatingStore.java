package com.example.courtmate.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.courtmate.model.AppNotification;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RatingStore {

    private static final String PREF_NAME = "courtmate_ratings_storage";
    private static final Gson gson = new Gson();

    private static String getUserKey() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return (user != null) ? "ratings_" + user.getUid() : "ratings_guest";
    }

    public static List<Float> getAllRatings(Context context) {
        if (context == null) return new ArrayList<>();
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(getUserKey(), null);
        if (json == null || json.isEmpty()) return new ArrayList<>();
        Type listType = new TypeToken<ArrayList<Float>>() {}.getType();
        List<Float> list = gson.fromJson(json, listType);
        return list != null ? list : new ArrayList<>();
    }

    public static String getFormattedAverageRating(Context context) {
        List<Float> list = getAllRatings(context);
        if (list.isEmpty()) return "0";
        float sum = 0f;
        for (float r : list) sum += r;
        float avg = sum / list.size();
        return String.format(Locale.US, "%.1f", avg);
    }

    public static boolean isTargetRated(Context context, String targetId) {
        if (context == null || targetId == null) return false;
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(getUserKey() + "_rated_" + targetId, false);
    }

    public static void submitRatingAndFeedback(Context context,
                                               String targetId,
                                               String category,
                                               float stars,
                                               String comment) {
        if (context == null || stars <= 0f) return;
        Context appCtx = context.getApplicationContext();
        SharedPreferences prefs = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        List<Float> list = getAllRatings(appCtx);
        list.add(stars);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(getUserKey(), gson.toJson(list));
        if (targetId != null && !targetId.isEmpty()) {
            editor.putBoolean(getUserKey() + "_rated_" + targetId, true);
        }
        editor.apply();

        // Đồng bộ lên Firestore (nếu có mạng)
        try {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            Map<String, Object> data = new HashMap<>();
            data.put("uid", user != null ? user.getUid() : "guest");
            data.put("userEmail", user != null && user.getEmail() != null ? user.getEmail() : "");
            data.put("targetId", targetId != null ? targetId : "APP_FEEDBACK");
            data.put("category", category != null ? category : "General");
            data.put("stars", stars);
            data.put("comment", comment != null ? comment : "");
            data.put("createdAt", System.currentTimeMillis());
            FirebaseFirestore.getInstance().collection("feedbacks").add(data);
        } catch (Exception ignored) {
        }

        // Bắn thông báo vào mục Notifications
        String starLabel = String.format(Locale.US, "%.1f★", stars);
        NotificationStore.addAndNotify(
                appCtx,
                "Thank you! Your " + starLabel + " rating (" + category + ") has been recorded.",
                AppNotification.CATEGORY_MATCHES,
                AppNotification.TYPE_BOOKING_CONFIRMED
        );
    }
}