-- =====================================================================
-- Cyber Heist - Phase 89: the Every Mission capstone
--
-- EVERY_MISSION reuses the MISSIONS_COMPLETED measure (Phase 7) at
-- the full current catalogue size: complete each of the 67
-- missions at least once. The threshold is fixed at issuance, like
-- the Every Family and Every Boss capstones before it; missions
-- added later do not raise it. No CHECK constraint change is
-- needed - the requirement type already exists - so this migration
-- only seeds the row; the title mapping (PlayerTitle.EVERY_MISSION)
-- lives in code.
-- =====================================================================

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000082', 'EVERY_MISSION', 'Every Mission',
 'Complete each of the 67 missions at least once.', 'MISSIONS', 'MISSIONS_COMPLETED',
 67, 4000, 2000, '🏁', 156);
