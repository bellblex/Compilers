package pt.up.fe.comp2026.optimization.ollir;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AccessType;
import pt.up.fe.comp2026.ast.AstUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

import java.util.List;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends AJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String END_STMT = ";\n";

    private final JmmSymbolTable table;
    private final TypeUtils types;
    private final OptUtils ollirTypes;
    public OllirExprGeneratorVisitor(SymbolTable table, OptUtils ollirTypes) {
        this.table = (JmmSymbolTable) table;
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
        addVisit(IMPLICIT_CALL_EXPR, this::visitImplicitCall);
        addVisit(NEW_ARRAY_EXPR, this::visitNewArray);
        addVisit(ARRAY_INIT_EXPR, this::visitArrayInit);
        addVisit(ARRAY_ACCESS_EXPR, this::visitArrayAccess);
        addVisit(LENGTH_EXPR, this::visitArrayLength);
        addVisit(UNARY_EXPR, this::visitUnaryExpr);
    }

    public OllirExprResult visitAsStatement(JmmNode node) {
        if (METHOD_CALL_EXPR.check(node)) {
            return buildMethodCall(node, false);
        }

        return visit(node);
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

    private OllirExprResult visitThis(JmmNode node, Void unused) {
        JmmType type = types.getExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        return new OllirExprResult("this" + ollirType);
    }

    private OllirExprResult visitMethodCall(JmmNode node, Void unused) {
        return buildMethodCall(node, true);
    }

    private OllirExprResult visitImplicitCall(JmmNode node, Void unused) {
        return buildMethodCall(node, true);
    }

    private OllirExprResult buildMethodCall(JmmNode node, boolean keepResult) {
        StringBuilder computation = new StringBuilder();

        boolean explicitTarget = METHOD_CALL_EXPR.check(node);
        boolean staticCall = false;
        String targetCode;

        if (explicitTarget) {
            var targetNode = AstUtils.getMethodCallTarget(node);
            staticCall = isStaticCallTarget(targetNode);

            if (staticCall) {
                targetCode = getStaticCallTargetCode(targetNode);
            } else {
                var target = visit(targetNode);
                computation.append(target.getComputation());
                targetCode = target.getCode();
            }
        } else {
            targetCode = "this." + ollirTypes.sanitizeId(types.getCurrentClassSimpleName());
        }

        String methodName = ollirTypes.sanitizeId(AstUtils.getCallMethodName(node));
        List<JmmNode> args = AstUtils.getCallArgs(node);
        var expectedParamTypes = getImportedCallParamTypes(node, explicitTarget, AstUtils.getCallMethodName(node), args);

        StringBuilder argsCode = new StringBuilder();
        for (int i = 0; i < args.size(); i++) {
            var arg = args.get(i);
            var argResult = visit(arg);
            computation.append(argResult.getComputation());

            var argCode = argResult.getCode();
            if (expectedParamTypes.isPresent() && i < expectedParamTypes.get().size()) {
                var argType = types.safeGetExprType(arg);
                var expectedType = expectedParamTypes.get().get(i);

                if (shouldAdaptCallArgument(argType, expectedType)) {
                    var expectedOllirType = ollirTypes.toOllirType(expectedType);
                    var temp = ollirTypes.nextTemp("temp_arg__") + expectedOllirType;

                    computation.append(temp)
                            .append(SPACE)
                            .append(ollirTypes.assignOp(expectedType))
                            .append(SPACE)
                            .append(argCode)
                            .append(END_STMT);

                    argCode = temp;
                }
            }

            if (!argsCode.isEmpty()) argsCode.append(", ");
            argsCode.append(argCode);
        }

        JmmType returnType = types.safeGetExprType(node);
        if (returnType == null) {
            returnType = TypeUtils.voidType();
        }

        String callType = staticCall ? "invokestatic" : "invokevirtual";
        String returnOllirType = ollirTypes.toOllirType(returnType);

        StringBuilder callCode = new StringBuilder();
        callCode.append(callType)
                .append("(")
                .append(targetCode)
                .append(", \"")
                .append(methodName)
                .append("\"");

        if (!argsCode.isEmpty()) {
            callCode.append(", ").append(argsCode);
        }

        callCode.append(")").append(returnOllirType);

        if (!keepResult || types.isVoid(returnType)) {
            computation.append(callCode).append(END_STMT);
            return new OllirExprResult("", computation.toString());
        }

        String temp = ollirTypes.nextTemp() + returnOllirType;
        computation.append(temp)
                .append(SPACE)
                .append(ollirTypes.assignOp(returnType))
                .append(SPACE)
                .append(callCode)
                .append(END_STMT);

        return new OllirExprResult(temp, computation.toString());
    }

    private Optional<List<JmmType>> getImportedCallParamTypes(JmmNode node, boolean explicitTarget,
                                                             String methodName, List<JmmNode> args) {
        if (!explicitTarget) {
            return Optional.empty();
        }

        var targetNode = AstUtils.getMethodCallTarget(node);
        var targetType = types.safeGetExprType(targetNode);

        if (!(targetType instanceof JmmClassType classType)) {
            return Optional.empty();
        }

        var targetClass = classType.name();
        if (targetClass.equals(types.getCurrentClassSimpleName())) {
            return Optional.empty();
        }

        var importedTable = table.getImportedSymbolTable(targetClass);
        if (importedTable.isEmpty()) {
            return Optional.empty();
        }

        for (var method : importedTable.get().getMethods(methodName)) {
            var params = method.parameters();
            if (params.size() != args.size()) {
                continue;
            }

            boolean compatible = true;
            for (int i = 0; i < args.size(); i++) {
                var argType = types.safeGetExprType(args.get(i));
                var paramType = params.get(i).type();

                if (argType == null
                        || (!types.isAssignable(paramType, argType)
                        && !types.isImportedArgumentCompatible(argType, paramType))) {
                    compatible = false;
                    break;
                }
            }

            if (compatible) {
                return Optional.of(params.stream()
                        .map(param -> param.type())
                        .toList());
            }
        }

        return Optional.empty();
    }

    private boolean shouldAdaptCallArgument(JmmType argType, JmmType expectedType) {
        if (!(argType instanceof JmmClassType) || !(expectedType instanceof JmmClassType)) {
            return false;
        }

        if (ollirTypes.toOllirType(argType).equals(ollirTypes.toOllirType(expectedType))) {
            return false;
        }

        return types.isAssignable(expectedType, argType)
                || types.isImportedArgumentCompatible(argType, expectedType);
    }

    private boolean isStaticCallTarget(JmmNode targetNode) {
        if (!VAR_REF_EXPR.check(targetNode)) {
            return false;
        }

        if (targetNode.hasAttribute("isStaticRef") && Boolean.parseBoolean(targetNode.get("isStaticRef"))) {
            return true;
        }

        var accessType = types.getVariableAccessType(targetNode, targetNode.get("name"));
        return accessType == AccessType.IMPORT;
    }

    private String getStaticCallTargetCode(JmmNode targetNode) {
        var rawName = targetNode.get("name");
        var safeName = ollirTypes.sanitizeId(rawName);

        // invokestatic expects a class identifier as caller, not a typed operand.
        return safeName;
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
     *
     * OLLIR output:
     *   tmp.array.i32 :=.array.i32 new(array, size.i32).array.i32;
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

    private OllirExprResult visitArrayInit(JmmNode node, Void unused) {
        var elements = AstUtils.getArrayInitElements(node);

        StringBuilder computation = new StringBuilder();

        var intType = TypeUtils.intType();
        String intOllirType = ollirTypes.toOllirType(intType);
        String sizeLiteral = elements.size() + intOllirType;

        JmmType arrayType = types.getExprType(node);
        if (arrayType == null) {
            throw new RuntimeException("Could not get type for array initializer");
        }

        String arrayOllirType = ollirTypes.toOllirType(arrayType);
        JmmType elementType = types.getArrayElementType(arrayType);
        if (elementType == null) {
            throw new RuntimeException("Could not get element type for array initializer");
        }

        String elementOllirType = ollirTypes.toOllirType(elementType);

        String temp = ollirTypes.nextTemp() + arrayOllirType;

        computation.append(temp)
                .append(SPACE)
                .append(ollirTypes.assignOp(arrayType))
                .append(SPACE)
                .append("new(array, ")
                .append(sizeLiteral)
                .append(")")
                .append(arrayOllirType)
                .append(END_STMT);

        for (int i = 0; i < elements.size(); i++) {
            var elem = elements.get(i);
            var elemResult = visit(elem);
            computation.append(elemResult.getComputation());

            String indexCode = i + intOllirType;

            String dest = temp + "[" + indexCode + "]" + elementOllirType;

            computation.append(dest)
                    .append(SPACE)
                    .append(ollirTypes.assignOp(elementType))
                    .append(SPACE)
                    .append(elemResult.getCode())
                    .append(END_STMT);
        }

        return new OllirExprResult(temp, computation.toString());
    }

    /**
     * Array element read: arr[idx]
     *
     * OLLIR output:
     *   tmp.i32 :=.i32 arr.array.i32[idx.i32].i32;
     */
    private OllirExprResult visitArrayAccess(JmmNode node, Void unused) {
        // child(0) = array expression, child(1) = index expression
        var arrayResult = visit(node.getChild(0));
        var indexResult = visit(node.getChild(1));

        JmmType elemType = types.getExprType(node);
        String elemOllirType = ollirTypes.toOllirType(elemType);

        String temp = ollirTypes.nextTemp() + elemOllirType;

        StringBuilder computation = new StringBuilder();
        computation.append(arrayResult.getComputation());
        computation.append(indexResult.getComputation());

        /*
         * OLLIR array access syntax: arrayExpr[indexExpr].elemType
         * e.g.  arr.array.i32[i.i32].i32
         */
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
     *
     * OLLIR output:
     *   tmp.i32 :=.i32 arraylength(arr.array.i32).i32;
     */
    private OllirExprResult visitArrayLength(JmmNode node, Void unused) {
        // The single child is the array expression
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

        if (op.equals("++") || op.equals("--")) {
            return visitPrefixUpdate(node, op);
        }

        var operand = visit(node.getChild(0));

        JmmType resultType = types.getExprType(node);
        String resultOllirType = ollirTypes.toOllirType(resultType);

        if (op.equals("+")) {
            return operand;
        }

        StringBuilder computation = new StringBuilder();
        computation.append(operand.getComputation());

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

        if (op.equals("-")) {
            computation.append(temp)
                    .append(SPACE)
                    .append(ollirTypes.assignOp(resultType))
                    .append(SPACE)
                    .append("0")
                    .append(resultOllirType)
                    .append(SPACE)
                    .append("-")
                    .append(resultOllirType)
                    .append(SPACE)
                    .append(operand.getCode())
                    .append(END_STMT);

            return new OllirExprResult(temp, computation.toString());
        }

        throw new RuntimeException("Unsupported unary operator in OLLIR generation: " + op);
    }

    private OllirExprResult visitPrefixUpdate(JmmNode node, String op) {
        var child = node.getChild(0);
        var ollirOp = op.equals("++") ? "+" : "-";

        if (VAR_REF_EXPR.check(child)) {

            var varName = child.get("name");
            var varType = types.getVariableType(node, varName);

            if (varType == null) {
                throw new RuntimeException("Could not get type for variable: " + varName);
            }

            var varOllirType = ollirTypes.toOllirType(varType);
            var safeVarName = ollirTypes.sanitizeId(varName);
            var typedVar = safeVarName + varOllirType;

            StringBuilder computation = new StringBuilder();

            if (types.isFieldAccess(node, varName)) {
                var fieldValue = visit(child);
                computation.append(fieldValue.getComputation());

                var updatedTemp = ollirTypes.nextTemp() + varOllirType;

                computation.append(updatedTemp)
                        .append(SPACE)
                        .append(ollirTypes.assignOp(varType))
                        .append(SPACE)
                        .append(fieldValue.getCode())
                        .append(SPACE)
                        .append(ollirOp)
                        .append(varOllirType)
                        .append(SPACE)
                        .append("1")
                        .append(varOllirType)
                        .append(END_STMT);

                computation.append("putfield(this, ")
                        .append(typedVar)
                        .append(", ")
                        .append(updatedTemp)
                        .append(").V")
                        .append(END_STMT);

                return new OllirExprResult(updatedTemp, computation.toString());
            }

            computation.append(typedVar)
                    .append(SPACE)
                    .append(ollirTypes.assignOp(varType))
                    .append(SPACE)
                    .append(typedVar)
                    .append(SPACE)
                    .append(ollirOp)
                    .append(varOllirType)
                    .append(SPACE)
                    .append("1")
                    .append(varOllirType)
                    .append(END_STMT);

            return new OllirExprResult(typedVar, computation.toString());
        }
        if (ARRAY_ACCESS_EXPR.check(child)) {

            var arrayExpr = child.getChild(0);
            var indexExpr = child.getChild(1);

            var arrayResult = visit(arrayExpr);
            var indexResult = visit(indexExpr);

            var elemType = types.getExprType(child);
            var elemOllirType = ollirTypes.toOllirType(elemType);

            StringBuilder computation = new StringBuilder();

            computation.append(arrayResult.getComputation());
            computation.append(indexResult.getComputation());

            String access = arrayResult.getCode() + "[" + indexResult.getCode() + "]" + elemOllirType;

            var temp1 = ollirTypes.nextTemp() + elemOllirType;
            computation.append(temp1)
                    .append(SPACE)
                    .append(ollirTypes.assignOp(elemType))
                    .append(SPACE)
                    .append(access)
                    .append(END_STMT);

            var temp2 = ollirTypes.nextTemp() + elemOllirType;
            computation.append(temp2)
                    .append(SPACE)
                    .append(ollirTypes.assignOp(elemType))
                    .append(SPACE)
                    .append(temp1)
                    .append(SPACE)
                    .append(ollirOp)
                    .append(elemOllirType)
                    .append(SPACE)
                    .append("1")
                    .append(elemOllirType)
                    .append(END_STMT);

            computation.append(access)
                    .append(SPACE)
                    .append(ollirTypes.assignOp(elemType))
                    .append(SPACE)
                    .append(temp2)
                    .append(END_STMT);

            return new OllirExprResult(temp2, computation.toString());
        }
        throw new RuntimeException("Prefix " + op + " not supported for this expression type");
    }

    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {
        var op = node.get("op");

        if (op.equals("&&")) {
            return visitShortCircuitAnd(node);
        }

        if (op.equals("||")) {
            return visitShortCircuitOr(node);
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
        String rhsLabel = ollirTypes.nextTemp("and_rhs");
        String trueLabel = ollirTypes.nextTemp("and_true");
        String falseLabel = ollirTypes.nextTemp("and_false");
        String endLabel = ollirTypes.nextTemp("and_end");

        StringBuilder computation = new StringBuilder();

        computation.append(lhs.getComputation());

        computation.append("if (")
                .append(lhs.getCode())
                .append(") goto ")
                .append(rhsLabel)
                .append(END_STMT);

        computation.append("goto ")
                .append(falseLabel)
                .append(END_STMT);

        computation.append(rhsLabel)
                .append(":\n");

        computation.append(rhs.getComputation());

        computation.append("if (")
                .append(rhs.getCode())
                .append(") goto ")
                .append(trueLabel)
                .append(END_STMT);

        computation.append("goto ")
                .append(falseLabel)
                .append(END_STMT);

        computation.append(trueLabel)
                .append(":\n");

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

    private OllirExprResult visitShortCircuitOr(JmmNode node) {
        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));

        JmmType resultType = types.getExprType(node);
        String resultOllirType = ollirTypes.toOllirType(resultType);

        String resultTemp = ollirTypes.nextTemp() + resultOllirType;
        String trueLabel = ollirTypes.nextTemp("or_true");
        String falseLabel = ollirTypes.nextTemp("or_false");
        String endLabel = ollirTypes.nextTemp("or_end");

        StringBuilder computation = new StringBuilder();

        computation.append(lhs.getComputation());

        computation.append("if (")
                .append(lhs.getCode())
                .append(") goto ")
                .append(trueLabel)
                .append(END_STMT);

        computation.append(rhs.getComputation());

        computation.append("if (")
                .append(rhs.getCode())
                .append(") goto ")
                .append(trueLabel)
                .append(END_STMT);

        computation.append("goto ")
                .append(falseLabel)
                .append(END_STMT);

        computation.append(trueLabel)
                .append(":\n");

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
        /*
         * Short-circuit operators are handled separately in visitBinExpr().
         * Do not add && or || here!! otherwise they may be emitted as regular
         * binary operations instead of generating the required conditional branches.
         */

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
