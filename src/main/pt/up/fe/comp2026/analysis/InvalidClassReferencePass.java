package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.CLASS_DECL;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.NEW_OBJECT_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.TYPE;

public class InvalidClassReferencePass extends AnalysisVisitorWithTable {

    public InvalidClassReferencePass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(TYPE, this::visitType);
        addVisit(NEW_OBJECT_EXPR, this::visitNewObjectExpr);
        addVisit(CLASS_DECL, this::visitClassDecl);
    }
    private String simpleName(String fqcn) {
        var idx = fqcn.lastIndexOf('.');
        return idx < 0 ? fqcn : fqcn.substring(idx + 1);
    }

    private boolean isImportedArgCompatible(pt.up.fe.comp.jmm.analysis.table.type.JmmType from,
                                            pt.up.fe.comp.jmm.analysis.table.type.JmmType to) {
        if (from.equals(to)) return true;

        if (from.equals(pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType.BOOLEAN))
            return to.equals(pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType.BOOLEAN);

        if (from.equals(pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType.INT)) {
            var name = to.print() == null ? "" : to.print().toLowerCase();
            return name.equals("int") || name.equals("long") || name.equals("short") || name.equals("byte");
        }

        if (from instanceof pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType fc &&
                to instanceof pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType tc)
            return fc.name().equals(tc.name());

        return false;
    }
    private Void visitType(JmmNode typeNode, SymbolTable unused) {
        String name = typeNode.get("name");

        if (isPrimitiveOrVoid(name)) {
            return null;
        }

        if (isValidClassName(name)) {
            return null;
        }

        addReport(newError(typeNode,
                "Class '" + name + "' is not declared, imported, or implicitly available."));
        return null;
    }

    private Void visitNewObjectExpr(JmmNode newObj, SymbolTable unused) {
        var className = newObj.get("name");
        var currentClass = simpleName(table.getFullyQualifiedName());

        if (className.equals(currentClass)) {
            // própria classe — sem construtores explícitos, só aceita sem args
            if (newObj.getNumChildren() > 0) {
                // aceitar — Java-- não valida construtores da própria classe
            }
            return null;
        }

        var importedTableOpt = table.getImportedSymbolTable(className);
        if (importedTableOpt.isPresent()) {
            var argNodes = new java.util.ArrayList<JmmNode>();
            for (int i = 0; i < newObj.getNumChildren(); i++) {
                argNodes.add(newObj.getChild(i));
            }

            var importedTable = importedTableOpt.get();
            var constructors = importedTable.getMethods("<init>");

            if (!constructors.isEmpty()) {
                boolean found = constructors.stream().anyMatch(ctor -> {
                    var params = ctor.parameters();
                    if (params.size() != argNodes.size()) return false;
                    for (int i = 0; i < argNodes.size(); i++) {
                        var argType = types.safeGetExprType(argNodes.get(i));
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

    private Void visitClassDecl(JmmNode classDecl, SymbolTable unused) {
        var superNameOpt = classDecl.getOptional("superName");

        if (superNameOpt.isEmpty()) {
            return null;
        }

        String superName = superNameOpt.get();

        if (isValidClassName(superName)) {
            return null;
        }

        addReport(newError(classDecl,
                "Superclass '" + superName + "' is not declared, imported, or implicitly available."));
        return null;
    }

    private boolean isPrimitiveOrVoid(String name) {
        return name.equals("int")
                || name.equals("boolean")
                || name.equals("void");
    }

    private boolean isValidClassName(String name) {
        String currentClass = getTypes().getCurrentClassSimpleName();

        if (name.equals(currentClass)) {
            return true;
        }

        if (table.getImportNames().contains(name)) {
            return true;
        }

        if (table.isImplicitImport(name)) {
            return true;
        }

        return false;
    }
}