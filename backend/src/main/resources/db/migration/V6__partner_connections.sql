-- =============================================================================
-- SAATHI DATABASE MIGRATION: V6__partner_connections.sql
-- Description: Indexes for Partner Connections & Requests optimization
-- =============================================================================

CREATE INDEX IF NOT EXISTS idx_partner_conn_user_status ON partner_connections(user_id, status);
CREATE INDEX IF NOT EXISTS idx_partner_conn_pair_status ON partner_connections(user_id, partner_id, status);
CREATE INDEX IF NOT EXISTS idx_partner_req_pair_status ON partner_requests(sender_id, receiver_id, status);
