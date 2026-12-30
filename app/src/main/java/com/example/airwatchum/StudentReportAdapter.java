package com.example.airwatchum;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.airwatchum.model.Report;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Shows the student's reports as a list of cards. */
public class StudentReportAdapter extends RecyclerView.Adapter<StudentReportAdapter.ReportViewHolder> {

    public interface OnReportClickListener {
        void onReportClick(Report report);
    }

    private final List<Report> reports = new ArrayList<>();
    private final OnReportClickListener listener;

    public StudentReportAdapter(OnReportClickListener listener) {
        this.listener = listener;
    }

    public void setReports(List<Report> newReports) {
        reports.clear();
        reports.addAll(newReports);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student_report, parent, false);
        return new ReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder, int position) {
        Report report = reports.get(position);
        holder.tvIssueType.setText(toLabel(report.getIssueType()));
        holder.tvStatus.setText(toLabel(report.getStatus()));
        holder.tvBuilding.setText(orDash(report.getBuilding()));
        holder.tvDate.setText(formatDate(report.getCreatedAt()));
        holder.itemView.setOnClickListener(v -> listener.onReportClick(report));
    }

    @Override
    public int getItemCount() {
        return reports.size();
    }

    /** Turns a stored value into display text: "in_progress" becomes "In progress". */
    static String toLabel(String value) {
        if (value == null || value.isEmpty()) return "Unknown";
        String text = value.replace('_', ' ');
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    static String orDash(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
    }

    static String formatDate(long millis) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(millis));
    }

    static class ReportViewHolder extends RecyclerView.ViewHolder {
        final TextView tvIssueType, tvStatus, tvBuilding, tvDate;

        ReportViewHolder(@NonNull View itemView) {
            super(itemView);
            tvIssueType = itemView.findViewById(R.id.tvIssueType);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvBuilding = itemView.findViewById(R.id.tvBuilding);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }
}
