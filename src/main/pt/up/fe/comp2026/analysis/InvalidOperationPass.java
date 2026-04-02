package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.JmmNode;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.BINARY_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.UNARY_EXPR;

public class InvalidOperationPass extends AnalysisVisitorWithTable {

    public InvalidOperationPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(BINARY_EXPR, this::visitBinaryExpr);
        addVisit(UNARY_EXPR, this::visitUnaryExpr);
    }

    private Void visitBinaryExpr(JmmNode binaryExpr, SymbolTable unused) {
        String op = binaryExpr.get("op");

        JmmNode left = binaryExpr.getChild(0);
        JmmNode right = binaryExpr.getChild(1);

        JmmType leftType = getTypes().safeGetExprType(left);
        JmmType rightType = getTypes().safeGetExprType(right);

        if (leftType == null || rightType == null) {
            return null;
        }

        switch (op) {
            case "+", "-", "*", "/", "%" -> {
                if (!getTypes().isInt(leftType) || !getTypes().isInt(rightType)) {
                    addReport(newError(binaryExpr,
                            "Operator '" + op + "' requires operands of type int."));
                }
            }

            case "<", ">", "<=", ">=" -> {
                if (!getTypes().isInt(leftType) || !getTypes().isInt(rightType)) {
                    addReport(newError(binaryExpr,
                            "Operator '" + op + "' requires operands of type int."));
                }
            }

            case "==", "!=" -> {
                if (!leftType.equals(rightType)) {
                    addReport(newError(binaryExpr,
                            "Operator '" + op + "' requires operands of the same type."));
                }
            }

            case "&&", "||" -> {
                if (!getTypes().isBoolean(leftType) || !getTypes().isBoolean(rightType)) {
                    addReport(newError(binaryExpr,
                            "Operator '" + op + "' requires operands of type boolean."));
                }
            }
        }

        return null;
    }

    private Void visitUnaryExpr(JmmNode unaryExpr, SymbolTable unused) {
        String op = unaryExpr.get("op");
        JmmNode operand = unaryExpr.getChild(0);

        JmmType operandType = getTypes().safeGetExprType(operand);
        if (operandType == null) {
            return null;
        }

        switch (op) {
            case "!" -> {
                if (!getTypes().isBoolean(operandType)) {
                    addReport(newError(unaryExpr,
                            "Operator '!' requires an operand of type boolean."));
                }
            }

            case "+", "-", "++", "--" -> {
                if (!getTypes().isInt(operandType)) {
                    addReport(newError(unaryExpr,
                            "Operator '" + op + "' requires an operand of type int."));
                }
            }
        }

        return null;
    }
}