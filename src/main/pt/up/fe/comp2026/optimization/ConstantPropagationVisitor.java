package pt.up.fe.comp2026.optimization;

import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AstUtils;
import pt.up.fe.comp2026.ast.TypeUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

/**
 * AST transformation that replaces variable uses with known literal constants.
 *
 * Example:
 *   a = 10;
 *   b = a + 5;
 *
 * becomes:
 *   a = 10;
 *   b = 10 + 5;
 */
public final class ConstantPropagationVisitor extends AJmmVisitor<ConstEnv, Void> {

    private final TypeUtils types;
    private final ArrayDeque<Set<String>> suppressedConstantNames;
    private boolean changed;

    public ConstantPropagationVisitor(TypeUtils types) {
        this.types = types;
        this.suppressedConstantNames = new ArrayDeque<>();
    }

    public boolean hasChanged() {
        return changed;
    }

    @Override
    protected void buildVisitor() {
        addVisit(PROGRAM, this::visitProgram);
        addVisit(CLASS_DECL, this::visitClassDecl);
        addVisit(METHOD_DECL, this::visitMethodDecl);

        addVisit(PARAM, this::visitParam);
        addVisit(VAR_DECL, this::visitVarDecl);

        addVisit(COMPOUND_STMT, this::visitCompoundStmt);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(ARRAY_ASSIGN_STMT, this::visitArrayAssignStmt);
        addVisit(FOR_ASSIGNMENT, this::visitForAssignment);
        addVisit(IF_STMT, this::visitIfStmt);
        addVisit(WHILE_STMT, this::visitLoopStmt);
        addVisit(DO_WHILE_STMT, this::visitLoopStmt);
        addVisit(FOR_STMT, this::visitLoopStmt);

        setDefaultVisit(this::defaultVisit);
    }

    private Void visitProgram(JmmNode node, ConstEnv env) {
        for (var child : node.getChildren()) {
            visit(child, env);
        }

        return null;
    }

    private Void visitClassDecl(JmmNode node, ConstEnv env) {
        // The assignment asks for local-variable constant propagation.
        // Do not declare fields in ConstEnv.
        for (var method : node.getChildren(METHOD_DECL)) {
            visit(method, null);
        }

        return null;
    }

    private Void visitMethodDecl(JmmNode node, ConstEnv unused) {
        var env = new ConstEnv();

        for (var child : node.getChildren()) {
            visit(child, env);
        }

        return null;
    }

    private Void visitParam(JmmNode node, ConstEnv env) {
        var name = AstOptUtils.getParamName(node);
        var trackable = isTrackableType(types.convertType(AstUtils.getParamTypeNode(node)));

        env.declare(name, trackable);
        return null;
    }

    private Void visitVarDecl(JmmNode node, ConstEnv env) {
        var name = AstOptUtils.getVarDeclName(node);
        var trackable = isTrackableType(types.convertType(AstUtils.getVarDeclTypeNode(node)));

        env.declare(name, trackable);
        return null;
    }

    private Void visitCompoundStmt(JmmNode node, ConstEnv env) {
        env.pushScope();

        for (var child : node.getChildren()) {
            visit(child, env);
        }

        env.popScope();
        return null;
    }

    private Void visitAssignStmt(JmmNode node, ConstEnv env) {
        var target = AstOptUtils.getAssignTarget(node);
        var rhs = AstOptUtils.getAssignRhs(node);

        var newRhs = rewriteExpr(rhs, env);
        markChangedIfReplaced(rhs, newRhs);

        updateAssignedVariable(env, target, newRhs);
        return null;
    }

    private Void visitArrayAssignStmt(JmmNode node, ConstEnv env) {
        // Rewrite index expressions and assigned value, but do not try to treat arrays as constants.
        for (var child : new ArrayList<>(node.getChildren(EXPR))) {
            var newChild = rewriteExpr(child, env);
            markChangedIfReplaced(child, newChild);
        }

        env.setUnknown(AstOptUtils.getArrayAssignTarget(node));
        return null;
    }

    private Void visitForAssignment(JmmNode node, ConstEnv env) {
        var target = AstOptUtils.getForAssignmentTarget(node);

        var rhsOpt = AstOptUtils.getForAssignmentRhs(node);
        if (rhsOpt.isEmpty()) {
            env.setUnknown(target);
            return null;
        }

        var rhs = rhsOpt.get();
        var newRhs = rewriteExpr(rhs, env);
        markChangedIfReplaced(rhs, newRhs);

        updateAssignedVariable(env, target, newRhs);
        return null;
    }

    private Void visitIfStmt(JmmNode node, ConstEnv env) {
        var cond = AstOptUtils.getIfCondition(node);
        var newCond = rewriteExpr(cond, env);
        markChangedIfReplaced(cond, newCond);

        var thenEnv = env.copy();
        visit(AstOptUtils.getIfThenBranch(node), thenEnv);

        var elseEnv = env.copy();
        AstOptUtils.getIfElseBranch(node).ifPresent(elseBranch -> visit(elseBranch, elseEnv));

        env.replaceWith(ConstEnv.merge(thenEnv, elseEnv));
        return null;
    }

    private Void visitLoopStmt(JmmNode node, ConstEnv env) {
        var assignedInLoop = collectAssignedVariables(node);
        var loopEnv = env.copy();

        for (var name : assignedInLoop) {
            loopEnv.setUnknown(name);
        }

        suppressedConstantNames.push(assignedInLoop);
        try {
            for (var child : new ArrayList<>(node.getChildren())) {
                if (AstOptUtils.isExpression(child)) {
                    var newChild = rewriteExpr(child, loopEnv);
                    markChangedIfReplaced(child, newChild);
                } else {
                    visit(child, loopEnv);
                }
            }
        } finally {
            suppressedConstantNames.pop();
        }

        for (var name : assignedInLoop) {
            env.setUnknown(name);
        }

        return null;
    }

    private Void defaultVisit(JmmNode node, ConstEnv env) {
        for (var child : new ArrayList<>(node.getChildren())) {
            if (AstOptUtils.isExpression(child)) {
                var newChild = rewriteExpr(child, env);
                markChangedIfReplaced(child, newChild);
            } else {
                visit(child, env);
            }
        }

        return null;
    }

    private JmmNode rewriteExpr(JmmNode expr, ConstEnv env) {
        if (UNARY_EXPR.check(expr) && AstOptUtils.isMutatingUnaryOp(AstOptUtils.getUnaryOp(expr))) {
            handleMutatingUnaryExpr(expr, env);
            return expr;
        }

        for (var child : new ArrayList<>(expr.getChildren())) {
            if (AstOptUtils.isExpression(child)) {
                var newChild = rewriteExpr(child, env);
                markChangedIfReplaced(child, newChild);
            } else {
                visit(child, env);
            }
        }

        if (!VAR_REF_EXPR.check(expr)) {
            return expr;
        }

        var name = AstOptUtils.getVarRefName(expr);

        if (isSuppressed(name)) {
            return expr;
        }

        var constant = env.getConstant(name);
        if (constant.isEmpty()) {
            return expr;
        }

        changed = true;
        return constant.get().toNode();
    }

    private void handleMutatingUnaryExpr(JmmNode expr, ConstEnv env) {
        var operand = AstOptUtils.getUnaryOperand(expr);

        if (VAR_REF_EXPR.check(operand)) {
            env.setUnknown(AstOptUtils.getVarRefName(operand));
        }
    }

    private void updateAssignedVariable(ConstEnv env, String target, JmmNode rhs) {
        if (isSuppressed(target)) {
            env.setUnknown(target);
            return;
        }

        var literal = AstOptUtils.getLiteral(rhs);

        if (literal.isPresent()) {
            env.setConstant(target, literal.get());
        } else {
            env.setUnknown(target);
        }
    }

    private boolean isTrackableType(JmmType type) {
        return types.isInt(type) || types.isBoolean(type);
    }

    private boolean isSuppressed(String name) {
        for (var scope : suppressedConstantNames) {
            if (scope.contains(name)) {
                return true;
            }
        }

        return false;
    }

    private void markChangedIfReplaced(JmmNode oldNode, JmmNode newNode) {
        if (AstOptUtils.replaceIfDifferent(oldNode, newNode)) {
            changed = true;
        }
    }

    private static Set<String> collectAssignedVariables(JmmNode node) {
        var assigned = new HashSet<String>();

        if (ASSIGN_STMT.check(node)) {
            assigned.add(AstOptUtils.getAssignTarget(node));
        }

        if (ARRAY_ASSIGN_STMT.check(node)) {
            assigned.add(AstOptUtils.getArrayAssignTarget(node));
        }

        if (FOR_ASSIGNMENT.check(node)) {
            assigned.add(AstOptUtils.getForAssignmentTarget(node));
        }

        if (UNARY_EXPR.check(node) && AstOptUtils.isMutatingUnaryOp(AstOptUtils.getUnaryOp(node))) {
            var operand = AstOptUtils.getUnaryOperand(node);

            if (VAR_REF_EXPR.check(operand)) {
                assigned.add(AstOptUtils.getVarRefName(operand));
            }
        }

        for (var child : node.getChildren()) {
            assigned.addAll(collectAssignedVariables(child));
        }

        return assigned;
    }
}
