-- =====================================================================
-- Cyber Heist - Phase 32: prestige capstone achievements
--
-- Two end-of-ladder milestones for the Phase 28-31 prestige systems,
-- each measured by the highest prestige tier completed (a max, not a
-- count - solving tier 3 once is the feat, farming tier 1 is not):
--   PRESTIGE_MASTER  - any mission completed at prestige tier 3
--   TRIPLE_PRESTIGE  - any boss defeated at prestige tier 3
-- New requirement types keep the derivation in PlayerStatsService
-- beside every other counter; the check constraint widens with them.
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
        'HIGHEST_PRESTIGE_MISSION_TIER', 'HIGHEST_PRESTIGE_BOSS_TIER'
    )
);

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000036', 'PRESTIGE_MASTER', 'Prestige Master',
 'Complete a mission at prestige tier 3.', 'MISSIONS', 'HIGHEST_PRESTIGE_MISSION_TIER',
 3, 800, 400, '🔥', 45),
('51111111-0000-4000-8000-000000000037', 'TRIPLE_PRESTIGE', 'Triple Prestige',
 'Defeat a boss at prestige tier 3.', 'BOSSES', 'HIGHEST_PRESTIGE_BOSS_TIER',
 3, 1000, 500, '💎', 300);
