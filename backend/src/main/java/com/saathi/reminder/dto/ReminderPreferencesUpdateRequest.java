package com.saathi.reminder.dto;

import java.time.LocalTime;

public class ReminderPreferencesUpdateRequest {

    private Boolean scheduleRemindersEnabled;
    private Boolean goalRemindersEnabled;
    private Boolean dailySummaryEnabled;
    private Boolean streakRemindersEnabled;
    private Boolean quietHoursEnabled;
    private LocalTime quietHoursStart;
    private LocalTime quietHoursEnd;

    public ReminderPreferencesUpdateRequest() {
    }

    public Boolean getScheduleRemindersEnabled() {
        return scheduleRemindersEnabled;
    }

    public void setScheduleRemindersEnabled(Boolean scheduleRemindersEnabled) {
        this.scheduleRemindersEnabled = scheduleRemindersEnabled;
    }

    public Boolean getGoalRemindersEnabled() {
        return goalRemindersEnabled;
    }

    public void setGoalRemindersEnabled(Boolean goalRemindersEnabled) {
        this.goalRemindersEnabled = goalRemindersEnabled;
    }

    public Boolean getDailySummaryEnabled() {
        return dailySummaryEnabled;
    }

    public void setDailySummaryEnabled(Boolean dailySummaryEnabled) {
        this.dailySummaryEnabled = dailySummaryEnabled;
    }

    public Boolean getStreakRemindersEnabled() {
        return streakRemindersEnabled;
    }

    public void setStreakRemindersEnabled(Boolean streakRemindersEnabled) {
        this.streakRemindersEnabled = streakRemindersEnabled;
    }

    public Boolean getQuietHoursEnabled() {
        return quietHoursEnabled;
    }

    public void setQuietHoursEnabled(Boolean quietHoursEnabled) {
        this.quietHoursEnabled = quietHoursEnabled;
    }

    public LocalTime getQuietHoursStart() {
        return quietHoursStart;
    }

    public void setQuietHoursStart(LocalTime quietHoursStart) {
        this.quietHoursStart = quietHoursStart;
    }

    public LocalTime getQuietHoursEnd() {
        return quietHoursEnd;
    }

    public void setQuietHoursEnd(LocalTime quietHoursEnd) {
        this.quietHoursEnd = quietHoursEnd;
    }
}
