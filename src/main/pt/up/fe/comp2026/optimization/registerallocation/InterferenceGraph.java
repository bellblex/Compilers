package pt.up.fe.comp2026.optimization.registerallocation;

import org.specs.comp.ollir.inst.Instruction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class InterferenceGraph {

    private final Map<String, Set<String>> edges = new HashMap<>();

    public static InterferenceGraph from(
            Iterable<Instruction> instructions,
            OllirLivenessData liveness,
            Set<String> variables
    ) {
        var graph = new InterferenceGraph();

        for (var variable : variables) {
            graph.addNode(variable);
        }

        for (var instruction : instructions) {
            graph.addClique(liveness.getIn(instruction));
            graph.addClique(liveness.getOut(instruction));
        }

        return graph;
    }

    public void addNode(String variable) {
        edges.computeIfAbsent(variable, ignored -> new HashSet<>());
    }

    public void addEdge(String first, String second) {
        if (first.equals(second)) {
            return;
        }

        addNode(first);
        addNode(second);

        edges.get(first).add(second);
        edges.get(second).add(first);
    }

    public Set<String> getNodes() {
        return edges.keySet();
    }

    public Set<String> getNeighbors(String variable) {
        return edges.getOrDefault(variable, Set.of());
    }

    public Map<String, Set<String>> copyEdges() {
        var copy = new HashMap<String, Set<String>>();

        for (var entry : edges.entrySet()) {
            copy.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }

        return copy;
    }

    private void addClique(Set<String> variables) {
        var list = new ArrayList<>(variables);

        for (int i = 0; i < list.size(); i++) {
            for (int j = i + 1; j < list.size(); j++) {
                addEdge(list.get(i), list.get(j));
            }
        }
    }
}