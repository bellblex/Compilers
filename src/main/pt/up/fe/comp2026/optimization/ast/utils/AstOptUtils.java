package pt.up.fe.comp2026.optimization.ast.utils;

import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2026.ast.AstUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import pt.up.fe.comp2026.optimization.ast.constprop.ConstLiteral;

import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

/**
 * Optimization-specific AST helpers.
 *
 * Keep raw AST shape knowledge here instead of spreading getChild(0),
 * attribute names, and node construction throughout the visitors.
 */
public final class AstOptUtils {

    private AstOptUtils() {
        // Utility class
    }

    public static boolean isExpression(JmmNode node) {
        return EXPR.check(node);
    }

    public static boolean isStatement(JmmNode node) {
        return JmmKind.check(
                node,
                COMPOUND_STMT,
                IF_STMT,
                WHILE_STMT,
                DO_WHILE_STMT,
                FOR_STMT,
                ASSIGN_STMT,
                ARRAY_ASSIGN_STMT,
                EXPR_STMT,
                RETURN_STMT
        );
    }

    public static boolean isReturnStmt(JmmNode node) {
        return RETURN_STMT.check(node);
    }

    public static boolean isIntegerLiteral(JmmNode node) {
        return INTEGER_LITERAL.check(node);
    }

    public static boolean isBooleanLiteral(JmmNode node) {
        return BOOLEAN_LITERAL.check(node);
    }

    public static boolean isLiteral(JmmNode node) {
        return isIntegerLiteral(node) || isBooleanLiteral(node);
    }

    public static boolean isTrueLiteral(JmmNode node) {
        return isBooleanLiteral(node) && getBooleanLiteralValue(node);
    }

    public static boolean isFalseLiteral(JmmNode node) {
        return isBooleanLiteral(node) && !getBooleanLiteralValue(node);
    }

    public static Optional<ConstLiteral> getLiteral(JmmNode node) {
        if (isIntegerLiteral(node)) {
            return Optional.of(new ConstLiteral(
                    INTEGER_LITERAL,
                    node.get(JmmAttributes.INTEGER_LITERAL.VALUE)
            ));
        }

        if (isBooleanLiteral(node)) {
            return Optional.of(new ConstLiteral(
                    BOOLEAN_LITERAL,
                    node.get(JmmAttributes.BOOLEAN_LITERAL.VALUE)
            ));
        }

        return Optional.empty();
    }

    public static int getIntegerLiteralValue(JmmNode node) {
        JmmKind.checkOrThrow(node, INTEGER_LITERAL);
        return Integer.parseInt(node.get(JmmAttributes.INTEGER_LITERAL.VALUE));
    }

    public static boolean getBooleanLiteralValue(JmmNode node) {
        JmmKind.checkOrThrow(node, BOOLEAN_LITERAL);
        return Boolean.parseBoolean(node.get(JmmAttributes.BOOLEAN_LITERAL.VALUE));
    }

    public static JmmNode copyLiteral(JmmNode literal) {
        return getLiteral(literal)
                .map(ConstLiteral::toNode)
                .orElseThrow(() -> new IllegalArgumentException("Expected literal node, got: " + literal.getKind()));
    }

    public static JmmNode newIntegerLiteral(int value) {
        var node = new JmmNodeImpl(INTEGER_LITERAL);
        node.put(JmmAttributes.INTEGER_LITERAL.VALUE, Integer.toString(value));
        return node;
    }

    public static JmmNode newBooleanLiteral(boolean value) {
        var node = new JmmNodeImpl(BOOLEAN_LITERAL);
        node.put(JmmAttributes.BOOLEAN_LITERAL.VALUE, Boolean.toString(value));
        return node;
    }

    public static JmmNode newEmptyCompoundStmt() {
        return new JmmNodeImpl(COMPOUND_STMT);
    }

    public static String getParamName(JmmNode param) {
        JmmKind.checkOrThrow(param, PARAM);
        return param.get(JmmAttributes.PARAM.NAME);
    }

    public static String getVarDeclName(JmmNode varDecl) {
        JmmKind.checkOrThrow(varDecl, VAR_DECL);
        return varDecl.get(JmmAttributes.VAR_DECL.NAME);
    }

    public static String getVarRefName(JmmNode varRefExpr) {
        JmmKind.checkOrThrow(varRefExpr, VAR_REF_EXPR);
        return varRefExpr.get(JmmAttributes.VAR_REF_EXPR.NAME);
    }

    public static String getAssignTarget(JmmNode assignStmt) {
        JmmKind.checkOrThrow(assignStmt, ASSIGN_STMT);
        return assignStmt.get(JmmAttributes.ASSIGN_STMT.VAR);
    }

    public static JmmNode getAssignRhs(JmmNode assignStmt) {
        JmmKind.checkOrThrow(assignStmt, ASSIGN_STMT);
        return assignStmt.getChild(0);
    }

    public static String getArrayAssignTarget(JmmNode arrayAssignStmt) {
        JmmKind.checkOrThrow(arrayAssignStmt, ARRAY_ASSIGN_STMT);
        return arrayAssignStmt.get(JmmAttributes.ARRAY_ASSIGN_STMT.VAR);
    }

    public static JmmNode getArrayAssignValue(JmmNode arrayAssignStmt) {
        return AstUtils.getArrayAssignValue(arrayAssignStmt);
    }

    public static String getForAssignmentTarget(JmmNode forAssignment) {
        JmmKind.checkOrThrow(forAssignment, FOR_ASSIGNMENT);
        return forAssignment.get(JmmAttributes.FOR_ASSIGNMENT.VAR);
    }

    public static Optional<JmmNode> getForAssignmentRhs(JmmNode forAssignment) {
        JmmKind.checkOrThrow(forAssignment, FOR_ASSIGNMENT);

        if (forAssignment.getNumChildren() == 0) {
            return Optional.empty();
        }

        return Optional.of(forAssignment.getChild(0));
    }

    /**
     * Returns the return expression for non-void returns.
     * Use getOptionalReturnExpr() when void returns are possible.
     */
    public static JmmNode getReturnExpr(JmmNode returnStmt) {
        JmmKind.checkOrThrow(returnStmt, RETURN_STMT);
        return returnStmt.getChild(0);
    }

    public static Optional<JmmNode> getOptionalReturnExpr(JmmNode returnStmt) {
        JmmKind.checkOrThrow(returnStmt, RETURN_STMT);

        if (returnStmt.getNumChildren() == 0) {
            return Optional.empty();
        }

        return Optional.of(returnStmt.getChild(0));
    }

    public static Optional<JmmNode> getExprStmtExpr(JmmNode exprStmt) {
        JmmKind.checkOrThrow(exprStmt, EXPR_STMT);

        if (exprStmt.getNumChildren() == 0) {
            return Optional.empty();
        }

        return Optional.of(exprStmt.getChild(0));
    }

    public static JmmNode getIfCondition(JmmNode ifStmt) {
        JmmKind.checkOrThrow(ifStmt, IF_STMT);
        return ifStmt.getChild(0);
    }

    public static JmmNode getIfThenBranch(JmmNode ifStmt) {
        JmmKind.checkOrThrow(ifStmt, IF_STMT);
        return ifStmt.getChild(1);
    }

    public static Optional<JmmNode> getIfElseBranch(JmmNode ifStmt) {
        JmmKind.checkOrThrow(ifStmt, IF_STMT);

        if (ifStmt.getNumChildren() <= 2) {
            return Optional.empty();
        }

        return Optional.of(ifStmt.getChild(2));
    }

    public static JmmNode getWhileCondition(JmmNode whileStmt) {
        JmmKind.checkOrThrow(whileStmt, WHILE_STMT);
        return whileStmt.getChild(0);
    }

    public static JmmNode getWhileBody(JmmNode whileStmt) {
        JmmKind.checkOrThrow(whileStmt, WHILE_STMT);
        return whileStmt.getChild(1);
    }

    public static JmmNode getParenInnerExpr(JmmNode parenExpr) {
        JmmKind.checkOrThrow(parenExpr, PAREN_EXPR);
        return parenExpr.getChild(0);
    }

    public static String getBinaryOp(JmmNode binaryExpr) {
        JmmKind.checkOrThrow(binaryExpr, BINARY_EXPR);
        return binaryExpr.get(JmmAttributes.BINARY_EXPR.OP);
    }

    public static JmmNode getBinaryLeft(JmmNode binaryExpr) {
        JmmKind.checkOrThrow(binaryExpr, BINARY_EXPR);
        return binaryExpr.getChild(0);
    }

    public static JmmNode getBinaryRight(JmmNode binaryExpr) {
        JmmKind.checkOrThrow(binaryExpr, BINARY_EXPR);
        return binaryExpr.getChild(1);
    }

    public static String getUnaryOp(JmmNode unaryExpr) {
        JmmKind.checkOrThrow(unaryExpr, UNARY_EXPR);
        return unaryExpr.get(JmmAttributes.UNARY_EXPR.OP);
    }

    public static JmmNode getUnaryOperand(JmmNode unaryExpr) {
        JmmKind.checkOrThrow(unaryExpr, UNARY_EXPR);
        return unaryExpr.getChild(0);
    }

    public static boolean isMutatingUnaryOp(String op) {
        return "++".equals(op) || "--".equals(op);
    }

    public static boolean replaceIfDifferent(JmmNode oldNode, JmmNode newNode) {
        if (oldNode == newNode) {
            return false;
        }

        oldNode.replace(newNode);
        return true;
    }

    public static void deleteNode(JmmNode node) {
        node.delete();
    }
}