package com.cyberheist.achievement;

/**
 * The counters an achievement can be measured against.
 *
 * <p>This is a closed set, and that is the point of it. An achievement row names
 * one of these constants and an integer target; there is no expression, no
 * formula and no field that a database string could be interpreted as code. Adding
 * a new kind of milestone means adding a constant here, a case in
 * {@code PlayerStatsService} that can actually produce the number, and a row in the
 * catalogue - never a value the database evaluates.
 *
 * <p>Several of these are satisfied by more than one table. {@code BOSSES_DEFEATED},
 * for instance, is read from boss encounters, and {@code LOGIN_STREAK} from the
 * player's own streak row rather than from any counter.
 */
public enum AchievementRequirement {
    MISSIONS_COMPLETED,
    PUZZLES_SOLVED,
    CIPHER_SOLVED,
    LOGIC_SOLVED,
    PATTERN_SOLVED,
    SEQUENCE_SOLVED,
    TIMED_SOLVED,
    PLAYER_LEVEL,
    COINS_EARNED,
    ITEMS_OWNED,
    ITEMS_EQUIPPED,
    SKILLS_UNLOCKED,
    SKILL_LEVEL,
    BOSSES_DEFEATED,
    DAILY_CHALLENGES_COMPLETED,
    LOGIN_STREAK,
    CONSUMABLES_USED,
    DUELS_WON,
    /** Distinct bosses ever defeated (Phase 30): repeats on one boss count once. */
    DISTINCT_BOSSES_DEFEATED,
    /** Highest prestige tier completed on any mission (Phase 32). */
    HIGHEST_PRESTIGE_MISSION_TIER,
    /** Highest prestige tier at which any boss was defeated (Phase 32). */
    HIGHEST_PRESTIGE_BOSS_TIER,
    /** Missions completed at prestige tier 3 (Phase 34 ultra-capstone). */
    PRESTIGE3_MISSIONS_COMPLETED,
    /** Distinct bosses defeated at prestige tier 3 (Phase 34 ultra-capstone). */
    PRESTIGE3_BOSSES_DEFEATED,
    /** Memory puzzles solved on missions (Phase 35). */
    MEMORY_SOLVED,
    /** Binary conversion puzzles solved on missions (Phase 38). */
    BINARY_SOLVED,
    /** Days with every objective completed at prestige tier 3 (Phase 39). */
    PERFECT_PRESTIGE_DAYS,
    /** Coordinate puzzles solved on missions (Phase 40). */
    COORDS_SOLVED,
    /** Distinct perfect prestige days (Phase 41): the same count as PERFECT_PRESTIGE_DAYS, threshold seven. */
    PERFECT_PRESTIGE_WEEKS,
    /** Grid puzzles solved on missions (Phase 42). */
    GRID_SOLVED,
    /** Distinct perfect prestige days (Phase 43): the same count as PERFECT_PRESTIGE_DAYS, threshold thirty. */
    PERFECT_PRESTIGE_MONTHS,
    /** Roman numeral puzzles solved on missions (Phase 44). */
    ROMAN_SOLVED,
    /** Distinct perfect prestige days (Phase 45): the same count as PERFECT_PRESTIGE_DAYS, threshold 365. */
    PERFECT_PRESTIGE_YEARS,
    /** Clock puzzles solved on missions (Phase 46). */
    CLOCK_SOLVED,
    /** Equation puzzles solved on missions (Phase 47). */
    EQUATION_SOLVED,
    /** Fraction puzzles solved on missions (Phase 48). */
    FRACTION_SOLVED,
    /** Prime puzzles solved on missions (Phase 49). */
    PRIME_SOLVED,
    /** Percentage puzzles solved on missions (Phase 50). */
    PERCENTAGE_SOLVED,
    /** GCD/LCM puzzles solved on missions (Phase 51). */
    GCDLCM_SOLVED,
    /** Temperature puzzles solved on missions (Phase 52). */
    TEMPERATURE_SOLVED,
    /** Length puzzles solved on missions (Phase 53). */
    LENGTH_SOLVED,
    /** Weight puzzles solved on missions (Phase 54). */
    WEIGHT_SOLVED,
    /** Power puzzles solved on missions (Phase 55). */
    POWERS_SOLVED,
    /** Speed puzzles solved on missions (Phase 56). */
    SPEED_SOLVED,
    /** Combinatorics puzzles solved on missions (Phase 57). */
    COMBINATORICS_SOLVED,
    /** Area puzzles solved on missions (Phase 58). */
    AREA_SOLVED,
    /** Volume puzzles solved on missions (Phase 59). */
    VOLUME_SOLVED,
    /** Duration puzzles solved on missions (Phase 60). */
    DURATION_SOLVED,
    /** Rounding puzzles solved on missions (Phase 61). */
    ROUNDING_SOLVED,
    /** Root puzzles solved on missions (Phase 62). */
    ROOTS_SOLVED,
    /** Logarithm puzzles solved on missions (Phase 63). */
    LOGARITHMS_SOLVED,
    /** Statistics puzzles solved on missions (Phase 64). */
    STATISTICS_SOLVED,
    /** Factorial puzzles solved on missions (Phase 65). */
    FACTORIAL_SOLVED,
    /** Angle puzzles solved on missions (Phase 67). */
    ANGLES_SOLVED,
    /** A1Z26 puzzles solved on missions (Phase 68). */
    A1Z26_SOLVED,
    /** Time-zone puzzles solved on missions (Phase 69). */
    ZONE_SOLVED,
    /** Function puzzles solved on missions (Phase 70). */
    FUNCTIONS_SOLVED,
    /** Distance puzzles solved on missions (Phase 72). */
    DISTANCE_SOLVED,
    /** Distinct families with a solved mission puzzle (Phase 73). */
    ALL_FAMILIES_SOLVED,
    /** Probability puzzles solved on missions (Phase 76). */
    PROBABILITY_SOLVED,
    /** Vieta puzzles solved on missions (Phase 79). */
    VIETA_SOLVED,
    /** Hex puzzles solved on missions (Phase 80). */
    HEX_SOLVED,
    /** Fibonacci puzzles solved on missions (Phase 82). */
    FIBONACCI_SOLVED,
    /** Slope puzzles solved on missions (Phase 87). */
    SLOPE_SOLVED,
    /** Matrix puzzles solved on missions (Phase 95). */
    MATRIX_SOLVED,
    /** Complex number puzzles solved on missions (Phase 99). */
    COMPLEX_SOLVED,
    /** Vector puzzles solved on missions (Phase 102). */
    VECTORS_SOLVED,
    /** Set puzzles solved on missions (Phase 105). */
    SETS_SOLVED,
    /** Work-rate puzzles solved on missions (Phase 108). */
    WORK_SOLVED,
    /** Ratio puzzles solved on missions (Phase 111). */
    RATIOS_SOLVED,
    /** Interest puzzles solved on missions (Phase 114). */
    INTEREST_SOLVED,
    /** Graph puzzles solved on missions (Phase 117). */
    GRAPH_SOLVED,
    /** Inequality puzzles solved on missions (Phase 121). */
    INEQUALITIES_SOLVED
}
