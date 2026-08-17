package com.saathi.session.shared.dto;

import java.time.Instant;
import java.util.UUID;

public class SharedSessionSyncEvent {

    private String eventType; // STARTED, PAUSED, RESUMED, COMPLETED, CANCELLED, PARTICIPANT_JOINED, PARTICIPANT_LEFT
    private SharedStudySessionDto session;
    private UUID triggeredByUserId;
    private Instant timestamp;

    public SharedSessionSyncEvent() {
    }

    public SharedSessionSyncEvent(String eventType, SharedStudySessionDto session, UUID triggeredByUserId) {
        this.eventType = eventType;
        this.session = session;
        this.triggeredByUserId = triggeredByUserId;
        this.timestamp = Instant.now();
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public SharedStudySessionDto getSession() {
        return session;
    }

    public void setSession(SharedStudySessionDto session) {
        this.session = session;
    }

    public UUID getTriggeredByUserId() {
        return triggeredByUserId;
    }

    public void setTriggeredByUserId(UUID triggeredByUserId) {
        this.triggeredByUserId = triggeredByUserId;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
