
package com.example.courtmate.ui.play;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.Match;
import com.example.courtmate.utils.LocationUtils;
import com.example.courtmate.utils.RouteHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MatchFragment extends Fragment {

    private RecyclerView rvMatches;
    private View tvEmptyMatches;
    private MatchAdapter adapter;

    private List<Match> allMatches;

    private String currentQuery = "";

    private String currentSport = "sport_all";
    private String currentTime = "time_any";
    private String currentSkill = "skill_any";

    private int currentSort = R.id.radioNearest;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_match,
                container,
                false
        );

        rvMatches = view.findViewById(R.id.rvMatches);
        tvEmptyMatches = view.findViewById(R.id.tvEmptyMatches);

        rvMatches.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        // Lấy danh sách trận đấu.
        allMatches = Match.getGlobalMatches();

        // Khởi tạo Adapter.
        adapter = new MatchAdapter(new ArrayList<>());
        rvMatches.setAdapter(adapter);

        // Nhận bộ lọc từ PlayFragment.
        getParentFragmentManager().setFragmentResultListener(
                "filter_request",
                getViewLifecycleOwner(),
                (requestKey, bundle) -> {

                    currentSport = normalizeSport(
                            bundle.getString("sport", "sport_all")
                    );

                    currentTime = bundle.getString(
                            "time",
                            "time_any"
                    );

                    currentSkill = bundle.getString(
                            "skill",
                            "skill_any"
                    );

                    currentSort = bundle.getInt(
                            "sort",
                            R.id.radioNearest
                    );

                    applyFilterAndSearch();
                }
        );

        // Nhận nội dung tìm kiếm.
        getParentFragmentManager().setFragmentResultListener(
                "search_request",
                getViewLifecycleOwner(),
                (requestKey, bundle) -> {

                    currentQuery = bundle.getString(
                            "query",
                            ""
                    ).trim().toLowerCase(Locale.ROOT);

                    applyFilterAndSearch();
                }
        );

        applyFilterAndSearch();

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

    private String safeLower(String value) {

        return value == null
                ? ""
                : value.trim().toLowerCase(Locale.ROOT);
    }

    // Lọc và tìm kiếm trận đấu.
    private void applyFilterAndSearch() {

        if (allMatches == null || adapter == null) {
            return;
        }

        List<Match> filteredList = new ArrayList<>();

        for (Match match : allMatches) {

            if (match == null) {
                continue;
            }

            // 1. Tìm kiếm theo tên trận đấu.
            String title = safeLower(match.getTitle());

            if (!currentQuery.isEmpty()
                    && !title.contains(currentQuery)) {
                continue;
            }

            // 2. Lọc theo môn thể thao.
            if (!isSameSport(
                    match.getSport(),
                    currentSport
            )) {
                continue;
            }

            // 3. Lọc theo thời gian.
            String matchTime = safeLower(match.getTime());

            switch (currentTime) {

                case "time_today":

                    if (!matchTime.contains("today")
                            && !matchTime.contains("hôm nay")) {
                        continue;
                    }

                    break;

                case "time_tomorrow":

                    if (!matchTime.contains("tomorrow")
                            && !matchTime.contains("ngày mai")) {
                        continue;
                    }

                    break;

                case "time_weekend":

                    if (!matchTime.contains("sat")
                            && !matchTime.contains("sun")
                            && !matchTime.contains("thứ 7")
                            && !matchTime.contains("thứ bảy")
                            && !matchTime.contains("chủ nhật")) {
                        continue;
                    }

                    break;
            }

            // 4. Lọc theo trình độ.
            String skill = safeLower(match.getSkillLevel());

            switch (currentSkill) {

                case "skill_beginner":

                    if (!skill.equals("beginner")
                            && !skill.equals("người mới bắt đầu")
                            && !skill.equals("all levels")
                            && !skill.equals("mọi trình độ")) {
                        continue;
                    }

                    break;

                case "skill_intermediate":

                    if (!skill.equals("intermediate")
                            && !skill.equals("trung bình")
                            && !skill.equals("all levels")
                            && !skill.equals("mọi trình độ")) {
                        continue;
                    }

                    break;

                case "skill_advanced":

                    if (!skill.equals("advanced")
                            && !skill.equals("nâng cao")
                            && !skill.equals("all levels")
                            && !skill.equals("mọi trình độ")) {
                        continue;
                    }

                    break;
            }

            filteredList.add(match);
        }

        // 5. Sắp xếp danh sách.

        // Gần nhất đến xa nhất.
        if (currentSort == R.id.radioNearest) {

            filteredList.sort((m1, m2) -> {

                double dist1 = LocationUtils.calculateDistance(
                        RouteHelper.START_LAT,
                        RouteHelper.START_LON,
                        m1.getLatitude(),
                        m1.getLongitude()
                );

                double dist2 = LocationUtils.calculateDistance(
                        RouteHelper.START_LAT,
                        RouteHelper.START_LON,
                        m2.getLatitude(),
                        m2.getLongitude()
                );

                return Double.compare(dist1, dist2);
            });
        }

        // Giá thấp đến cao.
        else if (currentSort == R.id.radioPriceLow) {

            filteredList.sort((m1, m2) ->
                    Double.compare(
                            m1.getPrice(),
                            m2.getPrice()
                    )
            );
        }

        // Giá cao đến thấp.
        else if (currentSort == R.id.radioPriceHigh) {

            filteredList.sort((m1, m2) ->
                    Double.compare(
                            m2.getPrice(),
                            m1.getPrice()
                    )
            );
        }

        // Cập nhật Adapter.
        adapter.updateData(filteredList);

        // Hiển thị thông báo nếu không có trận đấu.
        boolean isEmpty = filteredList.isEmpty();

        tvEmptyMatches.setVisibility(
                isEmpty ? View.VISIBLE : View.GONE
        );

        rvMatches.setVisibility(
                isEmpty ? View.GONE : View.VISIBLE
        );
    }

    // So sánh môn thể thao.
    private boolean isSameSport(
            String matchSport,
            String selectedSport) {

        String sport = safeLower(matchSport);
        String selected = normalizeSport(selectedSport);

        if (selected.equals("sport_all")) {
            return true;
        }

        switch (selected) {

            case "sport_football":
                return sport.equals("football")
                        || sport.equals("bóng đá");

            case "sport_badminton":
                return sport.equals("badminton")
                        || sport.equals("cầu lông");

            case "sport_pickleball":
                return sport.equals("pickleball");

            case "sport_volleyball":
                return sport.equals("volleyball")
                        || sport.equals("bóng chuyền");

            default:
                return false;
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }
}
