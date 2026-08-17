package com.saathi.analytics.dto;

import java.util.List;

public class InsightResponse {

    private List<InsightItemDto> insights;

    public InsightResponse() {
    }

    public InsightResponse(List<InsightItemDto> insights) {
        this.insights = insights;
    }

    public List<InsightItemDto> getInsights() {
        return insights;
    }

    public void setInsights(List<InsightItemDto> insights) {
        this.insights = insights;
    }
}
