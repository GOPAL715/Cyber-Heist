package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.InequalityPuzzleProvider;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InequalityPuzzleProviderTest {

    private static final Pattern INEQUALITY =
            Pattern.compile("^(-?\\d+)x(?: ([+-]) (\\d+))? (>=|<=|>|<) (-?\\d+)$");
    private static final Pattern SOLUTION = Pattern.compile("^x (>=|<=|>|<) (-?\\d+)$");

    private final InequalityPuzzleProvider provider = new InequalityPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 271828L))
                    .isEqualTo(provider.create(difficulty, 271828L));
        }
    }

    @Test
    @DisplayName("the answer is the exact solution set of the shown inequality")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;

                assertThat(challenge.sequence()).as(where).hasSize(2);
                assertThat(challenge.sequence().get(1)).as(where).isEqualTo("?");
                Matcher matcher = INEQUALITY.matcher(challenge.sequence().get(0));
                assertThat(matcher.matches()).as(where + " token parses").isTrue();
                int coefficient = Integer.parseInt(matcher.group(1));
                int constant = matcher.group(2) == null ? 0
                        : Integer.parseInt(matcher.group(3)) * (matcher.group(2).equals("-") ? -1 : 1);
                String symbol = matcher.group(4);
                int rhs = Integer.parseInt(matcher.group(5));

                int adjusted = rhs - constant;
                assertThat(adjusted % coefficient).as(where + " bound is whole").isZero();
                int bound = adjusted / coefficient;
                String direction = coefficient > 0 ? symbol : flip(symbol);
                String expected = "x " + direction + " " + bound;
                assertThat(challenge.expectedAnswer()).as(where).isEqualTo(expected);

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
                for (String option : challenge.options()) {
                    if (option.equals(challenge.expectedAnswer())) {
                        continue;
                    }
                    assertThat(solutionOf(option))
                            .as(where + " distractor " + option + " must differ in value")
                            .isNotEqualTo(expected);
                }
            }
        }
    }

    private static String solutionOf(String option) {
        if (SOLUTION.matcher(option).matches()) {
            return option;
        }
        throw new AssertionError("not a solution token: " + option);
    }

    private static String flip(String direction) {
        return switch (direction) {
            case ">" -> "<";
            case ">=" -> "<=";
            case "<" -> ">";
            default -> ">=";
        };
    }
}
