-- =====================================================================
-- Cyber Heist - Phase 8: consumables
--
-- A consumable is an item with category CONSUMABLE, no equipment slot, and
-- stackable = TRUE: buying it again increments the quantity on the single
-- player_inventory row instead of being a duplicate-ownership conflict, and
-- using it consumes one unit (see ConsumableService). The effect is one
-- instant, server-applied grant read from item_effects:
--
--   ENERGY_RESTORE   flat energy, clamped to the maximum
--   EXPERIENCE_FLAT  flat XP through the normal bonus/reward pipeline
--
-- There is deliberately no consumable that grants coins: a coin item bought
-- with coins would be an infinite-money loop by construction.
--
-- Effects values stay within the Phase 4 bound (0..100) for now; a larger
-- grant later means widening ck_item_effects_value in its own migration.
--
-- Also adds player_profiles.consumables_used (lifetime counter like
-- coins_earned), two achievements, and two daily definitions. Leaderboards
-- need no schema: they aggregate player_profiles, boss_encounters and
-- player_achievements as they already stand.
-- =====================================================================

-- ------------------------- milestone requirements ---------------------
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
        'CONSUMABLES_USED'
    )
);

ALTER TABLE daily_challenge_definitions DROP CONSTRAINT ck_daily_challenge_definitions_requirement_type;
ALTER TABLE daily_challenge_definitions ADD CONSTRAINT ck_daily_challenge_definitions_requirement_type CHECK (
    requirement_type IN ('MISSIONS_COMPLETED', 'PUZZLES_SOLVED', 'XP_EARNED',
                         'COINS_EARNED', 'BOSSES_DEFEATED', 'CONSUMABLES_USED')
);

ALTER TABLE player_daily_counters DROP CONSTRAINT ck_player_daily_counters_metric;
ALTER TABLE player_daily_counters ADD CONSTRAINT ck_player_daily_counters_metric CHECK (
    metric IN ('MISSIONS_COMPLETED', 'PUZZLES_SOLVED', 'XP_EARNED',
               'COINS_EARNED', 'BOSSES_DEFEATED', 'CONSUMABLES_USED')
);

-- The materialised per-date set copies requirement_type from the definitions,
-- so its CHECK has to widen with them or a consumable objective could never
-- be drawn for a date.
ALTER TABLE daily_challenges DROP CONSTRAINT ck_daily_challenges_requirement_type;
ALTER TABLE daily_challenges ADD CONSTRAINT ck_daily_challenges_requirement_type CHECK (
    requirement_type IN ('MISSIONS_COMPLETED', 'PUZZLES_SOLVED', 'XP_EARNED',
                         'COINS_EARNED', 'BOSSES_DEFEATED', 'CONSUMABLES_USED')
);

-- ------------------------------- items --------------------------------
ALTER TABLE items DROP CONSTRAINT ck_items_category;
ALTER TABLE items ADD CONSTRAINT ck_items_category CHECK (
    category IN ('DEVICE', 'PROCESSOR', 'SECURITY', 'SOFTWARE', 'NETWORK', 'CONSUMABLE')
);

-- Consumables have no slot; everything else must keep one.
ALTER TABLE items ALTER COLUMN equipment_slot DROP NOT NULL;
ALTER TABLE items DROP CONSTRAINT ck_items_slot;
ALTER TABLE items ADD CONSTRAINT ck_items_slot CHECK (
    (category = 'CONSUMABLE' AND equipment_slot IS NULL)
    OR (category <> 'CONSUMABLE' AND equipment_slot IN ('MAIN_DEVICE', 'PROCESSOR', 'SECURITY', 'SOFTWARE', 'NETWORK'))
);

ALTER TABLE item_effects DROP CONSTRAINT ck_item_effects_type;
ALTER TABLE item_effects ADD CONSTRAINT ck_item_effects_type CHECK (
    effect_type IN ('MISSION_SPEED', 'EXPERIENCE_BONUS', 'COIN_BONUS',
                    'ENERGY_EFFICIENCY', 'PUZZLE_BONUS',
                    'ENERGY_RESTORE', 'EXPERIENCE_FLAT')
);

INSERT INTO items (id, code, name, description, category, rarity, equipment_slot, price, active, stackable) VALUES
('21111111-0000-4000-8000-000000000016', 'SMALL_ENERGY_CELL', 'Small Energy Cell',
 'A pocket cell taped to a stim tab. Restores 30 energy.',
 'CONSUMABLE', 'COMMON', NULL, 50, TRUE, TRUE),
('21111111-0000-4000-8000-000000000017', 'ENERGY_CELL', 'Energy Cell',
 'Full-size military cell. Restores 60 energy.',
 'CONSUMABLE', 'UNCOMMON', NULL, 120, TRUE, TRUE),
('21111111-0000-4000-8000-000000000018', 'DATA_SPIKE', 'Data Spike',
 'A compressed burst of decrypted traffic. Grants 100 XP (bonuses apply).',
 'CONSUMABLE', 'RARE', NULL, 400, TRUE, TRUE),
('21111111-0000-4000-8000-000000000019', 'OVERCHARGE_CELL', 'Overcharge Cell',
 'Everything the rig has, pushed through one cell. Restores all 100 energy.',
 'CONSUMABLE', 'EPIC', NULL, 250, TRUE, TRUE);

INSERT INTO item_effects (id, item_id, effect_type, effect_value) VALUES
('22111111-0000-4000-8000-000000000016', '21111111-0000-4000-8000-000000000016', 'ENERGY_RESTORE',   30),
('22111111-0000-4000-8000-000000000017', '21111111-0000-4000-8000-000000000017', 'ENERGY_RESTORE',   60),
('22111111-0000-4000-8000-000000000018', '21111111-0000-4000-8000-000000000018', 'EXPERIENCE_FLAT', 100),
('22111111-0000-4000-8000-000000000019', '21111111-0000-4000-8000-000000000019', 'ENERGY_RESTORE',  100);

-- -------------------------- player profiles ---------------------------
ALTER TABLE player_profiles ADD COLUMN consumables_used INTEGER NOT NULL DEFAULT 0;
ALTER TABLE player_profiles ADD CONSTRAINT ck_player_profiles_consumables_used CHECK (consumables_used >= 0);

COMMENT ON COLUMN player_profiles.consumables_used IS 'Lifetime consumables used, for the economy achievements. Incremented only by ConsumableService.';

-- --------------------------- achievements -----------------------------
INSERT INTO achievements (id, code, name, description, category, requirement_type,
                          requirement_value, xp_reward, coin_reward, icon, sort_order) VALUES
('51111111-0000-4000-8000-000000000031', 'FIRST_CONSUMABLE', 'First Dose',
 'Use your first consumable.', 'ECONOMY', 'CONSUMABLES_USED', 1, 30, 15, '🧪', 320),
('51111111-0000-4000-8000-000000000032', 'FIELD_PHARMACIST', 'Field Pharmacist',
 'Use 25 consumables.', 'ECONOMY', 'CONSUMABLES_USED', 25, 200, 100, '🧪', 330);

-- ------------------------- daily definitions --------------------------
INSERT INTO daily_challenge_definitions (id, code, title, description,
                                         requirement_type, requirement_value,
                                         xp_reward, coin_reward, sort_order) VALUES
('61111111-0000-4000-8000-000000000010', 'DAILY_CONSUMABLE_1', 'Top Up',
 'Use 1 consumable.', 'CONSUMABLES_USED', 1, 50, 25, 100),
('61111111-0000-4000-8000-000000000011', 'DAILY_CONSUMABLE_3', 'Fully Stocked',
 'Use 3 consumables.', 'CONSUMABLES_USED', 3, 90, 45, 110);
