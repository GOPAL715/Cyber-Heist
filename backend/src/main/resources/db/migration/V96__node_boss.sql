-- =====================================================================
-- Cyber Heist - Phase 118: THE_NODE boss and MESH_ROUTER mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Node runs GRAPH/SEQUENCE/GRAPH at ELITE as the hub
-- of every mesh in the vault at level 29, with a HARD GRAPH mission
-- alongside. Pure content inserts following the established boss
-- pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000067', 'THE_NODE', 'The Node',
 'Every route in the vault passes through it, and it passes judgment on every route in return. Arrive connected or do not arrive at all.',
 'ELITE', 29, 45, 3, 2880, 2280, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000205', '41111111-0000-4000-8000-000000000067', 1, 'Hub Nodes',
 'The hubs hold the mesh together at full ELITE weight. Count every link off the hub or be routed around yourself.',
 'GRAPH', 'ELITE', 210, 34),
('42111111-0000-4000-8000-000000000206', '41111111-0000-4000-8000-000000000067', 2, 'Route Order',
 'Halfway through, traffic arrives in sequence and waits for no one. Read the order or miss every connection.',
 'SEQUENCE', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000207', '41111111-0000-4000-8000-000000000067', 3, 'Full Mesh',
 'The last drawing meshes the whole vault into one web at full ELITE weight. Count every component exactly.',
 'GRAPH', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000083', 'MESH_ROUTER', 'Mesh Router',
 'The mesh router only forwards traffic for visitors who can read the web. Trace every link or be dropped at the first hop.',
 'NETWORK', 'HARD', 9, 545, 275, 30, 270, TRUE, 'GRAPH');
