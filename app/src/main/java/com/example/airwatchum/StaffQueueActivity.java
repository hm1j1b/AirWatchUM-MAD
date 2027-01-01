package com.example.airwatchum;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.airwatchum.model.Report;
import com.example.airwatchum.util.FirestoreReportRepository;
import com.google.firebase.auth.FirebaseAuth;

public class StaffQueueActivity extends AppCompatActivity {

    private final FirestoreReportRepository repository = new FirestoreReportRepository();
    private StaffReportAdapter adapter;
    private ProgressBar progress;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_staff_queue);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        progress = findViewById(R.id.progressQueue);
        tvEmpty = findViewById(R.id.tvEmpty);
        ListView list = findViewById(R.id.listReports);

        adapter = new StaffReportAdapter(this);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) ->
                chooseStatus(adapter.getItem(position)));

        findViewById(R.id.btnRefresh).setOnClickListener(v -> loadReports());
        findViewById(R.id.btnLogout).setOnClickListener(v -> logout());
        findViewById(R.id.btnMap).setOnClickListener(v ->
                startActivity(new Intent(this, MapActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadReports();
    }

    private void loadReports() {
        progress.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        repository.getAllReports()
                .addOnSuccessListener(this, reports -> {
                    progress.setVisibility(View.GONE);
                    adapter.setReports(reports);
                    tvEmpty.setVisibility(reports.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(this, e -> {
                    progress.setVisibility(View.GONE);
                    showError("Could not load reports: " + e.getMessage());
                });
    }

    private void chooseStatus(Report report) {
        String[] labels = {"Open", "In progress", "Fixed"};
        String[] values = {Report.STATUS_OPEN, Report.STATUS_IN_PROGRESS, Report.STATUS_FIXED};

        new AlertDialog.Builder(this)
                .setTitle("Change status")
                .setItems(labels, (dialog, which) -> saveStatus(report, values[which]))
                .show();
    }

    private void saveStatus(Report report, String status) {
        repository.updateStatus(report.getId(), status)
                .addOnSuccessListener(this, unused -> loadReports())
                .addOnFailureListener(this, e ->
                        showError("Could not update: " + e.getMessage()));
    }

    private void logout() {
        FirebaseAuth.getInstance().signOut();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
