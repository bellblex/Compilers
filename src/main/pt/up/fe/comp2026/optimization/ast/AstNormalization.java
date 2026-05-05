package pt.up.fe.comp2026.optimization.ast;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;

/**
 * Runs AST normalizations that should happen regardless of optimization flags.
 *
 * These are not "optimizations" in the -o sense. They simplify the AST and make
 * later phases, especially OLLIR generation, easier and more robust.
 */
public final class AstNormalization {

    private final SymbolTable table;

    public AstNormalization(SymbolTable table) {
        this.table = table;
    }

    public boolean normalize(JmmNode root) {
        boolean changed = false;

        var removeParentheses = new RemoveParenthesesVisitor();
        removeParentheses.visit(root);
        changed |= removeParentheses.hasChanged();

        var ensureVoidReturns = new EnsureVoidReturnsVisitor(table);
        ensureVoidReturns.visit(root, null);
        changed |= ensureVoidReturns.hasChanged();

        return changed;
    }
}