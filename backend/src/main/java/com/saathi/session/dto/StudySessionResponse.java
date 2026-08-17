package com.saathi.session.dto;

import com.saathi.common.enums.SessionStatus;
import com.saathi.common.enums.SessionType;
import com.saathi.session.entity.StudySession;
import com.saathi.subject.dto.SubjectDto;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public class StudySessionResponse {

    private UUID id;
    private SubjectDto subject;
    private SessionType sessionType;
    private SessionStatus status;
    private String objective;
    private int plannedDurationSeconds;
    private int actualDurationSeconds;
    private int currentElapsedSeconds;
    private Instant startedAt;
    private Instant completedAt;
    private Instant lastResumedAt;
    private Instant createdAt;

    public StudySessionResponse() {
    }

    public static StudySessionResponse fromEntity(StudySession session) {
        if (session == null) return null;
        StudySessionResponse response = new StudySessionResponse();
        response.setId(session.getId());

        if (session.getSubject() != null) {
            response.setSubject(SubjectDto.fromEntity(session.getSubject()));
        }

        response.setSessionType(session.getSessionType());
        response.setStatus(session.getStatus());
        response.setObjective(session.getObjective());
        response.setPlannedDurationSeconds(session.getPlannedDurationSeconds());
        response.setActualDurationSeconds(session.getActualDurationSeconds());
        response.setStartedAt(session.getStartedAt());
        response.setCompletedAt(session.getCompletedAt());
        response.setLastResumedAt(session.getLastResumedAt());
        response.setCreatedAt(session.getCreatedAt());

        // Dynamically compute current active elapsed seconds
        int elapsed = session.getAccumulatedSeconds();
        if (session.getStatus() == SessionStatus.RUNNING && session.getLastResumedAt() != null) {
            long currentSegment = Duration.between(session.getLastResumedAt(), Instant.now()).getSeconds();
            if (currentSegment > 0) {
                elapsed += (int) currentSegment;
            }
        } else if (session.getStatus() == SessionStatus.COMPLETED || session.getStatus() == SessionStatus.CANCELLED) {
            elapsed = session.getActualDurationSeconds();
        }
        response.setCurrentElapsedSeconds(elapsed);

        return response;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public SubjectDto getSubject() {
        return subject;
    }

    public void setSubject(SubjectDto subject) {
        this.subject = subject;
    }

    public SessionType getSessionType() {
        return sessionType;
    }

    public void setSessionType(SessionType sessionType) {
        this.sessionType = sessionType;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public void setStatus(SessionStatus status) {
        this.status = status;
    }

    public String getObjective() {
        return objective;
    }

    public void setObjective(String objective) {
        this.objective = objective;
    }

    public int getPlannedDurationSeconds() {
        return plannedDurationSeconds;
    }

    public void setPlannedDurationSeconds(int plannedDurationSeconds) {
        this.plannedDurationSeconds = plannedDurationSeconds;
    }

    public int getActualDurationSeconds() {
        return actualDurationSeconds;
    }

    public void setActualDurationSeconds(int actualDurationSeconds) {
        this.actualDurationSeconds = actualDurationSeconds;
    }

    public int getCurrentElapsedSeconds() {
        return currentElapsedSeconds;
    }

    public void setCurrentElapsedSeconds(int currentElapsedSeconds) {
        this.currentElapsedSeconds = currentElapsedSeconds;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public Instant getLastResumedAt() {
        return lastResumedAt;
    }

    public void setLastResumedAt(Instant lastResumedAt) {
        this.lastResumedAt = lastResumedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
