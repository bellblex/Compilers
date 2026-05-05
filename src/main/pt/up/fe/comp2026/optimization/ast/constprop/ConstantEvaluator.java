package pt.up.fe.comp2026.optimization.ast.constprop;

import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.optimization.ast.utils.AstOptUtils;

import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

/**
 * Computes expressions that are made only from literals.
 *
 * The folding visitor controls traversal. This class only knows how to
 * evaluate already-foldable nodes.
 */
public final class ConstantEvaluator {

    private ConstantEvaluator() {
        // Utility class
    }

    public static Optional<JmmNode> tryFold(JmmNode expr) {
        if (PAREN_EXPR.check(expr)) {
            return tryFoldParen(expr);
        }

        if (UNARY_EXPR.check(expr)) {
            return tryFoldUnary(expr);
        }

        if (BINARY_EXPR.check(expr)) {
            return tryFoldBinary(expr);
        }

        return Optional.empty();
    }

    private static Optional<JmmNode> tryFoldParen(JmmNode parenExpr) {
        var inner = AstOptUtils.getParenInnerExpr(parenExpr);

        if (AstOptUtils.isLiteral(inner)) {
            return Optional.of(AstOptUtils.copyLiteral(inner));
        }

        return Optional.empty();
    }

    private static Optional<JmmNode> tryFoldUnary(JmmNode unaryExpr) {
        var op = AstOptUtils.getUnaryOp(unaryExpr);

        if (AstOptUtils.isMutatingUnaryOp(op)) {
            return Optional.empty();
        }

        var operand = AstOptUtils.getUnaryOperand(unaryExpr);

        if (AstOptUtils.isIntegerLiteral(operand)) {
            int value = Integer.parseInt(AstOptUtils.getLiteral(operand).orElseThrow().value());

            return switch (op) {
                case "+" -> Optional.of(AstOptUtils.newIntegerLiteral(value));
                case "-" -> Optional.of(AstOptUtils.newIntegerLiteral(-value));
                default -> Optional.empty();
            };
        }

        if (AstOptUtils.isBooleanLiteral(operand)) {
            boolean value = Boolean.parseBoolean(AstOptUtils.getLiteral(operand).orElseThrow().value());

            return switch (op) {
                case "!" -> Optional.of(AstOptUtils.newBooleanLiteral(!value));
                default -> Optional.empty();
            };
        }

        return Optional.empty();
    }

    private static Optional<JmmNode> tryFoldBinary(JmmNode binaryExpr) {
        var left = AstOptUtils.getBinaryLeft(binaryExpr);
        var right = AstOptUtils.getBinaryRight(binaryExpr);
        var op = AstOptUtils.getBinaryOp(binaryExpr);

        if (AstOptUtils.isIntegerLiteral(left) && AstOptUtils.isIntegerLiteral(right)) {
            return tryFoldIntegerBinary(op, left, right);
        }

        if (AstOptUtils.isBooleanLiteral(left) && AstOptUtils.isBooleanLiteral(right)) {
            return tryFoldBooleanBinary(op, left, right);
        }

        return Optional.empty();
    }

    private static Optional<JmmNode> tryFoldIntegerBinary(String op, JmmNode left, JmmNode right) {
        int l = Integer.parseInt(AstOptUtils.getLiteral(left).orElseThrow().value());
        int r = Integer.parseInt(AstOptUtils.getLiteral(right).orElseThrow().value());

        return switch (op) {
            case "+" -> Optional.of(AstOptUtils.newIntegerLiteral(l + r));
            case "-" -> Optional.of(AstOptUtils.newIntegerLiteral(l - r));
            case "*" -> Optional.of(AstOptUtils.newIntegerLiteral(l * r));

            // Do not fold division/modulo by zero. Leave the runtime behavior intact.
            case "/" -> r == 0 ? Optional.empty() : Optional.of(AstOptUtils.newIntegerLiteral(l / r));
            case "%" -> r == 0 ? Optional.empty() : Optional.of(AstOptUtils.newIntegerLiteral(l % r));

            case "<" -> Optional.of(AstOptUtils.newBooleanLiteral(l < r));
            case ">" -> Optional.of(AstOptUtils.newBooleanLiteral(l > r));
            case "<=" -> Optional.of(AstOptUtils.newBooleanLiteral(l <= r));
            case ">=" -> Optional.of(AstOptUtils.newBooleanLiteral(l >= r));
            case "==" -> Optional.of(AstOptUtils.newBooleanLiteral(l == r));
            case "!=" -> Optional.of(AstOptUtils.newBooleanLiteral(l != r));

            default -> Optional.empty();
        };
    }

    private static Optional<JmmNode> tryFoldBooleanBinary(String op, JmmNode left, JmmNode right) {
        boolean l = Boolean.parseBoolean(AstOptUtils.getLiteral(left).orElseThrow().value());
        boolean r = Boolean.parseBoolean(AstOptUtils.getLiteral(right).orElseThrow().value());

        return switch (op) {
            case "&&" -> Optional.of(AstOptUtils.newBooleanLiteral(l && r));
            case "||" -> Optional.of(AstOptUtils.newBooleanLiteral(l || r));
            case "==" -> Optional.of(AstOptUtils.newBooleanLiteral(l == r));
            case "!=" -> Optional.of(AstOptUtils.newBooleanLiteral(l != r));
            default -> Optional.empty();
        };
    }
}
