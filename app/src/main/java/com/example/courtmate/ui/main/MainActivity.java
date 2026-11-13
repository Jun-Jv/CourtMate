package com.example.courtmate.ui.main;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.example.courtmate.R;
import com.example.courtmate.ui.base.BaseActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Khung chứa các tab: chỉ lo NavHost và thanh điều hướng, không chứa logic nghiệp vụ. */
public class MainActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View navCard = findViewById(R.id.nav_card);
        // Lề đáy trong XML (16dp) là lề gốc, phía dưới cộng thêm chiều cao thanh cử chỉ
        int baseBottomMargin =
                ((ViewGroup.MarginLayoutParams) navCard.getLayoutParams()).bottomMargin;

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.host_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, 0);

            ViewGroup.MarginLayoutParams lp =
                    (ViewGroup.MarginLayoutParams) navCard.getLayoutParams();
            lp.bottomMargin = baseBottomMargin + bars.bottom;
            navCard.setLayoutParams(lp);
            return insets;
        });

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        NavController navController = navHost.getNavController();
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        NavigationUI.setupWithNavController(bottomNav, navController);
    }
}