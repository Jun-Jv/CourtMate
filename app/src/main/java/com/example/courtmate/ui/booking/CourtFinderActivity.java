package com.example.courtmate.ui.booking;

import android.Manifest;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.example.courtmate.R;
import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.repository.VenueRepository;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.ui.pathfinding.PathfindingActivity;
import com.example.courtmate.ui.profile.ProfileStore;
import com.example.courtmate.utils.CourtBookingStore;
import com.example.courtmate.utils.LocationUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CourtFinderActivity extends BaseActivity {

    private final List<AppDatabase.SanField> allFields = new ArrayList<>();
    private VenueRepository venueRepository;
    private LinearLayout courtsContainer;
    private EditText etSearch;
    private TextView tvLocationStatus;
    private TextView tvEmpty;
    private Location currentLocation;
    private String profileArea = "";

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        if (LocationUtils.hasLocationPermission(this)) {
                            fetchCurrentLocation();
                        } else {
                            useProfileAreaFallback();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_court_finder);

        courtsContainer = findViewById(R.id.layoutCourtFinderList);
        etSearch = findViewById(R.id.etCourtFinderSearch);
        tvLocationStatus = findViewById(R.id.tvCourtFinderLocationStatus);
        tvEmpty = findViewById(R.id.tvCourtFinderEmpty);

        ImageButton btnBack = findViewById(R.id.btnBackCourtFinder);
        btnBack.setOnClickListener(v -> finish());

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderCourts();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        venueRepository = new VenueRepository(this);
        venueRepository.observeAllFields().observe(this, fields -> {
            allFields.clear();
            if (fields != null) {
                allFields.addAll(fields);
            }
            renderCourts();
        });

        tvLocationStatus.setText(R.string.court_finder_status_loading);
        requestLocationOrFallback();
    }

    private void requestLocationOrFallback() {
        if (LocationUtils.hasLocationPermission(this)) {
            fetchCurrentLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void fetchCurrentLocation() {
        LocationUtils.getCurrentLocation(this, location -> runOnUiThread(() -> {
            if (location != null
                    && isValidCoordinate(location.getLatitude(), location.getLongitude())) {
                currentLocation = location;
                profileArea = "";
                tvLocationStatus.setText(R.string.court_finder_status_gps);
            } else {
                useProfileAreaFallback();
                return;
            }
            renderCourts();
        }));
    }

    private void useProfileAreaFallback() {
        currentLocation = null;
        profileArea = ProfileStore.getLocation(this);
        if (profileArea != null) {
            profileArea = profileArea.trim();
        }
        renderCourts();
    }

    private void renderCourts() {
        if (courtsContainer == null) {
            return;
        }

        List<AppDatabase.SanField> candidates = new ArrayList<>(allFields);
        if (currentLocation != null) {
            candidates = VenueRepository.sortFieldsByDistance(candidates, currentLocation);
            tvLocationStatus.setText(R.string.court_finder_status_gps);
        } else if (profileArea != null && !profileArea.isEmpty()) {
            List<AppDatabase.SanField> areaMatches =
                    VenueRepository.filterFieldsByArea(candidates, profileArea);
            if (areaMatches.isEmpty()) {
                tvLocationStatus.setText(getString(
                        R.string.court_finder_status_area_no_match,
                        profileArea
                ));
            } else {
                candidates = areaMatches;
                tvLocationStatus.setText(getString(
                        R.string.court_finder_status_area,
                        profileArea
                ));
            }
        } else {
            tvLocationStatus.setText(R.string.court_finder_status_no_area);
        }

        String query = VenueRepository.normalizeLocationText(etSearch.getText().toString());
        List<AppDatabase.SanField> visibleFields = new ArrayList<>();
        for (AppDatabase.SanField field : candidates) {
            if (field != null && matchesSearch(field, query)) {
                visibleFields.add(field);
            }
        }

        courtsContainer.removeAllViews();
        for (AppDatabase.SanField field : visibleFields) {
            courtsContainer.addView(createCourtItem(field));
        }

        tvEmpty.setVisibility(visibleFields.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private View createCourtItem(AppDatabase.SanField field) {
        View item = getLayoutInflater().inflate(
                R.layout.item_court_finder,
                courtsContainer,
                false
        );

        TextView tvName = item.findViewById(R.id.tvCourtFinderName);
        TextView tvType = item.findViewById(R.id.tvCourtFinderType);
        TextView tvAddress = item.findViewById(R.id.tvCourtFinderAddress);
        TextView tvHours = item.findViewById(R.id.tvCourtFinderHours);
        TextView tvPrice = item.findViewById(R.id.tvCourtFinderPrice);
        TextView tvDistance = item.findViewById(R.id.tvCourtFinderDistance);
        MaterialButton btnDirections = item.findViewById(R.id.btnCourtFinderDirections);
        MaterialButton btnBook = item.findViewById(R.id.btnCourtFinderBook);

        tvName.setText(safeText(field.name));
        tvType.setText(safeText(field.type));
        tvAddress.setText(safeText(field.address));
        tvHours.setText(getString(
                R.string.court_finder_hours,
                safeText(field.openTime),
                safeText(field.closeTime)
        ));
        tvPrice.setText(getString(
                R.string.court_finder_price,
                CourtBookingStore.formatVnd(field.price)
        ));
        tvDistance.setText(formatDistance(field));

        btnDirections.setOnClickListener(v -> openDirections(field));
        btnBook.setOnClickListener(v -> openBooking(field));
        return item;
    }

    private String formatDistance(AppDatabase.SanField field) {
        Double distanceKm = VenueRepository.distanceKm(currentLocation, field);
        if (distanceKm == null) {
            return getString(R.string.court_finder_distance_unavailable);
        }
        if (distanceKm < 1.0) {
            return getString(
                    R.string.court_finder_distance_meters,
                    Math.round(distanceKm * 1000.0)
            );
        }
        return getString(
                R.string.court_finder_distance_km,
                String.format(Locale.getDefault(), "%.1f", distanceKm)
        );
    }

    private void openDirections(AppDatabase.SanField field) {
        Intent intent = new Intent(this, PathfindingActivity.class);
        intent.putExtra(PathfindingActivity.EXTRA_DEST_LAT, field.latitude);
        intent.putExtra(PathfindingActivity.EXTRA_DEST_LON, field.longitude);
        intent.putExtra(PathfindingActivity.EXTRA_DEST_NAME, field.name);
        startActivity(intent);
    }

    private void openBooking(AppDatabase.SanField field) {
        Intent intent = new Intent(this, BookCourtActivity.class);
        intent.putExtra(BookCourtActivity.EXTRA_VENUE_NAME, field.name);
        intent.putExtra(BookCourtActivity.EXTRA_VENUE_ADDRESS, field.address);
        intent.putExtra(BookCourtActivity.EXTRA_LAT, field.latitude);
        intent.putExtra(BookCourtActivity.EXTRA_LON, field.longitude);
        startActivity(intent);
    }

    private boolean matchesSearch(AppDatabase.SanField field, String normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            return true;
        }
        String searchableText = VenueRepository.normalizeLocationText(
                safeText(field.name) + " " + safeText(field.type) + " " + safeText(field.address)
        );
        return searchableText.contains(normalizedQuery);
    }

    private String safeText(String value) {
        return value != null ? value : "";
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
}
