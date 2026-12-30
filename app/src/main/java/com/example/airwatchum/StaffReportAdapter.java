package com.example.airwatchum;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.airwatchum.model.Report;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Turns each Report into one row of the staff queue. */
public class StaffReportAdapter extends BaseAdapter {

    private final Context context;
    private final List<Report> reports = new ArrayList<>();

    public StaffReportAdapter(Context context) {
        this.context = context;
    }

    public void setReports(List<Report> newReports) {
        reports.clear();
        reports.addAll(newReports);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() { return reports.size(); }

    @Override
    public Report getItem(int position) { return reports.get(position); }

    @Override
    public long getItemId(int position) { return position; }

    @Override
    public View getView(int position, View row, ViewGroup parent) {
        if (row == null) {
            row = LayoutInflater.from(context).inflate(R.layout.item_staff_report, parent, false);
        }
        Report report = getItem(position);

        TextView title = row.findViewById(R.id.tvTitle);
        TextView description = row.findViewById(R.id.tvDescription);
        TextView details = row.findViewById(R.id.tvDetails);
        ImageView photo = row.findViewById(R.id.ivPhoto);

        title.setText(text(report.getIssueType()) + " at " + text(report.getBuilding()));
        description.setText(text(report.getDescription()));
        details.setText("Status: " + text(report.getStatus()) + "\n"
                + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(report.getCreatedAt())));

        Bitmap bitmap = decode(report.getPhotoBase64());
        photo.setImageBitmap(bitmap);
        photo.setVisibility(bitmap == null ? View.GONE : View.VISIBLE);
        return row;
    }

    private static String text(String value) {
        return value == null ? "-" : value;
    }

    private static Bitmap decode(String base64) {
        if (base64 == null || base64.isEmpty()) return null;
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
