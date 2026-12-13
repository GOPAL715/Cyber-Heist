-- =====================================================================
-- Cyber Heist - Phase 115: THE_BANKER boss and VAULT_LOAN mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Banker runs INTEREST/STATISTICS/INTEREST at ELITE
-- as the keeper of every loan in the vault at level 27, with a
-- HARD INTEREST mission alongside. Pure content inserts following
-- the established boss pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000065', 'THE_BANKER', 'The Banker',
 'It lends to everyone in the vault and collects from everyone twice. Borrow against your wits or be entered as collateral.',
 'ELITE', 27, 45, 3, 2850, 2250, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000199', '41111111-0000-4000-8000-000000000065', 1, 'Open Accounts',
 'It opens every account at full ELITE weight and expects exact figures. Balance the first book before the rates widen.',
 'INTEREST', 'ELITE', 210, 34),
('42111111-0000-4000-8000-000000000200', '41111111-0000-4000-8000-000000000065', 2, 'Audited Books',
 'Halfway through, it audits the books and trusts nothing unaudited. Read the figures or be written off.',
 'STATISTICS', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000201', '41111111-0000-4000-8000-000000000065', 3, 'Balanced Books',
 'The last page must balance to the cent at full ELITE weight, either figure missing. Balance it or carry the debt out.',
 'INTEREST', 'ELITE', 210, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000081', 'VAULT_LOAN', 'Vault Loan',
 'The vault loan only clears when every figure balances. Work the ledger exactly or be entered as collateral for somebody else.',
 'NETWORK', 'HARD', 9, 545, 275, 30, 270, TRUE, 'INTEREST');
