package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.PercentagePuzzleProvider;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PercentagePuzzleProviderTest {

    private final PercentagePuzzleProvider provider = new PercentagePuzzleProvider();

    private static int gcd(int a, int b) {
        while (b != 0) {
            int remainder = a % b;
            a = b;
            b = remainder;
        }
        return a;
    }

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 8080L))
                    .isEqualTo(provider.create(difficulty, 8080L));
        }
    }

    @Test
    @DisplayName("answers match the shown percentage work exactly, with no equal-value distractor")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;
                List<String> tokens = challenge.sequence();
                assertThat(tokens.get(tokens.size() - 1)).as(where).isEqualTo("?");

                switch (difficulty) {
                    case EASY -> {
                        int percent = Integer.parseInt(tokens.get(0).replace("%", ""));
                        int divisor = gcd(percent, 100);
                        assertThat(challenge.expectedAnswer())
                                .as(where)
                                .isEqualTo((percent / divisor) + "/" + (100 / divisor));
                    }
                    case MEDIUM -> {
                        String[] parts = tokens.get(0).split(" of ");
                        int percent = Integer.parseInt(parts[0].replace("%", ""));
                        int base = Integer.parseInt(parts[1]);
                        assertThat(base * percent % 100).as(where).isZero();
                        assertThat(Integer.parseInt(challenge.expectedAnswer()))
                                .as(where).isEqualTo(base * percent / 100);
                    }
                    case HARD -> {
                        int start = Integer.parseInt(tokens.get(0));
                        int end = Integer.parseInt(tokens.get(1));
                        int change = (end - start) * 100;
                        assertThat(change % start).as(where).isZero();
                        assertThat(challenge.expectedAnswer())
                                .as(where)
                                .isEqualTo(String.format("%+d%%", change / start));
                    }
                    case ELITE -> {
                        int changed = Integer.parseInt(tokens.get(0));
                        int change = Integer.parseInt(tokens.get(1).replace("%", ""));
                        assertThat(changed * 100 % (100 + change)).as(where).isZero();
                        assertThat(Integer.parseInt(challenge.expectedAnswer()))
                                .as(where).isEqualTo(changed * 100 / (100 + change));
                    }
                }

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());

                if (difficulty == MissionDifficulty.EASY) {
                    String[] answerParts = challenge.expectedAnswer().split("/");
                    int answerNumerator = Integer.parseInt(answerParts[0]);
                    int answerDenominator = Integer.parseInt(answerParts[1]);
                    for (String option : challenge.options()) {
                        if (option.equals(challenge.expectedAnswer())) {
                            continue;
                        }
                        String[] optionParts = option.split("/");
                        int optionNumerator = Integer.parseInt(optionParts[0]);
                        int optionDenominator = Integer.parseInt(optionParts[1]);
                        assertThat(optionNumerator * answerDenominator
                                        == answerNumerator * optionDenominator)
                                .as(where + " distractor " + option + " must differ in value")
                                .isFalse();
                    }
                }
            }
        }
    }
}
