-- =====================================================================
-- Cyber Heist - Phase 109: THE_FOREMAN boss and SHIFT_CREW mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Foreman runs WORK/LOGIC/WORK at ELITE as the shift
-- boss at level 26, with a HARD WORK mission alongside. Pure
-- content inserts following the established boss pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000061', 'THE_FOREMAN', 'The Foreman',
 'It runs the shift, sets the rates and remembers every hour ever worked against the roster. Keep up with the combined crew or be written off the shift.',
 'ELITE', 26, 45, 3, 2780, 2180, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000187', '41111111-0000-4000-8000-000000000061', 1, 'Roster Authority',
 'It sets the roster rates at full ELITE weight and expects the sum on sight. Add the rates before the shift moves on.',
 'WORK', 'ELITE', 210, 34),
('42111111-0000-4000-8000-000000000188', '41111111-0000-4000-8000-000000000061', 2, 'Shift Orders',
 'Halfway through, the orders themselves become the puzzle, every wire a deduction. Follow them exactly or be marched off shift.',
 'LOGIC', 'ELITE', 210, 33),
('42111111-0000-4000-8000-000000000189', '41111111-0000-4000-8000-000000000061', 3, 'Overtime',
 'The last job runs into overtime with the full crew at three rates at once. Finish exactly or stay for another shift.',
 'WORK', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000077', 'SHIFT_CREW', 'Shift Crew',
 'The shift crew only finishes together when both rates are honest. Sum the work or stay clocked in for the next crew.',
 'NETWORK', 'HARD', 9, 545, 275, 30, 270, TRUE, 'WORK');
