-- =====================================================================
-- Cyber Heist - Phase 12: async puzzle duels between friends
--
-- A duel is a best-of-one puzzle race: the challenger picks type and
-- difficulty, the opponent accepts, and each side then plays the same kind
-- of puzzle (own seed, own window) whenever they are ready. Faster correct
-- answer wins; a wrong answer or an expired window loses; a duel left
-- unresolved 24h after activation expires (solver wins by forfeit if one
-- side already solved, otherwise a draw with no winner).
--
-- Attempts reuse puzzle_attempts exactly as boss stages do: duel_id joins
-- mission_id/boss_encounter_id as the third possible owner, still exactly
-- one set. Duel solves deliberately do NOT count as mission puzzles in
-- the Phase 7 counters (those queries filter mission_id IS NOT NULL);
-- wins count through duels.winner_id instead.
-- =====================================================================

CREATE TABLE duels (
    id             UUID        NOT NULL,
    challenger_id  UUID        NOT NULL,
    opponent_id    UUID        NOT NULL,
    puzzle_type    VARCHAR(16) NOT NULL,
    difficulty     VARCHAR(16) NOT NULL,
    status         VARCHAR(16) NOT NULL,
    winner_id      UUID        NULL,
    activated_at   TIMESTAMP WITH TIME ZONE NULL,
    completed_at   TIMESTAMP WITH TIME ZONE NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_duels PRIMARY KEY (id),
    CONSTRAINT fk_duels_challenger FOREIGN KEY (challenger_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_duels_opponent FOREIGN KEY (opponent_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_duels_winner FOREIGN KEY (winner_id)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_duels_not_self CHECK (challenger_id <> opponent_id),
    CONSTRAINT ck_duels_puzzle_type CHECK (
        puzzle_type IN ('CIPHER', 'SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED')
    ),
    CONSTRAINT ck_duels_difficulty CHECK (
        difficulty IN ('EASY', 'MEDIUM', 'HARD', 'ELITE')
    ),
    CONSTRAINT ck_duels_status CHECK (
        status IN ('PENDING', 'ACTIVE', 'COMPLETED', 'DECLINED', 'EXPIRED')
    ),
    CONSTRAINT ck_duels_winner CHECK (
        winner_id IS NULL OR winner_id = challenger_id OR winner_id = opponent_id
    ),
    CONSTRAINT ck_duels_lifecycle CHECK (
        (status = 'PENDING' AND activated_at IS NULL AND completed_at IS NULL)
        OR (status = 'ACTIVE' AND activated_at IS NOT NULL AND completed_at IS NULL)
        OR (status IN ('COMPLETED', 'EXPIRED') AND activated_at IS NOT NULL AND completed_at IS NOT NULL)
        OR (status = 'DECLINED' AND completed_at IS NULL)
    )
);

CREATE INDEX idx_duels_challenger_created ON duels (challenger_id, created_at DESC);
CREATE INDEX idx_duels_opponent_status ON duels (opponent_id, status);

ALTER TABLE puzzle_attempts ADD COLUMN duel_id UUID NULL;
ALTER TABLE puzzle_attempts ADD CONSTRAINT fk_puzzle_attempts_duel FOREIGN KEY (duel_id)
    REFERENCES duels (id) ON DELETE CASCADE;
CREATE INDEX idx_puzzle_attempts_duel ON puzzle_attempts (duel_id);

ALTER TABLE puzzle_attempts DROP CONSTRAINT ck_puzzle_attempts_owner;
ALTER TABLE puzzle_attempts ADD CONSTRAINT ck_puzzle_attempts_owner CHECK (
    (mission_id IS NOT NULL AND boss_encounter_id IS NULL AND duel_id IS NULL)
    OR (mission_id IS NULL AND boss_encounter_id IS NOT NULL AND duel_id IS NULL)
    OR (mission_id IS NULL AND boss_encounter_id IS NULL AND duel_id IS NOT NULL)
);

-- ------------------------------ milestones -----------------------------
ALTER TABLE achievements DROP CONSTRAINT ck_achievements_requirement_type;
ALTER TABLE achievements ADD CONSTRAINT ck_achievements_requirement_type CHECK (
    requirement_type IN (
        'MISSIONS_COMPLETED', 'PUZZLES_SOLVED',
        'CIPHER_SOLVED', 'LOGIC_SOLVED', 'PATTERN_SOLVED',
        'SEQUENCE_SOLVED', 'TIMED_SOLVED',
        'PLAYER_LEVEL', 'COINS_EARNED',
        'ITEMS_OWNED', 'ITEMS_EQUIPPED',
        'SKILLS_UNLOCKED', 'SKILL_LEVEL',
        'BOSSES_DEFEATED', 'DAILY_CHALLENGES_COMPLETED', 'LOGIN_STREAK',
        'CONSUMABLES_USED', 'DUELS_WON'
    )
);

ALTER TABLE daily_challenge_definitions DROP CONSTRAINT ck_daily_challenge_definitions_requirement_type;
ALTER TABLE daily_challenge_definitions ADD CONSTRAINT ck_daily_challenge_definitions_requirement_type CHECK (
    requirement_type IN ('MISSIONS_COMPLETED', 'PUZZLES_SOLVED', 'XP_EARNED',
                         'COINS_EARNED', 'BOSSES_DEFEATED', 'CONSUMABLES_USED', 'DUELS_WON')
);

ALTER TABLE player_daily_counters DROP CONSTRAINT ck_player_daily_counters_metric;
ALTER TABLE player_daily_counters ADD CONSTRAINT ck_player_daily_counters_metric CHECK (
    metric IN ('MISSIONS_COMPLETED', 'PUZZLES_SOLVED', 'XP_EARNED',
               'COINS_EARNED', 'BOSSES_DEFEATED', 'CONSUMABLES_USED', 'DUELS_WON')
);

ALTER TABLE daily_challenges DROP CONSTRAINT ck_daily_challenges_requirement_type;
ALTER TABLE daily_challenges ADD CONSTRAINT ck_daily_challenges_requirement_type CHECK (
    requirement_type IN ('MISSIONS_COMPLETED', 'PUZZLES_SOLVED', 'XP_EARNED',
                         'COINS_EARNED', 'BOSSES_DEFEATED', 'CONSUMABLES_USED', 'DUELS_WON')
);

ALTER TABLE activity_events DROP CONSTRAINT ck_activity_events_type;
ALTER TABLE activity_events ADD CONSTRAINT ck_activity_events_type CHECK (
    activity_type IN ('ACHIEVEMENT_UNLOCKED', 'BOSS_VICTORY', 'LEVEL_UP', 'DUEL_WON')
);

INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000033', 'FIRST_DUEL_WON', 'First Blood Duel',
 'Win your first puzzle duel against a friend.', 'BOSSES', 'DUELS_WON', 1, 60, 30, '⚔️', 340),
('51111111-0000-4000-8000-000000000034', 'DUELIST', 'Duelist',
 'Win 10 puzzle duels.', 'BOSSES', 'DUELS_WON', 10, 250, 125, '⚔️', 350);

INSERT INTO daily_challenge_definitions (id, code, title, description,
                                         requirement_type, requirement_value,
                                         xp_reward, coin_reward, sort_order) VALUES
('61111111-0000-4000-8000-000000000012', 'DAILY_DUEL_1', 'Head to Head',
 'Win 1 puzzle duel.', 'DUELS_WON', 1, 80, 40, 120);
