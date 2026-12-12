package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Prime puzzles (Phase 49): neighbours and impostors.
 *
 * <p>EASY asks for the next prime after the shown number, MEDIUM for
 * the largest prime strictly below it - the direction of the search
 * is the difficulty. HARD and ELITE show four numbers with exactly
 * one prime among them; ELITE's impostors run to three digits, where
 * trial division by eye stops being a sane strategy. Primality is
 * trial division, recomputed from the seed on submission like every
 * family; distractors for the neighbour modes are neighbouring
 * integers, which may themselves be prime - only one of them is the
 * next (or previous) one after the shown number.
 */
@Component
public class PrimePuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets from the true neighbour a plausible misread lands on. */
    private static final int[] DELTAS = {-10, -2, -1, 1, 2, 10};

    @Override
    public PuzzleType type() {
        return PuzzleType.PRIME;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        return switch (difficulty) {
            case EASY -> neighbour(random, true);
            case MEDIUM -> neighbour(random, false);
            case HARD -> spotThePrime(random, 20, 99);
            case ELITE -> spotThePrime(random, 200, 900);
        };
    }

    private PuzzleChallenge neighbour(Random random, boolean next) {
        int shown = next ? 5 + random.nextInt(46) : 30 + random.nextInt(91);
        int answerValue = next ? nextPrime(shown) : previousPrime(shown);
        String answer = Integer.toString(answerValue);
        final int trueValue = answerValue;
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int delta = DELTAS[random.nextInt(DELTAS.length)];
            int candidate = trueValue + delta;
            return candidate < 2 ? null : Integer.toString(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.PRIME,
                next ? "Next prime" : "Previous prime",
                next
                        ? "What is the next prime after " + shown + "?"
                        : "What is the largest prime strictly below " + shown + "?",
                List.of(Integer.toString(shown), "?"),
                options,
                answer);
    }

    private PuzzleChallenge spotThePrime(Random random, int min, int max) {
        int range = max - min + 1;
        int prime;
        do {
            prime = min + random.nextInt(range);
        } while (!isPrime(prime));

        List<Integer> numbers = new ArrayList<>();
        numbers.add(prime);
        while (numbers.size() < OPTION_COUNT) {
            int candidate = min + random.nextInt(range);
            if (!isPrime(candidate) && !numbers.contains(candidate)) {
                numbers.add(candidate);
            }
        }

        List<String> tokens = new ArrayList<>(numbers.stream().map(number -> Integer.toString(number)).toList());
        Collections.shuffle(tokens, random);
        List<String> options = new ArrayList<>(tokens);
        Collections.shuffle(options, random);

        return new PuzzleChallenge(
                PuzzleType.PRIME,
                "Spot the prime",
                "Which of these numbers is prime?",
                tokens,
                options,
                Integer.toString(prime));
    }

    private static boolean isPrime(int value) {
        if (value < 2) {
            return false;
        }
        for (int divisor = 2; divisor * divisor <= value; divisor++) {
            if (value % divisor == 0) {
                return false;
            }
        }
        return true;
    }

    private static int nextPrime(int value) {
        int candidate = value + 1;
        while (!isPrime(candidate)) {
            candidate++;
        }
        return candidate;
    }

    private static int previousPrime(int value) {
        int candidate = value - 1;
        while (!isPrime(candidate)) {
            candidate--;
        }
        return candidate;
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
