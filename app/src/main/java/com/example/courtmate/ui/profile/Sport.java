package com.example.courtmate.ui.profile;

import androidx.annotation.StringRes;

import com.example.courtmate.R;

public enum Sport {
    BADMINTON("badminton", R.string.sport_badminton),
    PICKLEBALL("pickleball", R.string.sport_pickleball),
    FOOTBALL("football", R.string.sport_football),
    TENNIS("tennis", R.string.sport_tennis),
    BASKETBALL("basketball", R.string.sport_basketball),
    VOLLEYBALL("volleyball", R.string.sport_volleyball),
    TABLE_TENNIS("table_tennis", R.string.sport_table_tennis),
    RUNNING("running", R.string.sport_running);

    public final String key;
    @StringRes
    public final int label;

    Sport(String key, @StringRes int label) {
        this.key = key;
        this.label = label;
    }

    public static Sport fromKey(String key) {
        for (Sport s : values()) {
            if (s.key.equals(key)) return s;
        }
        return null;
    }
}