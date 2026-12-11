-- =====================================================================
-- Cyber Heist - Phase 27: THE_SINGULARITY and the final missions
--
-- A ninth boss (THE_SINGULARITY, level 30) crowns the ladder above
-- THE_ARCHITECT (26): three ELITE classic-family stages - SEQUENCE,
-- CIPHER, LOGIC - the inverse of THE_SPHINX's all-generative encoding.
-- Highest rewards in the catalogue to match the gate. Damage sums to
-- 100 integrity like every seeded encounter.
--
-- EVENT_HORIZON and FINAL_PROTOCOL extend the mission ladder at level
-- 8, the previous top rung: the progression guard (base mission XP
-- excluding a mission's own payout) reaches level 8 but not 9, and the
-- playthrough that plays the whole catalogue in level order proves
-- both completable from a fresh account.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000009', 'THE_SINGULARITY', 'The Singularity',
 'Every pattern the Warden set, every riddle the Sphinx asked, every door the Architect built - it remembers all of it, and it is done being curious.',
 'ELITE', 30, 50, 3, 1500, 900, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000025', '41111111-0000-4000-8000-000000000009', 1, 'Recursion',
 'The sequence folds back on itself. Follow the fold all the way down.',
 'SEQUENCE', 'ELITE', 240, 34),
('42111111-0000-4000-8000-000000000026', '41111111-0000-4000-8000-000000000009', 2, 'Event Horizon',
 'A cipher with no keyhole: the plaintext is on the other side of the math.',
 'CIPHER', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000027', '41111111-0000-4000-8000-000000000009', 3, 'Final Logic',
 'One deduction stands between you and the core. Make it exactly once.',
 'LOGIC', 'ELITE', 300, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000024', 'EVENT_HORIZON', 'Event Horizon',
 'The vault cipher rotates its substitution every second. Break the current ring before it turns.',
 'CRYPTOGRAPHY', 'ELITE', 8, 380, 190, 35, 300, TRUE, 'CIPHER'),
('11111111-0000-4000-8000-000000000025', 'FINAL_PROTOCOL', 'Final Protocol',
 'The last lock is not a lock at all. It is an argument, and only one conclusion survives it.',
 'INTELLIGENCE', 'ELITE', 8, 400, 200, 35, 300, TRUE, 'LOGIC');
