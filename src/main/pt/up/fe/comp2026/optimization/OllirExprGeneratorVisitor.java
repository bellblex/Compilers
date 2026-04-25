package pt.up.fe.comp2026.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.TypeUtils;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends AJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String END_STMT = ";\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;

    public OllirExprGeneratorVisitor(SymbolTable table, OptUtils ollirTypes) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = ollirTypes;
    }

    @Override
    protected void buildVisitor() {
        addVisit(VAR_REF_EXPR, this::visitVarRef);
        addVisit(BINARY_EXPR, this::visitBinExpr);
        addVisit(INTEGER_LITERAL, this::visitInteger);
        addVisit(BOOLEAN_LITERAL, this::visitBoolean);
        addVisit(PAREN_EXPR, this::visitParen);
    }

    private OllirExprResult visitInteger(JmmNode node, Void unused) {
        var intType = TypeUtils.intType();
        String ollirIntType = ollirTypes.toOllirType(intType);
        String code = node.get("value") + ollirIntType;

        return new OllirExprResult(code);
    }

    private OllirExprResult visitBoolean(JmmNode node, Void unused) {
        var boolType = TypeUtils.booleanType();
        String ollirBoolType = ollirTypes.toOllirType(boolType);

        /*
         * OLLIR booleans are commonly represented as 1.bool and 0.bool.
         */
        String value = node.get("value").equals("true") ? "1" : "0";

        return new OllirExprResult(value + ollirBoolType);
    }

    private OllirExprResult visitParen(JmmNode node, Void unused) {
        return visit(node.getChild(0));
    }

    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {
        var op = node.get("op");

        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));

        StringBuilder computation = new StringBuilder();

        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());

        JmmType resultType = types.getExprType(node);
        String resultOllirType = ollirTypes.toOllirType(resultType);

        String code = ollirTypes.nextTemp() + resultOllirType;

        computation.append(code)
                .append(SPACE)
                .append(ollirTypes.assignOp(resultType))
                .append(SPACE)
                .append(lhs.getCode())
                .append(SPACE)
                .append(op)
                .append(getBinaryOperatorType(node))
                .append(SPACE)
                .append(rhs.getCode())
                .append(END_STMT);

        return new OllirExprResult(code, computation.toString());
    }

    private String getBinaryOperatorType(JmmNode node) {
        var op = node.get("op");

        /*
         * For arithmetic and comparison operators, OLLIR operator type usually follows
         * the operand type.
         *
         * Examples:
         *   1.i32 +.i32 2.i32
         *   a.i32 <.i32 b.i32
         *
         * For boolean operators:
         *   a.bool &&.bool b.bool
         */
        if (op.equals("&&") || op.equals("||")) {
            return ollirTypes.toOllirType(TypeUtils.booleanType());
        }

        var lhsType = types.getExprType(node.getChild(0));
        return ollirTypes.toOllirType(lhsType);
    }

    private OllirExprResult visitVarRef(JmmNode node, Void unused) {
        var rawName = node.get("name");
        var safeName = ollirTypes.sanitizeId(rawName);

        JmmType type = types.getExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        String code = safeName + ollirType;

        /*
         * Local variables and params can be used directly:
         *
         *   x.i32
         *
         * Fields need getfield:
         *
         *   tmp0.i32 :=.i32 getfield(this, x.i32).i32;
         */
        if (types.isFieldAccess(node, rawName)) {
            String temp = ollirTypes.nextTemp() + ollirType;

            StringBuilder computation = new StringBuilder();

            computation.append(temp)
                    .append(SPACE)
                    .append(ollirTypes.assignOp(type))
                    .append(SPACE)
                    .append("getfield(this, ")
                    .append(code)
                    .append(")")
                    .append(ollirType)
                    .append(END_STMT);

            return new OllirExprResult(temp, computation.toString());
        }

        return new OllirExprResult(code);
    }
}