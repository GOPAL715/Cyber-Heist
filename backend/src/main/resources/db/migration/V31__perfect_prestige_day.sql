-- =====================================================================
-- Cyber Heist - Phase 39: the Perfect Prestige Day capstone
--
-- PERFECT_PRESTIGE_DAYS counts business dates on which every objective
-- was completed at prestige tier 3. The derivation (grouping completed
-- tier-3 progress rows by their challenge date) lives in
-- PlayerStatsService beside every other counter; this migration only
-- widens the requirement-type check and seeds the row.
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
        'MEMORY_SOLVED', 'BINARY_SOLVED', 'PERFECT_PRESTIGE_DAYS'
    )
);

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000042', 'PERFECT_PRESTIGE_DAY', 'Perfect Prestige Day',
 'Complete every objective at prestige tier 3 in a single day.', 'DAILY', 'PERFECT_PRESTIGE_DAYS',
 1, 1000, 500, '🌞', 310);
