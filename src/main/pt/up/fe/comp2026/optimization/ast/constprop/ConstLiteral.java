package pt.up.fe.comp2026.optimization.ast.constprop;

import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import pt.up.fe.comp2026.optimization.ast.utils.AstOptUtils;

/**
 * A compile-time literal value that can be materialized back into the AST.
 */
public record ConstLiteral(JmmKind kind, String value) {

    public JmmNode toNode() {
        return switch (kind) {
            case INTEGER_LITERAL -> AstOptUtils.newIntegerLiteral(Integer.parseInt(value));
            case BOOLEAN_LITERAL -> AstOptUtils.newBooleanLiteral(Boolean.parseBoolean(value));
            default -> throw new IllegalStateException("Unsupported constant literal: " + kind);
        };
    }
}
