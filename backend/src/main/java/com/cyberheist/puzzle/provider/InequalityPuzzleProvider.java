package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Inequality puzzles (Phase 121): solve a one-variable inequality
 * for its exact bound.
 *
 * <p>Every puzzle is built by answer: a solution bound and direction
 * are drawn first, then a coefficient (positive on EASY/MEDIUM,
 * sometimes negative from HARD up, where the symbol flips) and a
 * constant term, and the right-hand side is set so the drawn bound
 * is exactly the boundary. Answers are canonical ("x &gt; 7",
 * "x &lt;= -3") and re-derived on submission like every family;
 * distractors move the bound or flip the direction - the two
 * classic slips.
 */
@Component
public class InequalityPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    private static final String[] DIRECTIONS = {">", ">=", "<", "<="};

    /** Bound nudges a plausible slip lands on. */
    private static final int[] DELTAS = {-5, -2, -1, 1, 2, 5};

    @Override
    public PuzzleType type() {
        return PuzzleType.INEQUALITIES;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();

        int maxCoefficient;
        int maxBound;
        int maxConstant;
        boolean allowNegativeCoefficient;
        switch (difficulty) {
            case EASY -> {
                maxCoefficient = 5;
                maxBound = 10;
                maxConstant = 10;
                allowNegativeCoefficient = false;
            }
            case MEDIUM -> {
                maxCoefficient = 9;
                maxBound = 20;
                maxConstant = 20;
                allowNegativeCoefficient = false;
            }
            case HARD -> {
                maxCoefficient = 9;
                maxBound = 20;
                maxConstant = 20;
                allowNegativeCoefficient = true;
            }
            case ELITE -> {
                maxCoefficient = 15;
                maxBound = 30;
                maxConstant = 30;
                allowNegativeCoefficient = true;
            }
            default -> throw new IllegalStateException("Unknown difficulty " + difficulty);
        }

        String answerDirection = DIRECTIONS[random.nextInt(DIRECTIONS.length)];
        int bound = random.nextInt(2 * maxBound + 1) - maxBound;
        int magnitude = 2 + random.nextInt(maxCoefficient - 1);
        int coefficient = allowNegativeCoefficient && random.nextBoolean() ? -magnitude : magnitude;
        int constant = random.nextInt(2 * maxConstant + 1) - maxConstant;

        String symbol = coefficient > 0 ? answerDirection : flip(answerDirection);
        int rhs = coefficient * bound + constant;
        String leftHandSide = coefficient + "x" + signedTerm(constant);
        String inequality = leftHandSide + " " + symbol + " " + rhs;
        String answer = "x " + answerDirection + " " + bound;

        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            if (random.nextBoolean()) {
                int candidateBound = bound + DELTAS[random.nextInt(DELTAS.length)];
                return "x " + answerDirection + " " + candidateBound;
            }
            return "x " + flip(answerDirection) + " " + bound;
        });

        return new PuzzleChallenge(
                PuzzleType.INEQUALITIES,
                "Solve the inequality",
                "Solve for x.",
                List.of(inequality, "?"),
                options,
                answer);
    }

    private static String signedTerm(int constant) {
        if (constant > 0) {
            return " + " + constant;
        }
        if (constant < 0) {
            return " - " + (-constant);
        }
        return "";
    }

    private static String flip(String direction) {
        return switch (direction) {
            case ">" -> "<";
            case ">=" -> "<=";
            case "<" -> ">";
            default -> ">=";
        };
    }

    @Override
    public int timeLimitSeconds(MissionDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 120;
            case MEDIUM -> 150;
            case HARD -> 180;
            case ELITE -> 210;
        };
    }
}
