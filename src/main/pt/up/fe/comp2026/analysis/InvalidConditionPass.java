package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.analysis.AnalysisVisitorWithTable;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.IF_STMT;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.WHILE_STMT;

public class InvalidConditionPass extends AnalysisVisitorWithTable {

    public InvalidConditionPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(IF_STMT, this::visitIfStmt);
        addVisit(WHILE_STMT, this::visitWhileStmt);
    }

    private Void visitIfStmt(JmmNode ifStmt, SymbolTable unused) {
        checkCondition(ifStmt, "If condition must have type boolean.");
        return null;
    }

    private Void visitWhileStmt(JmmNode whileStmt, SymbolTable unused) {
        checkCondition(whileStmt, "While condition must have type boolean.");
        return null;
    }

    private void checkCondition(JmmNode stmt, String message) {
        JmmNode condition = stmt.getChild(0);

        JmmType conditionType;
        try {
            conditionType = getTypes().getExprType(condition);
        } catch (Exception e) {
            return;
        }

        if (!isBoolean(conditionType)) {
            addReport(newError(condition, message));
        }
    }

    private boolean isBoolean(JmmType type) {
        return type != null && type.equals(getTypes().booleanType());
    }
}