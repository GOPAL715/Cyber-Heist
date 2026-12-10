-- =====================================================================
-- Cyber Heist - Phase 16: profile flair (titles and avatars)
--
-- title_code is the achievement code whose unlock grants the title (the
-- catalogue itself lives in PlayerTitle: title names are presentation, the
-- grant is the achievement). avatar_emoji is one of the service-side
-- allowed set. Both are pure display: no mechanic reads them, and they
-- ride along on leaderboards and friend summaries for recognition.
-- =====================================================================

ALTER TABLE player_profiles ADD COLUMN title_code VARCHAR(32) NULL;
ALTER TABLE player_profiles ADD COLUMN avatar_emoji VARCHAR(8) NULL;
