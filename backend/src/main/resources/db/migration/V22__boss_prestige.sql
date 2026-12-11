-- =====================================================================
-- Cyber Heist - Phase 28: prestige boss rematches
--
-- A prestige encounter is a rematch against a boss the player has
-- already defeated: every stage's puzzle is generated one difficulty
-- tier up (ELITE stays ELITE), and the victory payout is 1.5x the
-- catalogue reward before ordinary bonuses. Unlocking is derived from
-- the VICTORY encounter rows themselves, so no new grant table is
-- needed; this column simply records which kind of run each encounter
-- was, for history and for the payout path.
-- =====================================================================

ALTER TABLE boss_encounters ADD COLUMN prestige BOOLEAN NOT NULL DEFAULT FALSE;

COMMENT ON COLUMN boss_encounters.prestige IS
    'Prestige rematch (Phase 28): difficulties bumped one tier, victory pays 1.5x. Set at encounter creation from the server-side VICTORY unlock check, never from a client-claimed reward.';
