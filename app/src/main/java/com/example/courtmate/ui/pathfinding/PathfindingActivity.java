package com.example.courtmate.ui.pathfinding;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.example.courtmate.R;
import com.example.courtmate.ui.base.BaseActivity;
import com.example.courtmate.utils.GoogleMapsHelper;

public class PathfindingActivity extends BaseActivity {

    public static final String EXTRA_DEST_LAT = "dest_lat";
    public static final String EXTRA_DEST_LON = "dest_lon";
    public static final String EXTRA_DEST_NAME = "dest_name";

    private double endLat = 10.869446;
    private double endLon = 106.777218;
    private String endName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getIntent().hasExtra(EXTRA_DEST_LAT)) {
            endLat = getIntent().getDoubleExtra(EXTRA_DEST_LAT, endLat);
            endLon = getIntent().getDoubleExtra(EXTRA_DEST_LON, endLon);
            endName = getIntent().getStringExtra(EXTRA_DEST_NAME);
        }

        openMap();
        finish();
    }

    private void openMap() {
        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                GoogleMapsHelper.directionsUri(endLat, endLon)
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