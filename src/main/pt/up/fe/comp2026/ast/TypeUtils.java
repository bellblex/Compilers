package pt.up.fe.comp2026.ast;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Signature;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

import java.util.List;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class TypeUtils {

    private final JmmSymbolTable table;

    public TypeUtils(SymbolTable table) {
        this.table = (JmmSymbolTable) table;
    }

    public static TypeUtils with(SymbolTable table) {
        return new TypeUtils(table);
    }

    public static JmmPrimitiveType intType() {
        return JmmPrimitiveType.INT;
    }

    public static JmmPrimitiveType booleanType() {
        return JmmPrimitiveType.BOOLEAN;
    }

    public static JmmPrimitiveType voidType() {
        return JmmPrimitiveType.VOID;
    }

    public JmmType convertType(JmmNode typeNode) {
        assert TYPE.check(typeNode);

        return TypeNodeUtils.fromTypeNode(
                typeNode,
                getCurrentClassSimpleName(),
                table.getFullyQualifiedName(),
                name -> table.getImportNames().contains(name) || table.isImplicitImport(name)
        );
    }

    public JmmType getExprType(JmmNode expr) {
        return switch (expr.getKind()) {
            case INTEGER_LITERAL -> intType();
            case BOOLEAN_LITERAL -> booleanType();
            case BINARY_EXPR -> getBinExprType(expr);
            case VAR_REF_EXPR -> getVarExprType(expr);
            case THIS_EXPR -> getThisType();
            case NEW_OBJECT_EXPR -> getNewObjectExprType(expr);
            case NEW_ARRAY_EXPR -> getNewArrayExprType(expr);
            case ARRAY_INIT_EXPR -> getArrayInitExprType(expr);
            case METHOD_CALL_EXPR -> getMethodCallExprType(expr);
            case IMPLICIT_CALL_EXPR -> getImplicitCallExprType(expr);
            case LENGTH_EXPR -> intType();
            case PAREN_EXPR -> getExprType(expr.getChild(0));
            case UNARY_EXPR -> getUnaryExprType(expr);
            case ARRAY_ACCESS_EXPR -> getArrayAccessExprType(expr);
            case MEMBER_ACCESS_EXPR -> getMemberAccessExprType(expr);
            default ->
                    throw new UnsupportedOperationException("Can't compute type for expression kind '" + expr.getKind() + "'");
        };
    }

    public JmmType safeGetExprType(JmmNode expr) {
        try {
            return getExprType(expr);
        } catch (Exception e) {
            System.err.println("safeGetExprType failed on: " + expr + " — " + e.getMessage());
            return null;
        }
    }

    public Signature getMethodDeclSignature(JmmNode methodDecl) {
        METHOD_DECL.check(methodDecl);

        var methodName = methodDecl.get("name");

        var params = methodDecl.getChildren(PARAM).stream()
                .map(AstUtils::getParamTypeNode)
                .map(this::convertType)
                .toList();

        return new Signature(methodName, params);
    }

    public Optional<MethodSymbol> getCurrentMethod(JmmNode node) {
        if (METHOD_DECL.check(node)) {
            var signature = getMethodDeclSignature(node);
            return table.getMethod(signature);
        }

        var methodParent = node.getAncestor(METHOD_DECL);
        if (methodParent.isEmpty()) {
            return Optional.empty();
        }

        var signature = getMethodDeclSignature(methodParent.get());
        return table.getMethod(signature);
    }

    public JmmType getVariableType(JmmNode contextNode, String varName) {
        var method = getCurrentMethod(contextNode);

        if (method.isPresent()) {
            var m = method.get();

            for (var local : m.localVariables()) {
                if (local.name().equals(varName)) {
                    return local.type();
                }
            }

            for (var param : m.parameters()) {
                if (param.name().equals(varName)) {
                    return param.type();
                }
            }
        }

        for (var field : table.getFields()) {
            if (field.name().equals(varName)) {
                return field.type();
            }
        }

        if (varName.equals(getCurrentClassSimpleName())) {
            return JmmClassType.ofStaticReference(varName, false);
        }

        if (table.getImportNames().contains(varName) || table.isImplicitImport(varName)) {
            return JmmClassType.ofStaticReference(varName, true);
        }

        return null;
    }

    public AccessType getVariableAccessType(JmmNode contextNode, String varName) {
        var method = getCurrentMethod(contextNode);

        if (method.isPresent()) {
            var m = method.get();

            for (var local : m.localVariables()) {
                if (local.name().equals(varName)) {
                    return AccessType.LOCAL;
                }
            }

            for (var param : m.parameters()) {
                if (param.name().equals(varName)) {
                    return AccessType.PARAM;
                }
            }
        }

        for (var field : table.getFields()) {
            if (field.name().equals(varName)) {
                return AccessType.FIELD;
            }
        }

        if (varName.equals(getCurrentClassSimpleName())) {
            return AccessType.IMPORT;
        }

        if (table.getImportNames().contains(varName) || table.isImplicitImport(varName)) {
            return AccessType.IMPORT;
        }

        return null;
    }

    public boolean isFieldAccess(JmmNode contextNode, String varName) {
        return getVariableAccessType(contextNode, varName) == AccessType.FIELD;
    }

    public boolean isInt(JmmType type) {
        return type != null && type.equals(intType());
    }

    public boolean isBoolean(JmmType type) {
        return type != null && type.equals(booleanType());
    }

    public boolean isArray(JmmType type) {
        return type instanceof JmmArrayType;
    }

    public boolean isVoid(JmmType type) {
        return type != null && type.equals(voidType());
    }

    public int getArrayDimensions(JmmType type) {
        if (!(type instanceof JmmArrayType)) {
            return 0;
        }

        var printed = type.print();
        int dims = 0;

        for (int i = 0; i < printed.length() - 1; i++) {
            if (printed.charAt(i) == '[' && printed.charAt(i + 1) == ']') {
                dims++;
            }
        }

        return dims;
    }

    public JmmType peelArrayDimensions(JmmType type, int count) {
        if (!(type instanceof JmmArrayType arrayType)) {
            return null;
        }

        int dims = getArrayDimensions(type);
        if (count > dims) {
            return null;
        }

        if (count == dims) {
            return arrayType.itemType();
        }

        return new JmmArrayType(arrayType.itemType(), dims - count);
    }

    public JmmType getArrayElementType(JmmType type) {
        return peelArrayDimensions(type, 1);
    }

    private boolean isImportedClassType(JmmType type) {
        if (!(type instanceof JmmClassType ct)) return false;

        var name = ct.name();
        if (table.getImportNames().contains(name)) {
            return table.getImportedSymbolTable(name).isEmpty();
        }

        return false;
    }

    public boolean isAssignable(JmmType destination, JmmType source) {
        if (destination == null || source == null) return false;
        if (destination.equals(source)) return true;

        if (isImportedClassType(destination) || isImportedClassType(source)) return true;

        if (destination instanceof JmmArrayType || source instanceof JmmArrayType) return false;

        if (destination instanceof JmmClassType destClass && source instanceof JmmClassType srcClass) {
            String destName = destClass.name();
            String srcName = srcClass.name();

            if (isJavaLangObject(destClass)) {
                return true;
            }

            if (destName.equals(srcName)) {
                return true;
            }

            String currentClass = getCurrentClassSimpleName();
            String superClass = getCurrentSuperSimpleName();

            if (superClass != null && srcName.equals(currentClass) && destName.equals(superClass)) {
                return true;
            }

            if (isSubtypeOf(srcName, destName)) return true;
        }

        return false;
    }

    private boolean isSubtypeOf(String srcName, String destName) {
        var srcTableOpt = table.getImplicitImport(srcName);
        if (srcTableOpt.isEmpty()) {
            srcTableOpt = table.getImportedSymbolTable(srcName);
        }
        if (srcTableOpt.isEmpty()) return false;

        var superFqcn = srcTableOpt.get().getSuperFullyQualifiedName();
        if (superFqcn == null) return false;

        var superSimple = simpleName(superFqcn);
        if (superSimple.equals(destName)) return true;

        return isSubtypeOf(superSimple, destName);
    }

    public String getCurrentClassSimpleName() {
        var fqName = table.getFullyQualifiedName();
        return simpleName(fqName);
    }

    public String getCurrentSuperSimpleName() {
        try {
            var superName = table.getSuper();
            if (superName == null || superName.isBlank()) {
                return null;
            }
            return simpleName(superName);
        } catch (Exception e) {
            return null;
        }
    }

    private String simpleName(String fqcn) {
        var idx = fqcn.lastIndexOf('.');
        return idx < 0 ? fqcn : fqcn.substring(idx + 1);
    }

    private JmmType getBinExprType(JmmNode binaryExpr) {
        String operator = binaryExpr.get("op");

        return switch (operator) {
            case "+", "-", "*", "/", "%" -> intType();
            case "<", ">", "<=", ">=", "==", "!=", "&&", "||" -> booleanType();
            default ->
                    throw new RuntimeException("Unknown operator '" + operator + "' of expression '" + binaryExpr + "'");
        };
    }

    private JmmType getUnaryExprType(JmmNode unaryExpr) {
        String op = unaryExpr.get("op");

        return switch (op) {
            case "!" -> booleanType();
            case "+", "-", "++", "--" -> intType();
            default -> null;
        };
    }

    private JmmType getVarExprType(JmmNode varRefExpr) {
        var varName = varRefExpr.get("name");
        return getVariableType(varRefExpr, varName);
    }

    private JmmType getNewArrayExprType(JmmNode expr) {
        int dims = AstUtils.getNewArrayTotalDimensions(expr);
        return new JmmArrayType(JmmPrimitiveType.INT, dims);
    }

    private JmmType getArrayInitExprType(JmmNode expr) {
        int dims = AstUtils.getArrayInitDimensions(expr);
        return new JmmArrayType(JmmPrimitiveType.INT, dims);
    }

    private JmmType getArrayAccessExprType(JmmNode arrayAccessExpr) {
        JmmType arrayType = getExprType(AstUtils.getArrayAccessBase(arrayAccessExpr));

        if (!(arrayType instanceof JmmArrayType)) {
            return null;
        }

        return peelArrayDimensions(arrayType, 1);
    }

    private JmmType getThisType() {
        var fqcn = table.getFullyQualifiedName();
        return new JmmClassType(simpleName(fqcn), false, false);
    }

    private JmmType getNewObjectExprType(JmmNode expr) {
        var className = expr.get("name");
        return new JmmClassType(className, false, false);
    }

    private JmmType getMethodCallExprType(JmmNode call) {
        var target = AstUtils.getMethodCallTarget(call);
        var methodName = AstUtils.getCallMethodName(call);
        var argNodes = AstUtils.getMethodCallArgs(call);

        var targetType = getExprType(target);
        var currentClass = getCurrentClassSimpleName();

        if (targetType == null) {
            return null;
        }

        JmmClassType classType = null;
        if (targetType instanceof JmmClassType ct) {
            classType = ct;
        }

        if (classType != null) {
            var targetClass = classType.name();

            if (targetClass.equals(currentClass) || targetClass.equals(getCurrentSuperSimpleName())) {
                var resolved = resolveMethodInClassHierarchy(table, methodName, argNodes);
                return resolved.map(MethodSymbol::returnType).orElse(null);
            }

            var importedTable = table.getImportedSymbolTable(targetClass);
            if (importedTable.isPresent()) {
                return resolveImportedMethodByArgs(importedTable.get().getMethods(methodName), argNodes)
                        .map(MethodSymbol::returnType)
                        .orElse(null);
            }

            return null;
        }

        var resolved = resolveMethodInClassHierarchy(table, methodName, argNodes);
        if (resolved.isPresent()) {
            return resolved.map(MethodSymbol::returnType).orElse(null);
        }

        return null;
    }

    private JmmType getImplicitCallExprType(JmmNode call) {
        var methodName = AstUtils.getCallMethodName(call);
        var argNodes = AstUtils.getCallArgs(call);

        var resolved = resolveMethodInClassHierarchy(table, methodName, argNodes);
        return resolved.map(MethodSymbol::returnType).orElse(null);
    }

    private JmmType getMemberAccessExprType(JmmNode expr) {
        var target = expr.getChild(0);
        var fieldName = expr.get("name");

        var targetType = safeGetExprType(target);
        if (!(targetType instanceof JmmClassType classType)) return null;

        var targetClass = classType.name();
        var currentClass = getCurrentClassSimpleName();

        if (targetClass.equals(currentClass)) {
            return table.getFields().stream()
                    .filter(f -> f.name().equals(fieldName))
                    .map(Symbol::type)
                    .findFirst()
                    .orElse(null);
        }

        var importedTable = table.getImportedSymbolTable(targetClass);
        if (importedTable.isPresent()) {
            return importedTable.get().getFields().stream()
                    .filter(f -> f.name().equals(fieldName))
                    .map(Symbol::type)
                    .findFirst()
                    .orElse(null);
        }

        return null;
    }

    private Optional<MethodSymbol> resolveMethodInClassHierarchy(JmmSymbolTable rootTable, String methodName, List<JmmNode> argNodes) {
        Optional<SymbolTable> currentOpt = Optional.of(rootTable);

        while (currentOpt.isPresent()) {
            var current = currentOpt.get();

            var methods = current.getMethods(methodName);
            for (var method : methods) {
                var params = method.parameters();
                if (params.size() != argNodes.size()) {
                    continue;
                }

                boolean compatible = true;
                for (int i = 0; i < argNodes.size(); i++) {
                    var argType = safeGetExprType(argNodes.get(i));
                    var paramType = params.get(i).type();

                    if (argType == null || !isAssignable(paramType, argType)) {
                        compatible = false;
                        break;
                    }
                }

                if (compatible) {
                    return Optional.of(method);
                }
            }

            var superFqcn = current.getSuperFullyQualifiedName();
            if (superFqcn == null) {
                return Optional.empty();
            }

            currentOpt = rootTable.getImportedSymbolTable(superFqcn);
        }

        return Optional.empty();
    }

    private Optional<MethodSymbol> resolveImportedMethodByArgs(List<MethodSymbol> methods, List<JmmNode> argNodes) {
        for (var method : methods) {
            var params = method.parameters();

            if (params.size() != argNodes.size()) {
                continue;
            }

            boolean compatible = true;
            for (int i = 0; i < argNodes.size(); i++) {
                var argType = safeGetExprType(argNodes.get(i));
                var paramType = params.get(i).type();

                if (argType == null || !isImportedArgCompatible(argType, paramType)) {
                    compatible = false;
                    break;
                }
            }

            if (compatible) {
                return Optional.of(method);
            }
        }

        return Optional.empty();
    }

    private boolean isImportedArgCompatible(JmmType from, JmmType to) {
        if (from.equals(to)) return true;

        if (from instanceof JmmArrayType fromArray && to instanceof JmmArrayType toArray) {
            int fromDims = getArrayDimensions(fromArray);
            int toDims = getArrayDimensions(toArray);

            if (fromDims != toDims) {
                return false;
            }

            return isImportedArgCompatible(fromArray.itemType(), toArray.itemType());
        }

        if (from.equals(JmmPrimitiveType.BOOLEAN)) {
            return to.equals(JmmPrimitiveType.BOOLEAN)
                    || normalizeTypeName(to).equals("boolean");
        }

        if (from.equals(JmmPrimitiveType.INT)) {
            var toName = normalizeTypeName(to);
            return toName.equals("int")
                    || toName.equals("long")
                    || toName.equals("short")
                    || toName.equals("byte")
                    || toName.equals("integer");
        }

        if (from instanceof JmmClassType fromClass && to instanceof JmmClassType toClass) {
            if (isJavaLangObject(toClass)) return true;
            if (fromClass.name().equals(toClass.name())) return true;
            if (fromClass.fullyQualifiedName().equals(toClass.fullyQualifiedName())) return true;
        }

        return false;
    }

    private boolean isJavaLangObject(JmmClassType type) {
        return type.name().equals("Object")
                || type.fullyQualifiedName().equals("java.lang.Object");
    }

    public Optional<MethodSymbol> resolveMethodInCurrentHierarchy(String methodName, List<JmmNode> argNodes) {
        return resolveMethodInClassHierarchy(table, methodName, argNodes);
    }

    public Optional<MethodSymbol> resolveBestImportedMethod(List<MethodSymbol> methods, List<JmmNode> argNodes) {
        return resolveImportedMethodByArgs(methods, argNodes);
    }

    public boolean isImportedArgumentCompatible(JmmType from, JmmType to) {
        return isImportedArgCompatible(from, to);
    }

    private String normalizeTypeName(JmmType type) {
        var name = type.print();
        if (name == null) return "";

        name = name.toLowerCase();

        return switch (name) {
            case "java.lang.integer", "integer" -> "int";
            case "java.lang.boolean" -> "boolean";
            case "java.lang.long" -> "long";
            case "java.lang.short" -> "short";
            case "java.lang.byte" -> "byte";
            default -> name;
        };
    }

    public boolean isLocalOrParameter(JmmNode contextNode, String name) {
        var method = getCurrentMethod(contextNode);

        if (method.isEmpty()) {
            return false;
        }

        var methodSymbol = method.get();

        if (methodSymbol.localVariables().stream().anyMatch(local -> local.name().equals(name))) {
            return true;
        }

        return methodSymbol.parameters().stream().anyMatch(param -> param.name().equals(name));
    }

    public boolean isFieldVariable(JmmNode contextNode, String name) {
        if (table.getField(name).isEmpty()) {
            return false;
        }

        return !isLocalOrParameter(contextNode, name);
    }
}
