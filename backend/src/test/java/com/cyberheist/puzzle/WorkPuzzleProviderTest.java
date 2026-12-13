package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.WorkPuzzleProvider;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorkPuzzleProviderTest {

    private static final Pattern HOURS = Pattern.compile(": (\\d+) hours?$");

    private final WorkPuzzleProvider provider = new WorkPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 1138L))
                    .isEqualTo(provider.create(difficulty, 1138L));
        }
    }

    @Test
    @DisplayName("the answer is the reciprocal of the summed rates, exactly")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;

                int expectedWorkers = difficulty == MissionDifficulty.HARD || difficulty == MissionDifficulty.ELITE ? 3 : 2;
                assertThat(challenge.sequence()).as(where).hasSize(expectedWorkers + 1);
                assertThat(challenge.sequence().get(challenge.sequence().size() - 1)).as(where).isEqualTo("?");

                List<Long> hours = new ArrayList<>();
                for (int i = 0; i < expectedWorkers; i++) {
                    Matcher matcher = HOURS.matcher(challenge.sequence().get(i));
                    assertThat(matcher.find()).as(where + " token " + i).isTrue();
                    hours.add(Long.parseLong(matcher.group(1)));
                }

                long rateNumerator = 0;
                long rateDenominator = 1;
                for (long h : hours) {
                    rateNumerator = rateNumerator * h + rateDenominator;
                    rateDenominator *= h;
                    long divisor = gcd(rateNumerator, rateDenominator);
                    rateNumerator /= divisor;
                    rateDenominator /= divisor;
                }
                String expected = format(rateDenominator, rateNumerator);
                assertThat(challenge.expectedAnswer()).as(where).isEqualTo(expected);
                if (difficulty == MissionDifficulty.EASY) {
                    assertThat(challenge.expectedAnswer()).as(where + " EASY stays whole").doesNotContain("/");
                }

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
                long[] expectedValue = value(expected);
                for (String option : challenge.options()) {
                    if (option.equals(challenge.expectedAnswer())) {
                        continue;
                    }
                    long[] optionValue = value(option);
                    assertThat(optionValue[0] * expectedValue[1])
                            .as(where + " distractor " + option + " must differ in value")
                            .isNotEqualTo(expectedValue[0] * optionValue[1]);
                }
            }
        }
    }

    private static long[] value(String text) {
        int slash = text.indexOf('/');
        if (slash < 0) {
            return new long[]{Long.parseLong(text), 1};
        }
        return new long[]{Long.parseLong(text.substring(0, slash)), Long.parseLong(text.substring(slash + 1))};
    }

    private static String format(long numerator, long denominator) {
        long divisor = gcd(numerator, denominator);
        long n = numerator / divisor;
        long d = denominator / divisor;
        return d == 1 ? Long.toString(n) : n + "/" + d;
    }

    private static long gcd(long a, long b) {
        while (b != 0) {
            long remainder = a % b;
            a = b;
            b = remainder;
        }
        return a;
    }
}
