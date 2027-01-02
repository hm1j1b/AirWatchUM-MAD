package com.example.airwatchum;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.airwatchum.model.Report;
import com.example.airwatchum.util.FirestoreReportRepository;
import com.example.airwatchum.util.LocationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

import com.google.firebase.firestore.FirebaseFirestoreException;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.TileSourcePolicy;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.CopyrightOverlay;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.List;

/** Campus map. Staff see pins for all reports, students see pins for their own. */
public class MapActivity extends AppCompatActivity {

    // OpenStreetMap blocks apps that don't say who they are, including the
    // default "com.example..." package name. This name identifies our app.
    private static final String USER_AGENT = "AirWatchUM/1.0 (WIA2007 student project, Universiti Malaya)";

    // Same map pictures as osmdroid's built-in MAPNIK source. MAPNIK ignores
    // USER_AGENT and sends "com.example.airwatchum/1", which gets blocked.
    // The new name also stops old "access blocked" pictures being reused.
    private static final OnlineTileSourceBase OSM_TILES = new XYTileSource(
            "AirWatchOSM", 0, 19, 256, ".png",
            new String[]{"https://tile.openstreetmap.org/"},
            "© OpenStreetMap contributors",
            new TileSourcePolicy(2,
                    TileSourcePolicy.FLAG_NO_BULK
                            | TileSourcePolicy.FLAG_NO_PREVENTIVE
                            | TileSourcePolicy.FLAG_USER_AGENT_MEANINGFUL));

    private static final GeoPoint UM_CENTRE = new GeoPoint(3.1209, 101.6538);

    private MapView map;
    private Marker myMarker;
    private final List<Marker> pins = new ArrayList<>();
    private boolean movedToPin; // so the map only jumps to a pin once

    private final ActivityResultLauncher<String[]> permissionRequest =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (LocationHelper.hasPermission(this)) {
                    showMyLocation();
                } else {
                    showMessage("Location permission is off");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Must be set up before the layout creates the map.
        Configuration.getInstance().load(getApplicationContext(),
                getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(USER_AGENT);

        setContentView(R.layout.activity_campus_map);

        map = findViewById(R.id.map);
        map.setTileSource(OSM_TILES);
        map.setMultiTouchControls(true);
        map.getController().setZoom(16.0);
        map.getController().setCenter(UM_CENTRE);
        // OpenStreetMap requires this credit on the map.
        map.getOverlays().add(new CopyrightOverlay(this));

        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setSelectedItemId(R.id.nav_map);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_reports) {
                finish();
                return true;
            }
            if (id == R.id.nav_profile) {
                confirmLogout();
                return true;
            }
            return true;
        });

        findViewById(R.id.btnMyLocation).setOnClickListener(v -> {
            if (LocationHelper.hasPermission(this)) {
                showMyLocation();
            } else {
                permissionRequest.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION});
            }
        });
    }

    private void loadReports() {
        new FirestoreReportRepository().getAllReports()
                .addOnSuccessListener(this, this::showPins)
                .addOnFailureListener(this, e -> {
                    // Firestore does not let students read everyone's reports.
                    if (isPermissionDenied(e)) {
                        loadMyReports();
                    } else {
                        showLoadError(e);
                    }
                });
    }

    private void loadMyReports() {
        new FirestoreReportRepository().getMyReports()
                .addOnSuccessListener(this, this::showPins)
                .addOnFailureListener(this, this::showLoadError);
    }

    private static boolean isPermissionDenied(Exception e) {
        return e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode()
                == FirebaseFirestoreException.Code.PERMISSION_DENIED;
    }

    private void showLoadError(Exception e) {
        showMessage("Could not load reports: " + e.getMessage());
    }

    private void showPins(List<Report> reports) {
        // Remove the old pins first, because this runs every time the screen opens.
        map.getOverlays().removeAll(pins);
        pins.clear();

        int noLocation = 0;
        for (Report report : reports) {
            // 0,0 means the report was saved without a location.
            if (report.getLatitude() == 0 && report.getLongitude() == 0) {
                noLocation++;
                continue;
            }

            Marker pin = new Marker(map);
            pin.setPosition(new GeoPoint(report.getLatitude(), report.getLongitude()));
            pin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            pin.setTitle(StudentReportAdapter.toLabel(report.getIssueType()));
            pin.setOnMarkerClickListener((marker, mapView) -> {
                Intent intent = new Intent(this, ReportDetailActivity.class);
                intent.putExtra(ReportDetailActivity.EXTRA_REPORT_ID, report.getId());
                startActivity(intent);
                return true;
            });
            map.getOverlays().add(pin);
            pins.add(pin);
        }

        // Reports come newest first, so pins.get(0) is the newest one.
        if (!pins.isEmpty() && !movedToPin) {
            movedToPin = true;
            map.getController().setCenter(pins.get(0).getPosition());
        }
        bindCard(reports);
        map.invalidate();
        if (pins.isEmpty()) {
            showMessage("No pins yet. Reports without location: " + noLocation);
        }
    }

    /** Bottom card: the newest report that has a location. Tapping it opens the report. */
    private void bindCard(List<Report> reports) {
        View card = findViewById(R.id.selected_report_card);
        Report newest = null;
        for (Report report : reports) {
            if (report.getLatitude() != 0 || report.getLongitude() != 0) {
                newest = report;
                break;
            }
        }
        if (newest == null) {
            card.setVisibility(View.GONE);
            return;
        }
        card.setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.card_title))
                .setText(StudentReportAdapter.toLabel(newest.getIssueType()));
        ((TextView) findViewById(R.id.card_building))
                .setText(StudentReportAdapter.orDash(newest.getBuilding()));
        StatusChip.apply(findViewById(R.id.card_status), newest.getStatus());
        ((ImageView) findViewById(R.id.card_icon))
                .setImageResource(StatusChip.iconFor(newest.getIssueType()));
        final String reportId = newest.getId();
        card.setOnClickListener(v -> {
            Intent intent = new Intent(this, ReportDetailActivity.class);
            intent.putExtra(ReportDetailActivity.EXTRA_REPORT_ID, reportId);
            startActivity(intent);
        });
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.log_out_confirm)
                .setPositiveButton(R.string.action_log_out, (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void showMyLocation() {
        new LocationHelper(this).getLastLocation(new LocationHelper.Callback() {
            @Override
            public void onLocation(double latitude, double longitude) {
                if (isDestroyed()) return;
                GeoPoint here = new GeoPoint(latitude, longitude);
                if (myMarker == null) {
                    myMarker = new Marker(map);
                    myMarker.setTitle("You are here");
                    myMarker.setIcon(getDrawable(R.drawable.ic_my_location));
                    myMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
                    // Position 0 keeps the blue dot underneath the report pins.
                    map.getOverlays().add(0, myMarker);
                }
                myMarker.setPosition(here);
                map.getController().animateTo(here);
                map.invalidate();
            }

            @Override
            public void onUnavailable() {
                if (isDestroyed()) return;
                showMessage("Can't find your location. Check that GPS is on.");
            }
        });
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        map.onResume();
        loadReports(); // also runs after coming back, so new reports show up
    }

    @Override
    protected void onPause() {
        map.onPause();
        super.onPause();
    }
}