-- =====================================================================
-- Cyber Heist - Phase 51: the GCDLCM puzzle family
--
-- An eighteenth PuzzleType: greatest common divisor of a pair
-- (EASY) or triple (HARD), least common multiple of a pair
-- (MEDIUM, wider and capped at three digits on ELITE) - answers
-- re-derived on submission, never stored. Every table that stores a
-- puzzle_type gains the value in its CHECK constraint, following
-- the established family pattern. Content adopting the family:
-- THE_FACTOR (level 21, GCDLCM/PATTERN/GCDLCM), the
-- COMMON_MULTIPLE mission, and the Common Ground achievement/title
-- for ten gcd/lcm solves.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM')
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
        'PRIME_SOLVED', 'PERCENTAGE_SOLVED', 'GCDLCM_SOLVED'
    )
);

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000020', 'THE_FACTOR', 'The Factor',
 'It breaks every number it meets into the pieces it was made from - then guards the pieces. What falls apart here stays apart.',
 'HARD', 21, 45, 3, 1300, 800, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000058', '41111111-0000-4000-8000-000000000020', 1, 'Shared Divisors',
 'Its numbers share more than they admit. Find the largest piece they have in common before it takes them back.',
 'GCDLCM', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000059', '41111111-0000-4000-8000-000000000020', 2, 'Common Patterns',
 'The fragments reassemble in a pattern only factoring reveals. Spot the order or stay in pieces.',
 'PATTERN', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000060', '41111111-0000-4000-8000-000000000020', 3, 'Triple Measure',
 'One last triple at full weight: every number, one divisor. Name it, and the Factor lets go.',
 'GCDLCM', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000036', 'COMMON_MULTIPLE', 'Common Multiple',
 'The vault combinations multiply out to dozens of dials. Find the one number they all land on.',
 'NETWORK', 'MEDIUM', 9, 290, 145, 28, 240, TRUE, 'GCDLCM');

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000054', 'GCDLCM_SOLVED', 'Common Ground',
 'Solve 10 gcd/lcm puzzles.', 'PUZZLES', 'GCDLCM_SOLVED',
 10, 300, 150, '✕', 130);
