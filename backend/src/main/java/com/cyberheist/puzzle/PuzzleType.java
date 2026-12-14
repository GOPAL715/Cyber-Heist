package com.cyberheist.puzzle;

/**
 * The kinds of challenge the puzzle engine can produce.
 *
 * <p>Each constant has exactly one {@link PuzzleProvider} implementation. The
 * enum is stored on {@code puzzle_attempts.puzzle_type} and on
 * {@code missions.puzzle_type}, so a mission decides which challenge the
 * player will face without any client involvement.
 *
 * <p>Adding a type means adding a constant <em>and</em> a provider; nothing in
 * {@code MissionService} changes.
 */
public enum PuzzleType {
    CIPHER,
    SEQUENCE,
    PATTERN,
    LOGIC,
    TIMED,
    ANAGRAM,
    ARITHMETIC,
    MEMORY,
    BINARY,
    COORDS,
    GRID,
    ROMAN,
    CLOCK,
    EQUATION,
    FRACTION,
    PRIME,
    PERCENTAGE,
    GCDLCM,
    TEMPERATURE,
    LENGTH,
    WEIGHT,
    POWERS,
    SPEED,
    COMBINATORICS,
    AREA,
    VOLUME,
    DURATION,
    ROUNDING,
    ROOTS,
    LOGARITHMS,
    STATISTICS,
    FACTORIAL,
    ANGLES,
    A1Z26,
    ZONE,
    FUNCTIONS,
    DISTANCE,
    PROBABILITY,
    VIETA,
    HEX,
    FIBONACCI,
    SLOPE,
    MATRIX,
    COMPLEX,
    VECTORS,
    SETS,
    WORK,
    RATIOS,
    INTEREST,
    GRAPH,
    INEQUALITIES;

    /**
     * Short label used in player-facing messages.
     *
     * <p>Kept here rather than in the DTO so that the wording of a puzzle type
     * cannot drift between the API and the client.
     */
    public String label() {
        return switch (this) {
            case CIPHER -> "Cipher";
            case SEQUENCE -> "Sequence";
            case PATTERN -> "Pattern";
            case LOGIC -> "Logic";
            case TIMED -> "Timed";
            case ANAGRAM -> "Anagram";
            case ARITHMETIC -> "Arithmetic";
            case MEMORY -> "Memory";
            case BINARY -> "Binary";
            case COORDS -> "Coordinates";
            case GRID -> "Grid";
            case ROMAN -> "Roman";
            case CLOCK -> "Clock";
            case EQUATION -> "Equation";
            case FRACTION -> "Fraction";
            case PRIME -> "Prime";
            case PERCENTAGE -> "Percentage";
            case GCDLCM -> "GCD/LCM";
            case TEMPERATURE -> "Temperature";
            case LENGTH -> "Length";
            case WEIGHT -> "Weight";
            case POWERS -> "Powers";
            case SPEED -> "Speed";
            case COMBINATORICS -> "Combinatorics";
            case AREA -> "Area";
            case VOLUME -> "Volume";
            case DURATION -> "Duration";
            case ROUNDING -> "Rounding";
            case ROOTS -> "Roots";
            case LOGARITHMS -> "Logarithms";
            case STATISTICS -> "Statistics";
            case FACTORIAL -> "Factorial";
            case ANGLES -> "Angles";
            case A1Z26 -> "A1Z26";
            case ZONE -> "Time zones";
            case FUNCTIONS -> "Functions";
            case DISTANCE -> "Distance";
            case PROBABILITY -> "Probability";
            case VIETA -> "Vieta";
            case HEX -> "Hex";
            case FIBONACCI -> "Fibonacci";
            case SLOPE -> "Slope";
            case MATRIX -> "Matrix";
            case COMPLEX -> "Complex numbers";
            case VECTORS -> "Vectors";
            case SETS -> "Sets";
            case WORK -> "Work";
            case RATIOS -> "Ratios";
            case INTEREST -> "Interest";
            case GRAPH -> "Graphs";
            case INEQUALITIES -> "Inequalities";
        };
    }
}