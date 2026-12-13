package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.InterestPuzzleProvider;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InterestPuzzleProviderTest {

    private final InterestPuzzleProvider provider = new InterestPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 57721L))
                    .isEqualTo(provider.create(difficulty, 57721L));
        }
    }

    @Test
    @DisplayName("the answer re-derives from the shown ledger figures by the titled question")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;

                assertThat(challenge.sequence()).as(where).hasSize(4);
                assertThat(challenge.sequence().get(3)).as(where).isEqualTo("?");
                Map<String, Integer> figures = new HashMap<>();
                for (int i = 0; i < 3; i++) {
                    String token = challenge.sequence().get(i);
                    int colon = token.indexOf(": ");
                    String label = token.substring(0, colon);
                    String raw = token.substring(colon + 2).replace("$", "").replace("%", "");
                    figures.put(label, Integer.parseInt(raw));
                }

                String expected = switch (challenge.title()) {
                    case "Simple interest" -> "$" + figures.get("Principal") * figures.get("Rate") * figures.get("Years") / 100;
                    case "Total amount" -> {
                        int p = figures.get("Principal");
                        yield "$" + (p + p * figures.get("Rate") * figures.get("Years") / 100);
                    }
                    case "Find the rate" -> {
                        int p = figures.get("Principal");
                        int interest = figures.get("Interest");
                        int years = figures.get("Years");
                        assertThat(interest * 100 % (p * years)).as(where + " rate comes out whole").isZero();
                        yield (interest * 100 / (p * years)) + "%";
                    }
                    default -> {
                        int interest = figures.get("Interest");
                        int rate = figures.get("Rate");
                        int years = figures.get("Years");
                        assertThat(interest * 100 % (rate * years)).as(where + " principal comes out whole").isZero();
                        yield "$" + (interest * 100 / (rate * years));
                    }
                };
                assertThat(challenge.expectedAnswer()).as(where).isEqualTo(expected);

                int expectedValue = Integer.parseInt(expected.replace("$", "").replace("%", ""));
                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
                for (String option : challenge.options()) {
                    if (option.equals(challenge.expectedAnswer())) {
                        continue;
                    }
                    int optionValue = Integer.parseInt(option.replace("$", "").replace("%", ""));
                    assertThat(optionValue).as(where + " distractor " + option + " must differ").isNotEqualTo(expectedValue);
                }
            }
        }
    }
}
