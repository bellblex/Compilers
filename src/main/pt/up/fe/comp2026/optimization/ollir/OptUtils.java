package pt.up.fe.comp2026.optimization.ollir;

import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.specs.util.collections.AccumulatorMap;

import java.util.Set;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.TYPE;

/**
 * Utility methods related to the optimization middle-end.
 */
public class OptUtils {

    private static final Set<String> OLLIR_KEYWORDS = Set.of(
            "bool", "i32", "V", "array", "String",
            "final", "goto", "if", "import", "interface", "new", "package",
            "private", "protected", "public", "ret", "static", "this",
            "ldc", "invokespecial", "invokevirtual", "invokestatic",
            "arraylength", "getfield", "putfield", "getstatic", "putstatic",
            ".method", ".construct", ".field", "extends"
    );

    private final AccumulatorMap<String> temporaries;

    private final TypeUtils types;

    public OptUtils(TypeUtils types) {
        this.types = types;
        this.temporaries = new AccumulatorMap<>();
    }

    public String nextTemp() {
        return nextTemp("tmp");
    }

    public String nextTemp(String prefix) {
        var nextTempNum = temporaries.add(prefix) - 1;
        return prefix + nextTempNum;
    }

    public String toOllirType(JmmNode typeNode) {
        TYPE.checkOrThrow(typeNode);
        return toOllirType(types.convertType(typeNode));
    }

    public String toOllirType(JmmType type) {
        return "." + toOllirTypeNoDot(type);
    }

    private String toOllirTypeNoDot(JmmType type) {
        if (type instanceof JmmPrimitiveType primitiveType) {
            return toPrimitiveOllirType(primitiveType);
        }

        if (type instanceof JmmArrayType arrayType) {
            int dimensions = types.getArrayDimensions(arrayType);

            StringBuilder code = new StringBuilder();

            for (int i = 0; i < dimensions; i++) {
                code.append("array.");
            }

            code.append(toOllirTypeNoDot(arrayType.itemType()));

            return code.toString();
        }

        if (type instanceof JmmClassType classType) {
            return sanitizeId(classType.name());
        }

        throw new RuntimeException("Unsupported OLLIR type: " + type);
    }

    private String toPrimitiveOllirType(JmmPrimitiveType type) {
        if (this.types.isBoolean(type)) {
            return "bool";
        }

        if (this.types.isInt(type)) {
            return "i32";
        }

        if (this.types.isVoid(type)) {
            return "V";
        }

        throw new RuntimeException("Unsupported primitive type: " + type);
    }

    public String typedName(String name, JmmType type) {
        return sanitizeId(name) + toOllirType(type);
    }

    public String assignOp(JmmType type) {
        return ":=" + toOllirType(type);
    }

    public String sanitizeId(String id) {
        if (OLLIR_KEYWORDS.contains(id)) {
            return '"' + id + '"';
        }

        if (id.startsWith("$")) {
            return '"' + id + '"';
        }

        return id;
    }
}