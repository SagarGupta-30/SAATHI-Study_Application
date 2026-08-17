package com.saathi.planning.dto;

import java.time.LocalDate;

public class DailyBriefingResponse {

    private LocalDate date;
    private int plannedStudyMinutes;
    private int completedStudyMinutes;
    private int remainingStudyMinutes;
    private int totalGoals;
    private int completedGoals;
    private String nextActivityTitle;
    private String nextActivityTime;
    private String nextActivityAction;
    private int adherencePercentage;

    public DailyBriefingResponse() {
    }

    public DailyBriefingResponse(
            LocalDate date,
            int plannedStudyMinutes,
            int completedStudyMinutes,
            int remainingStudyMinutes,
            int totalGoals,
            int completedGoals,
            String nextActivityTitle,
            String nextActivityTime,
            String nextActivityAction,
            int adherencePercentage) {
        this.date = date;
        this.plannedStudyMinutes = plannedStudyMinutes;
        this.completedStudyMinutes = completedStudyMinutes;
        this.remainingStudyMinutes = remainingStudyMinutes;
        this.totalGoals = totalGoals;
        this.completedGoals = completedGoals;
        this.nextActivityTitle = nextActivityTitle;
        this.nextActivityTime = nextActivityTime;
        this.nextActivityAction = nextActivityAction;
        this.adherencePercentage = adherencePercentage;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public int getPlannedStudyMinutes() {
        return plannedStudyMinutes;
    }

    public void setPlannedStudyMinutes(int plannedStudyMinutes) {
        this.plannedStudyMinutes = plannedStudyMinutes;
    }

    public int getCompletedStudyMinutes() {
        return completedStudyMinutes;
    }

    public void setCompletedStudyMinutes(int completedStudyMinutes) {
        this.completedStudyMinutes = completedStudyMinutes;
    }

    public int getRemainingStudyMinutes() {
        return remainingStudyMinutes;
    }

    public void setRemainingStudyMinutes(int remainingStudyMinutes) {
        this.remainingStudyMinutes = remainingStudyMinutes;
    }

    public int getTotalGoals() {
        return totalGoals;
    }

    public void setTotalGoals(int totalGoals) {
        this.totalGoals = totalGoals;
    }

    public int getCompletedGoals() {
        return completedGoals;
    }

    public void setCompletedGoals(int completedGoals) {
        this.completedGoals = completedGoals;
    }

    public String getNextActivityTitle() {
        return nextActivityTitle;
    }

    public void setNextActivityTitle(String nextActivityTitle) {
        this.nextActivityTitle = nextActivityTitle;
    }

    public String getNextActivityTime() {
        return nextActivityTime;
    }

    public void setNextActivityTime(String nextActivityTime) {
        this.nextActivityTime = nextActivityTime;
    }

    public String getNextActivityAction() {
        return nextActivityAction;
    }

    public void setNextActivityAction(String nextActivityAction) {
        this.nextActivityAction = nextActivityAction;
    }

    public int getAdherencePercentage() {
        return adherencePercentage;
    }

    public void setAdherencePercentage(int adherencePercentage) {
        this.adherencePercentage = adherencePercentage;
    }
}
