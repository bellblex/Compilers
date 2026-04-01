package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.TypeUtils;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.DO_WHILE_STMT;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.FOR_STMT;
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
        addVisit(DO_WHILE_STMT, this::visitDoWhileStmt);
        addVisit(FOR_STMT, this::visitForStmt);
    }

    private Void visitIfStmt(JmmNode ifStmt, SymbolTable unused) {
        checkConditionExpr(ifStmt.getChild(0), "If condition must have type boolean.");
        return null;
    }

    private Void visitWhileStmt(JmmNode whileStmt, SymbolTable unused) {
        checkConditionExpr(whileStmt.getChild(0), "While condition must have type boolean.");
        return null;
    }

    private Void visitDoWhileStmt(JmmNode doWhileStmt, SymbolTable unused) {
        checkConditionExpr(doWhileStmt.getChild(1), "Do-while condition must have type boolean.");
        return null;
    }

    private Void visitForStmt(JmmNode forStmt, SymbolTable unused) {
        var conditionOpt = forStmt.getChildren().stream()
                .filter(EXPR::check)
                .findFirst();

        // for(;;) allowed ->> missing condition should not error
        if (conditionOpt.isEmpty()) {
            return null;
        }

        checkConditionExpr(conditionOpt.get(), "For condition must have type boolean.");
        return null;
    }

    private void checkConditionExpr(JmmNode condition, String message) {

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
        return type != null && type.equals(TypeUtils.booleanType());
    }
}