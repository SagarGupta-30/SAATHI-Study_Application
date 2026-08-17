package com.saathi.analytics.dto;

public class GoalAnalyticsResponse {

    private String range;
    private int goalsCreated;
    private int goalsCompleted;
    private int completionRate;
    private int activeGoals;
    private int overdueGoals;
    private int cancelledGoals;

    public GoalAnalyticsResponse() {
    }

    public GoalAnalyticsResponse(String range, int goalsCreated, int goalsCompleted, int completionRate, int activeGoals, int overdueGoals, int cancelledGoals) {
        this.range = range;
        this.goalsCreated = goalsCreated;
        this.goalsCompleted = goalsCompleted;
        this.completionRate = completionRate;
        this.activeGoals = activeGoals;
        this.overdueGoals = overdueGoals;
        this.cancelledGoals = cancelledGoals;
    }

    public String getRange() {
        return range;
    }

    public void setRange(String range) {
        this.range = range;
    }

    public int getGoalsCreated() {
        return goalsCreated;
    }

    public void setGoalsCreated(int goalsCreated) {
        this.goalsCreated = goalsCreated;
    }

    public int getGoalsCompleted() {
        return goalsCompleted;
    }

    public void setGoalsCompleted(int goalsCompleted) {
        this.goalsCompleted = goalsCompleted;
    }

    public int getCompletionRate() {
        return completionRate;
    }

    public void setCompletionRate(int completionRate) {
        this.completionRate = completionRate;
    }

    public int getActiveGoals() {
        return activeGoals;
    }

    public void setActiveGoals(int activeGoals) {
        this.activeGoals = activeGoals;
    }

    public int getOverdueGoals() {
        return overdueGoals;
    }

    public void setOverdueGoals(int overdueGoals) {
        this.overdueGoals = overdueGoals;
    }

    public int getCancelledGoals() {
        return cancelledGoals;
    }

    public void setCancelledGoals(int cancelledGoals) {
        this.cancelledGoals = cancelledGoals;
    }
}
