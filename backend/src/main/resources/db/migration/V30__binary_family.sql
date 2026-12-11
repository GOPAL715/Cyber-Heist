-- =====================================================================
-- Cyber Heist - Phase 38: the BINARY puzzle family
--
-- A ninth PuzzleType whose provider generates base-conversion
-- challenges from the seed (decimal <-> fixed-width binary), answer
-- re-derived on submission and never stored. Every table that stores a
-- puzzle_type gains the value in its CHECK constraint, following the
-- Phase 15/35 pattern. Content adopting the family: THE_OVERFLOW
-- (level 12, BINARY/CIPHER/BINARY), the BIT_SHIFT mission, and the
-- Bitwise achievement/title for ten binary solves.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY')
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
        'MEMORY_SOLVED', 'BINARY_SOLVED'
    )
);

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000011', 'THE_OVERFLOW', 'The Overflow',
 'It counts in base two and remembers in base ten - every carry it ever dropped is a debt it intends to collect.',
 'HARD', 12, 40, 3, 700, 420, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000031', '41111111-0000-4000-8000-000000000011', 1, 'Bit Pattern',
 'Speak its native tongue: convert, bit by bit, without dropping a carry.',
 'BINARY', 'MEDIUM', 180, 34),
('42111111-0000-4000-8000-000000000032', '41111111-0000-4000-8000-000000000011', 2, 'Shifted Truth',
 'A cipher between you and the counter. Decode it before the bits run out.',
 'CIPHER', 'HARD', 240, 33),
('42111111-0000-4000-8000-000000000033', '41111111-0000-4000-8000-000000000011', 3, 'Final Carry',
 'One last conversion at full weight. Carry the one; do not become it.',
 'BINARY', 'HARD', 180, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000027', 'BIT_SHIFT', 'Bit Shift',
 'The gate speaks only in binary. Convert the access word before the shift closes.',
 'CRYPTOGRAPHY', 'MEDIUM', 5, 200, 100, 25, 240, TRUE, 'BINARY');

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000041', 'BINARY_SOLVED', 'Bitwise',
 'Solve 10 binary puzzles.', 'PUZZLES', 'BINARY_SOLVED',
 10, 300, 150, '🔢', 118);
