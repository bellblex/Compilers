package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.analysis.AnalysisVisitorWithTable;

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

        JmmType leftType;
        JmmType rightType;

        try {
            leftType = getTypes().getExprType(left);
            rightType = getTypes().getExprType(right);
        } catch (Exception e) {
            return null;
        }

        if (leftType == null || rightType == null) return null;

        switch (op) {
            case "+", "-", "*", "/", "%" -> {
                if (!isInt(leftType) || !isInt(rightType)) {
                    addReport(newError(binaryExpr,
                            "Operator '" + op + "' requires operands of type int."));
                }
            }

            case "<", ">", "<=", ">=" -> {
                if (!isInt(leftType) || !isInt(rightType)) {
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
                if (!isBoolean(leftType) || !isBoolean(rightType)) {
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

        JmmType operandType;
        try {
            operandType = getTypes().getExprType(operand);
        } catch (Exception e) {
            return null;
        }

        if (operandType == null) return null;

        switch (op) {
            case "!" -> {
                if (!isBoolean(operandType)) {
                    addReport(newError(unaryExpr,
                            "Operator '!' requires an operand of type boolean."));
                }
            }

            case "+", "-", "++", "--" -> {
                if (!isInt(operandType)) {
                    addReport(newError(unaryExpr,
                            "Operator '" + op + "' requires an operand of type int."));
                }
            }
        }

        return null;
    }

    private boolean isInt(JmmType type) {
        return type != null && type.equals(getTypes().intType());
    }

    private boolean isBoolean(JmmType type) {
        return type != null && type.equals(getTypes().booleanType());
    }
}