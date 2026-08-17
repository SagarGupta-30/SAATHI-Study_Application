package com.saathi.common.enums;

public enum NotificationType {
    // Partner
    PARTNER_REQUEST,
    PARTNER_ACCEPTED,
    PARTNER_REMOVED,

    // Study Sessions
    STUDY_INVITATION,
    STUDY_STARTED,
    STUDY_PAUSED,
    STUDY_COMPLETED,
    SESSION_STARTED,
    SESSION_COMPLETED,

    // Goals
    GOAL_REMINDER,
    GOAL_DUE_SOON,
    GOAL_OVERDUE,
    GOAL_COMPLETED,

    // Schedules
    SCHEDULE_REMINDER,
    SCHEDULE_UPCOMING,
    SCHEDULE_STARTING,
    SCHEDULE_MISSED,
    SCHEDULE_COMPLETED,
    SCHEDULE_SKIPPED,

    // Planning & Streaks
    DAILY_PLAN,
    DAILY_PLAN_SUMMARY,
    STUDY_STREAK,
    STREAK_MILESTONE,

    // Motivational
    ENCOURAGEMENT
}
