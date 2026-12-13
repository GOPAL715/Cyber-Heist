-- =====================================================================
-- Cyber Heist - Phase 100: THE_HERALD boss and FIRST_LIGHT mission
--
-- The century phase, boss-only: no new puzzle family, so no CHECK
-- constraint changes - the Herald runs COMPLEX/MEMORY/TIMED at
-- ELITE as the vault's announcer at level 30, with a HARD COMPLEX
-- mission alongside. Pure content inserts following the established
-- boss pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000055', 'THE_HERALD', 'The Herald',
 'It announces every arrival long before the arrival knows it is coming, in both planes at once. Be announced correctly, or not at all.',
 'ELITE', 30, 45, 3, 2950, 2350, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000169', '41111111-0000-4000-8000-000000000055', 1, 'Proclaimed in Both Planes',
 'Its proclamations are issued in real and imaginary ink together. Multiply them through without losing a sign.',
 'COMPLEX', 'ELITE', 210, 34),
('42111111-0000-4000-8000-000000000170', '41111111-0000-4000-8000-000000000055', 2, 'Names Remembered',
 'It has announced a thousand arrivals by name and forgets none of them. Hold your own name in mind among all of theirs.',
 'MEMORY', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000171', '41111111-0000-4000-8000-000000000055', 3, 'The Trumpet''s Breath',
 'One breath to hear the call and answer it. Catch the code as it is proclaimed or miss your entrance entirely.',
 'TIMED', 'ELITE', 240, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000071', 'FIRST_LIGHT', 'First Light',
 'At first light the herald reads the day''s arrivals on both planes at once. Add them truly or be announced as someone else.',
 'NETWORK', 'HARD', 9, 545, 275, 30, 270, TRUE, 'COMPLEX');
