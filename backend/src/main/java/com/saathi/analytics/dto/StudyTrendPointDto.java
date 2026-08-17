package com.saathi.analytics.dto;

public class StudyTrendPointDto {

    private String date; // "YYYY-MM-DD"
    private String dayOfWeek; // "Mon", "Tue", etc.
    private int studySeconds;
    private int completedSessions;

    public StudyTrendPointDto() {
    }

    public StudyTrendPointDto(String date, String dayOfWeek, int studySeconds, int completedSessions) {
        this.date = date;
        this.dayOfWeek = dayOfWeek;
        this.studySeconds = studySeconds;
        this.completedSessions = completedSessions;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(String dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public int getStudySeconds() {
        return studySeconds;
    }

    public void setStudySeconds(int studySeconds) {
        this.studySeconds = studySeconds;
    }

    public int getCompletedSessions() {
        return completedSessions;
    }

    public void setCompletedSessions(int completedSessions) {
        this.completedSessions = completedSessions;
    }
}
