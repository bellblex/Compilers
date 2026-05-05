package pt.up.fe.comp2026.optimization.registerallocation;

import org.specs.comp.ollir.Descriptor;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.VarScope;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class MethodRegisterAllocator {

    private final int registerLimit;

    public MethodRegisterAllocator(int registerLimit) {
        this.registerLimit = registerLimit;
    }

    public void allocate(Method method) {
        var locals = getAllocatableLocals(method);

        if (locals.isEmpty()) {
            return;
        }

        var useDef = new OllirUseDefUtils(locals);
        var liveness = new OllirLivenessAnalysis(useDef).analyze(method);

        var graph = InterferenceGraph.from(method.getInstructions(), liveness, locals);
        var coloring = allocateColors(method, graph);

        applyColoring(method, coloring);
    }

    private Map<String, Integer> allocateColors(Method method, InterferenceGraph graph) {
        var coloring = new GraphColoring();

        if (registerLimit == 0) {
            return coloring.colorWithMinimum(graph);
        }

        var firstLocalRegister = getFirstLocalRegister(method);
        var availableLocalRegisters = registerLimit - firstLocalRegister + 1;

        if (availableLocalRegisters <= 0) {
            throw new RuntimeException(
                    "Register allocation failed for method '%s': requested %d registers, but locals start at register %d"
                            .formatted(method.getMethodName(), registerLimit, firstLocalRegister)
            );
        }

        return coloring.color(graph, availableLocalRegisters)
                .orElseThrow(() -> new RuntimeException(
                        "Register allocation failed for method '%s' with %d registers"
                                .formatted(method.getMethodName(), registerLimit)
                ));
    }

    private void applyColoring(Method method, Map<String, Integer> coloring) {
        var firstLocalRegister = getFirstLocalRegister(method);

        for (var entry : coloring.entrySet()) {
            var variable = entry.getKey();
            var color = entry.getValue();

            var descriptor = method.getVarTable().get(variable);

            if (descriptor == null) {
                continue;
            }

            descriptor.setVirtualReg(firstLocalRegister + color);
        }
    }

    private Set<String> getAllocatableLocals(Method method) {
        return method.getVarTable().entrySet().stream()
                .filter(entry -> isAllocatableLocal(entry.getKey(), entry.getValue()))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    private boolean isAllocatableLocal(String name, Descriptor descriptor) {
        if (name.equals("this")) {
            return false;
        }

        return descriptor.getScope() == VarScope.LOCAL;
    }

    private int getFirstLocalRegister(Method method) {
        var register = method.isStaticMethod() ? 0 : 1;
        register += method.getParams().size();
        return register;
    }
}