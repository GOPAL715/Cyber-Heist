-- =====================================================================
-- Cyber Heist - Phase 14: random-opponent matchmaking queue
--
-- One row per searching player (user_id unique): their chosen terms and
-- WAITING -> MATCHED once an opponent with identical terms is paired.
-- Matching is first-come by created_at among exact-term entries, and the
-- earlier waiter becomes the duel's challenger. Entries stale for over
-- two minutes are expired lazily on read (no sweeper, consistent with the
-- lazy-expiry design elsewhere) and MATCHED rows are cleaned up once
-- their duel reaches a terminal state.
-- =====================================================================

CREATE TABLE matchmaking_queue (
    id           UUID        NOT NULL,
    user_id      UUID        NOT NULL,
    puzzle_type  VARCHAR(16) NOT NULL,
    difficulty   VARCHAR(16) NOT NULL,
    status       VARCHAR(16) NOT NULL,
    duel_id      UUID        NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_matchmaking_queue PRIMARY KEY (id),
    CONSTRAINT uq_matchmaking_queue_user UNIQUE (user_id),
    CONSTRAINT fk_matchmaking_queue_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_matchmaking_queue_duel FOREIGN KEY (duel_id)
        REFERENCES duels (id) ON DELETE SET NULL,
    CONSTRAINT ck_matchmaking_puzzle_type CHECK (
        puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED')
    ),
    CONSTRAINT ck_matchmaking_difficulty CHECK (
        difficulty IN ('EASY', 'MEDIUM', 'HARD', 'ELITE')
    ),
    CONSTRAINT ck_matchmaking_status CHECK (status IN ('WAITING', 'MATCHED')),
    CONSTRAINT ck_matchmaking_duel_link CHECK (
        (status = 'WAITING' AND duel_id IS NULL)
        OR (status = 'MATCHED' AND duel_id IS NOT NULL)
    )
);

CREATE INDEX idx_matchmaking_search ON matchmaking_queue (status, puzzle_type, difficulty, created_at);
