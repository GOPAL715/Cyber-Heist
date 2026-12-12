package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.ProbabilityPuzzleProvider;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProbabilityPuzzleProviderTest {

    private static final Pattern SEGMENT = Pattern.compile("(\\d+)([RBG])");
    private static final Pattern ASKED = Pattern.compile("P\\((\\w+)\\)");

    private final ProbabilityPuzzleProvider provider = new ProbabilityPuzzleProvider();

    private static long gcd(long a, long b) {
        while (b != 0) {
            long remainder = a % b;
            a = b;
            b = remainder;
        }
        return a;
    }

    private static String reduced(long numerator, long denominator) {
        long divisor = gcd(numerator, denominator);
        return (numerator / divisor) + "/" + (denominator / divisor);
    }

    /** The test's own probability for the shown bag and question. */
    private static String expectedOf(MissionDifficulty difficulty, String bag, String question) {
        Map<String, Integer> counts = new HashMap<>();
        Matcher segments = SEGMENT.matcher(bag);
        while (segments.find()) {
            counts.put(segments.group(2), Integer.parseInt(segments.group(1)));
        }
        long total = counts.values().stream().mapToLong(Integer::longValue).sum();
        long red = counts.get("R");
        return switch (difficulty) {
            case EASY -> reduced(red, total);
            case MEDIUM -> {
                Matcher asked = ASKED.matcher(question);
                assertThat(asked.find()).as("question names a color: " + question).isTrue();
                long count = switch (asked.group(1)) {
                    case "red" -> counts.get("R");
                    case "blue" -> counts.get("B");
                    default -> counts.get("G");
                };
                yield reduced(count, total);
            }
            case HARD -> reduced(red * red, total * total);
            case ELITE -> reduced(red * (red - 1), total * (total - 1));
        };
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 303030L))
                    .isEqualTo(provider.create(difficulty, 303030L));
        }
    }

    @Test
    @DisplayName("answers are the exact reduced probabilities, distractors never equal in value")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                String expected = expectedOf(difficulty, challenge.sequence().get(0), challenge.question());
                assertThat(challenge.expectedAnswer()).as(where).isEqualTo(expected);

                String[] answerParts = expected.split("/");
                long answerNumerator = Long.parseLong(answerParts[0]);
                long answerDenominator = Long.parseLong(answerParts[1]);
                assertThat(gcd(answerNumerator, answerDenominator)).as(where + " must be reduced").isEqualTo(1);

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
                for (String option : challenge.options()) {
                    if (option.equals(challenge.expectedAnswer())) {
                        continue;
                    }
                    String[] parts = option.split("/");
                    long optNumerator = Long.parseLong(parts[0]);
                    long optDenominator = Long.parseLong(parts[1]);
                    assertThat(optNumerator * answerDenominator == answerNumerator * optDenominator)
                            .as(where + " distractor " + option + " must differ in value")
                            .isFalse();
                }
            }
        }
    }
}
