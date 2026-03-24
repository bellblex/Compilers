package pt.up.fe.comp2026.ast;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Signature;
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

    public JmmType convertType(JmmNode typeNode) {
        TYPE.check(typeNode);

        var name = typeNode.get("name");

        var primitive = JmmPrimitiveType.fromString(name);
        if (primitive.isPresent()) {
            if (typeNode.getBoolean("isArray", false)) {
                return new JmmArrayType(primitive.get(), 1);
            }
            return primitive.get();
        }

        if (typeNode.getBoolean("isArray", false)) {
            return new JmmArrayType(new JmmClassType(name, false, false), 1);
        }

        return new JmmClassType(name, false, false);
    }

    public JmmType getExprType(JmmNode expr) {
        return switch (expr.getKind()) {
            case INTEGER_LITERAL -> intType();
            case BOOLEAN_LITERAL -> booleanType();
            case BINARY_EXPR -> getBinExprType(expr);
            case UNARY_EXPR -> getUnaryExprType(expr);
            case VAR_REF_EXPR -> getVarExprType(expr);
            case PAREN_EXPR -> getExprType(expr.getChild(0));
            case NEW_ARRAY_EXPR -> new JmmArrayType(intType(), 1);
            case ARRAY_ACCESS_EXPR -> getArrayAccessExprType(expr);
            case LENGTH_EXPR -> intType();
            case NEW_OBJECT_EXPR -> new JmmClassType(expr.get("name"), false, false);
            case THIS_EXPR -> new JmmClassType(getCurrentClassSimpleName(), false, false);
            case METHOD_CALL_EXPR -> getMethodCallExprType(expr);
            default -> throw new UnsupportedOperationException(
                    "Can't compute type for expression kind '" + expr.getKind() + "'"
            );
        };
    }

    public Signature getMethodDeclSignature(JmmNode methodDecl) {
        METHOD_DECL.check(methodDecl);

        var methodName = methodDecl.get("name");

        var params = methodDecl.getChildren(PARAM).stream()
                .map(param -> convertType(param.getChild(0)))
                .toList();

        return new Signature(methodName, params);
    }

    public JmmType getVariableType(JmmNode contextNode, String varName) {
        var methodParent = contextNode.getAncestor(METHOD_DECL);

        if (methodParent.isPresent()) {
            var methodName = methodParent.get().get("name");

            for (var method : table.getMethods()) {
                if (!method.name().equals(methodName)) {
                    continue;
                }

                for (var local : method.localVariables()) {
                    if (local.name().equals(varName)) {
                        return local.type();
                    }
                }

                for (var param : method.parameters()) {
                    if (param.name().equals(varName)) {
                        return param.type();
                    }
                }
            }
        }

        for (var field : table.getFields()) {
            if (field.name().equals(varName)) {
                return field.type();
            }
        }

        return null;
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

    public JmmType getArrayElementType(JmmType type) {
        if (!(type instanceof JmmArrayType arrayType)) {
            return null;
        }

        return arrayType.itemType();
    }

    public boolean isSameType(JmmType left, JmmType right) {
        return left != null && left.equals(right);
    }

    public boolean isAssignable(JmmType destination, JmmType source) {
        if (destination == null || source == null) {
            return false;
        }

        if (destination.equals(source)) {
            return true;
        }


        if (destination instanceof JmmArrayType || source instanceof JmmArrayType) {
            return false;
        }

        if (destination instanceof JmmClassType destClass && source instanceof JmmClassType srcClass) {
            String destName = destClass.name();
            String srcName = srcClass.name();

            if (destName.equals(srcName)) {
                return true;
            }

            String currentClass = getCurrentClassSimpleName();
            String superClass = getCurrentSuperSimpleName();

            // CurrentClass -> ParentClass
            if (superClass != null
                    && srcName.equals(currentClass)
                    && destName.equals(superClass)) {
                return true;
            }
        }

        return false;
    }

    public Optional<MethodSymbol> getCurrentMethod(JmmNode node) {
        // If node itself is a method decl, resolve directly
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

    public String getCurrentClassSimpleName() {
        var fqName = table.getFullyQualifiedName();
        int lastDot = fqName.lastIndexOf('.');
        return lastDot < 0 ? fqName : fqName.substring(lastDot + 1);
    }

    public String getCurrentSuperSimpleName() {
        try {
            var superName = table.getSuper();
            if (superName == null || superName.isBlank()) {
                return null;
            }

            int lastDot = superName.lastIndexOf('.');
            return lastDot < 0 ? superName : superName.substring(lastDot + 1);
        } catch (Exception e) {
            return null;
        }
    }

    private JmmType getBinExprType(JmmNode binaryExpr) {
        String operator = binaryExpr.get("op");

        return switch (operator) {
            case "+", "-", "*", "/" -> intType();
            case "<", "&&" -> booleanType();
            default -> throw new RuntimeException(
                    "Unknown operator '" + operator + "' of expression '" + binaryExpr + "'"
            );
        };
    }

    private JmmType getUnaryExprType(JmmNode unaryExpr) {
        return booleanType();
    }

    private JmmType getVarExprType(JmmNode varRefExpr) {
        var varName = varRefExpr.get("name");
        return getVariableType(varRefExpr, varName);
    }

    private JmmType getArrayAccessExprType(JmmNode arrayAccessExpr) {
        JmmType arrayType = getExprType(arrayAccessExpr.getChild(0));

        if (!(arrayType instanceof JmmArrayType jmmArrayType)) {
            return null;
        }

        return jmmArrayType.itemType();
    }

    private JmmType getMethodCallExprType(JmmNode methodCallExpr) {
        JmmNode target = methodCallExpr.getChild(0);
        String methodName = methodCallExpr.get("method");

        JmmType targetType = getExprType(target);
        if (!(targetType instanceof JmmClassType classType)) {
            return null;
        }

        var argTypes = methodCallExpr.getChildren().subList(1, methodCallExpr.getNumChildren()).stream()
                .map(this::safeGetExprType)
                .toList();

        if (argTypes.stream().anyMatch(t -> t == null)) {
            return null;
        }

        String targetClassName = classType.name();
        String currentClass = getCurrentClassSimpleName();
        String superClass = getCurrentSuperSimpleName();

        // Local class call: this, new CurrentClass(), variable of current class type
        if (targetClassName.equals(currentClass)) {
            var resolved = resolveLocalMethod(methodName, argTypes);
            if (resolved.isPresent()) {
                return resolved.get().returnType();
            }
        }

        // Superclass-typed target: try local table as fallback
        // Useful when inherited methods are represented in current table/tests
        if (superClass != null && targetClassName.equals(superClass)) {
            var resolved = resolveLocalMethod(methodName, argTypes);
            if (resolved.isPresent()) {
                return resolved.get().returnType();
            }
        }

        return null;
    }

    private JmmType safeGetExprType(JmmNode expr) {
        try {
            return getExprType(expr);
        } catch (Exception e) {
            return null;
        }
    }

    private Optional<MethodSymbol> resolveLocalMethod(String methodName, List<JmmType> argTypes) {
        for (var method : table.getMethods()) {
            if (!method.name().equals(methodName)) {
                continue;
            }

            if (hasMatchingParams(method, argTypes)) {
                return Optional.of(method);
            }
        }

        return Optional.empty();
    }

    private boolean hasMatchingParams(MethodSymbol method, List<JmmType> argTypes) {
        var params = method.parameters();

        if (params.size() != argTypes.size()) {
            return false;
        }

        for (int i = 0; i < params.size(); i++) {
            if (!isAssignable(params.get(i).type(), argTypes.get(i))) {
                return false;
            }
        }

        return true;
    }
}