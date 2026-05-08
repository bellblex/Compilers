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

    public StaticContextPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(THIS_EXPR, this::visitThisExpr);
        addVisit(VAR_REF_EXPR, this::visitVarRefExpr);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(ARRAY_ASSIGN_STMT, this::visitArrayAssignStmt);
        addVisit(FOR_ASSIGNMENT, this::visitForAssignment);
    }

    private Void visitThisExpr(JmmNode thisExpr, SymbolTable unused) {
        if (isInsideStaticMethod(thisExpr)) {
            addReport(newError(thisExpr, "Cannot use 'this' in a static method."));
        }

        return null;
    }

    private Void visitVarRefExpr(JmmNode varRefExpr, SymbolTable unused) {
        if (isInsideStaticMethod(varRefExpr) && isFieldAccess(varRefExpr, varRefExpr.get("name"))) {
            addReport(newError(varRefExpr,
                    "Cannot access instance field '" + varRefExpr.get("name") + "' from a static method."));
        }

        return null;
    }

    private Void visitAssignStmt(JmmNode assignStmt, SymbolTable unused) {
        return visitAssignment(assignStmt);
    }

    private Void visitArrayAssignStmt(JmmNode arrayAssignStmt, SymbolTable unused) {
        return visitAssignment(arrayAssignStmt);
    }

    private Void visitForAssignment(JmmNode forAssignment, SymbolTable unused) {
        return visitAssignment(forAssignment);
    }

    private Void visitAssignment(JmmNode assignment) {
        checkAssignedName(assignment, assignment.get("var"));
        return null;
    }

    private void checkAssignedName(JmmNode node, String name) {
        if (isInsideStaticMethod(node) && isFieldAccess(node, name)) {
            addReport(newError(node,
                    "Cannot assign to instance field '" + name + "' from a static method."));
        }
    }

    private boolean isFieldAccess(JmmNode context, String name) {
        return types.getVariableAccessType(context, name) == AccessType.FIELD;
    }

    private boolean isInsideStaticMethod(JmmNode node) {
        var method = node.getAncestor(METHOD_DECL);
        return method.isPresent() && AstUtils.isStaticMethod(method.get());
    }
}
