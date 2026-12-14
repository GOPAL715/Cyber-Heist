-- =====================================================================
-- Cyber Heist - Phase 122: THE_BARRIER boss and CLEAR_BAR mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Barrier runs INEQUALITIES/MEMORY/INEQUALITIES at
-- ELITE as the hard limit of the vault at level 28, with a HARD
-- INEQUALITIES mission alongside. Pure content inserts following
-- the established boss pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000069', 'THE_BARRIER', 'The Barrier',
 'It is the hard limit of the vault made solid, and it measures every visitor against the bound. Stay on the right side of it or be stopped at the line.',
 'ELITE', 28, 45, 3, 2900, 2300, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000211', '41111111-0000-4000-8000-000000000069', 1, 'Hard Limits',
 'It posts its limits at full ELITE weight and respects none that waver. Solve the bound exactly before it hardens.',
 'INEQUALITIES', 'ELITE', 210, 34),
('42111111-0000-4000-8000-000000000212', '41111111-0000-4000-8000-000000000069', 2, 'Remembered Bounds',
 'Halfway through, every previous bound must be held in mind at once. Remember the lines or cross one by accident.',
 'MEMORY', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000213', '41111111-0000-4000-8000-000000000069', 3, 'Strict Barrier',
 'The last limit is strict, and strict means the boundary itself is forbidden ground. Stand exactly where the logic allows.',
 'INEQUALITIES', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000085', 'CLEAR_BAR', 'Clear Bar',
 'The bar is set exactly where the inequality puts it. Clear it by the honest margin or catch the edge on the way over.',
 'NETWORK', 'HARD', 9, 545, 275, 30, 270, TRUE, 'INEQUALITIES');
