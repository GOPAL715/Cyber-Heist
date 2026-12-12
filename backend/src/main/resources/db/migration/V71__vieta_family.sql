-- =====================================================================
-- Cyber Heist - Phase 79: the VIETA puzzle family
--
-- A thirty-ninth PuzzleType: Vieta's formulas on monic quadratics -
-- sum of roots (EASY/HARD), product of roots (MEDIUM), and the
-- other root given one (ELITE). Answers are exact integers
-- re-derived on submission, never stored. Every table that stores a
-- puzzle_type gains the value in its CHECK constraint, following
-- the established family pattern. Content adopting the family:
-- THE_VIETA (level 23, VIETA/PATTERN/VIETA), the ROOT_SUM mission,
-- and the Symmetric achievement/title for ten vieta solves.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA')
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
        'VIETA_SOLVED'
    )
);

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000045', 'THE_VIETA', 'Vieta',
 'It speaks only in aggregates - sums of roots, products of roots, never the roots themselves. Name the aggregate or stay factored out.',
 'HARD', 23, 45, 3, 2500, 1900, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000139', '41111111-0000-4000-8000-000000000045', 1, 'Product of Roots',
 'Its first seal multiplies its roots together and shows only the product. Recover the factors from the constant alone.',
 'VIETA', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000140', '41111111-0000-4000-8000-000000000045', 2, 'Symmetric Patterns',
 'The strands grow symmetrically around a hidden centre. Find the centre or grow sideways forever.',
 'PATTERN', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000141', '41111111-0000-4000-8000-000000000045', 3, 'The Other Root',
 'One last equation at full weight: one root revealed, the other yours to name. Complete the pair exactly.',
 'VIETA', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000061', 'ROOT_SUM', 'Root Sum',
 'The vault equations only answer to their roots in aggregate. Sum them correctly or the seal stays quadratic.',
 'NETWORK', 'MEDIUM', 9, 500, 250, 28, 240, TRUE, 'VIETA');

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000077', 'VIETA_SOLVED', 'Symmetric',
 'Solve 10 vieta puzzles.', 'PUZZLES', 'VIETA_SOLVED',
 10, 300, 150, '∑', 152);
