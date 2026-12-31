package com.example.airwatchum;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.airwatchum.util.ImageUtil;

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
    private String photoBase64; // stays null until a photo is ready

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
    }

    private void preparePhoto(Uri uri) {
        executor.execute(() -> {
            try {
                Bitmap bitmap = ImageUtil.loadBitmap(this, uri);
                String text = ImageUtil.toBase64(bitmap);
                // Only the main thread may update the screen.
                runOnUiThread(() -> {
                    photoBase64 = text;
                    ivPreview.setImageBitmap(bitmap);
                    ivPreview.setVisibility(View.VISIBLE);
                    Log.d("NewReport", "Photo ready, characters: " + text.length());
                });
            } catch (Exception e) {
                Log.e("NewReport", "Could not read photo", e);
                runOnUiThread(() -> Toast.makeText(
                        this, "Could not read that photo", Toast.LENGTH_SHORT).show());
            }
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}


