package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AccessType;
import pt.up.fe.comp2026.ast.AstUtils;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.ARRAY_ASSIGN_STMT;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.ASSIGN_STMT;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.FOR_ASSIGNMENT;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_DECL;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.THIS_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.VAR_REF_EXPR;

public class StaticContextPass extends AnalysisVisitorWithTable {

    private boolean insideStaticMethod;

    public StaticContextPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(THIS_EXPR, this::visitThisExpr);
        addVisit(VAR_REF_EXPR, this::visitVarRefExpr);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(ARRAY_ASSIGN_STMT, this::visitArrayAssignStmt);
        addVisit(FOR_ASSIGNMENT, this::visitForAssignment);
    }

    private Void visitMethodDecl(JmmNode methodDecl, SymbolTable unused) {
        insideStaticMethod = AstUtils.isStaticMethod(methodDecl);
        return null;
    }

    private Void visitThisExpr(JmmNode thisExpr, SymbolTable unused) {
        if (insideStaticMethod) {
            addReport(newError(thisExpr, "Cannot use 'this' in a static method."));
        }

        return null;
    }

    private Void visitVarRefExpr(JmmNode varRefExpr, SymbolTable unused) {
        if (insideStaticMethod && isFieldAccess(varRefExpr, varRefExpr.get("name"))) {
            addReport(newError(varRefExpr,
                    "Cannot access instance field '" + varRefExpr.get("name") + "' from a static method."));
        }

        return null;
    }

    private Void visitAssignStmt(JmmNode assignStmt, SymbolTable unused) {
        checkAssignedName(assignStmt, assignStmt.get("var"));
        return null;
    }

    private Void visitArrayAssignStmt(JmmNode arrayAssignStmt, SymbolTable unused) {
        checkAssignedName(arrayAssignStmt, arrayAssignStmt.get("var"));
        return null;
    }

    private Void visitForAssignment(JmmNode forAssignment, SymbolTable unused) {
        checkAssignedName(forAssignment, forAssignment.get("var"));
        return null;
    }

    private void checkAssignedName(JmmNode node, String name) {
        if (insideStaticMethod && isFieldAccess(node, name)) {
            addReport(newError(node,
                    "Cannot assign to instance field '" + name + "' from a static method."));
        }
    }

    private boolean isFieldAccess(JmmNode context, String name) {
        return types.getVariableAccessType(context, name) == AccessType.FIELD;
    }
}
