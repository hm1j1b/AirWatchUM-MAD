package com.example.airwatchum;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.airwatchum.model.Report;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Shows the student's reports as a list of cards (v2 item_report_student). */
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
                .inflate(R.layout.item_report_student, parent, false);
        return new ReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder, int position) {
        Report report = reports.get(position);
        holder.tvIssueType.setText(toLabel(report.getIssueType()));
        holder.tvBuilding.setText(orDash(report.getBuilding()));
        holder.tvDate.setText(formatDate(report.getCreatedAt()));
        StatusChip.apply(holder.tvStatus, report.getStatus());
        holder.icon.setImageResource(StatusChip.iconFor(report.getIssueType()));
        holder.itemView.setOnClickListener(v -> listener.onReportClick(report));
    }

    @Override
    public int getItemCount() {
        return reports.size();
    }

    /** Turns a stored value into display text: "in_progress" becomes "In progress". */
    public static String toLabel(String value) {
        if (value == null || value.isEmpty()) return "Unknown";
        String text = value.replace('_', ' ');
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    public static String orDash(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
    }

    public static String formatDate(long millis) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(millis));
    }

    static class ReportViewHolder extends RecyclerView.ViewHolder {
        final TextView tvIssueType, tvStatus, tvBuilding, tvDate;
        final ImageView icon;

        ReportViewHolder(@NonNull View itemView) {
            super(itemView);
            tvIssueType = itemView.findViewById(R.id.report_title);
            tvStatus = itemView.findViewById(R.id.report_status);
            tvBuilding = itemView.findViewById(R.id.report_building);
            tvDate = itemView.findViewById(R.id.report_date);
            icon = itemView.findViewById(R.id.thumb_icon);
        }
    }
}
