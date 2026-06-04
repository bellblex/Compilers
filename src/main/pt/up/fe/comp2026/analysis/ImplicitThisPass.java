package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AstUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.IMPLICIT_CALL_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_CALL_EXPR;

public class ImplicitThisPass extends AnalysisVisitorWithTable {

    public ImplicitThisPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(IMPLICIT_CALL_EXPR, this::visitImplicitCall);
    }

    private Void visitImplicitCall(JmmNode call, SymbolTable unused) {
        var methodName = call.get(JmmAttributes.IMPLICIT_CALL_EXPR.NAME);
        var currentClass = getSimpleName(table.getFullyQualifiedName());
        var argNodes = new ArrayList<>(call.getChildren());

        var resolvedMethod = findMethodInHierarchy(this.table, methodName, argNodes);

        if (resolvedMethod.isEmpty()) {
            addReport(newError(
                    call,
                    "Method '" + methodName + "' was not found in class '"
                            + currentClass + "' or its superclasses"
            ));

            /*
             * Keep the AST normalized even if the method is unresolved.
             * Later stages then only need to handle MethodCallExpr.
             */
            convertToThisCall(call, methodName, argNodes);
            return null;
        }

        var method = resolvedMethod.get();
        validateArguments(call, methodName, argNodes, method);

        if (method.isStatic()) {
            convertToStaticClassCall(call, currentClass, methodName, argNodes);
        } else {
            convertToThisCall(call, methodName, argNodes);
        }

        return null;
    }

    private void validateArguments(JmmNode call, String methodName, List<JmmNode> argNodes, MethodSymbol method) {
        var params = method.parameters();

        if (argNodes.size() != params.size()) {
            addReport(newError(
                    call,
                    "Method '" + methodName + "' expects " + params.size()
                            + " arguments but got " + argNodes.size()
            ));
            return;
        }

        for (int i = 0; i < argNodes.size(); i++) {
            var argNode = argNodes.get(i);
            var argType = types.safeGetExprType(argNode);
            var paramType = params.get(i).type();

            if (argType == null) {
                continue;
            }

            if (!types.isAssignable(paramType, argType)) {
                addReport(newError(
                        argNode,
                        "Argument " + (i + 1) + " of call to '" + methodName
                                + "' has type '" + argType + "' but expected '" + paramType + "'"
                ));
            }
        }
    }

    private void convertToThisCall(JmmNode call, String methodName, List<JmmNode> argNodes) {
        var newCall = call.copy(METHOD_CALL_EXPR);
        newCall.put(JmmAttributes.METHOD_CALL_EXPR.METHOD, methodName);

        var thisNode = AstUtils.newThisExprLike(call);
        newCall.add(thisNode, 0);

        for (int i = 0; i < argNodes.size(); i++) {
            newCall.add(argNodes.get(i), i + 1);
        }

        call.replace(newCall);
    }

    private void convertToStaticClassCall(JmmNode call, String currentClass, String methodName, List<JmmNode> argNodes) {
        var newCall = call.copy(METHOD_CALL_EXPR);
        newCall.put(JmmAttributes.METHOD_CALL_EXPR.METHOD, methodName);

        var classRef = AstUtils.newStaticClassRefLike(call, currentClass);
        newCall.add(classRef, 0);

        for (int i = 0; i < argNodes.size(); i++) {
            newCall.add(argNodes.get(i), i + 1);
        }

        call.replace(newCall);
    }

    private Optional<MethodSymbol> findMethodInHierarchy(JmmSymbolTable rootTable, String methodName, List<JmmNode> argNodes) {
        Optional<SymbolTable> currentTable = Optional.of(rootTable);

        while (currentTable.isPresent()) {
            var methods = currentTable.get().getMethods(methodName);

            for (var method : methods) {
                if (method.parameters().size() == argNodes.size()) {
                    return Optional.of(method);
                }
            }

            if (!methods.isEmpty()) {
                return Optional.of(methods.getFirst());
            }

            var superclassFullName = currentTable.get().getSuperFullyQualifiedName();
            if (superclassFullName == null) {
                return Optional.empty();
            }

            currentTable = rootTable.getImportedSymbolTable(superclassFullName);
        }

        return Optional.empty();
    }

    private String getSimpleName(String fullyQualifiedName) {
        int lastDot = fullyQualifiedName.lastIndexOf('.');
        return lastDot < 0
                ? fullyQualifiedName
                : fullyQualifiedName.substring(lastDot + 1);
    }
}
