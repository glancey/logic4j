package io.github.logic4j.primitives;

import java.util.regex.Pattern;

/**
 * Shared validation for operation and constant symbols. Such a symbol may not
 * be an {@link Individual_Variable}, a {@link Logical_Symbol}, nor contain any
 * {@link Individual_Variable#PRIME} characters.
 */
final class Symbols {

    private static final Pattern INDIVIDUAL_VARIABLE =
            Pattern.compile("[A-Z]" + Individual_Variable.PRIME + "*");

    private enum Violation { BLANK, PRIME, VARIABLE, LOGICAL, NONE }

    private Symbols() {
    }

    /**
     * Validates an operation or constant symbol.
     *
     * @param symbol the symbol to validate
     * @throws IllegalArgumentException if the symbol is blank, contains a prime,
     *                                  or is an individual variable or logical symbol
     */
    static void validate(String symbol) {
        switch (classify(symbol)) {
            case BLANK -> throw new IllegalArgumentException(
                    "symbol must be non-null and non-blank");
            case PRIME -> throw new IllegalArgumentException(
                    "symbol must not contain primes: " + symbol);
            case VARIABLE -> throw new IllegalArgumentException(
                    "symbol must not be an individual variable: " + symbol);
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
        if (INDIVIDUAL_VARIABLE.matcher(symbol).matches()) {
            return Violation.VARIABLE;
        }
        if (symbol.length() == 1 && Logical_Symbol.isSymbol(symbol.charAt(0))) {
            return Violation.LOGICAL;
        }
        return Violation.NONE;
    }
}
