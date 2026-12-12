-- =====================================================================
-- Cyber Heist - Phase 80: the HEX puzzle family
--
-- A fortieth PuzzleType: convert between hexadecimal and decimal
-- (hex->dec, dec->hex, hex addition answered in decimal, and
-- three-digit hex on ELITE) - answers exact and re-derived on
-- submission, never stored. Every table that stores a puzzle_type
-- gains the value in its CHECK constraint, following the established
-- family pattern. Content adopting the family: THE_HEXADECIMAL
-- (level 19, HEX/CIPHER/HEX), the HEX_DECODE mission, and the
-- Hexadecimal achievement/title for ten hex solves.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX')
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
        'VIETA_SOLVED', 'HEX_SOLVED'
    )
);

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000046', 'THE_HEXADECIMAL', 'The Hexadecimal',
 'It counts in base sixteen so the addresses never read the same twice. Every log it keeps is hex, and every hex log is a locked door.',
 'HARD', 19, 45, 3, 2550, 1950, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000142', '41111111-0000-4000-8000-000000000046', 1, 'Hex Addition',
 'Its counters add in base sixteen and answer in decimal. Carry like it carries, or the sum locks you out.',
 'HEX', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000143', '41111111-0000-4000-8000-000000000046', 2, 'Hex Cipher',
 'The key is written in hex and the lock reads decimal. Translate the cipher before the drum turns.',
 'CIPHER', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000144', '41111111-0000-4000-8000-000000000046', 3, 'Three Digits Deep',
 'One last address at full weight, three hex digits deep. Read it in decimal or the vault stays at 0xlocked.',
 'HEX', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000062', 'HEX_DECODE', 'Hex Decode',
 'The vault logs are written in hexadecimal and the keypads only accept decimal. Translate every address or stay locked out.',
 'NETWORK', 'MEDIUM', 9, 510, 255, 28, 240, TRUE, 'HEX');

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000078', 'HEX_SOLVED', 'Hexadecimal',
 'Solve 10 hex puzzles.', 'PUZZLES', 'HEX_SOLVED',
 10, 300, 150, '#️⃣', 153);
