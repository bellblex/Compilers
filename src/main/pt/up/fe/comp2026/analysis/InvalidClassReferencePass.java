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

    private Void visitNewObjectExpr(JmmNode newObjectExpr, SymbolTable unused) {
        String name = newObjectExpr.get("name");

        if (isValidClassName(name)) {
            return null;
        }

        addReport(newError(newObjectExpr,
                "Cannot instantiate class '" + name + "' because it is not declared, imported, or implicitly available."));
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