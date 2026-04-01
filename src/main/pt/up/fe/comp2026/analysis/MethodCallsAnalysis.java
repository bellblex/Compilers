package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.NEW_OBJECT_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_CALL_EXPR;

public class MethodCallsAnalysis extends AnalysisVisitorWithTable {

    public MethodCallsAnalysis(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(METHOD_CALL_EXPR, this::visitMethodCall);
        addVisit(NEW_OBJECT_EXPR, this::visitNewObjectExpr);
    }

    private boolean isStaticCall(JmmNode target, String targetClass) {
        if (!VAR_REF_EXPR.check(target)) return false;

        var varName = target.get("name");
        var currentClass = simpleName(table.getFullyQualifiedName());

        if (varName.equals(currentClass)) return true;
        if (table.getImportNames().contains(varName)) return true;
        if (table.isImplicitImport(varName)) return true;

        return false;
    }

    private Void visitMethodCall(JmmNode call, SymbolTable unused) {

        var target = call.getChild(0);
        var methodName = call.get("method");
        boolean importedCall = false;
        var argNodes = new ArrayList<JmmNode>();

        var targetType = types.getExprType(target);
        if (targetType == null) {
            addReport(newError(call,
                    "Could not determine target type of method call '" + methodName + "'"));
            return null;
        }

        var currentClass = simpleName(table.getFullyQualifiedName());

        for (int i = 1; i < call.getNumChildren(); i++) {
            argNodes.add(call.getChild(i));
        }

        Optional<MethodSymbol> fallbackLocalMethod = Optional.empty();
        String targetClass = null;

        if (targetType instanceof JmmClassType classType) {
            targetClass = classType.name();
        } else {
            fallbackLocalMethod = resolveMethodInClassHierarchy(this.table, methodName, argNodes);

            if (fallbackLocalMethod.isEmpty()) {
                addReport(newError(call,
                        "Method call target must be an object or class, got '" + targetType + "'"));
                return null;
            }

            targetClass = currentClass;
        }

        Optional<MethodSymbol> resolvedMethod;

        if (fallbackLocalMethod.isPresent() || targetClass.equals(currentClass)) {
            resolvedMethod = fallbackLocalMethod.isPresent()
                    ? fallbackLocalMethod
                    : resolveMethodInClassHierarchy(this.table, methodName, argNodes);

            if (resolvedMethod.isEmpty()) {
                addReport(newError(call,
                        "Method '" + methodName + "' was not found in class '" +
                                currentClass + "' or its superclasses"));
                return null;
            }

        } else {
            importedCall = true;

            var importedTable = this.table.getImportedSymbolTable(targetClass);

            if (importedTable.isEmpty()) {
                addReport(newError(call,
                        "Class '" + targetClass + "' is not imported"));
                return null;
            }

            var methods = importedTable.get().getMethods(methodName);

            if (methods.isEmpty()) {
                addReport(newError(call,
                        "Method '" + methodName + "' was not found in class '" +
                                targetClass + "'"));
                return null;
            }

            resolvedMethod = resolveBestImportedMethod(methods, call);

            if (resolvedMethod.isEmpty()) {
                addReport(newError(call,
                        "No overload of method '" + methodName + "' in class '" +
                                targetClass + "' matches the given arguments"));
                return null;
            }
        }

        var method = resolvedMethod.get();

        var params = method.parameters();

        if (argNodes.size() != params.size()) {
            addReport(newError(call,
                    "Method '" + methodName + "' expects " + params.size()
                            + " arguments but got " + argNodes.size()));
            return null;
        }

        for (int i = 0; i < argNodes.size(); i++) {
            var argNode = argNodes.get(i);
            var argType = types.getExprType(argNode);
            var paramType = params.get(i).type();

            if (argType == null) {
                addReport(newError(argNode,
                        "Could not determine type of argument " + (i + 1)
                                + " in call to '" + methodName + "'"));
                continue;
            }

            boolean compatible = importedCall
                    ? isImportedArgCompatible(argType, paramType)
                    : isAssignable(argType, paramType);

            if (!compatible) {
                addReport(newError(argNode,
                        "Argument " + (i + 1) + " of call to '" + methodName
                                + "' has type '" + argType
                                + "' but expected '" + paramType + "'"));
            }
        }

        if (isStaticCall(target, targetClass)) {
            if (!resolvedMethod.get().isStatic()) {
                addReport(newError(call,
                        "Cannot call non-static method '" + methodName +
                                "' as a static method"));
                return null;
            }
            target.put("isStaticRef", "true");
        }

        return null;
    }

    private Void visitNewObjectExpr(JmmNode newObj, SymbolTable unused) {
        var className = newObj.get("name");
        var currentClass = simpleName(table.getFullyQualifiedName());

        if (className.equals(currentClass)) {
            // Verifica argumentos do construtor da própria classe (se houver main)
            // Por agora aceita qualquer argumento — a classe não declara construtores explícitos
            return null;
        }

        var importedTableOpt = table.getImportedSymbolTable(className);
        if (importedTableOpt.isPresent()) {
            // Valida argumentos contra construtores disponíveis
            var argNodes = new java.util.ArrayList<JmmNode>();
            for (int i = 0; i < newObj.getNumChildren(); i++) {
                argNodes.add(newObj.getChild(i));
            }

            if (!argNodes.isEmpty()) {
                // Tenta encontrar construtor compatível
                var importedTable = importedTableOpt.get();
                var constructors = importedTable.getMethods("<init>");

                if (!constructors.isEmpty()) {
                    boolean found = constructors.stream().anyMatch(ctor -> {
                        var params = ctor.parameters();
                        if (params.size() != argNodes.size()) return false;
                        for (int i = 0; i < argNodes.size(); i++) {
                            var argType = types.getExprType(argNodes.get(i));
                            if (argType == null || !isImportedArgCompatible(argType, params.get(i).type()))
                                return false;
                        }
                        return true;
                    });

                    if (!found) {
                        addReport(newError(newObj,
                                "No constructor of '" + className + "' matches the given arguments"));
                    }
                }
            }
            return null;
        }

        if (table.isImplicitImport(className)) {
            return null;
        }

        addReport(newError(newObj,
                "Class '" + className + "' cannot be instantiated because it is neither " +
                        "the declared class nor an imported/implicit class"));
        return null;
    }

    private Optional<MethodSymbol> resolveBestImportedMethod(java.util.List<MethodSymbol> methods, JmmNode call) {
        var argNodes = new ArrayList<JmmNode>();
        for (int i = 1; i < call.getNumChildren(); i++) {
            argNodes.add(call.getChild(i));
        }

        for (var method : methods) {
            var params = method.parameters();

            if (params.size() != argNodes.size()) {
                continue;
            }

            boolean compatible = true;

            for (int i = 0; i < argNodes.size(); i++) {
                var argType = types.getExprType(argNodes.get(i));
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
        // exact type
        if (from.equals(to)) return true;

        // booleans
        if (from.equals(pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType.BOOLEAN)) {
            return to.equals(pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType.BOOLEAN)
                    || normalizeTypeName(to).equals("boolean");
        }

        // ints / numeric compatibility
        if (from.equals(pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType.INT)) {
            var toName = normalizeTypeName(to);
            return toName.equals("int")
                    || toName.equals("long")
                    || toName.equals("short")
                    || toName.equals("byte")
                    || toName.equals("integer");
        }

        // class types
        if (from instanceof JmmClassType fromClass && to instanceof JmmClassType toClass) {
            if (fromClass.name().equals(toClass.name())) return true;
            if (fromClass.fullyQualifiedName().equals(toClass.fullyQualifiedName())) return true;
        }

        return false;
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
                    var argType = types.getExprType(argNodes.get(i));
                    var paramType = params.get(i).type();

                    if (argType == null || !isAssignable(argType, paramType)) {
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

    private boolean isAssignable(JmmType from, JmmType to) {
        if (from.equals(to)) return true;

        if (from instanceof JmmClassType fromClass && to instanceof JmmClassType toClass) {
            var currentClass = simpleName(table.getFullyQualifiedName());
            var currentSuper = table.getSuperFullyQualifiedName();

            if (fromClass.name().equals(currentClass) && currentSuper != null) {
                return simpleName(currentSuper).equals(toClass.name());
            }
        }

        return false;
    }

    private String simpleName(String fqcn) {
        var idx = fqcn.lastIndexOf('.');
        return idx < 0 ? fqcn : fqcn.substring(idx + 1);
    }
}