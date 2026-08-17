package com.saathi.analytics.dto;

public class AnalyticsOverviewResponse {

    private String range;
    private int totalStudySeconds;
    private int completedSessions;
    private int averageSessionDurationSeconds;
    private int completedGoals;
    private int totalGoals;
    private int scheduleAdherencePercentage;
    private int currentStreak;
    private int longestStreak;
    private int sharedStudySeconds;

    // Period Comparison
    private Double studyTimeChangePercentage;
    private Integer sessionsChangeCount;
    private Integer adherenceChangePoints;

    public AnalyticsOverviewResponse() {
    }

    public AnalyticsOverviewResponse(
            String range,
            int totalStudySeconds,
            int completedSessions,
            int averageSessionDurationSeconds,
            int completedGoals,
            int totalGoals,
            int scheduleAdherencePercentage,
            int currentStreak,
            int longestStreak,
            int sharedStudySeconds,
            Double studyTimeChangePercentage,
            Integer sessionsChangeCount,
            Integer adherenceChangePoints) {
        this.range = range;
        this.totalStudySeconds = totalStudySeconds;
        this.completedSessions = completedSessions;
        this.averageSessionDurationSeconds = averageSessionDurationSeconds;
        this.completedGoals = completedGoals;
        this.totalGoals = totalGoals;
        this.scheduleAdherencePercentage = scheduleAdherencePercentage;
        this.currentStreak = currentStreak;
        this.longestStreak = longestStreak;
        this.sharedStudySeconds = sharedStudySeconds;
        this.studyTimeChangePercentage = studyTimeChangePercentage;
        this.sessionsChangeCount = sessionsChangeCount;
        this.adherenceChangePoints = adherenceChangePoints;
    }

    public String getRange() {
        return range;
    }

    public void setRange(String range) {
        this.range = range;
    }

    public int getTotalStudySeconds() {
        return totalStudySeconds;
    }

    public void setTotalStudySeconds(int totalStudySeconds) {
        this.totalStudySeconds = totalStudySeconds;
    }

    public int getCompletedSessions() {
        return completedSessions;
    }

    public void setCompletedSessions(int completedSessions) {
        this.completedSessions = completedSessions;
    }

    public int getAverageSessionDurationSeconds() {
        return averageSessionDurationSeconds;
    }

    public void setAverageSessionDurationSeconds(int averageSessionDurationSeconds) {
        this.averageSessionDurationSeconds = averageSessionDurationSeconds;
    }

    public int getCompletedGoals() {
        return completedGoals;
    }

    public void setCompletedGoals(int completedGoals) {
        this.completedGoals = completedGoals;
    }

    public int getTotalGoals() {
        return totalGoals;
    }

    public void setTotalGoals(int totalGoals) {
        this.totalGoals = totalGoals;
    }

    public int getScheduleAdherencePercentage() {
        return scheduleAdherencePercentage;
    }

    public void setScheduleAdherencePercentage(int scheduleAdherencePercentage) {
        this.scheduleAdherencePercentage = scheduleAdherencePercentage;
    }

    public int getCurrentStreak() {
        return currentStreak;
    }

    public void setCurrentStreak(int currentStreak) {
        this.currentStreak = currentStreak;
    }

    public int getLongestStreak() {
        return longestStreak;
    }

    public void setLongestStreak(int longestStreak) {
        this.longestStreak = longestStreak;
    }

    public int getSharedStudySeconds() {
        return sharedStudySeconds;
    }

    public void setSharedStudySeconds(int sharedStudySeconds) {
        this.sharedStudySeconds = sharedStudySeconds;
    }

    public Double getStudyTimeChangePercentage() {
        return studyTimeChangePercentage;
    }

    public void setStudyTimeChangePercentage(Double studyTimeChangePercentage) {
        this.studyTimeChangePercentage = studyTimeChangePercentage;
    }

    public Integer getSessionsChangeCount() {
        return sessionsChangeCount;
    }

    public void setSessionsChangeCount(Integer sessionsChangeCount) {
        this.sessionsChangeCount = sessionsChangeCount;
    }

    public Integer getAdherenceChangePoints() {
        return adherenceChangePoints;
    }

    public void setAdherenceChangePoints(Integer adherenceChangePoints) {
        this.adherenceChangePoints = adherenceChangePoints;
    }
}
