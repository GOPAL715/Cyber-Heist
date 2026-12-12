-- =====================================================================
-- Cyber Heist - Phase 78: the Every Boss capstone
--
-- ALL_BOSSES reuses the DISTINCT_BOSSES_DEFEATED measure (Phase 30)
-- at the full current catalogue size: defeat each of the 44 bosses
-- at least once. No CHECK constraint change is needed - the
-- requirement type already exists - so this migration only seeds
-- the row; the title mapping (PlayerTitle.ALL_BOSSES) lives in code.
-- =====================================================================

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000076', 'ALL_BOSSES', 'Every Boss',
 'Defeat each of the 44 bosses at least once.', 'BOSSES', 'DISTINCT_BOSSES_DEFEATED',
 44, 3000, 1500, '⚔️', 152);
