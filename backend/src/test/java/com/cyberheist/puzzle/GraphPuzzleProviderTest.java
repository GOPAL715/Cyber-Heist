package com.cyberheist.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.provider.GraphPuzzleProvider;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GraphPuzzleProviderTest {

    private static final Pattern EDGE = Pattern.compile("^([A-Z])-([A-Z])$");
    private static final Pattern NAMED_NODE = Pattern.compile("node ([A-Z])\\?");

    private final GraphPuzzleProvider provider = new GraphPuzzleProvider();

    @Test
    @DisplayName("the same seed always rebuilds the same challenge")
    void deterministicPerSeed() {
        for (MissionDifficulty difficulty : MissionDifficulty.values()) {
            assertThat(provider.create(difficulty, 161803L))
                    .isEqualTo(provider.create(difficulty, 161803L));
        }
    }

    @Test
    @DisplayName("the answer re-derives from the shown edges by the titled question")
    void answersAreCorrect() {
        for (long seed = 1; seed <= 60; seed++) {
            for (MissionDifficulty difficulty : MissionDifficulty.values()) {
                PuzzleChallenge challenge = provider.create(difficulty, seed);
                String where = "seed " + seed + " " + difficulty;

                assertThat(challenge.sequence().get(challenge.sequence().size() - 1))
                        .as(where).isEqualTo("?");
                assertThat(challenge.sequence().get(0)).as(where).startsWith("Nodes:");

                List<Character> nodes = new ArrayList<>();
                for (String name : challenge.sequence().get(0).substring("Nodes:".length()).trim().split(" ")) {
                    nodes.add(name.charAt(0));
                }
                Map<Character, Set<Character>> adjacency = new HashMap<>();
                for (char node : nodes) {
                    adjacency.put(node, new HashSet<>());
                }
                int edgeCount = 0;
                for (int i = 1; i < challenge.sequence().size() - 1; i++) {
                    Matcher matcher = EDGE.matcher(challenge.sequence().get(i));
                    assertThat(matcher.matches()).as(where + " edge token " + i).isTrue();
                    char u = matcher.group(1).charAt(0);
                    char v = matcher.group(2).charAt(0);
                    adjacency.get(u).add(v);
                    adjacency.get(v).add(u);
                    edgeCount++;
                }
                assertThat(edgeCount).as(where + " at least one edge").isPositive();

                int expected = switch (challenge.title()) {
                    case "Count the edges" -> edgeCount;
                    case "Node degree" -> {
                        Matcher named = NAMED_NODE.matcher(challenge.question());
                        assertThat(named.find()).as(where + " question names a node").isTrue();
                        yield adjacency.get(named.group(1).charAt(0)).size();
                    }
                    case "Count the triangles" -> triangles(nodes, adjacency);
                    default -> components(nodes, adjacency);
                };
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

    private static int triangles(List<Character> nodes, Map<Character, Set<Character>> adjacency) {
        int count = 0;
        for (int i = 0; i < nodes.size(); i++) {
            for (int j = i + 1; j < nodes.size(); j++) {
                for (int k = j + 1; k < nodes.size(); k++) {
                    char a = nodes.get(i);
                    char b = nodes.get(j);
                    char c = nodes.get(k);
                    if (adjacency.get(a).contains(b) && adjacency.get(b).contains(c) && adjacency.get(a).contains(c)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static int components(List<Character> nodes, Map<Character, Set<Character>> adjacency) {
        Set<Character> seen = new HashSet<>();
        int count = 0;
        for (char start : nodes) {
            if (seen.contains(start)) {
                continue;
            }
            count++;
            List<Character> stack = new ArrayList<>(List.of(start));
            seen.add(start);
            while (!stack.isEmpty()) {
                char current = stack.remove(stack.size() - 1);
                for (char next : adjacency.get(current)) {
                    if (seen.add(next)) {
                        stack.add(next);
                    }
                }
            }
        }
        return count;
    }
}
