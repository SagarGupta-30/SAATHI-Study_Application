-- =============================================================================
-- SAATHI DATABASE MIGRATION: V5__schedule.sql
-- Description: Timetable and Daily Schedule enhancements for Step 7
-- =============================================================================

-- 1. Add is_active and notes columns to timetable_entries
ALTER TABLE timetable_entries ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE timetable_entries ADD COLUMN IF NOT EXISTS notes TEXT;

-- 2. Add goal_id and notes columns to daily_schedules
ALTER TABLE daily_schedules ADD COLUMN IF NOT EXISTS goal_id UUID REFERENCES goals(id) ON DELETE SET NULL;
ALTER TABLE daily_schedules ADD COLUMN IF NOT EXISTS notes TEXT;

-- 3. Indexes for fast retrieval and conflict checks
CREATE INDEX IF NOT EXISTS idx_timetable_user_day_time ON timetable_entries(user_id, day_of_week, start_time);
CREATE INDEX IF NOT EXISTS idx_daily_sched_user_date_time ON daily_schedules(user_id, schedule_date, start_time);
CREATE INDEX IF NOT EXISTS idx_daily_sched_source_tt ON daily_schedules(source_timetable_entry_id);
CREATE INDEX IF NOT EXISTS idx_study_sessions_daily_sched ON study_sessions(daily_schedule_id);
