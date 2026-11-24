
package com.example.courtmate.ui.pathfinding;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.courtmate.R;
import com.example.courtmate.ui.base.BaseActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;

public class PathfindingActivity extends BaseActivity {

    public static final String EXTRA_DEST_LAT = "dest_lat";
    public static final String EXTRA_DEST_LON = "dest_lon";
    public static final String EXTRA_DEST_NAME = "dest_name";

    private TextView txtResult;
    private Button btnFindRoute;
    private Button btnOpenMap;

    private static final String API_KEY =
            "e3d4523a-2e77-4966-ae44-5a974d4f2550";

    private static final double START_LAT = 10.870157;
    private static final double START_LON = 106.788644;

    private double endLat = 10.869446;
    private double endLon = 106.777218;
    private String endName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pathfinding);

        if (getIntent().hasExtra(EXTRA_DEST_LAT)) {
            endLat = getIntent().getDoubleExtra(EXTRA_DEST_LAT, endLat);
            endLon = getIntent().getDoubleExtra(EXTRA_DEST_LON, endLon);
            endName = getIntent().getStringExtra(EXTRA_DEST_NAME);
        }

        txtResult = findViewById(R.id.txtResult);
        btnFindRoute = findViewById(R.id.btnFindRoute);
        btnOpenMap = findViewById(R.id.btnOpenMap);

        TextView txtDestination = findViewById(R.id.txtDestination);

        if (endName != null && !endName.trim().isEmpty()) {
            txtDestination.setText(endName);
        } else {
            txtDestination.setText(R.string.pathfinding_destination);
        }

        TextView txtCoordinates = findViewById(R.id.txtCoordinates);
        txtCoordinates.setText(endLat + ", " + endLon);

        btnFindRoute.setOnClickListener(v -> findRoute());
        btnOpenMap.setOnClickListener(v -> openMap());
    }

    private void findRoute() {

        if (API_KEY.trim().isEmpty() || API_KEY.equals("YOUR_API_KEY")) {
            txtResult.setText(R.string.pathfinding_api_key_error);
            return;
        }

        btnFindRoute.setEnabled(false);
        btnOpenMap.setEnabled(false);

        txtResult.setText(R.string.pathfinding_loading);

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
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                int status = connection.getResponseCode();

                InputStream stream = (status >= 200 && status < 300)
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                StringBuilder response = new StringBuilder();

                if (stream != null) {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(stream, "UTF-8")
                    );

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();
                }

                if (status < 200 || status >= 300) {
                    throw new IOException("HTTP " + status);
                }

                JSONObject json = new JSONObject(response.toString());
                JSONArray paths = json.getJSONArray("paths");
                JSONObject path = paths.getJSONObject(0);

                double distance = path.getDouble("distance");
                long time = path.getLong("time");

                double distanceKm = distance / 1000.0;
                long minutes = Math.round(time / 60000.0);

                runOnUiThread(() -> {

                    String result = String.format(
                            Locale.getDefault(),
                            getString(R.string.pathfinding_result_success),
                            distanceKm,
                            minutes
                    );

                    txtResult.setText(result);

                    btnFindRoute.setEnabled(true);
                    btnOpenMap.setEnabled(true);
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    txtResult.setText(
                            R.string.pathfinding_route_error
                    );

                    btnFindRoute.setEnabled(true);
                    btnOpenMap.setEnabled(false);

                    Toast.makeText(
                            PathfindingActivity.this,
                            R.string.pathfinding_error_toast,
                            Toast.LENGTH_LONG
                    ).show();
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private void openMap() {

        String mapUrl = "https://www.google.com/maps/dir/?api=1"
                + "&origin=" + START_LAT + "," + START_LON
                + "&destination=" + endLat + "," + endLon
                + "&travelmode=driving";

        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(mapUrl)
        );

        try {
            startActivity(intent);

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    R.string.pathfinding_map_error,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}
