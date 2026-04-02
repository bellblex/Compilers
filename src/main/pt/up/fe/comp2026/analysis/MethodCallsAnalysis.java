package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AstUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class MethodCallsAnalysis extends AnalysisVisitorWithTable {

    public MethodCallsAnalysis(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(METHOD_CALL_EXPR, this::visitMethodCall);
        addVisit(NEW_OBJECT_EXPR, this::visitNewObjectExpr);
    }

    private boolean isStaticCall(JmmNode target) {
        if (!VAR_REF_EXPR.check(target)) {
            return false;
        }

        var varName = target.get("name");
        var currentClass = getTypes().getCurrentClassSimpleName();

        return varName.equals(currentClass)
                || table.getImportNames().contains(varName)
                || table.isImplicitImport(varName);
    }

    private Void visitMethodCall(JmmNode call, SymbolTable unused) {
        var target = AstUtils.getMethodCallTarget(call);
        var methodName = call.get("method");
        var argNodes = new ArrayList<>(AstUtils.getMethodCallArgs(call));

        var targetType = getTypes().safeGetExprType(target);
        if (targetType == null) {
            addReport(newError(call,
                    "Could not determine target type of method call '" + methodName + "'"));
            return null;
        }

        var currentClass = getTypes().getCurrentClassSimpleName();

        Optional<MethodSymbol> resolvedMethod;
        boolean importedCall = false;
        String targetClass;

        if (targetType instanceof JmmClassType classType) {
            targetClass = classType.name();
        } else {
            resolvedMethod = getTypes().resolveMethodInCurrentHierarchy(methodName, argNodes);

            if (resolvedMethod.isEmpty()) {
                addReport(newError(call,
                        "Method call target must be an object or class, got '" + targetType + "'"));
                return null;
            }

            targetClass = currentClass;
        }

        if (targetType instanceof JmmClassType) {
            if (targetClass.equals(currentClass) || targetClass.equals(getTypes().getCurrentSuperSimpleName())) {
                resolvedMethod = getTypes().resolveMethodInCurrentHierarchy(methodName, argNodes);

                if (resolvedMethod.isEmpty()) {
                    addReport(newError(call,
                            "Method '" + methodName + "' was not found in class '"
                                    + currentClass + "' or its superclasses"));
                    return null;
                }
            } else {
                importedCall = true;

                var importedTable = table.getImportedSymbolTable(targetClass);
                if (importedTable.isEmpty()) {
                    addReport(newError(call,
                            "Class '" + targetClass + "' is not imported"));
                    return null;
                }

                var methods = importedTable.get().getMethods(methodName);
                if (methods.isEmpty()) {
                    addReport(newError(call,
                            "Method '" + methodName + "' was not found in class '" + targetClass + "'"));
                    return null;
                }

                resolvedMethod = getTypes().resolveBestImportedMethod(methods, argNodes);
                if (resolvedMethod.isEmpty()) {
                    addReport(newError(call,
                            "No overload of method '" + methodName + "' in class '" +
                                    targetClass + "' matches the given arguments"));
                    return null;
                }
            }
        } else {
            resolvedMethod = getTypes().resolveMethodInCurrentHierarchy(methodName, argNodes);
            if (resolvedMethod.isEmpty()) {
                addReport(newError(call,
                        "Method call target must be an object or class, got '" + targetType + "'"));
                return null;
            }
        }

        var method = resolvedMethod.get();
        var params = method.parameters();

        if (argNodes.size() != params.size()) {
            addReport(newError(call,
                    "Method '" + methodName + "' expects " + params.size()
                            + " arguments but got " + argNodes.size()));
            return null;
        }

        for (int i = 0; i < argNodes.size(); i++) {
            var argNode = argNodes.get(i);
            var argType = getTypes().safeGetExprType(argNode);
            var paramType = params.get(i).type();

            if (argType == null) {
                addReport(newError(argNode,
                        "Could not determine type of argument " + (i + 1)
                                + " in call to '" + methodName + "'"));
                continue;
            }

            boolean compatible = importedCall
                    ? getTypes().isImportedArgumentCompatible(argType, paramType)
                    : getTypes().isAssignable(paramType, argType);

            if (!compatible) {
                addReport(newError(argNode,
                        "Argument " + (i + 1) + " of call to '" + methodName
                                + "' has type '" + argType
                                + "' but expected '" + paramType + "'"));
            }
        }

        if (isStaticCall(target)) {
            if (!method.isStatic()) {
                addReport(newError(call,
                        "Cannot call non-static method '" + methodName + "' as a static method"));
                return null;
            }

            target.put("isStaticRef", "true");
        }

        return null;
    }

    private Void visitNewObjectExpr(JmmNode newObj, SymbolTable unused) {
        var className = newObj.get("name");
        var currentClass = getTypes().getCurrentClassSimpleName();

        if (className.equals(currentClass)) {
            return null;
        }

        var importedTableOpt = table.getImportedSymbolTable(className);
        if (importedTableOpt.isPresent()) {
            var argNodes = new ArrayList<>(newObj.getChildren());
            var constructors = importedTableOpt.get().getMethods("<init>");

            if (!constructors.isEmpty()) {
                boolean found = constructors.stream().anyMatch(ctor -> {
                    var params = ctor.parameters();

                    if (params.size() != argNodes.size()) {
                        return false;
                    }

                    for (int i = 0; i < argNodes.size(); i++) {
                        var argType = getTypes().safeGetExprType(argNodes.get(i));
                        if (argType == null || !getTypes().isImportedArgumentCompatible(argType, params.get(i).type())) {
                            return false;
                        }
                    }

                    return true;
                });

                if (!found) {
                    addReport(newError(newObj,
                            "No constructor of '" + className + "' matches the given arguments"));
                }
            }

            return null;
        }

        if (table.isImplicitImport(className)) {
            return null;
        }

        addReport(newError(newObj,
                "Class '" + className + "' cannot be instantiated because it is neither " +
                        "the declared class nor an imported/implicit class"));
        return null;
    }
}