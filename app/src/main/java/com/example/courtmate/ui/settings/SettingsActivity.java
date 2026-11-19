package com.example.courtmate.ui.settings;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.courtmate.R;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.LocaleHelper;
import com.example.courtmate.utils.ThemeHelper;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;

public class SettingsActivity extends BaseActivity {

    private static final String PREFS_NAME = "SettingsPrefs";
    private static final String KEY_MATCH_REMINDERS = "notif_match_reminders";
    private static final String KEY_NEW_COURTS = "notif_new_courts";
    private static final String KEY_CLUB_ANNOUNCEMENTS = "notif_club_announcements";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.settingsRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        bindLanguageRows();
        bindAppearanceChips();
        bindNotificationRows();
    }

    private void bindLanguageRows() {
        String current = LocaleHelper.getLanguage(this);
        bindLanguageRow(findViewById(R.id.rowLangEnglish),
                R.string.settings_language_english, "en", current);
        bindLanguageRow(findViewById(R.id.rowLangVietnamese),
                R.string.settings_language_vietnamese, "vi", current);
    }

    private void bindLanguageRow(View row, @StringRes int title, String code, String current) {
        ((TextView) row.findViewById(R.id.tvOptionTitle)).setText(title);
        ((RadioButton) row.findViewById(R.id.radioOption)).setChecked(code.equals(current));

        row.setOnClickListener(v -> {
            if (!code.equals(current)) {
                LocaleHelper.setLanguage(this, code);
                recreate();
            }
        });
    }


    private void bindAppearanceChips() {
        ChipGroup group = findViewById(R.id.chipGroupAppearance);
        String mode = ThemeHelper.getMode(this);
        group.check(ThemeHelper.DARK.equals(mode) ? R.id.chipDark
                : ThemeHelper.LIGHT.equals(mode) ? R.id.chipLight : R.id.chipSystem);

        group.setOnCheckedStateChangeListener((g, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            String newMode = id == R.id.chipDark ? ThemeHelper.DARK
                    : id == R.id.chipLight ? ThemeHelper.LIGHT : ThemeHelper.SYSTEM;
            if (!newMode.equals(ThemeHelper.getMode(this))) {
                ThemeHelper.setMode(this, newMode);
            }
        });
    }

    private void bindNotificationRows() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        bindSwitchRow(findViewById(R.id.rowMatchReminders),
                R.string.settings_notif_match_reminders, KEY_MATCH_REMINDERS, true, prefs);
        bindSwitchRow(findViewById(R.id.rowNewCourts),
                R.string.settings_notif_new_courts, KEY_NEW_COURTS, true, prefs);
        bindSwitchRow(findViewById(R.id.rowClubAnnouncements),
                R.string.settings_notif_club_announcements, KEY_CLUB_ANNOUNCEMENTS, false, prefs);
    }

    private void bindSwitchRow(View row, @StringRes int title, String key,
                               boolean defaultValue, SharedPreferences prefs) {
        ((TextView) row.findViewById(R.id.tvSettingTitle)).setText(title);

        MaterialSwitch toggle = row.findViewById(R.id.switchSetting);
        toggle.setChecked(prefs.getBoolean(key, defaultValue));

        row.setOnClickListener(v -> {
            toggle.toggle();
            prefs.edit().putBoolean(key, toggle.isChecked()).apply();
        });
    }
}