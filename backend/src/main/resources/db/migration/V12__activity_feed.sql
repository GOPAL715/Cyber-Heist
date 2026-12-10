-- =====================================================================
-- Cyber Heist - Phase 11: friends activity feed
--
-- One row per noteworthy event a player produces for their friends'
-- feeds. Rows are written at event time by the single door each event
-- already passes through (milestone evaluation for achievements, the
-- boss-victory path, and the one place a level can change), never derived
-- at read time: a feed entry is a fact about a moment, and deriving it
-- later would need the historical context (which achievement, which boss)
-- that the source tables no longer isolate.
--
-- Retention is unbounded in this phase; a cleanup sweep is a future
-- operational concern, noted in the README.
-- =====================================================================

CREATE TABLE activity_events (
    id            UUID        NOT NULL,
    user_id       UUID        NOT NULL,
    activity_type VARCHAR(32) NOT NULL,
    detail        VARCHAR(200) NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_activity_events PRIMARY KEY (id),
    CONSTRAINT fk_activity_events_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_activity_events_type CHECK (
        activity_type IN ('ACHIEVEMENT_UNLOCKED', 'BOSS_VICTORY', 'LEVEL_UP')
    )
);

CREATE INDEX idx_activity_events_user_created ON activity_events (user_id, created_at DESC);
