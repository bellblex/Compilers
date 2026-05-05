package pt.up.fe.comp2026.optimization.ast.constprop;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.optimization.ast.cleanup.AstOptimizationBranchElimination;
import pt.up.fe.comp2026.optimization.ast.cleanup.AstOptimizationDeadCodeElimination;
import pt.up.fe.comp2026.optimization.ast.cleanup.AstOptimizationDeadStoreElimination;

public final class AstOptimizationFoldingPropagation {

    private final SymbolTable table;
    private final TypeUtils types;

    public AstOptimizationFoldingPropagation(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
    }

    public SymbolTable getTable() {
        return table;
    }

    public boolean optimize(JmmNode root) {
        boolean anyChange = false;
        boolean changedThisIteration;

        do {
            var propagation = new ConstantPropagationVisitor(types);
            propagation.visit(root, null);

            var folding = new ConstantFoldingVisitor();
            folding.visit(root);

            var branchElimination = new AstOptimizationBranchElimination();
            var branchChanged = branchElimination.optimize(root);

            var deadCodeElimination = new AstOptimizationDeadCodeElimination();
            var deadCodeChanged = deadCodeElimination.optimize(root);

            var deadStoreElimination = new AstOptimizationDeadStoreElimination(types);
            var deadStoreChanged = deadStoreElimination.optimize(root);

            changedThisIteration =
                    propagation.hasChanged()
                            || folding.hasChanged()
                            || branchChanged
                            || deadCodeChanged
                            || deadStoreChanged;

            anyChange |= changedThisIteration;

        } while (changedThisIteration);

        return anyChange;
    }
}