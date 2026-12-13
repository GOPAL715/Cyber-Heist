-- =====================================================================
-- Cyber Heist - Phase 84: the Marathon capstone
--
-- MARATHON reuses the PUZZLES_SOLVED measure (Phase 7) at a
-- four-digit threshold: 1,000 solved mission puzzles. No CHECK
-- constraint change is needed - the requirement type already
-- exists - so this migration only seeds the row; the title mapping
-- (PlayerTitle.MARATHON) lives in code.
-- =====================================================================

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000080', 'MARATHON', 'Marathon',
 'Solve 1,000 puzzles.', 'PUZZLES', 'PUZZLES_SOLVED',
 1000, 3500, 1750, '🏃', 153);
