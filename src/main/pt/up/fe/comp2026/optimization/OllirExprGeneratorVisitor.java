package pt.up.fe.comp2026.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AstUtils;
import pt.up.fe.comp2026.ast.TypeUtils;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends AJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String END_STMT = ";\n";

    private final TypeUtils types;
    private final OptUtils ollirTypes;
    public OllirExprGeneratorVisitor(SymbolTable table, OptUtils ollirTypes) {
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
        addVisit(NEW_OBJECT_EXPR, this::visitNewObject);
        addVisit(THIS_EXPR, this::visitThis);
        addVisit(METHOD_CALL_EXPR, this::visitMethodCall);
        // include both array operations and unary expressions
        addVisit(NEW_ARRAY_EXPR, this::visitNewArray);
        addVisit(ARRAY_ACCESS_EXPR, this::visitArrayAccess);
        addVisit(LENGTH_EXPR, this::visitArrayLength);
        addVisit(UNARY_EXPR, this::visitUnaryExpr);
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
                                    package pt.up.fe.comp2026.optimization;

                                    import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
                                    import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
                                    import pt.up.fe.comp.jmm.ast.AJmmVisitor;
                                    import pt.up.fe.comp.jmm.ast.JmmNode;
                                    import pt.up.fe.comp2026.ast.AstUtils;
                                    import pt.up.fe.comp2026.ast.TypeUtils;

                                    import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

                                    /**
                                     * Generates OLLIR code from JmmNodes that are expressions.
                                     */
                                    public class OllirExprGeneratorVisitor extends AJmmVisitor<Void, OllirExprResult> {

                                        private static final String SPACE = " ";
                                        private static final String END_STMT = ";\n";

                                        private final TypeUtils types;
                                        private final OptUtils ollirTypes;

                                        public OllirExprGeneratorVisitor(SymbolTable table, OptUtils ollirTypes) {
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
                                            addVisit(NEW_OBJECT_EXPR, this::visitNewObject);
                                            addVisit(THIS_EXPR, this::visitThis);
                                            addVisit(METHOD_CALL_EXPR, this::visitMethodCall);
                                            addVisit(NEW_ARRAY_EXPR, this::visitNewArray);
                                            addVisit(ARRAY_ACCESS_EXPR, this::visitArrayAccess);
                                            addVisit(LENGTH_EXPR, this::visitArrayLength);
                                            addVisit(UNARY_EXPR, this::visitUnaryExpr);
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

                                            String value = node.get("value").equals("true") ? "1" : "0";

                                            return new OllirExprResult(value + ollirBoolType);
                                        }

                                        private OllirExprResult visitParen(JmmNode node, Void unused) {
                                            return visit(node.getChild(0));
                                        }

                                        private OllirExprResult visitThis(JmmNode node, Void unused) {
                                            JmmType type = types.getExprType(node);
                                            String ollirType = ollirTypes.toOllirType(type);

                                            return new OllirExprResult("this" + ollirType);
                                        }

                                        private OllirExprResult visitMethodCall(JmmNode node, Void unused) {
                                            var target = visit(AstUtils.getMethodCallTarget(node));

                                            var methodName = ollirTypes.sanitizeId(AstUtils.getCallMethodName(node));

                                            var args = AstUtils.getMethodCallArgs(node);

                                            StringBuilder computation = new StringBuilder();

                                            computation.append(target.getComputation());

                                            StringBuilder argsCode = new StringBuilder();

                                            for (var arg : args) {
                                                var argResult = visit(arg);
                                                computation.append(argResult.getComputation());
                                                if (!argsCode.isEmpty()) argsCode.append(", ");
                                                argsCode.append(argResult.getCode());
                                            }

                                            JmmType returnType = types.getExprType(node);
                                            String returnOllirType = ollirTypes.toOllirType(returnType);

                                            String temp = ollirTypes.nextTemp() + returnOllirType;

                                            computation.append(temp)
                                                    .append(SPACE)
                                                    .append(ollirTypes.assignOp(returnType))
                                                    .append(SPACE)
                                                    .append("invokevirtual(")
                                                    .append(target.getCode())
                                                    .append(", \"")
                                                    .append(methodName)
                                                    .append("\"");

                                            if (!argsCode.isEmpty()) {
                                                computation.append(", ").append(argsCode);
                                            }

                                            computation.append(")")
                                                    .append(returnOllirType)
                                                    .append(END_STMT);

                                            return new OllirExprResult(temp, computation.toString());
                                        }

                                        private OllirExprResult visitNewObject(JmmNode node, Void unused) {
                                            var className = ollirTypes.sanitizeId(node.get("name"));

                                            JmmType type = types.getExprType(node);
                                            String ollirType = ollirTypes.toOllirType(type);

                                            String temp = ollirTypes.nextTemp() + ollirType;

                                            StringBuilder computation = new StringBuilder();

                                            var args = AstUtils.getNewObjectArgs(node);

                                            StringBuilder argsCode = new StringBuilder();

                                            for (var arg : args) {
                                                var argResult = visit(arg);
                                                computation.append(argResult.getComputation());
                                                if (!argsCode.isEmpty()) argsCode.append(", ");
                                                argsCode.append(argResult.getCode());
                                            }

                                            computation.append(temp)
                                                    .append(SPACE)
                                                    .append(ollirTypes.assignOp(type))
                                                    .append(SPACE)
                                                    .append("new(")
                                                    .append(className)
                                                    .append(")")
                                                    .append(ollirType)
                                                    .append(END_STMT);

                                            computation.append("invokespecial(")
                                                    .append(temp)
                                                    .append(", \"<init>\"");

                                            if (!argsCode.isEmpty()) {
                                                computation.append(", ").append(argsCode);
                                            }

                                            computation.append(").V")
                                                    .append(END_STMT);

                                            return new OllirExprResult(temp, computation.toString());
                                        }

                                        /**
                                         * Array instantiation: new int[size]
                                         */
                                        private OllirExprResult visitNewArray(JmmNode node, Void unused) {
                                            var dimExprs = AstUtils.getNewArrayDimensionExprs(node);

                                            StringBuilder computation = new StringBuilder();
                                            StringBuilder argsCode = new StringBuilder();

                                            for (var expr : dimExprs) {
                                                var r = visit(expr);
                                                computation.append(r.getComputation());
                                                if (!argsCode.isEmpty()) argsCode.append(", ");
                                                argsCode.append(r.getCode());
                                            }

                                            JmmType type = types.getExprType(node);
                                            String arrayOllirType = ollirTypes.toOllirType(type);

                                            String temp = ollirTypes.nextTemp() + arrayOllirType;

                                            computation.append(temp)
                                                    .append(SPACE)
                                                    .append(ollirTypes.assignOp(type))
                                                    .append(SPACE)
                                                    .append("new(array");

                                            if (!argsCode.isEmpty()) {
                                                computation.append(", ").append(argsCode);
                                            }

                                            computation.append(")")
                                                    .append(arrayOllirType)
                                                    .append(END_STMT);

                                            return new OllirExprResult(temp, computation.toString());
                                        }

                                        /**
                                         * Array element read: arr[idx]
                                         */
                                        private OllirExprResult visitArrayAccess(JmmNode node, Void unused) {
                                            var arrayResult = visit(node.getChild(0));
                                            var indexResult = visit(node.getChild(1));

                                            JmmType elemType = types.getExprType(node);
                                            String elemOllirType = ollirTypes.toOllirType(elemType);

                                            String temp = ollirTypes.nextTemp() + elemOllirType;

                                            StringBuilder computation = new StringBuilder();
                                            computation.append(arrayResult.getComputation());
                                            computation.append(indexResult.getComputation());

                                            String accessCode = arrayResult.getCode() + "[" + indexResult.getCode() + "]" + elemOllirType;

                                            computation.append(temp)
                                                    .append(SPACE)
                                                    .append(ollirTypes.assignOp(elemType))
                                                    .append(SPACE)
                                                    .append(accessCode)
                                                    .append(END_STMT);

                                            return new OllirExprResult(temp, computation.toString());
                                        }

                                        /**
                                         * Array length: arr.length
                                         */
                                        private OllirExprResult visitArrayLength(JmmNode node, Void unused) {
                                            var arrayResult = visit(node.getChild(0));

                                            JmmType intType = TypeUtils.intType();
                                            String intOllirType = ollirTypes.toOllirType(intType);

                                            String temp = ollirTypes.nextTemp() + intOllirType;

                                            StringBuilder computation = new StringBuilder();
                                            computation.append(arrayResult.getComputation());

                                            computation.append(temp)
                                                    .append(SPACE)
                                                    .append(ollirTypes.assignOp(intType))
                                                    .append(SPACE)
                                                    .append("arraylength(")
                                                    .append(arrayResult.getCode())
                                                    .append(")")
                                                    .append(intOllirType)
                                                    .append(END_STMT);

                                            return new OllirExprResult(temp, computation.toString());
                                        }

                                        private OllirExprResult visitUnaryExpr(JmmNode node, Void unused) {
                                            var op = node.get("op");
                                            var operand = visit(node.getChild(0));

                                            StringBuilder computation = new StringBuilder();
                                            computation.append(operand.getComputation());

                                            JmmType resultType = types.getExprType(node);
                                            String resultOllirType = ollirTypes.toOllirType(resultType);

                                            String temp = ollirTypes.nextTemp() + resultOllirType;

                                            if (op.equals("!")) {
                                                computation.append(temp)
                                                        .append(SPACE)
                                                        .append(ollirTypes.assignOp(resultType))
                                                        .append(SPACE)
                                                        .append("!")
                                                        .append(resultOllirType)
                                                        .append(SPACE)
                                                        .append(operand.getCode())
                                                        .append(END_STMT);

                                                return new OllirExprResult(temp, computation.toString());
                                            }

                                            throw new RuntimeException("Unsupported unary operator in OLLIR generation: " + op);
                                        }

                                        private OllirExprResult visitBinExpr(JmmNode node, Void unused) {
                                            var op = node.get("op");

                                            if (op.equals("&&")) {
                                                return visitShortCircuitAnd(node);
                                            }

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

                                        private OllirExprResult visitShortCircuitAnd(JmmNode node) {
                                            var lhs = visit(node.getChild(0));
                                            var rhs = visit(node.getChild(1));

                                            JmmType resultType = types.getExprType(node);
                                            String resultOllirType = ollirTypes.toOllirType(resultType);

                                            String resultTemp = ollirTypes.nextTemp() + resultOllirType;
                                            String trueLabel = ollirTypes.nextTemp("and_true");
                                            String falseLabel = ollirTypes.nextTemp("and_false");
                                            String endLabel = ollirTypes.nextTemp("and_end");

                                            StringBuilder computation = new StringBuilder();

                                            computation.append(lhs.getComputation());

                                            computation.append("if (")
                                                    .append(lhs.getCode())
                                                    .append(") goto ")
                                                    .append(trueLabel)
                                                    .append(END_STMT);

                                            computation.append("goto ")
                                                    .append(falseLabel)
                                                    .append(END_STMT);

                                            computation.append(trueLabel)
                                                    .append(":\n");

                                            computation.append(rhs.getComputation());

                                            computation.append("if (")
                                                    .append(rhs.getCode())
                                                    .append(") goto ")
                                                    .append(trueLabel)
                                                    .append("_rhs")
                                                    .append(END_STMT);

                                            computation.append("goto ")
                                                    .append(falseLabel)
                                                    .append(END_STMT);

                                            computation.append(trueLabel)
                                                    .append("_rhs:\n");

                                            computation.append(resultTemp)
                                                    .append(SPACE)
                                                    .append(ollirTypes.assignOp(resultType))
                                                    .append(SPACE)
                                                    .append("1")
                                                    .append(resultOllirType)
                                                    .append(END_STMT);

                                            computation.append("goto ")
                                                    .append(endLabel)
                                                    .append(END_STMT);

                                            computation.append(falseLabel)
                                                    .append(":\n");

                                            computation.append(resultTemp)
                                                    .append(SPACE)
                                                    .append(ollirTypes.assignOp(resultType))
                                                    .append(SPACE)
                                                    .append("0")
                                                    .append(resultOllirType)
                                                    .append(END_STMT);

                                            computation.append(endLabel)
                                                    .append(":\n");

                                            return new OllirExprResult(resultTemp, computation.toString());
                                        }

                                        private String getBinaryOperatorType(JmmNode node) {
                                            var op = node.get("op");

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
                        .append("arraylength(")
                        .append(arrayResult.getCode())
                        .append(")")
                        .append(intOllirType)
                        .append(END_STMT);

                return new OllirExprResult(temp, computation.toString());
            }
