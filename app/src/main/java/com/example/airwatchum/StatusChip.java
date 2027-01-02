package com.example.airwatchum;

import android.widget.TextView;

import com.example.airwatchum.model.Report;

/** v2 status chip: colour + dot + text label for a report status, and the issue type icon. */
public final class StatusChip {

    private StatusChip() { }

    public static void apply(TextView chip, String status) {
        int bg, dot, label;
        if (Report.STATUS_IN_PROGRESS.equals(status)) {
            bg = R.drawable.bg_chip_in_progress;
            dot = R.drawable.dot_in_progress;
            label = R.string.status_in_progress;
        } else if (Report.STATUS_FIXED.equals(status)) {
            bg = R.drawable.bg_chip_fixed;
            dot = R.drawable.dot_fixed;
            label = R.string.status_fixed;
        } else {
            bg = R.drawable.bg_chip_open;
            dot = R.drawable.dot_open;
            label = R.string.status_open;
        }
        chip.setBackgroundResource(bg);
        chip.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, 0, 0, 0);
        chip.setText(label);
    }

    /** Small icon for an issue type (list thumbnails, map card). */
    public static int iconFor(String issueType) {
        if ("leak".equals(issueType)) return R.drawable.ic_water_drop;
        if ("broken_light".equals(issueType)) return R.drawable.ic_lightbulb;
        return R.drawable.ic_delete;
    }
}
