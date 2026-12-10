-- =====================================================================
-- Cyber Heist - Phase 15: generative puzzle families
--
-- Two new PuzzleType values (ANAGRAM, ARITHMETIC) whose providers generate
-- challenges combinatorially from the seed (word banks, arithmetic
-- families) rather than from any stored template: the answer is still
-- re-derived from the seed alone and never persisted. Every table that
-- stores a puzzle_type gains the two values in its CHECK constraint.
-- Two missions adopt the new families; existing missions are untouched.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC')
);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000016', 'WORD_FORGE', 'Word Forge',
 'A dead-drop passphrase was scrambled by a nervous courier. Reassemble it before the window closes.',
 'CRYPTOGRAPHY', 'MEDIUM', 3, 110, 55, 15, 240, TRUE, 'ANAGRAM'),
('11111111-0000-4000-8000-000000000017', 'FAST_NUMBERS', 'Fast Numbers',
 'Access codes are rotating faster than the terminal can print them. Keep up, or get locked out.',
 'INTELLIGENCE', 'MEDIUM', 4, 120, 60, 15, 240, TRUE, 'ARITHMETIC');
