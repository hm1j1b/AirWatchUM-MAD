package com.example.airwatchum.util;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LocationHelper {

    public static final double UM_DEFAULT_LAT = 3.1209;
    public static final double UM_DEFAULT_LNG = 101.6538;

    public interface LocationCallbackListener {
        void onLocationResult(double latitude, double longitude, String label, boolean isFallback);
    }

    private final Context appContext;
    private final FusedLocationProviderClient fusedClient;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public LocationHelper(Context context) {
        this.appContext = context.getApplicationContext();
        this.fusedClient = LocationServices.getFusedLocationProviderClient(appContext);
    }

    public boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public void fetchCurrentLocation(@NonNull LocationCallbackListener listener) {
        if (!hasLocationPermission()) {
            deliverResult(listener, UM_DEFAULT_LAT, UM_DEFAULT_LNG, "Universiti Malaya (Default)", true);
            return;
        }

        try {
            fusedClient.getLastLocation()
                    .addOnSuccessListener(lastLocation -> {
                        if (lastLocation != null) {
                            resolveLabelAsync(
                                    lastLocation.getLatitude(),
                                    lastLocation.getLongitude(),
                                    false,
                                    listener
                            );
                        } else {
                            requestSingleUpdate(listener);
                        }
                    })
                    .addOnFailureListener(e -> requestSingleUpdate(listener));
        } catch (SecurityException e) {
            deliverResult(listener, UM_DEFAULT_LAT, UM_DEFAULT_LNG, "Universiti Malaya (Default)", true);
        }
    }

    private void requestSingleUpdate(@NonNull LocationCallbackListener listener) {
        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
                .setMaxUpdates(1)
                .build();

        try {
            fusedClient.requestLocationUpdates(request, new LocationCallback() {
                @Override
                public void onLocationResult(@NonNull LocationResult result) {
                    fusedClient.removeLocationUpdates(this);
                    Location loc = result.getLastLocation();
                    if (loc != null) {
                        resolveLabelAsync(loc.getLatitude(), loc.getLongitude(), false, listener);
                    } else {
                        deliverResult(listener, UM_DEFAULT_LAT, UM_DEFAULT_LNG, "Universiti Malaya (Default)", true);
                    }
                }
            }, Looper.getMainLooper());
        } catch (SecurityException e) {
            deliverResult(listener, UM_DEFAULT_LAT, UM_DEFAULT_LNG, "Universiti Malaya (Default)", true);
        }
    }

    private void resolveLabelAsync(
            double lat,
            double lng,
            boolean isFallback,
            @NonNull LocationCallbackListener listener
    ) {
        ioExecutor.execute(() -> {
            String label = resolveLabelSync(lat, lng);
            deliverResult(listener, lat, lng, label, isFallback);
        });
    }

    public String resolveLabelSync(double lat, double lng) {
        if (!Geocoder.isPresent()) {
            return String.format(Locale.US, "%.5f, %.5f", lat, lng);
        }
        try {
            Geocoder geocoder = new Geocoder(appContext, Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                String feature = addr.getFeatureName();
                String street = addr.getThoroughfare();
                if (feature != null && !feature.isEmpty() && !feature.equals(addr.getSubThoroughfare())) {
                    return feature;
                }
                if (street != null && !street.isEmpty()) {
                    return street;
                }
            }
        } catch (IOException ignored) {
            // Offline or geocoder unavailable; fall back to coordinates
        }
        return String.format(Locale.US, "%.5f, %.5f", lat, lng);
    }

    private void deliverResult(
            @NonNull LocationCallbackListener listener,
            double lat,
            double lng,
            String label,
            boolean isFallback
    ) {
        mainHandler.post(() -> listener.onLocationResult(lat, lng, label, isFallback));
    }

    public void shutdown() {
        ioExecutor.shutdown();
    }
}