package pt.up.fe.comp2026.optimization.ast.utils;

import pt.up.fe.comp.jmm.ast.JmmNode;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public final class AstEffectUtils {

    private AstEffectUtils() {
    }

    public static Set<String> varsReadInExpr(JmmNode expr) {
        var vars = new HashSet<String>();
        collectVarsReadInExpr(expr, vars);
        return vars;
    }

    private static void collectVarsReadInExpr(JmmNode node, Set<String> vars) {
        if (VAR_REF_EXPR.check(node)) {
            vars.add(AstOptUtils.getVarRefName(node));
            return;
        }

        for (var child : node.getChildren()) {
            collectVarsReadInExpr(child, vars);
        }
    }

    public static Set<String> varsMentionedInSubtree(JmmNode node) {
        var vars = new HashSet<String>();
        collectVarsMentioned(node, vars);
        return vars;
    }

    private static void collectVarsMentioned(JmmNode node, Set<String> vars) {
        if (VAR_REF_EXPR.check(node)) {
            vars.add(AstOptUtils.getVarRefName(node));
        }

        if (ASSIGN_STMT.check(node)) {
            vars.add(AstOptUtils.getAssignTarget(node));
        }

        if (ARRAY_ASSIGN_STMT.check(node)) {
            vars.add(AstOptUtils.getArrayAssignTarget(node));
        }

        for (var child : node.getChildren()) {
            collectVarsMentioned(child, vars);
        }
    }

    public static boolean arePureExpressions(List<JmmNode> exprs) {
        for (var expr : exprs) {
            if (!isPureExpression(expr)) {
                return false;
            }
        }

        return true;
    }

    public static boolean isPureExpression(JmmNode expr) {
        if (INTEGER_LITERAL.check(expr)
                || BOOLEAN_LITERAL.check(expr)
                || VAR_REF_EXPR.check(expr)
                || THIS_EXPR.check(expr)) {
            return true;
        }

        if (PAREN_EXPR.check(expr)) {
            return isPureExpression(AstOptUtils.getParenInnerExpr(expr));
        }

        if (UNARY_EXPR.check(expr)) {
            var op = AstOptUtils.getUnaryOp(expr);
            return !AstOptUtils.isMutatingUnaryOp(op)
                    && isPureExpression(AstOptUtils.getUnaryOperand(expr));
        }

        if (BINARY_EXPR.check(expr)) {
            return isPureExpression(AstOptUtils.getBinaryLeft(expr))
                    && isPureExpression(AstOptUtils.getBinaryRight(expr));
        }

        if (NEW_ARRAY_EXPR.check(expr) || ARRAY_INIT_EXPR.check(expr)) {
            return arePureExpressions(expr.getChildren(EXPR));
        }

        return false;
    }
}