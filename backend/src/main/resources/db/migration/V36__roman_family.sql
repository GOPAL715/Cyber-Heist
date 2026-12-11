-- =====================================================================
-- Cyber Heist - Phase 44: the ROMAN puzzle family
--
-- A twelfth PuzzleType: decimal <-> Roman numeral conversion, the
-- Phase 38 conversion pattern in a dead language (answer re-derived
-- on submission, never stored). Every table that stores a puzzle_type
-- gains the value in its CHECK constraint, following the established
-- family pattern. Content adopting the family: THE_CAESAR (level 28,
-- ROMAN/PATTERN/ROMAN), the IMPERIAL_NUMERALS mission, and the
-- Senator achievement/title for ten roman solves.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN')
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
        'PERFECT_PRESTIGE_WEEKS', 'GRID_SOLVED', 'PERFECT_PRESTIGE_MONTHS', 'ROMAN_SOLVED'
    )
);

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000014', 'THE_CAESAR', 'The Caesar',
 'It counts in a dead language so the ledgers never agree. Answer in its tongue, or lose count of the exits.',
 'HARD', 28, 45, 3, 1000, 650, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000040', '41111111-0000-4000-8000-000000000014', 1, 'Imperial Short',
 'Its decrees are carved in the old counting. Read them back in decimal before you sign anything.',
 'ROMAN', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000041', '41111111-0000-4000-8000-000000000014', 2, 'Senate Procedure',
 'The order of speakers follows a pattern only the clerks understand. Spot it or be ruled out of order.',
 'PATTERN', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000042', '41111111-0000-4000-8000-000000000014', 3, 'Final Decree',
 'One last inscription at full weight, every subtractive pair in the book. Translate it true and the senate yields.',
 'ROMAN', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000030', 'IMPERIAL_NUMERALS', 'Imperial Numerals',
 'The vault door counts in Roman and accepts no Arabic. Translate the march order before the legion moves.',
 'NETWORK', 'MEDIUM', 9, 230, 115, 28, 240, TRUE, 'ROMAN');

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000047', 'ROMAN_SOLVED', 'Senator',
 'Solve 10 roman numeral puzzles.', 'PUZZLES', 'ROMAN_SOLVED',
 10, 300, 150, '🏛️', 124);
