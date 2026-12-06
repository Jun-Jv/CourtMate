package com.example.courtmate.repository;

import android.content.Context;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.utils.LocationUtils;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VenueRepository {

    private final AppDatabase db;
    private final Handler mainHandler;

    public interface Callback<T> {
        void onResult(T result);
    }

    public VenueRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public LiveData<List<AppDatabase.SanField>> observeAllFields() {
        return db.fieldDao().observeAll();
    }

    public static List<AppDatabase.SanField> sortFieldsByDistance(
            List<AppDatabase.SanField> fields,
            Location origin
    ) {
        List<AppDatabase.SanField> sorted = fields == null
                ? new ArrayList<>()
                : new ArrayList<>(fields);
        if (origin == null || !isValidCoordinate(origin.getLatitude(), origin.getLongitude())) {
            return sorted;
        }

        sorted.sort((first, second) -> Double.compare(
                distanceTo(first, origin),
                distanceTo(second, origin)
        ));
        return sorted;
    }

    public static List<AppDatabase.SanField> filterFieldsByArea(
            List<AppDatabase.SanField> fields,
            String area
    ) {
        List<AppDatabase.SanField> matches = new ArrayList<>();
        String normalizedArea = normalizeLocationText(area);
        if (fields == null || normalizedArea.isEmpty()) {
            return matches;
        }

        for (AppDatabase.SanField field : fields) {
            if (field != null
                    && normalizeLocationText(field.address).contains(normalizedArea)) {
                matches.add(field);
            }
        }
        return matches;
    }

    private static double distanceTo(AppDatabase.SanField field, Location origin) {
        Double distance = distanceKm(origin, field);
        return distance != null ? distance : Double.POSITIVE_INFINITY;
    }

    public static Double distanceKm(Location origin, AppDatabase.SanField field) {
        if (origin == null
                || field == null
                || !isValidCoordinate(origin.getLatitude(), origin.getLongitude())
                || !isValidCoordinate(field.latitude, field.longitude)) {
            return null;
        }
        return LocationUtils.calculateDistance(
                origin.getLatitude(),
                origin.getLongitude(),
                field.latitude,
                field.longitude
        );
    }

    private static boolean isValidCoordinate(double latitude, double longitude) {
        return Double.isFinite(latitude)
                && Double.isFinite(longitude)
                && latitude >= -90
                && latitude <= 90
                && longitude >= -180
                && longitude <= 180
                && !(latitude == 0 && longitude == 0);
    }

    public static String normalizeLocationText(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "";
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
        return normalized;
    }

    public void getFieldById(int sanId, Callback<AppDatabase.SanField> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase.SanField field = db.fieldDao().getById(sanId);
            mainHandler.post(() -> callback.onResult(field));
        });
    }

    public void getTimeSlotsForVenue(int sanId, Callback<List<AppDatabase.TimeSlot>> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<AppDatabase.TimeSlot> slots = db.timeSlotDao().getBySan(sanId);
            mainHandler.post(() -> callback.onResult(slots));
        });
    }
}
