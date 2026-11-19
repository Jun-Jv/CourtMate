package com.example.courtmate.utils;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

public class ClubManager {
    private static final String PREFS_NAME = "ClubPrefs";
    private static final String KEY_JOINED_CLUBS = "joined_clubs";

    public static boolean isJoined(Context context, String clubId) {
        return getJoinedClubs(context).contains(clubId);
    }

    public static void joinClub(Context context, String clubId) {
        Set<String> joined = getJoinedClubs(context);
        joined.add(clubId);
        saveJoinedClubs(context, joined);
    }

    public static void leaveClub(Context context, String clubId) {
        Set<String> joined = getJoinedClubs(context);
        joined.remove(clubId);
        saveJoinedClubs(context, joined);
    }

    private static Set<String> getJoinedClubs(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return new HashSet<>(prefs.getStringSet(KEY_JOINED_CLUBS, new HashSet<>()));
    }

    private static void saveJoinedClubs(Context context, Set<String> joined) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putStringSet(KEY_JOINED_CLUBS, joined).apply();
    }
}