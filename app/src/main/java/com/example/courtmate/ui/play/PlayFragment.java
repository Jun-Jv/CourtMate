package com.example.courtmate.ui.play;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.RadioGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;
import com.example.courtmate.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

public class PlayFragment extends Fragment {

    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private ImageButton btnFilter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Nạp giao diện chính của PlayFragment
        View view = inflater.inflate(R.layout.fragment_play, container, false);

        // Ánh xạ các thành phần UI
        tabLayout = view.findViewById(R.id.tabLayout);
        viewPager = view.findViewById(R.id.viewPager);
        btnFilter = view.findViewById(R.id.btnFilter);

        // Cài đặt logic
        setupViewPager();
        setupFilterButton();

        return view;
    }

    private void setupViewPager() {
        // Cắm Adapter vào ViewPager2
        PlayPagerAdapter adapter = new PlayPagerAdapter(this);
        viewPager.setAdapter(adapter);

        // Nối TabLayout và ViewPager2
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            if (position == 0) {
                tab.setText(getString(R.string.tab_find_matches)); // "Tìm Kèo"
            } else {
                tab.setText(getString(R.string.tab_clubs_courts)); // "CLB & Sân"
            }
        }).attach();
    }

    private void setupFilterButton() {
        btnFilter.setOnClickListener(v -> {
            // Mở BottomSheet
            BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(requireContext());
            View sheetView = getLayoutInflater().inflate(R.layout.layout_filter_bottom_sheet, null);
            bottomSheetDialog.setContentView(sheetView);

            // Ánh xạ các nhóm bộ lọc bên trong BottomSheet
            ChipGroup chipGroupSport = sheetView.findViewById(R.id.chipGroupSport);
            ChipGroup chipGroupTime = sheetView.findViewById(R.id.chipGroupTime);
            ChipGroup chipGroupSkill = sheetView.findViewById(R.id.chipGroupSkill);
            RadioGroup radioGroupSort = sheetView.findViewById(R.id.radioGroupSort);

            // Nút Áp dụng
            Button btnApply = sheetView.findViewById(R.id.btnApplyFilter);
            btnApply.setOnClickListener(applyView -> {
                // TODO: Sau này bạn sẽ dùng các biến như chipGroupSport.getCheckedChipId()
                // để biết user chọn gì và gọi API Firestore tương ứng ở đây.

                Toast.makeText(requireContext(), getString(R.string.btn_apply) + " thành công!", Toast.LENGTH_SHORT).show();
                bottomSheetDialog.dismiss(); // Đóng bảng
            });

            bottomSheetDialog.show();
        });
    }
}