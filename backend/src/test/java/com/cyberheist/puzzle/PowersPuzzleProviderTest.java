package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.PowersPuzzleProvider;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowersPuzzleProviderTest {

    private static final Pattern QUESTION = Pattern.compile("^(\\d+) to the power of what equals (\\d+)\\?$");

    private final PowersPuzzleProvider provider = new PowersPuzzleProvider();

    private static long power(int base, int exponent) {
        long result = 1;
        for (int i = 0; i < exponent; i++) {
            result *= base;
        }
        return result;
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 121212L))
                    .isEqualTo(provider.create(difficulty, 121212L));
        }
    }

    @Test
    @DisplayName("forward answers are the true powers; reverse answers are the true exponents")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");

                boolean forward = difficulty == MissionDifficulty.EASY || difficulty == MissionDifficulty.MEDIUM;
                if (forward) {
                    String[] parts = challenge.sequence().get(0).split("\\^");
                    int base = Integer.parseInt(parts[0]);
                    int exponent = Integer.parseInt(parts[1]);
                    assertThat(Long.parseLong(challenge.expectedAnswer()))
                            .as(where)
                            .isEqualTo(power(base, exponent));
                } else {
                    Matcher matcher = QUESTION.matcher(challenge.question());
                    assertThat(matcher.matches()).as(where + " question shape").isTrue();
                    int base = Integer.parseInt(matcher.group(1));
                    long value = Long.parseLong(matcher.group(2));
                    assertThat(Long.parseLong(challenge.sequence().get(0)))
                            .as(where).isEqualTo(value);
                    int exponent = Integer.parseInt(challenge.expectedAnswer());
                    assertThat(power(base, exponent)).as(where).isEqualTo(value);
                    if (difficulty == MissionDifficulty.HARD) {
                        assertThat(base).as(where).isEqualTo(2);
                    } else {
                        assertThat(base).as(where).isIn(3, 5);
                    }
                }

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
