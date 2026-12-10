-- =====================================================================
-- Cyber Heist - Phase 9: item sets
--
-- A set is a named collection of gear (today: five items, one per slot).
-- Equipping pieces of the same set grants threshold bonuses from
-- set_effects on top of the pieces' own effects, summed raw with equipment
-- and skills and capped once by PlayerBonusService like every other source.
--
-- set_code is the natural key: items reference item_sets(code), nullable
-- because plenty of catalogue items belong to no set.
--
-- Three sets are seeded. Six new items complete slots the Phase 4 catalogue
-- left singletons (a SOFTWARE and a NETWORK common for Scavenger, a SECURITY
-- for Ghost, a full Singularity loadout around the existing quantum pieces).
-- =====================================================================

CREATE TABLE item_sets (
    code        VARCHAR(32) NOT NULL,
    name        VARCHAR(80) NOT NULL,
    description VARCHAR(500) NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_item_sets PRIMARY KEY (code)
);

CREATE TABLE set_effects (
    id               UUID        NOT NULL,
    set_code         VARCHAR(32) NOT NULL,
    pieces_required  INTEGER     NOT NULL,
    effect_type      VARCHAR(32) NOT NULL,
    effect_value     INTEGER     NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_set_effects PRIMARY KEY (id),
    CONSTRAINT uq_set_effects_set_pieces_type UNIQUE (set_code, pieces_required, effect_type),
    CONSTRAINT fk_set_effects_set FOREIGN KEY (set_code)
        REFERENCES item_sets (code) ON DELETE CASCADE,
    CONSTRAINT ck_set_effects_pieces CHECK (pieces_required >= 2 AND pieces_required <= 5),
    -- Set bonuses are percentages through the ordinary aggregation, so only
    -- the five percentage effect types are allowed here (never the flat
    -- consumable grants).
    CONSTRAINT ck_set_effects_type CHECK (
        effect_type IN ('MISSION_SPEED', 'EXPERIENCE_BONUS', 'COIN_BONUS',
                        'ENERGY_EFFICIENCY', 'PUZZLE_BONUS')
    ),
    CONSTRAINT ck_set_effects_value CHECK (effect_value >= 0 AND effect_value <= 100)
);

ALTER TABLE items ADD COLUMN set_code VARCHAR(32);
ALTER TABLE items ADD CONSTRAINT fk_items_set_code FOREIGN KEY (set_code)
    REFERENCES item_sets (code) ON DELETE SET NULL;
CREATE INDEX idx_items_set_code ON items (set_code);

INSERT INTO item_sets (code, name, description) VALUES
('SCAVENGER', 'Scavenger',
 'Whatever the target threw away, rebuilt into a working rig. Cheap, patched, and somehow always enough.'),
('GHOST', 'Ghost Protocol Gear',
 'Low signature, colder signals. Built to be somewhere else when the alarms start.'),
('SINGULARITY', 'Singularity',
 'Quantum hardware from a supply chain that should not exist. Pairs hum at the edge of hearing.');

-- Existing catalogue pieces join their sets.
UPDATE items SET set_code = 'SCAVENGER' WHERE code IN ('BASIC_LAPTOP', 'BASIC_PROCESSOR', 'BASIC_FIREWALL');
UPDATE items SET set_code = 'GHOST' WHERE code IN ('STEALTH_LAPTOP', 'NEURAL_PROCESSOR', 'INTRUSION_SUITE', 'GHOST_PROTOCOL');
UPDATE items SET set_code = 'SINGULARITY' WHERE code IN ('QUANTUM_PROCESSOR', 'QUANTUM_CORE');

-- New pieces completing the three sets.
INSERT INTO items (id, code, name, description, category, rarity, equipment_slot, price, active, stackable, set_code) VALUES
('21111111-0000-4000-8000-000000000020', 'SCAVENGED_ROUTER', 'Scavenged Router',
 'A mesh puck pulled from a dead zone. Routes through anything that still blinks.',
 'NETWORK', 'COMMON', 'NETWORK', 80, TRUE, FALSE, 'SCAVENGER'),
('21111111-0000-4000-8000-000000000021', 'DUCT_TAPE_SUITE', 'Duct-Tape Suite',
 'Half a dozen tools, one roll of tape, and the confidence to use both.',
 'SOFTWARE', 'COMMON', 'SOFTWARE', 70, TRUE, FALSE, 'SCAVENGER'),
('21111111-0000-4000-8000-000000000022', 'SHADOW_FIREWALL', 'Shadow Firewall',
 'A black-glass perimeter that reflects scans back as noise.',
 'SECURITY', 'EPIC', 'SECURITY', 1400, TRUE, FALSE, 'GHOST'),
('21111111-0000-4000-8000-000000000023', 'SINGULARITY_DECK', 'Singularity Deck',
 'The rig the quantum pieces were always waiting for.',
 'DEVICE', 'LEGENDARY', 'MAIN_DEVICE', 4500, TRUE, FALSE, 'SINGULARITY'),
('21111111-0000-4000-8000-000000000024', 'QUANTUM_UPLINK', 'Quantum Uplink',
 'Entangled relay software. Latency stops meaning anything.',
 'SOFTWARE', 'EPIC', 'SOFTWARE', 1600, TRUE, FALSE, 'SINGULARITY'),
('21111111-0000-4000-8000-000000000025', 'EVENT_HORIZON_SHIELD', 'Event Horizon Shield',
 'A perimeter you cannot cross without leaving something of yourself on the glass.',
 'SECURITY', 'EPIC', 'SECURITY', 1450, TRUE, FALSE, 'SINGULARITY');

INSERT INTO item_effects (id, item_id, effect_type, effect_value) VALUES
('22111111-0000-4000-8000-000000000020', '21111111-0000-4000-8000-000000000020', 'COIN_BONUS',        5),
('22111111-0000-4000-8000-000000000021', '21111111-0000-4000-8000-000000000021', 'ENERGY_EFFICIENCY', 5),
('22111111-0000-4000-8000-000000000022', '21111111-0000-4000-8000-000000000022', 'MISSION_SPEED',    10),
('22111111-0000-4000-8000-000000000023', '21111111-0000-4000-8000-000000000023', 'EXPERIENCE_BONUS', 15),
('22111111-0000-4000-8000-000000000024', '21111111-0000-4000-8000-000000000024', 'COIN_BONUS',       12),
('22111111-0000-4000-8000-000000000025', '21111111-0000-4000-8000-000000000025', 'ENERGY_EFFICIENCY', 10);

-- Thresholds stack cumulatively: at 5 pieces a set grants its 3-piece and
-- 5-piece rows together.
INSERT INTO set_effects (id, set_code, pieces_required, effect_type, effect_value) VALUES
('33111111-0000-4000-8000-000000000001', 'SCAVENGER', 3, 'EXPERIENCE_BONUS', 5),
('33111111-0000-4000-8000-000000000002', 'SCAVENGER', 5, 'EXPERIENCE_BONUS', 5),
('33111111-0000-4000-8000-000000000003', 'SCAVENGER', 5, 'COIN_BONUS', 10),
('33111111-0000-4000-8000-000000000004', 'GHOST', 3, 'MISSION_SPEED', 5),
('33111111-0000-4000-8000-000000000005', 'GHOST', 5, 'PUZZLE_BONUS', 10),
('33111111-0000-4000-8000-000000000006', 'SINGULARITY', 3, 'EXPERIENCE_BONUS', 10),
('33111111-0000-4000-8000-000000000007', 'SINGULARITY', 5, 'EXPERIENCE_BONUS', 10),
('33111111-0000-4000-8000-000000000008', 'SINGULARITY', 5, 'COIN_BONUS', 10);
