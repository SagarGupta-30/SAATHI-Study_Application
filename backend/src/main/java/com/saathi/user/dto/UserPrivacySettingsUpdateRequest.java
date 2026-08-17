package com.saathi.user.dto;

import com.saathi.common.enums.ScheduleVisibility;
import jakarta.validation.constraints.NotNull;

public class UserPrivacySettingsUpdateRequest {

    @NotNull(message = "Schedule visibility is required")
    private ScheduleVisibility scheduleVisibility;

    @NotNull(message = "Session visibility is required")
    private ScheduleVisibility sessionVisibility;

    @NotNull(message = "Stats visibility is required")
    private ScheduleVisibility statsVisibility;

    public UserPrivacySettingsUpdateRequest() {
    }

    public UserPrivacySettingsUpdateRequest(ScheduleVisibility scheduleVisibility,
                                            ScheduleVisibility sessionVisibility,
                                            ScheduleVisibility statsVisibility) {
        this.scheduleVisibility = scheduleVisibility;
        this.sessionVisibility = sessionVisibility;
        this.statsVisibility = statsVisibility;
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
