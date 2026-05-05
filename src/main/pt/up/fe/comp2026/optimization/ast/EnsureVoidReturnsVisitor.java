package pt.up.fe.comp2026.optimization.ast;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2026.ast.AstUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.optimization.ast.utils.AstOptUtils;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_DECL;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.RETURN_STMT;

/**
 * AST normalization that ensures every void method ends with a return statement.
 *
 * This helps OLLIR generation because control-flow templates may otherwise end
 * in a label with no instruction after it.
 */
public final class EnsureVoidReturnsVisitor extends AJmmVisitor<Void, Void> {

    private final TypeUtils types;
    private boolean changed;

    public EnsureVoidReturnsVisitor(SymbolTable table) {
        this.types = new TypeUtils(table);
    }

    public boolean hasChanged() {
        return changed;
    }

    @Override
    protected void buildVisitor() {
        addVisit(METHOD_DECL, this::visitMethodDecl);
        setDefaultVisit(this::defaultVisit);
    }

    private Void visitMethodDecl(JmmNode methodDecl, Void unused) {
        var returnType = types.convertType(AstUtils.getMethodReturnTypeNode(methodDecl));

        if (!types.isVoid(returnType)) {
            return null;
        }

        if (lastStatementIsReturn(methodDecl)) {
            return null;
        }

        methodDecl.add(newEmptyReturnStmt());
        changed = true;

        return null;
    }

    private boolean lastStatementIsReturn(JmmNode methodDecl) {
        for (int i = methodDecl.getNumChildren() - 1; i >= 0; i--) {
            var child = methodDecl.getChild(i);

            if (!AstOptUtils.isStatement(child)) {
                continue;
            }

            return RETURN_STMT.check(child);
        }

        return false;
    }

    private JmmNode newEmptyReturnStmt() {
        return new JmmNodeImpl(RETURN_STMT);
    }

    private Void defaultVisit(JmmNode node, Void unused) {
        for (var child : node.getChildren()) {
            visit(child, null);
        }

        return null;
    }
}