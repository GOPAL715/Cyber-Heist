package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Statistics puzzles (Phase 64): summarize the list.
 *
 * <p>EASY asks for the mean, built divisible by construction so the
 * answer is a whole number; MEDIUM asks for the median of an odd
 * count; HARD hides a mode among singletons, shuffled so position
 * gives nothing away; ELITE asks for the range across a wider lift
 * of readings. Lists are drawn from the seed in the shown order and
 * answers re-derived by the same arithmetic on submission like
 * every family; distractors are neighbouring integers.
 */
@Component
public class StatisticsPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible slip lands on. */
    private static final int[] DELTAS = {-10, -2, -1, 1, 2, 10};

    @Override
    public PuzzleType type() {
        return PuzzleType.STATISTICS;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> mean(random);
            case MEDIUM -> median(random);
            case HARD -> mode(random);
            case ELITE -> range(random);
        };
    }

    private PuzzleChallenge mean(Random random) {
        List<Integer> numbers;
        int answer;
        do {
            int count = 4 + random.nextInt(3);
            numbers = new ArrayList<>();
            int sum = 0;
            for (int i = 0; i < count; i++) {
                int value = 5 + random.nextInt(36);
                numbers.add(value);
                sum += value;
            }
            int adjustment = (count - sum % count) % count;
            int last = numbers.get(count - 1) + adjustment;
            if (last > 40) {
                continue;
            }
            numbers.set(count - 1, last);
            answer = (sum + adjustment) / count;
            break;
        } while (true);
        return challenge(random, "Mean", "What is the mean of the numbers?", numbers, answer);
    }

    private PuzzleChallenge median(Random random) {
        int count = random.nextBoolean() ? 5 : 7;
        List<Integer> numbers = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            numbers.add(1 + random.nextInt(60));
        }
        List<Integer> sorted = new ArrayList<>(numbers);
        Collections.sort(sorted);
        return challenge(random, "Median", "What is the median of the numbers?", numbers, sorted.get(count / 2));
    }

    private PuzzleChallenge mode(Random random) {
        int mode = 2 + random.nextInt(58);
        int repetitions = 3 + random.nextInt(2);
        int others = 3 + random.nextInt(3);
        List<Integer> numbers = new ArrayList<>();
        for (int i = 0; i < repetitions; i++) {
            numbers.add(mode);
        }
        Set<Integer> used = new HashSet<>();
        used.add(mode);
        while (others > 0) {
            int candidate = 1 + random.nextInt(60);
            if (used.add(candidate)) {
                numbers.add(candidate);
                others--;
            }
        }
        Collections.shuffle(numbers, random);
        return challenge(random, "Mode", "What is the mode of the numbers?", numbers, mode);
    }

    private PuzzleChallenge range(Random random) {
        int count = 6 + random.nextInt(3);
        List<Integer> numbers = new ArrayList<>();
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int i = 0; i < count; i++) {
            int value = 1 + random.nextInt(200);
            numbers.add(value);
            min = Math.min(min, value);
            max = Math.max(max, value);
        }
        return challenge(random, "Range", "What is the range of the numbers?", numbers, max - min);
    }

    private PuzzleChallenge challenge(Random random, String title, String question, List<Integer> numbers, int answerValue) {
        String answer = Integer.toString(answerValue);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = answerValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate < 1 ? null : Integer.toString(candidate);
        });
        List<String> tokens = new ArrayList<>();
        for (int number : numbers) {
            tokens.add(Integer.toString(number));
        }
        tokens.add("?");
        return new PuzzleChallenge(
                PuzzleType.STATISTICS,
                title,
                question,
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
