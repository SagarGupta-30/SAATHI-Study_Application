package com.saathi.analytics.dto;

import java.util.UUID;

public class SubjectAnalyticsItemDto {

    private UUID subjectId;
    private String subjectName;
    private String subjectColor;
    private int totalSeconds;
    private double percentage;
    private int sessionsCount;

    public SubjectAnalyticsItemDto() {
    }

    public SubjectAnalyticsItemDto(UUID subjectId, String subjectName, String subjectColor, int totalSeconds, double percentage, int sessionsCount) {
        this.subjectId = subjectId;
        this.subjectName = subjectName;
        this.subjectColor = subjectColor;
        this.totalSeconds = totalSeconds;
        this.percentage = percentage;
        this.sessionsCount = sessionsCount;
    }

    public UUID getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(UUID subjectId) {
        this.subjectId = subjectId;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public String getSubjectColor() {
        return subjectColor;
    }

    public void setSubjectColor(String subjectColor) {
        this.subjectColor = subjectColor;
    }

    public int getTotalSeconds() {
        return totalSeconds;
    }

    public void setTotalSeconds(int totalSeconds) {
        this.totalSeconds = totalSeconds;
    }

    public double getPercentage() {
        return percentage;
    }

    public void setPercentage(double percentage) {
        this.percentage = percentage;
    }

    public int getSessionsCount() {
        return sessionsCount;
    }

    public void setSessionsCount(int sessionsCount) {
        this.sessionsCount = sessionsCount;
    }
}
