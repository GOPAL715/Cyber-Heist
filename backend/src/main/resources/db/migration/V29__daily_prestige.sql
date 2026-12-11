-- =====================================================================
-- Cyber Heist - Phase 37: prestige daily challenges
--
-- A prestige tier is one more row per (player, objective, day): when
-- every objective at tier N is complete, tier N+1 is generated for the
-- same frozen set at (tier + 1)x the requirement and (2 + tier) / 2 x
-- the reward, measured against the same daily counters (so events
-- earned before the tier opened count toward its bar - the day's work
-- is the day's work). Progress rows gain the tier column; the old
-- one-row-per-objective unique constraint becomes per-tier.
-- =====================================================================

ALTER TABLE daily_challenge_progress ADD COLUMN prestige_level INTEGER NOT NULL DEFAULT 0;

ALTER TABLE daily_challenge_progress DROP CONSTRAINT uq_daily_challenge_progress_user_challenge;
ALTER TABLE daily_challenge_progress ADD CONSTRAINT uq_daily_challenge_progress_user_challenge_tier
    UNIQUE (user_id, daily_challenge_id, prestige_level);

ALTER TABLE daily_challenge_progress ADD CONSTRAINT ck_daily_challenge_progress_prestige_level
    CHECK (prestige_level BETWEEN 0 AND 3);

COMMENT ON COLUMN daily_challenge_progress.prestige_level IS
    'Prestige tier of this objective row (Phase 37); 0 = the normal daily set. Effective requirement is base x (tier + 1), reward base x (2 + tier) / 2.';
