package pt.up.fe.comp2026.optimization.ast.constprop;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.optimization.ast.utils.AstOptUtils;

import java.util.ArrayList;

/**
 * AST transformation that replaces literal-only expressions by their result.
 *
 * Examples:
 *   10 + 5     -> 15
 *   3 < 4      -> true
 *   !false     -> true
 */
public final class ConstantFoldingVisitor extends AJmmVisitor<Void, Void> {

    private boolean changed;

    public boolean hasChanged() {
        return changed;
    }

    @Override
    protected void buildVisitor() {
        setDefaultVisit(this::defaultVisit);
    }

    private Void defaultVisit(JmmNode node, Void unused) {
        for (var child : new ArrayList<>(node.getChildren())) {
            if (AstOptUtils.isExpression(child)) {
                var newChild = foldExpr(child);
                markChangedIfReplaced(child, newChild);
            } else {
                visit(child);
            }
        }

        return null;
    }

    private JmmNode foldExpr(JmmNode expr) {
        for (var child : new ArrayList<>(expr.getChildren())) {
            if (AstOptUtils.isExpression(child)) {
                var newChild = foldExpr(child);
                markChangedIfReplaced(child, newChild);
            } else {
                visit(child);
            }
        }

        return ConstantEvaluator.tryFold(expr).orElse(expr);
    }

    private void markChangedIfReplaced(JmmNode oldNode, JmmNode newNode) {
        if (AstOptUtils.replaceIfDifferent(oldNode, newNode)) {
            changed = true;
        }
    }
}
