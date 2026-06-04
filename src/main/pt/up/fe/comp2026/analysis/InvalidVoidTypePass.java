package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AstUtils;
import pt.up.fe.comp2026.ast.TypeNodeUtils;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_DECL;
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
        addVisit(METHOD_DECL, this::visitMethodDecl);
    }

    private Void visitVarDecl(JmmNode varDecl, SymbolTable unused) {
        var typeNode = AstUtils.getVarDeclTypeNode(varDecl);

        if (TypeNodeUtils.isVoidTypeNode(typeNode)) {
            var name = varDecl.get("name");
            addReport(newError(varDecl,
                    "Variable '" + name + "' cannot have type void."));
        }

        return null;
    }

    private Void visitParam(JmmNode param, SymbolTable unused) {
        var typeNode = AstUtils.getParamTypeNode(param);

        if (TypeNodeUtils.isVoidTypeNode(typeNode)) {
            var name = param.get("name");
            addReport(newError(param,
                    "Parameter '" + name + "' cannot have type void."));
        }

        return null;
    }

    private Void visitMethodDecl(JmmNode methodDecl, SymbolTable unused) {
        var returnTypeNode = AstUtils.getMethodReturnTypeNode(methodDecl);

        /*
         * void is valid as a method return type, but void[] is not.
         */
        if (TypeNodeUtils.isVoidTypeNode(returnTypeNode) && AstUtils.getTypeDimensions(returnTypeNode) > 0) {
            var name = methodDecl.get("name");
            addReport(newError(methodDecl,
                    "Method '" + name + "' cannot return void array type."));
        }

        return null;
    }

}