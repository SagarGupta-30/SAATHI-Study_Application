package com.saathi.session.shared.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public class StudyInvitationRequest {

    @NotNull(message = "Partner ID is required")
    private UUID partnerId;

    private UUID subjectId;

    @Min(value = 60, message = "Planned duration must be at least 60 seconds")
    @Max(value = 86400, message = "Planned duration must not exceed 24 hours")
    private int plannedDurationSeconds = 1500;

    private String objective;

    public StudyInvitationRequest() {
    }

    public StudyInvitationRequest(UUID partnerId, UUID subjectId, int plannedDurationSeconds, String objective) {
        this.partnerId = partnerId;
        this.subjectId = subjectId;
        this.plannedDurationSeconds = plannedDurationSeconds > 0 ? plannedDurationSeconds : 1500;
        this.objective = objective;
    }

    public UUID getPartnerId() {
        return partnerId;
    }

    public void setPartnerId(UUID partnerId) {
        this.partnerId = partnerId;
    }

    public UUID getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(UUID subjectId) {
        this.subjectId = subjectId;
    }

    public int getPlannedDurationSeconds() {
        return plannedDurationSeconds;
    }

    public void setPlannedDurationSeconds(int plannedDurationSeconds) {
        this.plannedDurationSeconds = plannedDurationSeconds;
    }

    public String getObjective() {
        return objective;
    }

    public void setObjective(String objective) {
        this.objective = objective;
    }
}
