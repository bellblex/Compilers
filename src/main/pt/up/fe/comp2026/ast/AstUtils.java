package pt.up.fe.comp2026.ast;

import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class AstUtils {

    public static JmmNode getVarDeclTypeNode(JmmNode varDecl) {
        JmmKind.checkOrThrow(varDecl, VAR_DECL);
        return varDecl.getObject(JmmAttributes.VAR_DECL.TYPE_NODE, JmmNode.class);
    }

    public static JmmNode getParamTypeNode(JmmNode param) {
        JmmKind.checkOrThrow(param, PARAM);
        return param.getObject(JmmAttributes.PARAM.TYPE_NODE, JmmNode.class);
    }

    public static JmmNode getMethodReturnTypeNode(JmmNode methodDecl) {
        JmmKind.checkOrThrow(methodDecl, METHOD_DECL);
        return methodDecl.getObject(JmmAttributes.METHOD_DECL.RETURN_TYPE, JmmNode.class);
    }

    public static int getTypeDimensions(JmmNode typeNode) {
        JmmKind.checkOrThrow(typeNode, TYPE);
        return NodeUtils.getRepeatedAttributeCount(typeNode, JmmAttributes.TYPE.IS_ARRAY.getKey());
    }

    public static int getArrayInitDimensions(JmmNode arrayInitExpr) {
        JmmKind.checkOrThrow(arrayInitExpr, ARRAY_INIT_EXPR);
        return NodeUtils.getRepeatedAttributeCount(arrayInitExpr, "isArray");
    }

    public static Optional<JmmNode> getCallTarget(JmmNode callExpr) {
        if (METHOD_CALL_EXPR.check(callExpr)) {
            return Optional.of(callExpr.getChild(0));
        }

        if (IMPLICIT_CALL_EXPR.check(callExpr)) {
            return Optional.empty();
        }

        throw new RuntimeException("Expected call expression, got: " + callExpr.getKind());
    }

    public static String getCallMethodName(JmmNode callExpr) {
        if (METHOD_CALL_EXPR.check(callExpr)) {
            return callExpr.get(JmmAttributes.METHOD_CALL_EXPR.METHOD);
        }

        if (IMPLICIT_CALL_EXPR.check(callExpr)) {
            return callExpr.get(JmmAttributes.IMPLICIT_CALL_EXPR.NAME);
        }

        throw new RuntimeException("Expected call expression, got: " + callExpr.getKind());
    }

    public static List<JmmNode> getCallArgs(JmmNode callExpr) {
        if (METHOD_CALL_EXPR.check(callExpr)) {
            if (callExpr.getNumChildren() <= 1) {
                return Collections.emptyList();
            }

            return callExpr.getChildren().subList(1, callExpr.getNumChildren());
        }

        if (IMPLICIT_CALL_EXPR.check(callExpr)) {
            return callExpr.getChildren();
        }

        throw new RuntimeException("Expected call expression, got: " + callExpr.getKind());
    }

    public static JmmNode getMethodCallTarget(JmmNode methodCallExpr) {
        JmmKind.checkOrThrow(methodCallExpr, METHOD_CALL_EXPR);
        return methodCallExpr.getChild(0);
    }

    public static List<JmmNode> getMethodCallArgs(JmmNode methodCallExpr) {
        JmmKind.checkOrThrow(methodCallExpr, METHOD_CALL_EXPR);

        if (methodCallExpr.getNumChildren() <= 1) {
            return Collections.emptyList();
        }

        return methodCallExpr.getChildren().subList(1, methodCallExpr.getNumChildren());
    }

    public static JmmNode getArrayAccessBase(JmmNode arrayAccessExpr) {
        JmmKind.checkOrThrow(arrayAccessExpr, ARRAY_ACCESS_EXPR);
        return arrayAccessExpr.getChild(0);
    }

    public static JmmNode getArrayAccessIndex(JmmNode arrayAccessExpr) {
        JmmKind.checkOrThrow(arrayAccessExpr, ARRAY_ACCESS_EXPR);
        return arrayAccessExpr.getChild(1);
    }

    public static List<JmmNode> getNewArrayDimensionExprs(JmmNode newArrayExpr) {
        JmmKind.checkOrThrow(newArrayExpr, NEW_ARRAY_EXPR);
        return newArrayExpr.getChildren(EXPR);
    }

    public static List<JmmNode> getArrayInitElements(JmmNode arrayInitExpr) {
        JmmKind.checkOrThrow(arrayInitExpr, ARRAY_INIT_EXPR);
        return arrayInitExpr.getChildren(EXPR);
    }

    public static List<JmmNode> getArrayAssignIndexes(JmmNode arrayAssignStmt) {
        JmmKind.checkOrThrow(arrayAssignStmt, ARRAY_ASSIGN_STMT);

        var exprChildren = arrayAssignStmt.getChildren(EXPR);
        if (exprChildren.size() < 2) {
            return Collections.emptyList();
        }

        return exprChildren.subList(0, exprChildren.size() - 1);
    }

    public static int getNewArrayTotalDimensions(JmmNode newArrayExpr) {
        JmmKind.checkOrThrow(newArrayExpr, NEW_ARRAY_EXPR);
        return getNewArrayDimensionExprs(newArrayExpr).size()
                + NodeUtils.getRepeatedAttributeCount(newArrayExpr, "isArray");
    }

    public static JmmNode getArrayAssignValue(JmmNode arrayAssignStmt) {
        JmmKind.checkOrThrow(arrayAssignStmt, ARRAY_ASSIGN_STMT);

        var exprChildren = arrayAssignStmt.getChildren(EXPR);
        if (exprChildren.isEmpty()) {
            throw new RuntimeException("ArrayAssignStmt has no expression children");
        }

        return exprChildren.get(exprChildren.size() - 1);
    }
}