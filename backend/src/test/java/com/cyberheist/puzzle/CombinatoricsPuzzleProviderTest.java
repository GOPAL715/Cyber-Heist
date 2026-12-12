package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.CombinatoricsPuzzleProvider;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CombinatoricsPuzzleProviderTest {

    private static final Pattern CALL = Pattern.compile("([PC])\\((\\d+),(\\d+)\\)");

    private final CombinatoricsPuzzleProvider provider = new CombinatoricsPuzzleProvider();

    /** The test's own falling product and factorial. */
    private static long expected(String token) {
        Matcher matcher = CALL.matcher(token);
        assertThat(matcher.matches()).as("token shape: " + token).isTrue();
        int n = Integer.parseInt(matcher.group(2));
        int r = Integer.parseInt(matcher.group(3));
        long falling = 1;
        for (int i = 0; i < r; i++) {
            falling *= (n - i);
        }
        if (matcher.group(1).equals("P")) {
            return falling;
        }
        long factorial = 1;
        for (int i = 2; i <= r; i++) {
            factorial *= i;
        }
        return falling / factorial;
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 1234321L))
                    .isEqualTo(provider.create(difficulty, 1234321L));
        }
    }

    @Test
    @DisplayName("answers are the true counts, permutations at EASY/ELITE and combinations between")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                String token = challenge.sequence().get(0);

                boolean permutations = difficulty == MissionDifficulty.EASY || difficulty == MissionDifficulty.ELITE;
                assertThat(token.startsWith(permutations ? "P(" : "C("))
                        .as(where)
                        .isTrue();
                long expected = expected(token);
                assertThat(Long.parseLong(challenge.expectedAnswer()))
                        .as(where)
                        .isEqualTo(expected);

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
            }
        }
    }
}
