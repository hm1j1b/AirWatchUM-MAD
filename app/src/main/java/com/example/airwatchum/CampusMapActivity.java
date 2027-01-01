package com.example.airwatchum;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.airwatchum.model.Report;
import com.example.airwatchum.util.FirestoreReportRepository;
import com.example.airwatchum.util.LocationHelper;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.List;

public class CampusMapActivity extends AppCompatActivity {

    private MapView mapView;
    private FirestoreReportRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().load(
                getApplicationContext(),
                getSharedPreferences("osmdroid", MODE_PRIVATE)
        );
        Configuration.getInstance().setUserAgentValue(
                getPackageName() + "/1.0 (AirWatchUM Android App)"
        );
        setContentView(R.layout.activity_campus_map);

        repository = new FirestoreReportRepository();
        mapView = findViewById(R.id.mapView);
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);

        GeoPoint umCenter = new GeoPoint(LocationHelper.UM_DEFAULT_LAT, LocationHelper.UM_DEFAULT_LNG);
        mapView.getController().setZoom(16.0);
        mapView.getController().setCenter(umCenter);

        findViewById(R.id.fabCenterUm).setOnClickListener(v -> {
            mapView.getController().animateTo(umCenter);
            mapView.getController().setZoom(16.0);
        });

        loadReportPins();
    }

    private void loadReportPins() {
        repository.getAllReports()
                .addOnSuccessListener(this::renderMarkers)
                .addOnFailureListener(e -> Toast.makeText(
                        this,
                        "Could not load map reports: " + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show());
    }

    private void renderMarkers(List<Report> reports) {
        mapView.getOverlays().removeIf(overlay -> overlay instanceof Marker);

        for (Report report : reports) {
            double lat = report.getLatitude();
            double lng = report.getLongitude();
            if (lat == 0.0 && lng == 0.0) {
                continue;
            }

            Marker marker = new Marker(mapView);
            marker.setPosition(new GeoPoint(lat, lng));
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setTitle(report.getIssueType() + " (" + report.getStatus() + ")");
            marker.setSnippet(report.getBuilding());
            marker.setOnMarkerClickListener((m, view) -> {
                m.showInfoWindow();
                Intent intent = new Intent(this, ReportDetailActivity.class);
                intent.putExtra(ReportDetailActivity.EXTRA_REPORT_ID, report.getId());
                startActivity(intent);
                return true;
            });
            mapView.getOverlays().add(marker);
        }

        mapView.invalidate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
            loadReportPins();
        }
    }

    @Override
    protected void onPause() {
        if (mapView != null) {
            mapView.onPause();
        }
        super.onPause();
    }
}
