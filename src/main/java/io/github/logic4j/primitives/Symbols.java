package io.github.logic4j.primitives;

/**
 * Shared validation for operation and relation symbols. Such a symbol may not
 * be blank, may not be a {@link Logical_Symbol}, and may not contain any
 * {@link Individual_Variable#PRIME} characters.
 *
 * <p>The first-letter casing rules that keep the symbol kinds disjoint &mdash;
 * an {@link Operation_Symbol} begins with an upper-case letter, a
 * {@link Relation_Symbol} with a lower-case letter &mdash; are enforced by those
 * types themselves.</p>
 */
final class Symbols {

    private enum Violation { BLANK, PRIME, LOGICAL, NONE }

    private Symbols() {
    }

    /**
     * Validates the shared constraints of an operation or relation symbol.
     *
     * @param symbol the symbol to validate
     * @throws IllegalArgumentException if the symbol is blank, contains a prime,
     *                                  or is a logical symbol
     */
    static void validate(String symbol) {
        switch (classify(symbol)) {
            case BLANK -> throw new IllegalArgumentException(
                    "symbol must be non-null and non-blank");
            case PRIME -> throw new IllegalArgumentException(
                    "symbol must not contain primes: " + symbol);
            case LOGICAL -> throw new IllegalArgumentException(
                    "symbol must not be a logical symbol: " + symbol);
            case NONE -> { }
        }
    }

    private static Violation classify(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return Violation.BLANK;
        }
        if (symbol.indexOf(Individual_Variable.PRIME) >= 0) {
            return Violation.PRIME;
        }
        if (symbol.length() == 1 && Logical_Symbol.isSymbol(symbol.charAt(0))) {
            return Violation.LOGICAL;
        }
        return Violation.NONE;
    }
}
