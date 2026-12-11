-- =====================================================================
-- Cyber Heist - Phase 31: prestige mission reruns
--
-- Mirrors the boss prestige ladder (Phases 28/29) for missions: a
-- completed mission can be rerun at prestige tier 1..3 - generated one
-- tier up per tier (capped at ELITE), payout (2 + tier) / 2 x base.
-- mission_progress.prestige_level is the highest tier COMPLETED (0 =
-- normal completion, which is what unlocks tier 1); puzzle_attempts
-- carries the tier of that individual run so submission re-derives
-- the payout from the row, never from the request.
-- =====================================================================

ALTER TABLE mission_progress ADD COLUMN prestige_level INTEGER NOT NULL DEFAULT 0;
ALTER TABLE puzzle_attempts ADD COLUMN prestige_level INTEGER NOT NULL DEFAULT 0;

ALTER TABLE mission_progress ADD CONSTRAINT ck_mission_progress_prestige_level
    CHECK (prestige_level BETWEEN 0 AND 3);
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_prestige_level
    CHECK (prestige_level BETWEEN 0 AND 3);

COMMENT ON COLUMN mission_progress.prestige_level IS
    'Highest prestige tier completed on this mission (Phase 31); 0 = normal completion.';
COMMENT ON COLUMN puzzle_attempts.prestige_level IS
    'Prestige tier this attempt was generated at (Phase 31); 0 for normal mission/boss/duel attempts.';
