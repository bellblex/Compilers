package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.JmmNode;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.ASSIGN_STMT;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.ARRAY_ASSIGN_STMT;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.FOR_ASSIGNMENT;

public class InvalidAssignmentPass extends AnalysisVisitorWithTable {

    public InvalidAssignmentPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(ARRAY_ASSIGN_STMT, this::visitArrayAssignStmt);
        addVisit(FOR_ASSIGNMENT, this::visitForAssignment);
    }

    private Void visitAssignStmt(JmmNode assignStmt, SymbolTable unused) {
        String varName = assignStmt.get("var");

        JmmType leftType = getTypes().getVariableType(assignStmt, varName);
        if (leftType == null) {
            return null;
        }

        JmmNode rightExpr = assignStmt.getChild(0);

        JmmType rightType;
        try {
            rightType = getTypes().getExprType(rightExpr);
        } catch (Exception e) {
            return null;
        }

        if (!getTypes().isAssignable(leftType, rightType)) {
            addReport(newError(assignStmt,
                    "Cannot assign value of type '" + rightType.print()
                            + "' to variable '" + varName
                            + "' of type '" + leftType.print() + "'."));
        }

        return null;
    }

    private Void visitArrayAssignStmt(JmmNode arrayAssignStmt, SymbolTable unused) {
        String varName = arrayAssignStmt.get("var");

        JmmType arrayType = getTypes().getVariableType(arrayAssignStmt, varName);
        if (arrayType == null) {
            return null;
        }

        if (!getTypes().isArray(arrayType)) {
            addReport(newError(arrayAssignStmt,
                    "Variable '" + varName + "' is not an array."));
            return null;
        }

        JmmNode indexExpr = arrayAssignStmt.getChild(0);
        JmmNode valueExpr = arrayAssignStmt.getChild(1);

        JmmType indexType;
        JmmType valueType;

        try {
            indexType = getTypes().getExprType(indexExpr);
            valueType = getTypes().getExprType(valueExpr);
        } catch (Exception e) {
            return null;
        }

        if (!getTypes().isInt(indexType)) {
            addReport(newError(indexExpr, "Array index must have type int."));
        }

        JmmType elementType = getTypes().getArrayElementType(arrayType);
        if (elementType == null) {
            return null;
        }

        if (!getTypes().isAssignable(elementType, valueType)) {
            addReport(newError(valueExpr,
                    "Cannot assign value of type '" + valueType.print()
                            + "' to array element of type '" + elementType.print() + "'."));
        }

        return null;
    }

    private Void visitForAssignment(JmmNode forAssignment, SymbolTable unused) {
        String varName = forAssignment.get("var"); // pode fazer se uma helper porque é basicamente o msmo codigo do assignstmt de cima

        JmmType leftType = getTypes().getVariableType(forAssignment, varName);
        if (leftType == null) {
            return null;
        }

        JmmNode rightExpr = forAssignment.getChild(0);

        JmmType rightType;
        try {
            rightType = getTypes().getExprType(rightExpr);
        } catch (Exception e) {
            return null;
        }

        if (!getTypes().isAssignable(leftType, rightType)) {
            addReport(newError(forAssignment,
                    "Cannot assign value of type '" + rightType.print()
                            + "' to variable '" + varName
                            + "' of type '" + leftType.print() + "'."));
        }

        return null;
    }
}

