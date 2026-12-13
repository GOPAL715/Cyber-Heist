package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.RatioPuzzleProvider;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RatioPuzzleProviderTest {

    private static final Pattern RATIO = Pattern.compile("^(\\d+|\\?) : (\\d+|\\?)$");

    private final RatioPuzzleProvider provider = new RatioPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 161803L))
                    .isEqualTo(provider.create(difficulty, 161803L));
        }
    }

    @Test
    @DisplayName("the missing term keeps the shown ratio exactly")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;

                assertThat(challenge.sequence()).as(where).hasSize(3);
                assertThat(challenge.sequence().get(2)).as(where).isEqualTo("?");
                String[] base = clean(challenge.sequence().get(0));
                String[] scaled = clean(challenge.sequence().get(1));
                int baseFirst = Integer.parseInt(base[0]);
                int baseSecond = Integer.parseInt(base[1]);
                assertThat(gcd(baseFirst, baseSecond)).as(where + " base ratio is coprime").isEqualTo(1);

                int expected;
                if (scaled[1].equals("?")) {
                    int known = Integer.parseInt(scaled[0]);
                    assertThat(known % baseFirst).as(where + " known first term scales whole").isZero();
                    expected = baseSecond * (known / baseFirst);
                } else {
                    int known = Integer.parseInt(scaled[1]);
                    assertThat(known % baseSecond).as(where + " known second term scales whole").isZero();
                    expected = baseFirst * (known / baseSecond);
                }
                assertThat(Integer.parseInt(challenge.expectedAnswer()))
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

    private static String[] clean(String token) {
        Matcher matcher = RATIO.matcher(token);
        if (!matcher.matches()) {
            throw new AssertionError("not a ratio token: " + token);
        }
        return new String[]{matcher.group(1), matcher.group(2)};
    }

    private static int gcd(int a, int b) {
        while (b != 0) {
            int remainder = a % b;
            a = b;
            b = remainder;
        }
        return a;
    }
}
