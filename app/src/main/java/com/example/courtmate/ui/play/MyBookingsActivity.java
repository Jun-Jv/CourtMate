package com.example.courtmate.ui.play;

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
import com.example.courtmate.model.BookingItem;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.CourtBookingStore;
import com.google.android.material.tabs.TabLayout;

import java.util.List;

public class MyBookingsActivity extends BaseActivity {

    private BookingAdapter adapter;
    private TextView tvEmptyBookings;
    private boolean showingUpcoming = true;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_bookings);

        View header = findViewById(R.id.headerBookings);
        if (header != null) {
            final int baseTopPadding = header.getPaddingTop();
            ViewCompat.setOnApplyWindowInsetsListener(header, (v, insets) -> {
                Insets statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
                v.setPadding(
                        v.getPaddingLeft(),
                        Math.max(baseTopPadding, statusBars.top + 8),
                        v.getPaddingRight(),
                        v.getPaddingBottom()
                );
                return insets;
            });
        }

        ImageButton btnBack = findViewById(R.id.btnBackBookings);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        tvEmptyBookings = findViewById(R.id.tvEmptyBookings);
        RecyclerView rvBookings = findViewById(R.id.rvBookings);
        rvBookings.setLayoutManager(new LinearLayoutManager(this));

        adapter = new BookingAdapter();
        rvBookings.setAdapter(adapter);

        TabLayout tabBookings = findViewById(R.id.tabBookings);
        tabBookings.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showingUpcoming = tab.getPosition() == 0;
                refreshList();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        refreshList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshList();
    }

    private void refreshList() {
        // SỬA QUAN TRỌNG: Lấy dữ liệu thật đã lưu trong máy từ CourtBookingStore thay vì BookingStore
        List<BookingItem> list = CourtBookingStore.getItemsByTab(this, showingUpcoming);
        adapter.setItems(list);
        tvEmptyBookings.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }
}