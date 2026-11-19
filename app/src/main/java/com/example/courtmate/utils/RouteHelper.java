package com.example.courtmate.utils;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class RouteHelper {

    // API key của bạn lấy từ PathfindingActivity
    private static final String API_KEY = "e3d4523a-2e77-4966-ae44-5a974d4f2550";

    // Tọa độ xuất phát lấy từ PathfindingActivity của bạn
    public static final double START_LAT = 10.870157;
    public static final double START_LON = 106.788644;

    // Cache để lưu kết quả, tránh gọi API nhiều lần cho cùng 1 địa điểm
    private static final Map<String, String> distanceCache = new HashMap<>();

    public interface DistanceCallback {
        void onResult(String distanceText);
    }

    public static void getDistanceAsync(double endLat, double endLon, DistanceCallback callback) {
        String cacheKey = endLat + "," + endLon;

        // Nếu đã tính rồi thì trả về luôn
        if (distanceCache.containsKey(cacheKey)) {
            callback.onResult(distanceCache.get(cacheKey));
            return;
        }

        // Hiển thị tạm "Đang tính..."
        callback.onResult("Đang tính...");

        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                String apiUrl = "https://graphhopper.com/api/1/route"
                        + "?point=" + START_LAT + "," + START_LON
                        + "&point=" + endLat + "," + endLon
                        + "&profile=car"
                        + "&points_encoded=false"
                        + "&key=" + URLEncoder.encode(API_KEY, "UTF-8");

                URL url = new URL(apiUrl);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int status = connection.getResponseCode();
                InputStream stream = (status >= 200 && status < 300)
                        ? connection.getInputStream() : connection.getErrorStream();

                StringBuilder response = new StringBuilder();
                if (stream != null) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();
                }

                if (status < 200 || status >= 300) {
                    throw new Exception("HTTP " + status);
                }

                JSONObject json = new JSONObject(response.toString());
                JSONArray paths = json.getJSONArray("paths");
                JSONObject path = paths.getJSONObject(0);
                double distanceMeters = path.getDouble("distance");

                String resultStr = String.format(Locale.getDefault(), "%.1f km", distanceMeters / 1000.0);

                // Lưu vào cache
                distanceCache.put(cacheKey, resultStr);

                // Trả về UI Thread
                new Handler(Looper.getMainLooper()).post(() -> callback.onResult(resultStr));

            } catch (Exception e) {
                Log.e("RouteHelper", "Lỗi tính khoảng cách: " + e.getMessage());
                new Handler(Looper.getMainLooper()).post(() -> callback.onResult("-- km"));
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }
}