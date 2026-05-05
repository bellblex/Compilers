package pt.up.fe.comp2026.optimization.ast.cleanup;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.optimization.ast.utils.AstOptUtils;

import java.util.ArrayList;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.IF_STMT;

public class AstOptimizationBranchElimination extends AJmmVisitor<Void, Void> {

    private boolean changed = false;

    public boolean optimize(JmmNode root) {
        changed = false;
        visit(root, null);
        return changed;
    }

    public boolean hasChanged() {
        return changed;
    }

    @Override
    protected void buildVisitor() {
        addVisit(IF_STMT, this::visitIfStmt);
        setDefaultVisit(this::defaultVisit);
    }

    private Void visitIfStmt(JmmNode ifStmt, Void unused) {
        /*
         * First visit children, so nested ifs can be eliminated too.
         * Use a copy because replacements may modify the child list.
         */
        for (var child : new ArrayList<>(ifStmt.getChildren())) {
            visit(child, null);
        }

        var condition = AstOptUtils.getIfCondition(ifStmt);

        if (!AstOptUtils.isBooleanLiteral(condition)) {
            return null;
        }

        var conditionValue = AstOptUtils.getBooleanLiteralValue(condition);

        if (conditionValue) {
            eliminateTrueBranch(ifStmt);
        } else {
            eliminateFalseBranch(ifStmt);
        }

        return null;
    }

    private void eliminateTrueBranch(JmmNode ifStmt) {
        var thenBranch = AstOptUtils.getIfThenBranch(ifStmt);

        if (AstOptUtils.replaceIfDifferent(ifStmt, thenBranch)) {
            changed = true;
        }
    }

    private void eliminateFalseBranch(JmmNode ifStmt) {
        var replacement = AstOptUtils.getIfElseBranch(ifStmt)
                .orElseGet(AstOptUtils::newEmptyCompoundStmt);

        if (AstOptUtils.replaceIfDifferent(ifStmt, replacement)) {
            changed = true;
        }
    }

    private Void defaultVisit(JmmNode node, Void unused) {
        for (var child : new ArrayList<>(node.getChildren())) {
            visit(child, null);
        }

        return null;
    }
}