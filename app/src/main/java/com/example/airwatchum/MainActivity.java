package com.example.airwatchum;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.airwatchum.model.Report;
import com.example.airwatchum.util.FirestoreReportRepository;
import com.example.airwatchum.util.LocationHelper;
import com.google.firebase.auth.FirebaseAuth;

/** Student home: the logged-in student's own reports, newest first. */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "AirWatchLocation";

    private final StudentReportAdapter adapter = new StudentReportAdapter(this::openReport);
    private FirestoreReportRepository repository;
    private LocationHelper locationHelper;
    private ProgressBar progress;
    private TextView tvEmpty;

    private double latestLat = LocationHelper.UM_DEFAULT_LAT;
    private double latestLng = LocationHelper.UM_DEFAULT_LNG;
    private String latestLabel = "Universiti Malaya (Default)";

    private final ActivityResultLauncher<String> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    fetchLocationForCheck();
                } else {
                    Toast.makeText(this, "Location permission denied; using UM default", Toast.LENGTH_SHORT).show();
                    fetchLocationForCheck(); // Still triggers UM fallback in LocationHelper
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        repository = new FirestoreReportRepository();
        locationHelper = new LocationHelper(this);

        progress = findViewById(R.id.progress);
        tvEmpty = findViewById(R.id.tvEmpty);

        RecyclerView rvReports = findViewById(R.id.rvReports);
        rvReports.setLayoutManager(new LinearLayoutManager(this));
        rvReports.setAdapter(adapter);

        findViewById(R.id.btnNewReport).setOnClickListener(v -> openNewReport());
        findViewById(R.id.btnLogout).setOnClickListener(v -> logout());
        findViewById(R.id.btnCampusMap).setOnClickListener(v ->
                startActivity(new Intent(this, CampusMapActivity.class)));

        ensureLocationPermissionAndFetch();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Runs again after coming back from the report form, so new reports show up.
        loadReports();
    }

    @Override
    protected void onDestroy() {
        if (locationHelper != null) {
            locationHelper.shutdown();
        }
        super.onDestroy();
    }

    private void ensureLocationPermissionAndFetch() {
        if (locationHelper.hasLocationPermission()) {
            fetchLocationForCheck();
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void fetchLocationForCheck() {
        locationHelper.fetchCurrentLocation((lat, lng, label, isFallback) -> {
            latestLat = lat;
            latestLng = lng;
            latestLabel = label;
            Log.d(TAG, "lat=" + lat + ", lng=" + lng + ", label=" + label + ", fallback=" + isFallback);
        });
    }

    private void loadReports() {
        progress.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        repository.getMyReports()
                .addOnSuccessListener(reports -> {
                    progress.setVisibility(View.GONE);
                    adapter.setReports(reports);
                    tvEmpty.setVisibility(reports.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> {
                    progress.setVisibility(View.GONE);
                    Toast.makeText(this, "Could not load reports: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void openReport(Report report) {
        Intent intent = new Intent(this, ReportDetailActivity.class);
        intent.putExtra(ReportDetailActivity.EXTRA_REPORT_ID, report.getId());
        startActivity(intent);
    }

    private void openNewReport() {
        // Opened by name so this compiles before the report form is merged.
        // Afterwards, replace with: new Intent(this, NewReportActivity.class)
        Intent intent = new Intent();
        intent.setClassName(this, "com.example.airwatchum.NewReportActivity");
        intent.putExtra("extra_lat", latestLat);
        intent.putExtra("extra_lng", latestLng);
        intent.putExtra("extra_building", latestLabel);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Report form is not ready yet", Toast.LENGTH_SHORT).show();
        }
    }

    private void logout() {
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(this, LoginActivity.class);
        // Clear the back stack so Back does not return to this screen.
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}