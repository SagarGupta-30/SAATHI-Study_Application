package com.saathi.analytics.dto;

public class StudySessionAnalyticsResponse {

    private String range;
    private int totalFocusSeconds;
    private int completedSessions;
    private int cancelledSessions;
    private int averageDurationSeconds;
    private int longestSessionSeconds;
    private int shortestCompletedSessionSeconds;
    private double sessionsPerDay;
    private int sharedSessionsCount;
    private int sharedStudySeconds;

    public StudySessionAnalyticsResponse() {
    }

    public StudySessionAnalyticsResponse(
            String range,
            int totalFocusSeconds,
            int completedSessions,
            int cancelledSessions,
            int averageDurationSeconds,
            int longestSessionSeconds,
            int shortestCompletedSessionSeconds,
            double sessionsPerDay,
            int sharedSessionsCount,
            int sharedStudySeconds) {
        this.range = range;
        this.totalFocusSeconds = totalFocusSeconds;
        this.completedSessions = completedSessions;
        this.cancelledSessions = cancelledSessions;
        this.averageDurationSeconds = averageDurationSeconds;
        this.longestSessionSeconds = longestSessionSeconds;
        this.shortestCompletedSessionSeconds = shortestCompletedSessionSeconds;
        this.sessionsPerDay = sessionsPerDay;
        this.sharedSessionsCount = sharedSessionsCount;
        this.sharedStudySeconds = sharedStudySeconds;
    }

    public String getRange() {
        return range;
    }

    public void setRange(String range) {
        this.range = range;
    }

    public int getTotalFocusSeconds() {
        return totalFocusSeconds;
    }

    public void setTotalFocusSeconds(int totalFocusSeconds) {
        this.totalFocusSeconds = totalFocusSeconds;
    }

    public int getCompletedSessions() {
        return completedSessions;
    }

    public void setCompletedSessions(int completedSessions) {
        this.completedSessions = completedSessions;
    }

    public int getCancelledSessions() {
        return cancelledSessions;
    }

    public void setCancelledSessions(int cancelledSessions) {
        this.cancelledSessions = cancelledSessions;
    }

    public int getAverageDurationSeconds() {
        return averageDurationSeconds;
    }

    public void setAverageDurationSeconds(int averageDurationSeconds) {
        this.averageDurationSeconds = averageDurationSeconds;
    }

    public int getLongestSessionSeconds() {
        return longestSessionSeconds;
    }

    public void setLongestSessionSeconds(int longestSessionSeconds) {
        this.longestSessionSeconds = longestSessionSeconds;
    }

    public int getShortestCompletedSessionSeconds() {
        return shortestCompletedSessionSeconds;
    }

    public void setShortestCompletedSessionSeconds(int shortestCompletedSessionSeconds) {
        this.shortestCompletedSessionSeconds = shortestCompletedSessionSeconds;
    }

    public double getSessionsPerDay() {
        return sessionsPerDay;
    }

    public void setSessionsPerDay(double sessionsPerDay) {
        this.sessionsPerDay = sessionsPerDay;
    }

    public int getSharedSessionsCount() {
        return sharedSessionsCount;
    }

    public void setSharedSessionsCount(int sharedSessionsCount) {
        this.sharedSessionsCount = sharedSessionsCount;
    }

    public int getSharedStudySeconds() {
        return sharedStudySeconds;
    }

    public void setSharedStudySeconds(int sharedStudySeconds) {
        this.sharedStudySeconds = sharedStudySeconds;
    }
}
