package pt.up.fe.comp2026.ast;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Signature;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import java.util.ArrayList;
import java.util.List;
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

    public static JmmPrimitiveType intType() {
        return JmmPrimitiveType.INT;
    }

    public static JmmPrimitiveType booleanType() {return JmmPrimitiveType.BOOLEAN;}

    public JmmType convertType(JmmNode typeNode) {
        assert (TYPE.check(typeNode));

        var name = typeNode.get("name");
        var isArray = typeNode.getOptional("isArray").isPresent();

        var primitive = JmmPrimitiveType.fromString(name);
        if (primitive.isPresent()) {
            if (isArray) {
                return new JmmArrayType(primitive.get(), 1);
            }
            return primitive.get();
        }
        if (isArray) {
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
            case BOOLEAN_LITERAL -> booleanType();
            case BINARY_EXPR -> getBinExprType(expr);
            case UNARY_EXPR -> getUnaryExprType(expr);
            case VAR_REF_EXPR -> getVarExprType(expr);
            case PAREN_EXPR -> getExprType(expr.getChild(0));
            case NEW_ARRAY_EXPR -> new JmmArrayType(intType(), 1);
            case NEW_OBJECT_EXPR -> getNewObjectType(expr);
            case METHOD_CALL_EXPR -> getMethodCallType(expr);
            case MEMBER_ACCESS_EXPR -> getMemberAccessType(expr);
            case THIS_EXPR -> new JmmClassType(table.getFullyQualifiedName(), false, false);
            case LENGTH_EXPR -> intType();
            case ARRAY_ACCESS_EXPR -> getArrayAccessType(expr);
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
            case "+","-", "*", "/" -> intType();
            case "<", "&&" -> booleanType();
            default ->
                    throw new RuntimeException("Unknown operator '" + operator + "' of expression '" + binaryExpr + "'");
        };
    }

    private JmmType getUnaryExprType(JmmNode unaryExpr) {return booleanType();}

    private JmmType getArrayAccessType(JmmNode arrayAccessExpr) {

        var arrayExpr = arrayAccessExpr.getChild(0);
        var arrayType = getExprType(arrayExpr);

        if (arrayType instanceof JmmArrayType arrType) {
            return arrType.itemType();
        }

        throw new RuntimeException("Trying to access index of a non-array expression: " + arrayAccessExpr);
    }

    private JmmType getNewObjectType(JmmNode newObjExpr) {

        var className = newObjExpr.get("name");

        return new JmmClassType(className, false, false);
    }

    private JmmType getMethodCallType(JmmNode callExpr) {

        var methodName = callExpr.get("method");

        var methods = table.getMethods(methodName);

        if (!methods.isEmpty()) {
            return methods.getFirst().returnType();
        }

        return intType(); // fallback temporario
    }

    private JmmType getMemberAccessType(JmmNode memberExpr) {

        var fieldName = memberExpr.get("name");

        var field = table.getField(fieldName);

        if (field.isPresent()) {
            return field.get().type();
        }

        return intType(); // fallback
    }

    private JmmType getVarExprType(JmmNode varRefExpr) {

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

        return intType();
    }

}
