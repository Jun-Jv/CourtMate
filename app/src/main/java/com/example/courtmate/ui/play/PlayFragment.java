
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

import java.util.Locale;

public class PlayFragment extends Fragment {

    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private ImageButton btnFilter;
    private EditText edtSearch;

    // Các mã bộ lọc cố định, không phụ thuộc ngôn ngữ.
    private String currentSport = "sport_all";
    private String currentTime = "time_any";
    private String currentSkill = "skill_any";

    private int currentSortId = R.id.radioNearest;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_play,
                container,
                false
        );

        tabLayout = view.findViewById(R.id.tabLayout);
        viewPager = view.findViewById(R.id.viewPager);
        btnFilter = view.findViewById(R.id.btnFilter);
        edtSearch = view.findViewById(R.id.edtSearch);

        // Nhận môn thể thao từ HomeFragment.
        Bundle args = getArguments();

        if (args != null) {
            currentSport = normalizeSport(
                    args.getString("selectedSport", "sport_all")
            );
        }

        setupViewPager();
        setupFilterButton();
        setupSearchBar();

        // Gửi bộ lọc ban đầu đến Fragment con.
        viewPager.post(this::sendFilterResult);

        return view;
    }

    // Chuẩn hóa mã môn thể thao.
    private String normalizeSport(String sport) {

        if (sport == null) {
            return "sport_all";
        }

        switch (sport.trim().toLowerCase(Locale.ROOT)) {

            case "football":
            case "bóng đá":
            case "sport_football":
                return "sport_football";

            case "badminton":
            case "cầu lông":
            case "sport_badminton":
                return "sport_badminton";

            case "pickleball":
            case "sport_pickleball":
                return "sport_pickleball";

            case "volleyball":
            case "bóng chuyền":
            case "sport_volleyball":
                return "sport_volleyball";

            case "all":
            case "sport_all":
            default:
                return "sport_all";
        }
    }

    // Thiết lập ViewPager và tên tab.
    private void setupViewPager() {

        PlayPagerAdapter pagerAdapter = new PlayPagerAdapter(this);
        viewPager.setAdapter(pagerAdapter);

        new TabLayoutMediator(
                tabLayout,
                viewPager,
                (tab, position) -> {

                    if (position == 0) {
                        tab.setText(
                                getString(R.string.tab_find_matches)
                        );
                    } else {
                        tab.setText(
                                getString(R.string.tab_clubs_courts)
                        );
                    }
                }
        ).attach();
    }

    // Gửi bộ lọc đến Fragment con.
    private void sendFilterResult() {

        Bundle result = new Bundle();

        result.putString("sport", currentSport);
        result.putString("time", currentTime);
        result.putString("skill", currentSkill);
        result.putInt("sort", currentSortId);

        getChildFragmentManager().setFragmentResult(
                "filter_request",
                result
        );
    }

    // Thanh tìm kiếm.
    private void setupSearchBar() {

        edtSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count) {

                Bundle result = new Bundle();

                result.putString(
                        "query",
                        s.toString().trim()
                );

                getChildFragmentManager().setFragmentResult(
                        "search_request",
                        result
                );
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // Nút bộ lọc.
    private void setupFilterButton() {

        btnFilter.setOnClickListener(v -> {

            BottomSheetDialog dialog =
                    new BottomSheetDialog(requireContext());

            View sheetView = getLayoutInflater().inflate(
                    R.layout.layout_filter_bottom_sheet,
                    null
            );

            dialog.setContentView(sheetView);

            ChipGroup chipGroupSport =
                    sheetView.findViewById(R.id.chipGroupSport);

            ChipGroup chipGroupTime =
                    sheetView.findViewById(R.id.chipGroupTime);

            ChipGroup chipGroupSkill =
                    sheetView.findViewById(R.id.chipGroupSkill);

            RadioGroup radioGroupSort =
                    sheetView.findViewById(R.id.radioGroupSort);

            Button btnApply =
                    sheetView.findViewById(R.id.btnApplyFilter);

            // Khôi phục môn thể thao đã chọn.
            switch (currentSport) {

                case "sport_football":
                    chipGroupSport.check(R.id.chipSportFootball);
                    break;

                case "sport_badminton":
                    chipGroupSport.check(R.id.chipSportBadminton);
                    break;

                case "sport_pickleball":
                    chipGroupSport.check(R.id.chipSportPickleball);
                    break;

                case "sport_volleyball":
                    chipGroupSport.check(R.id.chipSportVolleyball);
                    break;

                default:
                    chipGroupSport.check(R.id.chipSportAll);
                    break;
            }

            // Khôi phục thời gian.
            switch (currentTime) {

                case "time_today":
                    chipGroupTime.check(R.id.chipTimeToday);
                    break;

                case "time_tomorrow":
                    chipGroupTime.check(R.id.chipTimeTomorrow);
                    break;

                case "time_weekend":
                    chipGroupTime.check(R.id.chipTimeWeekend);
                    break;

                default:
                    chipGroupTime.check(R.id.chipTimeAny);
                    break;
            }

            // Khôi phục trình độ.
            switch (currentSkill) {

                case "skill_beginner":
                    chipGroupSkill.check(R.id.chipSkillBeginner);
                    break;

                case "skill_intermediate":
                    chipGroupSkill.check(R.id.chipSkillIntermediate);
                    break;

                case "skill_advanced":
                    chipGroupSkill.check(R.id.chipSkillAdvanced);
                    break;

                default:
                    chipGroupSkill.check(R.id.chipSkillAny);
                    break;
            }

            // Khôi phục cách sắp xếp.
            radioGroupSort.check(currentSortId);

            btnApply.setOnClickListener(applyView -> {

                // Lấy môn thể thao.
                String selectedSport = "sport_all";

                int sportId = chipGroupSport.getCheckedChipId();

                if (sportId == R.id.chipSportFootball) {
                    selectedSport = "sport_football";

                } else if (sportId == R.id.chipSportBadminton) {
                    selectedSport = "sport_badminton";

                } else if (sportId == R.id.chipSportPickleball) {
                    selectedSport = "sport_pickleball";

                } else if (sportId == R.id.chipSportVolleyball) {
                    selectedSport = "sport_volleyball";
                }

                // Lấy thời gian.
                String selectedTime = "time_any";

                int timeId = chipGroupTime.getCheckedChipId();

                if (timeId == R.id.chipTimeToday) {
                    selectedTime = "time_today";

                } else if (timeId == R.id.chipTimeTomorrow) {
                    selectedTime = "time_tomorrow";

                } else if (timeId == R.id.chipTimeWeekend) {
                    selectedTime = "time_weekend";
                }

                // Lấy trình độ.
                String selectedSkill = "skill_any";

                int skillId = chipGroupSkill.getCheckedChipId();

                if (skillId == R.id.chipSkillBeginner) {
                    selectedSkill = "skill_beginner";

                } else if (skillId == R.id.chipSkillIntermediate) {
                    selectedSkill = "skill_intermediate";

                } else if (skillId == R.id.chipSkillAdvanced) {
                    selectedSkill = "skill_advanced";
                }

                // Lấy cách sắp xếp.
                int selectedSort =
                        radioGroupSort.getCheckedRadioButtonId();

                if (selectedSort == -1) {
                    selectedSort = R.id.radioNearest;
                }

                // Lưu bộ lọc hiện tại.
                currentSport = selectedSport;
                currentTime = selectedTime;
                currentSkill = selectedSkill;
                currentSortId = selectedSort;

                // Gửi kết quả lọc đến Fragment con.
                sendFilterResult();

                dialog.dismiss();
            });

            dialog.show();
        });
    }
}
