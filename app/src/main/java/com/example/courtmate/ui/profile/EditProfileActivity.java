package com.example.courtmate.ui.profile;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.courtmate.R;
import com.example.courtmate.ui.base.BaseActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EditProfileActivity extends BaseActivity {

    private EditText etName;
    private EditText etPhone;
    private EditText etLocation;
    private ChipGroup chipGroupSports;
    private final List<Sport> selected = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_profile);

        // Chừa chỗ cho thanh hệ thống và bàn phím
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.editProfileRoot), (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnAvatarBadge).setOnClickListener(v ->
                Toast.makeText(this, R.string.profile_coming_soon, Toast.LENGTH_SHORT).show());

        bindFields();

        selected.addAll(ProfileStore.getSports(this));
        chipGroupSports = findViewById(R.id.chipGroupSports);
        renderSportChips();

        findViewById(R.id.btnSave).setOnClickListener(v -> save());
    }

    private void bindFields() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String email = (user != null && user.getEmail() != null) ? user.getEmail() : "";
        String authName = (user != null && user.getDisplayName() != null) ? user.getDisplayName() : "";
        String fallbackName = authName.isEmpty() ? email : authName;

        etName = bindField(findViewById(R.id.fieldName), R.string.edit_profile_full_name,
                ProfileStore.getFullName(this, fallbackName),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, 0);

        // Email lấy từ tài khoản đăng nhập nên chỉ để xem
        EditText etEmail = bindField(findViewById(R.id.fieldEmail), R.string.edit_profile_email,
                email, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, 0);
        etEmail.setEnabled(false);
        etEmail.setTextColor(ContextCompat.getColor(this, R.color.profile_text_secondary));

        etPhone = bindField(findViewById(R.id.fieldPhone), R.string.edit_profile_phone,
                ProfileStore.getPhone(this), InputType.TYPE_CLASS_PHONE, 0);

        etLocation = bindField(findViewById(R.id.fieldLocation), R.string.edit_profile_location,
                ProfileStore.getLocation(this),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                R.drawable.ic_profile_location);

        updateInitial();
    }

    private EditText bindField(View field, @StringRes int label, String value,
                               int inputType, @DrawableRes int icon) {
        ((TextView) field.findViewById(R.id.tvFieldLabel)).setText(label);
        EditText et = field.findViewById(R.id.etField);
        et.setInputType(inputType);
        et.setText(value);
        if (icon != 0) {
            ImageView iv = field.findViewById(R.id.ivFieldIcon);
            iv.setImageResource(icon);
            iv.setVisibility(View.VISIBLE);
        }
        return et;
    }

    private void updateInitial() {
        String name = etName.getText().toString().trim();
        String initial = name.isEmpty() ? "?"
                : new String(Character.toChars(name.codePointAt(0))).toUpperCase(Locale.getDefault());
        ((TextView) findViewById(R.id.tvAvatarInitial)).setText(initial);
    }

    private void renderSportChips() {
        chipGroupSports.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();

        for (Sport sport : selected) {
            Chip chip = (Chip) inflater.inflate(R.layout.item_sport_chip, chipGroupSports, false);
            chip.setText(sport.label);
            chip.setChecked(true);
            chip.setClickable(false);
            chipGroupSports.addView(chip);
        }

        Chip add = (Chip) inflater.inflate(R.layout.item_sport_chip, chipGroupSports, false);
        add.setCheckable(false);
        add.setText(R.string.edit_profile_add_sport);
        add.setChipIconResource(R.drawable.ic_profile_add);
        add.setChipIconVisible(true);
        add.setChipIconTintResource(R.color.profile_green);
        add.setOnClickListener(v -> showSportsDialog());
        chipGroupSports.addView(add);
    }

    private void showSportsDialog() {
        final Sport[] all = Sport.values();
        final String[] labels = new String[all.length];
        final boolean[] checked = new boolean[all.length];
        for (int i = 0; i < all.length; i++) {
            labels[i] = getString(all[i].label);
            checked[i] = selected.contains(all[i]);
        }

        new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_CourtMate_Green)
                .setTitle(R.string.edit_profile_pick_sports)
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton(R.string.edit_profile_done, (d, w) -> {
                    selected.clear();
                    for (int i = 0; i < all.length; i++) {
                        if (checked[i]) selected.add(all[i]);
                    }
                    renderSportChips();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void save() {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, R.string.edit_profile_name_required, Toast.LENGTH_SHORT).show();
            return;
        }
        ProfileStore.save(this, name,
                etPhone.getText().toString().trim(),
                etLocation.getText().toString().trim(),
                selected);
        Toast.makeText(this, R.string.edit_profile_saved, Toast.LENGTH_SHORT).show();
        finish();
    }
}