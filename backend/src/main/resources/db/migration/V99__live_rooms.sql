-- =====================================================================
-- Cyber Heist - Phase 124: live rooms
--
-- Host-created, code-joined races through generated puzzles with
-- server-side scoring (the classroom mode rivals like Blooket and
-- Gimkit are built on, but on our server-authoritative engine:
-- the current question's seed is stored, never its answer, and
-- scoring/advancement happen under the room row lock). The
-- puzzle_type CHECK carries the full current family list.
-- =====================================================================

CREATE TABLE live_rooms (
    id                      UUID PRIMARY KEY,
    code                    VARCHAR(6) NOT NULL UNIQUE,
    host_user_id            UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status                  VARCHAR(16) NOT NULL DEFAULT 'WAITING',
    puzzle_type             VARCHAR(32) NOT NULL,
    difficulty              VARCHAR(16) NOT NULL,
    question_count          INTEGER NOT NULL DEFAULT 5,
    current_question_index  INTEGER NOT NULL DEFAULT 0,
    current_seed            BIGINT NULL,
    current_puzzle_id       UUID NULL,
    current_started_at      TIMESTAMP WITH TIME ZONE NULL,
    awards_granted          BOOLEAN NOT NULL DEFAULT FALSE,
    created_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_live_rooms_status CHECK (status IN ('WAITING', 'ACTIVE', 'FINISHED')),
    CONSTRAINT ck_live_rooms_difficulty CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD', 'ELITE')),
    CONSTRAINT ck_live_rooms_question_count CHECK (question_count BETWEEN 1 AND 20),
    CONSTRAINT ck_live_rooms_puzzle_type CHECK (
        puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED', 'ANAGRAM', 'ARITHMETIC', 'MEMORY', 'BINARY', 'COORDS', 'GRID', 'ROMAN', 'CLOCK', 'EQUATION', 'FRACTION', 'PRIME', 'PERCENTAGE', 'GCDLCM', 'TEMPERATURE', 'LENGTH', 'WEIGHT', 'POWERS', 'SPEED', 'COMBINATORICS', 'AREA', 'VOLUME', 'DURATION', 'ROUNDING', 'ROOTS', 'LOGARITHMS', 'STATISTICS', 'FACTORIAL', 'ANGLES', 'A1Z26', 'ZONE', 'FUNCTIONS', 'DISTANCE', 'PROBABILITY', 'VIETA', 'HEX', 'FIBONACCI', 'SLOPE', 'MATRIX', 'COMPLEX', 'VECTORS', 'SETS', 'WORK', 'RATIOS', 'INTEREST', 'GRAPH', 'INEQUALITIES')
    )
);

CREATE TABLE live_room_players (
    id                   UUID PRIMARY KEY,
    room_id              UUID NOT NULL REFERENCES live_rooms (id) ON DELETE CASCADE,
    user_id              UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    display_name         VARCHAR(64) NOT NULL,
    joined_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    points               INTEGER NOT NULL DEFAULT 0,
    correct_count        INTEGER NOT NULL DEFAULT 0,
    answered_count       INTEGER NOT NULL DEFAULT 0,
    last_answered_index  INTEGER NOT NULL DEFAULT 0,
    created_at           TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_live_room_players_room_user UNIQUE (room_id, user_id)
);

CREATE INDEX idx_live_room_players_room_points ON live_room_players (room_id, points DESC);
