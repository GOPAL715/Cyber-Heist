-- =====================================================================
-- Cyber Heist - Phase 77: THE_RELIC boss and ARCHIVE_DIG mission
--
-- A boss-only phase: no new puzzle family, so no CHECK constraint
-- changes - the Relic runs MEMORY/ANAGRAM/CIPHER at ELITE as the
-- archive's keeper at level 26, with a HARD MEMORY mission
-- alongside. Pure content inserts following the established boss
-- pattern.
-- =====================================================================

INSERT INTO bosses (id, code, name, description, difficulty, required_level, energy_cost,
                    stage_count, xp_reward, coin_reward,
                    cooldown_victory_minutes, cooldown_defeat_minutes, active) VALUES
('41111111-0000-4000-8000-000000000044', 'THE_RELIC', 'The Relic',
 'It remembers everything the building tried to forget and files it under the wrong names. Serves what the archive serves: fragments, scrambled.',
 'ELITE', 26, 45, 3, 2450, 1850, 720, 30, TRUE);

INSERT INTO boss_stages (id, boss_id, stage_number, name, description, puzzle_type,
                         difficulty, time_limit_seconds, damage_value) VALUES
('42111111-0000-4000-8000-000000000136', '41111111-0000-4000-8000-000000000044', 1, 'First Fragment',
 'Its memories surface in shuffled order, one sequence at a time. Recall them exactly or be filed as lost.',
 'MEMORY', 'ELITE', 240, 34),
('42111111-0000-4000-8000-000000000137', '41111111-0000-4000-8000-000000000044', 2, 'Misfiled Names',
 'Every label in the stacks is an anagram of itself. Unscramble the names before the archive closes.',
 'ANAGRAM', 'ELITE', 240, 33),
('42111111-0000-4000-8000-000000000138', '41111111-0000-4000-8000-000000000044', 3, 'Sealed Record',
 'One last cipher at full weight, sealed since before the building had doors. Open the record or stay out of the archive.',
 'CIPHER', 'ELITE', 240, 33);

INSERT INTO missions (id, code, title, description, category, difficulty, required_level, xp_reward, coin_reward, energy_cost, estimated_duration_seconds, active, puzzle_type) VALUES
('11111111-0000-4000-8000-000000000060', 'ARCHIVE_DIG', 'Archive Dig',
 'The sealed stacks answer only in fragments and anagrams. Dig up the record before the archivist re-buries it.',
 'NETWORK', 'HARD', 9, 480, 240, 35, 300, TRUE, 'MEMORY');
