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

public class MatchFragment extends Fragment {

    private RecyclerView rvMatches;
    private View tvEmptyMatches;
    private MatchAdapter adapter;
    private List<Match> allMatches;

    // Biến lưu trữ trạng thái hiện tại
    private String currentQuery = "";
    private String currentSport = "All";
    private String currentTime = "Any Time";
    private String currentSkill = "Any Level";
    private int currentSort = R.id.radioNearest;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_match, container, false);

        rvMatches = view.findViewById(R.id.rvMatches);
        tvEmptyMatches = view.findViewById(R.id.tvEmptyMatches);

        rvMatches.setLayoutManager(new LinearLayoutManager(requireContext()));

        allMatches = Match.getGlobalMatches();
        adapter = new MatchAdapter(allMatches);
        rvMatches.setAdapter(adapter);

        // Lắng nghe Bộ lọc
        getParentFragmentManager().setFragmentResultListener("filter_request", getViewLifecycleOwner(), (requestKey, bundle) -> {
            currentSport = bundle.getString("sport", "All");
            currentTime = bundle.getString("time", "Any Time");
            currentSkill = bundle.getString("skill", "Any Level");
            currentSort = bundle.getInt("sort", R.id.radioNearest);
            applyFilterAndSearch();
        });

        // Lắng nghe Tìm kiếm
        getParentFragmentManager().setFragmentResultListener("search_request", getViewLifecycleOwner(), (requestKey, bundle) -> {
            currentQuery = bundle.getString("query", "").toLowerCase();
            applyFilterAndSearch();
        });

        return view;
    }

    private void applyFilterAndSearch() {
        List<Match> filteredList = new ArrayList<>();

        for (Match m : allMatches) {
            // 1. Lọc theo Tìm kiếm (Tên kèo)
            if (!currentQuery.isEmpty() && !m.getTitle().toLowerCase().contains(currentQuery)) continue;

            // 2. Lọc theo Môn
            if (!currentSport.equals("All") && !m.getSport().equalsIgnoreCase(currentSport)) continue;

            // 3. Lọc theo Thời gian
            if (!currentTime.equals("Any Time")) {
                if (currentTime.equals("Today") && !m.getTime().contains("Today")) continue;
                if (currentTime.equals("Tomorrow") && !m.getTime().contains("Tomorrow")) continue;
                if (currentTime.equals("This Weekend") && !m.getTime().contains("Sat") && !m.getTime().contains("Sun")) continue;
            }

            // 4. Lọc theo Trình độ
            if (!currentSkill.equals("Any Level") && !m.getSkillLevel().equalsIgnoreCase(currentSkill)) continue;

            filteredList.add(m);
        }

        // 5. Sắp xếp
        if (currentSort == R.id.radioNearest) {
            filteredList.sort((m1, m2) -> {
                double dist1 = LocationUtils.calculateDistance(RouteHelper.START_LAT, RouteHelper.START_LON, m1.getLatitude(), m1.getLongitude());
                double dist2 = LocationUtils.calculateDistance(RouteHelper.START_LAT, RouteHelper.START_LON, m2.getLatitude(), m2.getLongitude());
                return Double.compare(dist1, dist2);
            });
        }

        adapter.updateData(filteredList);
        tvEmptyMatches.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) adapter.notifyDataSetChanged();
    }
}