package com.example.airwatchum;

import android.Manifest;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.airwatchum.ai.IssueClassifier;
import com.example.airwatchum.model.Report;
import com.example.airwatchum.util.FirestoreReportRepository;
import com.example.airwatchum.util.ImageUtil;
import com.example.airwatchum.util.LocationHelper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Form for a student to report campus damage. */
public class NewReportActivity extends AppCompatActivity {

    // Shown to the student. Position 0 means nothing has been chosen yet.
    // The others follow the same order as IssueClassifier.ISSUE_TYPES.
    private static final String[] TYPE_LABELS =
            {"Choose issue type", "Leak", "Broken light", "Litter", "Other"};

    private Spinner spIssueType;
    private ImageView ivPreview;
    private EditText etBuilding;
    private EditText etDescription;
    private Button btnSubmit;
    private ProgressBar progress;

    private String photoBase64;   // stays null until a photo is ready
    private boolean photoLoading; // true while a photo is being compressed
    private int suggestedPosition; // dropdown position the AI last picked, 0 if none

    private TextView tvLocation;
    private double latitude;         // stays 0 if no location is found
    private double longitude;
    private boolean locationLoading; // true while the phone is searching

    // Asks the student to allow location.
    private final ActivityResultLauncher<String[]> locationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (LocationHelper.hasPermission(this)) {
                    findLocation();
                } else {
                    tvLocation.setText("Location not attached (permission off)");
                }
            });

    // Runs photo work in the background so the screen doesn't freeze.
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Opens Android's photo picker and receives the chosen photo.
    private final ActivityResultLauncher<PickVisualMediaRequest> photoPicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri == null) return; // the student closed the picker
                preparePhoto(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_new_report);

        // Keep the form clear of the system bars and the keyboard.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // Fill the dropdown with the labels.
        spIssueType = findViewById(R.id.spIssueType);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, TYPE_LABELS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spIssueType.setAdapter(adapter);

        // Show images only in the picker.
        ivPreview = findViewById(R.id.ivPreview);
        findViewById(R.id.btnPickPhoto).setOnClickListener(v -> photoPicker.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        etBuilding = findViewById(R.id.etBuilding);
        etDescription = findViewById(R.id.etDescription);
        progress = findViewById(R.id.progress);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnSubmit.setOnClickListener(v -> submit());

        tvLocation = findViewById(R.id.tvLocation);
        if (LocationHelper.hasPermission(this)) {
            findLocation();
        } else if (savedInstanceState == null) {
            locationPermission.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    private void findLocation() {
        locationLoading = true;
        tvLocation.setText("Finding your location...");
        new LocationHelper(this).getLastLocation(new LocationHelper.Callback() {
            @Override
            public void onLocation(double lat, double lng) {
                locationLoading = false;
                latitude = lat;
                longitude = lng;
                tvLocation.setText("Location attached");
            }

            @Override
            public void onUnavailable() {
                locationLoading = false;
                tvLocation.setText("Location not attached (check GPS)");
            }
        });
    }

    private void submit() {
        int typePosition = spIssueType.getSelectedItemPosition();
        String building = etBuilding.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        // Stop early if something is missing.
        if (photoLoading) {
            showMessage("Photo is still loading");
            return;
        }
        if (locationLoading) {
            showMessage("Still finding your location");
            return;
        }
        if (typePosition == 0) {
            showMessage("Choose an issue type");
            return;
        }
        if (building.isEmpty()) {
            etBuilding.setError("Enter the building");
            etBuilding.requestFocus();
            return;
        }
        if (description.isEmpty()) {
            etDescription.setError("Describe the problem");
            etDescription.requestFocus();
            return;
        }

        Report report = new Report();
        // Minus 1 because position 0 is the "Choose issue type" label.
        report.setIssueType(IssueClassifier.ISSUE_TYPES.get(typePosition - 1));
        report.setBuilding(building);
        report.setDescription(description);
        report.setPhotoBase64(photoBase64); // null if no photo, which is allowed
        report.setLatitude(latitude);
        report.setLongitude(longitude);

        setSaving(true);
        new FirestoreReportRepository().createReport(report)
                .addOnSuccessListener(this, id -> {
                    showMessage("Report submitted");
                    finish(); // back to the list, which reloads itself
                })
                .addOnFailureListener(this, e -> {
                    setSaving(false);
                    Log.e("NewReport", "Could not save report", e);
                    showMessage("Could not submit: " + e.getMessage());
                });
    }

    // Disables Submit while saving, so one report can't be sent twice.
    private void setSaving(boolean saving) {
        btnSubmit.setEnabled(!saving);
        progress.setVisibility(saving ? View.VISIBLE : View.GONE);
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void preparePhoto(Uri uri) {
        photoLoading = true;
        executor.execute(() -> {
            try {
                Bitmap bitmap = ImageUtil.loadBitmap(this, uri);
                String text = ImageUtil.toBase64(bitmap);
                // Only the main thread may update the screen.
                runOnUiThread(() -> {
                    photoLoading = false;
                    photoBase64 = text;
                    ivPreview.setImageBitmap(bitmap);
                    ivPreview.setVisibility(View.VISIBLE);
                    Log.d("NewReport", "Photo ready, characters: " + text.length());
                    suggestType(bitmap, text);
                });
            } catch (Exception e) {
                Log.e("NewReport", "Could not read photo", e);
                runOnUiThread(() -> {
                    photoLoading = false;
                    showMessage("Could not read that photo");
                });
            }
        });
    }

    // Asks the AI for an issue type. The student can always change it.
    private void suggestType(Bitmap bitmap, String forPhoto) {
        IssueClassifier.suggest(bitmap, new IssueClassifier.Callback() {
            @Override
            public void onSuggestion(String issueType) {
                // Ignore late answers: screen closed, or a newer photo was chosen.
                if (isDestroyed() || forPhoto != photoBase64) return;
                Log.d("NewReport", "AI suggested: " + issueType);

                // Don't overwrite a type the student chose themselves.
                int current = spIssueType.getSelectedItemPosition();
                if (current != 0 && current != suggestedPosition) return;

                // Plus 1 because position 0 is the "Choose issue type" label.
                suggestedPosition = IssueClassifier.ISSUE_TYPES.indexOf(issueType) + 1;
                spIssueType.setSelection(suggestedPosition);
                showMessage("Suggested: " + TYPE_LABELS[suggestedPosition]
                        + ". Change it if wrong.");
            }

            @Override
            public void onError(Exception e) {
                if (isDestroyed() || forPhoto != photoBase64) return;
                Log.e("NewReport", "AI suggestion failed", e);
                showMessage("No suggestion. Choose the type yourself.");
            }
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}







