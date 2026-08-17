package com.saathi.analytics.dto;

import java.util.List;

public class SubjectAnalyticsResponse {

    private String range;
    private int totalStudySeconds;
    private List<SubjectAnalyticsItemDto> subjects;

    public SubjectAnalyticsResponse() {
    }

    public SubjectAnalyticsResponse(String range, int totalStudySeconds, List<SubjectAnalyticsItemDto> subjects) {
        this.range = range;
        this.totalStudySeconds = totalStudySeconds;
        this.subjects = subjects;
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

    public List<SubjectAnalyticsItemDto> getSubjects() {
        return subjects;
    }

    public void setSubjects(List<SubjectAnalyticsItemDto> subjects) {
        this.subjects = subjects;
    }
}
