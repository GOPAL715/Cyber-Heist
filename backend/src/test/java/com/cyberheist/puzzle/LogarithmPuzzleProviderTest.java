package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.LogarithmPuzzleProvider;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LogarithmPuzzleProviderTest {

    private static final Pattern CALL = Pattern.compile("log(\\d+)\\((\\d+)\\)");

    private final LogarithmPuzzleProvider provider = new LogarithmPuzzleProvider();

    /** The test's own exponent search: the power that reproduces the shown value. */
    private static int expectedExponent(String token) {
        Matcher matcher = CALL.matcher(token);
        assertThat(matcher.matches()).as("token shape: " + token).isTrue();
        long base = Long.parseLong(matcher.group(1));
        long value = Long.parseLong(matcher.group(2));
        long power = 1;
        for (int exponent = 0; ; exponent++) {
            if (power == value) {
                return exponent;
            }
            power *= base;
        }
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 909090L))
                    .isEqualTo(provider.create(difficulty, 909090L));
        }
    }

    @Test
    @DisplayName("answers are the true exponents of the shown values")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                assertThat(Integer.parseInt(challenge.expectedAnswer()))
                        .as(where)
                        .isEqualTo(expectedExponent(challenge.sequence().get(0)));

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
