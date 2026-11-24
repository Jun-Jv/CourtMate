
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

        // 1. Hiển thị tên người dùng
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

        // 2. Mở trang thông báo
        view.findViewById(R.id.btnNotifications)
                .setOnClickListener(v -> {
                    Intent intent = new Intent(
                            requireContext(),
                            NotificationsActivity.class
                    );
                    startActivity(intent);
                });

        // 3. Mở trang cá nhân
        view.findViewById(R.id.btnProfileAvatar)
                .setOnClickListener(v ->
                        navigateTo(R.id.profileFragment, null));

        // 4. Khởi tạo 3 banner có thể vuốt
        bannerPager = view.findViewById(R.id.vpHomeBanner);

        LinearLayout bannerDots =
                view.findViewById(R.id.layoutBannerDots);

        BannerAdapter bannerAdapter = new BannerAdapter(
                () -> {
                    if (isAdded() && getView() != null) {
                        openPlay(getView(), "sport_all");
                    }
                }
        );

        bannerPager.setAdapter(bannerAdapter);
        bannerPager.setOffscreenPageLimit(3);

        // Cập nhật dấu chấm khi chuyển banner
        bannerCallback = new ViewPager2.OnPageChangeCallback() {

            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);

                for (int i = 0;
                     i < bannerDots.getChildCount(); i++) {

                    View dot = bannerDots.getChildAt(i);

                    LinearLayout.LayoutParams params =
                            (LinearLayout.LayoutParams)
                                    dot.getLayoutParams();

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

        // 5. Nút khám phá tất cả môn thể thao
        view.findViewById(R.id.cardExplore)
                .setOnClickListener(v ->
                        openPlay(v, "sport_all"));

        // 6. Chọn môn thể thao tương ứng
        view.findViewById(R.id.cardFootball)
                .setOnClickListener(v ->
                        openPlay(v, "sport_football"));

        view.findViewById(R.id.cardBadminton)
                .setOnClickListener(v ->
                        openPlay(v, "sport_badminton"));

        view.findViewById(R.id.cardPickleball)
                .setOnClickListener(v ->
                        openPlay(v, "sport_pickleball"));

        view.findViewById(R.id.cardVolleyball)
                .setOnClickListener(v ->
                        openPlay(v, "sport_volleyball"));
    }

    // 7. Đổi dp sang pixel
    private int dp(int value) {
        return (int) (value * requireContext()
                .getResources()
                .getDisplayMetrics()
                .density + 0.5f);
    }

    // 8. Chuyển sang PlayFragment và truyền mã môn thể thao
    private void openPlay(View view, String sport) {

        Bundle bundle = new Bundle();
        bundle.putString("selectedSport", sport);

        navigateTo(R.id.playFragment, bundle);
    }

    // 9. Điều hướng an toàn
    private void navigateTo(int destinationId, Bundle bundle) {

        if (!isAdded() || getView() == null) {
            return;
        }

        NavController navController =
                Navigation.findNavController(getView());

        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId()
                == R.id.homeFragment) {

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
            bannerPager.unregisterOnPageChangeCallback(
                    bannerCallback
            );
        }

        bannerCallback = null;
        bannerPager = null;

        super.onDestroyView();
    }
}
