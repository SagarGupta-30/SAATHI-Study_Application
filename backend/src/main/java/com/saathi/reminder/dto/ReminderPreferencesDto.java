package com.saathi.reminder.dto;

import com.saathi.reminder.entity.UserReminderPreferences;

import java.time.LocalTime;
import java.util.UUID;

public class ReminderPreferencesDto {

    private UUID id;
    private boolean scheduleRemindersEnabled;
    private boolean goalRemindersEnabled;
    private boolean dailySummaryEnabled;
    private boolean streakRemindersEnabled;
    private boolean quietHoursEnabled;
    private LocalTime quietHoursStart;
    private LocalTime quietHoursEnd;

    public ReminderPreferencesDto() {
    }

    public static ReminderPreferencesDto fromEntity(UserReminderPreferences entity) {
        if (entity == null) return null;
        ReminderPreferencesDto dto = new ReminderPreferencesDto();
        dto.setId(entity.getId());
        dto.setScheduleRemindersEnabled(entity.isScheduleRemindersEnabled());
        dto.setGoalRemindersEnabled(entity.isGoalRemindersEnabled());
        dto.setDailySummaryEnabled(entity.isDailySummaryEnabled());
        dto.setStreakRemindersEnabled(entity.isStreakRemindersEnabled());
        dto.setQuietHoursEnabled(entity.isQuietHoursEnabled());
        dto.setQuietHoursStart(entity.getQuietHoursStart());
        dto.setQuietHoursEnd(entity.getQuietHoursEnd());
        return dto;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public boolean isScheduleRemindersEnabled() {
        return scheduleRemindersEnabled;
    }

    public void setScheduleRemindersEnabled(boolean scheduleRemindersEnabled) {
        this.scheduleRemindersEnabled = scheduleRemindersEnabled;
    }

    public boolean isGoalRemindersEnabled() {
        return goalRemindersEnabled;
    }

    public void setGoalRemindersEnabled(boolean goalRemindersEnabled) {
        this.goalRemindersEnabled = goalRemindersEnabled;
    }

    public boolean isDailySummaryEnabled() {
        return dailySummaryEnabled;
    }

    public void setDailySummaryEnabled(boolean dailySummaryEnabled) {
        this.dailySummaryEnabled = dailySummaryEnabled;
    }

    public boolean isStreakRemindersEnabled() {
        return streakRemindersEnabled;
    }

    public void setStreakRemindersEnabled(boolean streakRemindersEnabled) {
        this.streakRemindersEnabled = streakRemindersEnabled;
    }

    public boolean isQuietHoursEnabled() {
        return quietHoursEnabled;
    }

    public void setQuietHoursEnabled(boolean quietHoursEnabled) {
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
