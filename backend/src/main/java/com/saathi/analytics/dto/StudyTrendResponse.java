package com.saathi.analytics.dto;

import java.util.List;

public class StudyTrendResponse {

    private String range;
    private int totalStudySeconds;
    private List<StudyTrendPointDto> dailyPoints;

    public StudyTrendResponse() {
    }

    public StudyTrendResponse(String range, int totalStudySeconds, List<StudyTrendPointDto> dailyPoints) {
        this.range = range;
        this.totalStudySeconds = totalStudySeconds;
        this.dailyPoints = dailyPoints;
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

    public List<StudyTrendPointDto> getDailyPoints() {
        return dailyPoints;
    }

    public void setDailyPoints(List<StudyTrendPointDto> dailyPoints) {
        this.dailyPoints = dailyPoints;
    }
}
