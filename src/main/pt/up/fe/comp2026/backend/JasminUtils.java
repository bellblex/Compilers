package pt.up.fe.comp2026.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.type.*;
import pt.up.fe.comp.jmm.analysis.table.reflection.Importer;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import java.util.HashMap;
import java.util.Map;

public class JasminUtils {

    private final OllirResult ollirResult;

    private final Map<String, String> fullClassnames;

    private final Importer importer;

    public JasminUtils(OllirResult ollirResult) {
        this.ollirResult = ollirResult;
        this.importer = Importer.fromThisClassPath();
        // Build imports table
        fullClassnames = new HashMap<>();

        // Predefined classnames
        var className = ollirResult.getOllirClass().getClassName();
        var fullClassName = ollirResult.getOllirClass()
                .getClassFullyQualifiedName()
                .replace('.', '/');

        fullClassnames.put("this", fullClassName);
        fullClassnames.put(className, fullClassName);
        // This will be get caught as STRING OLLIR element type.
        // And classes cannot be named String, since it is an OLLIR reserved keyword
        //imports.put("String", "java/lang/String");

        for (var fullImport : ollirResult.getOllirClass().getImports()) {
            var splitted = fullImport.split("\\.");

            // Last element will be the key
            var key = splitted[splitted.length - 1];
            fullClassnames.put(key, fullImport.replace('.', '/'));
        }
    }

    public String getClassFullName(String className) {
        if (className == null || className.isBlank()) {
            return "java/lang/Object";
        }

        if (className.startsWith("\"") && className.endsWith("\"") && className.length() >= 2) {
            className = className.substring(1, className.length() - 1);
        }

        if (className.contains(".")) {
            return className.replace('.', '/');
        }

        var importedClass = fullClassnames.get(className);
        if (importedClass != null) {
            return importedClass;
        }

        return switch (className) {
            case "Object" -> "java/lang/Object";
            case "String" -> "java/lang/String";
            case "Exception" -> "java/lang/Exception";
            default -> className;
        };
    }

    public String getTypePrefix(Type type) {
        if (type instanceof BuiltinType builtinType) {
            return switch (builtinType.getKind()) {
                case INT32, BOOLEAN -> "i";
                case VOID -> "";
                default -> throw new RuntimeException("Not implemented for type prefix '" + builtinType.getKind() + "'");
            };}
        return "a";
    }

    public String getTypeDescriptor(Type type) {

        if (type instanceof BuiltinType builtinType) {
            return switch (builtinType.getKind()) {
                case INT32 -> "I";
                case BOOLEAN -> "Z";
                case VOID -> "V";
                default ->
                        throw new RuntimeException("Not implemented for element type '" + builtinType.getKind() + "'");
            };
        }

        if (type instanceof ArrayType arrayType) {
            int dims = Math.max(1, arrayType.getNumDimensions());
            return "[".repeat(dims) + getTypeDescriptor(arrayType.getElementType());
        }

        var typeString = type.toString();

        if (typeString.startsWith("OBJECTREF(") && typeString.endsWith(")")) {
            var className = typeString.substring("OBJECTREF(".length(), typeString.length() - 1);
            return "L" + getClassFullName(className) + ";";
        }

        throw new RuntimeException("Not implemented for element type '" + type + "'");
    }

    public String getModifier(AccessModifier accessModifier) {
        if (accessModifier == null || accessModifier == AccessModifier.DEFAULT) {
            return "";
        }

        return accessModifier.name().toLowerCase() + " ";
    }

    public String getLoad(Descriptor reg) {
        var prefix = getTypePrefix(reg.getVarType());
        var value = reg.getVirtualReg();

        if (value >= 0 && value <= 3) {
            return prefix + "load_" + value;
        }

        return prefix + "load " + value;
    }

    public String getStore(Descriptor reg) {
        var prefix = getTypePrefix(reg.getVarType());
        var value = reg.getVirtualReg();

        if (value >= 0 && value <= 3) {
            return prefix + "store_" + value;
        }

        return prefix + "store " + value;
    }



}
