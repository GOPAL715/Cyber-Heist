-- =====================================================================
-- Cyber Heist - Phase 34: prestige ultra-capstones
--
-- The two achievements Phase 32's capstones point at: completing the
-- whole catalogue at the top prestige tier. Targets are the current
-- catalogue sizes (25 missions, 9 bosses) - a future content drop
-- raises the bar only by a deliberate sequel row, never silently.
-- Derivations are counted from the tier columns Phases 29/31 recorded,
-- so nothing here can be earned by restating a request.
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
        'PRESTIGE3_MISSIONS_COMPLETED', 'PRESTIGE3_BOSSES_DEFEATED'
    )
);

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000038', 'GRAND_TOUR', 'Grand Tour',
 'Complete every mission at prestige tier 3.', 'MISSIONS', 'PRESTIGE3_MISSIONS_COMPLETED',
 25, 2000, 1000, '🚀', 48),
('51111111-0000-4000-8000-000000000039', 'PRESTIGE_CONQUEROR', 'Prestige Conqueror',
 'Defeat all nine bosses at prestige tier 3.', 'BOSSES', 'PRESTIGE3_BOSSES_DEFEATED',
 9, 2500, 1250, '💎', 310);
