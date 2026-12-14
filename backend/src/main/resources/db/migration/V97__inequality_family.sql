-- =====================================================================
-- Cyber Heist - Phase 121: the INEQUALITIES puzzle family
--
-- A fifty-first PuzzleType: solve a one-variable inequality for
-- its exact bound (built by answer first, so boundaries are always
-- whole; negative coefficients from HARD up flip the symbol) -
-- answers re-derived on submission, never stored. Every table
-- that stores a puzzle_type gains the value in its CHECK
-- constraint, following the established family pattern. Content
-- adopting the family: THE_THRESHOLD (level 24,
-- INEQUALITIES/LOGIC/INEQUALITIES), the BOUNDARY_LINE mission, and
-- the Inequalities achievement/title for ten inequality solves.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX', 'FIBONACCI', 'SLOPE', 'MATRIX', 'COMPLEX', 'VECTORS', 'SETS', 'WORK', 'RATIOS', 'INTEREST', 'GRAPH', 'INEQUALITIES')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX', 'FIBONACCI', 'SLOPE', 'MATRIX', 'COMPLEX', 'VECTORS', 'SETS', 'WORK', 'RATIOS', 'INTEREST', 'GRAPH', 'INEQUALITIES')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX', 'FIBONACCI', 'SLOPE', 'MATRIX', 'COMPLEX', 'VECTORS', 'SETS', 'WORK', 'RATIOS', 'INTEREST', 'GRAPH', 'INEQUALITIES')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX', 'FIBONACCI', 'SLOPE', 'MATRIX', 'COMPLEX', 'VECTORS', 'SETS', 'WORK', 'RATIOS', 'INTEREST', 'GRAPH', 'INEQUALITIES')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX', 'FIBONACCI', 'SLOPE', 'MATRIX', 'COMPLEX', 'VECTORS', 'SETS', 'WORK', 'RATIOS', 'INTEREST', 'GRAPH', 'INEQUALITIES')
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
        'ROUNDING_SOLVED', 'ROOTS_SOLVED', 'LOGARITHMS_SOLVED', 'STATISTICS_SOLVED',
        'FACTORIAL_SOLVED', 'ANGLES_SOLVED', 'A1Z26_SOLVED', 'ZONE_SOLVED',
        'FUNCTIONS_SOLVED', 'DISTANCE_SOLVED', 'ALL_FAMILIES_SOLVED', 'PROBABILITY_SOLVED',
        'VIETA_SOLVED', 'HEX_SOLVED', 'FIBONACCI_SOLVED', 'SLOPE_SOLVED', 'MATRIX_SOLVED', 'COMPLEX_SOLVED', 'VECTORS_SOLVED', 'SETS_SOLVED', 'WORK_SOLVED', 'RATIOS_SOLVED', 'INTEREST_SOLVED', 'GRAPH_SOLVED', 'INEQUALITIES_SOLVED'
    )
);

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000068', 'THE_THRESHOLD', 'The Threshold',
 'Everything beyond it is permitted and everything inside it is watched. Stand exactly where the boundary puts you or be turned back at the line.',
 'ELITE', 24, 45, 3, 2650, 2050, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000208', '41111111-0000-4000-8000-000000000068', 1, 'First Bound',
 'Small bounds first, honest coefficients and a clear line. Solve cleanly before the boundary widens.',
 'INEQUALITIES', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000209', '41111111-0000-4000-8000-000000000068', 2, 'On the Line',
 'Halfway through, the doors themselves argue in logic at the boundary. Decide exactly which side you stand on.',
 'LOGIC', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000210', '41111111-0000-4000-8000-000000000068', 3, 'Strict Bounds',
 'The last boundary at full ELITE weight, strict or not by a single point. Stand exactly on the line the logic draws.',
 'INEQUALITIES', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000084', 'BOUNDARY_LINE', 'Boundary Line',
 'The boundary line only admits visitors on the right side of it. Solve exactly or be turned back at the line.',
 'NETWORK', 'MEDIUM', 9, 530, 270, 30, 270, TRUE, 'INEQUALITIES');

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000091', 'INEQUALITIES_SOLVED', 'Inequalities',
 'Solve 10 inequality puzzles.', 'PUZZLES', 'INEQUALITIES_SOLVED',
 10, 300, 150, '≥', 165);
