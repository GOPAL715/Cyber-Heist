-- =====================================================================
-- Cyber Heist - Phase 96: THE_VIGIL boss and DUSK_ROUNDS mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Vigil runs TIMED/MATRIX/LOGIC at ELITE as the
-- vault's standing watch at level 29, with a MEDIUM TIMED mission
-- alongside. Pure content inserts following the established boss
-- pattern. (The Phase 71 Sentinel already keeps an earlier watch;
-- this one keeps the vigil over the threshold itself.)
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000053', 'THE_VIGIL', 'The Vigil',
 'It keeps watch over the threshold itself, examining every visitor twice before the door so much as considers opening.',
 'ELITE', 29, 40, 3, 2900, 2300, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000163', '41111111-0000-4000-8000-000000000053', 1, 'Change of Watch',
 'The watch changes at the blink of an eye and expects yours to change with it. Catch the code in the moment it is shown.',
 'TIMED', 'ELITE', 240, 34),
('42111111-0000-4000-8000-000000000164', '41111111-0000-4000-8000-000000000053', 2, 'Weighed at the Post',
 'Mid-vigil it weighs every visitor against the standing matrix. Balance the cross-products or be relieved of your claim.',
 'MATRIX', 'ELITE', 210, 33),
('42111111-0000-4000-8000-000000000165', '41111111-0000-4000-8000-000000000053', 3, 'Standing Orders',
 'Its last door is pure standing orders, every wire a deduction. Follow the orders exactly or be marched back out.',
 'LOGIC', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000069', 'DUSK_ROUNDS', 'Dusk Rounds',
 'The dusk rounds show their code for a breath and then go dark. Memorise it on the first pass or be caught on the second.',
 'NETWORK', 'MEDIUM', 9, 520, 260, 30, 270, TRUE, 'TIMED');
