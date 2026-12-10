package com.cyberheist.player;

import java.util.Optional;

/**
 * Display titles a player can wear (Phase 16).
 *
 * <p>Each title is earned by unlocking the achievement of the same code —
 * the achievement is the grant, the title is only its public name. The
 * catalogue is deliberately small and code-defined: a title nobody can
 * earn yet would be dead UI, and achievements already carry the earning
 * rules in the database.
 */
public enum PlayerTitle {

    FIRST_STEPS("Trailblazer", "Complete your first mission."),
    RISING_HACKER("Rising Hacker", "Reach level 5."),
    FIRST_BLOOD("Boss Slayer", "Defeat your first boss."),
    FULLY_LOADED("Fully Loaded", "Fill all five equipment slots at once."),
    FIELD_PHARMACIST("Field Pharmacist", "Use 25 consumables."),
    FIRST_DUEL_WON("Duelist", "Win your first puzzle duel."),
    HOARDER("Hoarder", "Own every item in the catalogue."),
    LEGEND("Legend", "Reach level 50.");

    private final String displayName;
    private final String description;

    PlayerTitle(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    /** The achievement code that grants this title (the enum constant name). */
    public String code() {
        return name();
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    public static Optional<PlayerTitle> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(valueOf(code.trim().toUpperCase(java.util.Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    /** Display name for a stored title code, or null when unset/unknown. */
    public static String displayNameOf(String code) {
        return fromCode(code).map(PlayerTitle::displayName).orElse(null);
    }
}
