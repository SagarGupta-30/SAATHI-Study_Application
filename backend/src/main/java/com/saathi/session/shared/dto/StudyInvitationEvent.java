package com.saathi.session.shared.dto;

import java.time.Instant;
import java.util.UUID;

public class StudyInvitationEvent {

    private UUID sharedSessionId;
    private UUID hostId;
    private String hostDisplayName;
    private String subjectName;
    private String subjectColor;
    private int plannedDurationSeconds;
    private String objective;
    private Instant createdAt;

    public StudyInvitationEvent() {
    }

    public StudyInvitationEvent(UUID sharedSessionId, UUID hostId, String hostDisplayName, String subjectName, String subjectColor, int plannedDurationSeconds, String objective, Instant createdAt) {
        this.sharedSessionId = sharedSessionId;
        this.hostId = hostId;
        this.hostDisplayName = hostDisplayName;
        this.subjectName = subjectName;
        this.subjectColor = subjectColor;
        this.plannedDurationSeconds = plannedDurationSeconds;
        this.objective = objective;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public UUID getSharedSessionId() {
        return sharedSessionId;
    }

    public void setSharedSessionId(UUID sharedSessionId) {
        this.sharedSessionId = sharedSessionId;
    }

    public UUID getHostId() {
        return hostId;
    }

    public void setHostId(UUID hostId) {
        this.hostId = hostId;
    }

    public String getHostDisplayName() {
        return hostDisplayName;
    }

    public void setHostDisplayName(String hostDisplayName) {
        this.hostDisplayName = hostDisplayName;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public String getSubjectColor() {
        return subjectColor;
    }

    public void setSubjectColor(String subjectColor) {
        this.subjectColor = subjectColor;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
