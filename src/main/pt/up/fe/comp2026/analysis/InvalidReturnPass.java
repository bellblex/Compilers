package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_DECL;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.RETURN_STMT;

public class InvalidReturnPass extends AnalysisVisitorWithTable {

    public InvalidReturnPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(RETURN_STMT, this::visitReturnStmt);
    }

    private Void visitMethodDecl(JmmNode methodDecl, SymbolTable unused) {
        System.out.println("[DEBUG] entered visitMethodDecl");
        System.out.println("[DEBUG] methodDecl kind = " + methodDecl.getKind());

        var signature = getTypes().getMethodDeclSignature(methodDecl);
        System.out.println("[DEBUG] computed signature = " + signature);

        Optional<MethodSymbol> methodOpt = table.getMethod(signature);
        System.out.println("[DEBUG] method found in table? " + methodOpt.isPresent());

        if (methodOpt.isEmpty()) {
            System.out.println("[DEBUG] leaving visitMethodDecl: method not found");
            return null;
        }

        MethodSymbol method = methodOpt.get();
        JmmType returnType = method.returnType();

        System.out.println("[DEBUG] method name = " + method.name());
        System.out.println("[DEBUG] method returnType = " + safeType(returnType));
        System.out.println("[DEBUG] isVoid(returnType) = " + isVoid(returnType));

        if (isVoid(returnType)) {
            System.out.println("[DEBUG] void method, skipping containsReturn check");
            return null;
        }

        boolean hasReturn = containsReturn(methodDecl);
        System.out.println("[DEBUG] containsReturn(methodDecl) = " + hasReturn);

        if (!hasReturn) {
            System.out.println("[DEBUG] reporting: non-void method without return");
            addReport(newError(methodDecl,
                    "Non-void method must have a return statement."));
        }

        System.out.println("[DEBUG] leaving visitMethodDecl");
        return null;
    }

    private Void visitReturnStmt(JmmNode returnStmt, SymbolTable unused) {
        System.out.println("[DEBUG] entered visitReturnStmt");
        System.out.println("[DEBUG] returnStmt kind = " + returnStmt.getKind());
        System.out.println("[DEBUG] returnStmt numChildren = " + returnStmt.getNumChildren());

        Optional<MethodSymbol> currentMethodOpt = getTypes().getCurrentMethod(returnStmt);
        System.out.println("[DEBUG] currentMethod found? " + currentMethodOpt.isPresent());

        if (currentMethodOpt.isEmpty()) {
            System.out.println("[DEBUG] leaving visitReturnStmt: current method not found");
            return null;
        }

        MethodSymbol currentMethod = currentMethodOpt.get();
        JmmType returnType = currentMethod.returnType();

        System.out.println("[DEBUG] currentMethod name = " + currentMethod.name());
        System.out.println("[DEBUG] currentMethod returnType = " + safeType(returnType));
        System.out.println("[DEBUG] isVoid(returnType) = " + isVoid(returnType));

        boolean hasExpr = returnStmt.getNumChildren() > 0;
        System.out.println("[DEBUG] hasExpr = " + hasExpr);

        if (isVoid(returnType)) {
            System.out.println("[DEBUG] branch = void method");

            if (hasExpr) {
                System.out.println("[DEBUG] reporting: void method cannot return a value");
                addReport(newError(returnStmt,
                        "Void method cannot return a value."));
            } else {
                System.out.println("[DEBUG] bare return in void method accepted");
            }

            System.out.println("[DEBUG] leaving visitReturnStmt");
            return null;
        }

        System.out.println("[DEBUG] branch = non-void method");

        if (!hasExpr) {
            System.out.println("[DEBUG] reporting: non-void method must return a value");
            addReport(newError(returnStmt,
                    "Non-void method must return a value."));
            System.out.println("[DEBUG] leaving visitReturnStmt");
            return null;
        }

        JmmNode expr = returnStmt.getChild(0);
        System.out.println("[DEBUG] return expr kind = " + expr.getKind());

        JmmType exprType;
        try {
            exprType = getTypes().getExprType(expr);
            System.out.println("[DEBUG] exprType = " + safeType(exprType));
        } catch (Exception e) {
            System.out.println("[DEBUG] exception while getting expr type: " + e.getClass().getSimpleName()
                    + " - " + e.getMessage());
            System.out.println("[DEBUG] leaving visitReturnStmt");
            return null;
        }

        boolean assignable = getTypes().isAssignable(returnType, exprType);
        System.out.println("[DEBUG] isAssignable(expected=" + safeType(returnType)
                + ", found=" + safeType(exprType) + ") = " + assignable);

        if (!assignable) {
            System.out.println("[DEBUG] reporting: return type mismatch");
            addReport(newError(returnStmt,
                    "Return type mismatch: expected '" + safeType(returnType)
                            + "' but found '" + safeType(exprType) + "'."));
        }

        System.out.println("[DEBUG] leaving visitReturnStmt");
        return null;
    }

    private boolean containsReturn(JmmNode node) {
        if (RETURN_STMT.check(node)) {
            return true;
        }

        for (JmmNode child : node.getChildren()) {
            if (containsReturn(child)) {
                return true;
            }
        }

        return false;
    }

    private boolean isVoid(JmmType type) {
        return type != null && type.equals(JmmPrimitiveType.VOID);
    }

    private String safeType(JmmType type) {
        return type == null ? "<unknown>" : type.print();
    }
}