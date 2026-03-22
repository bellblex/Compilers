package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

import java.util.ArrayList;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_CALL_EXPR;

public class MethodCallsAnalysis extends AnalysisVisitorWithTable {

    public MethodCallsAnalysis(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(METHOD_CALL_EXPR, this::visitMethodCall);
    }

    private Void visitMethodCall(JmmNode call, SymbolTable unused) {

        var target = call.getChild(0);
        var methodName = call.get("method");

        var targetType = types.getExprType(target);
        if (targetType == null) {
            addReport(newError(call,
                    "Could not determine target type of method call '" + methodName + "'"));
            return null;
        }

        if (!(targetType instanceof JmmClassType classType)) {
            addReport(newError(call,
                    "Method call target must be an object or class, got '" + targetType + "'"));
            return null;
        }

        var targetClass = classType.name();
        var currentClass = simpleName(table.getFullyQualifiedName());

        Optional<MethodSymbol> resolvedMethod;

        if (targetClass.equals(currentClass)) {
            resolvedMethod = resolveMethodInClassHierarchy(this.table, methodName);

            if (resolvedMethod.isEmpty()) {
                addReport(newError(call,
                        "Method '" + methodName + "' was not found in class '" +
                                currentClass + "' or its superclasses"));
                return null;
            }

        } else {
            var importedTable = this.table.getImportedSymbolTable(targetClass);

            if (importedTable.isEmpty()) {
                addReport(newError(call,
                        "Class '" + targetClass + "' is not imported"));
                return null;
            }

            var methods = importedTable.get().getMethods(methodName);

            if (methods.isEmpty()) {
                addReport(newError(call,
                        "Method '" + methodName + "' was not found in class '" +
                                targetClass + "'"));
                return null;
            }

            resolvedMethod = resolveBestImportedMethod(methods, call);

            if (resolvedMethod.isEmpty()) {
                addReport(newError(call,
                        "No overload of method '" + methodName + "' in class '" +
                                targetClass + "' matches the given arguments"));
                return null;
            }
        }

        var method = resolvedMethod.get();

        var argNodes = new ArrayList<JmmNode>();
        for (int i = 1; i < call.getNumChildren(); i++) {
            argNodes.add(call.getChild(i));
        }

        var params = method.parameters();

        if (argNodes.size() != params.size()) {
            addReport(newError(call,
                    "Method '" + methodName + "' expects " + params.size()
                            + " arguments but got " + argNodes.size()));
            return null;
        }

        for (int i = 0; i < argNodes.size(); i++) {
            var argNode = argNodes.get(i);
            var argType = types.getExprType(argNode);
            var paramType = params.get(i).type();

            if (argType == null) {
                addReport(newError(argNode,
                        "Could not determine type of argument " + (i + 1)
                                + " in call to '" + methodName + "'"));
                continue;
            }

            if (!isAssignable(argType, paramType)) {
                addReport(newError(argNode,
                        "Argument " + (i + 1) + " of call to '" + methodName
                                + "' has type '" + argType
                                + "' but expected '" + paramType + "'"));
            }
        }

        return null;
    }

    private Optional<MethodSymbol> resolveBestImportedMethod(java.util.List<MethodSymbol> methods, JmmNode call) {
        var argNodes = new ArrayList<JmmNode>();
        for (int i = 1; i < call.getNumChildren(); i++) {
            argNodes.add(call.getChild(i));
        }

        // First filter by number of arguments
        var sameArity = methods.stream()
                .filter(m -> m.parameters().size() == argNodes.size())
                .toList();

        if (sameArity.isEmpty()) {
            return Optional.empty();
        }

        // Then filter by compatible argument types
        for (var method : sameArity) {
            boolean compatible = true;

            for (int i = 0; i < argNodes.size(); i++) {
                var argType = types.getExprType(argNodes.get(i));
                var paramType = method.parameters().get(i).type();

                if (argType == null || !isAssignable(argType, paramType)) {
                    compatible = false;
                    break;
                }
            }

            if (compatible) {
                return Optional.of(method);
            }
        }

        return Optional.empty();
    }

    private Optional<MethodSymbol> resolveMethodInClassHierarchy(JmmSymbolTable rootTable, String methodName) {
        Optional<SymbolTable> currentOpt = Optional.of(rootTable);

        while (currentOpt.isPresent()) {
            var current = currentOpt.get();

            var methods = current.getMethods(methodName);
            if (!methods.isEmpty()) {
                return Optional.of(methods.getFirst());
            }

            var superFqcn = current.getSuperFullyQualifiedName();
            if (superFqcn == null) {
                return Optional.empty();
            }

            currentOpt = rootTable.getImportedSymbolTable(superFqcn);
        }

        return Optional.empty();
    }

    private boolean isAssignable(JmmType from, JmmType to) {
        if (from.equals(to)) return true;

        if (from instanceof JmmClassType fromClass && to instanceof JmmClassType toClass) {
            var currentClass = simpleName(table.getFullyQualifiedName());
            var currentSuper = table.getSuperFullyQualifiedName();

            if (fromClass.name().equals(currentClass) && currentSuper != null) {
                return simpleName(currentSuper).equals(toClass.name());
            }
        }

        return false;
    }

    private String simpleName(String fqcn) {
        var idx = fqcn.lastIndexOf('.');
        return idx < 0 ? fqcn : fqcn.substring(idx + 1);
    }
}