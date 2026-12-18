package io.github.logic4j.constructs;

/**
 * A comparative (equality) formula: two {@link Term}s compared for identity,
 * rendered as {@code (left = right)}.
 *
 * @param left  the left-hand term
 * @param right the right-hand term
 */
public record Comparative_Formula(Term left, Term right) implements Formula {

    public Comparative_Formula {
        if (left == null) {
            throw new IllegalArgumentException("left must not be null");
        }
        if (right == null) {
            throw new IllegalArgumentException("right must not be null");
        }
    }

    @Override
    public String symbol() {
        return "(" + left.symbol() + " = " + right.symbol() + ")";
    }
}
