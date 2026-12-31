package com.example.airwatchum.ai;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;

/**
 * Suggests an issue type from a photo, using Gemini through Firebase AI Logic.
 * The result is only a suggestion: the student can always change it.
 */
public class IssueClassifier {

    /** The values that can be suggested. Must match the options in the report form. */
    public static final List<String> ISSUE_TYPES = Collections.unmodifiableList(
            Arrays.asList("leak", "broken_light", "litter", "other"));

    /** Both methods are called on the main thread, so it is safe to update views. */
    public interface Callback {
        void onSuggestion(String issueType);

        void onError(Exception e);
    }

    private static final String MODEL_NAME = "gemini-3.5-flash-lite";
    private static final int MAX_IMAGE_SIDE = 768;
    private static final String PROMPT =
            "This photo was taken to report a problem on a university campus. "
                    + "Choose the one label that fits best:\n"
                    + "leak = leaking pipe, tap or ceiling, or water where it should not be\n"
                    + "broken_light = a lamp or light that is broken or not working\n"
                    + "litter = rubbish or an overflowing bin\n"
                    + "other = anything else, or the photo is unclear\n"
                    + "Reply with the label only.";

    private static GenerativeModelFutures model;

    private IssueClassifier() { }

    public static void suggest(Bitmap photo, Callback cb) {
        Executor mainThread = new Handler(Looper.getMainLooper())::post;
        try {
            Content content = new Content.Builder()
                    .addImage(shrink(photo))
                    .addText(PROMPT)
                    .build();
            ListenableFuture<GenerateContentResponse> response = getModel().generateContent(content);
            Futures.addCallback(response, new FutureCallback<GenerateContentResponse>() {
                @Override
                public void onSuccess(GenerateContentResponse result) {
                    String issueType = parseLabel(result.getText());
                    if (issueType == null) {
                        cb.onError(new IllegalStateException("AI gave no usable answer"));
                    } else {
                        cb.onSuggestion(issueType);
                    }
                }

                @Override
                public void onFailure(@NonNull Throwable t) {
                    cb.onError(new Exception(t.getMessage(), t));
                }
            }, mainThread);
        } catch (RuntimeException e) {
            mainThread.execute(() -> cb.onError(e));
        }
    }

    private static synchronized GenerativeModelFutures getModel() {
        if (model == null) {
            // Firebase requires App Check for AI requests. The debug provider is for
            // development builds: each phone's debug token must be added in the console.
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance());
            GenerativeModel ai = FirebaseAI.getInstance(GenerativeBackend.googleAI())
                    .generativeModel(MODEL_NAME);
            model = GenerativeModelFutures.from(ai);
        }
        return model;
    }

    /** Smaller photos upload faster and are still clear enough to classify. */
    private static Bitmap shrink(Bitmap photo) {
        int longest = Math.max(photo.getWidth(), photo.getHeight());
        if (longest <= MAX_IMAGE_SIDE) return photo;
        float scale = (float) MAX_IMAGE_SIDE / longest;
        return Bitmap.createScaledBitmap(photo,
                Math.max(1, Math.round(photo.getWidth() * scale)),
                Math.max(1, Math.round(photo.getHeight() * scale)), true);
    }

    /** Returns one of ISSUE_TYPES, or null if the reply is not a label we know. */
    static String parseLabel(String reply) {
        if (reply == null) return null;
        String label = reply.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[\\s-]+", "_")
                .replaceAll("[^a-z_]", "");
        return ISSUE_TYPES.contains(label) ? label : null;
    }
}
