package com.example.courtmate.ui.main;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.EdgeToEdge;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.courtmate.R;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.MatchReminderScheduler;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.concurrent.TimeUnit;

public class MainActivity extends BaseActivity {

    private static final int REQ_POST_NOTIFICATIONS = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQ_POST_NOTIFICATIONS
                );
            }
        }

        View navCard = findViewById(R.id.nav_card);

        int baseBottomMargin =
                ((ViewGroup.MarginLayoutParams) navCard.getLayoutParams()).bottomMargin;

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.host_root), (v, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(bars.left, bars.top, bars.right, 0);

                    ViewGroup.MarginLayoutParams lp =
                            (ViewGroup.MarginLayoutParams) navCard.getLayoutParams();

                    lp.bottomMargin = baseBottomMargin + bars.bottom;
                    navCard.setLayoutParams(lp);

                    return insets;
                }
        );

        NavHostFragment navHost =
                (NavHostFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.nav_host_fragment);

        NavController navController = navHost.getNavController();

        BottomNavigationView bottomNav =
                findViewById(R.id.bottom_nav);

        bottomNav.setOnItemSelectedListener(item -> {

            int destinationId = item.getItemId();

            NavDestination current =
                    navController.getCurrentDestination();

            if (current != null && current.getId() == destinationId) {
                return true;
            }

            boolean popped = navController.popBackStack(
                    destinationId, false
            );

            if (!popped) {
                try {
                    NavOptions options = new NavOptions.Builder()
                            .setLaunchSingleTop(true)
                            .build();

                    navController.navigate(destinationId, null, options);

                } catch (IllegalArgumentException e) {
                    return false;
                }
            }

            return true;
        });

        navController.addOnDestinationChangedListener(
                (controller, destination, arguments) -> {

                    int destinationId = destination.getId();

                    if (bottomNav.getMenu().findItem(destinationId) != null
                            && bottomNav.getSelectedItemId() != destinationId) {

                        bottomNav.setSelectedItemId(destinationId);
                    }
                }
        );

        // Test thông báo ngay: mốc -2h sẽ bắn sau ~1 phút kể từ lúc mở app
        long now = System.currentTimeMillis();
        long testStartMillis = now + TimeUnit.HOURS.toMillis(2) + TimeUnit.MINUTES.toMillis(1);
        MatchReminderScheduler.scheduleReminders(
                this,
                "test_booking_0503_" + now,
                "Court 2 - Indoor (05:03 - 06:03)",
                "Sân cầu lông Tân Bình",
                testStartMillis
        );
    }
}