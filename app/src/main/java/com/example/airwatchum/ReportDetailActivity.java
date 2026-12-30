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

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.airwatchum.model.Report;
import com.example.airwatchum.util.FirestoreReportRepository;

/** Shows one report. Open it with EXTRA_REPORT_ID set to the report's id. */
public class ReportDetailActivity extends AppCompatActivity {

    public static final String EXTRA_REPORT_ID = "report_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_report_detail);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String reportId = getIntent().getStringExtra(EXTRA_REPORT_ID);
        if (reportId == null || reportId.isEmpty()) {
            closeWithMessage("Report not found");
            return;
        }
        loadReport(reportId);
    }

    private void loadReport(String reportId) {
        ProgressBar progress = findViewById(R.id.progress);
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
        setText(R.id.tvStatus, "Status: " + StudentReportAdapter.toLabel(report.getStatus()));
        setText(R.id.tvBuilding, "Building: " + StudentReportAdapter.orDash(report.getBuilding()));
        setText(R.id.tvDate, "Reported: " + StudentReportAdapter.formatDate(report.getCreatedAt()));
        setText(R.id.tvDescription, StudentReportAdapter.orDash(report.getDescription()));

        Bitmap photo = decodePhoto(report.getPhotoBase64());
        if (photo != null) {
            ImageView ivPhoto = findViewById(R.id.ivPhoto);
            ivPhoto.setImageBitmap(photo);
            ivPhoto.setVisibility(View.VISIBLE);
        }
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
