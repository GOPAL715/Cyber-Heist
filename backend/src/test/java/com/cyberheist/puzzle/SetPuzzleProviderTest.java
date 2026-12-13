package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.SetPuzzleProvider;
import java.util.HashSet;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SetPuzzleProviderTest {

    private final SetPuzzleProvider provider = new SetPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 3141L))
                    .isEqualTo(provider.create(difficulty, 3141L));
        }
    }

    @Test
    @DisplayName("the answer re-derives from the shown sets by the titled operation")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;

                assertThat(challenge.sequence()).as(where).hasSize(3);
                assertThat(challenge.sequence().get(2)).as(where).isEqualTo("?");
                TreeSet<Integer> a = parseOperand(challenge.sequence().get(0), "A");
                TreeSet<Integer> b = parseOperand(challenge.sequence().get(1), "B");
                assertThat(a).as(where + " A must not be empty").isNotEmpty();
                assertThat(b).as(where + " B must not be empty").isNotEmpty();

                TreeSet<Integer> expected = new TreeSet<>();
                for (int element = 1; element <= 20; element++) {
                    boolean combined;
                    if (challenge.title().contains("Union")) {
                        combined = a.contains(element) || b.contains(element);
                    } else if (challenge.title().contains("Intersection")) {
                        combined = a.contains(element) && b.contains(element);
                    } else if (challenge.title().contains("Difference")) {
                        combined = a.contains(element) && !b.contains(element);
                    } else {
                        combined = a.contains(element) ^ b.contains(element);
                    }
                    if (combined) {
                        expected.add(element);
                    }
                }
                assertThat(challenge.expectedAnswer())
                        .as(where)
                        .isEqualTo(format(expected));

                assertThat(new HashSet<>(challenge.options())).as(where).hasSize(4);
                assertThat(challenge.options().stream()
                                .filter(option -> option.equals(challenge.expectedAnswer())))
                        .as(where + " must offer the answer exactly once")
                        .containsExactly(challenge.expectedAnswer());
                for (String option : challenge.options()) {
                    if (option.equals(challenge.expectedAnswer())) {
                        continue;
                    }
                    assertThat(parseSet(option))
                            .as(where + " distractor " + option + " must differ in value")
                            .isNotEqualTo(expected);
                }
            }
        }
    }

    private static TreeSet<Integer> parseOperand(String token, String name) {
        if (!token.startsWith(name + " = ")) {
            throw new AssertionError("not a " + name + " operand token: " + token);
        }
        return parseSet(token.substring(name.length() + 3));
    }

    private static TreeSet<Integer> parseSet(String token) {
        String inner = token.substring(1, token.length() - 1).trim();
        TreeSet<Integer> set = new TreeSet<>();
        if (!inner.isEmpty()) {
            for (String part : inner.split(", ")) {
                set.add(Integer.parseInt(part.trim()));
            }
        }
        return set;
    }

    /** Test-side reimplementation of the canonical dressing. */
    private static String format(TreeSet<Integer> set) {
        StringBuilder out = new StringBuilder("{");
        boolean first = true;
        for (int element : set) {
            if (!first) {
                out.append(", ");
            }
            out.append(element);
            first = false;
        }
        return out.append("}").toString();
    }
}
