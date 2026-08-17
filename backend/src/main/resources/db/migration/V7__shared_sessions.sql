-- =============================================================================
-- SAATHI DATABASE MIGRATION: V7__shared_sessions.sql
-- Description: Enhancements for Start Together Shared Study Sessions & Participants
-- =============================================================================

ALTER TABLE shared_study_sessions ADD COLUMN IF NOT EXISTS planned_duration_seconds INT NOT NULL DEFAULT 1500;
ALTER TABLE shared_study_sessions ADD COLUMN IF NOT EXISTS objective TEXT;
ALTER TABLE shared_study_sessions ADD COLUMN IF NOT EXISTS total_paused_duration_seconds INT NOT NULL DEFAULT 0;
ALTER TABLE shared_study_sessions ADD COLUMN IF NOT EXISTS last_paused_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE shared_session_participants ADD COLUMN IF NOT EXISTS participation_duration_seconds INT NOT NULL DEFAULT 0;
ALTER TABLE shared_session_participants ADD COLUMN IF NOT EXISTS individual_session_id UUID REFERENCES study_sessions(id) ON DELETE SET NULL;
ALTER TABLE shared_session_participants ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_shared_session_part_user ON shared_session_participants(user_id, status);
CREATE INDEX IF NOT EXISTS idx_shared_session_part_session ON shared_session_participants(shared_session_id, status);
CREATE INDEX IF NOT EXISTS idx_shared_session_host_state ON shared_study_sessions(host_id, session_state);
