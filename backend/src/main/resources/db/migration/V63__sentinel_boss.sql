-- =====================================================================
-- Cyber Heist - Phase 71: THE_SENTINEL boss and NIGHT_WATCH mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Sentinel runs TIMED/PATTERN/CIPHER at ELITE as a
-- watchman's gate at level 24, with a HARD TIMED mission alongside.
-- Pure content inserts following the established boss pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000040', 'THE_SENTINEL', 'The Sentinel',
 'It watches every door at once and remembers every face forever. Nothing passes uncounted, unlogged, or unchallenged.',
 'ELITE', 24, 45, 3, 2250, 1650, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000121', '41111111-0000-4000-8000-000000000040', 1, 'Watch Window',
 'Its challenge tokens rotate faster than the guards they were issued to. Answer inside the window or be logged.',
 'TIMED', 'ELITE', 240, 34),
('42111111-0000-4000-8000-000000000122', '41111111-0000-4000-8000-000000000040', 2, 'Patrol Patterns',
 'The patrol walks a pattern it has walked ten thousand times. Step off-beat and every camera turns.',
 'PATTERN', 'ELITE', 270, 33),
('42111111-0000-4000-8000-000000000123', '41111111-0000-4000-8000-000000000040', 3, 'Challenge Response',
 'One last handshake at full weight. Prove you are who the ledger says, in its own cipher.',
 'CIPHER', 'ELITE', 240, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000056', 'NIGHT_WATCH', 'Night Watch',
 'The night patrol resets its codes hourly and trusts no one after dark. Run the watch route before the window closes.',
 'NETWORK', 'HARD', 9, 450, 225, 35, 300, TRUE, 'TIMED');
