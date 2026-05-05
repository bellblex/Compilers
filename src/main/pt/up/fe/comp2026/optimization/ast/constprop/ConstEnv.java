package pt.up.fe.comp2026.optimization.ast.constprop;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ConstEnv {

    private final List<Map<String, ConstValue>> scopes;

    public ConstEnv() {
        this.scopes = new ArrayList<>();
        this.scopes.add(new LinkedHashMap<>());
    }

    private ConstEnv(List<Map<String, ConstValue>> scopes) {
        this.scopes = scopes;
    }

    public void pushScope() {
        scopes.add(new LinkedHashMap<>());
    }

    public void popScope() {
        if (scopes.size() <= 1) {
            throw new IllegalStateException("Cannot pop root scope");
        }

        scopes.remove(scopes.size() - 1);
    }

    public void declare(String name, boolean trackable) {
        currentScope().put(name, trackable ? ConstValue.unknown() : ConstValue.untracked());
    }

    public void setConstant(String name, ConstLiteral literal) {
        var updated = updateNearest(name, ConstValue.constant(literal));

        if (!updated) {
            currentScope().put(name, ConstValue.constant(literal));
        }
    }

    public void setUnknown(String name) {
        var updated = updateNearest(name, ConstValue.unknown());

        if (!updated) {
            currentScope().put(name, ConstValue.unknown());
        }
    }

    public Optional<ConstLiteral> getConstant(String name) {
        for (int i = scopes.size() - 1; i >= 0; i--) {
            var value = scopes.get(i).get(name);

            if (value == null) {
                continue;
            }

            return value.literal();
        }

        return Optional.empty();
    }

    public ConstEnv copy() {
        var newScopes = new ArrayList<Map<String, ConstValue>>();

        for (var scope : scopes) {
            newScopes.add(new LinkedHashMap<>(scope));
        }

        return new ConstEnv(newScopes);
    }

    public void replaceWith(ConstEnv other) {
        scopes.clear();

        for (var scope : other.scopes) {
            scopes.add(new LinkedHashMap<>(scope));
        }
    }

    public static ConstEnv merge(ConstEnv left, ConstEnv right) {
        if (left.scopes.size() != right.scopes.size()) {
            throw new IllegalArgumentException("Cannot merge environments with different scope depths");
        }

        var mergedScopes = new ArrayList<Map<String, ConstValue>>();

        for (int i = 0; i < left.scopes.size(); i++) {
            var leftScope = left.scopes.get(i);
            var rightScope = right.scopes.get(i);

            var merged = new LinkedHashMap<String, ConstValue>();

            for (var name : leftScope.keySet()) {
                var leftValue = leftScope.get(name);
                var rightValue = rightScope.get(name);

                if (rightValue == null) {
                    merged.put(name, leftValue != null && leftValue.isUntracked()
                            ? ConstValue.untracked()
                            : ConstValue.unknown());
                    continue;
                }

                if (leftValue.equals(rightValue)) {
                    merged.put(name, leftValue);
                } else if (leftValue.isUntracked() || rightValue.isUntracked()) {
                    merged.put(name, ConstValue.untracked());
                } else {
                    merged.put(name, ConstValue.unknown());
                }
            }

            for (var name : rightScope.keySet()) {
                if (merged.containsKey(name)) {
                    continue;
                }

                var rightValue = rightScope.get(name);
                merged.put(name, rightValue.isUntracked()
                        ? ConstValue.untracked()
                        : ConstValue.unknown());
            }

            mergedScopes.add(merged);
        }

        return new ConstEnv(mergedScopes);
    }

    private Map<String, ConstValue> currentScope() {
        return scopes.get(scopes.size() - 1);
    }

    private boolean updateNearest(String name, ConstValue value) {
        for (int i = scopes.size() - 1; i >= 0; i--) {
            var scope = scopes.get(i);

            if (!scope.containsKey(name)) {
                continue;
            }

            var oldValue = scope.get(name);

            if (oldValue != null && oldValue.isUntracked()) {
                scope.put(name, ConstValue.untracked());
            } else {
                scope.put(name, value);
            }

            return true;
        }

        return false;
    }
}