-- =====================================================================
-- Cyber Heist - Phase 86: second hot-path index sweep (tech phase)
--
-- Phase 75 (V67) indexed the milestone door's puzzle-attempt and
-- daily-progress measures. This sweep covers the remaining hot
-- paths the same door and its neighbours walk on nearly every
-- action, audited against every repository query:
--
-- * boss_encounters by (user, status, prestige) serves the boss
--   victory count, the distinct-bosses capstone count, the highest
--   prestige tier and the at-or-above-tier counts; (user, created)
--   serves the bounded history and latest-encounter lookups;
--   (user, boss, cooldown_until) serves the cooldown check on
--   every boss start, filter and ordering together.
-- * mission_progress by (user, status, completed_at) serves the
--   completed-mission count and the since-midnight daily count;
--   (user, prestige) serves the prestige-tier measures.
-- * player_achievements by (user, unlocked, unlocked_at) serves
--   the recent-unlocks feed and both unlocked counts.
-- * duels by (winner, status) serves the DUELS_WON measure.
--
-- Deliberately not added: tournament standings filter on
-- COALESCE(completed_at, activated_at, created_at), which no plain
-- index serves (the completed_at index from V18 remains the best
-- available), and tournament_prize_awards / settlements, whose
-- (season, user) / (season, rank) / season uniques already index
-- every lookup. Names follow the existing idx_ convention.
-- =====================================================================

CREATE INDEX idx_boss_encounters_user_status_prestige ON boss_encounters (user_id, status, prestige_level);

CREATE INDEX idx_boss_encounters_user_created ON boss_encounters (user_id, created_at DESC);

CREATE INDEX idx_boss_encounters_user_boss_cooldown ON boss_encounters (user_id, boss_id, cooldown_until);

CREATE INDEX idx_mission_progress_user_status_completed ON mission_progress (user_id, status, completed_at);

CREATE INDEX idx_mission_progress_user_prestige ON mission_progress (user_id, prestige_level);

CREATE INDEX idx_player_achievements_user_unlocked_at ON player_achievements (user_id, unlocked, unlocked_at DESC);

CREATE INDEX idx_duels_winner_status ON duels (winner_id, status);
