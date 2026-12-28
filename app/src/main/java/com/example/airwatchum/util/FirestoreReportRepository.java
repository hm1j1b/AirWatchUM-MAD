package com.example.airwatchum.util;

import com.example.airwatchum.model.Report;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class FirestoreReportRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    /** Saves a new report and returns its ID. Set photoBase64 before calling (optional). */
    public Task<String> createReport(Report report) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return Tasks.forException(new IllegalStateException("Not logged in"));

        DocumentReference ref = db.collection("reports").document();
        report.setId(ref.getId());
        report.setUserId(user.getUid());
        report.setStatus(Report.STATUS_OPEN);
        report.setCreatedAt(System.currentTimeMillis());

        return ref.set(report).continueWith(task -> {
            if (!task.isSuccessful()) throw task.getException();
            return ref.getId();
        });
    }

    /** Current student's reports, newest first. */
    public Task<List<Report>> getMyReports() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return Tasks.forException(new IllegalStateException("Not logged in"));

        return db.collection("reports").whereEqualTo("userId", user.getUid()).get()
                .continueWith(task -> {
                    if (!task.isSuccessful()) throw task.getException();
                    List<Report> list = new ArrayList<>();
                    for (DocumentSnapshot doc : task.getResult()) list.add(toReport(doc));
                    // sorted here so no composite index is needed
                    list.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                    return list;
                });
    }

    /** Staff queue, newest first. */
    public Task<List<Report>> getAllReports() {
        return db.collection("reports").orderBy("createdAt", Query.Direction.DESCENDING).get()
                .continueWith(task -> {
                    if (!task.isSuccessful()) throw task.getException();
                    List<Report> list = new ArrayList<>();
                    for (DocumentSnapshot doc : task.getResult()) list.add(toReport(doc));
                    return list;
                });
    }

    public Task<Report> getReport(String reportId) {
        return db.collection("reports").document(reportId).get()
                .continueWith(task -> {
                    if (!task.isSuccessful()) throw task.getException();
                    DocumentSnapshot doc = task.getResult();
                    return doc.exists() ? toReport(doc) : null;
                });
    }

    /** Use the Report.STATUS_ constants. Staff only. */
    public Task<Void> updateStatus(String reportId, String status) {
        return db.collection("reports").document(reportId).update("status", status);
    }

    private static Report toReport(DocumentSnapshot doc) {
        Report report = doc.toObject(Report.class);
        report.setId(doc.getId());
        return report;
    }
}
