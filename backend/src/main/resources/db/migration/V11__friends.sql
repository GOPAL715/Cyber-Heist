-- =====================================================================
-- Cyber Heist - Phase 10: friends
--
-- One directed row per (requester, addressee) pair. Friendship itself is
-- derived: an ACCEPTED row in either direction means the two players are
-- friends, which is why there is no separate friendships table to keep in
-- sync. The service layer collapses the pair to a single row when a
-- reverse request is answered by sending one back (auto-accept), so in
-- practice at most one row per unordered pair survives.
--
-- DECLINED rows are kept rather than deleted: re-sending after a decline
-- reopens the same row, and the history of "was asked and said no" stays
-- queryable. Unfriending deletes the row outright.
-- =====================================================================

CREATE TABLE friend_requests (
    id            UUID        NOT NULL,
    requester_id  UUID        NOT NULL,
    addressee_id  UUID        NOT NULL,
    status        VARCHAR(16) NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_friend_requests PRIMARY KEY (id),
    CONSTRAINT uq_friend_requests_pair UNIQUE (requester_id, addressee_id),
    CONSTRAINT fk_friend_requests_requester FOREIGN KEY (requester_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_friend_requests_addressee FOREIGN KEY (addressee_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_friend_requests_not_self CHECK (requester_id <> addressee_id),
    CONSTRAINT ck_friend_requests_status CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED'))
);

CREATE INDEX idx_friend_requests_addressee_status ON friend_requests (addressee_id, status);
CREATE INDEX idx_friend_requests_requester_status ON friend_requests (requester_id, status);
