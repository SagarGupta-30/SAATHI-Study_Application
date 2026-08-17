package com.saathi.session.entity;

import com.saathi.common.enums.ParticipantStatus;
import com.saathi.user.entity.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shared_session_participants", uniqueConstraints = {
        @UniqueConstraint(name = "uk_shared_session_participant", columnNames = {"shared_session_id", "user_id"})
})
public class SharedSessionParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(columnDefinition = "UUID")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shared_session_id", nullable = false)
    private SharedStudySession sharedStudySession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ParticipantStatus status = ParticipantStatus.JOINED;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    @Column(name = "left_at")
    private Instant leftAt;

    @Column(name = "participation_duration_minutes")
    private int participationDurationMinutes = 0;

    @Column(name = "participation_duration_seconds", nullable = false)
    private int participationDurationSeconds = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "individual_session_id")
    private StudySession individualSession;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public SharedSessionParticipant() {
    }

    public SharedSessionParticipant(SharedStudySession sharedStudySession, User user) {
        this.sharedStudySession = sharedStudySession;
        this.user = user;
        this.status = ParticipantStatus.JOINED;
        this.joinedAt = Instant.now();
    }

    public SharedSessionParticipant(SharedStudySession sharedStudySession, User user, ParticipantStatus status) {
        this.sharedStudySession = sharedStudySession;
        this.user = user;
        this.status = status;
        this.joinedAt = Instant.now();
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        if (joinedAt == null) {
            joinedAt = now;
        }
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

    public SharedStudySession getSharedStudySession() {
        return sharedStudySession;
    }

    public void setSharedStudySession(SharedStudySession sharedStudySession) {
        this.sharedStudySession = sharedStudySession;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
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

    public int getParticipationDurationMinutes() {
        return participationDurationMinutes;
    }

    public void setParticipationDurationMinutes(int participationDurationMinutes) {
        this.participationDurationMinutes = participationDurationMinutes;
    }

    public int getParticipationDurationSeconds() {
        return participationDurationSeconds;
    }

    public void setParticipationDurationSeconds(int participationDurationSeconds) {
        this.participationDurationSeconds = participationDurationSeconds;
    }

    public StudySession getIndividualSession() {
        return individualSession;
    }

    public void setIndividualSession(StudySession individualSession) {
        this.individualSession = individualSession;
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
