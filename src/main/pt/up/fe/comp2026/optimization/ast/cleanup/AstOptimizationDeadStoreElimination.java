package pt.up.fe.comp2026.optimization.ast.cleanup;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.optimization.ast.utils.AstEffectUtils;
import pt.up.fe.comp2026.optimization.ast.utils.AstOptUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class AstOptimizationDeadStoreElimination extends AJmmVisitor<Void, Void> {

    private final TypeUtils types;
    private boolean changed = false;

    public AstOptimizationDeadStoreElimination(TypeUtils types) {
        this.types = types;
    }

    public boolean optimize(JmmNode root) {
        boolean anyChange = false;
        boolean changedThisRound;

        do {
            changed = false;
            visit(root, null);
            changedThisRound = changed;
            anyChange |= changedThisRound;
        } while (changedThisRound);

        return anyChange;
    }

    public boolean hasChanged() {
        return changed;
    }

    @Override
    protected void buildVisitor() {
        addVisit(METHOD_DECL, this::visitSequentialContainer);

        addVisit(IF_STMT, this::visitIfStmt);
        addVisit(WHILE_STMT, this::visitWhileStmt);
        addVisit(DO_WHILE_STMT, this::visitGenericControlFlowStmt);
        addVisit(FOR_STMT, this::visitGenericControlFlowStmt);

        setDefaultVisit(this::defaultVisit);
    }

    private Void visitSequentialContainer(JmmNode container, Void unused) {
        for (var child : new ArrayList<>(container.getChildren())) {
            visit(child, null);
        }

        eliminateDeadStores(container);

        return null;
    }

    private void eliminateDeadStores(JmmNode container) {
        Set<String> live = new HashSet<>();

        var children = new ArrayList<>(container.getChildren());

        for (int i = children.size() - 1; i >= 0; i--) {
            var child = children.get(i);

            if (!AstOptUtils.isStatement(child)) {
                continue;
            }

            live = transferBackward(child, live);
        }
    }

    private Set<String> transferBackward(JmmNode stmt, Set<String> liveOut) {
        if (RETURN_STMT.check(stmt)) {
            return AstOptUtils.getOptionalReturnExpr(stmt)
                    .map(AstEffectUtils::varsReadInExpr)
                    .orElseGet(HashSet::new);
        }

        if (ASSIGN_STMT.check(stmt)) {
            return transferAssignBackward(stmt, liveOut);
        }

        if (ARRAY_ASSIGN_STMT.check(stmt)) {
            return transferArrayAssignBackward(stmt, liveOut);
        }

        if (EXPR_STMT.check(stmt)) {
            return transferExprStmtBackward(stmt, liveOut);
        }

        if (COMPOUND_STMT.check(stmt)) {
            return transferContainerBackward(stmt, liveOut);
        }

        if (IF_STMT.check(stmt)) {
            return transferIfBackward(stmt, liveOut);
        }

        if (WHILE_STMT.check(stmt)) {
            return transferWhileBackward(stmt, liveOut);
        }

        if (DO_WHILE_STMT.check(stmt) || FOR_STMT.check(stmt)) {
            return conservativeLiveIn(stmt, liveOut);
        }

        return new HashSet<>(liveOut);
    }

    private Set<String> transferAssignBackward(JmmNode assignStmt, Set<String> liveOut) {
        var target = AstOptUtils.getAssignTarget(assignStmt);
        var rhs = AstOptUtils.getAssignRhs(assignStmt);

        if (isLocalVariable(assignStmt, target)
                && !liveOut.contains(target)
                && AstEffectUtils.isPureExpression(rhs)) {
            delete(assignStmt);
            return new HashSet<>(liveOut);
        }

        var liveIn = new HashSet<>(liveOut);
        liveIn.remove(target);
        liveIn.addAll(AstEffectUtils.varsReadInExpr(rhs));
        return liveIn;
    }

    private Set<String> transferArrayAssignBackward(JmmNode arrayAssignStmt, Set<String> liveOut) {
        var target = AstOptUtils.getArrayAssignTarget(arrayAssignStmt);
        var exprs = arrayAssignStmt.getChildren(EXPR);

        if (isLocalVariable(arrayAssignStmt, target)
                && !liveOut.contains(target)
                && AstEffectUtils.arePureExpressions(exprs)) {
            delete(arrayAssignStmt);
            return new HashSet<>(liveOut);
        }

        var liveIn = new HashSet<>(liveOut);
        liveIn.add(target);

        for (var expr : exprs) {
            liveIn.addAll(AstEffectUtils.varsReadInExpr(expr));
        }

        return liveIn;
    }

    private Set<String> transferExprStmtBackward(JmmNode exprStmt, Set<String> liveOut) {
        var exprOpt = AstOptUtils.getExprStmtExpr(exprStmt);

        if (exprOpt.isEmpty()) {
            return new HashSet<>(liveOut);
        }

        var liveIn = new HashSet<>(liveOut);
        liveIn.addAll(AstEffectUtils.varsReadInExpr(exprOpt.get()));
        return liveIn;
    }

    private Set<String> transferContainerBackward(JmmNode container, Set<String> liveOut) {
        Set<String> live = new HashSet<>(liveOut);

        var children = new ArrayList<>(container.getChildren());

        for (int i = children.size() - 1; i >= 0; i--) {
            var child = children.get(i);

            if (!AstOptUtils.isStatement(child)) {
                continue;
            }

            live = transferBackward(child, live);
        }

        return live;
    }

    private Set<String> transferIfBackward(JmmNode ifStmt, Set<String> liveOut) {
        var condition = AstOptUtils.getIfCondition(ifStmt);

        if (AstOptUtils.isTrueLiteral(condition)) {
            var liveIn = transferBackward(AstOptUtils.getIfThenBranch(ifStmt), liveOut);
            liveIn.addAll(AstEffectUtils.varsReadInExpr(condition));
            return liveIn;
        }

        if (AstOptUtils.isFalseLiteral(condition)) {
            var liveIn = AstOptUtils.getIfElseBranch(ifStmt)
                    .map(branch -> transferBackward(branch, liveOut))
                    .orElse(new HashSet<>(liveOut));
            liveIn.addAll(AstEffectUtils.varsReadInExpr(condition));
            return liveIn;
        }

        var thenIn = transferBackward(AstOptUtils.getIfThenBranch(ifStmt), liveOut);
        var elseIn = AstOptUtils.getIfElseBranch(ifStmt)
                .map(branch -> transferBackward(branch, liveOut))
                .orElse(new HashSet<>(liveOut));

        var liveIn = new HashSet<>(thenIn);
        liveIn.addAll(elseIn);
        liveIn.addAll(AstEffectUtils.varsReadInExpr(condition));

        return liveIn;
    }

    private Set<String> transferWhileBackward(JmmNode whileStmt, Set<String> liveOut) {
        var condition = AstOptUtils.getWhileCondition(whileStmt);

        if (AstOptUtils.isFalseLiteral(condition)) {
            return new HashSet<>(liveOut);
        }

        return conservativeLiveIn(whileStmt, liveOut);
    }

    private Set<String> conservativeLiveIn(JmmNode node, Set<String> liveOut) {
        var liveIn = new HashSet<>(liveOut);
        liveIn.addAll(AstEffectUtils.varsMentionedInSubtree(node));
        return liveIn;
    }

    private Void visitIfStmt(JmmNode ifStmt, Void unused) {
        visit(AstOptUtils.getIfCondition(ifStmt), null);
        visit(AstOptUtils.getIfThenBranch(ifStmt), null);
        AstOptUtils.getIfElseBranch(ifStmt).ifPresent(branch -> visit(branch, null));
        return null;
    }

    private Void visitWhileStmt(JmmNode whileStmt, Void unused) {
        visit(AstOptUtils.getWhileCondition(whileStmt), null);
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

    private boolean isLocalVariable(JmmNode context, String name) {
        var methodOpt = types.getCurrentMethod(context);

        if (methodOpt.isEmpty()) {
            return false;
        }

        var method = methodOpt.get();

        return method.localVariables().stream()
                .anyMatch(local -> local.name().equals(name));
    }
}