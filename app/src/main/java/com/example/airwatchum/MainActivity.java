package com.example.airwatchum;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.airwatchum.model.Report;
import com.example.airwatchum.util.FirestoreReportRepository;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

import java.util.List;

/** Student home: the logged-in student's own reports, newest first (v2 design). */
public class MainActivity extends AppCompatActivity {

    private final StudentReportAdapter adapter = new StudentReportAdapter(this::openReport);
    private FirestoreReportRepository repository;
    private ProgressBar progress;
    private boolean showingEmpty = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_reports);
        repository = new FirestoreReportRepository();
        bindScreen();
    }

    /** Wires the views of whichever layout is showing right now (list or empty state). */
    private void bindScreen() {
        progress = findViewById(R.id.progress);

        RecyclerView rvReports = findViewById(R.id.report_list);
        if (rvReports != null) {
            rvReports.setLayoutManager(new LinearLayoutManager(this));
            rvReports.setAdapter(adapter);
        }

        View fab = findViewById(R.id.fab_new_report);
        if (fab != null) fab.setOnClickListener(v -> openNewReport());
        View emptyButton = findViewById(R.id.new_report_button);
        if (emptyButton != null) emptyButton.setOnClickListener(v -> openNewReport());

        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        if (nav != null) {
            nav.setSelectedItemId(R.id.nav_reports);
            nav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_map) {
                    startActivity(new Intent(this, MapActivity.class));
                    return true;
                }
                if (id == R.id.nav_profile) {
                    confirmLogout();
                    return true;
                }
                return true;
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Runs again after coming back from the report form, so new reports show up.
        loadReports();
    }

    private void loadReports() {
        if (progress != null) progress.setVisibility(View.VISIBLE);
        repository.getMyReports()
                .addOnSuccessListener(reports -> {
                    if (progress != null) progress.setVisibility(View.GONE);
                    showReports(reports);
                })
                .addOnFailureListener(e -> {
                    if (progress != null) progress.setVisibility(View.GONE);
                    Toast.makeText(this, "Could not load reports: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void showReports(List<Report> reports) {
        boolean empty = reports.isEmpty();
        if (empty != showingEmpty) {
            showingEmpty = empty;
            setContentView(empty ? R.layout.activity_student_empty : R.layout.activity_my_reports);
            bindScreen();
        }
        adapter.setReports(reports);
    }

    private void openReport(Report report) {
        Intent intent = new Intent(this, ReportDetailActivity.class);
        intent.putExtra(ReportDetailActivity.EXTRA_REPORT_ID, report.getId());
        startActivity(intent);
    }

    private void openNewReport() {
        startActivity(new Intent(this, NewReportActivity.class));
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.log_out_confirm)
                .setPositiveButton(R.string.action_log_out, (dialog, which) -> logout())
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void logout() {
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(this, LoginActivity.class);
        // Clear the back stack so Back does not return to this screen.
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
