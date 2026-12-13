-- =====================================================================
-- Cyber Heist - Phase 103: THE_TENSOR boss and FIELD_LINES mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Tensor runs VECTORS/GRID/VECTORS at ELITE as the
-- vault field itself at level 28, with a MEDIUM VECTORS mission
-- alongside. Pure content inserts following the established boss
-- pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000057', 'THE_TENSOR', 'The Tensor',
 'It is not a creature in the vault so much as the vault deciding which way is down. Every step you take, it re-aims.',
 'ELITE', 28, 45, 3, 2875, 2275, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000175', '41111111-0000-4000-8000-000000000057', 1, 'Field Strength',
 'The field pushes back first, components first. Resolve the push before it resolves you.',
 'VECTORS', 'ELITE', 210, 34),
('42111111-0000-4000-8000-000000000176', '41111111-0000-4000-8000-000000000057', 2, 'Mapped Fields',
 'Halfway through, the very corridors bend with the field. Thread the grid route against the current or be carried off course.',
 'GRID', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000177', '41111111-0000-4000-8000-000000000057', 3, 'Full Rank',
 'The last push comes at full ELITE weight from every direction at once. Resolve every component exactly.',
 'VECTORS', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000073', 'FIELD_LINES', 'Field Lines',
 'The field lines around the vault only run true for visitors who can resolve them. Plot the components or drift off the line.',
 'NETWORK', 'MEDIUM', 9, 530, 270, 30, 270, TRUE, 'VECTORS');
