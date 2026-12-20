package io.github.logic4j.primitives;

/**
 * An individual variable that ranges over the domain of discourse.
 *
 * <p>A variable's symbol is a single lower-case letter ({@code a}-{@code z})
 * followed by zero or more {@link #PRIME} characters.</p>
 *
 * @param symbol the variable's symbol
 */
public record Individual_Variable(String symbol)
        implements Primitive, io.github.logic4j.Individual_Variable {

    /** The prime mark ({@code ′}, U+2032) used to derive fresh variable symbols. */
    public static final char PRIME = '′';

    private static final java.util.regex.Pattern SYMBOL =
            java.util.regex.Pattern.compile("[a-z]" + PRIME + "*");

    public Individual_Variable {
        if (symbol == null || !SYMBOL.matcher(symbol).matches()) {
            throw new IllegalArgumentException(
                    "symbol must be a single lower-case letter a-z followed by zero or more '"
                            + PRIME + "': " + symbol);
        }
    }
}
