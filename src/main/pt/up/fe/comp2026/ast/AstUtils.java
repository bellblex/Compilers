package pt.up.fe.comp2026.ast;

import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class AstUtils {

    public static final String STATIC_REF_ATTR = "isStaticRef";

    public static JmmNode getVarDeclTypeNode(JmmNode varDecl) {
        JmmKind.checkOrThrow(varDecl, VAR_DECL);
        return varDecl.getObject(JmmAttributes.VAR_DECL.TYPE_NODE, JmmNode.class);
    }

    public static JmmNode getParamTypeNode(JmmNode param) {
        JmmKind.checkOrThrow(param, PARAM);
        return param.getObject(JmmAttributes.PARAM.TYPE_NODE, JmmNode.class);
    }

    public static List<JmmNode> getNewObjectArgs(JmmNode newObjectExpr) {
        JmmKind.checkOrThrow(newObjectExpr, NEW_OBJECT_EXPR);
        return newObjectExpr.getChildren(EXPR);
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
        return NodeUtils.getRepeatedAttributeCount(arrayInitExpr, JmmAttributes.ARRAY_INIT_EXPR.IS_ARRAY.getKey());
    }

    /**
     * Class fields are direct VarDecl children of ClassDecl.
     *
     * Grammar:
     * classDecl : CLASS name=ID ... '{' (varDecl | methodDecl)* '}'
     */
    public static List<JmmNode> getClassFields(JmmNode classDecl) {
        JmmKind.checkOrThrow(classDecl, CLASS_DECL);
        return classDecl.getChildren(VAR_DECL);
    }

    /**
     * Class methods are direct MethodDecl children of ClassDecl.
     */
    public static List<JmmNode> getClassMethods(JmmNode classDecl) {
        JmmKind.checkOrThrow(classDecl, CLASS_DECL);
        return classDecl.getChildren(METHOD_DECL);
    }

    /**
     * Field/local initializer.
     *
     * Grammar:
     * varDecl : typeNode=type name=ID ('=' expr)? ';'
     *
     * So, if the initializer exists, it is the Expr child of VarDecl.
     */
    public static Optional<JmmNode> getVarDeclInitializer(JmmNode varDecl) {
        JmmKind.checkOrThrow(varDecl, VAR_DECL);

        var exprs = varDecl.getChildren(EXPR);

        if (exprs.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(exprs.get(0));
    }

    /**
     * Method visibility is represented by child nodes:
     *
     * PublicVisibility
     * PrivateVisibility
     * ProtectedVisibility
     *
     * Grammar:
     * methodDecl : visibility? static? returnType=type ...
     */
    public static VisibilityModifier getMethodVisibility(JmmNode methodDecl) {
        JmmKind.checkOrThrow(methodDecl, METHOD_DECL);

        if (!methodDecl.getChildren(PUBLIC_VISIBILITY).isEmpty()) {
            return VisibilityModifier.PUBLIC;
        }

        if (!methodDecl.getChildren(PRIVATE_VISIBILITY).isEmpty()) {
            return VisibilityModifier.PRIVATE;
        }

        if (!methodDecl.getChildren(PROTECTED_VISIBILITY).isEmpty()) {
            return VisibilityModifier.PROTECTED;
        }

        return VisibilityModifier.DEFAULT;
    }

    /**
     * Static is stored as an attribute because of:
     *
     * methodDecl locals[boolean isStatic=false]
     */
    public static boolean isStaticMethod(JmmNode methodDecl) {
        JmmKind.checkOrThrow(methodDecl, METHOD_DECL);
        return NodeUtils.getBooleanAttribute(
                methodDecl,
                JmmAttributes.METHOD_DECL.IS_STATIC.getKey(),
                "false"
        );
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
                + NodeUtils.getRepeatedAttributeCount(
                newArrayExpr,
                JmmAttributes.NEW_ARRAY_EXPR.IS_ARRAY.getKey()
        );
    }

    public static JmmNode getArrayAssignValue(JmmNode arrayAssignStmt) {
        JmmKind.checkOrThrow(arrayAssignStmt, ARRAY_ASSIGN_STMT);

        var exprChildren = arrayAssignStmt.getChildren(EXPR);
        if (exprChildren.isEmpty()) {
            throw new RuntimeException("ArrayAssignStmt has no expression children");
        }

        return exprChildren.get(exprChildren.size() - 1);
    }

    public static Optional<JmmNode> getCurrentMethodDecl(JmmNode node) {
        if (METHOD_DECL.check(node)) {
            return Optional.of(node);
        }

        return node.getAncestor(METHOD_DECL);
    }

    public static String getMethodDeclName(JmmNode methodDecl) {
        JmmKind.checkOrThrow(methodDecl, METHOD_DECL);
        return methodDecl.get(JmmAttributes.METHOD_DECL.NAME);
    }

    public static boolean isStaticMethodDecl(JmmNode methodDecl) {
        JmmKind.checkOrThrow(methodDecl, METHOD_DECL);

        try {
            return methodDecl.getObject(JmmAttributes.METHOD_DECL.IS_STATIC, Boolean.class);
        } catch (Exception ignored) {
            return NodeUtils.getBooleanAttribute(
                    methodDecl,
                    JmmAttributes.METHOD_DECL.IS_STATIC.getKey(),
                    "false"
            );
        }
    }

    public static JmmNode newThisExprLike(JmmNode source) {
        return source.copy(THIS_EXPR);
    }

    public static JmmNode newVarRefExprLike(JmmNode source, String name) {
        var node = source.copy(VAR_REF_EXPR);
        node.put(JmmAttributes.VAR_REF_EXPR.NAME, name);
        return node;
    }

    public static JmmNode newStaticClassRefLike(JmmNode source, String className) {
        var node = newVarRefExprLike(source, className);
        node.put(STATIC_REF_ATTR, Boolean.toString(true));
        return node;
    }

}
