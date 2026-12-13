package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.stereotype.Component;

/**
 * Graph puzzles (Phase 117): read a small undirected graph.
 *
 * <p>The node set is declared in a header token and every edge is
 * listed, so the graph is fully determined by what is shown.
 * EASY counts edges, MEDIUM asks for the degree of a named node,
 * HARD counts triangles, and ELITE counts connected components -
 * isolated nodes included, which is why the header exists. Graphs
 * are drawn from the seed with a per-difficulty size and density
 * (redrawn while edgeless) and answers are recomputed from the
 * shown edges on submission like every family; distractors nudge
 * the count by a plausible slip.
 */
@Component
public class GraphPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible slip lands on. */
    private static final int[] DELTAS = {-3, -2, -1, 1, 2, 3};

    @Override
    public PuzzleType type() {
        return PuzzleType.GRAPH;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();

        int nodeCount;
        int densityPercent;
        String title;
        String question;
        switch (difficulty) {
            case EASY -> {
                nodeCount = 4 + random.nextInt(2);
                densityPercent = 45;
                title = "Count the edges";
                question = "How many edges does the graph have?";
            }
            case MEDIUM -> {
                nodeCount = 5 + random.nextInt(2);
                densityPercent = 50;
                title = "Node degree";
                question = null; // named below, once the node set exists
            }
            case HARD -> {
                nodeCount = 6 + random.nextInt(3);
                densityPercent = 55;
                title = "Count the triangles";
                question = "How many triangles does the graph contain?";
            }
            case ELITE -> {
                nodeCount = 7 + random.nextInt(4);
                densityPercent = 60;
                title = "Connected components";
                question = "How many connected components does the graph have?";
            }
            default -> throw new IllegalStateException("Unknown difficulty " + difficulty);
        }

        List<Character> nodes = new ArrayList<>();
        for (int i = 0; i < nodeCount; i++) {
            nodes.add((char) ('A' + i));
        }

        List<String> edges;
        Map<Character, Set<Character>> adjacency;
        do {
            edges = new ArrayList<>();
            adjacency = new TreeMap<>();
            for (char node : nodes) {
                adjacency.put(node, new HashSet<>());
            }
            for (int i = 0; i < nodes.size(); i++) {
                for (int j = i + 1; j < nodes.size(); j++) {
                    if (random.nextInt(100) < densityPercent) {
                        char u = nodes.get(i);
                        char v = nodes.get(j);
                        edges.add(u + "-" + v);
                        adjacency.get(u).add(v);
                        adjacency.get(v).add(u);
                    }
                }
            }
        } while (edges.isEmpty());

        int answerValue;
        switch (difficulty) {
            case EASY -> answerValue = edges.size();
            case MEDIUM -> {
                char named = nodes.get(random.nextInt(nodes.size()));
                question = "What is the degree of node " + named + "?";
                answerValue = adjacency.get(named).size();
            }
            case HARD -> answerValue = countTriangles(nodes, adjacency);
            case ELITE -> answerValue = countComponents(nodes, adjacency);
            default -> throw new IllegalStateException("Unknown difficulty " + difficulty);
        }

        String answer = Integer.toString(answerValue);
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = answerValue + DELTAS[random.nextInt(DELTAS.length)];
            return candidate < 0 ? null : Integer.toString(candidate);
        });

        List<String> tokens = new ArrayList<>();
        StringBuilder header = new StringBuilder("Nodes:");
        for (char node : nodes) {
            header.append(' ').append(node);
        }
        tokens.add(header.toString());
        tokens.addAll(edges);
        tokens.add("?");

        return new PuzzleChallenge(
                PuzzleType.GRAPH,
                title,
                question,
                tokens,
                options,
                answer);
    }

    private static int countTriangles(List<Character> nodes, Map<Character, Set<Character>> adjacency) {
        int triangles = 0;
        for (int i = 0; i < nodes.size(); i++) {
            for (int j = i + 1; j < nodes.size(); j++) {
                if (!adjacency.get(nodes.get(i)).contains(nodes.get(j))) {
                    continue;
                }
                for (int k = j + 1; k < nodes.size(); k++) {
                    if (adjacency.get(nodes.get(i)).contains(nodes.get(k))
                            && adjacency.get(nodes.get(j)).contains(nodes.get(k))) {
                        triangles++;
                    }
                }
            }
        }
        return triangles;
    }

    private static int countComponents(List<Character> nodes, Map<Character, Set<Character>> adjacency) {
        Set<Character> seen = new HashSet<>();
        int components = 0;
        for (char start : nodes) {
            if (seen.contains(start)) {
                continue;
            }
            components++;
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
        return components;
    }

    @Override
    public int timeLimitSeconds(MissionDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 120;
            case MEDIUM -> 150;
            case HARD -> 180;
            case ELITE -> 210;
        };
    }
}
