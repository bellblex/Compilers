package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.JmmNode;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_DECL;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.VAR_DECL;

public class InvalidFieldInitializerPass extends AnalysisVisitorWithTable {

    public InvalidFieldInitializerPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(VAR_DECL, this::visitVarDecl);
    }

    private Void visitVarDecl(JmmNode varDecl, SymbolTable unused) {
        // just to  check class fields! not local variable declarations inside methods
        if (varDecl.getAncestor(METHOD_DECL).isPresent()) {
            return null;
        }

        // field without initializer
        if (varDecl.getNumChildren() < 2) {
            return null;
        }

        var declaredTypeNode = varDecl.getObject("typeNode", JmmNode.class);
        JmmType declaredType = getTypes().convertType(declaredTypeNode);

        JmmNode initializerExpr = varDecl.getChild(varDecl.getNumChildren() - 1);

        JmmType initializerType;
        try {
            initializerType = getTypes().getExprType(initializerExpr);
        } catch (Exception e) {
            return null;
        }

        if (initializerType == null) {
            return null;
        }

        if (!getTypes().isAssignable(declaredType, initializerType)) {
            addReport(newError(varDecl,
                    "Cannot initialize field '" + varDecl.get("name")
                            + "' of type '" + declaredType.print()
                            + "' with value of type '" + initializerType.print() + "'."));
        }

        return null;
    }
}