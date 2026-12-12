-- =====================================================================
-- Cyber Heist - Phase 74: THE_GATEKEEPER boss and GATE_CRASH mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Gatekeeper runs LOGIC/SEQUENCE/PATTERN at ELITE as
-- the building's one-doorway gate at level 27, with a HARD LOGIC
-- mission alongside. Pure content inserts following the established
-- boss pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000042', 'THE_GATEKEEPER', 'The Gatekeeper',
 'It stands in the one doorway every route in the building passes through, and it opens for exactly one proof per traveller.',
 'ELITE', 27, 45, 3, 2350, 1750, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000130', '41111111-0000-4000-8000-000000000042', 1, 'First Gate',
 'Its first challenge is pure deduction: who may pass, in what order, and why only one of them.',
 'LOGIC', 'ELITE', 240, 34),
('42111111-0000-4000-8000-000000000131', '41111111-0000-4000-8000-000000000042', 2, 'Gate Sequence',
 'The queue advances by a sequence only the gatekeeper recites correctly. Take your turn in order or not at all.',
 'SEQUENCE', 'ELITE', 270, 33),
('42111111-0000-4000-8000-000000000132', '41111111-0000-4000-8000-000000000042', 3, 'Final Gate',
 'One last pattern at full weight, the one every route in the building funnels through. Pass, and the doorway is yours.',
 'PATTERN', 'ELITE', 240, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000058', 'GATE_CRASH', 'Gate Crash',
 'The gatehouse challenges every runner twice - once for the code, once for the nerve. Pass both or be turned back at the door.',
 'NETWORK', 'HARD', 9, 460, 230, 35, 300, TRUE, 'LOGIC');
