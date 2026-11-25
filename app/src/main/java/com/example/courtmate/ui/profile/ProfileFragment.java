package com.example.courtmate.ui.profile;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.courtmate.R;
import com.example.courtmate.repository.JoinedMatchRepository;
import com.example.courtmate.ui.auth.SessionManager;
import com.example.courtmate.ui.play.MyBookingsActivity;
import com.example.courtmate.ui.settings.SettingsActivity;
import com.example.courtmate.utils.ClubManager;
import com.example.courtmate.utils.RatingStore;
import com.google.firebase.auth.FacebookAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserInfo;

public class ProfileFragment extends Fragment {

    private JoinedMatchRepository joinedMatchRepository;

    public ProfileFragment() {
        super(R.layout.fragment_profile_new);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        joinedMatchRepository = new JoinedMatchRepository(requireContext());
        requestNotificationPermissionIfNeeded();
        bindHeader(view);
        updateStats(view);
        bindMenu(view);
        bindAvatarEdit(view);
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    private void bindHeader(View root) {
        TextView tvProvider = root.findViewById(R.id.tvProvider);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        int label = providerLabel(user);
        if (label != 0) {
            tvProvider.setText(label);
        } else {
            tvProvider.setVisibility(View.GONE);
        }
    }

    @StringRes
    private int providerLabel(FirebaseUser user) {
        for (UserInfo info : user.getProviderData()) {
            String id = info.getProviderId();
            if (GoogleAuthProvider.PROVIDER_ID.equals(id)) return R.string.profile_signed_in_google;
            if (FacebookAuthProvider.PROVIDER_ID.equals(id))
                return R.string.profile_signed_in_facebook;
        }
        return 0;
    }

    private void updateStats(View root) {
        if (root == null) return;
        int clubs = ClubManager.getJoinedClubsCount(requireContext());
        String rating = RatingStore.getFormattedAverageRating(requireContext());

        bindStat(root.findViewById(R.id.statClubs), String.valueOf(clubs), R.string.profile_stat_clubs);
        bindStat(root.findViewById(R.id.statRating), rating, R.string.profile_stat_rating);

        if (getContext() != null) {
            if (joinedMatchRepository == null) {
                joinedMatchRepository = new JoinedMatchRepository(requireContext());
            }
            joinedMatchRepository.countJoinedMatches(requireContext(), count -> {
                if (isAdded() && getView() != null) {
                    View currentRoot = getView();
                    View statMatches = currentRoot.findViewById(R.id.statMatches);
                    if (statMatches != null) {
                        bindStat(statMatches, String.valueOf(count), R.string.profile_stat_matches);
                    }
                }
            });
        }
    }

    private void bindStat(View stat, String value, @StringRes int label) {
        if (stat == null) return;
        ((TextView) stat.findViewById(R.id.tvStatValue)).setText(value);
        ((TextView) stat.findViewById(R.id.tvStatLabel)).setText(label);
    }

    private void bindMenu(View root) {
        bindRow(root.findViewById(R.id.rowBookings), R.drawable.ic_profile_bookings,
                R.string.profile_my_bookings, false,
                v -> startActivity(new Intent(requireContext(), MyBookingsActivity.class)));

        bindRow(root.findViewById(R.id.rowLanguage), R.drawable.ic_profile_settings,
                R.string.profile_settings, false,
                v -> startActivity(new Intent(requireContext(), SettingsActivity.class)));
        bindRow(root.findViewById(R.id.rowNotifications), R.drawable.ic_profile_notifications,
                R.string.profile_notifications, false,
                v -> startActivity(new Intent(requireContext(), NotificationsActivity.class)));
        bindRow(root.findViewById(R.id.rowHelp), R.drawable.ic_profile_help,
                R.string.profile_help, false,
                v -> startActivity(new Intent(requireContext(), HelpFeedbackActivity.class)));
        bindRow(root.findViewById(R.id.rowLogout), R.drawable.ic_profile_logout,
                R.string.profile_logout, true, v -> SessionManager.logout(requireActivity()));
    }

    private void bindRow(View row, @DrawableRes int icon, @StringRes int title,
                         boolean danger, View.OnClickListener onClick) {
        if (row == null) return;
        ImageView ivIcon = row.findViewById(R.id.ivRowIcon);
        TextView tvTitle = row.findViewById(R.id.tvRowTitle);

        ivIcon.setImageResource(icon);
        tvTitle.setText(title);

        int fg = ContextCompat.getColor(requireContext(),
                danger ? R.color.profile_red : R.color.profile_green);
        int bg = ContextCompat.getColor(requireContext(),
                danger ? R.color.profile_red_soft : R.color.profile_green_soft);
        ivIcon.setImageTintList(ColorStateList.valueOf(fg));
        ivIcon.setBackgroundTintList(ColorStateList.valueOf(bg));
        if (danger) tvTitle.setTextColor(fg);

        row.setOnClickListener(onClick);
    }

    private void comingSoon() {
        Toast.makeText(requireContext(), R.string.profile_coming_soon, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onResume() {
        super.onResume();
        View root = getView();
        if (root != null) {
            applyStoredName(root);
            updateStats(root);
        }
    }

    private void applyStoredName(View root) {
        if (root == null) return;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String fallback = "";
        if (user != null) {
            String name = user.getDisplayName();
            fallback = (name != null && !name.isEmpty()) ? name : String.valueOf(user.getEmail());
        }
        ((TextView) root.findViewById(R.id.tvName))
                .setText(ProfileStore.getFullName(requireContext(), fallback));
    }

    private void bindAvatarEdit(View root) {
        if (root == null) return;
        root.findViewById(R.id.avatarContainer).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), EditProfileActivity.class)));
    }
}
