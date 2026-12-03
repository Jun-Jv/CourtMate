package com.example.courtmate.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.courtmate.model.Club;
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

    private static String getLeftKey() {
        return getUserKey() + "_left";
    }

    private static String getDeltaKey(String clubId) {
        return getUserKey() + "_delta_" + clubId;
    }

    private static Set<String> getJoinedSet(Context context) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return new HashSet<>(prefs.getStringSet(getUserKey(), new HashSet<>()));
    }

    private static void saveJoinedSet(Context context, Set<String> set) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putStringSet(getUserKey(), set).apply();
    }

    private static Set<String> getLeftSet(Context context) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return new HashSet<>(prefs.getStringSet(getLeftKey(), new HashSet<>()));
    }

    private static void saveLeftSet(Context context, Set<String> set) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putStringSet(getLeftKey(), set).apply();
    }

    /** Các club đã từng tham gia nhưng đã rời (dùng cho lịch sử trong My Bookings). */
    public static Set<String> getLeftClubIds(Context context) {
        if (context == null) return new HashSet<>();
        return getLeftSet(context);
    }

    private static int getMemberDelta(Context context, String clubId) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(getDeltaKey(clubId), 0);
    }

    private static void setMemberDelta(Context context, String clubId, int delta) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(getDeltaKey(clubId), delta).apply();
    }

    public static boolean isJoined(Context context, String clubId) {
        if (context == null || clubId == null) return false;
        return getJoinedSet(context).contains(clubId);
    }

    public static void joinClub(Context context, String clubId) {
        if (context == null || clubId == null) return;
        Set<String> set = getJoinedSet(context);
        if (!set.contains(clubId)) {
            set.add(clubId);
            saveJoinedSet(context, set);
            Set<String> left = getLeftSet(context);
            if (left.remove(clubId)) {
                saveLeftSet(context, left);
            }
            setMemberDelta(context, clubId, getMemberDelta(context, clubId) + 1);
        }
    }

    public static void leaveClub(Context context, String clubId) {
        if (context == null || clubId == null) return;
        Set<String> set = getJoinedSet(context);
        if (set.contains(clubId)) {
            set.remove(clubId);
            saveJoinedSet(context, set);
            Set<String> left = getLeftSet(context);
            left.add(clubId);
            saveLeftSet(context, left);
            setMemberDelta(context, clubId, getMemberDelta(context, clubId) - 1);
        }
    }

    public static int getAdjustedMemberCount(Context context, Club club) {
        if (club == null) return 0;
        if (context == null) return Math.max(0, club.getMemberCount());
        return Math.max(0, club.getMemberCount() + getMemberDelta(context, club.getId()));
    }

    public static int getJoinedClubsCount(Context context) {
        if (context == null) return 0;
        return getJoinedSet(context).size();
    }
}

