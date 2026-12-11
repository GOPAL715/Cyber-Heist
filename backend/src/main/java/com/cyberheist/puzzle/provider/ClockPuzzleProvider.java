package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Clock puzzles (Phase 46): arithmetic on a 24-hour clock.
 *
 * <p>EASY adds a short duration (five-minute steps, same day), MEDIUM
 * subtracts one, HARD asks how long elapsed between two same-day
 * times, and ELITE runs the elapsed question across midnight - where
 * the second time reads earlier than the first and the answer only
 * makes sense once the day rolls over. Times are always rendered
 * zero-padded {@code HH:MM}; durations as {@code H:MM}. The answer is
 * recomputed from the seeded start and duration on submission, never
 * stored. Distractors are the neighbouring readings a hurried glance
 * produces: ten minutes off, an hour off, the wrong side of midnight.
 */
@Component
public class ClockPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;
    private static final int MINUTES_PER_DAY = 24 * 60;

    /** Minute offsets a plausible misreading lands on. */
    private static final int[] TIME_DELTAS = {-60, -10, -5, 5, 10, 60};

    /** Minute offsets for elapsed-time distractors. */
    private static final int[] DURATION_DELTAS = {-60, -30, -10, 10, 30, 60};

    @Override
    public PuzzleType type() {
        return PuzzleType.CLOCK;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        return switch (difficulty) {
            case EASY -> add(random);
            case MEDIUM -> subtract(random);
            case HARD -> elapsed(random, false);
            case ELITE -> elapsed(random, true);
        };
    }

    private PuzzleChallenge add(Random random) {
        int start = random.nextInt(22) * 60 + random.nextInt(12) * 5;
        int duration = (2 + random.nextInt(10)) * 5;
        int answerMinutes = start + duration;
        String answer = formatClock(answerMinutes);
        List<String> options = timeOptions(random, answer, answerMinutes);
        return new PuzzleChallenge(
                PuzzleType.CLOCK,
                "Time added",
                "What is the later clock time (24-hour)?",
                List.of(formatClock(start), "+" + duration + "m", "?"),
                options,
                answer);
    }

    private PuzzleChallenge subtract(Random random) {
        int duration = 15 + random.nextInt(106);
        int start = duration + random.nextInt(MINUTES_PER_DAY - 2 * duration);
        int end = start + duration;
        String answer = formatClock(start);
        List<String> options = timeOptions(random, answer, start);
        return new PuzzleChallenge(
                PuzzleType.CLOCK,
                "Time subtracted",
                "When did the timer start (24-hour)?",
                List.of(formatClock(end), "-" + duration + "m", "?"),
                options,
                answer);
    }

    private PuzzleChallenge elapsed(Random random, boolean acrossMidnight) {
        int start;
        int duration;
        int end;
        if (acrossMidnight) {
            start = 20 * 60 + random.nextInt(4 * 60);
            // At least long enough to reach the rollover, so the second
            // time always reads earlier than the first.
            int minimumToCross = Math.max(MINUTES_PER_DAY - start, 30);
            duration = minimumToCross + random.nextInt(271);
            end = (start + duration) % MINUTES_PER_DAY;
        } else {
            start = random.nextInt(1100);
            duration = 20 + random.nextInt(241);
            end = start + duration;
        }
        String answer = formatDuration(duration);
        final int trueDuration = duration;
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int delta = DURATION_DELTAS[random.nextInt(DURATION_DELTAS.length)];
            int candidate = trueDuration + delta;
            return candidate <= 0 ? null : formatDuration(candidate);
        });
        return new PuzzleChallenge(
                PuzzleType.CLOCK,
                "Time elapsed",
                "How long (hours:minutes) between the two clock times? If the second time is earlier, it falls on the next day.",
                List.of(formatClock(start), formatClock(end), "?"),
                options,
                answer);
    }

    private List<String> timeOptions(Random random, String answer, int answerMinutes) {
        return PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int delta = TIME_DELTAS[random.nextInt(TIME_DELTAS.length)];
            int candidate = (answerMinutes + delta + MINUTES_PER_DAY) % MINUTES_PER_DAY;
            return formatClock(candidate);
        });
    }

    private static String formatClock(int minutesOfDay) {
        return String.format("%02d:%02d", minutesOfDay / 60, minutesOfDay % 60);
    }

    private static String formatDuration(int minutes) {
        return (minutes / 60) + ":" + String.format("%02d", minutes % 60);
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
