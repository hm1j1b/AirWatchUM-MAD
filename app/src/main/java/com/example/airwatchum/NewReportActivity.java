package com.example.airwatchum;

import android.Manifest;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.airwatchum.ai.IssueClassifier;
import com.example.airwatchum.model.Report;
import com.example.airwatchum.util.FirestoreReportRepository;
import com.example.airwatchum.util.ImageUtil;
import com.example.airwatchum.util.LocationHelper;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Form for a student to report campus damage (v2 design). */
public class NewReportActivity extends AppCompatActivity {

    // Shown to the student. Position 0 means nothing has been chosen yet.
    // The others follow the same order as IssueClassifier.ISSUE_TYPES.
    private static final String[] TYPE_LABELS =
            {"Choose issue type", "Leak", "Broken light", "Litter", "Other"};

    private MaterialAutoCompleteTextView issueTypeInput;
    private MaterialAutoCompleteTextView etBuilding;
    private EditText etDescription;
    private ImageView ivPreview;
    private View photoHint;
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
        setContentView(R.layout.activity_new_report_v2);

        // Close button (full-screen dialog style)
        findViewById(R.id.close_button).setOnClickListener(v -> finish());

        // Issue type dropdown (AI can pre-select it)
        issueTypeInput = findViewById(R.id.issue_type_input);
        issueTypeInput.setSimpleItems(Arrays.copyOfRange(TYPE_LABELS, 1, TYPE_LABELS.length));

        // Building: free text with campus suggestions
        etBuilding = findViewById(R.id.building_input);
        etBuilding.setSimpleItems(getResources().getStringArray(R.array.um_buildings));

        // Photo tile: tap to pick, preview replaces the placeholder icon
        ivPreview = findViewById(R.id.ivPhoto);
        photoHint = findViewById(R.id.photo_hint);
        findViewById(R.id.photo_tile).setOnClickListener(v -> photoPicker.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        etDescription = findViewById(R.id.description_input);
        progress = findViewById(R.id.progress);
        btnSubmit = findViewById(R.id.submit_button);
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

    /** 0 = nothing chosen yet, otherwise the index in TYPE_LABELS. */
    private int selectedTypePosition() {
        String text = issueTypeInput.getText() == null ? "" : issueTypeInput.getText().toString().trim();
        int pos = Arrays.asList(TYPE_LABELS).indexOf(text);
        return Math.max(pos, 0);
    }

    private void submit() {
        int typePosition = selectedTypePosition();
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
            issueTypeInput.requestFocus();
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
                    photoHint.setVisibility(View.GONE);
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
                int current = selectedTypePosition();
                if (current != 0 && current != suggestedPosition) return;

                // Plus 1 because position 0 is the "Choose issue type" label.
                suggestedPosition = IssueClassifier.ISSUE_TYPES.indexOf(issueType) + 1;
                issueTypeInput.setText(TYPE_LABELS[suggestedPosition], false);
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
