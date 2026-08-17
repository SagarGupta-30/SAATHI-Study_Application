package com.saathi.presence.dto;

import com.saathi.presence.model.PresenceStatus;
import java.time.Instant;
import java.util.UUID;

public class UserPresenceDto {

    private UUID userId;
    private String displayName;
    private PresenceStatus status;
    private Instant lastSeen;
    private String currentSubjectName;
    private String currentSubjectColor;
    private UUID sharedSessionId;

    public UserPresenceDto() {
    }

    public UserPresenceDto(UUID userId, String displayName, PresenceStatus status, Instant lastSeen, String currentSubjectName, String currentSubjectColor, UUID sharedSessionId) {
        this.userId = userId;
        this.displayName = displayName;
        this.status = status;
        this.lastSeen = lastSeen;
        this.currentSubjectName = currentSubjectName;
        this.currentSubjectColor = currentSubjectColor;
        this.sharedSessionId = sharedSessionId;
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

    public Instant getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(Instant lastSeen) {
        this.lastSeen = lastSeen;
    }

    public String getCurrentSubjectName() {
        return currentSubjectName;
    }

    public void setCurrentSubjectName(String currentSubjectName) {
        this.currentSubjectName = currentSubjectName;
    }

    public String getCurrentSubjectColor() {
        return currentSubjectColor;
    }

    public void setCurrentSubjectColor(String currentSubjectColor) {
        this.currentSubjectColor = currentSubjectColor;
    }

    public UUID getSharedSessionId() {
        return sharedSessionId;
    }

    public void setSharedSessionId(UUID sharedSessionId) {
        this.sharedSessionId = sharedSessionId;
    }
}
