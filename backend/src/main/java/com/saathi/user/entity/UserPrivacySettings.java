package com.saathi.user.entity;

import com.saathi.common.enums.ScheduleVisibility;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_privacy_settings")
public class UserPrivacySettings {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(columnDefinition = "UUID")
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "schedule_visibility", nullable = false, length = 20)
    private ScheduleVisibility scheduleVisibility = ScheduleVisibility.PARTNERS_ONLY;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_visibility", nullable = false, length = 20)
    private ScheduleVisibility sessionVisibility = ScheduleVisibility.PARTNERS_ONLY;

    @Enumerated(EnumType.STRING)
    @Column(name = "stats_visibility", nullable = false, length = 20)
    private ScheduleVisibility statsVisibility = ScheduleVisibility.PARTNERS_ONLY;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public UserPrivacySettings() {
    }

    public UserPrivacySettings(User user) {
        this.user = user;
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

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public ScheduleVisibility getScheduleVisibility() {
        return scheduleVisibility;
    }

    public void setScheduleVisibility(ScheduleVisibility scheduleVisibility) {
        this.scheduleVisibility = scheduleVisibility;
    }

    public ScheduleVisibility getSessionVisibility() {
        return sessionVisibility;
    }

    public void setSessionVisibility(ScheduleVisibility sessionVisibility) {
        this.sessionVisibility = sessionVisibility;
    }

    public ScheduleVisibility getStatsVisibility() {
        return statsVisibility;
    }

    public void setStatsVisibility(ScheduleVisibility statsVisibility) {
        this.statsVisibility = statsVisibility;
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
