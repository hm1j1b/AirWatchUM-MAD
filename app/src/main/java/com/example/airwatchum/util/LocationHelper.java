package com.example.airwatchum.util;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

/** Finds the phone's location. The screen must ask for permission before calling. */
public class LocationHelper {

    public interface Callback {
        void onLocation(double latitude, double longitude);
        void onUnavailable();
    }

    private final Context context;
    private final FusedLocationProviderClient client;

    public LocationHelper(Context context) {
        this.context = context.getApplicationContext();
        this.client = LocationServices.getFusedLocationProviderClient(this.context);
    }

    /** True if the user allowed either precise or approximate location. */
    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission") // checked by hasPermission()
    public void getLastLocation(Callback callback) {
        if (!hasPermission(context)) {
            callback.onUnavailable();
            return;
        }
        // Ask for a fresh position, but give up after 10 seconds.
        CurrentLocationRequest request = new CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setDurationMillis(10_000)
                .build();
        client.getCurrentLocation(request, null)
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        deliver(location, callback);
                    } else {
                        useSavedLocation(callback); // common indoors
                    }
                })
                .addOnFailureListener(e -> useSavedLocation(callback));
    }

    // Falls back to the last position the phone already knows.
    @SuppressLint("MissingPermission")
    private void useSavedLocation(Callback callback) {
        client.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        deliver(location, callback);
                    } else {
                        callback.onUnavailable();
                    }
                })
                .addOnFailureListener(e -> callback.onUnavailable());
    }

    private void deliver(Location location, Callback callback) {
        callback.onLocation(location.getLatitude(), location.getLongitude());
    }
}
