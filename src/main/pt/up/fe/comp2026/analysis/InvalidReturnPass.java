package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.analysis.AnalysisVisitorWithTable;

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
        var signature = getTypes().getMethodDeclSignature(methodDecl);
        Optional<MethodSymbol> methodOpt = table.getMethod(signature);

        if (methodOpt.isEmpty()) {
            return null;
        }

        MethodSymbol method = methodOpt.get();
        JmmType returnType = method.returnType();

        if (isVoid(returnType)) {
            return null;
        }

        if (!containsReturn(methodDecl)) {
            addReport(newError(methodDecl,
                    "Non-void method must have a return statement."));
        }

        return null;
    }

    private Void visitReturnStmt(JmmNode returnStmt, SymbolTable unused) {
        Optional<MethodSymbol> currentMethodOpt = getTypes().getCurrentMethod(returnStmt);

        if (currentMethodOpt.isEmpty()) {
            return null;
        }

        MethodSymbol currentMethod = currentMethodOpt.get();
        JmmType returnType = currentMethod.returnType();

        boolean hasExpr = returnStmt.getNumChildren() > 0;

        // Special case: main must not have any return statement
        if ("main".equals(currentMethod.name())) {
            addReport(newError(returnStmt,
                    "Main method must not contain a return statement."));
            return null;
        }

        if (isVoid(returnType)) {
            if (hasExpr) {
                addReport(newError(returnStmt,
                        "Void method cannot return a value."));
            }
            return null;
        }

        if (!hasExpr) {
            addReport(newError(returnStmt,
                    "Non-void method must return a value."));
            return null;
        }

        JmmNode expr = returnStmt.getChild(0);

        JmmType exprType;
        try {
            exprType = getTypes().getExprType(expr);
        } catch (Exception e) {
            return null;
        }

        if (!getTypes().isAssignable(returnType, exprType)) {
            addReport(newError(returnStmt,
                    "Return type mismatch: expected '" + safeType(returnType)
                            + "' but found '" + safeType(exprType) + "'."));
        }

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
        return type != null && "void".equals(type.print());
    }

    private String safeType(JmmType type) {
        return type == null ? "<unknown>" : type.print();
    }
}