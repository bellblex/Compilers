package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_DECL;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.VAR_REF_EXPR;

public class UndeclaredVariablePass extends AnalysisVisitorWithTable {

    private MethodSymbol currentMethod;

    public UndeclaredVariablePass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(VAR_REF_EXPR, this::visitVarRefExpr);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        var signature = getTypes().getMethodDeclSignature(method);

        var methodOpt = this.table.getMethod(signature);

        if (methodOpt.isPresent()) {
            currentMethod = methodOpt.get();
            return null;
        }

        var methodName = method.get("name");
        currentMethod = this.table.getMethods(methodName).stream().findFirst().orElse(null);

        return null;
    }

    private Void visitVarRefExpr(JmmNode varRefExpr, SymbolTable table) {
        var name = varRefExpr.get("name");

        if (currentMethod != null) {
            if (currentMethod.getParameter(name).isPresent()) return null;
            if (currentMethod.getLocalVariable(name).isPresent()) return null;
        }

        if (this.table.getField(name).isPresent()) return null;

        if (this.table.getDeclaredClasses().contains(name)) return null;

        addReport(newError(varRefExpr, String.format("Variable '%s' does not exist.", name)));
        return null;
    }
}