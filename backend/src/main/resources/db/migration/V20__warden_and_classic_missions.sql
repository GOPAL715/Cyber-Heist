-- =====================================================================
-- Cyber Heist - Phase 24: THE_WARDEN and two classic-family missions
--
-- An eighth boss (THE_WARDEN, level 18) built from PATTERN and TIMED -
-- the two classic puzzle families no boss had used yet (the catalogue
-- until now: classic ciphers/sequences/logic, then the generative
-- families in Phases 15/17/21). Damage sums to 100 integrity like every
-- seeded encounter; the stage puzzle-type check has always allowed
-- PATTERN and TIMED.
--
-- The two missions extend those families for mission play. Both gate at
-- level 7, comfortably inside what the rest of the catalogue reaches in
-- level order (the progression playthrough proves the whole ladder).
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000008', 'THE_WARDEN', 'The Warden',
 'It does not solve its own puzzles. It sets the rhythm - patrol, pattern, pulse - and waits to see who dances off-beat. Nobody has, yet.',
 'ELITE', 18, 45, 3, 1000, 625, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000022', '41111111-0000-4000-8000-000000000008', 1, 'Watch the Rhythm',
 'The Warden patrols in pattern. Learn the cadence before it notices you listening.',
 'PATTERN', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000023', '41111111-0000-4000-8000-000000000008', 2, 'Pace Yourself',
 'Then speed: a timed code, rotating faster than the guards it is meant to fool.',
 'TIMED', 'HARD', 150, 33),
('42111111-0000-4000-8000-000000000024', '41111111-0000-4000-8000-000000000008', 3, 'Break Formation',
 'One last pattern at full elite weight - break it, and the Warden stands down.',
 'PATTERN', 'ELITE', 240, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000022', 'PATTERN_DRIFT', 'Pattern Drift',
 'Sensor sweeps drift off their cycle. Read the rhythm and slip through the gap.',
 'NETWORK', 'HARD', 7, 280, 140, 30, 300, TRUE, 'PATTERN'),
('11111111-0000-4000-8000-000000000023', 'OVERDRIVE', 'Overdrive',
 'The cooling loop is redlining. Ride the timed pulse train without missing a beat.',
 'EXPLOIT', 'HARD', 7, 285, 145, 32, 300, TRUE, 'TIMED');
