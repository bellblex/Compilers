package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.CLASS_DECL;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.TYPE;


public class InvalidClassReferencePass extends AnalysisVisitorWithTable {

    public InvalidClassReferencePass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(TYPE, this::visitType);
        addVisit(CLASS_DECL, this::visitClassDecl);
    }

    private Void visitType(JmmNode typeNode, SymbolTable unused) {
        String typeName = typeNode.get("name");

        if (isPrimitiveOrVoid(typeName)) {
            return null;
        }

        if (!isKnownClass(typeName)) {
            addReport(newError(typeNode,
                    "Class '" + typeName + "' is not declared, imported, or implicitly available."));
        }

        return null;
    }

    private Void visitClassDecl(JmmNode classDecl, SymbolTable unused) {
        Optional<String> superName = classDecl.getOptional("superName");

        if (superName.isEmpty()) {
            return null;
        }

        if (!isKnownClass(superName.get())) {
            addReport(newError(classDecl,
                    "Superclass '" + superName.get() + "' is not declared, imported, or implicitly available."));
        }

        return null;
    }

    private boolean isPrimitiveOrVoid(String name) {
        return name.equals("int") || name.equals("boolean") || name.equals("void");
    }

    private boolean isKnownClass(String name) {
        if (name.equals(getTypes().getCurrentClassSimpleName())) {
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