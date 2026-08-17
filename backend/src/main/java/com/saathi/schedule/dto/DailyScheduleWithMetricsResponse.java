package com.saathi.schedule.dto;

import java.util.List;

public class DailyScheduleWithMetricsResponse {

    private List<DailyScheduleResponse> schedules;
    private DailyScheduleSummaryResponse summary;

    public DailyScheduleWithMetricsResponse() {
    }

    public DailyScheduleWithMetricsResponse(List<DailyScheduleResponse> schedules, DailyScheduleSummaryResponse summary) {
        this.schedules = schedules;
        this.summary = summary;
    }

    public List<DailyScheduleResponse> getSchedules() {
        return schedules;
    }

    public void setSchedules(List<DailyScheduleResponse> schedules) {
        this.schedules = schedules;
    }

    public DailyScheduleSummaryResponse getSummary() {
        return summary;
    }

    public void setSummary(DailyScheduleSummaryResponse summary) {
        this.summary = summary;
    }
}
