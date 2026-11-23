package com.example.courtmate.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashSet;
import java.util.Set;

public class ClubManager {

    private static final String PREF_NAME = "courtmate_clubs_storage";

    private static String getUserKey() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return (user != null) ? "joined_clubs_" + user.getUid() : "joined_clubs_guest";
    }

    private static Set<String> getJoinedSet(Context context) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return new HashSet<>(prefs.getStringSet(getUserKey(), new HashSet<>()));
    }

    private static void saveJoinedSet(Context context, Set<String> set) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putStringSet(getUserKey(), set).apply();
    }

    public static boolean isJoined(Context context, String clubId) {
        if (context == null || clubId == null) return false;
        return getJoinedSet(context).contains(clubId);
    }

    public static void joinClub(Context context, String clubId) {
        if (context == null || clubId == null) return;
        Set<String> set = getJoinedSet(context);
        set.add(clubId);
        saveJoinedSet(context, set);
    }

    public static void leaveClub(Context context, String clubId) {
        if (context == null || clubId == null) return;
        Set<String> set = getJoinedSet(context);
        set.remove(clubId);
        saveJoinedSet(context, set);
    }

    public static int getJoinedClubsCount(Context context) {
        if (context == null) return 0;
        return getJoinedSet(context).size();
    }
}