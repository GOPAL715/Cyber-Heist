-- =====================================================================
-- Cyber Heist - Phase 21: THE_SPHINX and two elite generative missions
--
-- A seventh boss (THE_SPHINX, level 22) built entirely from the Phase 15
-- generative families - no seeded classic puzzles at all - sitting
-- between BLACK_ICE (20) and THE_ARCHITECT (26). Stage damage sums to
-- the boss's 100 integrity like every seeded encounter, and the stage
-- puzzle-type check was already widened in V15.
--
-- The two missions extend the same families at the top of the ladder.
-- Both gate at level 8: the progression playthrough proves that rung is
-- reachable from the rest of the catalogue (level 9 is not, without the
-- mission's own payout, which is exactly the deadlock that test guards).
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000007', 'THE_SPHINX', 'The Sphinx',
 'It has asked the same three questions for forty years and accepted every answer so far - usually wrong. The riddles are generated fresh; the pattern of losing is not.',
 'ELITE', 22, 45, 3, 1050, 650, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000019', '41111111-0000-4000-8000-000000000007', 1, 'First Riddle in Numbers',
 'The Sphinx opens with arithmetic, because everyone expects words first.',
 'ARITHMETIC', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000020', '41111111-0000-4000-8000-000000000007', 2, 'Tongue Twister',
 'Then words, unscrambled on the spot. Answer what it means, not what it shows.',
 'ANAGRAM', 'HARD', 210, 33),
('42111111-0000-4000-8000-000000000021', '41111111-0000-4000-8000-000000000007', 3, 'The Final Equation',
 'One last balance to strike, at full elite weight. Get it exact and the Sphinx finally answers.',
 'ARITHMETIC', 'ELITE', 240, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000020', 'RIDDLE_ROUTINE', 'Riddle Routine',
 'Interns guard the perimeter with scrambled passphrases. Unscramble them at speed.',
 'CRYPTOGRAPHY', 'HARD', 8, 300, 150, 30, 300, TRUE, 'ANAGRAM'),
('11111111-0000-4000-8000-000000000021', 'PRIME_DIRECTIVE', 'Prime Directive',
 'Rotating prime-locked access codes, elite grade. One wrong operand and the lock resets.',
 'INTELLIGENCE', 'ELITE', 8, 360, 180, 35, 300, TRUE, 'ARITHMETIC');
