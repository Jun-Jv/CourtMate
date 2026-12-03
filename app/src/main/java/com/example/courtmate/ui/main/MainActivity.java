package com.example.courtmate.ui.main;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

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


public class MainActivity extends BaseActivity {

    public static final String EXTRA_OPEN_PLAY = "open_play";
    public static final String EXTRA_SELECTED_SPORT = "selectedSport";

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

        setupNavigationItem(R.id.nav_home_item, R.id.homeFragment, navController);
        setupNavigationItem(R.id.nav_play_item, R.id.playFragment, navController);
        setupNavigationItem(R.id.nav_chat_item, R.id.chatFragment, navController);
        setupNavigationItem(R.id.nav_profile_item, R.id.profileFragment, navController);

        navController.addOnDestinationChangedListener(
                (controller, destination, arguments) ->
                        updateNavigationSelection(destination.getId())
        );

        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null || !intent.getBooleanExtra(EXTRA_OPEN_PLAY, false)) {
            return;
        }

        intent.removeExtra(EXTRA_OPEN_PLAY);

        NavHostFragment navHost =
                (NavHostFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.nav_host_fragment);

        if (navHost == null) {
            return;
        }

        NavController navController = navHost.getNavController();

        Bundle args = new Bundle();
        String sport = intent.getStringExtra(EXTRA_SELECTED_SPORT);
        args.putString("selectedSport", sport != null ? sport : "sport_all");

        navController.popBackStack(R.id.playFragment, true);

        try {
            navController.navigate(R.id.playFragment, args);
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void setupNavigationItem(
            int itemViewId,
            int destinationId,
            NavController navController
    ) {
        findViewById(itemViewId).setOnClickListener(view -> {
            NavDestination current = navController.getCurrentDestination();

            if (current != null && current.getId() == destinationId) {
                return;
            }

            boolean popped = navController.popBackStack(destinationId, false);

            if (!popped) {
                try {
                    NavOptions options = new NavOptions.Builder()
                            .setLaunchSingleTop(true)
                            .build();

                    navController.navigate(destinationId, null, options);
                } catch (IllegalArgumentException e) {
                    return;
                }
            }
        });
    }

    private void updateNavigationSelection(int destinationId) {
        if (destinationId != R.id.homeFragment
                && destinationId != R.id.playFragment
                && destinationId != R.id.chatFragment
                && destinationId != R.id.profileFragment) {
            return;
        }

        setNavigationIconSelected(R.id.nav_home_icon, destinationId == R.id.homeFragment);
        setNavigationIconSelected(R.id.nav_play_icon, destinationId == R.id.playFragment);
        setNavigationIconSelected(R.id.nav_chat_icon, destinationId == R.id.chatFragment);
        setNavigationIconSelected(R.id.nav_profile_icon, destinationId == R.id.profileFragment);
    }

    private void setNavigationIconSelected(int iconViewId, boolean selected) {
        ImageView icon = findViewById(iconViewId);
        icon.setSelected(selected);
        icon.setColorFilter(ContextCompat.getColor(
                this,
                selected ? R.color.nav_active_icon : R.color.nav_icon_inactive
        ));
    }
}