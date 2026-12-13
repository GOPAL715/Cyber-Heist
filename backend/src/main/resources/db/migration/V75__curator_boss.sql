-- =====================================================================
-- Cyber Heist - Phase 83: THE_CURATOR boss and VAULT_TOUR mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Curator runs CIPHER/MEMORY/SEQUENCE at ELITE as the
-- archive's keeper at level 25, with a HARD CIPHER mission
-- alongside. Pure content inserts following the established boss
-- pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000049', 'THE_CURATOR', 'The Curator',
 'It catalogues every visitor who ever reached the stacks and files them by the order they arrived. Nothing leaves the archive unrecorded.',
 'ELITE', 25, 45, 3, 2700, 2100, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000151', '41111111-0000-4000-8000-000000000049', 1, 'Catalogued Keys',
 'Every key in the archive is ciphered and the catalogue never sleeps. Decode the call numbers before they are refiled.',
 'CIPHER', 'ELITE', 240, 34),
('42111111-0000-4000-8000-000000000152', '41111111-0000-4000-8000-000000000049', 2, 'Filed Memories',
 'Its memories are shelved in exact order and recalled on demand. Repeat the shelf sequence or be reshelved yourself.',
 'MEMORY', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000153', '41111111-0000-4000-8000-000000000049', 3, 'Archived Order',
 'One last sequence at full weight, the order everything in the vault was filed by. Restore it or join the catalogue.',
 'SEQUENCE', 'ELITE', 240, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000065', 'VAULT_TOUR', 'Vault Tour',
 'The curator only opens the vault for visitors who can read its catalogue ciphers. Translate the tour script or be reshelved.',
 'NETWORK', 'HARD', 9, 540, 270, 35, 300, TRUE, 'CIPHER');
