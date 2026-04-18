package pt.up.fe.comp2026.optimization;

import java.util.Objects;
import java.util.Optional;

/**
 * Lattice value used by constant propagation.
 *
 * For this assignment we only need:
 *   - unknown
 *   - a concrete literal
 */
public final class ConstValue {

    private static final ConstValue UNKNOWN = new ConstValue(null);

    private final ConstLiteral literal;

    private ConstValue(ConstLiteral literal) {
        this.literal = literal;
    }

    public static ConstValue unknown() {
        return UNKNOWN;
    }

    public static ConstValue constant(ConstLiteral literal) {
        return new ConstValue(literal);
    }

    public boolean isConstant() {
        return literal != null;
    }

    public Optional<ConstLiteral> asLiteral() {
        return Optional.ofNullable(literal);
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof ConstValue other)) {
            return false;
        }

        return Objects.equals(literal, other.literal);
    }

    @Override
    public int hashCode() {
        return Objects.hash(literal);
    }
}
