package com.saathi.session.shared.dto;

import com.saathi.common.enums.ParticipantStatus;
import com.saathi.session.entity.SharedSessionParticipant;

import java.time.Instant;
import java.util.UUID;

public class SharedSessionParticipantDto {

    private UUID userId;
    private String displayName;
    private String firstName;
    private String lastName;
    private ParticipantStatus status;
    private Instant joinedAt;
    private Instant leftAt;
    private int participationDurationSeconds;

    public SharedSessionParticipantDto() {
    }

    public static SharedSessionParticipantDto fromEntity(SharedSessionParticipant p) {
        SharedSessionParticipantDto dto = new SharedSessionParticipantDto();
        if (p.getUser() != null) {
            dto.userId = p.getUser().getId();
            dto.displayName = p.getUser().getDisplayName();
            dto.firstName = p.getUser().getFirstName();
            dto.lastName = p.getUser().getLastName();
        }
        dto.status = p.getStatus();
        dto.joinedAt = p.getJoinedAt();
        dto.leftAt = p.getLeftAt();
        dto.participationDurationSeconds = p.getParticipationDurationSeconds();
        return dto;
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

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public ParticipantStatus getStatus() {
        return status;
    }

    public void setStatus(ParticipantStatus status) {
        this.status = status;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(Instant joinedAt) {
        this.joinedAt = joinedAt;
    }

    public Instant getLeftAt() {
        return leftAt;
    }

    public void setLeftAt(Instant leftAt) {
        this.leftAt = leftAt;
    }

    public int getParticipationDurationSeconds() {
        return participationDurationSeconds;
    }

    public void setParticipationDurationSeconds(int participationDurationSeconds) {
        this.participationDurationSeconds = participationDurationSeconds;
    }
}
