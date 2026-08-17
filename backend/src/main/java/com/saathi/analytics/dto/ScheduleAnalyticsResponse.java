package com.saathi.analytics.dto;

public class ScheduleAnalyticsResponse {

    private String range;
    private int plannedStudySeconds;
    private int completedPlannedStudySeconds;
    private int actualStudySeconds;
    private int completedBlocks;
    private int skippedBlocks;
    private int totalStudyBlocks;
    private int scheduleAdherencePercentage;

    public ScheduleAnalyticsResponse() {
    }

    public ScheduleAnalyticsResponse(
            String range,
            int plannedStudySeconds,
            int completedPlannedStudySeconds,
            int actualStudySeconds,
            int completedBlocks,
            int skippedBlocks,
            int totalStudyBlocks,
            int scheduleAdherencePercentage) {
        this.range = range;
        this.plannedStudySeconds = plannedStudySeconds;
        this.completedPlannedStudySeconds = completedPlannedStudySeconds;
        this.actualStudySeconds = actualStudySeconds;
        this.completedBlocks = completedBlocks;
        this.skippedBlocks = skippedBlocks;
        this.totalStudyBlocks = totalStudyBlocks;
        this.scheduleAdherencePercentage = scheduleAdherencePercentage;
    }

    public String getRange() {
        return range;
    }

    public void setRange(String range) {
        this.range = range;
    }

    public int getPlannedStudySeconds() {
        return plannedStudySeconds;
    }

    public void setPlannedStudySeconds(int plannedStudySeconds) {
        this.plannedStudySeconds = plannedStudySeconds;
    }

    public int getCompletedPlannedStudySeconds() {
        return completedPlannedStudySeconds;
    }

    public void setCompletedPlannedStudySeconds(int completedPlannedStudySeconds) {
        this.completedPlannedStudySeconds = completedPlannedStudySeconds;
    }

    public int getActualStudySeconds() {
        return actualStudySeconds;
    }

    public void setActualStudySeconds(int actualStudySeconds) {
        this.actualStudySeconds = actualStudySeconds;
    }

    public int getCompletedBlocks() {
        return completedBlocks;
    }

    public void setCompletedBlocks(int completedBlocks) {
        this.completedBlocks = completedBlocks;
    }

    public int getSkippedBlocks() {
        return skippedBlocks;
    }

    public void setSkippedBlocks(int skippedBlocks) {
        this.skippedBlocks = skippedBlocks;
    }

    public int getTotalStudyBlocks() {
        return totalStudyBlocks;
    }

    public void setTotalStudyBlocks(int totalStudyBlocks) {
        this.totalStudyBlocks = totalStudyBlocks;
    }

    public int getScheduleAdherencePercentage() {
        return scheduleAdherencePercentage;
    }

    public void setScheduleAdherencePercentage(int scheduleAdherencePercentage) {
        this.scheduleAdherencePercentage = scheduleAdherencePercentage;
    }
}
