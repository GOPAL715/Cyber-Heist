-- =====================================================================
-- Cyber Heist - Phase 30: the capstone achievement
--
-- LADDER_COMPLETE needs a counter the catalogue did not have: distinct
-- bosses defeated. BOSSES_DEFEATED counts victory rows, so farming the
-- easiest boss nine times would satisfy a naive value-9 row; this new
-- requirement type counts distinct boss ids instead, which is what
-- "defeat all nine bosses" actually means. The derivation lives in
-- PlayerStatsService beside every other counter - no expression is
-- ever evaluated from the row.
-- =====================================================================

ALTER TABLE achievements DROP CONSTRAINT ck_achievements_requirement_type;
ALTER TABLE achievements ADD CONSTRAINT ck_achievements_requirement_type CHECK (
    requirement_type IN (
        'MISSIONS_COMPLETED', 'PUZZLES_SOLVED',
        'CIPHER_SOLVED', 'LOGIC_SOLVED', 'PATTERN_SOLVED',
        'SEQUENCE_SOLVED', 'TIMED_SOLVED',
        'PLAYER_LEVEL', 'COINS_EARNED',
        'ITEMS_OWNED', 'ITEMS_EQUIPPED',
        'SKILLS_UNLOCKED', 'SKILL_LEVEL',
        'BOSSES_DEFEATED', 'DAILY_CHALLENGES_COMPLETED', 'LOGIN_STREAK',
        'CONSUMABLES_USED', 'DUELS_WON', 'DISTINCT_BOSSES_DEFEATED'
    )
);

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000035', 'LADDER_COMPLETE', 'Complete the Ladder',
 'Defeat all nine bosses.', 'BOSSES', 'DISTINCT_BOSSES_DEFEATED',
 9, 1000, 500, '👑', 290);
