package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AstUtils;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.ARRAY_ACCESS_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.ARRAY_INIT_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.LENGTH_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.NEW_ARRAY_EXPR;

public class ArrayPass extends AnalysisVisitorWithTable {

    public ArrayPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(ARRAY_ACCESS_EXPR, this::visitArrayAccessExpr);
        addVisit(NEW_ARRAY_EXPR, this::visitNewArrayExpr);
        addVisit(ARRAY_INIT_EXPR, this::visitArrayInitExpr);
        addVisit(LENGTH_EXPR, this::visitLengthExpr);
    }

    private Void visitArrayAccessExpr(JmmNode arrayAccessExpr, SymbolTable unused) {
        JmmNode baseExpr = AstUtils.getArrayAccessBase(arrayAccessExpr);
        JmmNode indexExpr = AstUtils.getArrayAccessIndex(arrayAccessExpr);

        JmmType baseType = getTypes().safeGetExprType(baseExpr);
        JmmType indexType = getTypes().safeGetExprType(indexExpr);

        if (baseType == null || indexType == null) {
            return null;
        }

        if (!getTypes().isArray(baseType)) {
            addReport(newError(baseExpr,
                    "Array access must be done over an array expression."));
            return null;
        }

        if (!getTypes().isInt(indexType)) {
            addReport(newError(indexExpr,
                    "Array index must have type int."));
        }

        return null;
    }

    private Void visitNewArrayExpr(JmmNode newArrayExpr, SymbolTable unused) {
        for (JmmNode dimExpr : AstUtils.getNewArrayDimensionExprs(newArrayExpr)) {
            JmmType dimType = getTypes().safeGetExprType(dimExpr);

            if (dimType == null) {
                return null;
            }

            if (!getTypes().isInt(dimType)) {
                addReport(newError(dimExpr,
                        "Array dimension expression must have type int."));
            }
        }

        return null;
    }

    private Void visitArrayInitExpr(JmmNode arrayInitExpr, SymbolTable unused) {
        JmmType arrayType = getTypes().safeGetExprType(arrayInitExpr);
        if (arrayType == null) {
            return null;
        }

        JmmType expectedElementType = getTypes().getArrayElementType(arrayType);
        if (expectedElementType == null) {
            return null;
        }

        for (JmmNode elementExpr : AstUtils.getArrayInitElements(arrayInitExpr)) {
            JmmType elementType = getTypes().safeGetExprType(elementExpr);

            if (elementType == null) {
                continue;
            }

            if (!getTypes().isAssignable(expectedElementType, elementType)) {
                addReport(newError(elementExpr,
                        "Array initializer element has type '" + elementType.print()
                                + "' but expected '" + expectedElementType.print() + "'."));
            }
        }

        return null;
    }

    private Void visitLengthExpr(JmmNode lengthExpr, SymbolTable unused) {
        JmmNode targetExpr = lengthExpr.getChild(0);
        JmmType targetType = getTypes().safeGetExprType(targetExpr);

        if (targetType == null) {
            return null;
        }

        if (!getTypes().isArray(targetType)) {
            addReport(newError(lengthExpr,
                    "The '.length' operator can only be used on arrays."));
        }

        return null;
    }
}