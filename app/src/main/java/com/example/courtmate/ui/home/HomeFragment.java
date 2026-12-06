package com.example.courtmate.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.viewpager2.widget.ViewPager2;

import com.example.courtmate.R;
import com.example.courtmate.ui.booking.CourtFinderActivity;
import com.example.courtmate.ui.profile.NotificationsActivity;
import com.example.courtmate.ui.profile.ProfileStore;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class HomeFragment extends Fragment {

    private ViewPager2 bannerPager;
    private ViewPager2.OnPageChangeCallback bannerCallback;

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        TextView welcome = view.findViewById(R.id.tvWelcome);

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        String fallback =
                user != null && user.getDisplayName() != null
                        ? user.getDisplayName()
                        : getString(R.string.default_user_name);

        String fullName = ProfileStore.getFullName(
                requireContext(), fallback
        );

        String firstName;

        if (fullName == null || fullName.trim().isEmpty()) {
            firstName = getString(R.string.default_user_name);
        } else {
            String[] names = fullName.trim().split("\\s+");
            firstName = names[names.length - 1];
        }

        welcome.setText(
                getString(R.string.home_welcome, firstName)
        );

        View btnNotif = view.findViewById(R.id.btnNotifications);
        if (btnNotif != null) {
            btnNotif.setOnClickListener(v -> {
                Intent intent = new Intent(
                        requireContext(),
                        NotificationsActivity.class
                );
                startActivity(intent);
            });
        }

        View btnAvatar = view.findViewById(R.id.btnProfileAvatar);
        if (btnAvatar != null) {
            btnAvatar.setOnClickListener(v ->
                    navigateTo(R.id.profileFragment, null));
        }

        bannerPager = view.findViewById(R.id.vpHomeBanner);
        LinearLayout bannerDots = view.findViewById(R.id.layoutBannerDots);

        if (bannerPager != null && bannerDots != null) {
            BannerAdapter bannerAdapter = new BannerAdapter(
                    () -> {
                        if (isAdded() && getView() != null) {
                            openPlay(getView(), "sport_all");
                        }
                    }
            );

            bannerPager.setAdapter(bannerAdapter);
            bannerPager.setOffscreenPageLimit(3);

            bannerCallback = new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    super.onPageSelected(position);

                    for (int i = 0; i < bannerDots.getChildCount(); i++) {
                        View dot = bannerDots.getChildAt(i);
                        LinearLayout.LayoutParams params =
                                (LinearLayout.LayoutParams) dot.getLayoutParams();

                        if (i == position) {
                            params.width = dp(20);
                            dot.setBackgroundResource(
                                    R.drawable.bg_banner_dot_active
                            );
                        } else {
                            params.width = dp(7);
                            dot.setBackgroundResource(
                                    R.drawable.bg_banner_dot
                            );
                        }

                        dot.setLayoutParams(params);
                    }
                }
            };

            bannerPager.registerOnPageChangeCallback(bannerCallback);
        }

        View cardExplore = view.findViewById(R.id.cardExplore);
        if (cardExplore != null) {
            cardExplore.setOnClickListener(v -> openPlay(v, "sport_all"));
        }

        View cardNearbyCourts = view.findViewById(R.id.cardNearbyCourts);
        if (cardNearbyCourts != null) {
            cardNearbyCourts.setOnClickListener(v ->
                    startActivity(new Intent(requireContext(), CourtFinderActivity.class)));
        }

        View cardAiHome = view.findViewById(R.id.cardHomeAiAssistant);
        if (cardAiHome != null) {
            cardAiHome.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), com.example.courtmate.ui.chat.ai.AiChatActivity.class);
                startActivity(intent);
            });
        }

        View cardFootball = view.findViewById(R.id.cardFootball);
        if (cardFootball != null) {
            cardFootball.setOnClickListener(v -> openPlay(v, "sport_football"));
        }

        View cardBadminton = view.findViewById(R.id.cardBadminton);
        if (cardBadminton != null) {
            cardBadminton.setOnClickListener(v -> openPlay(v, "sport_badminton"));
        }

        View cardPickleball = view.findViewById(R.id.cardPickleball);
        if (cardPickleball != null) {
            cardPickleball.setOnClickListener(v -> openPlay(v, "sport_pickleball"));
        }

        View cardVolleyball = view.findViewById(R.id.cardVolleyball);
        if (cardVolleyball != null) {
            cardVolleyball.setOnClickListener(v -> openPlay(v, "sport_volleyball"));
        }
    }

    private int dp(int value) {
        return (int) (value * requireContext()
                .getResources()
                .getDisplayMetrics()
                .density + 0.5f);
    }

    private void openPlay(View view, String sport) {
        Bundle bundle = new Bundle();
        bundle.putString("selectedSport", sport);
        navigateTo(R.id.playFragment, bundle);
    }

    private void navigateTo(int destinationId, Bundle bundle) {
        if (!isAdded() || getView() == null) {
            return;
        }

        NavController navController = Navigation.findNavController(getView());

        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == R.id.homeFragment) {

            if (bundle == null) {
                navController.navigate(destinationId);
            } else {
                navController.navigate(destinationId, bundle);
            }
        }
    }

    @Override
    public void onDestroyView() {
        if (bannerPager != null && bannerCallback != null) {
            bannerPager.unregisterOnPageChangeCallback(bannerCallback);
        }

        bannerCallback = null;
        bannerPager = null;

        super.onDestroyView();
    }
}
