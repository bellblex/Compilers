package pt.up.fe.comp2026.optimization.ast.constprop;

import java.util.Objects;
import java.util.Optional;

public final class ConstValue {

    private enum Kind {
        CONSTANT,
        UNKNOWN,
        UNTRACKED
    }

    private final Kind kind;
    private final ConstLiteral literal;

    private ConstValue(Kind kind, ConstLiteral literal) {
        this.kind = kind;
        this.literal = literal;
    }

    public static ConstValue constant(ConstLiteral literal) {
        return new ConstValue(Kind.CONSTANT, literal);
    }

    public static ConstValue unknown() {
        return new ConstValue(Kind.UNKNOWN, null);
    }

    public static ConstValue untracked() {
        return new ConstValue(Kind.UNTRACKED, null);
    }

    public Optional<ConstLiteral> literal() {
        return kind == Kind.CONSTANT ? Optional.of(literal) : Optional.empty();
    }

    public boolean isUntracked() {
        return kind == Kind.UNTRACKED;
    }

    public boolean isUnknown() {
        return kind == Kind.UNKNOWN;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof ConstValue other)) return false;
        return kind == other.kind && Objects.equals(literal, other.literal);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, literal);
    }

    @Override
    public String toString() {
        return switch (kind) {
            case CONSTANT -> "Const(" + literal + ")";
            case UNKNOWN -> "Unknown";
            case UNTRACKED -> "Untracked";
        };
    }
}