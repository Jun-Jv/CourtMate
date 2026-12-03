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

        allClubs = Club.sampleClubs();

        adapter = new ClubAdapter(filteredClubs);
        rvClubs.setAdapter(adapter);

        Bundle arguments = getParentFragment() != null ? getParentFragment().getArguments() : null;

        if (arguments != null) {
            currentSport = arguments.getString(
                    "selectedSport",
                    "sport_all"
            );
        }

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

    private ClubAdapter adapter;

    private void applyFilterAndSearch() {

        if (allClubs == null || adapter == null) {
            return;
        }

        filteredClubs.clear();

        for (Club club : allClubs) {

            if (club == null) {
                continue;
            }

            if (!isSameSport(
                    club.getSport(),
                    currentSport
            )) {
                continue;
            }

            String name = safeLower(club.getName());
            String description = safeLower(club.getDescription());
            String address = safeLower(club.getAddress());
            String sport = safeLower(club.getSport());

            if (!currentQuery.isEmpty()
                    && !name.contains(currentQuery)
                    && !description.contains(currentQuery)
                    && !address.contains(currentQuery)
                    && !sport.contains(currentQuery)) {

                continue;
            }

            filteredClubs.add(club);
        }

        adapter.notifyDataSetChanged();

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
