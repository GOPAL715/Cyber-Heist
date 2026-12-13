-- =====================================================================
-- Cyber Heist - Phase 106: THE_VENN boss and OVERLAP_ZONE mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Venn runs SETS/MEMORY/SETS at ELITE as the crossing
-- of every list in the vault at level 27, with a HARD SETS mission
-- alongside. Pure content inserts following the established boss
-- pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000059', 'THE_VENN', 'The Venn',
 'Every list in the vault crosses inside it, and it remembers which crossing each visitor belongs to. Stand in the right overlap or be filed nowhere.',
 'ELITE', 27, 45, 3, 2825, 2225, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000181', '41111111-0000-4000-8000-000000000059', 1, 'Overlapping Rings',
 'The outer rings overlap first at full ELITE weight. Gather exactly what the crossing holds.',
 'SETS', 'ELITE', 210, 34),
('42111111-0000-4000-8000-000000000182', '41111111-0000-4000-8000-000000000059', 2, 'Named Regions',
 'Halfway through, every region of the diagram has a name and a guard. Hold the names or be filed under the wrong one.',
 'MEMORY', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000183', '41111111-0000-4000-8000-000000000059', 3, 'Full Diagram',
 'The last crossing joins every ring and every region at once. Stand exactly where the logic puts you.',
 'SETS', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000075', 'OVERLAP_ZONE', 'Overlap Zone',
 'The overlap zone only admits visitors on both lists at once. Find the common ground or wait outside the rings.',
 'NETWORK', 'HARD', 9, 545, 275, 30, 270, TRUE, 'SETS');
