package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Fibonacci puzzles (Phase 82): each term the sum of the last two.
 *
 * <p>The shown sequence is a generalized Fibonacci recurrence - any
 * two seeds, not just 1, 1 - and the player continues it one step.
 * EASY shows four terms from small seeds, MEDIUM five, HARD six
 * from seeds up to 99, and ELITE seven from seeds in the hundreds,
 * where the terms reach five figures and a guessed pattern stops
 * working. Next terms are built by exact addition from the seed
 * and re-derived on submission like every family; distractors are
 * neighbouring integers.
 */
@Component
public class FibonacciPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible slip lands on. */
    private static final int[] DELTAS = {-100, -10, -2, -1, 1, 2, 10, 100};

    @Override
    public PuzzleType type() {
        return PuzzleType.FIBONACCI;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        int seedMax;
        int shown;
        switch (difficulty) {
            case EASY -> {
                seedMax = 9;
                shown = 4;
            }
            case MEDIUM -> {
                seedMax = 50;
                shown = 5;
            }
            case HARD -> {
                seedMax = 99;
                shown = 6;
            }
            case ELITE -> {
                seedMax = 500;
                shown = 7;
            }
            default -> throw new IllegalStateException("Unknown difficulty " + difficulty);
        }

        List<Long> terms = new ArrayList<>();
        terms.add((long) (1 + random.nextInt(seedMax)));
        terms.add((long) (1 + random.nextInt(seedMax)));
        while (terms.size() < shown + 1) {
            int size = terms.size();
            terms.add(terms.get(size - 1) + terms.get(size - 2));
        }

        long answerValue = terms.get(shown);
        String answer = Long.toString(answerValue);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            long candidate = answerValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate <= 0 ? null : Long.toString(candidate);
        });

        List<String> tokens = new ArrayList<>();
        for (int i = 0; i < shown; i++) {
            tokens.add(Long.toString(terms.get(i)));
        }
        tokens.add("?");

        return new PuzzleChallenge(
                PuzzleType.FIBONACCI,
                "Fibonacci sequence",
                "Each term is the sum of the previous two. What comes next?",
                tokens,
                options,
                answer);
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
