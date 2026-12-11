-- =====================================================================
-- Cyber Heist - Phase 35: the MEMORY puzzle family
--
-- A new PuzzleType whose provider generates a symbol sequence from the
-- seed and asks for its exact repeat (near-miss mutations as options):
-- the answer is still re-derived from the seed alone and never stored.
-- Every table that stores a puzzle_type gains the value in its CHECK
-- constraint, following the Phase 15 pattern. Content adopting the
-- family: THE_MNEMONIST (level 14, MEMORY/ANAGRAM/MEMORY), the
-- RECALL_PROTOCOL mission, and the Perfect Recall achievement with its
-- Memory Palace title.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY')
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
        'MEMORY_SOLVED'
    )
);

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000010', 'THE_MNEMONIST', 'The Mnemonist',
 'It remembers every operator who ever lied to it, by name, in order. Nothing it has seen once is ever gone.',
 'HARD', 14, 40, 3, 750, 450, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000028', '41111111-0000-4000-8000-000000000010', 1, 'First Recall',
 'Hold the sequence. Repeat it exactly, or it will remember that too.',
 'MEMORY', 'MEDIUM', 150, 34),
('42111111-0000-4000-8000-000000000029', '41111111-0000-4000-8000-000000000010', 2, 'Scrambled Archive',
 'Its records are filed under anagrams of themselves. Unscramble one.',
 'ANAGRAM', 'HARD', 180, 33),
('42111111-0000-4000-8000-000000000030', '41111111-0000-4000-8000-000000000010', 3, 'Total Recall',
 'Nine symbols, one chance to prove you were paying attention.',
 'MEMORY', 'HARD', 180, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000026', 'RECALL_PROTOCOL', 'Recall Protocol',
 'The access chant is spoken once, then gone. Hold it in mind and repeat it back.',
 'INTELLIGENCE', 'MEDIUM', 4, 180, 90, 25, 240, TRUE, 'MEMORY');

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000040', 'MEMORY_SOLVED', 'Perfect Recall',
 'Solve 10 memory puzzles.', 'PUZZLES', 'MEMORY_SOLVED',
 10, 300, 150, '🧠', 115);
