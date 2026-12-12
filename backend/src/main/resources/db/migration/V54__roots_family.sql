-- =====================================================================
-- Cyber Heist - Phase 62: the ROOTS puzzle family
--
-- A twenty-ninth PuzzleType: square roots of perfect squares
-- (EASY/MEDIUM) and cube roots of perfect cubes (HARD/ELITE) -
-- answers exact by construction and re-derived on submission,
-- never stored. Every table that stores a puzzle_type gains the
-- value in its CHECK constraint, following the established family
-- pattern. Content adopting the family: THE_RADICAL (level 28,
-- ROOTS/PATTERN/ROOTS), the TAKE_ROOT mission, and the Radical
-- achievement/title for ten root solves.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS')
);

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
        'PERFECT_PRESTIGE_WEEKS', 'GRID_SOLVED', 'PERFECT_PRESTIGE_MONTHS', 'ROMAN_SOLVED',
        'PERFECT_PRESTIGE_YEARS', 'CLOCK_SOLVED', 'EQUATION_SOLVED', 'FRACTION_SOLVED',
        'PRIME_SOLVED', 'PERCENTAGE_SOLVED', 'GCDLCM_SOLVED', 'TEMPERATURE_SOLVED',
        'LENGTH_SOLVED', 'WEIGHT_SOLVED', 'POWERS_SOLVED', 'SPEED_SOLVED',
        'COMBINATORICS_SOLVED', 'AREA_SOLVED', 'VOLUME_SOLVED', 'DURATION_SOLVED',
        'ROUNDING_SOLVED', 'ROOTS_SOLVED'
    )
);

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000031', 'THE_RADICAL', 'The Radical',
 'It pulls every number back to its roots and guards the spot where they grow. Dig precisely or stay buried under the power.',
 'HARD', 28, 45, 3, 1850, 1250, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000091', '41111111-0000-4000-8000-000000000031', 1, 'First Root',
 'Its vault grows from perfect cubes, three digits deep. Take the cube root before the roots take hold.',
 'ROOTS', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000092', '41111111-0000-4000-8000-000000000031', 2, 'Growing Patterns',
 'The shoots follow a pattern only the gardener admits. Read the growth or be overgrown.',
 'PATTERN', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000093', '41111111-0000-4000-8000-000000000031', 3, 'Deep Root',
 'One last cube at full weight, buried five digits down. Dig the root out exactly or the core stays sealed.',
 'ROOTS', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000047', 'TAKE_ROOT', 'Take Root',
 'The reactor roots are buried under perfect powers. Dig them out by hand or the core stays sealed.',
 'NETWORK', 'MEDIUM', 9, 400, 200, 28, 240, TRUE, 'ROOTS');

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000065', 'ROOTS_SOLVED', 'Radical',
 'Solve 10 root puzzles.', 'PUZZLES', 'ROOTS_SOLVED',
 10, 300, 150, '√', 141);
