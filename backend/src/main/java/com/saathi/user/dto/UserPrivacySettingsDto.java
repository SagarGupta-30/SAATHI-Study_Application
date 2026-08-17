package com.saathi.user.dto;

import com.saathi.common.enums.ScheduleVisibility;
import com.saathi.user.entity.UserPrivacySettings;

import java.util.UUID;

public class UserPrivacySettingsDto {

    private UUID id;
    private ScheduleVisibility scheduleVisibility;
    private ScheduleVisibility sessionVisibility;
    private ScheduleVisibility statsVisibility;

    public UserPrivacySettingsDto() {
    }

    public static UserPrivacySettingsDto fromEntity(UserPrivacySettings entity) {
        if (entity == null) return null;
        UserPrivacySettingsDto dto = new UserPrivacySettingsDto();
        dto.setId(entity.getId());
        dto.setScheduleVisibility(entity.getScheduleVisibility());
        dto.setSessionVisibility(entity.getSessionVisibility());
        dto.setStatsVisibility(entity.getStatsVisibility());
        return dto;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public ScheduleVisibility getScheduleVisibility() {
        return scheduleVisibility;
    }

    public void setScheduleVisibility(ScheduleVisibility scheduleVisibility) {
        this.scheduleVisibility = scheduleVisibility;
    }

    public ScheduleVisibility getSessionVisibility() {
        return sessionVisibility;
    }

    public void setSessionVisibility(ScheduleVisibility sessionVisibility) {
        this.sessionVisibility = sessionVisibility;
    }

    public ScheduleVisibility getStatsVisibility() {
        return statsVisibility;
    }

    public void setStatsVisibility(ScheduleVisibility statsVisibility) {
        this.statsVisibility = statsVisibility;
    }
}
