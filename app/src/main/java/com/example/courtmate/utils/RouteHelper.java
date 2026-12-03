package com.example.courtmate.utils;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.courtmate.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RouteHelper {
    private static final String TAG = "RouteHelper";
    private static final String API_KEY = BuildConfig.GRAPHHOPPER_API_KEY;
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(3);
    private static final int MAX_CACHE_ENTRIES = 200;

    private static final Map<String, String> DISTANCE_CACHE =
            new LinkedHashMap<String, String>(MAX_CACHE_ENTRIES, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > MAX_CACHE_ENTRIES;
                }
            };
    private static final Map<String, List<DistanceCallback>> IN_FLIGHT = new LinkedHashMap<>();

    public interface DistanceCallback {
        void onResult(String distanceText);
    }

    public static void getDistanceAsync(
            double startLat,
            double startLon,
            double endLat,
            double endLon,
            DistanceCallback callback
    ) {
        if (callback == null) return;
        if (!isValidCoordinate(startLat, startLon) || !isValidCoordinate(endLat, endLon)) {
            postResult(callback, "-- km");
            return;
        }
        if (API_KEY.trim().isEmpty()) {
            Log.e(TAG, "GraphHopper API key is missing from local.properties");
            postResult(callback, "-- km");
            return;
        }

        String cacheKey = String.format(
                Locale.US,
                "%.6f,%.6f|%.6f,%.6f",
                startLat,
                startLon,
                endLat,
                endLon
        );

        synchronized (DISTANCE_CACHE) {
            String cachedResult = DISTANCE_CACHE.get(cacheKey);
            if (cachedResult != null) {
                postResult(callback, cachedResult);
                return;
            }

            List<DistanceCallback> callbacks = IN_FLIGHT.get(cacheKey);
            if (callbacks != null) {
                callbacks.add(callback);
                return;
            }
            callbacks = new ArrayList<>();
            callbacks.add(callback);
            IN_FLIGHT.put(cacheKey, callbacks);
        }

        EXECUTOR.execute(() -> requestDistance(
                cacheKey,
                startLat,
                startLon,
                endLat,
                endLon
        ));
    }

    private static void requestDistance(
            String cacheKey,
            double startLat,
            double startLon,
            double endLat,
            double endLon
    ) {
        HttpURLConnection connection = null;
        String result = "-- km";
        try {
            String apiUrl = "https://graphhopper.com/api/1/route"
                    + "?point=" + startLat + "," + startLon
                    + "&point=" + endLat + "," + endLon
                    + "&profile=car"
                    + "&points_encoded=false"
                    + "&key=" + URLEncoder.encode(API_KEY, "UTF-8");

            connection = (HttpURLConnection) new URL(apiUrl).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);

            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new IllegalStateException("GraphHopper HTTP " + status);
            }

            StringBuilder response = new StringBuilder();
            try (InputStream stream = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            JSONObject json = new JSONObject(response.toString());
            JSONArray paths = json.getJSONArray("paths");
            double distanceMeters = paths.getJSONObject(0).getDouble("distance");
            if (Double.isFinite(distanceMeters) && distanceMeters >= 0) {
                result = String.format(Locale.getDefault(), "%.1f km", distanceMeters / 1000.0);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to calculate road distance", e);
        } finally {
            if (connection != null) connection.disconnect();
        }

        List<DistanceCallback> callbacks;
        synchronized (DISTANCE_CACHE) {
            callbacks = IN_FLIGHT.remove(cacheKey);
            if (!"-- km".equals(result) && callbacks != null) {
                DISTANCE_CACHE.put(cacheKey, result);
            }
        }
        if (callbacks != null) {
            for (DistanceCallback callback : callbacks) {
                postResult(callback, result);
            }
        }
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

    private static void postResult(DistanceCallback callback, String result) {
        MAIN_HANDLER.post(() -> callback.onResult(result));
    }
}
