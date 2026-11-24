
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
import com.example.courtmate.model.Club;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ClubsFragment extends Fragment {

    private RecyclerView rvClubs;
    private View tvEmptyClubs;
    private ClubAdapter adapter;

    private List<Club> allClubs;
    private final List<Club> filteredClubs = new ArrayList<>();

    private String currentQuery = "";
    private String currentSport = "sport_all";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_clubs,
                container,
                false
        );

        rvClubs = view.findViewById(R.id.rvClubs);
        tvEmptyClubs = view.findViewById(R.id.tvEmptyClubs);

        rvClubs.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        // Lấy danh sách CLB.
        allClubs = Club.sampleClubs();

        // Khởi tạo Adapter một lần.
        adapter = new ClubAdapter(filteredClubs);
        rvClubs.setAdapter(adapter);

        // Nhận môn thể thao từ PlayFragment.
        Bundle arguments = getParentFragment().getArguments();

        if (arguments != null) {
            currentSport = arguments.getString(
                    "selectedSport",
                    "sport_all"
            );
        }

        // Nhận sự kiện thay đổi bộ lọc.
        getParentFragmentManager().setFragmentResultListener(
                "filter_request",
                getViewLifecycleOwner(),
                (requestKey, bundle) -> {

                    currentSport = bundle.getString(
                            "sport",
                            currentSport
                    );

                    applyFilterAndSearch();
                }
        );

        // Nhận sự kiện tìm kiếm.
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

    private void applyFilterAndSearch() {

        if (allClubs == null || adapter == null) {
            return;
        }

        filteredClubs.clear();

        for (Club club : allClubs) {

            if (club == null) {
                continue;
            }

            // Lọc theo môn thể thao.
            if (!isSameSport(
                    club.getSport(),
                    currentSport
            )) {
                continue;
            }

            // Chuẩn hóa dữ liệu tìm kiếm.
            String name = safeLower(club.getName());
            String description = safeLower(club.getDescription());
            String address = safeLower(club.getAddress());
            String sport = safeLower(club.getSport());

            // Lọc theo từ khóa.
            if (!currentQuery.isEmpty()
                    && !name.contains(currentQuery)
                    && !description.contains(currentQuery)
                    && !address.contains(currentQuery)
                    && !sport.contains(currentQuery)) {

                continue;
            }

            filteredClubs.add(club);
        }

        // Cập nhật danh sách.
        adapter.notifyDataSetChanged();

        // Hiển thị trạng thái danh sách trống.
        tvEmptyClubs.setVisibility(
                filteredClubs.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );

        rvClubs.setVisibility(
                filteredClubs.isEmpty()
                        ? View.GONE
                        : View.VISIBLE
        );
    }

    private String safeLower(String value) {

        return value == null
                ? ""
                : value.trim().toLowerCase(Locale.ROOT);
    }

    // Chuẩn hóa và so sánh môn thể thao.
    private boolean isSameSport(
            String clubSport,
            String selectedSport) {

        if (selectedSport == null) {
            return false;
        }

        String selected = selectedSport
                .trim()
                .toLowerCase(Locale.ROOT);

        String sport = safeLower(clubSport);

        // Hiển thị tất cả CLB.
        if (selected.isEmpty()
                || selected.equals("all")
                || selected.equals("sport_all")) {

            return true;
        }

        switch (selected) {

            case "sport_football":
            case "football":
            case "bóng đá":

                return sport.equals("football")
                        || sport.equals("bóng đá");

            case "sport_badminton":
            case "badminton":
            case "cầu lông":

                return sport.equals("badminton")
                        || sport.equals("cầu lông");

            case "sport_pickleball":
            case "pickleball":

                return sport.equals("pickleball");

            case "sport_volleyball":
            case "volleyball":
            case "bóng chuyền":

                return sport.equals("volleyball")
                        || sport.equals("bóng chuyền");

            default:
                return sport.equals(selected);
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
