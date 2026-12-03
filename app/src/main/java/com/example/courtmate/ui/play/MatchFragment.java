package com.example.courtmate.ui.play;

import android.Manifest;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.Match;
import com.example.courtmate.repository.JoinedMatchRepository;
import com.example.courtmate.utils.LocationUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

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
    private Location currentLocation;
    private boolean locationLookupInProgress;
    private boolean locationPromptShown;
    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    permissions -> {
                        if (getContext() == null) return;
                        if (LocationUtils.hasLocationPermission(requireContext())) {
                            fetchCurrentLocation();
                        } else {
                            currentLocation = null;
                            adapter.clearOrigin();
                            applyFilterAndSearch();
                        }
                    }
            );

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
        view.post(this::ensureLocationPermission);

        return view;
    }

    private void ensureLocationPermission() {
        if (getContext() == null) return;
        if (LocationUtils.hasLocationPermission(requireContext())) {
            fetchCurrentLocation();
            return;
        }
        if (locationPromptShown) return;

        locationPromptShown = true;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.location_permission_title)
                .setMessage(R.string.location_permission_message)
                .setPositiveButton(R.string.location_permission_action, (dialog, which) ->
                        locationPermissionLauncher.launch(new String[]{
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                        }))
                .setNegativeButton(R.string.location_permission_cancel, null)
                .show();
    }

    private void fetchCurrentLocation() {
        if (getContext() == null || locationLookupInProgress) return;
        locationLookupInProgress = true;
        LocationUtils.getCurrentLocation(requireContext(), location -> {
            locationLookupInProgress = false;
            if (getContext() == null) return;

            currentLocation = location;
            if (location == null) {
                adapter.clearOrigin();
            } else {
                adapter.setOrigin(location.getLatitude(), location.getLongitude());
            }
            applyFilterAndSearch();
        });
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
            if (currentLocation != null) {
                filteredList.sort((m1, m2) -> Double.compare(
                        distanceForSort(m1, currentLocation),
                        distanceForSort(m2, currentLocation)
                ));
            }
        } else if (currentSort == R.id.radioPriceLow) {

            filteredList.sort((m1, m2) ->
                    Long.compare(m1.getTotalCourtPrice(), m2.getTotalCourtPrice())
            );
        } else if (currentSort == R.id.radioPriceHigh) {

            filteredList.sort((m1, m2) ->
                    Long.compare(m2.getTotalCourtPrice(), m1.getTotalCourtPrice())
            );
        }

        updateEmptyState(filteredList);
    }

    private double distanceForSort(Match match, Location location) {
        if (!isValidCoordinate(match.getLatitude(), match.getLongitude())) {
            return Double.POSITIVE_INFINITY;
        }
        return LocationUtils.calculateDistance(
                location.getLatitude(),
                location.getLongitude(),
                match.getLatitude(),
                match.getLongitude()
        );
    }

    private boolean isValidCoordinate(double latitude, double longitude) {
        return Double.isFinite(latitude)
                && Double.isFinite(longitude)
                && latitude >= -90
                && latitude <= 90
                && longitude >= -180
                && longitude <= 180
                && !(latitude == 0 && longitude == 0);
    }

    private void updateEmptyState(List<Match> filteredList) {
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
            if (LocationUtils.hasLocationPermission(requireContext())) {
                fetchCurrentLocation();
            } else {
                currentLocation = null;
                if (adapter != null) adapter.clearOrigin();
                if (!locationPromptShown) ensureLocationPermission();
            }
            if (joinedMatchRepository == null) {
                joinedMatchRepository = new JoinedMatchRepository(requireContext());
            }
            joinedMatchRepository.getActiveJoinedMatchIdsForUser(requireContext(), activeIds -> {
                if (allMatches != null) {
                    for (Match match : allMatches) {
                        match.syncJoinedState(activeIds.contains(match.getId()));
                    }
                }
                applyFilterAndSearch();
            });
        }
    }
}