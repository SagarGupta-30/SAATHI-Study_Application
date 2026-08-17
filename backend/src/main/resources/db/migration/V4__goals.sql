-- =============================================================================
-- SAATHI DATABASE MIGRATION: V4__goals.sql
-- Description: Add progress field to goals, fix status default, add index
-- =============================================================================

-- 1. Add progress percentage column (0-100)
ALTER TABLE goals ADD COLUMN IF NOT EXISTS progress INT NOT NULL DEFAULT 0;

-- 2. Update status column default from 'IN_PROGRESS' to 'TODO'
ALTER TABLE goals ALTER COLUMN status SET DEFAULT 'TODO';

-- 3. Add index for target_date queries (used by today's goals endpoint)
CREATE INDEX IF NOT EXISTS idx_goals_user_target_date ON goals(user_id, target_date);

-- 4. Add index for goal_type filter queries
CREATE INDEX IF NOT EXISTS idx_goals_user_type ON goals(user_id, goal_type);

-- 5. Add index for priority filter queries
CREATE INDEX IF NOT EXISTS idx_goals_user_priority ON goals(user_id, priority);
