-- =====================================================================
-- Cyber Heist - Phase 57: the COMBINATORICS puzzle family
--
-- A twenty-fourth PuzzleType: count permutations (EASY/ELITE) and
-- combinations (MEDIUM/HARD) - exact integer counts re-derived on
-- submission, never stored. Every table that stores a puzzle_type
-- gains the value in its CHECK constraint, following the established
-- family pattern. Content adopting the family: THE_COMBINATOR
-- (level 11, COMBINATORICS/LOGIC/COMBINATORICS), the
-- COMBINATION_LOCK mission, and the Combinatorialist
-- achievement/title for ten combinatorics solves.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS')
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
        'COMBINATORICS_SOLVED'
    )
);

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000026', 'THE_COMBINATOR', 'The Combinator',
 'It counts every way in and every way out, then locks all but one. The right arrangement is the only door it leaves.',
 'HARD', 11, 45, 3, 1600, 1000, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000076', '41111111-0000-4000-8000-000000000026', 1, 'Counted Doors',
 'Its corridor has more combinations than corridors. Count the ways in before it counts you out.',
 'COMBINATORICS', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000077', '41111111-0000-4000-8000-000000000026', 2, 'Dial Logic',
 'The dials turn in an order only deduction reveals. Arrange them correctly or stay arranged.',
 'LOGIC', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000078', '41111111-0000-4000-8000-000000000026', 3, 'Every Way Out',
 'One last count at full weight: every ordered way there is, to the digit. Name it and the lock opens.',
 'COMBINATORICS', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000042', 'COMBINATION_LOCK', 'Combination Lock',
 'The dial lock opens only for the right count of arrangements. Work out how many ways in, or be one of them.',
 'NETWORK', 'MEDIUM', 9, 350, 175, 28, 240, TRUE, 'COMBINATORICS');

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000060', 'COMBINATORICS_SOLVED', 'Combinatorialist',
 'Solve 10 combinatorics puzzles.', 'PUZZLES', 'COMBINATORICS_SOLVED',
 10, 300, 150, '🔀', 136);
