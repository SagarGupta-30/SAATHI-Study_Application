package com.saathi.presence.dto;

import com.saathi.presence.model.PresenceStatus;
import java.time.Instant;
import java.util.UUID;

public class PresenceEvent {

    private String eventType; // PRESENCE_ONLINE, PRESENCE_OFFLINE, STUDY_STARTED, STUDY_PAUSED, STUDY_RESUMED, STUDY_COMPLETED, HEARTBEAT
    private UUID userId;
    private String displayName;
    private PresenceStatus status;
    private String subjectName;
    private String subjectColor;
    private UUID sharedSessionId;
    private Instant timestamp;

    public PresenceEvent() {
    }

    public PresenceEvent(String eventType, UUID userId, String displayName, PresenceStatus status, String subjectName, String subjectColor, UUID sharedSessionId) {
        this.eventType = eventType;
        this.userId = userId;
        this.displayName = displayName;
        this.status = status;
        this.subjectName = subjectName;
        this.subjectColor = subjectColor;
        this.sharedSessionId = sharedSessionId;
        this.timestamp = Instant.now();
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public PresenceStatus getStatus() {
        return status;
    }

    public void setStatus(PresenceStatus status) {
        this.status = status;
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

    public UUID getSharedSessionId() {
        return sharedSessionId;
    }

    public void setSharedSessionId(UUID sharedSessionId) {
        this.sharedSessionId = sharedSessionId;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
