package com.saathi.session.shared.dto;

import com.saathi.common.enums.SessionType;
import com.saathi.common.enums.SharedSessionState;
import com.saathi.session.entity.SharedStudySession;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class SharedStudySessionDto {

    private UUID id;
    private UUID hostId;
    private String hostDisplayName;
    private String hostFirstName;
    private String hostLastName;
    private String title;
    private UUID subjectId;
    private String subjectName;
    private String subjectColor;
    private SessionType sessionType;
    private SharedSessionState sessionState;
    private int plannedDurationSeconds;
    private int remainingSeconds;
    private int totalPausedDurationSeconds;
    private String objective;
    private Instant scheduledStartTime;
    private Instant actualStartTime;
    private Instant actualEndTime;
    private Instant lastPausedAt;
    private List<SharedSessionParticipantDto> participants;

    public SharedStudySessionDto() {
    }

    public static SharedStudySessionDto fromEntity(SharedStudySession session, List<SharedSessionParticipantDto> participants) {
        SharedStudySessionDto dto = new SharedStudySessionDto();
        dto.id = session.getId();
        if (session.getHost() != null) {
            dto.hostId = session.getHost().getId();
            dto.hostDisplayName = session.getHost().getDisplayName();
            dto.hostFirstName = session.getHost().getFirstName();
            dto.hostLastName = session.getHost().getLastName();
        }
        dto.title = session.getTitle();
        if (session.getSubject() != null) {
            dto.subjectId = session.getSubject().getId();
            dto.subjectName = session.getSubject().getName();
            dto.subjectColor = session.getSubject().getColorCode();
        }
        dto.sessionType = session.getSessionType();
        dto.sessionState = session.getSessionState();
        dto.plannedDurationSeconds = session.getPlannedDurationSeconds();
        dto.totalPausedDurationSeconds = session.getTotalPausedDurationSeconds();
        dto.objective = session.getObjective();
        dto.scheduledStartTime = session.getScheduledStartTime();
        dto.actualStartTime = session.getActualStartTime();
        dto.actualEndTime = session.getActualEndTime();
        dto.lastPausedAt = session.getLastPausedAt();
        dto.participants = participants;

        // Calculate remaining seconds
        if (session.getSessionState() == SharedSessionState.WAITING) {
            dto.remainingSeconds = session.getPlannedDurationSeconds();
        } else if (session.getSessionState() == SharedSessionState.ACTIVE) {
            if (session.getActualStartTime() != null) {
                long elapsed = Instant.now().getEpochSecond() - session.getActualStartTime().getEpochSecond() - session.getTotalPausedDurationSeconds();
                dto.remainingSeconds = (int) Math.max(0, session.getPlannedDurationSeconds() - elapsed);
            } else {
                dto.remainingSeconds = session.getPlannedDurationSeconds();
            }
        } else if (session.getSessionState() == SharedSessionState.PAUSED) {
            if (session.getActualStartTime() != null && session.getLastPausedAt() != null) {
                long elapsed = session.getLastPausedAt().getEpochSecond() - session.getActualStartTime().getEpochSecond() - session.getTotalPausedDurationSeconds();
                dto.remainingSeconds = (int) Math.max(0, session.getPlannedDurationSeconds() - elapsed);
            } else {
                dto.remainingSeconds = session.getPlannedDurationSeconds();
            }
        } else {
            dto.remainingSeconds = 0;
        }

        return dto;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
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

    public String getHostFirstName() {
        return hostFirstName;
    }

    public void setHostFirstName(String hostFirstName) {
        this.hostFirstName = hostFirstName;
    }

    public String getHostLastName() {
        return hostLastName;
    }

    public void setHostLastName(String hostLastName) {
        this.hostLastName = hostLastName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public UUID getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(UUID subjectId) {
        this.subjectId = subjectId;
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

    public SessionType getSessionType() {
        return sessionType;
    }

    public void setSessionType(SessionType sessionType) {
        this.sessionType = sessionType;
    }

    public SharedSessionState getSessionState() {
        return sessionState;
    }

    public void setSessionState(SharedSessionState sessionState) {
        this.sessionState = sessionState;
    }

    public int getPlannedDurationSeconds() {
        return plannedDurationSeconds;
    }

    public void setPlannedDurationSeconds(int plannedDurationSeconds) {
        this.plannedDurationSeconds = plannedDurationSeconds;
    }

    public int getRemainingSeconds() {
        return remainingSeconds;
    }

    public void setRemainingSeconds(int remainingSeconds) {
        this.remainingSeconds = remainingSeconds;
    }

    public int getTotalPausedDurationSeconds() {
        return totalPausedDurationSeconds;
    }

    public void setTotalPausedDurationSeconds(int totalPausedDurationSeconds) {
        this.totalPausedDurationSeconds = totalPausedDurationSeconds;
    }

    public String getObjective() {
        return objective;
    }

    public void setObjective(String objective) {
        this.objective = objective;
    }

    public Instant getScheduledStartTime() {
        return scheduledStartTime;
    }

    public void setScheduledStartTime(Instant scheduledStartTime) {
        this.scheduledStartTime = scheduledStartTime;
    }

    public Instant getActualStartTime() {
        return actualStartTime;
    }

    public void setActualStartTime(Instant actualStartTime) {
        this.actualStartTime = actualStartTime;
    }

    public Instant getActualEndTime() {
        return actualEndTime;
    }

    public void setActualEndTime(Instant actualEndTime) {
        this.actualEndTime = actualEndTime;
    }

    public Instant getLastPausedAt() {
        return lastPausedAt;
    }

    public void setLastPausedAt(Instant lastPausedAt) {
        this.lastPausedAt = lastPausedAt;
    }

    public List<SharedSessionParticipantDto> getParticipants() {
        return participants;
    }

    public void setParticipants(List<SharedSessionParticipantDto> participants) {
        this.participants = participants;
    }
}
