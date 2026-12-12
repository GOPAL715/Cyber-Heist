package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Time-zone puzzles (Phase 69): the same instant, elsewhere.
 *
 * <p>EASY converts UTC eastward by whole hours, MEDIUM westward -
 * the previous-day rollover is the lesson - HARD crosses the
 * half-hour zones where minutes stop being decorative, and ELITE
 * hops zone to zone through UTC, two offsets in one question.
 * Times are 24-hour HH:MM and wrap modulo the day; answers are
 * re-derived from the seed on submission like every family, with
 * neighbouring-hour distractors.
 */
@Component
public class ZonePuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;
    private static final int MINUTES_PER_DAY = 24 * 60;

    /** Whole-hour offsets east of UTC for EASY. */
    private static final int[] EAST_OFFSETS = {60, 180, 300, 480};

    /** Whole-hour offsets west of UTC for MEDIUM. */
    private static final int[] WEST_OFFSETS = {-180, -240, -300, -480, -660};

    /** Half- and quarter-hour offsets for HARD, in minutes. */
    private static final int[] FRACTIONAL_OFFSETS = {330, 570, -210, 345, -570};

    /** Zone pool for the ELITE two-hop conversion, in minutes. */
    private static final int[] ZONE_POOL = {-660, -480, -300, 0, 60, 180, 330, 540, 720};

    /** Minute offsets a plausible misreading lands on. */
    private static final int[] DELTAS = {-120, -60, 60, 120};

    @Override
    public PuzzleType type() {
        return PuzzleType.ZONE;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();
        int start = random.nextInt(MINUTES_PER_DAY);
        return switch (difficulty) {
            case EASY -> convert(random, start, 0, EAST_OFFSETS[random.nextInt(EAST_OFFSETS.length)]);
            case MEDIUM -> convert(random, start, 0, WEST_OFFSETS[random.nextInt(WEST_OFFSETS.length)]);
            case HARD -> convert(random, start, 0, FRACTIONAL_OFFSETS[random.nextInt(FRACTIONAL_OFFSETS.length)]);
            case ELITE -> {
                int from;
                do {
                    from = ZONE_POOL[random.nextInt(ZONE_POOL.length)];
                } while (from == 0);
                int to;
                do {
                    to = ZONE_POOL[random.nextInt(ZONE_POOL.length)];
                } while (to == from);
                yield convert(random, start, from, to);
            }
        };
    }

    private PuzzleChallenge convert(Random random, int start, int fromOffset, int toOffset) {
        int answerMinutes = Math.floorMod(start - fromOffset + toOffset, MINUTES_PER_DAY);
        String answer = formatClock(answerMinutes);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int delta = DELTAS[random.nextInt(DELTAS.length)];
            return formatClock(Math.floorMod(answerMinutes + delta, MINUTES_PER_DAY));
        });
        List<String> tokens = fromOffset == 0
                ? List.of(formatClock(start), offsetLabel(toOffset), "?")
                : List.of(formatClock(start), offsetLabel(fromOffset), offsetLabel(toOffset), "?");
        return new PuzzleChallenge(
                PuzzleType.ZONE,
                fromOffset == 0 ? "UTC to local time" : "Zone to zone",
                "Convert the time to the zone shown (24-hour).",
                tokens,
                options,
                answer);
    }

    private static String formatClock(int minutesOfDay) {
        return String.format("%02d:%02d", minutesOfDay / 60, minutesOfDay % 60);
    }

    /** Offset label: "UTC", "UTC+5", "UTC-3:30", "UTC+5:45". */
    private static String offsetLabel(int offsetMinutes) {
        if (offsetMinutes == 0) {
            return "UTC";
        }
        int absolute = Math.abs(offsetMinutes);
        String sign = offsetMinutes > 0 ? "+" : "-";
        int hours = absolute / 60;
        int minutes = absolute % 60;
        return minutes == 0
                ? "UTC" + sign + hours
                : "UTC" + sign + hours + ":" + String.format("%02d", minutes);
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
