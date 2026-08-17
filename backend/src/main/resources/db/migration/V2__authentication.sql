-- =============================================================================
-- SAATHI DATABASE SCHEMA V2 (Authentication & Refresh Tokens)
-- Product Identity: Saathi - Study together. Grow together.
-- =============================================================================

-- 1. ADD ROLE COLUMN TO USERS TABLE
ALTER TABLE users ADD COLUMN role VARCHAR(30) NOT NULL DEFAULT 'ROLE_USER';

-- 2. REFRESH TOKENS TABLE
CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    is_revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. INDEXES FOR REFRESH TOKENS
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id, is_revoked);
CREATE INDEX idx_refresh_tokens_hash ON refresh_tokens(token_hash);
