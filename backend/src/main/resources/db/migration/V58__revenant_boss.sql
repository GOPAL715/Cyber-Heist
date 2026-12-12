-- =====================================================================
-- Cyber Heist - Phase 66: THE_REVENANT boss and SECOND_WIND mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Revenant runs the three classic ELITE families
-- (SEQUENCE/PATTERN/LOGIC) like the Singularity, as a rematch-grade
-- gate at level 29, with a HARD SEQUENCE mission alongside. Pure
-- content inserts following the established boss pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000035', 'THE_REVENANT', 'The Revenant',
 'It was deleted years ago and the building kept the habit of it. Every pattern it touches comes back harder than the first time.',
 'ELITE', 29, 45, 3, 2100, 1500, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000103', '41111111-0000-4000-8000-000000000035', 1, 'First Return',
 'The sequence you broke is back, one step longer. Finish it the way you should have the first time.',
 'SEQUENCE', 'ELITE', 240, 34),
('42111111-0000-4000-8000-000000000104', '41111111-0000-4000-8000-000000000035', 2, 'Relapse',
 'Its patterns relapse into harder shapes at exactly the wrong moments. Stay ahead of the recurrence.',
 'PATTERN', 'ELITE', 270, 33),
('42111111-0000-4000-8000-000000000105', '41111111-0000-4000-8000-000000000035', 3, 'Final Return',
 'One last deduction at full weight. What returns, returns only once - make it count.',
 'LOGIC', 'ELITE', 240, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000051', 'SECOND_WIND', 'Second Wind',
 'The patrol reset itself overnight and every pattern came back harder. Run the route again, faster this time.',
 'NETWORK', 'HARD', 9, 440, 220, 35, 300, TRUE, 'SEQUENCE');
