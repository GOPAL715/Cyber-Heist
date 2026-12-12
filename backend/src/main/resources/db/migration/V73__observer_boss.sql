-- =====================================================================
-- Cyber Heist - Phase 81: THE_OBSERVER boss and GLASS_HOUSE mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Observer runs PATTERN/LOGIC/SEQUENCE at ELITE as
-- the building's recording eye at level 20, with a HARD PATTERN
-- mission alongside. Pure content inserts following the established
-- boss pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000047', 'THE_OBSERVER', 'The Observer',
 'It does not intervene, pursue or punish. It records. Every route taken through the building is already in its ledger, in triplicate, forever.',
 'ELITE', 20, 45, 3, 2600, 2000, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000145', '41111111-0000-4000-8000-000000000047', 1, 'Observed Patrol',
 'The patrol walks the same pattern for the ten-thousandth time, and watches who notices. Notice correctly.',
 'PATTERN', 'ELITE', 240, 34),
('42111111-0000-4000-8000-000000000146', '41111111-0000-4000-8000-000000000047', 2, 'Recorded Deductions',
 'Its ledger entries follow a logic only the records admit. Deduce the missing face or be entered as unknown.',
 'LOGIC', 'ELITE', 270, 33),
('42111111-0000-4000-8000-000000000147', '41111111-0000-4000-8000-000000000047', 3, 'Logged Returns',
 'One last sequence at full weight, the route every intruder eventually repeats. Finish the pattern it already logged.',
 'SEQUENCE', 'ELITE', 240, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000063', 'GLASS_HOUSE', 'The Glass House',
 'Every corridor in the glass tower is watched around the clock. Cross the sight-lines in pattern or be logged forever.',
 'NETWORK', 'HARD', 9, 530, 265, 35, 300, TRUE, 'PATTERN');
