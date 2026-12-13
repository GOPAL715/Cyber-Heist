-- =====================================================================
-- Cyber Heist - Phase 88: THE_INTRUDER boss and BACK_CORRIDOR mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Intruder runs GRID/MEMORY/LOGIC at ELITE as the
-- rival already inside the vault at level 28, with a MEDIUM GRID
-- mission alongside. Pure content inserts following the established
-- boss pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000051', 'THE_INTRUDER', 'The Intruder',
 'It slipped in ahead of you and knows every corridor by heart. The vault has room for only one thief tonight, and it is not sharing.',
 'ELITE', 28, 50, 3, 2850, 2250, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000157', '41111111-0000-4000-8000-000000000051', 1, 'Mapped Before You',
 'It charted the corridors before the alarms woke. Slip the grid route past its patrols or walk straight into them.',
 'GRID', 'ELITE', 240, 34),
('42111111-0000-4000-8000-000000000158', '41111111-0000-4000-8000-000000000051', 2, 'Faces in the Dark',
 'In the dark stacks it swaps disguises faster than you can name them. Hold every face in mind or follow the wrong thief out.',
 'MEMORY', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000159', '41111111-0000-4000-8000-000000000051', 3, 'Tripwire Logic',
 'Its last door runs on pure logic, every wire a deduction. Cut the right thread or announce yourself to the whole vault.',
 'LOGIC', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000067', 'BACK_CORRIDOR', 'Back Corridor',
 'The back corridor is the thief''s own way in, and it left the grid wide awake. Thread the route without tripping its patrols.',
 'NETWORK', 'MEDIUM', 9, 530, 270, 30, 270, TRUE, 'GRID');
