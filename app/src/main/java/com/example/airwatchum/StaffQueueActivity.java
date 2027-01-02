package com.example.airwatchum;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.airwatchum.model.Report;
import com.example.airwatchum.util.FirestoreReportRepository;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

/** Staff queue (v2 design): filter chips, report cards, status update bottom sheet. */
public class StaffQueueActivity extends AppCompatActivity {

    private final FirestoreReportRepository repository = new FirestoreReportRepository();
    private final StaffReportAdapter adapter = new StaffReportAdapter(this::chooseStatus);
    private final List<Report> allReports = new ArrayList<>();

    private ProgressBar progress;
    private String statusFilter = null; // null = All
    private boolean showingEmpty = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_queue_v2);
        bindScreen();
    }

    /** Wires whichever layout is showing (queue or staff empty state). */
    private void bindScreen() {
        progress = findViewById(R.id.progressQueue);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.inflateMenu(R.menu.menu_staff_queue);
            toolbar.setOnMenuItemClickListener(this::onMenuItem);
        }

        RecyclerView list = findViewById(R.id.queue_list);
        if (list != null) {
            list.setLayoutManager(new LinearLayoutManager(this));
            list.setAdapter(adapter);
        }

        ChipGroup chips = findViewById(R.id.status_filters);
        if (chips != null) {
            chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
                statusFilter = statusForChip(checkedIds.isEmpty() ? R.id.chip_all : checkedIds.get(0));
                applyFilter();
            });
        }
    }

    private String statusForChip(int chipId) {
        if (chipId == R.id.chip_open) return Report.STATUS_OPEN;
        if (chipId == R.id.chip_in_progress) return Report.STATUS_IN_PROGRESS;
        if (chipId == R.id.chip_fixed) return Report.STATUS_FIXED;
        return null; // All
    }

    private boolean onMenuItem(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_refresh) {
            loadReports();
            return true;
        }
        if (id == R.id.action_map) {
            startActivity(new Intent(this, MapActivity.class));
            return true;
        }
        if (id == R.id.action_log_out) {
            logout();
            return true;
        }
        return false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadReports();
    }

    private void loadReports() {
        if (progress != null) progress.setVisibility(View.VISIBLE);
        repository.getAllReports()
                .addOnSuccessListener(this, reports -> {
                    if (progress != null) progress.setVisibility(View.GONE);
                    allReports.clear();
                    allReports.addAll(reports);
                    render();
                })
                .addOnFailureListener(this, e -> {
                    if (progress != null) progress.setVisibility(View.GONE);
                    showError("Could not load reports: " + e.getMessage());
                });
    }

    /** Switches between the queue layout and the staff empty state, then applies the filter. */
    private void render() {
        boolean empty = allReports.isEmpty();
        if (empty != showingEmpty) {
            showingEmpty = empty;
            setContentView(empty ? R.layout.activity_staff_empty : R.layout.activity_staff_queue_v2);
            bindScreen();
        }
        applyFilter();
    }

    private void applyFilter() {
        List<Report> shown = new ArrayList<>();
        for (Report report : allReports) {
            if (statusFilter == null || statusFilter.equals(report.getStatus())) {
                shown.add(report);
            }
        }
        adapter.setReports(shown);

        TextView count = findViewById(R.id.report_count);
        if (count != null) {
            count.setText(getString(R.string.reports_count, shown.size()));
        }
    }

    /** Screen 06: choose a status in the bottom sheet, then save it to Firestore. */
    private void chooseStatus(Report report) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = getLayoutInflater().inflate(R.layout.bottom_sheet_update_status, null);
        dialog.setContentView(sheet);

        RadioGroupHolder radio = new RadioGroupHolder(sheet);
        radio.check(report.getStatus());

        sheet.findViewById(R.id.cancel_button).setOnClickListener(v -> dialog.dismiss());
        sheet.findViewById(R.id.save_button).setOnClickListener(v -> {
            String status = radio.selectedStatus();
            dialog.dismiss();
            saveStatus(report, status);
        });

        dialog.show();
    }

    private void saveStatus(Report report, String status) {
        repository.updateStatus(report.getId(), status)
                .addOnSuccessListener(this, unused -> loadReports())
                .addOnFailureListener(this, e ->
                        showError("Could not update: " + e.getMessage()));
    }

    private void logout() {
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

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    /** Thin wrapper around the radio group of the update-status sheet. */
    private static final class RadioGroupHolder {
        private final android.widget.RadioGroup group;

        RadioGroupHolder(View sheet) {
            group = sheet.findViewById(R.id.status_group);
        }

        void check(String status) {
            int id = R.id.radio_open;
            if (Report.STATUS_IN_PROGRESS.equals(status)) id = R.id.radio_in_progress;
            else if (Report.STATUS_FIXED.equals(status)) id = R.id.radio_fixed;
            group.check(id);
        }

        String selectedStatus() {
            int id = group.getCheckedRadioButtonId();
            if (id == R.id.radio_in_progress) return Report.STATUS_IN_PROGRESS;
            if (id == R.id.radio_fixed) return Report.STATUS_FIXED;
            return Report.STATUS_OPEN;
        }
    }
}
