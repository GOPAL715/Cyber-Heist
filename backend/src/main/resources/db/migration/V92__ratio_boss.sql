-- =====================================================================
-- Cyber Heist - Phase 112: THE_RATIO boss and RATIO_GATE mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Ratio runs RATIOS/SEQUENCE/RATIOS at ELITE as the
-- keeper of every fair division at level 29, with a HARD RATIOS
-- mission alongside. Pure content inserts following the established
-- boss pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000063', 'THE_RATIO', 'The Ratio',
 'Every prize in the vault is divided by its ledger, and the ledger never rounds in your favor. Keep the proportion exact or be scaled out of the division.',
 'ELITE', 29, 45, 3, 2925, 2325, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000193', '41111111-0000-4000-8000-000000000063', 1, 'Exact Shares',
 'It divides the first prize by fixed shares at full ELITE weight. Scale the ledger exactly before the shares widen.',
 'RATIOS', 'ELITE', 210, 34),
('42111111-0000-4000-8000-000000000194', '41111111-0000-4000-8000-000000000063', 2, 'Scaling Rows',
 'Halfway through, its ledgers march in sequence and every row scales the last. Read the march or be carried off the page.',
 'SEQUENCE', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000195', '41111111-0000-4000-8000-000000000063', 3, 'Full Scale',
 'The last division hides either term at full ELITE weight. Keep the proportion or lose your share entirely.',
 'RATIOS', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000079', 'RATIO_GATE', 'Ratio Gate',
 'The ratio gate opens only for the exact missing term. Scale the division honestly or be left outside with the remainders.',
 'NETWORK', 'HARD', 9, 545, 275, 30, 270, TRUE, 'RATIOS');
