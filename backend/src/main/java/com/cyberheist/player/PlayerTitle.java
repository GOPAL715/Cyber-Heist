package com.cyberheist.player;

import java.util.Optional;

/**
 * Display titles a player can wear (Phase 16, tournament titles Phase 19).
 *
 * <p>The Phase 16 titles are earned by unlocking the achievement of the
 * same code — the achievement is the grant, the title is only its public
 * name. The Phase 19 titles are earned from settled weekly tournament
 * prizes instead ({@code tournament_prize_awards} is their grant), for
 * players who finish in the top three or win a season outright.
 *
 * <p>The catalogue is deliberately small and code-defined: a title nobody
 * can earn yet would be dead UI, and both sources already carry their
 * earning rules in authoritative rows. Ownership is always derived from
 * those rows at read time (see {@code ProfileFlairService}); nothing here
 * is a second, storable grant.
 */
public enum PlayerTitle {

    FIRST_STEPS("Trailblazer", "Complete your first mission."),
    RISING_HACKER("Rising Hacker", "Reach level 5."),
    FIRST_BLOOD("Boss Slayer", "Defeat your first boss."),
    FULLY_LOADED("Fully Loaded", "Fill all five equipment slots at once."),
    FIELD_PHARMACIST("Field Pharmacist", "Use 25 consumables."),
    FIRST_DUEL_WON("Duelist", "Win your first puzzle duel."),
    HOARDER("Hoarder", "Own every item in the catalogue."),
    LEGEND("Legend", "Reach level 50."),
    PODIUM_FINISH("Podium Finisher", "Finish in a weekly tournament's top three."),
    CIRCUIT_CHAMPION("Circuit Champion", "Win a weekly tournament season."),
    THREE_TIME_CHAMPION("Three-Time Champion", "Win three weekly tournament seasons."),
    SEASON_MVP("Season MVP", "Win a tournament season by double the runner-up's points."),
    LADDER_COMPLETE("Ladder Lord", "Defeat all nine bosses."),
    PRESTIGE_MASTER("Prestige Master", "Complete a mission at prestige tier 3."),
    TRIPLE_PRESTIGE("Triple Crown", "Defeat a boss at prestige tier 3."),
    GRAND_TOUR("Grand Tourer", "Complete every mission at prestige tier 3."),
    PRESTIGE_CONQUEROR("Prestige Conqueror", "Defeat all nine bosses at prestige tier 3."),
    MEMORY_SOLVED("Memory Palace", "Solve 10 memory puzzles."),
    BINARY_SOLVED("Bitwise", "Solve 10 binary puzzles."),
    PERFECT_PRESTIGE_DAY("Perfect Day", "Complete every objective at prestige tier 3 in a single day."),
    COORDS_SOLVED("Pathfinder", "Solve 10 coordinate puzzles."),
    PERFECT_PRESTIGE_WEEK("Perfect Week", "Complete every objective at prestige tier 3 on seven different days."),
    GRID_SOLVED("Trailblazer", "Solve 10 grid puzzles."),
    PERFECT_PRESTIGE_MONTH("Perfect Month", "Complete every objective at prestige tier 3 on thirty different days."),
    ROMAN_SOLVED("Senator", "Solve 10 roman numeral puzzles."),
    PERFECT_PRESTIGE_YEAR("Perfect Year", "Complete every objective at prestige tier 3 on 365 different days."),
    CLOCK_SOLVED("Timekeeper", "Solve 10 clock puzzles."),
    EQUATION_SOLVED("Algebraist", "Solve 10 equation puzzles."),
    FRACTION_SOLVED("Numerator", "Solve 10 fraction puzzles."),
    PRIME_SOLVED("Prime", "Solve 10 prime puzzles."),
    PERCENTAGE_SOLVED("Discounter", "Solve 10 percentage puzzles."),
    GCDLCM_SOLVED("Common Ground", "Solve 10 gcd/lcm puzzles."),
    TEMPERATURE_SOLVED("Forecaster", "Solve 10 temperature puzzles."),
    LENGTH_SOLVED("Surveyor", "Solve 10 length puzzles."),
    WEIGHT_SOLVED("Heavyweight", "Solve 10 weight puzzles."),
    POWERS_SOLVED("Exponential", "Solve 10 power puzzles."),
    SPEED_SOLVED("Velocity", "Solve 10 speed puzzles."),
    COMBINATORICS_SOLVED("Combinatorialist", "Solve 10 combinatorics puzzles."),
    AREA_SOLVED("Geometer", "Solve 10 area puzzles."),
    VOLUME_SOLVED("Gauger", "Solve 10 volume puzzles."),
    DURATION_SOLVED("Chronologist", "Solve 10 duration puzzles."),
    ROUNDING_SOLVED("Estimator", "Solve 10 rounding puzzles."),
    ROOTS_SOLVED("Radical", "Solve 10 root puzzles."),
    LOGARITHMS_SOLVED("Decibel", "Solve 10 logarithm puzzles."),
    STATISTICS_SOLVED("Statistician", "Solve 10 statistics puzzles."),
    FACTORIAL_SOLVED("Factorial", "Solve 10 factorial puzzles."),
    ANGLES_SOLVED("Cartographer", "Solve 10 angle puzzles."),
    A1Z26_SOLVED("Decoder", "Solve 10 a1z26 puzzles."),
    ZONE_SOLVED("Globetrotter", "Solve 10 time-zone puzzles."),
    FUNCTIONS_SOLVED("Evaluator", "Solve 10 function puzzles."),
    DISTANCE_SOLVED("Measurer", "Solve 10 distance puzzles."),
    ALL_FAMILIES("Completionist", "Solve a puzzle in every family."),
    PROBABILITY_SOLVED("Bookmaker", "Solve 10 probability puzzles."),
    ALL_BOSSES("Vanquisher", "Defeat every boss."),
    VIETA_SOLVED("Symmetric", "Solve 10 vieta puzzles."),
    HEX_SOLVED("Hexadecimal", "Solve 10 hex puzzles."),
    FIBONACCI_SOLVED("Spiral", "Solve 10 fibonacci puzzles."),
    MARATHON("Marathoner", "Solve 1,000 puzzles."),
    SLOPE_SOLVED("Gradient", "Solve 10 slope puzzles."),
    EVERY_MISSION("Finisher", "Complete every mission."),
    MATRIX_SOLVED("Invertible", "Solve 10 matrix puzzles."),
    COMPLEX_SOLVED("Imaginary", "Solve 10 complex puzzles."),
    VECTORS_SOLVED("Resultant", "Solve 10 vector puzzles."),
    SETS_SOLVED("Intersection", "Solve 10 sets puzzles."),
    WORK_SOLVED("Workhorse", "Solve 10 work puzzles."),
    RATIOS_SOLVED("Proportional", "Solve 10 ratio puzzles."),
    INTEREST_SOLVED("Creditor", "Solve 10 interest puzzles."),
    GRAPH_SOLVED("Connected", "Solve 10 graph puzzles."),
    INEQUALITIES_SOLVED("Threshold", "Solve 10 inequality puzzles.");

    private final String displayName;
    private final String description;

    PlayerTitle(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    /**
     * The granting row's code family (the enum constant name): an
     * achievement code for the Phase 16 titles, a tournament finish for
     * the Phase 19 ones.
     */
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
