package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AstUtils;

import java.util.List;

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
        JmmNode rightExpr = assignStmt.getChild(0);

        checkSimpleAssignment(assignStmt, varName, rightExpr);
        return null;
    }

    private Void visitForAssignment(JmmNode forAssignment, SymbolTable unused) {
        String varName = forAssignment.get("var");
        JmmNode rightExpr = forAssignment.getChild(0);

        checkSimpleAssignment(forAssignment, varName, rightExpr);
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

        List<JmmNode> indexExprs = AstUtils.getArrayAssignIndexes(arrayAssignStmt);
        JmmNode valueExpr = AstUtils.getArrayAssignValue(arrayAssignStmt);

        for (JmmNode indexExpr : indexExprs) {
            JmmType indexType = getTypes().safeGetExprType(indexExpr);
            if (indexType == null) {
                return null;
            }

            if (!getTypes().isInt(indexType)) {
                addReport(newError(indexExpr, "Array index must have type int."));
            }
        }

        JmmType targetType = getTypes().peelArrayDimensions(arrayType, indexExprs.size());
        if (targetType == null) {
            addReport(newError(arrayAssignStmt,
                    "Too many indices used when assigning to array '" + varName + "'."));
            return null;
        }

        JmmType valueType = getTypes().safeGetExprType(valueExpr);
        if (valueType == null) {
            return null;
        }

        if (!getTypes().isAssignable(targetType, valueType)) {
            addReport(newError(valueExpr,
                    "Cannot assign value of type '" + valueType.print()
                            + "' to array target of type '" + targetType.print() + "'."));
        }

        return null;
    }

    private void checkSimpleAssignment(JmmNode assignmentNode, String varName, JmmNode rightExpr) {
        JmmType leftType = getTypes().getVariableType(assignmentNode, varName);
        if (leftType == null) {
            return;
        }

        JmmType rightType = getTypes().safeGetExprType(rightExpr);
        if (rightType == null) {
            return;
        }

        if (!getTypes().isAssignable(leftType, rightType)) {
            addReport(newError(assignmentNode,
                    "Cannot assign value of type '" + rightType.print()
                            + "' to variable '" + varName
                            + "' of type '" + leftType.print() + "'."));
        }
    }
}