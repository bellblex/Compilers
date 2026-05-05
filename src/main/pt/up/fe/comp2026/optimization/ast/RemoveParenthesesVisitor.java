package pt.up.fe.comp2026.optimization.ast;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.util.ArrayList;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.PAREN_EXPR;

/**
 * AST normalization that removes parenthesis expression nodes.
 *
 * After parsing, operation priority is already represented by the AST structure,
 * so ParenExpr nodes do not add semantic information.
 *
 * Example:
 *   (((2))) -> 2
 */
public final class RemoveParenthesesVisitor extends AJmmVisitor<Void, Void> {

    private boolean changed;

    public boolean hasChanged() {
        return changed;
    }

    @Override
    protected void buildVisitor() {
        addVisit(PAREN_EXPR, this::visitParenExpr);
        setDefaultVisit(this::defaultVisit);
    }

    private Void visitParenExpr(JmmNode node, Void unused) {
        /*
         * First normalize inside the parenthesis.
         *
         * Important: after visiting the child, fetch node.getChild(0) again,
         * because nested parenthesis may have been replaced.
         */
        visit(node.getChild(0), null);

        var child = node.getChild(0);

        child.removeParent();
        node.replace(child);

        changed = true;
        return null;
    }

    private Void defaultVisit(JmmNode node, Void unused) {
        for (var child : new ArrayList<>(node.getChildren())) {
            visit(child, null);
        }

        return null;
    }
}