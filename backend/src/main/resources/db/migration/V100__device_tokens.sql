-- =====================================================================
-- Cyber Heist - Phase 128: device tokens for mobile push
--
-- One row per (user, token): a phone may reinstall/rotate its push
-- token, and a shared device may carry several accounts - both are
-- ordinary rows. Deleting the account cascades. Tokens are device
-- identifiers, not credentials; they authenticate nothing.
-- =====================================================================

CREATE TABLE device_tokens (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token       VARCHAR(512) NOT NULL,
    platform    VARCHAR(16) NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_device_tokens_user_token UNIQUE (user_id, token)
);

CREATE INDEX idx_device_tokens_user_id ON device_tokens (user_id);
