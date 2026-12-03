package com.example.courtmate.ui.profile;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.NotificationStore;

import java.util.List;

public class NotificationsActivity extends BaseActivity {

    private NotificationAdapter adapter;
    private TextView tvEmpty;
    private TextView tabAll, tabMatches, tabClubs;
    private String currentCategory = "ALL";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        View header = findViewById(R.id.headerNotifications);
        if (header != null) {
            final int baseTop = header.getPaddingTop();
            ViewCompat.setOnApplyWindowInsetsListener(header, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
                v.setPadding(v.getPaddingLeft(), Math.max(baseTop, bars.top + 8), v.getPaddingRight(), v.getPaddingBottom());
                return insets;
            });
        }

        ImageButton btnBack = findViewById(R.id.btnBackNotifications);
        btnBack.setOnClickListener(v -> finish());

        tabAll = findViewById(R.id.tabNotifAll);
        tabMatches = findViewById(R.id.tabNotifMatches);
        tabClubs = findViewById(R.id.tabNotifClubs);
        tvEmpty = findViewById(R.id.tvEmptyNotifications);

        RecyclerView rv = findViewById(R.id.rvNotifications);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter();
        rv.setAdapter(adapter);

        tabAll.setOnClickListener(v -> selectTab("ALL"));
        tabMatches.setOnClickListener(v -> selectTab(AppNotification.CATEGORY_MATCHES));
        tabClubs.setOnClickListener(v -> selectTab(AppNotification.CATEGORY_CLUBS));

        selectTab("ALL");
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshList();
    }

    private void selectTab(String category) {
        currentCategory = category;
        styleChip(tabAll, "ALL".equals(category));
        styleChip(tabMatches, AppNotification.CATEGORY_MATCHES.equals(category));
        styleChip(tabClubs, AppNotification.CATEGORY_CLUBS.equals(category));
        refreshList();
    }

    private void styleChip(TextView chip, boolean selected) {
        float density = getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(100 * density);
        if (selected) {
            bg.setColor(Color.parseColor("#1E9E4A"));
            chip.setTextColor(Color.WHITE);
        } else {
            bg.setColor(Color.WHITE);
            bg.setStroke((int) (1 * density), Color.parseColor("#E5E7EB"));
            chip.setTextColor(Color.parseColor("#374151"));
        }
        chip.setBackground(bg);
    }

    private void refreshList() {
        List<AppNotification> list = NotificationStore.getByCategory(this, currentCategory);
        adapter.setItems(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }
}