package com.example.courtmate.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.SystemClock;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

public class LocationUtils {
    public interface LocationCallback {
        void onLocation(Location location);
    }

    private static Location cachedLocation;
    private static long cachedAtElapsedRealtime;
    private static final long CACHE_TTL_MS = 30_000L;
    private static final long MAX_LAST_LOCATION_AGE_NS = 120_000_000_000L;

    public static boolean hasLocationPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static void getCurrentLocation(Context context, LocationCallback callback) {
        if (callback == null) return;

        if (!isLocationEnabled(context)) {
            callback.onLocation(null);
            return;
        }

        if (cachedLocation != null
                && SystemClock.elapsedRealtime() - cachedAtElapsedRealtime < CACHE_TTL_MS) {
            callback.onLocation(cachedLocation);
            return;
        }

        if (!hasLocationPermission(context)) {
            callback.onLocation(null);
            return;
        }

        com.google.android.gms.location.FusedLocationProviderClient fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(context);
        try {
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (location != null && isFreshLocation(location)) {
                            cacheLocation(location);
                            callback.onLocation(location);
                            return;
                        }

                        CancellationTokenSource tokenSource = new CancellationTokenSource();
                        fusedLocationClient.getCurrentLocation(
                                        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                                        tokenSource.getToken()
                                )
                                .addOnSuccessListener(LocationUtils::cacheLocation)
                                .addOnSuccessListener(callback::onLocation)
                                .addOnFailureListener(e -> callback.onLocation(null));
                    })
                    .addOnFailureListener(e -> callback.onLocation(null));
        } catch (SecurityException e) {
            callback.onLocation(null);
        }
    }

    public static boolean isLocationEnabled(Context context) {
        LocationManager locationManager =
                (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) return false;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return locationManager.isLocationEnabled();
            }
            return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static void cacheLocation(Location location) {
        if (location != null) {
            cachedLocation = location;
            cachedAtElapsedRealtime = SystemClock.elapsedRealtime();
        }
    }

    private static boolean isFreshLocation(Location location) {
        long ageNanos = SystemClock.elapsedRealtimeNanos() - location.getElapsedRealtimeNanos();
        return ageNanos >= 0 && ageNanos <= MAX_LAST_LOCATION_AGE_NS;
    }

    public static double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        int r = 6371;
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return r * c;
    }
}