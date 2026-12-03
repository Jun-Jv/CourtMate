package com.example.courtmate.utils;

import android.net.Uri;

public final class GoogleMapsHelper {
    private GoogleMapsHelper() {
    }

    public static Uri directionsUri(double destinationLatitude, double destinationLongitude) {
        return Uri.parse("https://www.google.com/maps/dir/?api=1")
                .buildUpon()
                .appendQueryParameter(
                        "destination",
                        destinationLatitude + "," + destinationLongitude
                )
                .appendQueryParameter("travelmode", "driving")
                .appendQueryParameter("dir_action", "navigate")
                .build();
    }
}
