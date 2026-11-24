
package com.example.courtmate.ui.main;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.courtmate.R;
import com.example.courtmate.ui.base.BaseActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Giữ nguyên cách xử lý khoảng cách thanh điều hướng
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

        // Lấy NavController
        NavHostFragment navHost =
                (NavHostFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.nav_host_fragment);

        NavController navController = navHost.getNavController();

        BottomNavigationView bottomNav =
                findViewById(R.id.bottom_nav);

        // Xử lý khi bấm các tab bên dưới
        bottomNav.setOnItemSelectedListener(item -> {

            int destinationId = item.getItemId();

            NavDestination current =
                    navController.getCurrentDestination();

            if (current != null && current.getId() == destinationId) {
                return true;
            }

            // Nếu trang đã tồn tại trong Back Stack thì quay về trang đó
            boolean popped = navController.popBackStack(
                    destinationId, false
            );

            // Nếu chưa tồn tại thì mở trang tương ứng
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

        // Cập nhật trạng thái biểu tượng đang được chọn
        navController.addOnDestinationChangedListener(
                (controller, destination, arguments) -> {

                    int destinationId = destination.getId();

                    if (bottomNav.getMenu().findItem(destinationId) != null
                            && bottomNav.getSelectedItemId() != destinationId) {

                        bottomNav.setSelectedItemId(destinationId);
                    }
                }
        );
    }
}
