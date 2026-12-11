-- =====================================================================
-- Cyber Heist - Phase 29: prestige tiers
--
-- Phase 28's boolean prestige becomes a tier counter: 0 = normal run,
-- 1..3 = prestige tiers. Each tier bumps stage difficulties one more
-- tier (capped at ELITE) and multiplies the victory payout by
-- (2 + tier) / 2 - 1.5x, 2x, 2.5x. Unlocking stays derived: tier N
-- requires a VICTORY row at tier N-1 (tier 0 is the normal victory).
-- Existing prestige encounters backfill to tier 1 before the boolean
-- column is dropped.
-- =====================================================================

ALTER TABLE boss_encounters ADD COLUMN prestige_level INTEGER NOT NULL DEFAULT 0;

UPDATE boss_encounters SET prestige_level = 1 WHERE prestige = TRUE;

ALTER TABLE boss_encounters DROP COLUMN prestige;

COMMENT ON COLUMN boss_encounters.prestige_level IS
    'Prestige tier of this run (Phase 29): 0 normal, 1..3 prestige. Difficulty bump and payout multiplier (2+tier)/2 derive from it server-side.';

ALTER TABLE boss_encounters ADD CONSTRAINT ck_boss_encounters_prestige_level
    CHECK (prestige_level BETWEEN 0 AND 3);
