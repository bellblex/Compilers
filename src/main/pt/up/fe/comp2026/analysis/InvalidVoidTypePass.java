package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AstUtils;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.PARAM;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.VAR_DECL;

public class InvalidVoidTypePass extends AnalysisVisitorWithTable {

    public InvalidVoidTypePass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(VAR_DECL, this::visitVarDecl);
        addVisit(PARAM, this::visitParam);
    }

    private Void visitVarDecl(JmmNode varDecl, SymbolTable unused) {
        var typeNode = AstUtils.getVarDeclTypeNode(varDecl);
        if (isVoid(typeNode)) {
            addReport(newError(typeNode, "Variable declarations cannot have type void."));
        }

        return null;
    }

    private Void visitParam(JmmNode param, SymbolTable unused) {
        var typeNode = AstUtils.getParamTypeNode(param);
        if (isVoid(typeNode)) {
            addReport(newError(typeNode, "Method parameters cannot have type void."));
        }

        return null;
    }

    private boolean isVoid(JmmNode typeNode) {
        return typeNode.get("name").equals("void");
    }
}
