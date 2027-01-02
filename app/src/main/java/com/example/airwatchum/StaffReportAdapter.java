package com.example.airwatchum;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.airwatchum.model.Report;

import java.util.ArrayList;
import java.util.List;

/** One row of the staff queue (v2 item_report_staff). */
public class StaffReportAdapter extends RecyclerView.Adapter<StaffReportAdapter.VH> {

    public interface OnStatusRequest {
        void onStatusRequest(Report report);
    }

    private final List<Report> reports = new ArrayList<>();
    private final OnStatusRequest listener;

    public StaffReportAdapter(OnStatusRequest listener) {
        this.listener = listener;
    }

    public void setReports(List<Report> newReports) {
        reports.clear();
        reports.addAll(newReports);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_report_staff, parent, false);
        return new VH(row);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Report report = reports.get(position);
        h.title.setText(StudentReportAdapter.toLabel(report.getIssueType()));
        h.building.setText(StudentReportAdapter.orDash(report.getBuilding()));
        h.description.setText(StudentReportAdapter.orDash(report.getDescription()));
        h.date.setText(StudentReportAdapter.formatDate(report.getCreatedAt()));
        StatusChip.apply(h.status, report.getStatus());
        h.update.setOnClickListener(v -> listener.onStatusRequest(report));
        h.itemView.setOnClickListener(v -> listener.onStatusRequest(report));
    }

    @Override
    public int getItemCount() {
        return reports.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title, building, description, date, status;
        final View update;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.report_title);
            building = itemView.findViewById(R.id.report_building);
            description = itemView.findViewById(R.id.report_description);
            date = itemView.findViewById(R.id.report_date);
            status = itemView.findViewById(R.id.report_status);
            update = itemView.findViewById(R.id.update_status_button);
        }
    }
}
