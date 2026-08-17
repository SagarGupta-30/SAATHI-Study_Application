package com.saathi.analytics.dto;

public class StreakResponse {

    private int currentStreakDays;
    private int longestStreakDays;
    private String lastStudyDate; // "YYYY-MM-DD" or null
    private boolean isStreakActiveToday;
    private int qualifyingDaysCount;

    public StreakResponse() {
    }

    public StreakResponse(int currentStreakDays, int longestStreakDays, String lastStudyDate, boolean isStreakActiveToday, int qualifyingDaysCount) {
        this.currentStreakDays = currentStreakDays;
        this.longestStreakDays = longestStreakDays;
        this.lastStudyDate = lastStudyDate;
        this.isStreakActiveToday = isStreakActiveToday;
        this.qualifyingDaysCount = qualifyingDaysCount;
    }

    public int getCurrentStreakDays() {
        return currentStreakDays;
    }

    public void setCurrentStreakDays(int currentStreakDays) {
        this.currentStreakDays = currentStreakDays;
    }

    public int getLongestStreakDays() {
        return longestStreakDays;
    }

    public void setLongestStreakDays(int longestStreakDays) {
        this.longestStreakDays = longestStreakDays;
    }

    public String getLastStudyDate() {
        return lastStudyDate;
    }

    public void setLastStudyDate(String lastStudyDate) {
        this.lastStudyDate = lastStudyDate;
    }

    public boolean isStreakActiveToday() {
        return isStreakActiveToday;
    }

    public void setStreakActiveToday(boolean streakActiveToday) {
        isStreakActiveToday = streakActiveToday;
    }

    public int getQualifyingDaysCount() {
        return qualifyingDaysCount;
    }

    public void setQualifyingDaysCount(int qualifyingDaysCount) {
        this.qualifyingDaysCount = qualifyingDaysCount;
    }
}
