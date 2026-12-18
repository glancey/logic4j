package io.github.logic4j.constructs;

import io.github.logic4j.primitives.Logical_Symbol;

/**
 * A logical formula built from a connective and one or two {@link Formula}s.
 *
 * <p>The connective must be one of {@link Logical_Symbol#AND AND},
 * {@link Logical_Symbol#OR OR}, {@link Logical_Symbol#IF IF},
 * {@link Logical_Symbol#IFF IFF} or {@link Logical_Symbol#NOT NOT}. The binary
 * connectives join two formulas, rendered as {@code (left connective right)};
 * the unary {@code NOT} negates a single formula, rendered as a prefix
 * {@code ~left} with {@code right} left {@code null}.</p>
 *
 * @param left       the left-hand (or, for {@code NOT}, the sole) formula
 * @param connective the logical symbol
 * @param right      the right-hand formula, or {@code null} for {@code NOT}
 */
public record Logical_Formula(Formula left, Logical_Symbol connective, Formula right)
        implements Formula {

    private static final String CONNECTIVES = ""
            + Logical_Symbol.OR + Logical_Symbol.AND + Logical_Symbol.IF
            + Logical_Symbol.NOT + Logical_Symbol.IFF;

    public Logical_Formula {
        if (left == null) {
            throw new IllegalArgumentException("left must not be null");
        }
        if (connective == null) {
            throw new IllegalArgumentException("connective must not be null");
        }
        if (CONNECTIVES.indexOf(connective.symbol()) < 0) {
            throw new IllegalArgumentException(
                    "connective must be one of \"" + CONNECTIVES + "\": " + connective.symbol());
        }
        if (connective.symbol() == Logical_Symbol.NOT) {
            if (right != null) {
                throw new IllegalArgumentException("NOT is unary: right must be null");
            }
        } else if (right == null) {
            throw new IllegalArgumentException("right must not be null");
        }
    }

    /**
     * Creates a unary negation {@code ~left}.
     *
     * @param connective the connective, which must be {@link Logical_Symbol#NOT}
     * @param left       the formula being negated
     */
    public Logical_Formula(Logical_Symbol connective, Formula left) {
        this(left, connective, null);
    }

    @Override
    public String symbol() {
        if (connective.symbol() == Logical_Symbol.NOT) {
            return connective.symbol() + left.symbol();
        }
        return "(" + left.symbol() + " " + connective.symbol() + " " + right.symbol() + ")";
    }
}
