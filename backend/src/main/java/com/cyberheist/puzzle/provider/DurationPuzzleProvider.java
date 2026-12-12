package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Duration puzzles (Phase 60): how long, in which unit.
 *
 * <p>EASY drops seconds to minutes and MEDIUM climbs back - exact
 * sixties both ways. HARD runs minutes up to hours in half-hour
 * steps, the conversion where a stray decimal point costs an hour,
 * and ELITE runs hours (tenths) back down to minutes across a full
 * day's range. Answers are re-derived from the seed on submission
 * like every family; distractors are neighbouring readings in the
 * asked unit.
 */
@Component
public class DurationPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets for whole-unit distractors. */
    private static final int[] DELTAS = {-100, -10, -2, -1, 1, 2, 10, 100};

    /** Offsets in tenths of an hour for the hour distractor set. */
    private static final int[] TENTH_DELTAS = {-50, -10, -1, 1, 10, 50};

    @Override
    public PuzzleType type() {
        return PuzzleType.DURATION;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        return switch (difficulty) {
            case EASY -> secondsToMinutes(random);
            case MEDIUM -> minutesToSeconds(random);
            case HARD -> minutesToHours(random);
            case ELITE -> hoursToMinutes(random);
        };
    }

    private PuzzleChallenge secondsToMinutes(Random random) {
        int minutes = 1 + random.nextInt(60);
        int seconds = minutes * 60;
        String answer = minutes + "min";
        return new PuzzleChallenge(
                PuzzleType.DURATION,
                "Seconds to minutes",
                "Convert to minutes.",
                List.of(seconds + "s", "?"),
                integerOptions(random, answer, minutes, "min"),
                answer);
    }

    private PuzzleChallenge minutesToSeconds(Random random) {
        int minutes = 1 + random.nextInt(180);
        int seconds = minutes * 60;
        String answer = seconds + "s";
        return new PuzzleChallenge(
                PuzzleType.DURATION,
                "Minutes to seconds",
                "Convert to seconds.",
                List.of(minutes + "min", "?"),
                integerOptions(random, answer, seconds, "s"),
                answer);
    }

    private PuzzleChallenge minutesToHours(Random random) {
        int halfHours = 1 + random.nextInt(24);
        int minutes = halfHours * 30;
        int tenths = halfHours * 5;
        String answer = formatTenths(tenths);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = tenths + TENTH_DELTAS[random.nextInt(TENTH_DELTAS.length)];
            return candidate <= 0 ? null : formatTenths(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.DURATION,
                "Minutes to hours",
                "Convert to hours.",
                List.of(minutes + "min", "?"),
                options,
                answer);
    }

    private PuzzleChallenge hoursToMinutes(Random random) {
        int halfHours = 1 + random.nextInt(48);
        int tenths = halfHours * 5;
        int minutes = halfHours * 30;
        String answer = minutes + "min";
        return new PuzzleChallenge(
                PuzzleType.DURATION,
                "Hours to minutes",
                "Convert to minutes.",
                List.of(formatTenths(tenths), "?"),
                integerOptions(random, answer, minutes, "min"),
                answer);
    }

    private List<String> integerOptions(Random random, String answer, int trueValue, String unit) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = trueValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate <= 0 ? null : candidate + unit;
        });
    }

    /** Formats tenths of an hour without a trailing ".0". */
    private static String formatTenths(int tenths) {
        return tenths % 10 == 0
                ? (tenths / 10) + "h"
                : (tenths / 10) + "." + (tenths % 10) + "h";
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
