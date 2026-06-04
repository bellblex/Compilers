package pt.up.fe.comp2026.ast;

import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.util.function.Predicate;

public class TypeNodeUtils {

    public static int getTypeDimensions(JmmNode typeNode) {
        return AstUtils.getTypeDimensions(typeNode);
    }

    public static boolean isVoidTypeNode(JmmNode typeNode) {
        return "void".equals(typeNode.get("name"));
    }

    public static JmmType wrapArrayIfNeeded(JmmType baseType, int dims) {
        return dims > 0 ? new JmmArrayType(baseType, dims) : baseType;
    }

    /**
     * Generic conversion from a TYPE AST node into a JmmType.
     *
     * @param typeNode TYPE node
     * @param currentClassSimpleName simple name of the current class
     * @param currentClassQualifiedName fully qualified name of the current class
     * @param isImportedOrImplicit predicate that tells whether a class name should be treated as imported/implicit
     */
    public static JmmType fromTypeNode(
            JmmNode typeNode,
            String currentClassSimpleName,
            String currentClassQualifiedName,
            Predicate<String> isImportedOrImplicit
    ) {
        var name = typeNode.get("name");
        var dims = getTypeDimensions(typeNode);

        var primitive = JmmPrimitiveType.fromString(name);
        if (primitive.isPresent()) {
            return wrapArrayIfNeeded(primitive.get(), dims);
        }

        JmmType classType;
        if (name.equals(currentClassSimpleName) || name.equals(currentClassQualifiedName)) {
            classType = JmmClassType.ofInstance(currentClassQualifiedName, false);
        } else if (isImportedOrImplicit.test(name)) {
            classType = new JmmClassType(name, true, false);
        } else {
            classType = new JmmClassType(name, false, false);
        }

        return wrapArrayIfNeeded(classType, dims);
    }
}