-- =====================================================================
-- Cyber Heist - Phase 40: the COORDS puzzle family
--
-- A tenth PuzzleType whose provider generates constant-vector point
-- chains from the seed (answer re-derived on submission, never
-- stored). Every table that stores a puzzle_type gains the value in
-- its CHECK constraint, following the Phase 15/35/38 pattern. Content
-- adopting the family: THE_NAVIGATOR (level 24, COORDS/PATTERN/COORDS),
-- the VECTOR_DRIFT mission, and the Pathfinder achievement/title for
-- ten coordinate solves.
-- =====================================================================

ALTER TABLE missions DROP CONSTRAINT ck_missions_puzzle_type;
ALTER TABLE missions ADD CONSTRAINT ck_missions_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS')
);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_type;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS')
);

ALTER TABLE boss_stages DROP CONSTRAINT ck_boss_stages_puzzle_type;
ALTER TABLE boss_stages ADD CONSTRAINT ck_boss_stages_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS')
);

ALTER TABLE duels DROP CONSTRAINT ck_duels_puzzle_type;
ALTER TABLE duels ADD CONSTRAINT ck_duels_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS')
);

ALTER TABLE matchmaking_queue DROP CONSTRAINT ck_matchmaking_puzzle_type;
ALTER TABLE matchmaking_queue ADD CONSTRAINT ck_matchmaking_puzzle_type CHECK (
    puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS')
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
        'MEMORY_SOLVED', 'BINARY_SOLVED', 'PERFECT_PRESTIGE_DAYS', 'COORDS_SOLVED'
    )
);

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000012', 'THE_NAVIGATOR', 'The Navigator',
 'It has charted every corridor in the building, including the ones that only exist while nobody is looking at them.',
 'HARD', 24, 45, 3, 900, 550, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000034', '41111111-0000-4000-8000-000000000012', 1, 'Dead Reckoning',
 'Plot the course from the points it leaves behind. One wrong bearing and you are somewhere else entirely.',
 'COORDS', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000035', '41111111-0000-4000-8000-000000000012', 2, 'Charted Waters',
 'Its patrol pattern is a chart in disguise. Read the grid before it reads you.',
 'PATTERN', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000036', '41111111-0000-4000-8000-000000000012', 3, 'Final Bearing',
 'One last vector at full weight. Plot it true and the way out opens.',
 'COORDS', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000028', 'VECTOR_DRIFT', 'Vector Drift',
 'The patrol drones drift by a fixed vector between sweeps. Plot where the next one lands.',
 'NETWORK', 'MEDIUM', 6, 210, 105, 28, 240, TRUE, 'COORDS');

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000043', 'COORDS_SOLVED', 'Pathfinder',
 'Solve 10 coordinate puzzles.', 'PUZZLES', 'COORDS_SOLVED',
 10, 300, 150, '🧭', 122);
