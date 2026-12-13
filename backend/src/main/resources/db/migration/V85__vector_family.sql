-- =====================================================================
-- Cyber Heist - Phase 102: the VECTORS puzzle family
--
-- A forty-fifth PuzzleType: add vectors, take dot products, and
-- find magnitudes of differences (whole by construction, from
-- scaled Pythagorean triples) - answers exact and re-derived on
-- submission, never stored. Every table that stores a puzzle_type
-- gains the value in its CHECK constraint, following the
-- established family pattern. Content adopting the family:
-- THE_VECTOR (level 23, VECTORS/DISTANCE/VECTORS), the
-- THRUST_VECTOR mission, and the Vector achievement/title for ten
-- vector solves.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX', 'FIBONACCI', 'SLOPE', 'MATRIX', 'COMPLEX', 'VECTORS')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX', 'FIBONACCI', 'SLOPE', 'MATRIX', 'COMPLEX', 'VECTORS')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX', 'FIBONACCI', 'SLOPE', 'MATRIX', 'COMPLEX', 'VECTORS')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX', 'FIBONACCI', 'SLOPE', 'MATRIX', 'COMPLEX', 'VECTORS')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX', 'FIBONACCI', 'SLOPE', 'MATRIX', 'COMPLEX', 'VECTORS')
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
        'VIETA_SOLVED', 'HEX_SOLVED', 'FIBONACCI_SOLVED', 'SLOPE_SOLVED', 'MATRIX_SOLVED', 'COMPLEX_SOLVED', 'VECTORS_SOLVED'
    )
);

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000056', 'THE_VECTOR', 'The Vector',
 'It arrives with a direction and a size and changes direction for no one. Meet it component by component or be carried past the vault.',
 'ELITE', 23, 45, 3, 2550, 1950, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000172', '41111111-0000-4000-8000-000000000056', 1, 'First Components',
 'It approaches head-on, components small and honest. Add them cleanly before it angles away.',
 'VECTORS', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000173', '41111111-0000-4000-8000-000000000056', 2, 'Between Vectors',
 'Halfway in it measures the ground between positions. Read the separation or be left on the wrong side of it.',
 'DISTANCE', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000174', '41111111-0000-4000-8000-000000000056', 3, 'Resultant Force',
 'The last approach drives straight at you at full ELITE weight, products in the hundreds. Resolve it exactly.',
 'VECTORS', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000072', 'THRUST_VECTOR', 'Thrust Vector',
 'The service thrusters only fire along honest vectors. Resolve the thrust components or drift sideways into the wall.',
 'NETWORK', 'MEDIUM', 9, 530, 270, 30, 270, TRUE, 'VECTORS');

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000085', 'VECTORS_SOLVED', 'Vector',
 'Solve 10 vector puzzles.', 'PUZZLES', 'VECTORS_SOLVED',
 10, 300, 150, '↗', 159);
