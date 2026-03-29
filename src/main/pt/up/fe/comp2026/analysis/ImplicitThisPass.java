package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class ImplicitThisPass extends AnalysisVisitorWithTable {

    public ImplicitThisPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(IMPLICIT_CALL_EXPR, this::visitImplicitCall);
    }

    private Void visitImplicitCall(JmmNode call, SymbolTable unused) {
        var newCall = call.copy(METHOD_CALL_EXPR);
        newCall.put("method", call.get("name"));

        var thisNode = call.copy(THIS_EXPR);

        newCall.add(thisNode, 0);

        for (int i = 0; i < call.getNumChildren(); i++) {
            newCall.add(call.getChild(i), i + 1);
        }

        call.replace(newCall);

        return null;
    }
}