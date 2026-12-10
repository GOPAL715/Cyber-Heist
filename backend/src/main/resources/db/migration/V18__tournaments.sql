-- =====================================================================
-- Cyber Heist - Phase 18: weekly duel-circuit tournaments
--
-- A season is one business week (Monday to Monday, in the configured
-- business timezone). Standings are derived live from the duels table -
-- wins and draws recorded in the window - exactly as the lifetime
-- leaderboards derive theirs, so there is no tournament score to drift
-- from the duels players actually played. What this migration adds is
-- only the settlement record: when a season ends, its top three get
-- paid once, and the rows below are the proof it happened exactly once.
--
-- Settlement is lazy, like duel expiry and boss cooldowns: the first
-- tournament read after a season ends closes that season out. The
-- unique constraints are the backstop that makes a repeat payment
-- impossible even under concurrent reads.
-- =====================================================================

CREATE TABLE tournament_settlements (
    id           UUID        NOT NULL,
    season_start DATE        NOT NULL,
    settled_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_tournament_settlements PRIMARY KEY (id),
    -- "season_start is a Monday" is enforced by TournamentService (and the
    -- business calendar owns what Monday means in the configured zone);
    -- the database only guarantees one settlement per season.
    CONSTRAINT uq_tournament_settlements_season UNIQUE (season_start)
);

COMMENT ON TABLE tournament_settlements IS
    'One row per closed tournament season. Its presence is what makes the season''s prizes final: a season with a settlement row can never be settled (or paid) again.';

CREATE TABLE tournament_prize_awards (
    id              UUID        NOT NULL,
    season_start    DATE        NOT NULL,
    user_id         UUID        NOT NULL,
    prize_rank      INTEGER     NOT NULL,
    points          INTEGER     NOT NULL,
    wins            INTEGER     NOT NULL,
    xp_awarded      BIGINT      NOT NULL,
    coins_awarded   BIGINT      NOT NULL,
    awarded_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_tournament_prize_awards PRIMARY KEY (id),
    -- The pair is the payment guarantee: one prize per player per season,
    -- and one player per prize rank, whatever two concurrent settlements do.
    CONSTRAINT uq_tournament_prize_awards_season_user UNIQUE (season_start, user_id),
    CONSTRAINT uq_tournament_prize_awards_season_rank UNIQUE (season_start, prize_rank),
    CONSTRAINT fk_tournament_prize_awards_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_tournament_prize_awards_rank CHECK (prize_rank BETWEEN 1 AND 3),
    CONSTRAINT ck_tournament_prize_awards_figures CHECK (
        points >= 0 AND wins > 0 AND xp_awarded >= 0 AND coins_awarded >= 0
    )
);

COMMENT ON TABLE tournament_prize_awards IS
    'Tournament prizes actually paid, with the post-bonus amounts credited and the standings snapshot they were earned under.';

CREATE INDEX idx_tournament_prize_awards_user ON tournament_prize_awards (user_id, season_start DESC);

-- Decided duels are the season's only input; this is the window both the
-- live standings and the settlement scan.
CREATE INDEX idx_duels_decided_completed ON duels (completed_at);

-- A tournament finish is a feed-worthy event, like a duel win.
ALTER TABLE activity_events DROP CONSTRAINT ck_activity_events_type;
ALTER TABLE activity_events ADD CONSTRAINT ck_activity_events_type CHECK (
    activity_type IN ('ACHIEVEMENT_UNLOCKED', 'BOSS_VICTORY', 'LEVEL_UP', 'DUEL_WON', 'TOURNAMENT_PRIZE')
);
