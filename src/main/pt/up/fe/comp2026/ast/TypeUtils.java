package pt.up.fe.comp2026.ast;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Signature;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;


/**
 * Utility methods regarding types.
 */
public class TypeUtils {


    private final JmmSymbolTable table;

    public TypeUtils(SymbolTable table) {
        this.table = (JmmSymbolTable) table;
    }

    public static TypeUtils with(SymbolTable table) {
        return new TypeUtils(table);
    }

    public static JmmPrimitiveType intType() {return JmmPrimitiveType.INT; }

    public JmmType convertType(JmmNode typeNode) {
        assert (TYPE.check(typeNode));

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


    /**
     * Gets the {@link JmmType} of an arbitrary expression.
     *
     * @param expr
     * @return
     */
    public JmmType getExprType(JmmNode expr) {
        return switch (expr.getKind()) {
            case INTEGER_LITERAL -> intType();
            case BINARY_EXPR -> getBinExprType(expr);
            case VAR_REF_EXPR -> getVarExprType(expr);
            case BOOLEAN_LITERAL -> JmmPrimitiveType.BOOLEAN;
            case THIS_EXPR -> getThisType();
            case NEW_OBJECT_EXPR -> getNewObjectExprType(expr);
            case NEW_ARRAY_EXPR -> new JmmArrayType(JmmPrimitiveType.INT, 1);
            case METHOD_CALL_EXPR -> getMethodCallExprType(expr);
            //case LENGTH_EXPR -> JmmPrimitiveType.INT;
            case PAREN_EXPR -> getExprType(expr.getChild(0));
            case UNARY_EXPR -> getUnaryExprType(expr);
            //case ARRAY_ACCESS_EXPR -> getArrayAccessExprType(expr);
            default ->
                    throw new UnsupportedOperationException("Can't compute type for expression kind '" + expr.getKind() + "'");
        };
    }


    public Signature getMethodDeclSignature(JmmNode methodDecl) {
        // Ensure given node is a MethodDecl
        METHOD_DECL.check(methodDecl);

        // Get name of the method
        var methodName = methodDecl.get("name");

        var params = methodDecl.getChildren(PARAM).stream()
                .map(param -> convertType(param.getChild(0)))
                .toList();

        // Create method signature with method name and types of parameters
        return new Signature(methodName, params);
    }


    private JmmType getBinExprType(JmmNode binaryExpr) {

        // Get operator
        String operator = binaryExpr.get("op");

        return switch (operator) {
            //case "+", "*" -> intType();
            case "+", "-", "*", "/" -> intType();
            case "<", "&&" -> JmmPrimitiveType.BOOLEAN;
            default ->
                    throw new RuntimeException("Unknown operator '" + operator + "' of expression '" + binaryExpr + "'");
        };
    }

    private JmmType getVarExprType(JmmNode varRefExpr) {
        if (table == null) return null;
        var varName = varRefExpr.get("name");

        var methodParent = varRefExpr.getAncestor(METHOD_DECL);

        if (methodParent.isPresent()) {
            var methodName = methodParent.get().get("name");

            for (var method : table.getMethods()) {
                if (method.name().equals(methodName)) {

                    for (var s : method.localVariables()) {
                        if (s.name().equals(varName)) return s.type();
                    }

                    for (var s : method.parameters()) {
                        if (s.name().equals(varName)) return s.type();
                    }
                }
            }
        }

        for (var s : table.getFields()) {
            if (s.name().equals(varName)) return s.type();
        }

        // allow imported class names to be used as call targets
        if (table.getImportNames().contains(varName) || table.isImplicitImport(varName)) {
            return JmmClassType.ofStaticReference(varName, true);
        }

        return null;
    }
    private JmmType getThisType() {
        if (table == null) return null;

        var fqcn = table.getFullyQualifiedName();
        var simpleName = simpleName(fqcn);
        return new JmmClassType(simpleName, false, false);
    }

    private JmmType getNewObjectExprType(JmmNode expr) {
        var className = expr.get("name");
        return new JmmClassType(className, false, false);
    }

    private JmmType getUnaryExprType(JmmNode unaryExpr) {
        return JmmPrimitiveType.BOOLEAN;
    }

    private JmmType getMethodCallExprType(JmmNode call) {
        if (table == null) return null;

        var target = call.getChild(0);
        var methodName = call.get("method");

        var targetType = getExprType(target);
        if (!(targetType instanceof JmmClassType classType)) {
            return null;
        }

        var targetClass = classType.name();
        var currentClass = simpleName(table.getFullyQualifiedName());

        if (targetClass.equals(currentClass)) {
            var resolved = resolveMethodInClassHierarchy(table, methodName);
            return resolved.map(MethodSymbol::returnType).orElse(null);
        }

        var importedTable = table.getImportedSymbolTable(targetClass);
        if (importedTable.isPresent()) {
            var methods = importedTable.get().getMethods(methodName);
            var resolved = resolveImportedMethodByArgs(methods, call);
            if (resolved.isPresent()) {
                return resolved.get().returnType();
            }
        }

        return null;
    }

    private Optional<MethodSymbol> resolveImportedMethodByArgs(java.util.List<MethodSymbol> methods, JmmNode call) {
        var argNodes = new java.util.ArrayList<JmmNode>();
        for (int i = 1; i < call.getNumChildren(); i++) {
            argNodes.add(call.getChild(i));
        }

        var sameArity = methods.stream()
                .filter(m -> m.parameters().size() == argNodes.size())
                .toList();

        if (sameArity.isEmpty()) {
            return Optional.empty();
        }

        for (var method : sameArity) {
            boolean compatible = true;

            for (int i = 0; i < argNodes.size(); i++) {
                var argType = getExprType(argNodes.get(i));
                var paramType = method.parameters().get(i).type();

                if (argType == null || !argType.equals(paramType)) {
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

    private Optional<MethodSymbol> resolveMethodInClassHierarchy(JmmSymbolTable rootTable, String methodName) {
        Optional<SymbolTable> currentOpt = Optional.of(rootTable);

        while (currentOpt.isPresent()) {
            var current = currentOpt.get();

            var methods = current.getMethods(methodName);
            if (!methods.isEmpty()) {
                return Optional.of(methods.getFirst());
            }

            var superFqcn = current.getSuperFullyQualifiedName();
            if (superFqcn == null) {
                return Optional.empty();
            }

            currentOpt = rootTable.getImportedSymbolTable(superFqcn);
        }

        return Optional.empty();
    }

    private String simpleName(String fqcn) {
        var idx = fqcn.lastIndexOf('.');
        return idx < 0 ? fqcn : fqcn.substring(idx + 1);
    }

}
