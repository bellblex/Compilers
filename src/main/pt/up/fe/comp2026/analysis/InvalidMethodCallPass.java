package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.analysis.AnalysisVisitorWithTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_CALL_EXPR;

public class InvalidMethodCallPass extends AnalysisVisitorWithTable {

    public InvalidMethodCallPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(METHOD_CALL_EXPR, this::visitMethodCallExpr);
    }

    private Void visitMethodCallExpr(JmmNode methodCallExpr, SymbolTable unused) {
        JmmNode target = methodCallExpr.getChild(0);
        String methodName = methodCallExpr.get("method");

        JmmType targetType;
        try {
            targetType = getTypes().getExprType(target);
        } catch (Exception e) {
            return null;
        }

        if (!(targetType instanceof JmmClassType classType)) {
            addReport(newError(methodCallExpr,
                    "Method call target is not an object."));
            return null;
        }

        String targetClassName = classType.name();
        String currentClass = getTypes().getCurrentClassSimpleName();
        String superClass = getTypes().getCurrentSuperSimpleName();

        // Ignore non-local/imported targets for now
        if (!targetClassName.equals(currentClass)
                && (superClass == null || !targetClassName.equals(superClass))) {
            return null;
        }

        List<JmmType> argTypes = new ArrayList<>();
        for (int i = 1; i < methodCallExpr.getNumChildren(); i++) {
            JmmNode arg = methodCallExpr.getChild(i);

            JmmType argType;
            try {
                argType = getTypes().getExprType(arg);
            } catch (Exception e) {
                return null;
            }

            if (argType == null) {
                return null;
            }

            argTypes.add(argType);
        }

        Optional<MethodSymbol> methodOpt = resolveLocalMethod(methodName, argTypes);

        if (methodOpt.isEmpty()) {
            addReport(newError(methodCallExpr,
                    "Method '" + methodName + "' is not declared for compatible argument types."));
            return null;
        }

        return null;
    }

    private Optional<MethodSymbol> resolveLocalMethod(String methodName, List<JmmType> argTypes) {
        for (var method : table.getMethods()) {
            if (!method.name().equals(methodName)) {
                continue;
            }

            if (hasMatchingParams(method, argTypes)) {
                return Optional.of(method);
            }
        }

        return Optional.empty();
    }

    private boolean hasMatchingParams(MethodSymbol method, List<JmmType> argTypes) {
        var params = method.parameters();

        if (params.size() != argTypes.size()) {
            return false;
        }

        for (int i = 0; i < params.size(); i++) {
            if (!getTypes().isAssignable(params.get(i).type(), argTypes.get(i))) {
                return false;
            }
        }

        return true;
    }
}