package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.GcdLcmPuzzleProvider;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GcdLcmPuzzleProviderTest {

    private static final Pattern CALL = Pattern.compile("(gcd|lcm)\\((\\d+(?:, \\d+)*)\\)");

    private final GcdLcmPuzzleProvider provider = new GcdLcmPuzzleProvider();

    private static int gcd(int a, int b) {
        while (b != 0) {
            int remainder = a % b;
            a = b;
            b = remainder;
        }
        return a;
    }

    /** The test's own evaluation of the shown call. */
    private static int evaluate(String token) {
        Matcher matcher = CALL.matcher(token);
        assertThat(matcher.matches()).as("token shape: " + token).isTrue();
        String[] parts = matcher.group(2).split(", ");
        int result = matcher.group(1).equals("gcd") ? 0 : 1;
        for (String part : parts) {
            int value = Integer.parseInt(part);
            result = matcher.group(1).equals("gcd")
                    ? gcd(result, value)
                    : result / gcd(result, value) * value;
        }
        return result;
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 60606L))
                    .isEqualTo(provider.create(difficulty, 60606L));
        }
    }

    @Test
    @DisplayName("answers are the true gcd/lcm of the shown numbers, with the right arity")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                String token = challenge.sequence().get(0);

                Matcher matcher = CALL.matcher(token);
                assertThat(matcher.matches()).as(where).isTrue();
                boolean isGcd = matcher.group(1).equals("gcd");
                int arity = matcher.group(2).split(", ").length;
                switch (difficulty) {
                    case EASY -> assertThat(isGcd && arity == 2).as(where).isTrue();
                    case MEDIUM -> assertThat(!isGcd && arity == 2).as(where).isTrue();
                    case HARD -> assertThat(isGcd && arity == 3).as(where).isTrue();
                    case ELITE -> {
                        assertThat(!isGcd && arity == 2).as(where).isTrue();
                        assertThat(Integer.parseInt(challenge.expectedAnswer()))
                                .as(where).isLessThanOrEqualTo(240);
                    }
                }

                assertThat(Integer.parseInt(challenge.expectedAnswer()))
                        .as(where).isEqualTo(evaluate(token));
                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
