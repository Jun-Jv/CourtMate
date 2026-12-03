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
import com.example.courtmate.repository.JoinedMatchRepository;
import com.example.courtmate.utils.LocationUtils;
import com.example.courtmate.utils.RouteHelper;

import java.util.ArrayList;
import java.util.Calendar;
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
    private JoinedMatchRepository joinedMatchRepository;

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

        joinedMatchRepository = new JoinedMatchRepository(requireContext());

        rvMatches = view.findViewById(R.id.rvMatches);
        tvEmptyMatches = view.findViewById(R.id.tvEmptyMatches);

        rvMatches.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        allMatches = Match.getGlobalMatches();

        adapter = new MatchAdapter(new ArrayList<>());
        rvMatches.setAdapter(adapter);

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

    private void applyFilterAndSearch() {

        if (allMatches == null || adapter == null) {
            return;
        }

        List<Match> filteredList = new ArrayList<>();

        for (Match match : allMatches) {

            if (match == null) {
                continue;
            }

            String title = safeLower(match.getTitle());

            if (!currentQuery.isEmpty()
                    && !title.contains(currentQuery)) {
                continue;
            }

            if (!isSameSport(
                    match.getSport(),
                    currentSport
            )) {
                continue;
            }

            long startMillis = match.getStartMillis();

            switch (currentTime) {

                case "time_today":

                    if (!isDayOffset(startMillis, 0)) {
                        continue;
                    }

                    break;

                case "time_tomorrow":

                    if (!isDayOffset(startMillis, 1)) {
                        continue;
                    }

                    break;

                case "time_weekend":

                    if (!isWeekend(startMillis)) {
                        continue;
                    }

                    break;
            }

            String skill = safeLower(match.getSkillLevel());

            switch (currentSkill) {

                case "skill_beginner":

                    if (!skill.equals("beginner")
                            && !skill.equals("người mới bắt đầu")) {
                        continue;
                    }

                    break;

                case "skill_intermediate":

                    if (!skill.equals("intermediate")
                            && !skill.equals("trung bình")) {
                        continue;
                    }

                    break;

                case "skill_advanced":

                    if (!skill.equals("advanced")
                            && !skill.equals("nâng cao")) {
                        continue;
                    }

                    break;
            }

            filteredList.add(match);
        }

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
        } else if (currentSort == R.id.radioPriceLow) {

            filteredList.sort((m1, m2) ->
                    Double.compare(
                            m1.getPrice(),
                            m2.getPrice()
                    )
            );
        } else if (currentSort == R.id.radioPriceHigh) {

            filteredList.sort((m1, m2) ->
                    Double.compare(
                            m2.getPrice(),
                            m1.getPrice()
                    )
            );
        }

        adapter.updateData(filteredList);

        tvEmptyMatches.setVisibility(
                filteredList.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );

        rvMatches.setVisibility(
                filteredList.isEmpty()
                        ? View.GONE
                        : View.VISIBLE
        );
    }

    private boolean isDayOffset(long millis, int dayOffset) {
        if (millis <= 0) return false;

        Calendar target = Calendar.getInstance();
        target.add(Calendar.DAY_OF_YEAR, dayOffset);

        Calendar matchDay = Calendar.getInstance();
        matchDay.setTimeInMillis(millis);

        return matchDay.get(Calendar.YEAR) == target.get(Calendar.YEAR)
                && matchDay.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR);
    }

    private boolean isWeekend(long millis) {
        if (millis <= 0) return false;

        Calendar matchDay = Calendar.getInstance();
        matchDay.setTimeInMillis(millis);

        int dow = matchDay.get(Calendar.DAY_OF_WEEK);
        return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY;
    }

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
        if (getContext() != null) {
            if (joinedMatchRepository == null) {
                joinedMatchRepository = new JoinedMatchRepository(requireContext());
            }
            joinedMatchRepository.getActiveJoinedMatchIdsForUser(requireContext(), activeIds -> {
                if (allMatches != null) {
                    for (Match match : allMatches) {
                        match.setJoined(activeIds.contains(match.getId()));
                    }
                }
                applyFilterAndSearch();
            });
        }
    }
}