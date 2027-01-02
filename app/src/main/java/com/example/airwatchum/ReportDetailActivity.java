package com.example.airwatchum;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.airwatchum.model.Report;
import com.example.airwatchum.util.FirestoreReportRepository;
import com.google.android.material.appbar.MaterialToolbar;

/** Shows one report (v2 design). Open it with EXTRA_REPORT_ID set to the report's id. */
public class ReportDetailActivity extends AppCompatActivity {

    public static final String EXTRA_REPORT_ID = "report_id";

    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_detail_v2);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        progress = findViewById(R.id.progress);

        String reportId = getIntent().getStringExtra(EXTRA_REPORT_ID);
        if (reportId == null || reportId.isEmpty()) {
            closeWithMessage("Report not found");
            return;
        }
        loadReport(reportId);
    }

    private void loadReport(String reportId) {
        progress.setVisibility(View.VISIBLE);
        new FirestoreReportRepository().getReport(reportId)
                .addOnSuccessListener(report -> {
                    progress.setVisibility(View.GONE);
                    if (report == null) {
                        closeWithMessage("Report not found");
                    } else {
                        showReport(report);
                    }
                })
                .addOnFailureListener(e -> {
                    progress.setVisibility(View.GONE);
                    closeWithMessage("Could not load report: " + e.getMessage());
                });
    }

    private void showReport(Report report) {
        setText(R.id.tvIssueType, StudentReportAdapter.toLabel(report.getIssueType()));

        TextView chip = findViewById(R.id.tvStatus);
        StatusChip.apply(chip, report.getStatus());

        setText(R.id.tvDescription, StudentReportAdapter.orDash(report.getDescription()));
        setText(R.id.tvBuilding, StudentReportAdapter.orDash(report.getBuilding()));
        setText(R.id.tvDate, StudentReportAdapter.formatDate(report.getCreatedAt()));
        setText(R.id.tvReportNumber, report.getId() == null ? "-" : report.getId());
        setText(R.id.tvLocation, locationText(report));

        Bitmap photo = decodePhoto(report.getPhotoBase64());
        if (photo != null) {
            ImageView ivPhoto = findViewById(R.id.ivPhoto);
            ivPhoto.setImageBitmap(photo);
            ivPhoto.setVisibility(View.VISIBLE);
            findViewById(R.id.photo_hint).setVisibility(View.GONE);
        }
    }

    /** No raw GPS coordinates on screen: just say whether the report has a pin. */
    private String locationText(Report report) {
        if (report.getLatitude() == 0 && report.getLongitude() == 0) {
            return getString(R.string.location_not_attached);
        }
        return getString(R.string.location_pinned);
    }

    /** Returns null if there is no photo or it cannot be read. */
    private static Bitmap decodePhoto(String base64) {
        if (base64 == null || base64.isEmpty()) return null;
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void setText(int viewId, String text) {
        TextView view = findViewById(viewId);
        view.setText(text);
    }

    private void closeWithMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }
}
