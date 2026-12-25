package io.github.logic4j.primitives;

/**
 * A logical symbol such as a connective, quantifier or punctuation mark.
 *
 * <p>The {@code symbol} must be one of the characters defined by this record.
 * Rather than typing those characters directly, callers can use the named
 * factory methods (e.g. {@link #and()}) or the {@code char} constants
 * (e.g. {@link #AND}).</p>
 *
 * @param symbol the symbol character
 */
public record Logical_Symbol(char symbol) implements Primitive {

    public static final char AND = '∧';
    public static final char OR = '∨';
    public static final char IF = '→';
    public static final char IFF = '↔';
    public static final char NOT = '~';
    public static final char FOR_EACH = '∀';
    public static final char EXISTS = '∃';
    public static final char EQUALS = '=';
    public static final char LESS_THAN = '<';
    public static final char GREATER_THAN = '>';
    public static final char LEFT = '(';
    public static final char RIGHT = ')';

    private static final String SYMBOLS = ""
            + AND + OR + IF + IFF + NOT
            + FOR_EACH + EXISTS + EQUALS + LESS_THAN + GREATER_THAN + LEFT + RIGHT;

    public Logical_Symbol {
        if (SYMBOLS.indexOf(symbol) < 0) {
            throw new IllegalArgumentException(
                    "symbol must be one of \"" + SYMBOLS + "\": " + symbol);
        }
    }

    /**
     * @param c a character
     * @return {@code true} if {@code c} is one of the logical symbols
     */
    public static boolean isSymbol(char c) {
        return SYMBOLS.indexOf(c) >= 0;
    }

    /** @return the conjunction symbol {@code ∧} ("and"). */
    public static Logical_Symbol and() {
        return new Logical_Symbol(AND);
    }

    /** @return the disjunction symbol {@code ∨} ("or"). */
    public static Logical_Symbol or() {
        return new Logical_Symbol(OR);
    }

    /** @return the implication symbol {@code →} ("if"). */
    public static Logical_Symbol implies() {
        return new Logical_Symbol(IF);
    }

    /** @return the biconditional symbol {@code ↔} ("iff"). */
    public static Logical_Symbol iff() {
        return new Logical_Symbol(IFF);
    }

    /** @return the negation symbol {@code ~} ("not"). */
    public static Logical_Symbol not() {
        return new Logical_Symbol(NOT);
    }

    /** @return the universal quantifier {@code ∀} ("for each"). */
    public static Logical_Symbol forEach() {
        return new Logical_Symbol(FOR_EACH);
    }

    /** @return the existential quantifier {@code ∃} ("exists"). */
    public static Logical_Symbol exists() {
        return new Logical_Symbol(EXISTS);
    }

    /** @return the equality symbol {@code =}. */
    public static Logical_Symbol eq() {
        return new Logical_Symbol(EQUALS);
    }

    /** @return the less-than symbol {@code <}. */
    public static Logical_Symbol lessThan() {
        return new Logical_Symbol(LESS_THAN);
    }

    /** @return the greater-than symbol {@code >}. */
    public static Logical_Symbol greaterThan() {
        return new Logical_Symbol(GREATER_THAN);
    }

    /** @return the left parenthesis {@code (}. */
    public static Logical_Symbol left() {
        return new Logical_Symbol(LEFT);
    }

    /** @return the right parenthesis {@code )}. */
    public static Logical_Symbol right() {
        return new Logical_Symbol(RIGHT);
    }
}
