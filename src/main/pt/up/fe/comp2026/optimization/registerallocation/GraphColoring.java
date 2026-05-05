package pt.up.fe.comp2026.optimization.registerallocation;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class GraphColoring {

    public Optional<Map<String, Integer>> color(InterferenceGraph graph, int colorCount) {
        if (colorCount <= 0 && !graph.getNodes().isEmpty()) {
            return Optional.empty();
        }

        var workingGraph = graph.copyEdges();
        var stack = new ArrayDeque<String>();

        while (!workingGraph.isEmpty()) {
            var removable = findRemovableNode(workingGraph, colorCount);

            if (removable.isEmpty()) {
                return Optional.empty();
            }

            var node = removable.get();
            stack.push(node);
            removeNode(workingGraph, node);
        }

        return assignColors(graph, stack, colorCount);
    }

    public Map<String, Integer> colorWithMinimum(InterferenceGraph graph) {
        var max = Math.max(1, graph.getNodes().size());

        for (int colorCount = 1; colorCount <= max; colorCount++) {
            var coloring = color(graph, colorCount);

            if (coloring.isPresent()) {
                return coloring.get();
            }
        }

        throw new RuntimeException("Could not color interference graph");
    }

    private Optional<String> findRemovableNode(
            Map<String, Set<String>> workingGraph,
            int colorCount
    ) {
        for (var entry : workingGraph.entrySet()) {
            if (entry.getValue().size() < colorCount) {
                return Optional.of(entry.getKey());
            }
        }

        return Optional.empty();
    }

    private void removeNode(Map<String, Set<String>> workingGraph, String node) {
        var neighbors = new HashSet<>(workingGraph.get(node));
        workingGraph.remove(node);

        for (var neighbor : neighbors) {
            var neighborEdges = workingGraph.get(neighbor);

            if (neighborEdges != null) {
                neighborEdges.remove(node);
            }
        }
    }

    private Optional<Map<String, Integer>> assignColors(
            InterferenceGraph graph,
            ArrayDeque<String> stack,
            int colorCount
    ) {
        var coloring = new HashMap<String, Integer>();

        while (!stack.isEmpty()) {
            var variable = stack.pop();
            var usedColors = getUsedNeighborColors(graph, coloring, variable);

            var color = pickColor(usedColors, colorCount);

            if (color.isEmpty()) {
                return Optional.empty();
            }

            coloring.put(variable, color.get());
        }

        return Optional.of(coloring);
    }

    private HashSet<Integer> getUsedNeighborColors(
            InterferenceGraph graph,
            Map<String, Integer> coloring,
            String variable
    ) {
        var used = new HashSet<Integer>();

        for (var neighbor : graph.getNeighbors(variable)) {
            var neighborColor = coloring.get(neighbor);

            if (neighborColor != null) {
                used.add(neighborColor);
            }
        }

        return used;
    }

    private Optional<Integer> pickColor(HashSet<Integer> usedColors, int colorCount) {
        for (int color = 0; color < colorCount; color++) {
            if (!usedColors.contains(color)) {
                return Optional.of(color);
            }
        }

        return Optional.empty();
    }
}