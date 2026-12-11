-- =====================================================================
-- Cyber Heist - Phase 43: the Perfect Prestige Month capstone
--
-- PERFECT_PRESTIGE_MONTHS reads the same distinct-perfect-day count as
-- PERFECT_PRESTIGE_DAYS (Phase 39) and PERFECT_PRESTIGE_WEEKS
-- (Phase 41) with a threshold of thirty: a full tier-3 sweep on
-- thirty different business days. The derivation lives in
-- PlayerStatsService beside every other counter; this migration
-- only widens the requirement-type check and seeds the row.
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
        'CONSUMABLES_USED', 'DUELS_WON', 'DISTINCT_BOSSES_DEFEATED',
        'HIGHEST_PRESTIGE_MISSION_TIER', 'HIGHEST_PRESTIGE_BOSS_TIER',
        'PRESTIGE3_MISSIONS_COMPLETED', 'PRESTIGE3_BOSSES_DEFEATED',
        'MEMORY_SOLVED', 'BINARY_SOLVED', 'PERFECT_PRESTIGE_DAYS', 'COORDS_SOLVED',
        'PERFECT_PRESTIGE_WEEKS', 'GRID_SOLVED', 'PERFECT_PRESTIGE_MONTHS'
    )
);

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000046', 'PERFECT_PRESTIGE_MONTH', 'Perfect Prestige Month',
 'Complete every objective at prestige tier 3 on thirty different days.', 'DAILY', 'PERFECT_PRESTIGE_MONTHS',
 30, 3000, 1500, '📆', 312);
