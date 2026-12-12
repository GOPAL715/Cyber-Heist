-- =====================================================================
-- Cyber Heist - Phase 75: hot-path indexes (tech phase)
--
-- The milestone evaluation door runs on nearly every action and its
-- family measures all filter puzzle_attempts by user, SUCCEEDED
-- status, mission ownership and (for per-family and distinct-family
-- counts) puzzle_type - none of which the existing single-column
-- indexes serve together. The prestige-tier daily derivation filters
-- daily_challenge_progress by user, tier 3 and completed. Mission
-- listing filters active and orders by level. Three composite
-- indexes close those gaps; creation is online-safe at this scale
-- and names follow the existing idx_ convention.
-- =====================================================================

CREATE INDEX idx_puzzle_attempts_user_status_type ON puzzle_attempts (user_id, status, puzzle_type);

CREATE INDEX idx_dcp_user_prestige_completed ON daily_challenge_progress (user_id, prestige_level, completed);

CREATE INDEX idx_missions_active_level ON missions (active, required_level);
