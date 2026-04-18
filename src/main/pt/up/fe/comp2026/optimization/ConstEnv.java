package pt.up.fe.comp2026.optimization;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Temporary flow-sensitive constant environment.
 *
 * This is intentionally separate from the symbol table:
 * the symbol table describes declarations/types, while this environment
 * describes what is known at the current point in a method.
 */
public final class ConstEnv {

    private record Binding(boolean trackable, ConstValue value) {
        Binding withValue(ConstValue newValue) {
            if (!trackable) {
                return new Binding(false, ConstValue.unknown());
            }

            return new Binding(true, newValue);
        }
    }

    private final List<Map<String, Binding>> scopes = new ArrayList<>();

    public ConstEnv() {
        scopes.add(new HashMap<>());
    }

    public void pushScope() {
        scopes.add(new HashMap<>());
    }

    public void popScope() {
        if (scopes.size() == 1) {
            throw new IllegalStateException("Cannot pop root constant environment scope");
        }

        scopes.remove(scopes.size() - 1);
    }

    /**
     * Declares a visible variable.
     *
     * @param name variable name
     * @param trackable true for primitive constants we want to propagate, e.g. int/boolean
     */
    public void declare(String name, boolean trackable) {
        currentScope().put(name, new Binding(trackable, ConstValue.unknown()));
    }

    public Optional<ConstLiteral> getConstant(String name) {
        var binding = findBinding(name);

        if (binding.isEmpty() || !binding.get().trackable()) {
            return Optional.empty();
        }

        return binding.get().value().asLiteral();
    }

    public void setConstant(String name, ConstLiteral literal) {
        setValue(name, ConstValue.constant(literal));
    }

    public void setUnknown(String name) {
        setValue(name, ConstValue.unknown());
    }

    public ConstEnv copy() {
        var copy = new ConstEnv();
        copy.scopes.clear();

        for (var scope : scopes) {
            copy.scopes.add(new HashMap<>(scope));
        }

        return copy;
    }

    public void replaceWith(ConstEnv other) {
        scopes.clear();

        for (var scope : other.scopes) {
            scopes.add(new HashMap<>(scope));
        }
    }

    public static ConstEnv merge(ConstEnv left, ConstEnv right) {
        var result = new ConstEnv();
        result.scopes.clear();

        int commonScopes = Math.min(left.scopes.size(), right.scopes.size());

        for (int i = 0; i < commonScopes; i++) {
            var mergedScope = new HashMap<String, Binding>();

            var names = new HashSet<String>();
            names.addAll(left.scopes.get(i).keySet());
            names.addAll(right.scopes.get(i).keySet());

            for (var name : names) {
                var leftBinding = left.scopes.get(i).get(name);
                var rightBinding = right.scopes.get(i).get(name);

                mergedScope.put(name, mergeBinding(leftBinding, rightBinding));
            }

            result.scopes.add(mergedScope);
        }

        if (result.scopes.isEmpty()) {
            result.scopes.add(new HashMap<>());
        }

        return result;
    }

    private static Binding mergeBinding(Binding left, Binding right) {
        if (left == null || right == null) {
            return new Binding(false, ConstValue.unknown());
        }

        boolean trackable = left.trackable() && right.trackable();

        if (!trackable) {
            return new Binding(false, ConstValue.unknown());
        }

        if (left.value().isConstant() && left.value().equals(right.value())) {
            return new Binding(true, left.value());
        }

        return new Binding(true, ConstValue.unknown());
    }

    private Optional<Binding> findBinding(String name) {
        for (int i = scopes.size() - 1; i >= 0; i--) {
            var scope = scopes.get(i);

            if (scope.containsKey(name)) {
                return Optional.of(scope.get(name));
            }
        }

        return Optional.empty();
    }

    private void setValue(String name, ConstValue value) {
        for (int i = scopes.size() - 1; i >= 0; i--) {
            var scope = scopes.get(i);

            if (!scope.containsKey(name)) {
                continue;
            }

            var oldBinding = scope.get(name);
            scope.put(name, oldBinding.withValue(value));
            return;
        }

        // Not declared in this environment. This is probably a field.
        // Do not add fields to the constant propagation environment.
    }

    private Map<String, Binding> currentScope() {
        return scopes.get(scopes.size() - 1);
    }
}
