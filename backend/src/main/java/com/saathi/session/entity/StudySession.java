package com.saathi.session.entity;

import com.saathi.common.enums.SessionStatus;
import com.saathi.common.enums.SessionType;
import com.saathi.goal.entity.Goal;
import com.saathi.schedule.entity.DailySchedule;
import com.saathi.subject.entity.Subject;
import com.saathi.user.entity.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "study_sessions")
public class StudySession {

    @Id
    @Column(columnDefinition = "UUID")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "goal_id")
    private Goal goal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "daily_schedule_id")
    private DailySchedule dailySchedule;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_type", nullable = false, length = 30)
    private SessionType sessionType = SessionType.POMODORO;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private SessionStatus status = SessionStatus.PLANNED;

    @Column(name = "objective", columnDefinition = "TEXT")
    private String objective;

    @Column(name = "planned_duration_seconds", nullable = false)
    private int plannedDurationSeconds = 1500;

    @Column(name = "actual_duration_seconds", nullable = false)
    private int actualDurationSeconds = 0;

    @Column(name = "start_time", nullable = false)
    private Instant startedAt;

    @Column(name = "end_time")
    private Instant completedAt;


    @Column(name = "last_resumed_at")
    private Instant lastResumedAt;

    @Column(name = "accumulated_seconds", nullable = false)
    private int accumulatedSeconds = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public StudySession() {
    }

    public StudySession(User user, Subject subject, SessionType sessionType, int plannedDurationSeconds, String objective) {
        this.user = user;
        this.subject = subject;
        this.sessionType = sessionType;
        this.plannedDurationSeconds = plannedDurationSeconds;
        this.objective = objective;
        this.status = SessionStatus.RUNNING;
        Instant now = Instant.now();
        this.startedAt = now;
        this.lastResumedAt = now;
    }

    public StudySession(User user, Subject subject, int plannedDurationMinutes, SessionType sessionType) {
        this(user, subject, sessionType, plannedDurationMinutes * 60, null);
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Subject getSubject() {
        return subject;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
    }

    public Goal getGoal() {
        return goal;
    }

    public void setGoal(Goal goal) {
        this.goal = goal;
    }

    public DailySchedule getDailySchedule() {
        return dailySchedule;
    }

    public void setDailySchedule(DailySchedule dailySchedule) {
        this.dailySchedule = dailySchedule;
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

    public int getActualDurationMinutes() {
        return actualDurationSeconds / 60;
    }

    public void setActualDurationMinutes(int minutes) {
        this.actualDurationSeconds = minutes * 60;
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

    public int getAccumulatedSeconds() {
        return accumulatedSeconds;
    }

    public void setAccumulatedSeconds(int accumulatedSeconds) {
        this.accumulatedSeconds = accumulatedSeconds;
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
