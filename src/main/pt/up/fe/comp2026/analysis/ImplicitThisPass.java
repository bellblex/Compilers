package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.util.ArrayList;
import java.util.List;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.IMPLICIT_CALL_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_CALL_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.THIS_EXPR;

public class ImplicitThisPass extends AnalysisVisitorWithTable {

    public ImplicitThisPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(IMPLICIT_CALL_EXPR, this::visitImplicitCall);
    }

    private Void visitImplicitCall(JmmNode call, SymbolTable unused) {
        var methodName = call.get("name");
        var argNodes = new ArrayList<>(call.getChildren());

        var resolvedMethod = types.resolveMethodInCurrentHierarchy(methodName, argNodes);

        if (resolvedMethod.isEmpty()) {
            addReport(newError(
                    call,
                    "Method '" + methodName + "' was not found in class '"
                            + types.getCurrentClassSimpleName() + "' or its superclasses"
            ));
        } else {
            validateArguments(call, methodName, argNodes, resolvedMethod.get());
        }

        convertToThisCall(call, methodName, argNodes);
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
        newCall.put("method", methodName);

        var thisNode = call.copy(THIS_EXPR);
        newCall.add(thisNode, 0);

        for (int i = 0; i < argNodes.size(); i++) {
            newCall.add(argNodes.get(i), i + 1);
        }

        call.replace(newCall);
    }
}
