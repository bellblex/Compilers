package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AstUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class StaticContextPass extends AnalysisVisitorWithTable {

    public StaticContextPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(THIS_EXPR, this::visitThisExpr);
        addVisit(VAR_REF_EXPR, this::visitVarRefExpr);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(ARRAY_ASSIGN_STMT, this::visitArrayAssignStmt);
        addVisit(IMPLICIT_CALL_EXPR, this::visitImplicitCallExpr);
    }

    private Void visitThisExpr(JmmNode thisExpr, SymbolTable unused) {
        if (!isInsideStaticMethod(thisExpr)) {
            return null;
        }

        addReport(newError(thisExpr,
                "Cannot use 'this' inside a static method."));

        return null;
    }

    private Void visitVarRefExpr(JmmNode varRefExpr, SymbolTable unused) {
        if (!isInsideStaticMethod(varRefExpr)) {
            return null;
        }

        var name = varRefExpr.get(JmmAttributes.VAR_REF_EXPR.NAME);

        if (!types.isFieldVariable(varRefExpr, name)) {
            return null;
        }

        addReport(newError(varRefExpr,
                "Cannot access instance field '" + name + "' from a static method."));

        return null;
    }

    private Void visitAssignStmt(JmmNode assignStmt, SymbolTable unused) {
        if (!isInsideStaticMethod(assignStmt)) {
            return null;
        }

        var target = assignStmt.get(JmmAttributes.ASSIGN_STMT.VAR);

        if (!types.isFieldVariable(assignStmt, target)) {
            return null;
        }

        addReport(newError(assignStmt,
                "Cannot assign to instance field '" + target + "' from a static method."));

        return null;
    }

    private Void visitArrayAssignStmt(JmmNode arrayAssignStmt, SymbolTable unused) {
        if (!isInsideStaticMethod(arrayAssignStmt)) {
            return null;
        }

        var target = arrayAssignStmt.get(JmmAttributes.ARRAY_ASSIGN_STMT.VAR);

        if (!types.isFieldVariable(arrayAssignStmt, target)) {
            return null;
        }

        addReport(newError(arrayAssignStmt,
                "Cannot assign to instance field '" + target + "' from a static method."));

        return null;
    }

    private Void visitImplicitCallExpr(JmmNode callExpr, SymbolTable unused) {
        if (!isInsideStaticMethod(callExpr)) {
            return null;
        }

        var methodName = callExpr.get(JmmAttributes.IMPLICIT_CALL_EXPR.NAME);

        if (!isDefinitelyInstanceMethodInCurrentClass(callExpr, methodName)) {
            return null;
        }

        addReport(newError(callExpr,
                "Cannot call instance method '" + methodName + "' from a static method without an object."));

        return null;
    }

    private boolean isInsideStaticMethod(JmmNode node) {
        var methodDecl = AstUtils.getCurrentMethodDecl(node);

        if (methodDecl.isEmpty()) {
            return false;
        }

        return AstUtils.isStaticMethodDecl(methodDecl.get());
    }

    private boolean isDefinitelyInstanceMethodInCurrentClass(JmmNode callExpr, String methodName) {
        var classDecl = callExpr.getAncestor(CLASS_DECL);

        if (classDecl.isEmpty()) {
            return false;
        }

        var matchingMethods = classDecl.get().getChildren(METHOD_DECL).stream()
                .filter(methodDecl -> AstUtils.getMethodDeclName(methodDecl).equals(methodName))
                .toList();

        if (matchingMethods.isEmpty()) {
            return false;
        }

        /*
         * If there is a static overload with this name, let MethodCallsAnalysis
         * decide the exact target using the argument types.
         *
         * This pass reports only when every matching method in the current class
         * is an instance method.
         */
        return matchingMethods.stream().noneMatch(AstUtils::isStaticMethodDecl);
    }
}