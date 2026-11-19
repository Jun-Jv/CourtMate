package com.example.courtmate.ui.play;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioGroup;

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
    private EditText edtSearch; // Thêm biến này

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_play, container, false);

        tabLayout = view.findViewById(R.id.tabLayout);
        viewPager = view.findViewById(R.id.viewPager);
        btnFilter = view.findViewById(R.id.btnFilter);
        edtSearch = view.findViewById(R.id.edtSearch); // Ánh xạ

        setupViewPager();
        setupFilterButton();
        setupSearchBar(); // Gọi hàm setup search

        return view;
    }

    private void setupViewPager() {
        PlayPagerAdapter adapter = new PlayPagerAdapter(this);
        viewPager.setAdapter(adapter);

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            if (position == 0) {
                tab.setText(getString(R.string.tab_find_matches));
            } else {
                tab.setText(getString(R.string.tab_clubs_courts));
            }
        }).attach();
    }

    // HÀM XỬ LÝ TÌM KIẾM
    private void setupSearchBar() {
        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Gửi từ khóa xuống cho các Fragment con
                Bundle result = new Bundle();
                result.putString("query", s.toString().trim());
                getChildFragmentManager().setFragmentResult("search_request", result);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupFilterButton() {
        btnFilter.setOnClickListener(v -> {
            BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(requireContext());
            View sheetView = getLayoutInflater().inflate(R.layout.layout_filter_bottom_sheet, null);
            bottomSheetDialog.setContentView(sheetView);

            ChipGroup chipGroupSport = sheetView.findViewById(R.id.chipGroupSport);
            ChipGroup chipGroupTime = sheetView.findViewById(R.id.chipGroupTime);
            ChipGroup chipGroupSkill = sheetView.findViewById(R.id.chipGroupSkill);
            RadioGroup radioGroupSort = sheetView.findViewById(R.id.radioGroupSort);
            Button btnApply = sheetView.findViewById(R.id.btnApplyFilter);

            btnApply.setOnClickListener(applyView -> {
                String selectedSport = "All";
                int sportId = chipGroupSport.getCheckedChipId();
                if (sportId == R.id.chipSportFootball) selectedSport = "Football";
                else if (sportId == R.id.chipSportBadminton) selectedSport = "Badminton";
                else if (sportId == R.id.chipSportPickleball) selectedSport = "Pickleball";
                else if (sportId == R.id.chipSportVolleyball) selectedSport = "Volleyball";

                String selectedTime = "Any Time";
                int timeId = chipGroupTime.getCheckedChipId();
                if (timeId == R.id.chipTimeToday) selectedTime = "Today";
                else if (timeId == R.id.chipTimeTomorrow) selectedTime = "Tomorrow";
                else if (timeId == R.id.chipTimeWeekend) selectedTime = "This Weekend";

                String selectedSkill = "Any Level";
                int skillId = chipGroupSkill.getCheckedChipId();
                if (skillId == R.id.chipSkillBeginner) selectedSkill = "Beginner";
                else if (skillId == R.id.chipSkillIntermediate) selectedSkill = "Intermediate";
                else if (skillId == R.id.chipSkillAdvanced) selectedSkill = "Advanced";

                int selectedSortId = radioGroupSort.getCheckedRadioButtonId();

                Bundle result = new Bundle();
                result.putString("sport", selectedSport);
                result.putString("time", selectedTime);
                result.putString("skill", selectedSkill);
                result.putInt("sort", selectedSortId);

                getChildFragmentManager().setFragmentResult("filter_request", result);
                bottomSheetDialog.dismiss();
            });

            bottomSheetDialog.show();
        });
    }
}