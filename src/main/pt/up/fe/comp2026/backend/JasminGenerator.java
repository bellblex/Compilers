package pt.up.fe.comp2026.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.*;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp2026.optimization.ollir.OptUtils;
import pt.up.fe.specs.util.classmap.FunctionClassMap;
import pt.up.fe.specs.util.exceptions.NotImplementedException;
import pt.up.fe.specs.util.utilities.StringLines;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Optional;

/**
 * Generates Jasmin code from an OllirResult.
 * <p>
 * One JasminGenerator instance per OllirResult.
 */
public class JasminGenerator {

    private static final String NL = "\n";
    private static final String TAB = "   ";

    private final OllirResult ollirResult;

    private List<Report> reports;

    private String code;

    private Method currentMethod;

    boolean isInsideAssignment;

    private int labelCounter = 0;

    private final JasminUtils types;
    private OptUtils utils;
    private final FunctionClassMap<TreeNode, String> generators;

    public JasminGenerator(OllirResult ollirResult) {
        this.ollirResult = ollirResult;

        reports = new ArrayList<>();
        code = null;
        currentMethod = null;
        isInsideAssignment = false;

        types = new JasminUtils(ollirResult);
        // Initialize everytime we start a method
        utils = null;
        this.generators = new FunctionClassMap<>();
        generators.put(ClassUnit.class, this::generateClassUnit);
        generators.put(Method.class, this::generateMethod);
        generators.put(AssignInstruction.class, this::generateAssign);
        generators.put(SingleOpInstruction.class, this::generateSingleOp);
        generators.put(LiteralElement.class, this::generateLiteral);
        generators.put(Operand.class, this::generateOperand);
        generators.put(ArrayOperand.class, this::generateArrayOperand);
        generators.put(BinaryOpInstruction.class, this::generateBinaryOp);
        generators.put(UnaryOpInstruction.class, this::generateUnaryOp);
        generators.put(GetFieldInstruction.class, this::generateGetField);
        generators.put(PutFieldInstruction.class, this::generatePutField);
        generators.put(CallInstruction.class, this::generateCallDefault);
        generators.put(NewInstruction.class, this::generateNewInstruction);
        generators.put(ArrayLengthInstruction.class, this::generateArrayLength);
        generators.put(InvokeVirtualInstruction.class, this::generateInvokeVirtual);
        generators.put(InvokeStaticInstruction.class, this::generateInvokeStatic);
        generators.put(InvokeSpecialInstruction.class, this::generateInvokeSpecial);
        generators.put(SingleOpCondInstruction.class, this::generateSingleOpCond);
        generators.put(OpCondInstruction.class, this::generateOpCond);
        generators.put(GotoInstruction.class, this::generateGoto);
        generators.put(ReturnInstruction.class, this::generateReturn);
    }


    private String apply(TreeNode node) {
        var code = new StringBuilder();

        // Print the corresponding OLLIR code as a comment
        //code.append("; ").append(node).append(NL);

        code.append(generators.apply(node));

        return code.toString();
    }

    public List<Report> getReports() {
        return reports;
    }

    public String build() {

        // This way, build is idempotent
        if (code == null) {
            code = apply(ollirResult.getOllirClass());
        }

        return code;
    }

    private String nextLabel(String prefix) {
        return prefix + "_" + (labelCounter++);
    }

    private String generateClassUnit(ClassUnit classUnit) {

        var code = new StringBuilder();

        // generate class name
        var nameWithPackage = ollirResult.getOllirClass().getClassFullyQualifiedName().replace('.', '/');
        code.append(".class public ").append(nameWithPackage).append(NL).append(NL);

        var superClass = classUnit.getSuperClass();
        var fullSuperClass =  types.getClassFullName(superClass);

        code.append(".super ").append(fullSuperClass).append(NL);

        for (var field : classUnit.getFields()) {
            var fieldName = getFieldDeclarationName(field.getFieldName());
            var fieldType = types.getTypeDescriptor(field.getFieldType());

            // make fields public for tests
            code.append(".field public ")
                    .append(fieldName)
                    .append(" ")
                    .append(fieldType)
                    .append(NL);
        }

        if (!classUnit.getFields().isEmpty()) {
            code.append(NL);
        }

        var hasConstructor = false;

        for (var method : ollirResult.getOllirClass().getMethods()) {
            if (method.isConstructMethod()) {
                hasConstructor = true;
                code.append(generateConstructor(method, fullSuperClass));
                continue;
            }

            code.append(apply(method));
        }

        if (!hasConstructor) {
            code.append(generateDefaultConstructor(fullSuperClass));
        }

        return code.toString();
    }


    private String generateDefaultConstructor(String superClass) {
        return """
            ;default constructor
            .method public <init>()V
               .limit stack 1
               .limit locals 1
               aload_0
               invokespecial %s/<init>()V
               return
            .end method
            """.formatted(superClass);
    }

    private String generateConstructor(Method method, String superClass) {
        currentMethod = method;
        utils = new OptUtils(null);

        var code = new StringBuilder();

        code.append(NL).append(".method public <init>()V").append(NL);

        var bodyCode = new StringBuilder();

        bodyCode.append(TAB).append("aload_0").append(NL);
        bodyCode.append(TAB).append("invokespecial ").append(superClass).append("/<init>()V").append(NL);

        for (var instruction : method.getInstructions()) {
            if (isImplicitSuperConstructorCall(instruction)) {
                continue;
            }

            for (var label : method.getLabels(instruction)) {
                bodyCode.append(label).append(":").append(NL);
            }

            var instCode = StringLines.getLines(apply(instruction)).stream()
                    .collect(Collectors.joining(NL + TAB, TAB, NL));

            bodyCode.append(instCode);
        }

        bodyCode.append(TAB).append("return").append(NL);

        code.append(TAB).append(".limit stack ")
                .append(JasminLimitsCalculator.calculateStackLimit(bodyCode.toString()))
                .append(NL);

        code.append(TAB).append(".limit locals ")
                .append(JasminLimitsCalculator.calculateLocalsLimit(method))
                .append(NL);

        code.append(bodyCode);

        code.append(".end method").append(NL);

        currentMethod = null;

        return code.toString();
    }

    private boolean isImplicitSuperConstructorCall(Instruction instruction) {
        if (!(instruction instanceof InvokeSpecialInstruction invokeSpecial)) {
            return false;
        }

        if (!(invokeSpecial.getCaller() instanceof Operand caller)) {
            return false;
        }

        if (!caller.getName().equals("this")) {
            return false;
        }

        var methodNameElement = invokeSpecial.getMethodName();

        if (methodNameElement instanceof LiteralElement literal) {
            return cleanMethodName(literal.getLiteral()).equals("<init>");
        }

        return true;
    }

    private boolean shouldPopUnusedCallResult(Instruction instruction) {
        if (!(instruction instanceof CallInstruction callInstruction)) {
            return false;
        }

        var returnDescriptor = types.getTypeDescriptor(callInstruction.getReturnType());

        return !returnDescriptor.equals("V");
    }

    private String generateMethod(Method method) {
        //System.out.println("STARTING METHOD " + method.getMethodName());
        // set method
        currentMethod = method;

        // Initialize utils, to have fresh labels
        utils = new OptUtils(null);

        var code = new StringBuilder();

        var modifier = types.getModifier(method.getMethodAccessModifier());

        var staticMod = method.isStaticMethod() ? "static " : "";

        var methodName = method.getMethodName();

        var params = method.getParams().stream()
                .map(p -> types.getTypeDescriptor(p.getType()))
                .collect(Collectors.joining());

        var returnType = types.getTypeDescriptor(method.getReturnType());

        code.append("\n.method ").append(modifier)
                .append(staticMod)
                .append(methodName)
                .append("(" + params + ")" + returnType).append(NL);


        var bodyCode = new StringBuilder();
        var instructions = method.getInstructions();

        for (int i = 0; i < instructions.size(); i++) {
            var inst = instructions.get(i);

            for (var label : method.getLabels(inst)) {
                bodyCode.append(label).append(":").append(NL);
            }

            if (i + 1 < instructions.size()) {
                var nextInst = instructions.get(i + 1);
                if (method.getLabels(nextInst).isEmpty()) {

                    var tempIinc = tryGenerateTempIinc(inst, nextInst);

                    if (tempIinc.isPresent()) {
                        var instCode = StringLines.getLines(tempIinc.get()).stream()
                                .collect(Collectors.joining(NL + TAB, TAB, NL));

                        bodyCode.append(instCode);
                        i++;
                        continue;
                    }
                }}
                    var generatedInstruction = apply(inst);

                    if (shouldPopUnusedCallResult(inst)) {
                        generatedInstruction += "pop" + NL;
                    }

                    var instCode = StringLines.getLines(generatedInstruction).stream()
                            .collect(Collectors.joining(NL + TAB, TAB, NL));

                    bodyCode.append(instCode);
                }

        // Add limits
        code.append(TAB).append(".limit stack ")
                .append(JasminLimitsCalculator.calculateStackLimit(bodyCode.toString()))
                .append(NL);

        code.append(TAB).append(".limit locals ")
                .append(JasminLimitsCalculator.calculateLocalsLimit(method))
                .append(NL);

        code.append(bodyCode);

        code.append(".end method\n");
        //System.out.println("METHOD:\n" + code);
        // unset method
        currentMethod = null;
        //System.out.println("ENDING METHOD " + method.getMethodName());
        return code.toString();
    }


    private Optional<String> tryGenerateTempIinc(Instruction firstInst, Instruction secondInst) {
        if (!(firstInst instanceof AssignInstruction firstAssign)
                || !(secondInst instanceof AssignInstruction secondAssign)) {
            return Optional.empty();
        }

        if (!(firstAssign.getDest() instanceof Operand tempOperand)
                || !(secondAssign.getDest() instanceof Operand targetOperand)) {
            return Optional.empty();
        }

        if (!(secondAssign.getRhs() instanceof SingleOpInstruction singleOp)
                || !(singleOp.getSingleOperand() instanceof Operand usedTemp)) {
            return Optional.empty();
        }

        // pattern:
        // tmp := x + c;
        // x := tmp;
        if (!usedTemp.getName().equals(tempOperand.getName())) {
            return Optional.empty();
        }

        var targetReg = currentMethod.getVarTable().get(targetOperand.getName());

        return tryGenerateIinc(targetOperand, targetReg, firstAssign.getRhs());
    }

    private String generateIntegerConstant(int value) {
        if (value >= -1 && value <= 5) {
            return switch (value) {
                case -1 -> "iconst_m1" + NL;
                case 0 -> "iconst_0" + NL;
                case 1 -> "iconst_1" + NL;
                case 2 -> "iconst_2" + NL;
                case 3 -> "iconst_3" + NL;
                case 4 -> "iconst_4" + NL;
                case 5 -> "iconst_5" + NL;
                default -> throw new RuntimeException("Unexpected iconst value: " + value);
            };
        }

        if (value >= Byte.MIN_VALUE && value <= Byte.MAX_VALUE) {
            return "bipush " + value + NL;
        }

        if (value >= Short.MIN_VALUE && value <= Short.MAX_VALUE) {
            return "sipush " + value + NL;
        }

        return "ldc " + value + NL;
    }

    private String generateAssign(AssignInstruction assign) {
        try {
            isInsideAssignment = true;

            var code = new StringBuilder();

            // store value in the stack in destination
            var lhs = assign.getDest();

            // Handle array store: array[index] = value
            if (lhs instanceof ArrayOperand arrayOperand) {
                return generateArrayStore(arrayOperand, assign.getRhs());
            }

            // Handle regular variable store
            // Assume Operand
            var operand = (Operand) lhs;
            // get register
            var reg = currentMethod.getVarTable().get(operand.getName());

            var iinc = tryGenerateIinc(operand, reg, assign.getRhs());
            if (iinc.isPresent()) {
                return iinc.get();
            }

            code.append(apply(assign.getRhs()));
            code.append(types.getStore(reg)).append(NL);

            return code.toString();
        } finally {
            isInsideAssignment = false;
        }
    }

    private Optional<String> tryGenerateIinc(Operand lhs, Descriptor lhsReg, Instruction rhs) {
        if (lhsReg == null || lhsReg.getVirtualReg() < 0) {
            return Optional.empty();
        }

        if (!types.getTypePrefix(lhsReg.getVarType()).equals("i")) {
            return Optional.empty();
        }

        if (!(rhs instanceof BinaryOpInstruction binaryOp)) {
            return Optional.empty();
        }

        var opType = binaryOp.getOperation().getOpType().name();

        if (!opType.equals("ADD") && !opType.equals("SUB")) {
            return Optional.empty();
        }

        var increment = getIincIncrement(lhs, binaryOp, opType);
        if (increment.isEmpty()) {
            return Optional.empty();
        }

        var value = increment.get();

        if (value < Byte.MIN_VALUE || value > Byte.MAX_VALUE) {
            return Optional.empty();
        }

        return Optional.of("iinc " + lhsReg.getVirtualReg() + " " + value + NL);
    }

    private Optional<Integer> getIincIncrement(Operand lhs, BinaryOpInstruction binaryOp, String opType) {
        var left = binaryOp.getLeftOperand();
        var right = binaryOp.getRightOperand();

        // i = i + c
        if (opType.equals("ADD") && isSameOperand(lhs, left) && right instanceof LiteralElement literal) {
            return parseIntegerLiteral(literal);
        }

        // i = c + i
        if (opType.equals("ADD") && isSameOperand(lhs, right) && left instanceof LiteralElement literal) {
            return parseIntegerLiteral(literal);
        }

        // i = i - c
        if (opType.equals("SUB") && isSameOperand(lhs, left) && right instanceof LiteralElement literal) {
            return parseIntegerLiteral(literal).map(value -> -value);
        }

        return Optional.empty();
    }

    private boolean isSameOperand(Operand lhs, Element element) {
        return element instanceof Operand operand && operand.getName().equals(lhs.getName());
    }

    private Optional<Integer> parseIntegerLiteral(LiteralElement literal) {
        var literalValue = literal.getLiteral();

        var dotIndex = literalValue.indexOf('.');
        if (dotIndex != -1) {
            literalValue = literalValue.substring(0, dotIndex);
        }

        try {
            return Optional.of(Integer.parseInt(literalValue));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }

    private String generateLiteral(LiteralElement literal) {
        var literalValue = literal.getLiteral();

        if (literalValue.equals("true")) {
            return "iconst_1" + NL;
        }

        if (literalValue.equals("false")) {
            return "iconst_0" + NL;
        }

        var cleanLiteral = literalValue;
        var dotIndex = cleanLiteral.indexOf('.');
        if (dotIndex != -1) {
            cleanLiteral = cleanLiteral.substring(0, dotIndex);
        }

        try {
            return generateIntegerConstant(Integer.parseInt(cleanLiteral));
        } catch (NumberFormatException e) {
            // non-integer literals continua ldc
            return "ldc " + literalValue + NL;
        }
    }

    private String generateOperand(Operand operand) {
        // get register
        var reg = currentMethod.getVarTable().get(operand.getName());

        return types.getLoad(reg) + NL;
    }

    private String generateGetField(GetFieldInstruction getField) {
        var code = new StringBuilder();

        code.append(apply(getField.getObject()));

        var fieldOperand = (Operand) getField.getField();
        var fieldName = cleanFieldName(fieldOperand.getName());
        var fieldDescriptor = types.getTypeDescriptor(fieldOperand.getType());

        var owner = ollirResult.getOllirClass()
                .getClassFullyQualifiedName()
                .replace('.', '/');

        code.append("getfield ")
                .append(owner)
                .append("/")
                .append(fieldName)
                .append(" ")
                .append(fieldDescriptor)
                .append(NL);

        return code.toString();
    }

    private String generatePutField(PutFieldInstruction putField) {
        var code = new StringBuilder();

        code.append(apply(putField.getObject()));
        code.append(apply(putField.getValue()));

        var fieldOperand = (Operand) putField.getField();
        var fieldName = cleanFieldName(fieldOperand.getName());
        var fieldDescriptor = types.getTypeDescriptor(fieldOperand.getType());

        var owner = ollirResult.getOllirClass()
                .getClassFullyQualifiedName()
                .replace('.', '/');

        code.append("putfield ")
                .append(owner)
                .append("/")
                .append(fieldName)
                .append(" ")
                .append(fieldDescriptor)
                .append(NL);

        return code.toString();
    }

    private String generateUnaryOp(UnaryOpInstruction unaryOp) {

        var code = new StringBuilder();

        code.append(apply(unaryOp.getOperand()));

        var opType = unaryOp.getOperation().getOpType();

        if (opType.name().equals("NOT")
                || opType.name().equals("NOTB")
                || opType.name().equals("LOGICAL_NOT")) {

            code.append("iconst_1").append(NL);
            code.append("ixor").append(NL);

        } else {
            throw new NotImplementedException(opType);
        }

        return code.toString();
    }

    private boolean isZeroLiteral(Element element) {
        if (!(element instanceof LiteralElement literal)) {
            return false;
        }

        var value = literal.getLiteral();

        var dotIndex = value.indexOf('.');
        if (dotIndex != -1) {
            value = value.substring(0, dotIndex);
        }

        return value.equals("0");
    }

    private String getZeroComparisonInstruction(String opType, boolean zeroOnLeft) {
        return switch (opType) {
            case "LTH" -> zeroOnLeft ? "ifgt" : "iflt";
            case "GTE" -> zeroOnLeft ? "ifle" : "ifge";
            case "LTE" -> zeroOnLeft ? "ifge" : "ifle";
            case "GTH" -> zeroOnLeft ? "iflt" : "ifgt";
            case "EQ" -> "ifeq";
            case "NEQ" -> "ifne";
            default -> null;
        };
    }

    private String generateBooleanResultFromBranch(String branchInstruction) {
        var code = new StringBuilder();

        var trueLabel = nextLabel("cmp_true");
        var endLabel = nextLabel("cmp_end");

        code.append(branchInstruction).append(" ").append(trueLabel).append(NL);
        code.append("iconst_0").append(NL);
        code.append("goto ").append(endLabel).append(NL);
        code.append(trueLabel).append(":").append(NL);
        code.append("iconst_1").append(NL);
        code.append(endLabel).append(":").append(NL);

        return code.toString();
    }

    private String generateBinaryOp(BinaryOpInstruction binaryOp) {

        var code = new StringBuilder();

        var opType = binaryOp.getOperation().getOpType();
        var opTypeName = opType.name();

        if (opTypeName.equals("ADD")) {
            // load values on the left and on the right
            code.append(apply(binaryOp.getLeftOperand()));
            code.append(apply(binaryOp.getRightOperand()));
            code.append("iadd").append(NL);

        } else if (opTypeName.equals("SUB")) {
            // load values on the left and on the right
            code.append(apply(binaryOp.getLeftOperand()));
            code.append(apply(binaryOp.getRightOperand()));
            code.append("isub").append(NL);

        } else if (opTypeName.equals("MUL")) {
            // load values on the left and on the right
            code.append(apply(binaryOp.getLeftOperand()));
            code.append(apply(binaryOp.getRightOperand()));
            code.append("imul").append(NL);

        } else if (opTypeName.equals("DIV")) {
            // load values on the left and on the right
            code.append(apply(binaryOp.getLeftOperand()));
            code.append(apply(binaryOp.getRightOperand()));
            code.append("idiv").append(NL);

        } else if (opTypeName.equals("REM")){
            code.append(apply(binaryOp.getLeftOperand()));
            code.append(apply(binaryOp.getRightOperand()));
            code.append("irem").append(NL);

        } else if (opTypeName.equals("AND") || opTypeName.equals("ANDB")) {
            // load values on the left and on the right
            code.append(apply(binaryOp.getLeftOperand()));
            code.append(apply(binaryOp.getRightOperand()));
            code.append("iand").append(NL);

        } else if (opTypeName.equals("LTH") || opTypeName.equals("GTH")
                || opTypeName.equals("LTE")
                || opTypeName.equals("GTE")
                || opTypeName.equals("EQ")
                || opTypeName.equals("NEQ")) {
            var left = binaryOp.getLeftOperand();
            var right = binaryOp.getRightOperand();

            var zeroOnLeft = isZeroLiteral(left);
            var zeroOnRight = isZeroLiteral(right);

            if (zeroOnLeft || zeroOnRight) {
                var nonZeroOperand = zeroOnLeft ? right : left;
                var branchInstruction = getZeroComparisonInstruction(opTypeName, zeroOnLeft);

                code.append(apply(nonZeroOperand));
                code.append(generateBooleanResultFromBranch(branchInstruction));


        }  else {
                code.append(apply(left));
                code.append(apply(right));

                var branchInstruction = switch (opTypeName) {
                    case "LTH" -> "if_icmplt";
                    case "GTH" -> "if_icmpgt";
                    case "LTE" -> "if_icmple";
                    case "GTE" -> "if_icmpge";
                    case "EQ" -> "if_icmpeq";
                    case "NEQ" -> "if_icmpne";
                    default -> throw new NotImplementedException(opType);
                };

                code.append(generateBooleanResultFromBranch(branchInstruction));
            }

    }else {
            throw new NotImplementedException(opType);
        }

        return code.toString();
    }

    private String generateCallDefault(CallInstruction callInst) {
        return "";
    }

    private String generateOpCond(OpCondInstruction condInst) {
        var code = new StringBuilder();
        code.append(apply(condInst.getCondition()));
        code.append("ifne ").append(condInst.getLabel()).append(NL);
        return code.toString();
    }

    private String generateNewInstruction(NewInstruction newInst) {
        var code = new StringBuilder();

        // Array creation: new(array, size...) — the caller operand has name "array"
        if (newInst.getCaller() instanceof Operand callerOp && callerOp.getName().equals("array")) {
            var args = newInst.getArguments();
            var returnType = newInst.getReturnType();

            if (args.size() > 1) {
                // Multidimensional: push all dimension sizes then multianewarray
                for (var arg : args) {
                    code.append(apply(arg));
                }
                var arrayDesc = types.getTypeDescriptor(returnType);
                code.append("multianewarray ").append(arrayDesc).append(" ").append(args.size()).append(NL);
            } else {
                // 1D array
                if (!args.isEmpty()) {
                    code.append(apply(args.get(0)));
                }
                if (returnType instanceof ArrayType arrayType
                        && arrayType.getElementType() instanceof BuiltinType bt
                        && bt.getKind() == BuiltinKind.INT32) {
                    code.append("newarray int").append(NL);
                } else if (returnType instanceof ArrayType arrayType
                        && arrayType.getElementType() instanceof BuiltinType bt
                        && bt.getKind() == BuiltinKind.BOOLEAN) {
                    code.append("newarray boolean").append(NL);
                } else {
                    var elemDesc = (returnType instanceof ArrayType at)
                            ? types.getTypeDescriptor(at.getElementType())
                            : "Ljava/lang/Object;";
                    if (elemDesc.startsWith("L") && elemDesc.endsWith(";")) {
                        elemDesc = elemDesc.substring(1, elemDesc.length() - 1);
                    }
                    code.append("anewarray ").append(elemDesc).append(NL);
                }
            }
        } else {
            // Object instantiation: new(ClassName)
            String className = resolveCallerClassName(newInst.getCaller());
            code.append("new ").append(className).append(NL);
            code.append("dup").append(NL);
        }
        return code.toString();
    }

    /**
     * Extracts the fully-qualified Jasmin class name from the type of a caller element.
     * OLLIR types look like "OBJECTREF(ClassName)", "THIS(ClassName)", etc.
     */
    private String resolveCallerClassName(Element caller) {
        var typeStr = caller.getType().toString();
        var parenStart = typeStr.indexOf('(');
        var parenEnd = typeStr.lastIndexOf(')');
        if (parenStart >= 0 && parenEnd > parenStart) {
            var name = typeStr.substring(parenStart + 1, parenEnd);
            return types.getClassFullName(name);
        }
        // Fallback: try using the operand name if it's an Operand
        if (caller instanceof Operand op) {
            return types.getClassFullName(op.getName());
        }
        return "java/lang/Object";
    }

    private String generateArrayLength(ArrayLengthInstruction inst) {
        var code = new StringBuilder();
        code.append(apply(inst.getCaller()));
        code.append("arraylength").append(NL);
        return code.toString();
    }

    private String generateSingleOpCond(SingleOpCondInstruction condInst) {
        var code = new StringBuilder();
        code.append(apply(condInst.getCondition()));
        code.append("ifne ").append(condInst.getLabel()).append(NL);
        return code.toString();
    }

    private String generateGoto(GotoInstruction gotoInst) {
        return "goto " + gotoInst.getLabel() + NL;
    }

    private String generateReturn(ReturnInstruction returnInst) {
        var code = new StringBuilder();

        var returnType = returnInst.getReturnType();

        var typePrefix = types.getTypePrefix(returnType);

        returnInst.getOperand().ifPresent(op -> code.append(apply(op)));

        code.append(typePrefix).append("return").append(NL);

        return code.toString();
    }

    private String generateArrayStore(ArrayOperand arrayOperand, Instruction valueInstr) {
        var code = new StringBuilder();

        String arrayName = arrayOperand.getName();
        var reg = currentMethod.getVarTable().get(arrayName);

        code.append(types.getLoad(reg)).append(NL);

        for (var indexOp : arrayOperand.getIndexOperands()) {
            code.append(apply(indexOp));
        }

        code.append(apply(valueInstr));
        var storePrefix = types.getTypePrefix(arrayOperand.getType());
        code.append(storePrefix).append("astore").append(NL);

        return code.toString();
    }

    private String generateArrayOperand(ArrayOperand arrayOperand) {
        var code = new StringBuilder();

        String arrayName = arrayOperand.getName();
        var reg = currentMethod.getVarTable().get(arrayName);

        code.append(types.getLoad(reg)).append(NL);

        for (var indexOp : arrayOperand.getIndexOperands()) {
            code.append(apply(indexOp));
        }

        var loadPrefix = types.getTypePrefix(arrayOperand.getType());
        code.append(loadPrefix).append("aload").append(NL);

        return code.toString();
    }



    private String generateInvokeVirtual(InvokeVirtualInstruction invokeVirtual) {
        var code = new StringBuilder();

        code.append(apply(invokeVirtual.getCaller()));

        for (var arg : invokeVirtual.getArguments()) {
            code.append(apply(arg));
        }

        Element methodNameElem = invokeVirtual.getMethodName();
        String methodName = "method";
        if (methodNameElem instanceof LiteralElement lit) {
            methodName = cleanMethodName(lit.getLiteral());
        }

        String callerClassName = resolveCallerClassName(invokeVirtual.getCaller());

        code.append("invokevirtual ").append(callerClassName).append("/").append(methodName).append("(");

        for (var arg : invokeVirtual.getArguments()) {
            code.append(types.getTypeDescriptor(arg.getType()));
        }

        code.append(")").append(types.getTypeDescriptor(invokeVirtual.getReturnType())).append(NL);

        return code.toString();
    }

    private String cleanMethodName(String methodName) {
        if (methodName.startsWith("\"") && methodName.endsWith("\"") && methodName.length() >= 2) {
            return methodName.substring(1, methodName.length() - 1);
        }

        return methodName;
    }

    private String getFieldDeclarationName(String fieldName) {
        if (fieldName.equals("field")) {
            return "'field'";
        }

        return fieldName;
    }

    private String cleanFieldName(String fieldName) {
        return fieldName;
    }

    private String generateInvokeStatic(InvokeStaticInstruction invokeStatic) {
        var code = new StringBuilder();

        for (var arg : invokeStatic.getArguments()) {
            code.append(apply(arg));
        }

        Element methodNameElem = invokeStatic.getMethodName();
        String methodName = "method";
        if (methodNameElem instanceof LiteralElement lit) {
            methodName = cleanMethodName(lit.getLiteral());
        }

        String className = "Object";
        var operands = invokeStatic.getOperands();
        if (!operands.isEmpty() && operands.get(0) instanceof Operand op) {
            className = types.getClassFullName(op.getName());
        }

        code.append("invokestatic ").append(className).append("/").append(methodName).append("(");

        for (var arg : invokeStatic.getArguments()) {
            code.append(types.getTypeDescriptor(arg.getType()));
        }

        code.append(")").append(types.getTypeDescriptor(invokeStatic.getReturnType())).append(NL);

        return code.toString();
    }

    private String generateInvokeSpecial(InvokeSpecialInstruction invokeSpecial) {
        var code = new StringBuilder();

        code.append(apply(invokeSpecial.getCaller()));

        for (var arg : invokeSpecial.getArguments()) {
            code.append(apply(arg));
        }

        Element methodNameElem = invokeSpecial.getMethodName();
        String methodName = "<init>";
        if (methodNameElem instanceof LiteralElement lit) {
            methodName = cleanMethodName(lit.getLiteral());
        }

        String callerClassName = resolveCallerClassName(invokeSpecial.getCaller());

        code.append("invokespecial ").append(callerClassName).append("/").append(methodName).append("(");

        for (var arg : invokeSpecial.getArguments()) {
            code.append(types.getTypeDescriptor(arg.getType()));
        }

        code.append(")").append(types.getTypeDescriptor(invokeSpecial.getReturnType())).append(NL);

        return code.toString();
    }

    private int calculateLimitStack(String bodyCode) {
        var currentStack = 0;
        var maxStack = 0;

        for (var rawLine : StringLines.getLines(bodyCode)) {
            var line = rawLine.strip();

            if (line.isEmpty() || line.startsWith(";") || line.endsWith(":")) {
                continue;
            }

            currentStack += getStackEffect(line);

            // When scanning linearly, labels/gotos can make us see code from
            // different paths in sequence. Do not allow impossible negative stack.
            if (currentStack < 0) {
                currentStack = 0;
            }

            maxStack = Math.max(maxStack, currentStack);
        }

        return maxStack;
    }

    private int getStackEffect(String line) {
        if (line.startsWith("iconst_")
                || line.startsWith("bipush ")
                || line.startsWith("sipush ")
                || line.startsWith("ldc ")
                || line.startsWith("new ")
                || line.startsWith("getstatic ")) {
            return 1;
        }

        if (line.equals("dup")) {
            return 1;
        }

        if (line.startsWith("iload")
                || line.startsWith("aload")) {
            return 1;
        }

        if (line.startsWith("istore")
                || line.startsWith("astore")) {
            return -1;
        }

        if (line.equals("iadd")
                || line.equals("isub")
                || line.equals("imul")
                || line.equals("idiv")
                || line.equals("irem")
                || line.equals("iand")
                || line.equals("ior")
                || line.equals("ixor")) {
            return -1;
        }

        if (line.equals("iaload")
                || line.equals("aaload")
                || line.equals("baload")) {
            return -1;
        }

        if (line.equals("iastore")
                || line.equals("aastore")
                || line.equals("bastore")) {
            return -3;
        }

        if (line.equals("arraylength")
                || line.startsWith("newarray ")
                || line.startsWith("anewarray ")
                || line.startsWith("getfield ")) {
            return 0;
        }

        if (line.startsWith("multianewarray ")) {
            return getMultiANewArrayStackEffect(line);
        }

        if (line.startsWith("putfield ")) {
            return -2;
        }

        if (line.startsWith("putstatic ")) {
            return -1;
        }

        if (line.startsWith("if_icmp")) {
            return -2;
        }

        if (line.startsWith("ifeq ")
                || line.startsWith("ifne ")
                || line.startsWith("iflt ")
                || line.startsWith("ifle ")
                || line.startsWith("ifgt ")
                || line.startsWith("ifge ")) {
            return -1;
        }

        if (line.startsWith("goto ")) {
            return 0;
        }

        if (line.startsWith("invokestatic ")) {
            return getInvokeStackEffect(line, false);
        }

        if (line.startsWith("invokevirtual ")
                || line.startsWith("invokespecial ")
                || line.startsWith("invokeinterface ")) {
            return getInvokeStackEffect(line, true);
        }

        if (line.equals("ireturn")
                || line.equals("areturn")) {
            return -1;
        }

        if (line.equals("return")) {
            return 0;
        }

        if (line.equals("pop")) {
            return -1;
        }

        return 0;
    }

    private int getMultiANewArrayStackEffect(String line) {
        var parts = line.split("\\s+");

        if (parts.length < 3) {
            return 0;
        }

        try {
            var dimensions = Integer.parseInt(parts[2]);
            return 1 - dimensions;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private int getInvokeStackEffect(String line, boolean hasReceiver) {
        var descriptorStart = line.indexOf('(');
        var descriptorEnd = line.indexOf(')', descriptorStart);

        if (descriptorStart < 0 || descriptorEnd < 0) {
            return 0;
        }

        var argsDescriptor = line.substring(descriptorStart + 1, descriptorEnd);
        var argCount = countDescriptorArguments(argsDescriptor);

        var returnsValue = descriptorEnd + 1 < line.length()
                && line.charAt(descriptorEnd + 1) != 'V';

        return (returnsValue ? 1 : 0) - argCount - (hasReceiver ? 1 : 0);
    }

    private int countDescriptorArguments(String argsDescriptor) {
        var count = 0;

        for (int i = 0; i < argsDescriptor.length(); ) {
            var current = argsDescriptor.charAt(i);

            while (current == '[') {
                i++;
                current = argsDescriptor.charAt(i);
            }

            if (current == 'L') {
                i = argsDescriptor.indexOf(';', i) + 1;
            } else {
                i++;
            }

            count++;
        }

        return count;
    }
}
