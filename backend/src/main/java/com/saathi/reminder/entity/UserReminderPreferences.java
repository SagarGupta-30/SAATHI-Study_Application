package com.saathi.reminder.entity;

import com.saathi.user.entity.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "user_reminder_preferences")
public class UserReminderPreferences {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(columnDefinition = "UUID")
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "schedule_reminders_enabled", nullable = false)
    private boolean scheduleRemindersEnabled = true;

    @Column(name = "goal_reminders_enabled", nullable = false)
    private boolean goalRemindersEnabled = true;

    @Column(name = "daily_summary_enabled", nullable = false)
    private boolean dailySummaryEnabled = true;

    @Column(name = "streak_reminders_enabled", nullable = false)
    private boolean streakRemindersEnabled = true;

    @Column(name = "quiet_hours_enabled", nullable = false)
    private boolean quietHoursEnabled = true;

    @Column(name = "quiet_hours_start", nullable = false)
    private LocalTime quietHoursStart = LocalTime.of(22, 0);

    @Column(name = "quiet_hours_end", nullable = false)
    private LocalTime quietHoursEnd = LocalTime.of(7, 0);

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public UserReminderPreferences() {
    }

    public UserReminderPreferences(User user) {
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

    public boolean isScheduleRemindersEnabled() {
        return scheduleRemindersEnabled;
    }

    public void setScheduleRemindersEnabled(boolean scheduleRemindersEnabled) {
        this.scheduleRemindersEnabled = scheduleRemindersEnabled;
    }

    public boolean isGoalRemindersEnabled() {
        return goalRemindersEnabled;
    }

    public void setGoalRemindersEnabled(boolean goalRemindersEnabled) {
        this.goalRemindersEnabled = goalRemindersEnabled;
    }

    public boolean isDailySummaryEnabled() {
        return dailySummaryEnabled;
    }

    public void setDailySummaryEnabled(boolean dailySummaryEnabled) {
        this.dailySummaryEnabled = dailySummaryEnabled;
    }

    public boolean isStreakRemindersEnabled() {
        return streakRemindersEnabled;
    }

    public void setStreakRemindersEnabled(boolean streakRemindersEnabled) {
        this.streakRemindersEnabled = streakRemindersEnabled;
    }

    public boolean isQuietHoursEnabled() {
        return quietHoursEnabled;
    }

    public void setQuietHoursEnabled(boolean quietHoursEnabled) {
        this.quietHoursEnabled = quietHoursEnabled;
    }

    public LocalTime getQuietHoursStart() {
        return quietHoursStart;
    }

    public void setQuietHoursStart(LocalTime quietHoursStart) {
        this.quietHoursStart = quietHoursStart;
    }

    public LocalTime getQuietHoursEnd() {
        return quietHoursEnd;
    }

    public void setQuietHoursEnd(LocalTime quietHoursEnd) {
        this.quietHoursEnd = quietHoursEnd;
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
