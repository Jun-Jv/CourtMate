
package com.example.courtmate.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashSet;
import java.util.Set;

public final class ClubChatManager {

    private static final String PREF_NAME =
            "courtmate_club_chat_storage";

    private ClubChatManager() {
    }

    private static String getUserKey() {

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        return user != null
                ? "joined_chats_" + user.getUid()
                : "joined_chats_guest";
    }

    private static Set<String> getJoinedSet(Context context) {

        SharedPreferences prefs =
                context.getApplicationContext()
                        .getSharedPreferences(
                                PREF_NAME,
                                Context.MODE_PRIVATE
                        );

        return new HashSet<>(
                prefs.getStringSet(
                        getUserKey(),
                        new HashSet<>()
                )
        );
    }

    private static void saveJoinedSet(
            Context context,
            Set<String> set
    ) {

        context.getApplicationContext()
                .getSharedPreferences(
                        PREF_NAME,
                        Context.MODE_PRIVATE
                )
                .edit()
                .putStringSet(getUserKey(), new HashSet<>(set))
                .apply();
    }

    public static boolean isJoined(
            Context context,
            String clubId
    ) {

        return context != null
                && clubId != null
                && getJoinedSet(context).contains(clubId);
    }

    public static void joinChat(
            Context context,
            String clubId
    ) {

        if (context == null || clubId == null) {
            return;
        }

        Set<String> joined = getJoinedSet(context);
        joined.add(clubId);

        saveJoinedSet(context, joined);
    }

    public static void leaveChat(
            Context context,
            String clubId
    ) {

        if (context == null || clubId == null) {
            return;
        }

        Set<String> joined = getJoinedSet(context);
        joined.remove(clubId);

        saveJoinedSet(context, joined);
    }

    // Chỉ đếm các câu lạc bộ đã tham gia nhóm chat
    public static int getJoinedClubChatsCount(Context context) {

        if (context == null) {
            return 0;
        }

        return getJoinedSet(context).size();
    }
}
