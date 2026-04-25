package pt.up.fe.comp2026.optimization;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.util.ArrayList;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class AstOptimizationDeadCodeElimination extends AJmmVisitor<Void, Void> {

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
        addVisit(METHOD_DECL, this::visitSequentialContainer);
        addVisit(COMPOUND_STMT, this::visitSequentialContainer);

        addVisit(IF_STMT, this::visitIfStmt);
        addVisit(WHILE_STMT, this::visitWhileStmt);
        addVisit(DO_WHILE_STMT, this::visitGenericControlFlowStmt);
        addVisit(FOR_STMT, this::visitGenericControlFlowStmt);

        setDefaultVisit(this::defaultVisit);
    }

    private Void visitSequentialContainer(JmmNode container, Void unused) {
        boolean unreachable = false;

        for (var child : new ArrayList<>(container.getChildren())) {
            if (unreachable && AstOptUtils.isStatement(child)) {
                delete(child);
                continue;
            }

            visit(child, null);

            if (AstOptUtils.isStatement(child) && guaranteesReturn(child)) {
                unreachable = true;
            }
        }

        return null;
    }

    private Void visitIfStmt(JmmNode ifStmt, Void unused) {
        visit(AstOptUtils.getIfCondition(ifStmt), null);
        visit(AstOptUtils.getIfThenBranch(ifStmt), null);

        AstOptUtils.getIfElseBranch(ifStmt)
                .ifPresent(elseBranch -> visit(elseBranch, null));

        return null;
    }

    private Void visitWhileStmt(JmmNode whileStmt, Void unused) {
        var condition = AstOptUtils.getWhileCondition(whileStmt);

        if (AstOptUtils.isFalseLiteral(condition)) {
            delete(whileStmt);
            return null;
        }

        visit(condition, null);
        visit(AstOptUtils.getWhileBody(whileStmt), null);

        return null;
    }

    private Void visitGenericControlFlowStmt(JmmNode node, Void unused) {
        for (var child : new ArrayList<>(node.getChildren())) {
            visit(child, null);
        }

        return null;
    }

    private Void defaultVisit(JmmNode node, Void unused) {
        for (var child : new ArrayList<>(node.getChildren())) {
            visit(child, null);
        }

        return null;
    }

    private void delete(JmmNode node) {
        AstOptUtils.deleteNode(node);
        changed = true;
    }

    /**
     * Returns true if executing this statement definitely returns from the method.
     */
    private boolean guaranteesReturn(JmmNode stmt) {
        if (RETURN_STMT.check(stmt)) {
            return true;
        }

        if (COMPOUND_STMT.check(stmt)) {
            return compoundGuaranteesReturn(stmt);
        }

        if (IF_STMT.check(stmt)) {
            return ifGuaranteesReturn(stmt);
        }

        if (WHILE_STMT.check(stmt)) {
            return whileGuaranteesReturn(stmt);
        }

        return false;
    }

    private boolean compoundGuaranteesReturn(JmmNode compoundStmt) {
        for (var child : compoundStmt.getChildren()) {
            if (!AstOptUtils.isStatement(child)) {
                continue;
            }

            if (guaranteesReturn(child)) {
                return true;
            }
        }

        return false;
    }

    private boolean ifGuaranteesReturn(JmmNode ifStmt) {
        var condition = AstOptUtils.getIfCondition(ifStmt);

        if (AstOptUtils.isTrueLiteral(condition)) {
            return guaranteesReturn(AstOptUtils.getIfThenBranch(ifStmt));
        }

        if (AstOptUtils.isFalseLiteral(condition)) {
            return AstOptUtils.getIfElseBranch(ifStmt)
                    .map(this::guaranteesReturn)
                    .orElse(false);
        }

        var elseBranch = AstOptUtils.getIfElseBranch(ifStmt);

        if (elseBranch.isEmpty()) {
            return false;
        }

        return guaranteesReturn(AstOptUtils.getIfThenBranch(ifStmt))
                && guaranteesReturn(elseBranch.get());
    }

    private boolean whileGuaranteesReturn(JmmNode whileStmt) {
        var condition = AstOptUtils.getWhileCondition(whileStmt);

        return AstOptUtils.isTrueLiteral(condition)
                && guaranteesReturn(AstOptUtils.getWhileBody(whileStmt));
    }
}