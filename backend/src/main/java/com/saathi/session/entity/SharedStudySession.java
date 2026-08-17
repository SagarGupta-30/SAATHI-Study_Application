package com.saathi.session.entity;

import com.saathi.common.enums.SessionType;
import com.saathi.common.enums.SharedSessionState;
import com.saathi.subject.entity.Subject;
import com.saathi.user.entity.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shared_study_sessions")
public class SharedStudySession {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(columnDefinition = "UUID")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "host_id", nullable = false)
    private User host;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @Column(nullable = false, length = 150)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_type", nullable = false, length = 20)
    private SessionType sessionType = SessionType.POMODORO;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_state", nullable = false, length = 20)
    private SharedSessionState sessionState = SharedSessionState.WAITING;

    @Column(name = "planned_duration_seconds", nullable = false)
    private int plannedDurationSeconds = 1500;

    @Column(columnDefinition = "TEXT")
    private String objective;

    @Column(name = "total_paused_duration_seconds", nullable = false)
    private int totalPausedDurationSeconds = 0;

    @Column(name = "last_paused_at")
    private Instant lastPausedAt;

    @Column(name = "scheduled_start_time")
    private Instant scheduledStartTime;

    @Column(name = "actual_start_time")
    private Instant actualStartTime;

    @Column(name = "actual_end_time")
    private Instant actualEndTime;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public SharedStudySession() {
    }

    public SharedStudySession(User host, String title, SessionType sessionType, int plannedDurationSeconds, String objective) {
        this.host = host;
        this.title = title;
        this.sessionType = sessionType;
        this.plannedDurationSeconds = plannedDurationSeconds > 0 ? plannedDurationSeconds : 1500;
        this.objective = objective;
        this.sessionState = SharedSessionState.WAITING;
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public User getHost() {
        return host;
    }

    public void setHost(User host) {
        this.host = host;
    }

    public Subject getSubject() {
        return subject;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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

    public String getObjective() {
        return objective;
    }

    public void setObjective(String objective) {
        this.objective = objective;
    }

    public int getTotalPausedDurationSeconds() {
        return totalPausedDurationSeconds;
    }

    public void setTotalPausedDurationSeconds(int totalPausedDurationSeconds) {
        this.totalPausedDurationSeconds = totalPausedDurationSeconds;
    }

    public Instant getLastPausedAt() {
        return lastPausedAt;
    }

    public void setLastPausedAt(Instant lastPausedAt) {
        this.lastPausedAt = lastPausedAt;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
