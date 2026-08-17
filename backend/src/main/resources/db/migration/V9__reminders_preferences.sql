-- =============================================================================
-- Migration V9: Reminders & Preferences
-- =============================================================================

ALTER TABLE notifications ADD COLUMN reminder_key VARCHAR(150);
CREATE INDEX idx_notifications_user_reminder_key ON notifications(user_id, reminder_key);

CREATE TABLE user_reminder_preferences (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    schedule_reminders_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    goal_reminders_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    daily_summary_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    streak_reminders_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    quiet_hours_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    quiet_hours_start TIME NOT NULL DEFAULT '22:00:00',
    quiet_hours_end TIME NOT NULL DEFAULT '07:00:00',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_reminder_prefs_user_id ON user_reminder_preferences(user_id);
