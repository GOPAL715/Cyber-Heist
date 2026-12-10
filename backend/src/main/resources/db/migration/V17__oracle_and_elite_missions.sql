-- =====================================================================
-- Cyber Heist - Phase 17: content expansion
--
-- A sixth boss (THE_ORACLE, level 16) whose stages use the Phase 15
-- generative families alongside a classic cipher finish, plus two harder
-- missions for those families. Boss stage puzzle types were already
-- widened in V15, so no constraint changes are needed here; damage sums
-- to the boss's 100 integrity like every seeded encounter.
--
-- Mission gates stay inside the reachable economy: WORD_SMITH at level 5
-- and NUMBER_CRUNCH at level 6 sit below the ELITE mission's existing
-- gate, and the progression test plays the whole catalogue in level
-- order to prove every gate remains reachable.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000006', 'THE_ORACLE', 'The Oracle',
 'It answers every question truthfully, in pieces, and charges for the privilege in attention. Nobody has brought back the whole sentence.',
 'ELITE', 16, 45, 3, 950, 600, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000016', '41111111-0000-4000-8000-000000000006', 1, 'Riddle of Tongues',
 'The Oracle speaks only in scrambled tongues. Unscramble what it means before it loses interest.',
 'ANAGRAM', 'HARD', 180, 34),
('42111111-0000-4000-8000-000000000017', '41111111-0000-4000-8000-000000000006', 2, 'The Calculus Gate',
 'Numbers are its native language. Balance the equation it leaves open, exactly.',
 'ARITHMETIC', 'ELITE', 180, 33),
('42111111-0000-4000-8000-000000000018', '41111111-0000-4000-8000-000000000006', 3, 'Final Revelation',
 'One last veil, woven from letters. Decode it, and the answer is yours to keep.',
 'CIPHER', 'ELITE', 240, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000018', 'WORD_SMITH', 'Word Smith',
 'Forge passphrases under pressure: the letters arrive scrambled, the clock does not care.',
 'CRYPTOGRAPHY', 'HARD', 5, 260, 130, 30, 300, TRUE, 'ANAGRAM'),
('11111111-0000-4000-8000-000000000019', 'NUMBER_CRUNCH', 'Number Crunch',
 'Rotating access codes at elite speed. Every operand counts, every second is borrowed.',
 'INTELLIGENCE', 'ELITE', 6, 340, 170, 35, 300, TRUE, 'ARITHMETIC');
