package com.example.airwatchum.model;

/**
 * Shared data class for one report (Firestore collection "reports").
 * Owned by Backend. Do not edit without telling the group.
 * Firestore needs the empty constructor and the getters/setters.
 */
public class Report {

    public static final String STATUS_OPEN = "open";
    public static final String STATUS_IN_PROGRESS = "in_progress";
    public static final String STATUS_FIXED = "fixed";

    private String id;            // Firestore document id
    private String userId;        // who reported it
    private String issueType;     // e.g. "leak", "broken_light", "litter"
    private String description;
    private String building;
    private double latitude;
    private double longitude;
    private String photoBase64;   // small compressed photo as text
    private String status;        // one of the STATUS_ constants
    private long createdAt;       // System.currentTimeMillis()

    public Report() { }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getBuilding() { return building; }
    public void setBuilding(String building) { this.building = building; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getPhotoBase64() { return photoBase64; }
    public void setPhotoBase64(String photoBase64) { this.photoBase64 = photoBase64; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
