package com.saathi.schedule.dto;

import java.time.LocalDate;

public class DailyScheduleSummaryResponse {

    private LocalDate scheduleDate;
    private int totalBlocks;
    private int plannedStudyDurationMinutes;
    private int actualStudyDurationMinutes;
    private int completedStudyBlocks;
    private int skippedStudyBlocks;
    private int totalStudyBlocks;
    private double adherencePercentage;

    public DailyScheduleSummaryResponse() {
    }

    public DailyScheduleSummaryResponse(LocalDate scheduleDate, int totalBlocks, int plannedStudyDurationMinutes, int actualStudyDurationMinutes, int completedStudyBlocks, int skippedStudyBlocks, int totalStudyBlocks, double adherencePercentage) {
        this.scheduleDate = scheduleDate;
        this.totalBlocks = totalBlocks;
        this.plannedStudyDurationMinutes = plannedStudyDurationMinutes;
        this.actualStudyDurationMinutes = actualStudyDurationMinutes;
        this.completedStudyBlocks = completedStudyBlocks;
        this.skippedStudyBlocks = skippedStudyBlocks;
        this.totalStudyBlocks = totalStudyBlocks;
        this.adherencePercentage = adherencePercentage;
    }

    public LocalDate getScheduleDate() {
        return scheduleDate;
    }

    public void setScheduleDate(LocalDate scheduleDate) {
        this.scheduleDate = scheduleDate;
    }

    public int getTotalBlocks() {
        return totalBlocks;
    }

    public void setTotalBlocks(int totalBlocks) {
        this.totalBlocks = totalBlocks;
    }

    public int getPlannedStudyDurationMinutes() {
        return plannedStudyDurationMinutes;
    }

    public void setPlannedStudyDurationMinutes(int plannedStudyDurationMinutes) {
        this.plannedStudyDurationMinutes = plannedStudyDurationMinutes;
    }

    public int getActualStudyDurationMinutes() {
        return actualStudyDurationMinutes;
    }

    public void setActualStudyDurationMinutes(int actualStudyDurationMinutes) {
        this.actualStudyDurationMinutes = actualStudyDurationMinutes;
    }

    public int getCompletedStudyBlocks() {
        return completedStudyBlocks;
    }

    public void setCompletedStudyBlocks(int completedStudyBlocks) {
        this.completedStudyBlocks = completedStudyBlocks;
    }

    public int getSkippedStudyBlocks() {
        return skippedStudyBlocks;
    }

    public void setSkippedStudyBlocks(int skippedStudyBlocks) {
        this.skippedStudyBlocks = skippedStudyBlocks;
    }

    public int getTotalStudyBlocks() {
        return totalStudyBlocks;
    }

    public void setTotalStudyBlocks(int totalStudyBlocks) {
        this.totalStudyBlocks = totalStudyBlocks;
    }

    public double getAdherencePercentage() {
        return adherencePercentage;
    }

    public void setAdherencePercentage(double adherencePercentage) {
        this.adherencePercentage = adherencePercentage;
    }
}
