-- =============================================================================
-- SAATHI DATABASE MIGRATION: V3__study_sessions.sql
-- Description: Enhancements to study_sessions table & study_session_intervals
-- =============================================================================

-- 1. Enhance study_sessions table with seconds-based duration & interval tracking
ALTER TABLE study_sessions ADD COLUMN IF NOT EXISTS objective TEXT;
ALTER TABLE study_sessions ADD COLUMN IF NOT EXISTS planned_duration_seconds INT NOT NULL DEFAULT 1500;
ALTER TABLE study_sessions ADD COLUMN IF NOT EXISTS actual_duration_seconds INT NOT NULL DEFAULT 0;
ALTER TABLE study_sessions ADD COLUMN IF NOT EXISTS started_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE study_sessions ADD COLUMN IF NOT EXISTS completed_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE study_sessions ADD COLUMN IF NOT EXISTS last_resumed_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE study_sessions ADD COLUMN IF NOT EXISTS accumulated_seconds INT NOT NULL DEFAULT 0;

-- 2. Create study_session_intervals table for exact active interval tracking
CREATE TABLE IF NOT EXISTS study_session_intervals (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES study_sessions(id) ON DELETE CASCADE,
    started_at TIMESTAMP WITH TIME ZONE NOT NULL,
    ended_at TIMESTAMP WITH TIME ZONE,
    duration_seconds INT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Add performance indexes for sessions and intervals
CREATE INDEX IF NOT EXISTS idx_study_sessions_user_created ON study_sessions (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_study_sessions_user_status ON study_sessions (user_id, status);
CREATE INDEX IF NOT EXISTS idx_study_sessions_user_subject ON study_sessions (user_id, subject_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_session_intervals_session ON study_session_intervals (session_id);
